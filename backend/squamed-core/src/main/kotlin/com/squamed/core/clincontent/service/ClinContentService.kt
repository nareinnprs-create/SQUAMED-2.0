package com.squamed.core.clincontent.service

import com.squamed.core.clincontent.api.ClinContentApprovalDto
import com.squamed.core.clincontent.api.ClinContentApprovalRequest
import com.squamed.core.clincontent.api.ClinContentDischargeTemplateDto
import com.squamed.core.clincontent.api.ClinContentDischargeTemplateRequest
import com.squamed.core.clincontent.api.ClinContentEducationAssetDto
import com.squamed.core.clincontent.api.ClinContentEducationAssetRequest
import com.squamed.core.clincontent.api.ClinContentGuidelineDto
import com.squamed.core.clincontent.api.ClinContentGuidelineRequest
import com.squamed.core.clincontent.api.ClinContentNoteTemplateDto
import com.squamed.core.clincontent.api.ClinContentNoteTemplateRequest
import com.squamed.core.clincontent.api.ClinContentOrderPackDto
import com.squamed.core.clincontent.api.ClinContentOrderPackItemDto
import com.squamed.core.clincontent.api.ClinContentOrderPackItemRequest
import com.squamed.core.clincontent.api.ClinContentOrderPackRequest
import com.squamed.core.clincontent.api.ClinContentStatusRequest
import com.squamed.core.clincontent.api.ClinContentTranslationDto
import com.squamed.core.clincontent.api.ClinContentTranslationRequest
import com.squamed.core.clincontent.domain.ClinContentApproval
import com.squamed.core.clincontent.domain.ClinContentDischargeTemplate
import com.squamed.core.clincontent.domain.ClinContentGuideline
import com.squamed.core.clincontent.domain.ClinContentNoteTemplate
import com.squamed.core.clincontent.domain.ClinContentOrderPack
import com.squamed.core.clincontent.domain.ClinContentOrderPackItem
import com.squamed.core.clincontent.domain.ClinContentPatientEducationAsset
import com.squamed.core.clincontent.domain.ClinContentTranslation
import com.squamed.core.clincontent.repository.ClinContentApprovalRepository
import com.squamed.core.clincontent.repository.ClinContentDischargeTemplateRepository
import com.squamed.core.clincontent.repository.ClinContentGuidelineRepository
import com.squamed.core.clincontent.repository.ClinContentNoteTemplateRepository
import com.squamed.core.clincontent.repository.ClinContentOrderPackItemRepository
import com.squamed.core.clincontent.repository.ClinContentOrderPackRepository
import com.squamed.core.clincontent.repository.ClinContentPatientEducationAssetRepository
import com.squamed.core.clincontent.repository.ClinContentTranslationRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class ClinContentService(
  private val guidelineRepository: ClinContentGuidelineRepository,
  private val orderPackRepository: ClinContentOrderPackRepository,
  private val orderPackItemRepository: ClinContentOrderPackItemRepository,
  private val noteTemplateRepository: ClinContentNoteTemplateRepository,
  private val dischargeTemplateRepository: ClinContentDischargeTemplateRepository,
  private val educationAssetRepository: ClinContentPatientEducationAssetRepository,
  private val translationRepository: ClinContentTranslationRepository,
  private val approvalRepository: ClinContentApprovalRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val GUIDELINE_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    val ORDER_PACK_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    val PACK_ITEM_STATUSES = setOf("ACTIVE", "INACTIVE")
    val NOTE_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    val DISCHARGE_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    val EDUCATION_STATUSES = setOf("DRAFT", "PUBLISHED")
    val TRANSLATION_STATUSES = setOf("DRAFT", "ACTIVE")
    val APPROVAL_STATUSES = setOf("PENDING", "APPROVED", "REJECTED")
    private val LANGUAGE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")
  }

  // --- Guidelines ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun guidelines(
    hospitalId: UUID,
    status: String?,
    specialty: String?,
  ): List<ClinContentGuidelineDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in GUIDELINE_STATUSES) { "CLINCONTENT_GUIDELINE_STATUS_INVALID" }
    val spec = specialty?.trim()?.ifEmpty { null }
    return guidelineRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { spec == null || it.specialty.equals(spec, ignoreCase = true) }
      .map { ClinContentGuidelineDto.from(it) }
  }

  @Transactional
  fun createGuideline(
    hospitalId: UUID,
    req: ClinContentGuidelineRequest,
  ): ClinContentGuidelineDto {
    val code = required(req.guidelineCode, 80, "CLINCONTENT_GUIDELINE_CODE_INVALID")
    val title = required(req.title, 240, "CLINCONTENT_GUIDELINE_TITLE_INVALID")
    val saved =
      guidelineRepository.save(
        ClinContentGuideline(
          hospitalId = hospitalId,
          guidelineCode = code,
          title = title,
          sourceAuthority = optional(req.sourceAuthority, 160),
          specialty = optional(req.specialty, 120),
          languageCode = language(req.languageCode),
          summary = optional(req.summary, null),
        ),
      )
    return ClinContentGuidelineDto.from(saved)
  }

  @Transactional
  fun updateGuidelineStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinContentStatusRequest,
    approverId: UUID? = null,
  ): ClinContentGuidelineDto {
    val status = status(req.status, GUIDELINE_STATUSES, "CLINCONTENT_GUIDELINE_STATUS_INVALID")
    val guideline =
      guidelineRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINCONTENT_GUIDELINE_NOT_FOUND")
    val wasActive = guideline.status == "ACTIVE"
    guideline.status = status
    if (status == "ACTIVE") {
      guideline.approvedBy = guideline.approvedBy ?: approverId
      guideline.approvedAt = guideline.approvedAt ?: Instant.now()
    }
    val saved = guidelineRepository.save(guideline)
    if (status == "ACTIVE" && !wasActive) {
      publishEvent(
        eventType = "clincontent.guideline_activated",
        entityType = "clinical_guideline",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "guidelineId" to saved.id,
            "guidelineCode" to saved.guidelineCode,
            "title" to saved.title,
            "specialty" to saved.specialty,
            "status" to saved.status,
            "location" to "CLINICAL_CONTENT",
          ),
      )
    }
    return ClinContentGuidelineDto.from(saved)
  }

  // --- Order packs ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun orderPacks(
    hospitalId: UUID,
    status: String?,
  ): List<ClinContentOrderPackDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ORDER_PACK_STATUSES) { "CLINCONTENT_ORDER_PACK_STATUS_INVALID" }
    return orderPackRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ClinContentOrderPackDto.from(it) }
  }

  @Transactional
  fun createOrderPack(
    hospitalId: UUID,
    req: ClinContentOrderPackRequest,
  ): ClinContentOrderPackDto {
    val code = required(req.packCode, 80, "CLINCONTENT_ORDER_PACK_CODE_INVALID")
    val name = required(req.name, 200, "CLINCONTENT_ORDER_PACK_NAME_INVALID")
    val saved =
      orderPackRepository.save(
        ClinContentOrderPack(
          hospitalId = hospitalId,
          packCode = code,
          name = name,
          specialty = optional(req.specialty, 120),
        ),
      )
    return ClinContentOrderPackDto.from(saved)
  }

  @Transactional
  fun updateOrderPackStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinContentStatusRequest,
  ): ClinContentOrderPackDto {
    val status = status(req.status, ORDER_PACK_STATUSES, "CLINCONTENT_ORDER_PACK_STATUS_INVALID")
    val pack =
      orderPackRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINCONTENT_ORDER_PACK_NOT_FOUND")
    pack.status = status
    return ClinContentOrderPackDto.from(orderPackRepository.save(pack))
  }

  // --- Order pack items ----------------------------------------------------
  @Transactional(readOnly = true)
  fun orderPackItems(
    hospitalId: UUID,
    packId: UUID?,
    status: String?,
  ): List<ClinContentOrderPackItemDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PACK_ITEM_STATUSES) { "CLINCONTENT_PACK_ITEM_STATUS_INVALID" }
    return orderPackItemRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { packId == null || it.packId == packId }
      .filter { st == null || it.status == st }
      .map { ClinContentOrderPackItemDto.from(it) }
  }

  @Transactional
  fun createOrderPackItem(
    hospitalId: UUID,
    req: ClinContentOrderPackItemRequest,
  ): ClinContentOrderPackItemDto {
    req.packId?.let {
      orderPackRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("CLINCONTENT_ORDER_PACK_NOT_FOUND")
    }
    val orderType = required(req.orderType, 40, "CLINCONTENT_PACK_ITEM_TYPE_INVALID").uppercase()
    val itemName = required(req.itemName, 200, "CLINCONTENT_PACK_ITEM_NAME_INVALID")
    val saved =
      orderPackItemRepository.save(
        ClinContentOrderPackItem(
          hospitalId = hospitalId,
          packId = req.packId,
          orderType = orderType,
          itemName = itemName,
          dose = optional(req.dose, 120),
          route = optional(req.route, 80),
          frequency = optional(req.frequency, 80),
        ),
      )
    return ClinContentOrderPackItemDto.from(saved)
  }

  @Transactional
  fun updateOrderPackItemStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinContentStatusRequest,
  ): ClinContentOrderPackItemDto {
    val status = status(req.status, PACK_ITEM_STATUSES, "CLINCONTENT_PACK_ITEM_STATUS_INVALID")
    val item =
      orderPackItemRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINCONTENT_PACK_ITEM_NOT_FOUND")
    item.status = status
    return ClinContentOrderPackItemDto.from(orderPackItemRepository.save(item))
  }

  // --- Note templates ------------------------------------------------------
  @Transactional(readOnly = true)
  fun noteTemplates(
    hospitalId: UUID,
    status: String?,
    specialty: String?,
  ): List<ClinContentNoteTemplateDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in NOTE_STATUSES) { "CLINCONTENT_NOTE_TEMPLATE_STATUS_INVALID" }
    val spec = specialty?.trim()?.ifEmpty { null }
    return noteTemplateRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { spec == null || it.specialty.equals(spec, ignoreCase = true) }
      .map { ClinContentNoteTemplateDto.from(it) }
  }

  @Transactional
  fun createNoteTemplate(
    hospitalId: UUID,
    req: ClinContentNoteTemplateRequest,
  ): ClinContentNoteTemplateDto {
    val code = required(req.templateCode, 80, "CLINCONTENT_NOTE_TEMPLATE_CODE_INVALID")
    val name = required(req.name, 200, "CLINCONTENT_NOTE_TEMPLATE_NAME_INVALID")
    val saved =
      noteTemplateRepository.save(
        ClinContentNoteTemplate(
          hospitalId = hospitalId,
          templateCode = code,
          name = name,
          specialty = optional(req.specialty, 120),
          languageCode = language(req.languageCode),
          body = optional(req.body, null),
        ),
      )
    return ClinContentNoteTemplateDto.from(saved)
  }

  @Transactional
  fun updateNoteTemplateStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinContentStatusRequest,
  ): ClinContentNoteTemplateDto {
    val status = status(req.status, NOTE_STATUSES, "CLINCONTENT_NOTE_TEMPLATE_STATUS_INVALID")
    val template =
      noteTemplateRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINCONTENT_NOTE_TEMPLATE_NOT_FOUND")
    template.status = status
    return ClinContentNoteTemplateDto.from(noteTemplateRepository.save(template))
  }

  // --- Discharge templates -------------------------------------------------
  @Transactional(readOnly = true)
  fun dischargeTemplates(
    hospitalId: UUID,
    status: String?,
  ): List<ClinContentDischargeTemplateDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DISCHARGE_STATUSES) { "CLINCONTENT_DISCHARGE_TEMPLATE_STATUS_INVALID" }
    return dischargeTemplateRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ClinContentDischargeTemplateDto.from(it) }
  }

  @Transactional
  fun createDischargeTemplate(
    hospitalId: UUID,
    req: ClinContentDischargeTemplateRequest,
  ): ClinContentDischargeTemplateDto {
    val code = required(req.templateCode, 80, "CLINCONTENT_DISCHARGE_TEMPLATE_CODE_INVALID")
    val title = required(req.title, 240, "CLINCONTENT_DISCHARGE_TEMPLATE_TITLE_INVALID")
    val saved =
      dischargeTemplateRepository.save(
        ClinContentDischargeTemplate(
          hospitalId = hospitalId,
          templateCode = code,
          title = title,
          languageCode = language(req.languageCode),
          body = optional(req.body, null),
        ),
      )
    return ClinContentDischargeTemplateDto.from(saved)
  }

  @Transactional
  fun updateDischargeTemplateStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinContentStatusRequest,
  ): ClinContentDischargeTemplateDto {
    val status = status(req.status, DISCHARGE_STATUSES, "CLINCONTENT_DISCHARGE_TEMPLATE_STATUS_INVALID")
    val template =
      dischargeTemplateRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINCONTENT_DISCHARGE_TEMPLATE_NOT_FOUND")
    template.status = status
    return ClinContentDischargeTemplateDto.from(dischargeTemplateRepository.save(template))
  }

  // --- Education assets ----------------------------------------------------
  @Transactional(readOnly = true)
  fun educationAssets(
    hospitalId: UUID,
    status: String?,
  ): List<ClinContentEducationAssetDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in EDUCATION_STATUSES) { "CLINCONTENT_EDUCATION_ASSET_STATUS_INVALID" }
    return educationAssetRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ClinContentEducationAssetDto.from(it) }
  }

  @Transactional
  fun createEducationAsset(
    hospitalId: UUID,
    req: ClinContentEducationAssetRequest,
  ): ClinContentEducationAssetDto {
    val code = required(req.assetCode, 80, "CLINCONTENT_EDUCATION_ASSET_CODE_INVALID")
    val title = required(req.title, 240, "CLINCONTENT_EDUCATION_ASSET_TITLE_INVALID")
    val saved =
      educationAssetRepository.save(
        ClinContentPatientEducationAsset(
          hospitalId = hospitalId,
          assetCode = code,
          title = title,
          languageCode = language(req.languageCode),
          content = optional(req.content, null),
        ),
      )
    return ClinContentEducationAssetDto.from(saved)
  }

  @Transactional
  fun updateEducationAssetStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinContentStatusRequest,
  ): ClinContentEducationAssetDto {
    val status = status(req.status, EDUCATION_STATUSES, "CLINCONTENT_EDUCATION_ASSET_STATUS_INVALID")
    val asset =
      educationAssetRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINCONTENT_EDUCATION_ASSET_NOT_FOUND")
    val wasPublished = asset.status == "PUBLISHED"
    asset.status = status
    val saved = educationAssetRepository.save(asset)
    if (status == "PUBLISHED" && !wasPublished) {
      publishEvent(
        eventType = "clincontent.education_published",
        entityType = "patient_education_asset",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "assetId" to saved.id,
            "assetCode" to saved.assetCode,
            "title" to saved.title,
            "languageCode" to saved.languageCode,
            "status" to saved.status,
            "location" to "CLINICAL_CONTENT",
          ),
      )
    }
    return ClinContentEducationAssetDto.from(saved)
  }

  // --- Translations --------------------------------------------------------
  @Transactional(readOnly = true)
  fun translations(
    hospitalId: UUID,
    contentType: String?,
    localeCode: String?,
    status: String?,
  ): List<ClinContentTranslationDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TRANSLATION_STATUSES) { "CLINCONTENT_TRANSLATION_STATUS_INVALID" }
    val type = contentType?.trim()?.uppercase()?.ifEmpty { null }
    val locale = localeCode?.trim()?.lowercase()?.ifEmpty { null }
    return translationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { type == null || it.contentType == type }
      .filter { locale == null || it.localeCode == locale }
      .filter { st == null || it.status == st }
      .map { ClinContentTranslationDto.from(it) }
  }

  @Transactional
  fun createTranslation(
    hospitalId: UUID,
    req: ClinContentTranslationRequest,
  ): ClinContentTranslationDto {
    val contentType = required(req.contentType, 40, "CLINCONTENT_TRANSLATION_TYPE_INVALID").uppercase()
    val contentCode = required(req.contentCode, 80, "CLINCONTENT_TRANSLATION_CONTENT_CODE_INVALID")
    val locale = language(req.localeCode, "CLINCONTENT_TRANSLATION_LOCALE_INVALID")
    val saved =
      translationRepository.save(
        ClinContentTranslation(
          hospitalId = hospitalId,
          contentType = contentType,
          contentCode = contentCode,
          localeCode = locale,
          translatedText = optional(req.translatedText, null),
        ),
      )
    return ClinContentTranslationDto.from(saved)
  }

  @Transactional
  fun updateTranslationStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinContentStatusRequest,
  ): ClinContentTranslationDto {
    val status = status(req.status, TRANSLATION_STATUSES, "CLINCONTENT_TRANSLATION_STATUS_INVALID")
    val translation =
      translationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINCONTENT_TRANSLATION_NOT_FOUND")
    translation.status = status
    return ClinContentTranslationDto.from(translationRepository.save(translation))
  }

  // --- Approvals -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun approvals(
    hospitalId: UUID,
    status: String?,
    contentType: String?,
  ): List<ClinContentApprovalDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in APPROVAL_STATUSES) { "CLINCONTENT_APPROVAL_STATUS_INVALID" }
    val type = contentType?.trim()?.uppercase()?.ifEmpty { null }
    return approvalRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.contentType == type }
      .map { ClinContentApprovalDto.from(it) }
  }

  @Transactional
  fun createApproval(
    hospitalId: UUID,
    req: ClinContentApprovalRequest,
  ): ClinContentApprovalDto {
    val contentType = required(req.contentType, 40, "CLINCONTENT_APPROVAL_TYPE_INVALID").uppercase()
    val contentCode = required(req.contentCode, 80, "CLINCONTENT_APPROVAL_CONTENT_CODE_INVALID")
    val saved =
      approvalRepository.save(
        ClinContentApproval(
          hospitalId = hospitalId,
          contentType = contentType,
          contentCode = contentCode,
          contentVersion = optional(req.version, 40),
        ),
      )
    return ClinContentApprovalDto.from(saved)
  }

  @Transactional
  fun updateApprovalStatus(
    id: UUID,
    hospitalId: UUID,
    req: ClinContentStatusRequest,
    approverId: UUID? = null,
  ): ClinContentApprovalDto {
    val status = status(req.status, APPROVAL_STATUSES, "CLINCONTENT_APPROVAL_STATUS_INVALID")
    val approval =
      approvalRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CLINCONTENT_APPROVAL_NOT_FOUND")
    val wasApproved = approval.status == "APPROVED"
    approval.status = status
    if (status == "APPROVED") {
      approval.approvedBy = approverId
      approval.approvedAt = Instant.now()
    } else {
      approval.approvedBy = null
      approval.approvedAt = null
    }
    val saved = approvalRepository.save(approval)
    if (status == "APPROVED" && !wasApproved) {
      publishEvent(
        eventType = "clincontent.content_approved",
        entityType = "content_approval",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "approvalId" to saved.id,
            "contentType" to saved.contentType,
            "contentCode" to saved.contentCode,
            "version" to saved.contentVersion,
            "approvedBy" to saved.approvedBy,
            "status" to saved.status,
            "location" to "CLINICAL_CONTENT",
          ),
      )
    }
    return ClinContentApprovalDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> =
    mapOf(
      "activeGuidelines" to guidelineRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).count { it.status == "ACTIVE" },
      "activeOrderPacks" to orderPackRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).count { it.status == "ACTIVE" },
      "activePackItems" to orderPackItemRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).count { it.status == "ACTIVE" },
      "activeNoteTemplates" to noteTemplateRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).count { it.status == "ACTIVE" },
      "activeDischargeTemplates" to dischargeTemplateRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).count { it.status == "ACTIVE" },
      "publishedEducationAssets" to educationAssetRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).count { it.status == "PUBLISHED" },
      "activeTranslations" to translationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).count { it.status == "ACTIVE" },
      "pendingApprovals" to approvalRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).count { it.status == "PENDING" },
    )

  // --- Helpers -------------------------------------------------------------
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
        source = "clincontent",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }

  private fun required(
    value: String?,
    maxLength: Int,
    code: String,
  ): String {
    val trimmed = value?.trim().orEmpty()
    require(trimmed.isNotEmpty() && trimmed.length <= maxLength) { code }
    return trimmed
  }

  private fun optional(
    value: String?,
    maxLength: Int?,
  ): String? {
    val trimmed = value?.trim()?.ifEmpty { null } ?: return null
    return if (maxLength != null) trimmed.take(maxLength) else trimmed
  }

  private fun status(
    value: String?,
    allowed: Set<String>,
    code: String,
  ): String {
    val status = value?.trim()?.uppercase().orEmpty()
    require(status in allowed) { code }
    return status
  }

  private fun language(
    value: String?,
    code: String = "CLINCONTENT_LANGUAGE_INVALID",
  ): String {
    val language = value?.trim()?.lowercase()?.ifEmpty { null } ?: "en"
    require(LANGUAGE_PATTERN.matches(language)) { code }
    return language
  }
}
