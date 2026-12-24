package com.squamed.core.patientengage.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.patientengage.api.ActiveRequest
import com.squamed.core.patientengage.api.CampaignRequest
import com.squamed.core.patientengage.api.CampaignRunResultDto
import com.squamed.core.patientengage.api.CampaignStatusRequest
import com.squamed.core.patientengage.api.DeliveryRequest
import com.squamed.core.patientengage.api.EngagementCampaignDto
import com.squamed.core.patientengage.api.EngagementMessageDto
import com.squamed.core.patientengage.api.FeedbackRequest
import com.squamed.core.patientengage.api.FeedbackResponseDto
import com.squamed.core.patientengage.api.FeedbackStatusRequest
import com.squamed.core.patientengage.api.MessageTemplateDto
import com.squamed.core.patientengage.api.PatientPreferenceDto
import com.squamed.core.patientengage.api.PreferenceRequest
import com.squamed.core.patientengage.api.SendMessageRequest
import com.squamed.core.patientengage.api.TemplateRequest
import com.squamed.core.patientengage.domain.EngagementCampaign
import com.squamed.core.patientengage.domain.EngagementMessage
import com.squamed.core.patientengage.domain.FeedbackResponse
import com.squamed.core.patientengage.domain.MessageTemplate
import com.squamed.core.patientengage.domain.PatientPreference
import com.squamed.core.patientengage.repository.EngagementCampaignRepository
import com.squamed.core.patientengage.repository.EngagementMessageRepository
import com.squamed.core.patientengage.repository.FeedbackResponseRepository
import com.squamed.core.patientengage.repository.MessageTemplateRepository
import com.squamed.core.patientengage.repository.PatientPreferenceRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID
import kotlin.math.roundToLong

