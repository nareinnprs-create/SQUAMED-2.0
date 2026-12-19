package com.squamed.core.ai.service

import com.squamed.core.ai.domain.AiCostBudget
import com.squamed.core.ai.domain.AiKillSwitch
import com.squamed.core.ai.domain.ClinicalValidation
import com.squamed.core.ai.domain.HitlApproval
import com.squamed.core.ai.domain.ModelCard
import com.squamed.core.ai.repository.AiCostBudgetRepository
import com.squamed.core.ai.repository.AiKillSwitchRepository
import com.squamed.core.ai.repository.ClinicalValidationRepository
import com.squamed.core.ai.repository.HitlApprovalRepository
import com.squamed.core.ai.repository.ModelCardRepository
import com.squamed.core.consent.domain.Consent
import com.squamed.core.consent.repository.ConsentRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class ModelCardInput(
  val modelKey: String,
  val name: String,
  val provider: String = "ECHO",
  val version: String = "1.0",
  val purpose: String? = null,
  val riskClass: String = "LIMITED",
  val validationStatus: String? = null,
  val biasAssessment: String? = null,
  val explainabilityMethod: String? = null,
  val evalScore: BigDecimal? = null,
  val metadata: String? = null,
)

data class HitlApprovalInput(
  val subjectType: String,
  val subjectRef: String,
  val summary: String,
  val riskClass: String = "MEDIUM",
  val expiresAt: Instant? = null,
)

data class ClinicalValidationInput(
  val modelKey: String,
  val version: String = "1.0",
  val deviceClass: String = "CLASS_A",
  val cdscoRegistrationNo: String? = null,
  val intendedUse: String,
  val validationSummary: String? = null,
)

data class ConsentCheckView(
  val patientId: UUID,
  val purpose: String,
  val allowed: Boolean,
  val consentId: UUID?,
  val reason: String,
)

data class KillSwitchView(
  val hospitalId: UUID,
  val engaged: Boolean,
  val reason: String?,
  val engagedBy: UUID?,
  val engagedAt: Instant?,
)

data class CostBudgetInput(
  val capability: String,
  val dailyCostCapUsd: BigDecimal? = null,
  val monthlyCostCapUsd: BigDecimal? = null,
)

