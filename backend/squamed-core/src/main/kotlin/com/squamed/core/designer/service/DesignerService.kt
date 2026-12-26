package com.squamed.core.designer.service

import com.squamed.core.designer.api.DesignerFieldDto
import com.squamed.core.designer.api.DesignerFieldRequest
import com.squamed.core.designer.api.DesignerFormDto
import com.squamed.core.designer.api.DesignerFormRequest
import com.squamed.core.designer.api.DesignerPreviewDto
import com.squamed.core.designer.api.DesignerPreviewRequest
import com.squamed.core.designer.api.DesignerPrintDto
import com.squamed.core.designer.api.DesignerPrintRequest
import com.squamed.core.designer.api.DesignerPublishHistoryDto
import com.squamed.core.designer.api.DesignerPublishHistoryRequest
import com.squamed.core.designer.api.DesignerRollbackDto
import com.squamed.core.designer.api.DesignerRollbackRequest
import com.squamed.core.designer.api.DesignerRuleDto
import com.squamed.core.designer.api.DesignerRuleRequest
import com.squamed.core.designer.api.DesignerStatusRequest
import com.squamed.core.designer.api.DesignerVersionDto
import com.squamed.core.designer.api.DesignerVersionRequest
import com.squamed.core.designer.api.DesignerWorkflowDto
import com.squamed.core.designer.api.DesignerWorkflowRequest
import com.squamed.core.designer.domain.DesignerFormDesign
import com.squamed.core.designer.domain.DesignerFormField
import com.squamed.core.designer.domain.DesignerPreviewRun
import com.squamed.core.designer.domain.DesignerPrintLayout
import com.squamed.core.designer.domain.DesignerPublishHistory
import com.squamed.core.designer.domain.DesignerRollbackHistory
import com.squamed.core.designer.domain.DesignerRuleDesign
import com.squamed.core.designer.domain.DesignerVersion
import com.squamed.core.designer.domain.DesignerWorkflowGraph
import com.squamed.core.designer.repository.DesignerFormDesignRepository
import com.squamed.core.designer.repository.DesignerFormFieldRepository
import com.squamed.core.designer.repository.DesignerPreviewRunRepository
import com.squamed.core.designer.repository.DesignerPrintLayoutRepository
import com.squamed.core.designer.repository.DesignerPublishHistoryRepository
import com.squamed.core.designer.repository.DesignerRollbackHistoryRepository
import com.squamed.core.designer.repository.DesignerRuleDesignRepository
import com.squamed.core.designer.repository.DesignerVersionRepository
import com.squamed.core.designer.repository.DesignerWorkflowGraphRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class DesignerService(
  private val formRepository: DesignerFormDesignRepository,
  private val fieldRepository: DesignerFormFieldRepository,
  private val ruleRepository: DesignerRuleDesignRepository,
  private val printRepository: DesignerPrintLayoutRepository,
  private val workflowRepository: DesignerWorkflowGraphRepository,
  private val versionRepository: DesignerVersionRepository,
  private val previewRepository: DesignerPreviewRunRepository,
  private val publishHistoryRepository: DesignerPublishHistoryRepository,
  private val rollbackHistoryRepository: DesignerRollbackHistoryRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val DEFINITION_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    val FIELD_STATUSES = setOf("ACTIVE", "INACTIVE")
    val VERSION_STATUSES = setOf("DRAFT", "PUBLISHED", "ROLLED_BACK")
    val PREVIEW_STATUSES = setOf("COMPLETED", "FAILED")
    val PUBLISH_STATUSES = setOf("PUBLISHED")
    val ROLLBACK_STATUSES = setOf("ROLLED_BACK")

    private fun String?.trimOrNull(): String? = this?.trim()?.ifEmpty { null }

    private fun String?.normalized(): String = this?.trim()?.uppercase().orEmpty()
  }

  private fun required(
    value: String?,
    code: String,
    max: Int,
  ): String {
    val text = value.trimOrNull() ?: throw IllegalArgumentException(code)
    require(text.length <= max) { code }
    return text
  }

  private fun optional(
    value: String?,
    code: String,
    max: Int,
  ): String? {
    val text = value.trimOrNull() ?: return null
    require(text.length <= max) { code }
    return text
  }

  private fun publishEvent(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "designer",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }

  private fun recordPublish(
    hospitalId: UUID,
    artifactType: String,
    artifactCode: String,
    version: Int,
    actorId: UUID?,
    publishedAt: Instant,
    entityType: String,
    entityId: UUID?,
  ): DesignerPublishHistory {
    val saved =
      publishHistoryRepository.save(
        DesignerPublishHistory(
          hospitalId = hospitalId,
          artifactType = artifactType,
          artifactCode = artifactCode,
          status = "PUBLISHED",
          publishedBy = actorId,
          publishedAt = publishedAt,
          version = version,
        ),
      )
    publishEvent(
      eventType = "designer.artifact_published",
      entityType = entityType,
      entityId = entityId ?: saved.id,
      hospitalId = hospitalId,
      payload =
        mapOf(
          "publishHistoryId" to saved.id,
          "artifactType" to artifactType,
          "artifactCode" to artifactCode,
          "version" to version,
          "status" to "PUBLISHED",
          "publishedBy" to actorId,
          "publishedAt" to publishedAt,
          "location" to "DESIGNER",
        ),
    )
    return saved
  }

  // --- Forms ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun forms(
    hospitalId: UUID,
    status: String?,
  ): List<DesignerFormDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in DEFINITION_STATUSES) { "DESIGNER_FORM_STATUS_INVALID" }
    return formRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { DesignerFormDto.from(it) }
  }

  @Transactional
  fun createForm(
    hospitalId: UUID,
    req: DesignerFormRequest,
  ): DesignerFormDto {
    val saved =
      formRepository.save(
        DesignerFormDesign(
          hospitalId = hospitalId,
          formCode = required(req.formCode, "DESIGNER_FORM_CODE_INVALID", 80),
          name = required(req.name, "DESIGNER_FORM_NAME_INVALID", 200),
          layoutJson = optional(req.layoutJson, "DESIGNER_FORM_LAYOUT_INVALID", 20000),
        ),
      )
    return DesignerFormDto.from(saved)
  }

  @Transactional
  fun updateFormStatus(
    id: UUID,
    hospitalId: UUID,
    req: DesignerStatusRequest,
  ): DesignerFormDto {
    val status = req.status.normalized()
    require(status in DEFINITION_STATUSES) { "DESIGNER_FORM_STATUS_INVALID" }
    val entity =
      formRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DESIGNER_FORM_NOT_FOUND")
    entity.status = status
    return DesignerFormDto.from(formRepository.save(entity))
  }

  // --- Fields --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun fields(
    hospitalId: UUID,
    status: String?,
    formId: UUID?,
  ): List<DesignerFieldDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in FIELD_STATUSES) { "DESIGNER_FIELD_STATUS_INVALID" }
    return fieldRepository
      .findByHospitalIdOrderByPositionAscCreatedAtDesc(hospitalId)
      .filter { formId == null || it.formId == formId }
      .filter { st == null || it.status == st }
      .map { DesignerFieldDto.from(it) }
  }

  @Transactional
  fun createField(
    hospitalId: UUID,
    req: DesignerFieldRequest,
  ): DesignerFieldDto {
    req.formId?.let {
      formRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("DESIGNER_FIELD_FORM_NOT_FOUND")
    }
    val position = req.position ?: 0
    require(position >= 0) { "DESIGNER_FIELD_POSITION_INVALID" }
    val saved =
      fieldRepository.save(
        DesignerFormField(
          hospitalId = hospitalId,
          formId = req.formId,
          fieldKey = required(req.fieldKey, "DESIGNER_FIELD_KEY_INVALID", 80),
          label = required(req.label, "DESIGNER_FIELD_LABEL_INVALID", 200),
          fieldType = required(req.fieldType, "DESIGNER_FIELD_TYPE_INVALID", 40).uppercase(),
          required = req.required ?: false,
          position = position,
        ),
      )
    return DesignerFieldDto.from(saved)
  }

  @Transactional
  fun updateFieldStatus(
    id: UUID,
    hospitalId: UUID,
    req: DesignerStatusRequest,
  ): DesignerFieldDto {
    val status = req.status.normalized()
    require(status in FIELD_STATUSES) { "DESIGNER_FIELD_STATUS_INVALID" }
    val entity =
      fieldRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DESIGNER_FIELD_NOT_FOUND")
    entity.status = status
    return DesignerFieldDto.from(fieldRepository.save(entity))
  }

  // --- Rules ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun rules(
    hospitalId: UUID,
    status: String?,
  ): List<DesignerRuleDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in DEFINITION_STATUSES) { "DESIGNER_RULE_STATUS_INVALID" }
    return ruleRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { DesignerRuleDto.from(it) }
  }

  @Transactional
  fun createRule(
    hospitalId: UUID,
    req: DesignerRuleRequest,
  ): DesignerRuleDto {
    val saved =
      ruleRepository.save(
        DesignerRuleDesign(
          hospitalId = hospitalId,
          ruleCode = required(req.ruleCode, "DESIGNER_RULE_CODE_INVALID", 80),
          name = required(req.name, "DESIGNER_RULE_NAME_INVALID", 200),
          expression = optional(req.expression, "DESIGNER_RULE_EXPRESSION_INVALID", 4000),
        ),
      )
    return DesignerRuleDto.from(saved)
  }

  @Transactional
  fun updateRuleStatus(
    id: UUID,
    hospitalId: UUID,
    req: DesignerStatusRequest,
  ): DesignerRuleDto {
    val status = req.status.normalized()
    require(status in DEFINITION_STATUSES) { "DESIGNER_RULE_STATUS_INVALID" }
    val entity =
      ruleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DESIGNER_RULE_NOT_FOUND")
    entity.status = status
    return DesignerRuleDto.from(ruleRepository.save(entity))
  }

  // --- Prints --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun prints(
    hospitalId: UUID,
    status: String?,
  ): List<DesignerPrintDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in DEFINITION_STATUSES) { "DESIGNER_PRINT_STATUS_INVALID" }
    return printRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { DesignerPrintDto.from(it) }
  }

  @Transactional
  fun createPrint(
    hospitalId: UUID,
    req: DesignerPrintRequest,
  ): DesignerPrintDto {
    val paperSize = optional(req.paperSize, "DESIGNER_PRINT_PAPER_SIZE_INVALID", 20)?.uppercase() ?: "A4"
    val saved =
      printRepository.save(
        DesignerPrintLayout(
          hospitalId = hospitalId,
          layoutCode = required(req.layoutCode, "DESIGNER_PRINT_CODE_INVALID", 80),
          name = required(req.name, "DESIGNER_PRINT_NAME_INVALID", 200),
          htmlTemplate = optional(req.htmlTemplate, "DESIGNER_PRINT_TEMPLATE_INVALID", 50000),
          paperSize = paperSize,
        ),
      )
    return DesignerPrintDto.from(saved)
  }

  @Transactional
  fun updatePrintStatus(
    id: UUID,
    hospitalId: UUID,
    req: DesignerStatusRequest,
  ): DesignerPrintDto {
    val status = req.status.normalized()
    require(status in DEFINITION_STATUSES) { "DESIGNER_PRINT_STATUS_INVALID" }
    val entity =
      printRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DESIGNER_PRINT_NOT_FOUND")
    entity.status = status
    return DesignerPrintDto.from(printRepository.save(entity))
  }

  // --- Workflows -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun workflows(
    hospitalId: UUID,
    status: String?,
  ): List<DesignerWorkflowDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in DEFINITION_STATUSES) { "DESIGNER_WORKFLOW_STATUS_INVALID" }
    return workflowRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { DesignerWorkflowDto.from(it) }
  }

  @Transactional
  fun createWorkflow(
    hospitalId: UUID,
    req: DesignerWorkflowRequest,
  ): DesignerWorkflowDto {
    val saved =
      workflowRepository.save(
        DesignerWorkflowGraph(
          hospitalId = hospitalId,
          graphCode = required(req.graphCode, "DESIGNER_WORKFLOW_CODE_INVALID", 80),
          name = required(req.name, "DESIGNER_WORKFLOW_NAME_INVALID", 200),
          nodesJson = optional(req.nodesJson, "DESIGNER_WORKFLOW_NODES_INVALID", 50000),
          edgesJson = optional(req.edgesJson, "DESIGNER_WORKFLOW_EDGES_INVALID", 50000),
        ),
      )
    return DesignerWorkflowDto.from(saved)
  }

  @Transactional
  fun updateWorkflowStatus(
    id: UUID,
    hospitalId: UUID,
    req: DesignerStatusRequest,
  ): DesignerWorkflowDto {
    val status = req.status.normalized()
    require(status in DEFINITION_STATUSES) { "DESIGNER_WORKFLOW_STATUS_INVALID" }
    val entity =
      workflowRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DESIGNER_WORKFLOW_NOT_FOUND")
    entity.status = status
    return DesignerWorkflowDto.from(workflowRepository.save(entity))
  }

  // --- Versions ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun versions(
    hospitalId: UUID,
    status: String?,
    artifactType: String?,
    artifactCode: String?,
  ): List<DesignerVersionDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in VERSION_STATUSES) { "DESIGNER_VERSION_STATUS_INVALID" }
    val type = artifactType.trimOrNull()?.uppercase()
    val code = artifactCode.trimOrNull()
    return versionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.artifactType == type }
      .filter { code == null || it.artifactCode.contains(code, ignoreCase = true) }
      .map { DesignerVersionDto.from(it) }
  }

  @Transactional
  fun createVersion(
    hospitalId: UUID,
    req: DesignerVersionRequest,
  ): DesignerVersionDto {
    val version = req.version ?: 1
    require(version >= 1) { "DESIGNER_VERSION_NUMBER_INVALID" }
    val saved =
      versionRepository.save(
        DesignerVersion(
          hospitalId = hospitalId,
          artifactType = required(req.artifactType, "DESIGNER_VERSION_ARTIFACT_TYPE_INVALID", 40).uppercase(),
          artifactCode = required(req.artifactCode, "DESIGNER_VERSION_ARTIFACT_CODE_INVALID", 80),
          version = version,
        ),
      )
    return DesignerVersionDto.from(saved)
  }

  @Transactional
  fun updateVersionStatus(
    id: UUID,
    hospitalId: UUID,
    req: DesignerStatusRequest,
    actorId: UUID?,
  ): DesignerVersionDto {
    val status = req.status.normalized()
    require(status in VERSION_STATUSES) { "DESIGNER_VERSION_STATUS_INVALID" }
    val entity =
      versionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DESIGNER_VERSION_NOT_FOUND")
    val artifactVersion = entity.version
    val now = Instant.now()
    entity.status = status
    if (status == "PUBLISHED") {
      entity.publishedBy = actorId ?: entity.publishedBy
      entity.publishedAt = now
    }
    val saved = versionRepository.save(entity)
    when (status) {
      "PUBLISHED" -> {
        recordPublish(
          hospitalId = hospitalId,
          artifactType = saved.artifactType,
          artifactCode = saved.artifactCode,
          version = artifactVersion,
          actorId = saved.publishedBy,
          publishedAt = saved.publishedAt ?: now,
          entityType = "designer_version",
          entityId = saved.id,
        )
      }

      "ROLLED_BACK" -> {
        publishEvent(
          eventType = "designer.artifact_rolled_back",
          entityType = "designer_version",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "versionId" to saved.id,
              "artifactType" to saved.artifactType,
              "artifactCode" to saved.artifactCode,
              "fromVersion" to artifactVersion,
              "toVersion" to artifactVersion,
              "status" to "ROLLED_BACK",
              "rolledBackBy" to actorId,
              "location" to "DESIGNER",
            ),
        )
      }
    }
    return DesignerVersionDto.from(saved)
  }

  // --- Previews ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun previews(
    hospitalId: UUID,
    status: String?,
    artifactType: String?,
    artifactCode: String?,
  ): List<DesignerPreviewDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in PREVIEW_STATUSES) { "DESIGNER_PREVIEW_STATUS_INVALID" }
    val type = artifactType.trimOrNull()?.uppercase()
    val code = artifactCode.trimOrNull()
    return previewRepository
      .findByHospitalIdOrderByRanAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.artifactType == type }
      .filter { code == null || it.artifactCode.contains(code, ignoreCase = true) }
      .map { DesignerPreviewDto.from(it) }
  }

  @Transactional
  fun createPreview(
    hospitalId: UUID,
    req: DesignerPreviewRequest,
  ): DesignerPreviewDto {
    val status = req.status.trimOrNull()?.uppercase() ?: "COMPLETED"
    require(status in PREVIEW_STATUSES) { "DESIGNER_PREVIEW_STATUS_INVALID" }
    val saved =
      previewRepository.save(
        DesignerPreviewRun(
          hospitalId = hospitalId,
          artifactType = required(req.artifactType, "DESIGNER_PREVIEW_ARTIFACT_TYPE_INVALID", 40).uppercase(),
          artifactCode = required(req.artifactCode, "DESIGNER_PREVIEW_ARTIFACT_CODE_INVALID", 80),
          inputJson = optional(req.inputJson, "DESIGNER_PREVIEW_INPUT_INVALID", 50000),
          outputJson = optional(req.outputJson, "DESIGNER_PREVIEW_OUTPUT_INVALID", 50000),
          status = status,
          ranAt = Instant.now(),
        ),
      )
    return DesignerPreviewDto.from(saved)
  }

  // --- Publish history -----------------------------------------------------
  @Transactional(readOnly = true)
  fun publishHistory(
    hospitalId: UUID,
    status: String?,
    artifactType: String?,
    artifactCode: String?,
  ): List<DesignerPublishHistoryDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in PUBLISH_STATUSES) { "DESIGNER_PUBLISH_STATUS_INVALID" }
    val type = artifactType.trimOrNull()?.uppercase()
    val code = artifactCode.trimOrNull()
    return publishHistoryRepository
      .findByHospitalIdOrderByPublishedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.artifactType == type }
      .filter { code == null || it.artifactCode.contains(code, ignoreCase = true) }
      .map { DesignerPublishHistoryDto.from(it) }
  }

  @Transactional
  fun createPublishHistory(
    hospitalId: UUID,
    req: DesignerPublishHistoryRequest,
    actorId: UUID?,
  ): DesignerPublishHistoryDto {
    val version = req.version ?: throw IllegalArgumentException("DESIGNER_PUBLISH_VERSION_INVALID")
    require(version >= 1) { "DESIGNER_PUBLISH_VERSION_INVALID" }
    val saved =
      recordPublish(
        hospitalId = hospitalId,
        artifactType = required(req.artifactType, "DESIGNER_PUBLISH_ARTIFACT_TYPE_INVALID", 40).uppercase(),
        artifactCode = required(req.artifactCode, "DESIGNER_PUBLISH_ARTIFACT_CODE_INVALID", 80),
        version = version,
        actorId = req.publishedBy ?: actorId,
        publishedAt = req.publishedAt ?: Instant.now(),
        entityType = "publish_history",
        entityId = null,
      )
    return DesignerPublishHistoryDto.from(saved)
  }

  // --- Rollbacks -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun rollbacks(
    hospitalId: UUID,
    status: String?,
    artifactType: String?,
    artifactCode: String?,
  ): List<DesignerRollbackDto> {
    val st = status.trimOrNull()?.uppercase()
    if (st != null) require(st in ROLLBACK_STATUSES) { "DESIGNER_ROLLBACK_STATUS_INVALID" }
    val type = artifactType.trimOrNull()?.uppercase()
    val code = artifactCode.trimOrNull()
    return rollbackHistoryRepository
      .findByHospitalIdOrderByRolledBackAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.artifactType == type }
      .filter { code == null || it.artifactCode.contains(code, ignoreCase = true) }
      .map { DesignerRollbackDto.from(it) }
  }

  @Transactional
  fun createRollback(
    hospitalId: UUID,
    req: DesignerRollbackRequest,
    actorId: UUID?,
  ): DesignerRollbackDto {
    val fromVersion = req.fromVersion ?: throw IllegalArgumentException("DESIGNER_ROLLBACK_FROM_VERSION_INVALID")
    val toVersion = req.toVersion ?: throw IllegalArgumentException("DESIGNER_ROLLBACK_TO_VERSION_INVALID")
    require(fromVersion >= 1) { "DESIGNER_ROLLBACK_FROM_VERSION_INVALID" }
    require(toVersion >= 1) { "DESIGNER_ROLLBACK_TO_VERSION_INVALID" }
    val actor = req.rolledBackBy ?: actorId
    val rolledBackAt = req.rolledBackAt ?: Instant.now()
    val saved =
      rollbackHistoryRepository.save(
        DesignerRollbackHistory(
          hospitalId = hospitalId,
          artifactType = required(req.artifactType, "DESIGNER_ROLLBACK_ARTIFACT_TYPE_INVALID", 40).uppercase(),
          artifactCode = required(req.artifactCode, "DESIGNER_ROLLBACK_ARTIFACT_CODE_INVALID", 80),
          fromVersion = fromVersion,
          toVersion = toVersion,
          status = "ROLLED_BACK",
          rolledBackBy = actor,
          rolledBackAt = rolledBackAt,
        ),
      )
    publishEvent(
      eventType = "designer.artifact_rolled_back",
      entityType = "rollback_history",
      entityId = saved.id,
      hospitalId = hospitalId,
      payload =
        mapOf(
          "rollbackId" to saved.id,
          "artifactType" to saved.artifactType,
          "artifactCode" to saved.artifactCode,
          "fromVersion" to saved.fromVersion,
          "toVersion" to saved.toVersion,
          "status" to saved.status,
          "rolledBackBy" to actor,
          "rolledBackAt" to rolledBackAt,
          "location" to "DESIGNER",
        ),
    )
    return DesignerRollbackDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val forms = formRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val fields = fieldRepository.findByHospitalIdOrderByPositionAscCreatedAtDesc(hospitalId)
    val rules = ruleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val prints = printRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val workflows = workflowRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val versions = versionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val previews = previewRepository.findByHospitalIdOrderByRanAtDesc(hospitalId)
    val publishHistory = publishHistoryRepository.findByHospitalIdOrderByPublishedAtDesc(hospitalId)
    val rollbacks = rollbackHistoryRepository.findByHospitalIdOrderByRolledBackAtDesc(hospitalId)
    return mapOf(
      "forms" to forms.size,
      "activeForms" to forms.count { it.status == "ACTIVE" },
      "fields" to fields.size,
      "activeFields" to fields.count { it.status == "ACTIVE" },
      "rules" to rules.size,
      "activeRules" to rules.count { it.status == "ACTIVE" },
      "prints" to prints.size,
      "activePrints" to prints.count { it.status == "ACTIVE" },
      "workflows" to workflows.size,
      "activeWorkflows" to workflows.count { it.status == "ACTIVE" },
      "versions" to versions.size,
      "publishedVersions" to versions.count { it.status == "PUBLISHED" },
      "previews" to previews.size,
      "completedPreviews" to previews.count { it.status == "COMPLETED" },
      "publishHistory" to publishHistory.size,
      "rollbacks" to rollbacks.size,
    )
  }
}