@Service
class PatientEngageService(
  private val templateRepository: MessageTemplateRepository,
  private val campaignRepository: EngagementCampaignRepository,
  private val messageRepository: EngagementMessageRepository,
  private val preferenceRepository: PatientPreferenceRepository,
  private val feedbackRepository: FeedbackResponseRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
  private val objectMapper: ObjectMapper,
) {
  companion object {
    val CHANNELS = setOf("WHATSAPP", "SMS", "IVR", "EMAIL")
    val CATEGORIES = setOf("APPOINTMENT", "REMINDER", "PAYMENT", "REPORT", "FEEDBACK", "EDUCATION")
    val CAMPAIGN_STATUSES = setOf("DRAFT", "SCHEDULED", "RUNNING", "COMPLETED", "CANCELLED")
    val MESSAGE_STATUSES = setOf("QUEUED", "SENT", "FAILED", "DELIVERED", "READ", "OPTED_OUT")
    val DELIVERY_STATUSES = setOf("DELIVERED", "READ", "FAILED")
    val FEEDBACK_STATUSES = setOf("NEW", "ACKNOWLEDGED", "CLOSED")
    private val KEY_PATTERN = Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,79}$")
    private val LANGUAGE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")
    private val PLACEHOLDER = Regex("\\{\\{\\s*([A-Za-z0-9_.]+)\\s*\\}\\}")
    private const val MAX_CAMPAIGN_RECIPIENTS = 100
  }

  // --- Templates ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun templates(
    hospitalId: UUID,
    channel: String?,
    category: String?,
    language: String?,
  ): List<MessageTemplateDto> {
    val ch = channel?.trim()?.uppercase()?.ifEmpty { null }
    val cat = category?.trim()?.uppercase()?.ifEmpty { null }
    val lang = language?.trim()?.lowercase()?.ifEmpty { null }
    return templateRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { ch == null || it.channel == ch }
      .filter { cat == null || it.category == cat }
      .filter { lang == null || it.languageCode.equals(lang, ignoreCase = true) }
      .map { MessageTemplateDto.from(it) }
  }

  @Transactional
  fun createTemplate(
    hospitalId: UUID,
    req: TemplateRequest,
  ): MessageTemplateDto {
    val key = req.templateKey?.trim().orEmpty()
    require(KEY_PATTERN.matches(key)) { "PATIENTENGAGE_TEMPLATE_KEY_INVALID" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 200) { "PATIENTENGAGE_TEMPLATE_NAME_INVALID" }
    val channel =
      req.channel
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(channel in CHANNELS) { "PATIENTENGAGE_CHANNEL_INVALID" }
    val category =
      req.category
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(category in CATEGORIES) { "PATIENTENGAGE_CATEGORY_INVALID" }
    val language =
      req.languageCode
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "en"
    require(LANGUAGE_PATTERN.matches(language)) { "PATIENTENGAGE_LANGUAGE_INVALID" }
    val body = req.body?.trim().orEmpty()
    require(body.isNotEmpty()) { "PATIENTENGAGE_TEMPLATE_BODY_REQUIRED" }
    val dlt =
      req.dltTemplateId
        ?.trim()
        ?.take(80)
        ?.ifEmpty { null }
    require(
      templateRepository.findByHospitalIdAndTemplateKeyAndLanguageCode(hospitalId, key, language) == null,
    ) { "PATIENTENGAGE_TEMPLATE_DUPLICATE" }
    val saved =
      templateRepository.save(
        MessageTemplate(
          hospitalId = hospitalId,
          templateKey = key,
          name = name,
          channel = channel,
          category = category,
          languageCode = language,
          dltTemplateId = dlt,
          body = body,
          variables = req.variables?.deepCopy() ?: objectMapper.createArrayNode(),
          isActive = req.isActive ?: true,
        ),
      )
    return MessageTemplateDto.from(saved)
  }

  @Transactional
  fun updateTemplate(
    id: UUID,
    hospitalId: UUID,
    req: TemplateRequest,
  ): MessageTemplateDto {
    val template = findTemplate(id, hospitalId)
    req.templateKey?.let {
      val key = it.trim()
      require(KEY_PATTERN.matches(key)) { "PATIENTENGAGE_TEMPLATE_KEY_INVALID" }
      template.templateKey = key
    }
    req.name?.let {
      val name = it.trim()
      require(name.isNotEmpty() && name.length <= 200) { "PATIENTENGAGE_TEMPLATE_NAME_INVALID" }
      template.name = name
    }
    req.channel?.let {
      val channel = it.trim().uppercase()
      require(channel in CHANNELS) { "PATIENTENGAGE_CHANNEL_INVALID" }
      template.channel = channel
    }
    req.category?.let {
      val category = it.trim().uppercase()
      require(category in CATEGORIES) { "PATIENTENGAGE_CATEGORY_INVALID" }
      template.category = category
    }
    req.languageCode?.let {
      val language = it.trim().lowercase()
      require(LANGUAGE_PATTERN.matches(language)) { "PATIENTENGAGE_LANGUAGE_INVALID" }
      template.languageCode = language
    }
    req.dltTemplateId?.let { template.dltTemplateId = it.trim().take(80).ifEmpty { null } }
    req.body?.let {
      val body = it.trim()
      require(body.isNotEmpty()) { "PATIENTENGAGE_TEMPLATE_BODY_REQUIRED" }
      template.body = body
    }
    req.variables?.let { template.variables = it.deepCopy() }
    req.isActive?.let { template.isActive = it }
    val duplicate =
      templateRepository.findByHospitalIdAndTemplateKeyAndLanguageCode(
        hospitalId,
        template.templateKey,
        template.languageCode,
      )
    require(duplicate == null || duplicate.id == template.id) { "PATIENTENGAGE_TEMPLATE_DUPLICATE" }
    return MessageTemplateDto.from(templateRepository.save(template))
  }

  @Transactional
  fun setTemplateActive(
    id: UUID,
    hospitalId: UUID,
    req: ActiveRequest,
  ): MessageTemplateDto {
    val active = req.isActive ?: throw IllegalArgumentException("PATIENTENGAGE_ACTIVE_FLAG_REQUIRED")
    val template = findTemplate(id, hospitalId)
    template.isActive = active
    return MessageTemplateDto.from(templateRepository.save(template))
  }

  private fun findTemplate(
    id: UUID,
    hospitalId: UUID,
  ): MessageTemplate =
    templateRepository.findByIdAndHospitalId(id, hospitalId)
      ?: throw IllegalArgumentException("PATIENTENGAGE_TEMPLATE_NOT_FOUND")

  // --- Preferences ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun preferences(
    hospitalId: UUID,
    patientId: UUID?,
  ): List<PatientPreferenceDto> =
    if (patientId != null) {
      listOfNotNull(preferenceRepository.findByHospitalIdAndPatientId(hospitalId, patientId)).map { PatientPreferenceDto.from(it) }
    } else {
      preferenceRepository.findByHospitalIdOrderByUpdatedAtDesc(hospitalId).map { PatientPreferenceDto.from(it) }
    }

  @Transactional
  fun upsertPreference(
    hospitalId: UUID,
    req: PreferenceRequest,
  ): PatientPreferenceDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PATIENTENGAGE_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val existing = preferenceRepository.findByHospitalIdAndPatientId(hospitalId, patientId)
    val preference = existing ?: PatientPreference(hospitalId = hospitalId, patientId = patientId)
    req.preferredLanguage?.let {
      val language = it.trim().lowercase()
      require(LANGUAGE_PATTERN.matches(language)) { "PATIENTENGAGE_LANGUAGE_INVALID" }
      preference.preferredLanguage = language
    }
    req.preferredChannel?.let {
      val channel = it.trim().uppercase()
      require(channel in CHANNELS) { "PATIENTENGAGE_CHANNEL_INVALID" }
      preference.preferredChannel = channel
    }
    req.whatsappOptIn?.let { preference.whatsappOptIn = it }
    req.smsOptIn?.let { preference.smsOptIn = it }
    req.ivrOptIn?.let { preference.ivrOptIn = it }
    req.dnd?.let { preference.dnd = it }
    return PatientPreferenceDto.from(preferenceRepository.save(preference))
  }

  // --- Campaigns ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun campaigns(
    hospitalId: UUID,
    status: String?,
  ): List<EngagementCampaignDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CAMPAIGN_STATUSES) { "PATIENTENGAGE_CAMPAIGN_STATUS_INVALID" }
    return campaignRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { EngagementCampaignDto.from(it) }
  }

  @Transactional
  fun createCampaign(
    hospitalId: UUID,
    req: CampaignRequest,
  ): EngagementCampaignDto {
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 200) { "PATIENTENGAGE_CAMPAIGN_NAME_INVALID" }
    val channel =
      req.channel
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(channel in CHANNELS) { "PATIENTENGAGE_CHANNEL_INVALID" }
    val category =
      req.category
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(category in CATEGORIES) { "PATIENTENGAGE_CATEGORY_INVALID" }
    val templateKey = req.templateKey?.trim().orEmpty()
    require(templateKey.isNotEmpty()) { "PATIENTENGAGE_TEMPLATE_KEY_REQUIRED" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: if (req.scheduledAt != null) "SCHEDULED" else "DRAFT"
    require(status == "DRAFT" || status == "SCHEDULED") { "PATIENTENGAGE_CAMPAIGN_STATUS_INVALID" }
    val filter = req.targetFilter?.deepCopy() ?: objectMapper.createObjectNode()
    require(filter.isObject) { "PATIENTENGAGE_TARGET_FILTER_INVALID" }
    val notes =
      req.notes
        ?.trim()
        ?.take(600)
        ?.ifEmpty { null }
    val saved =
      campaignRepository.save(
        EngagementCampaign(
          hospitalId = hospitalId,
          name = name,
          channel = channel,
          category = category,
          templateKey = templateKey,
          targetFilter = filter,
          status = status,
          scheduledAt = req.scheduledAt,
          notes = notes,
        ),
      )
    return EngagementCampaignDto.from(saved)
  }

  @Transactional
  fun updateCampaignStatus(
    id: UUID,
    hospitalId: UUID,
    req: CampaignStatusRequest,
  ): EngagementCampaignDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CAMPAIGN_STATUSES) { "PATIENTENGAGE_CAMPAIGN_STATUS_INVALID" }
    val campaign = findCampaign(id, hospitalId)
    val now = Instant.now()
    campaign.status = status
    if (status == "RUNNING" && campaign.startedAt == null) campaign.startedAt = now
    if (status == "COMPLETED" || status == "CANCELLED") campaign.completedAt = now
    return EngagementCampaignDto.from(campaignRepository.save(campaign))
  }

  @Transactional
  fun runCampaign(
    id: UUID,
    hospitalId: UUID,
  ): CampaignRunResultDto {
    val campaign = findCampaign(id, hospitalId)
    require(campaign.status == "DRAFT" || campaign.status == "SCHEDULED") { "PATIENTENGAGE_CAMPAIGN_NOT_RUNNABLE" }
    val templates =
      templateRepository.findByHospitalIdAndTemplateKeyOrderByIsActiveDescLanguageCodeAsc(hospitalId, campaign.templateKey)
    require(templates.isNotEmpty()) { "PATIENTENGAGE_TEMPLATE_NOT_FOUND" }
    val activeTemplates = templates.filter { it.isActive }
    require(activeTemplates.isNotEmpty()) { "PATIENTENGAGE_TEMPLATE_INACTIVE" }
    campaign.status = "RUNNING"
    campaign.startedAt = Instant.now()
    campaignRepository.save(campaign)

    val targetIds = targetPatientIds(campaign.targetFilter, hospitalId)
    var queued = 0
    var failed = 0
    for (patientId in targetIds) {
      val patient = patientRecordRepository.findById(patientId).orElse(null)
      if (patient == null || (patient.hospitalId != null && patient.hospitalId != hospitalId)) {
        failed += 1
        continue
      }
      val preference = preferenceRepository.findByHospitalIdAndPatientId(hospitalId, patientId)
      val language = preference?.preferredLanguage ?: "en"
      val template = pickTemplate(activeTemplates, language)
      if (template == null) {
        failed += 1
        continue
      }
      val body = render(template.body, variablesFor(patient, emptyMap()))
      val optedOut = isOptedOut(preference, campaign.channel)
      val message =
        EngagementMessage(
          hospitalId = hospitalId,
          campaignId = campaign.id,
          patientId = patientId,
          channel = campaign.channel,
          recipientAddress = addressFor(patient, campaign.channel),
          languageCode = template.languageCode,
          templateKey = template.templateKey,
          body = body,
          status = if (optedOut) "OPTED_OUT" else "QUEUED",
          scheduledAt = campaign.scheduledAt,
          errorMessage = if (optedOut) "Recipient opted out" else null,
        )
      messageRepository.save(message)
      if (optedOut) failed += 1 else queued += 1
    }
    campaign.totalRecipients = targetIds.size
    campaign.sentCount = queued
    campaign.failedCount = failed
    campaign.status = "COMPLETED"
    campaign.completedAt = Instant.now()
    val saved = campaignRepository.save(campaign)
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "patientengage.campaign_run",
        occurredAt = Instant.now(),
        source = "patientengage",
        entityType = "engagement_campaign",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "campaignId" to saved.id,
            "name" to saved.name,
            "channel" to saved.channel,
            "totalRecipients" to saved.totalRecipients,
            "sentCount" to saved.sentCount,
            "failedCount" to saved.failedCount,
          ),
      ),
    )
    return CampaignRunResultDto(
      campaign = EngagementCampaignDto.from(saved),
      attempted = targetIds.size,
      queued = queued,
      failed = failed,
    )
  }

  private fun targetPatientIds(
    filter: JsonNode,
    hospitalId: UUID,
  ): List<UUID> {
    val rawIds =
      filter.get("patientIds")?.takeIf { it.isArray }?.mapNotNull { node ->
        runCatching { UUID.fromString(node.asText().trim()) }.getOrNull()
      }
    if (!rawIds.isNullOrEmpty()) return rawIds.distinct().take(MAX_CAMPAIGN_RECIPIENTS)
    return patientRecordRepository.findByHospitalId(hospitalId).mapNotNull { it.id }.take(MAX_CAMPAIGN_RECIPIENTS)
  }

  private fun findCampaign(
    id: UUID,
    hospitalId: UUID,
  ): EngagementCampaign =
    campaignRepository.findByIdAndHospitalId(id, hospitalId)
      ?: throw IllegalArgumentException("PATIENTENGAGE_CAMPAIGN_NOT_FOUND")

  // --- Messages -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun messages(
    hospitalId: UUID,
    campaignId: UUID?,
    patientId: UUID?,
    status: String?,
  ): List<EngagementMessageDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in MESSAGE_STATUSES) { "PATIENTENGAGE_MESSAGE_STATUS_INVALID" }
    return messageRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { campaignId == null || it.campaignId == campaignId }
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .take(200)
      .map { EngagementMessageDto.from(it) }
  }

  @Transactional
  fun sendMessage(
    hospitalId: UUID,
    req: SendMessageRequest,
  ): EngagementMessageDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PATIENTENGAGE_PATIENT_REQUIRED")
    val templateKey = req.templateKey?.trim().orEmpty()
    require(templateKey.isNotEmpty()) { "PATIENTENGAGE_TEMPLATE_KEY_REQUIRED" }
    val patient = findPatient(hospitalId, patientId)
    val preference = preferenceRepository.findByHospitalIdAndPatientId(hospitalId, patientId)
    val templates =
      templateRepository.findByHospitalIdAndTemplateKeyOrderByIsActiveDescLanguageCodeAsc(hospitalId, templateKey)
    require(templates.isNotEmpty()) { "PATIENTENGAGE_TEMPLATE_NOT_FOUND" }
    val activeTemplates = templates.filter { it.isActive }
    require(activeTemplates.isNotEmpty()) { "PATIENTENGAGE_TEMPLATE_INACTIVE" }
    val language =
      req.languageCode
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null }
        ?: preference?.preferredLanguage
        ?: "en"
    val template = pickTemplate(activeTemplates, language) ?: activeTemplates.first()
    val channel =
      req.channel
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null }
        ?: preference?.preferredChannel
        ?: template.channel
    require(channel in CHANNELS) { "PATIENTENGAGE_CHANNEL_INVALID" }
    val body = render(template.body, variablesFor(patient, req.variables ?: emptyMap()))
    val optedOut = isOptedOut(preference, channel)
    val now = Instant.now()
    val providerReference = if (optedOut) null else "MOCK-${UUID.randomUUID()}"
    val message =
      messageRepository.save(
        EngagementMessage(
          hospitalId = hospitalId,
          patientId = patientId,
          channel = channel,
          recipientAddress = addressFor(patient, channel),
          languageCode = template.languageCode,
          templateKey = template.templateKey,
          body = body,
          status = if (optedOut) "OPTED_OUT" else "SENT",
          providerReference = providerReference,
          sentAt = if (optedOut) null else now,
          errorMessage = if (optedOut) "Recipient opted out" else null,
        ),
      )
    if (!optedOut) {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "patientengage.message_sent",
          occurredAt = Instant.now(),
          source = "patientengage",
          entityType = "engagement_message",
          entityId = message.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "messageId" to message.id,
              "patientId" to patientId,
              "channel" to channel,
              "templateKey" to template.templateKey,
              "status" to message.status,
              "providerReference" to providerReference,
              "location" to "PATIENT_ENGAGE",
            ),
        ),
      )
    }
    return EngagementMessageDto.from(message)
  }

  @Transactional
  fun updateDelivery(
    id: UUID,
    hospitalId: UUID,
    req: DeliveryRequest,
  ): EngagementMessageDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in DELIVERY_STATUSES) { "PATIENTENGAGE_DELIVERY_STATUS_INVALID" }
    val message =
      messageRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTENGAGE_MESSAGE_NOT_FOUND")
    val now = Instant.now()
    message.status = status
    when (status) {
      "DELIVERED" -> {
        message.deliveredAt = now
        message.errorMessage = null
      }

      "READ" -> {
        if (message.deliveredAt == null) message.deliveredAt = now
        message.errorMessage = null
      }

      "FAILED" -> {
        message.errorMessage = req.errorMessage
          ?.trim()
          ?.take(1000)
          ?.ifEmpty { null } ?: "DELIVERY_FAILED"
      }
    }
    req.providerReference
      ?.trim()
      ?.take(120)
      ?.ifEmpty { null }
      ?.let { message.providerReference = it }
    return EngagementMessageDto.from(messageRepository.save(message))
  }

  // --- Feedback -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun feedback(
    hospitalId: UUID,
    status: String?,
  ): List<FeedbackResponseDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in FEEDBACK_STATUSES) { "PATIENTENGAGE_FEEDBACK_STATUS_INVALID" }
    return feedbackRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { FeedbackResponseDto.from(it) }
  }

  @Transactional
  fun createFeedback(
    hospitalId: UUID,
    req: FeedbackRequest,
  ): FeedbackResponseDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    req.npsScore?.let { require(it in 0..10) { "PATIENTENGAGE_NPS_INVALID" } }
    req.rating?.let { require(it in 1..5) { "PATIENTENGAGE_RATING_INVALID" } }
    val saved =
      feedbackRepository.save(
        FeedbackResponse(
          hospitalId = hospitalId,
          patientId = req.patientId,
          encounterId = req.encounterId,
          npsScore = req.npsScore,
          rating = req.rating,
          comments =
            req.comments
              ?.trim()
              ?.take(2000)
              ?.ifEmpty { null },
          category =
            req.category
              ?.trim()
              ?.take(60)
              ?.ifEmpty { null },
          status = "NEW",
        ),
      )
    return FeedbackResponseDto.from(saved)
  }

  @Transactional
  fun updateFeedbackStatus(
    id: UUID,
    hospitalId: UUID,
    req: FeedbackStatusRequest,
  ): FeedbackResponseDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in FEEDBACK_STATUSES) { "PATIENTENGAGE_FEEDBACK_STATUS_INVALID" }
    val feedback =
      feedbackRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTENGAGE_FEEDBACK_NOT_FOUND")
    feedback.status = status
    return FeedbackResponseDto.from(feedbackRepository.save(feedback))
  }

  // --- Summary --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val templates = templateRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val campaigns = campaignRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val feedback = feedbackRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val npsScores = feedback.mapNotNull { it.npsScore }
    val ratings = feedback.mapNotNull { it.rating }
    return mapOf(
      "templates" to templates.size,
      "activeTemplates" to templates.count { it.isActive },
      "campaigns" to campaigns.size,
      "runningCampaigns" to campaigns.count { it.status == "RUNNING" },
      "queuedMessages" to messageRepository.countByHospitalIdAndStatus(hospitalId, "QUEUED"),
      "sentMessages" to messageRepository.countByHospitalIdAndStatus(hospitalId, "SENT"),
      "failedMessages" to messageRepository.countByHospitalIdAndStatus(hospitalId, "FAILED"),
      "deliveredMessages" to messageRepository.countByHospitalIdAndStatus(hospitalId, "DELIVERED"),
      "readMessages" to messageRepository.countByHospitalIdAndStatus(hospitalId, "READ"),
      "averageNps" to average(npsScores),
      "averageRating" to average(ratings),
      "openFeedback" to feedback.count { it.status != "CLOSED" },
      "totalFeedback" to feedback.size,
    )
  }

  // --- Helpers --------------------------------------------------------------
  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("PATIENTENGAGE_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "PATIENTENGAGE_PATIENT_NOT_FOUND" }
    return patient
  }

  private fun pickTemplate(
    templates: List<MessageTemplate>,
    language: String,
  ): MessageTemplate? =
    templates.firstOrNull { it.languageCode.equals(language, ignoreCase = true) }
      ?: templates.firstOrNull { it.languageCode.equals("en", ignoreCase = true) }
      ?: templates.firstOrNull()

  private fun isOptedOut(
    preference: PatientPreference?,
    channel: String,
  ): Boolean {
    if (preference == null) return false
    if (preference.dnd) return true
    return when (channel) {
      "WHATSAPP" -> !preference.whatsappOptIn
      "SMS" -> !preference.smsOptIn
      "IVR" -> !preference.ivrOptIn
      else -> false
    }
  }

  private fun addressFor(
    patient: PatientRecord,
    channel: String,
  ): String? =
    when (channel) {
      "EMAIL" -> patient.email?.trim()?.ifEmpty { null }
      else -> patient.phone?.trim()?.ifEmpty { null }
    }

  private fun variablesFor(
    patient: PatientRecord,
    extra: Map<String, Any?>,
  ): Map<String, Any?> =
    buildMap {
      put("patientName", listOfNotNull(patient.firstName, patient.lastName).joinToString(" ").trim())
      put("patientId", patient.id?.toString() ?: "")
      put("mrn", patient.mrn)
      put("phone", patient.phone ?: "")
      put("email", patient.email ?: "")
      putAll(extra)
    }

  private fun render(
    body: String,
    variables: Map<String, Any?>,
  ): String =
    PLACEHOLDER.replace(body) { match ->
      val key = match.groupValues[1]
      variables[key]?.toString() ?: ""
    }

  private fun average(values: List<Int>): Double? {
    if (values.isEmpty()) return null
    return ((values.sum().toDouble() / values.size) * 100).roundToLong() / 100.0
  }
}
