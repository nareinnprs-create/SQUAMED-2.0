package com.squamed.core.consentcenter.service

import com.squamed.core.consentcenter.api.ConsentCenterAuditLogDto
import com.squamed.core.consentcenter.api.ConsentCenterConsentDto
import com.squamed.core.consentcenter.api.ConsentCenterConsentRequest
import com.squamed.core.consentcenter.api.ConsentCenterConsentStatusRequest
import com.squamed.core.consentcenter.api.ConsentCenterEvidenceDto
import com.squamed.core.consentcenter.api.ConsentCenterEvidenceRequest
import com.squamed.core.consentcenter.api.ConsentCenterEvidenceStatusRequest
import com.squamed.core.consentcenter.api.ConsentCenterRequirementDto
import com.squamed.core.consentcenter.api.ConsentCenterRequirementRequest
import com.squamed.core.consentcenter.api.ConsentCenterRequirementStatusRequest
import com.squamed.core.consentcenter.api.ConsentCenterTemplateDto
import com.squamed.core.consentcenter.api.ConsentCenterTemplateRequest
import com.squamed.core.consentcenter.api.ConsentCenterTemplateStatusRequest
import com.squamed.core.consentcenter.api.ConsentCenterWithdrawalDto
import com.squamed.core.consentcenter.api.ConsentCenterWithdrawalRequest
import com.squamed.core.consentcenter.api.ConsentCenterWithdrawalStatusRequest
import com.squamed.core.consentcenter.domain.ConsentCenterAuditLog
import com.squamed.core.consentcenter.domain.ConsentCenterEvidence
import com.squamed.core.consentcenter.domain.ConsentCenterRecord
import com.squamed.core.consentcenter.domain.ConsentCenterRequirement
import com.squamed.core.consentcenter.domain.ConsentCenterTemplate
import com.squamed.core.consentcenter.domain.ConsentCenterWithdrawal
import com.squamed.core.consentcenter.repository.ConsentCenterAuditLogRepository
import com.squamed.core.consentcenter.repository.ConsentCenterEvidenceRepository
import com.squamed.core.consentcenter.repository.ConsentCenterRecordRepository
import com.squamed.core.consentcenter.repository.ConsentCenterRequirementRepository
import com.squamed.core.consentcenter.repository.ConsentCenterTemplateRepository
import com.squamed.core.consentcenter.repository.ConsentCenterWithdrawalRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class ConsentCenterService(
  private val templateRepository: ConsentCenterTemplateRepository,
  private val consentRepository: ConsentCenterRecordRepository,
  private val evidenceRepository: ConsentCenterEvidenceRepository,
  private val withdrawalRepository: ConsentCenterWithdrawalRepository,
  private val requirementRepository: ConsentCenterRequirementRepository,
  private val auditLogRepository: ConsentCenterAuditLogRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val TEMPLATE_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    val CONSENT_TYPES = setOf("PROCEDURE", "TELEMEDICINE", "DPDP", "RESEARCH", "BLOOD_TRANSFUSION", "ANAESTHESIA")
    val CONSENT_STATUSES = setOf("PENDING", "SIGNED", "WITHDRAWN", "EXPIRED")
    val RELATIONSHIPS = setOf("SELF", "SURROGATE", "WITNESS", "MINOR")
    val EVIDENCE_TYPES = setOf("AUDIO", "VIDEO", "OTP", "SIGNATURE", "PAPER_SCAN")
    val EVIDENCE_STATUSES = setOf("CAPTURED", "VERIFIED", "FAILED")
    val WITHDRAWAL_STATUSES = setOf("REQUESTED", "PROCESSED", "REJECTED")
    val REQUIREMENT_STATUSES = setOf("ACTIVE", "INACTIVE")
    private val LANGUAGE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")
  }

  // --- Templates -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun templates(
    hospitalId: UUID,
    status: String?,
  ): List<ConsentCenterTemplateDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TEMPLATE_STATUSES) { "CONSENTCENTER_TEMPLATE_STATUS_INVALID" }
    return templateRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ConsentCenterTemplateDto.from(it) }
  }

  @Transactional
  fun createTemplate(
    hospitalId: UUID,
    req: ConsentCenterTemplateRequest,
    actorId: UUID?,
  ): ConsentCenterTemplateDto {
    val code = req.templateCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 60) { "CONSENTCENTER_TEMPLATE_CODE_INVALID" }
    val title = req.title?.trim().orEmpty()
    require(title.isNotEmpty() && title.length <= 200) { "CONSENTCENTER_TEMPLATE_TITLE_INVALID" }
    val language = normalizeLanguage(req.languageCode)
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "DRAFT"
    require(status in TEMPLATE_STATUSES) { "CONSENTCENTER_TEMPLATE_STATUS_INVALID" }
    val saved =
      templateRepository.save(
        ConsentCenterTemplate(
          hospitalId = hospitalId,
          templateCode = code,
          title = title,
          procedureOrPurpose =
            req.procedureOrPurpose
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          languageCode = language,
          body = req.body?.trim()?.ifEmpty { null },
          templateVersion =
            req.version
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    logAudit(hospitalId, null, "TEMPLATE_CREATED", actorId, "Template ${saved.templateCode} created")
    if (status == "ACTIVE") publishTemplateActivated(saved)
    return ConsentCenterTemplateDto.from(saved)
  }

  @Transactional
  fun updateTemplateStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConsentCenterTemplateStatusRequest,
    actorId: UUID?,
  ): ConsentCenterTemplateDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in TEMPLATE_STATUSES) { "CONSENTCENTER_TEMPLATE_STATUS_INVALID" }
    val template =
      templateRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONSENTCENTER_TEMPLATE_NOT_FOUND")
    val wasActive = template.status == "ACTIVE"
    template.status = status
    val saved = templateRepository.save(template)
    if (status == "ACTIVE") {
      logAudit(hospitalId, null, "TEMPLATE_ACTIVATED", actorId, "Template ${saved.templateCode} activated")
      if (!wasActive) publishTemplateActivated(saved)
    } else if (status == "RETIRED") {
      logAudit(hospitalId, null, "TEMPLATE_RETIRED", actorId, "Template ${saved.templateCode} retired")
    }
    return ConsentCenterTemplateDto.from(saved)
  }

  private fun publishTemplateActivated(template: ConsentCenterTemplate) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "consentcenter.template_activated",
        occurredAt = Instant.now(),
        source = "consentcenter",
        entityType = "consent_template",
        entityId = template.id,
        hospitalId = template.hospitalId,
        payload =
          mapOf(
            "templateId" to template.id,
            "templateCode" to template.templateCode,
            "title" to template.title,
            "languageCode" to template.languageCode,
            "version" to template.templateVersion,
            "status" to template.status,
            "location" to "CONSENT_CENTER",
          ),
      ),
    )
  }

  // --- Consents ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun consents(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    consentType: String?,
  ): List<ConsentCenterConsentDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CONSENT_STATUSES) { "CONSENTCENTER_CONSENT_STATUS_INVALID" }
    val type = consentType?.trim()?.uppercase()?.ifEmpty { null }
    if (type != null) require(type in CONSENT_TYPES) { "CONSENTCENTER_CONSENT_TYPE_INVALID" }
    return consentRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { type == null || it.consentType == type }
      .map { ConsentCenterConsentDto.from(it) }
  }

  @Transactional
  fun createConsent(
    hospitalId: UUID,
    req: ConsentCenterConsentRequest,
    actorId: UUID?,
  ): ConsentCenterConsentDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("CONSENTCENTER_CONSENT_PATIENT_REQUIRED")
    val consentType =
      req.consentType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(consentType in CONSENT_TYPES) { "CONSENTCENTER_CONSENT_TYPE_INVALID" }
    req.templateId?.let {
      templateRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("CONSENTCENTER_TEMPLATE_NOT_FOUND")
    }
    val relationship =
      req.relationship
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "SELF"
    require(relationship in RELATIONSHIPS) { "CONSENTCENTER_CONSENT_RELATIONSHIP_INVALID" }
    val saved =
      consentRepository.save(
        ConsentCenterRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          templateId = req.templateId,
          consentType = consentType,
          languageCode = normalizeLanguage(req.languageCode),
          status = "PENDING",
          signedBy =
            req.signedBy
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          relationship = relationship,
          witnessName =
            req.witnessName
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          interpreterName =
            req.interpreterName
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          signedAt = null,
          expiresAt = req.expiresAt,
        ),
      )
    logAudit(hospitalId, saved.id, "CONSENT_CREATED", actorId, "Consent ${saved.consentType} recorded")
    return ConsentCenterConsentDto.from(saved)
  }

  @Transactional
  fun updateConsentStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConsentCenterConsentStatusRequest,
    actorId: UUID?,
  ): ConsentCenterConsentDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CONSENT_STATUSES) { "CONSENTCENTER_CONSENT_STATUS_INVALID" }
    val consent =
      consentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONSENTCENTER_CONSENT_NOT_FOUND")
    req.relationship?.let {
      val relationship = it.trim().uppercase()
      require(relationship in RELATIONSHIPS) { "CONSENTCENTER_CONSENT_RELATIONSHIP_INVALID" }
      consent.relationship = relationship
    }
    req.witnessName?.let { consent.witnessName = it.trim().take(160).ifEmpty { null } }
    req.interpreterName?.let { consent.interpreterName = it.trim().take(160).ifEmpty { null } }
    req.expiresAt?.let { consent.expiresAt = it }
    val wasSigned = consent.status == "SIGNED"
    if (status == "SIGNED") {
      val signer = (req.signedBy ?: consent.signedBy)?.trim()?.take(200)?.ifEmpty { null }
      require(signer != null) { "CONSENTCENTER_CONSENT_SIGNED_BY_REQUIRED" }
      consent.signedBy = signer
      consent.signedAt = req.signedAt ?: consent.signedAt ?: Instant.now()
    } else if (req.signedBy != null) {
      consent.signedBy =
        req.signedBy
          .trim()
          .take(200)
          .ifEmpty { null }
    }
    consent.status = status
    if (status == "WITHDRAWN") {
      logAudit(hospitalId, consent.id, "CONSENT_WITHDRAWN", actorId, "Consent marked withdrawn")
    }
    val saved = consentRepository.save(consent)
    if (status == "SIGNED") {
      logAudit(hospitalId, saved.id, "CONSENT_SIGNED", actorId, "Signed by ${saved.signedBy}")
      if (!wasSigned) publishConsentSigned(saved)
    }
    return ConsentCenterConsentDto.from(saved)
  }

  private fun publishConsentSigned(consent: ConsentCenterRecord) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "consentcenter.consent_signed",
        occurredAt = Instant.now(),
        source = "consentcenter",
        entityType = "consent_record",
        entityId = consent.id,
        hospitalId = consent.hospitalId,
        payload =
          mapOf(
            "consentId" to consent.id,
            "patientId" to consent.patientId,
            "consentType" to consent.consentType,
            "signedBy" to consent.signedBy,
            "relationship" to consent.relationship,
            "status" to consent.status,
            "location" to "CONSENT_CENTER",
          ),
      ),
    )
  }

  // --- Evidence ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun evidence(
    hospitalId: UUID,
    consentId: UUID?,
    status: String?,
    evidenceType: String?,
  ): List<ConsentCenterEvidenceDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in EVIDENCE_STATUSES) { "CONSENTCENTER_EVIDENCE_STATUS_INVALID" }
    val type = evidenceType?.trim()?.uppercase()?.ifEmpty { null }
    if (type != null) require(type in EVIDENCE_TYPES) { "CONSENTCENTER_EVIDENCE_TYPE_INVALID" }
    return evidenceRepository
      .findByHospitalIdOrderByCapturedAtDesc(hospitalId)
      .filter { consentId == null || it.consentId == consentId }
      .filter { st == null || it.status == st }
      .filter { type == null || it.evidenceType == type }
      .map { ConsentCenterEvidenceDto.from(it) }
  }

  @Transactional
  fun createEvidence(
    hospitalId: UUID,
    req: ConsentCenterEvidenceRequest,
    actorId: UUID?,
  ): ConsentCenterEvidenceDto {
    val type =
      req.evidenceType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in EVIDENCE_TYPES) { "CONSENTCENTER_EVIDENCE_TYPE_INVALID" }
    req.consentId?.let {
      consentRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("CONSENTCENTER_CONSENT_NOT_FOUND")
    }
    val saved =
      evidenceRepository.save(
        ConsentCenterEvidence(
          hospitalId = hospitalId,
          consentId = req.consentId,
          evidenceType = type,
          evidenceRef =
            req.evidenceRef
              ?.trim()
              ?.take(240)
              ?.ifEmpty { null },
          otpCode =
            req.otpCode
              ?.trim()
              ?.take(20)
              ?.ifEmpty { null },
          status = "CAPTURED",
          capturedAt = req.capturedAt ?: Instant.now(),
        ),
      )
    logAudit(hospitalId, saved.consentId, "EVIDENCE_CAPTURED", actorId, "Evidence ${saved.evidenceType} captured")
    return ConsentCenterEvidenceDto.from(saved)
  }

  @Transactional
  fun updateEvidenceStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConsentCenterEvidenceStatusRequest,
    actorId: UUID?,
  ): ConsentCenterEvidenceDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in EVIDENCE_STATUSES) { "CONSENTCENTER_EVIDENCE_STATUS_INVALID" }
    val evidence =
      evidenceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONSENTCENTER_EVIDENCE_NOT_FOUND")
    evidence.status = status
    val saved = evidenceRepository.save(evidence)
    logAudit(hospitalId, saved.consentId, "EVIDENCE_$status", actorId, "Evidence ${saved.evidenceType} marked $status")
    return ConsentCenterEvidenceDto.from(saved)
  }

  // --- Withdrawals ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun withdrawals(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
    consentId: UUID?,
  ): List<ConsentCenterWithdrawalDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in WITHDRAWAL_STATUSES) { "CONSENTCENTER_WITHDRAWAL_STATUS_INVALID" }
    return withdrawalRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { patientId == null || it.patientId == patientId }
      .filter { consentId == null || it.consentId == consentId }
      .map { ConsentCenterWithdrawalDto.from(it) }
  }

  @Transactional
  fun createWithdrawal(
    hospitalId: UUID,
    req: ConsentCenterWithdrawalRequest,
    actorId: UUID?,
  ): ConsentCenterWithdrawalDto {
    val consent =
      req.consentId?.let {
        consentRepository.findByIdAndHospitalId(it, hospitalId)
          ?: throw IllegalArgumentException("CONSENTCENTER_CONSENT_NOT_FOUND")
      }
    val patientId = req.patientId ?: consent?.patientId
    val saved =
      withdrawalRepository.save(
        ConsentCenterWithdrawal(
          hospitalId = hospitalId,
          consentId = req.consentId,
          patientId = patientId,
          reason = req.reason?.trim()?.ifEmpty { null },
          status = "REQUESTED",
        ),
      )
    logAudit(hospitalId, saved.consentId, "WITHDRAWAL_REQUESTED", actorId, saved.reason)
    publishWithdrawal(saved, "REQUESTED")
    return ConsentCenterWithdrawalDto.from(saved)
  }

  @Transactional
  fun updateWithdrawalStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConsentCenterWithdrawalStatusRequest,
    actorId: UUID?,
  ): ConsentCenterWithdrawalDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in WITHDRAWAL_STATUSES) { "CONSENTCENTER_WITHDRAWAL_STATUS_INVALID" }
    val withdrawal =
      withdrawalRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONSENTCENTER_WITHDRAWAL_NOT_FOUND")
    withdrawal.status = status
    when (status) {
      "PROCESSED" -> {
        withdrawal.processedBy = req.processedBy ?: actorId
        withdrawal.processedAt = req.processedAt ?: Instant.now()
        withdrawal.consentId?.let { consentId ->
          consentRepository.findByIdAndHospitalId(consentId, hospitalId)?.let { consent ->
            consent.status = "WITHDRAWN"
            consentRepository.save(consent)
            logAudit(hospitalId, consent.id, "CONSENT_WITHDRAWN", actorId, "Withdrawal ${withdrawal.id} processed")
          }
        }
        publishWithdrawal(withdrawal, "PROCESSED")
      }

      "REJECTED" -> {
        withdrawal.processedBy = req.processedBy ?: actorId
        withdrawal.processedAt = req.processedAt ?: Instant.now()
        logAudit(hospitalId, withdrawal.consentId, "WITHDRAWAL_REJECTED", actorId, withdrawal.reason)
      }
    }
    return ConsentCenterWithdrawalDto.from(withdrawalRepository.save(withdrawal))
  }

  private fun publishWithdrawal(
    withdrawal: ConsentCenterWithdrawal,
    stage: String,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "consentcenter.consent_withdrawn",
        occurredAt = Instant.now(),
        source = "consentcenter",
        entityType = "consent_withdrawal",
        entityId = withdrawal.id,
        hospitalId = withdrawal.hospitalId,
        payload =
          mapOf(
            "withdrawalId" to withdrawal.id,
            "consentId" to withdrawal.consentId,
            "patientId" to withdrawal.patientId,
            "status" to withdrawal.status,
            "stage" to stage,
            "reason" to withdrawal.reason,
            "location" to "CONSENT_CENTER",
          ),
      ),
    )
  }

  // --- Requirements --------------------------------------------------------
  @Transactional(readOnly = true)
  fun requirements(
    hospitalId: UUID,
    status: String?,
    consentType: String?,
  ): List<ConsentCenterRequirementDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in REQUIREMENT_STATUSES) { "CONSENTCENTER_REQUIREMENT_STATUS_INVALID" }
    val type = consentType?.trim()?.uppercase()?.ifEmpty { null }
    if (type != null) require(type in CONSENT_TYPES) { "CONSENTCENTER_CONSENT_TYPE_INVALID" }
    return requirementRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.consentType == type }
      .map { ConsentCenterRequirementDto.from(it) }
  }

  @Transactional
  fun createRequirement(
    hospitalId: UUID,
    req: ConsentCenterRequirementRequest,
    actorId: UUID?,
  ): ConsentCenterRequirementDto {
    val purpose = req.procedureOrPurpose?.trim().orEmpty()
    require(purpose.isNotEmpty() && purpose.length <= 200) { "CONSENTCENTER_REQUIREMENT_PURPOSE_INVALID" }
    val consentType =
      req.consentType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(consentType in CONSENT_TYPES) { "CONSENTCENTER_CONSENT_TYPE_INVALID" }
    val saved =
      requirementRepository.save(
        ConsentCenterRequirement(
          hospitalId = hospitalId,
          procedureOrPurpose = purpose,
          consentType = consentType,
          templateCode =
            req.templateCode
              ?.trim()
              ?.take(60)
              ?.ifEmpty { null },
          mandatory = req.mandatory ?: true,
          status = "ACTIVE",
        ),
      )
    logAudit(hospitalId, null, "REQUIREMENT_CREATED", actorId, "Requirement for $purpose")
    return ConsentCenterRequirementDto.from(saved)
  }

  @Transactional
  fun updateRequirementStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConsentCenterRequirementStatusRequest,
    actorId: UUID?,
  ): ConsentCenterRequirementDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in REQUIREMENT_STATUSES) { "CONSENTCENTER_REQUIREMENT_STATUS_INVALID" }
    val requirement =
      requirementRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONSENTCENTER_REQUIREMENT_NOT_FOUND")
    requirement.status = status
    val saved = requirementRepository.save(requirement)
    logAudit(hospitalId, null, "REQUIREMENT_$status", actorId, "Requirement ${saved.procedureOrPurpose} set to $status")
    return ConsentCenterRequirementDto.from(saved)
  }

  // --- Audit & Summary -----------------------------------------------------
  @Transactional(readOnly = true)
  fun audit(
    hospitalId: UUID,
    consentId: UUID?,
    action: String?,
  ): List<ConsentCenterAuditLogDto> {
    val act = action?.trim()?.uppercase()?.ifEmpty { null }
    return auditLogRepository
      .findByHospitalIdOrderByOccurredAtDesc(hospitalId)
      .filter { consentId == null || it.consentId == consentId }
      .filter { act == null || it.action == act }
      .map { ConsentCenterAuditLogDto.from(it) }
  }

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val templates = templateRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val consents = consentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val evidence = evidenceRepository.findByHospitalIdOrderByCapturedAtDesc(hospitalId)
    val withdrawals = withdrawalRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val requirements = requirementRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activeTemplates" to templates.count { it.status == "ACTIVE" },
      "pendingConsents" to consents.count { it.status == "PENDING" },
      "signedConsents" to consents.count { it.status == "SIGNED" },
      "withdrawnConsents" to consents.count { it.status == "WITHDRAWN" },
      "verifiedEvidence" to evidence.count { it.status == "VERIFIED" },
      "pendingWithdrawals" to withdrawals.count { it.status == "REQUESTED" },
      "activeRequirements" to requirements.count { it.status == "ACTIVE" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalizeLanguage(raw: String?): String {
    val language = raw?.trim()?.lowercase()?.ifEmpty { null } ?: "en"
    require(LANGUAGE_PATTERN.matches(language)) { "CONSENTCENTER_LANGUAGE_INVALID" }
    return language
  }

  private fun logAudit(
    hospitalId: UUID,
    consentId: UUID?,
    action: String,
    actorId: UUID?,
    notes: String?,
  ) {
    auditLogRepository.save(
      ConsentCenterAuditLog(
        hospitalId = hospitalId,
        consentId = consentId,
        action = action,
        actorId = actorId,
        notes = notes?.trim()?.take(2000)?.ifEmpty { null },
        occurredAt = Instant.now(),
      ),
    )
  }
}