// M30: model registry, human-in-loop approvals, PHI redaction, consent check, cost budgets,
// kill switch and CDSCO/clinical validation records.
@Service
class AiProductionService(
  private val modelCardRepository: ModelCardRepository,
  private val approvalRepository: HitlApprovalRepository,
  private val validationRepository: ClinicalValidationRepository,
  private val killSwitchRepository: AiKillSwitchRepository,
  private val budgetRepository: AiCostBudgetRepository,
  private val consentRepository: ConsentRepository,
  private val redactor: PromptRedactor,
) {
  companion object {
    private val RISK_CLASSES = setOf("LOW", "LIMITED", "HIGH", "UNACCEPTABLE")
    private val VALIDATION_STATUSES = setOf("DRAFT", "IN_REVIEW", "APPROVED", "RETIRED")
    private val APPROVAL_RISKS = setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")
    private val VALIDATION_RECORD_STATUSES = setOf("DRAFT", "SUBMITTED", "APPROVED", "REJECTED")
    private val DEVICE_CLASSES = setOf("CLASS_A", "CLASS_B", "CLASS_C", "CLASS_D")
  }

  @Transactional(readOnly = true)
  fun models(hospitalId: UUID): List<ModelCard> = modelCardRepository.findByHospitalIdOrderByModelKeyAscModelVersionDesc(hospitalId)

  @Transactional
  fun upsertModel(
    hospitalId: UUID,
    input: ModelCardInput,
    actorId: UUID?,
  ): ModelCard {
    val key = input.modelKey.trim()
    val version = input.version.trim().ifBlank { "1.0" }
    require(key.isNotBlank() && input.name.isNotBlank()) { "AI_MODEL_CARD_INCOMPLETE" }
    val risk = input.riskClass.trim().uppercase()
    require(risk in RISK_CLASSES) { "AI_MODEL_RISK_CLASS_INVALID" }
    val status = (input.validationStatus?.trim()?.uppercase() ?: "DRAFT")
    require(status in VALIDATION_STATUSES) { "AI_MODEL_VALIDATION_STATUS_INVALID" }
    val existing = modelCardRepository.findByHospitalIdAndModelKeyAndModelVersion(hospitalId, key, version)
    val card =
      existing
        ?: ModelCard(
          hospitalId = hospitalId,
          modelKey = key,
          name = input.name.trim(),
          provider =
            input.provider
              .trim()
              .uppercase()
              .ifBlank { "ECHO" },
          modelVersion = version,
        ).also {
          it.createdBy = actorId
        }
    card.name = input.name.trim()
    card.provider =
      input.provider
        .trim()
        .uppercase()
        .ifBlank { "ECHO" }
    card.purpose = input.purpose?.trim()?.take(300)
    card.riskClass = risk
    card.validationStatus = status
    card.biasAssessment = input.biasAssessment?.trim()
    card.explainabilityMethod = input.explainabilityMethod?.trim()?.take(300)
    card.evalScore = input.evalScore
    card.metadata = input.metadata
    if (status == "APPROVED" && card.approvedAt == null) {
      card.approvedBy = actorId
      card.approvedAt = Instant.now()
    }
    card.updatedBy = actorId
    return modelCardRepository.save(card)
  }

  @Transactional
  fun updateModel(
    id: UUID,
    hospitalId: UUID,
    input: ModelCardInput,
    actorId: UUID?,
  ): ModelCard {
    val card = modelCardRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("AI_MODEL_CARD_NOT_FOUND")
    val risk = input.riskClass.trim().uppercase()
    require(risk in RISK_CLASSES) { "AI_MODEL_RISK_CLASS_INVALID" }
    val status = (input.validationStatus?.trim()?.uppercase() ?: card.validationStatus)
    require(status in VALIDATION_STATUSES) { "AI_MODEL_VALIDATION_STATUS_INVALID" }
    card.name = input.name.trim().ifBlank { card.name }
    card.provider =
      input.provider
        .trim()
        .uppercase()
        .ifBlank { card.provider }
    card.purpose = input.purpose?.trim()?.take(300)
    card.riskClass = risk
    card.validationStatus = status
    card.biasAssessment = input.biasAssessment?.trim()
    card.explainabilityMethod = input.explainabilityMethod?.trim()?.take(300)
    card.evalScore = input.evalScore
    card.metadata = input.metadata
    if (status == "APPROVED" && card.approvedAt == null) {
      card.approvedBy = actorId
      card.approvedAt = Instant.now()
    }
    card.updatedBy = actorId
    return modelCardRepository.save(card)
  }

  @Transactional(readOnly = true)
  fun approvals(
    hospitalId: UUID,
    status: String?,
  ): List<HitlApproval> =
    if (status.isNullOrBlank()) {
      approvalRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    } else {
      approvalRepository.findByHospitalIdAndStatusOrderByCreatedAtDesc(hospitalId, status.uppercase())
    }

  @Transactional
  fun createApproval(
    hospitalId: UUID,
    input: HitlApprovalInput,
    actorId: UUID?,
  ): HitlApproval {
    require(input.subjectType.isNotBlank() && input.subjectRef.isNotBlank() && input.summary.isNotBlank()) { "AI_APPROVAL_INCOMPLETE" }
    val risk = input.riskClass.trim().uppercase()
    require(risk in APPROVAL_RISKS) { "AI_APPROVAL_RISK_INVALID" }
    return approvalRepository.save(
      HitlApproval(
        hospitalId = hospitalId,
        subjectType = input.subjectType.trim().take(40),
        subjectRef = input.subjectRef.trim().take(200),
        summary = input.summary.trim().take(400),
        riskClass = risk,
        requestedBy = actorId,
        expiresAt = input.expiresAt,
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional
  fun decideApproval(
    id: UUID,
    hospitalId: UUID,
    decision: String,
    reason: String?,
    actorId: UUID?,
  ): HitlApproval {
    val approval = approvalRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("AI_APPROVAL_NOT_FOUND")
    if (approval.status != "PENDING") throw IllegalStateException("AI_APPROVAL_NOT_PENDING")
    if (approval.expiresAt != null && approval.expiresAt!!.isBefore(Instant.now())) {
      approval.status = "EXPIRED"
      approvalRepository.save(approval)
      throw IllegalStateException("AI_APPROVAL_EXPIRED")
    }
    val next =
      when (decision.trim().uppercase()) {
        "APPROVE", "APPROVED" -> "APPROVED"
        "REJECT", "REJECTED" -> "REJECTED"
        else -> throw IllegalArgumentException("AI_APPROVAL_DECISION_INVALID")
      }
    if (next == "REJECTED" && reason.isNullOrBlank()) throw IllegalArgumentException("AI_APPROVAL_REASON_REQUIRED")
    approval.status = next
    approval.decidedBy = actorId
    approval.decidedAt = Instant.now()
    approval.decisionReason = reason?.trim()?.take(400)
    approval.updatedBy = actorId
    return approvalRepository.save(approval)
  }

  fun redact(text: String): Map<String, Any?> {
    val result = redactor.redact(text)
    return mapOf("redactedText" to result.text, "redacted" to result.redacted, "hits" to result.hits)
  }

  @Transactional(readOnly = true)
  fun consentCheck(
    hospitalId: UUID,
    patientId: UUID,
    purpose: String,
  ): ConsentCheckView {
    val normalized = purpose.trim().lowercase().ifBlank { "treatment" }
    val now = Instant.now()
    val consents = consentRepository.findByPatient(patientId, hospitalId)
    val match =
      consents.firstOrNull { consent ->
        Consent.effectiveStatus(consent.status, consent.expiresAt, consent.withdrawnAt, now) == "granted" &&
          (consent.purpose == normalized || (normalized == "ai_processing" && consent.purpose in setOf("treatment", "data_sharing")))
      }
    return ConsentCheckView(
      patientId = patientId,
      purpose = normalized,
      allowed = match != null,
      consentId = match?.id,
      reason = if (match != null) "granted consent covers $normalized" else "no active granted consent for $normalized",
    )
  }

  @Transactional(readOnly = true)
  fun killSwitch(hospitalId: UUID): KillSwitchView {
    val row = killSwitchRepository.findByHospitalId(hospitalId)
    return KillSwitchView(
      hospitalId = hospitalId,
      engaged = row?.engaged ?: false,
      reason = row?.reason,
      engagedBy = row?.engagedBy,
      engagedAt = row?.engagedAt,
    )
  }

  @Transactional
  fun setKillSwitch(
    hospitalId: UUID,
    engaged: Boolean,
    reason: String?,
    actorId: UUID?,
  ): KillSwitchView {
    if (engaged && reason.isNullOrBlank()) throw IllegalArgumentException("AI_KILL_SWITCH_REASON_REQUIRED")
    val row = killSwitchRepository.findByHospitalId(hospitalId) ?: AiKillSwitch(hospitalId = hospitalId).also { it.createdBy = actorId }
    row.engaged = engaged
    row.reason = reason?.trim()?.take(400)
    row.engagedBy = actorId
    row.engagedAt = Instant.now()
    row.updatedBy = actorId
    val saved = killSwitchRepository.save(row)
    return KillSwitchView(hospitalId, saved.engaged, saved.reason, saved.engagedBy, saved.engagedAt)
  }

  @Transactional
  fun budgets(hospitalId: UUID): List<AiCostBudget> =
    AiGovernanceService.CAPABILITIES.map { capability ->
      budgetRepository.findByHospitalIdAndCapability(hospitalId, capability)
        ?: AiCostBudget(hospitalId = hospitalId, capability = capability)
    }

  @Transactional
  fun updateBudget(
    hospitalId: UUID,
    input: CostBudgetInput,
    actorId: UUID?,
  ): AiCostBudget {
    val capability = input.capability.trim().lowercase()
    require(capability in AiGovernanceService.CAPABILITIES) { "AI_CAPABILITY_INVALID" }
    input.dailyCostCapUsd?.let { require(it >= BigDecimal.ZERO) { "AI_COST_CAP_INVALID" } }
    input.monthlyCostCapUsd?.let { require(it >= BigDecimal.ZERO) { "AI_COST_CAP_INVALID" } }
    val row =
      budgetRepository.findByHospitalIdAndCapability(hospitalId, capability)
        ?: AiCostBudget(hospitalId = hospitalId, capability = capability).also { it.createdBy = actorId }
    input.dailyCostCapUsd?.let { row.dailyCostCapUsd = it }
    input.monthlyCostCapUsd?.let { row.monthlyCostCapUsd = it }
    row.updatedBy = actorId
    return budgetRepository.save(row)
  }

  @Transactional(readOnly = true)
  fun validations(hospitalId: UUID): List<ClinicalValidation> = validationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)

  @Transactional
  fun createValidation(
    hospitalId: UUID,
    input: ClinicalValidationInput,
    actorId: UUID?,
  ): ClinicalValidation {
    require(input.modelKey.isNotBlank() && input.intendedUse.isNotBlank()) { "AI_CLINICAL_VALIDATION_INCOMPLETE" }
    val deviceClass = input.deviceClass.trim().uppercase()
    require(deviceClass in DEVICE_CLASSES) { "AI_DEVICE_CLASS_INVALID" }
    return validationRepository.save(
      ClinicalValidation(
        hospitalId = hospitalId,
        modelKey = input.modelKey.trim(),
        modelVersion = input.version.trim().ifBlank { "1.0" },
        deviceClass = deviceClass,
        cdscoRegistrationNo = input.cdscoRegistrationNo?.trim()?.take(80),
        intendedUse = input.intendedUse.trim().take(500),
        validationSummary = input.validationSummary?.trim(),
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional
  fun updateValidation(
    id: UUID,
    hospitalId: UUID,
    status: String,
    reviewerNotes: String?,
    cdscoRegistrationNo: String?,
    actorId: UUID?,
  ): ClinicalValidation {
    val record = validationRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("AI_CLINICAL_VALIDATION_NOT_FOUND")
    val next = status.trim().uppercase()
    require(next in VALIDATION_RECORD_STATUSES) { "AI_CLINICAL_VALIDATION_STATUS_INVALID" }
    if (next == "APPROVED" && record.deviceClass in setOf("CLASS_B", "CLASS_C", "CLASS_D") && record.cdscoRegistrationNo.isNullOrBlank() &&
      cdscoRegistrationNo.isNullOrBlank()
    ) {
      throw IllegalArgumentException("AI_CDSCO_REGISTRATION_REQUIRED")
    }
    record.status = next
    record.reviewerNotes = reviewerNotes?.trim()?.take(400)
    cdscoRegistrationNo?.let { record.cdscoRegistrationNo = it.trim().take(80) }
    if (next == "APPROVED") {
      record.approvedBy = actorId
      record.approvedAt = Instant.now()
      val card = modelCardRepository.findByHospitalIdAndModelKeyAndModelVersion(hospitalId, record.modelKey, record.modelVersion)
      if (card != null) {
        card.validationStatus = "APPROVED"
        card.clinicalValidationRef = record.id
        card.approvedBy = actorId
        card.approvedAt = Instant.now()
        card.updatedBy = actorId
        modelCardRepository.save(card)
      }
    }
    record.updatedBy = actorId
    return validationRepository.save(record)
  }
}
