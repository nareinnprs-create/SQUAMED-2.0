package com.squamed.core.configstudio.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode
import com.squamed.core.configstudio.api.ConfigTemplateDto
import com.squamed.core.configstudio.api.CreateConfigTemplateRequest
import com.squamed.core.configstudio.api.UpdateConfigTemplateRequest
import com.squamed.core.configstudio.domain.ConfigTemplate
import com.squamed.core.configstudio.repository.ConfigTemplateRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class ConfigStudioService(
  private val templateRepository: ConfigTemplateRepository,
  private val domainEventPublisher: DomainEventPublisher,
  private val objectMapper: ObjectMapper,
) {
  companion object {
    val CATEGORIES: Set<String> = setOf("FORM", "ORDER_SET", "RULE", "PRINT", "WORKFLOW")
    private const val STATUS_DRAFT = "DRAFT"
    private const val STATUS_PUBLISHED = "PUBLISHED"
    private const val STATUS_ARCHIVED = "ARCHIVED"
    private val KEY_PATTERN = Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,79}$")
  }

  @Transactional(readOnly = true)
  fun list(
    hospitalId: UUID,
    category: String?,
    status: String?,
    key: String?,
  ): List<ConfigTemplateDto> {
    val categoryFilter =
      category?.trim()?.takeIf { it.isNotEmpty() }?.uppercase()?.also {
        require(it in CATEGORIES) { "CONFIG_TEMPLATE_INVALID_CATEGORY: $it" }
      }
    val statusFilter = status?.trim()?.takeIf { it.isNotEmpty() }?.uppercase()
    val keyFilter = key?.trim()?.takeIf { it.isNotEmpty() }
    return templateRepository
      .findByHospitalIdOrderByTemplateKeyAscTemplateVersionDesc(hospitalId)
      .filter { categoryFilter == null || it.category == categoryFilter }
      .filter { statusFilter == null || it.status == statusFilter }
      .filter { keyFilter == null || it.templateKey.contains(keyFilter, ignoreCase = true) }
      .map { ConfigTemplateDto.from(it) }
  }

  @Transactional(readOnly = true)
  fun get(
    id: UUID,
    hospitalId: UUID,
  ): ConfigTemplateDto = ConfigTemplateDto.from(findTemplate(id, hospitalId))

  @Transactional(readOnly = true)
  fun history(
    key: String,
    hospitalId: UUID,
  ): List<ConfigTemplateDto> {
    val templateKey = key.trim()
    require(templateKey.isNotEmpty()) { "CONFIG_TEMPLATE_KEY_REQUIRED" }
    return templateRepository
      .findByHospitalIdAndTemplateKeyOrderByTemplateVersionDesc(hospitalId, templateKey)
      .map { ConfigTemplateDto.from(it) }
  }

  @Transactional
  fun create(
    req: CreateConfigTemplateRequest,
    hospitalId: UUID,
  ): ConfigTemplateDto {
    val templateKey = req.templateKey?.trim().orEmpty()
    require(KEY_PATTERN.matches(templateKey)) { "CONFIG_TEMPLATE_KEY_INVALID" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 200) { "CONFIG_TEMPLATE_NAME_INVALID" }
    val category =
      req.category
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(category in CATEGORIES) { "CONFIG_TEMPLATE_INVALID_CATEGORY: $category" }
    val definition = validateDefinition(req.definition)
    val description = validateDescription(req.description)
    val nextVersion =
      (
        templateRepository.findFirstByHospitalIdAndTemplateKeyOrderByTemplateVersionDesc(hospitalId, templateKey)?.templateVersion
          ?: 0
      ) + 1
    val saved =
      templateRepository.save(
        ConfigTemplate(
          hospitalId = hospitalId,
          templateKey = templateKey,
          name = name,
          category = category,
          templateVersion = nextVersion,
          definition = definition,
          description = description,
          status = STATUS_DRAFT,
        ),
      )
    publishEvent(
      eventType = "config.template_created",
      entity = saved,
      payload = basePayload(saved) + ("version" to nextVersion),
    )
    return ConfigTemplateDto.from(saved)
  }

  @Transactional
  fun update(
    id: UUID,
    req: UpdateConfigTemplateRequest,
    hospitalId: UUID,
  ): ConfigTemplateDto {
    val template = findTemplate(id, hospitalId)
    require(template.status == STATUS_DRAFT) { "CONFIG_TEMPLATE_NOT_DRAFT" }
    req.name?.let {
      val name = it.trim()
      require(name.isNotEmpty() && name.length <= 200) { "CONFIG_TEMPLATE_NAME_INVALID" }
      template.name = name
    }
    req.description?.let { template.description = validateDescription(it) }
    req.definition?.let { template.definition = validateDefinition(it) }
    val saved = templateRepository.save(template)
    return ConfigTemplateDto.from(saved)
  }

  @Transactional
  fun publish(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): ConfigTemplateDto {
    val template = findTemplate(id, hospitalId)
    require(template.status == STATUS_DRAFT) { "CONFIG_TEMPLATE_NOT_DRAFT" }
    templateRepository
      .findByHospitalIdAndTemplateKeyAndStatus(hospitalId, template.templateKey, STATUS_PUBLISHED)
      .forEach {
        it.status = STATUS_ARCHIVED
        templateRepository.save(it)
      }
    template.status = STATUS_PUBLISHED
    template.publishedAt = Instant.now()
    template.publishedBy = actorId
    val saved = templateRepository.save(template)
    publishEvent(
      eventType = "config.template_published",
      entity = saved,
      payload = basePayload(saved) + ("version" to saved.templateVersion),
    )
    return ConfigTemplateDto.from(saved)
  }

  @Transactional
  fun clone(
    id: UUID,
    hospitalId: UUID,
  ): ConfigTemplateDto {
    val source = findTemplate(id, hospitalId)
    val nextVersion =
      (
        templateRepository.findFirstByHospitalIdAndTemplateKeyOrderByTemplateVersionDesc(hospitalId, source.templateKey)?.templateVersion
          ?: 0
      ) + 1
    val saved =
      templateRepository.save(
        ConfigTemplate(
          hospitalId = hospitalId,
          templateKey = source.templateKey,
          name = source.name,
          category = source.category,
          templateVersion = nextVersion,
          definition = source.definition.deepCopy(),
          description = source.description,
          status = STATUS_DRAFT,
        ),
      )
    publishEvent(
      eventType = "config.template_cloned",
      entity = saved,
      payload = basePayload(saved) + mapOf("version" to nextVersion, "sourceVersion" to source.templateVersion),
    )
    return ConfigTemplateDto.from(saved)
  }

  @Transactional
  fun delete(
    id: UUID,
    hospitalId: UUID,
  ) {
    val template = findTemplate(id, hospitalId)
    require(template.status == STATUS_DRAFT) { "CONFIG_TEMPLATE_NOT_DRAFT" }
    templateRepository.delete(template)
  }

  private fun findTemplate(
    id: UUID,
    hospitalId: UUID,
  ): ConfigTemplate =
    templateRepository.findByIdAndHospitalId(id, hospitalId)
      ?: throw IllegalArgumentException("CONFIG_TEMPLATE_NOT_FOUND")

  private fun validateDefinition(definition: JsonNode?): JsonNode {
    val node = definition ?: objectMapper.createObjectNode()
    require(node.isObject) { "CONFIG_TEMPLATE_DEFINITION_MUST_BE_OBJECT" }
    return node.deepCopy()
  }

  private fun validateDescription(description: String?): String? {
    val trimmed = description?.trim()?.takeIf { it.isNotEmpty() }
    require(trimmed == null || trimmed.length <= 400) { "CONFIG_TEMPLATE_DESCRIPTION_TOO_LONG" }
    return trimmed
  }

  private fun basePayload(template: ConfigTemplate): Map<String, Any?> =
    mapOf(
      "templateKey" to template.templateKey,
      "category" to template.category,
      "location" to "CONFIG",
    )

  private fun publishEvent(
    eventType: String,
    entity: ConfigTemplate,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "config-studio",
        entityType = "config_template",
        entityId = entity.id,
        hospitalId = entity.hospitalId,
        payload = payload,
      ),
    )
  }
}
