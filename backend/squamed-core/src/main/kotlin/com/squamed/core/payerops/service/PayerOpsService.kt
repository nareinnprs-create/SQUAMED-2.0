package com.squamed.core.payerops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.payerops.api.PayerOpsActiveRequest
import com.squamed.core.payerops.api.PayerOpsClaimDto
import com.squamed.core.payerops.api.PayerOpsClaimRequest
import com.squamed.core.payerops.api.PayerOpsClaimStatusRequest
import com.squamed.core.payerops.api.PayerOpsDenialDto
import com.squamed.core.payerops.api.PayerOpsDenialRequest
import com.squamed.core.payerops.api.PayerOpsDenialStatusRequest
import com.squamed.core.payerops.api.PayerOpsPackageDto
import com.squamed.core.payerops.api.PayerOpsPackageRequest
import com.squamed.core.payerops.api.PayerOpsPreauthDto
import com.squamed.core.payerops.api.PayerOpsPreauthRequest
import com.squamed.core.payerops.api.PayerOpsPreauthStatusRequest
import com.squamed.core.payerops.api.PayerOpsPriceEstimateDto
import com.squamed.core.payerops.api.PayerOpsPriceEstimateRequest
import com.squamed.core.payerops.api.PayerOpsPriceEstimateStatusRequest
import com.squamed.core.payerops.api.PayerOpsSchemeDto
import com.squamed.core.payerops.api.PayerOpsSchemeRequest
import com.squamed.core.payerops.api.PayerOpsSettlementDto
import com.squamed.core.payerops.api.PayerOpsSettlementRequest
import com.squamed.core.payerops.api.PayerOpsSettlementStatusRequest
import com.squamed.core.payerops.domain.PayerOpsClaimSubmission
import com.squamed.core.payerops.domain.PayerOpsDenialRecord
import com.squamed.core.payerops.domain.PayerOpsPayerScheme
import com.squamed.core.payerops.domain.PayerOpsPriceEstimate
import com.squamed.core.payerops.domain.PayerOpsSchemePackage
import com.squamed.core.payerops.domain.PayerOpsSettlementRecord
import com.squamed.core.payerops.repository.PayerOpsClaimSubmissionRepository
import com.squamed.core.payerops.repository.PayerOpsDenialRecordRepository
import com.squamed.core.payerops.repository.PayerOpsPayerSchemeRepository
import com.squamed.core.payerops.repository.PayerOpsPreauthRequestRepository
import com.squamed.core.payerops.repository.PayerOpsPriceEstimateRepository
import com.squamed.core.payerops.repository.PayerOpsSchemePackageRepository
import com.squamed.core.payerops.repository.PayerOpsSettlementRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID
import com.squamed.core.payerops.domain.PayerOpsPreauthRequest as PayerOpsPreauthEntity

@Service
class PayerOpsService(
  private val schemeRepository: PayerOpsPayerSchemeRepository,
  private val packageRepository: PayerOpsSchemePackageRepository,
  private val preauthRepository: PayerOpsPreauthRequestRepository,
  private val claimRepository: PayerOpsClaimSubmissionRepository,
  private val denialRepository: PayerOpsDenialRecordRepository,
  private val settlementRepository: PayerOpsSettlementRecordRepository,
  private val estimateRepository: PayerOpsPriceEstimateRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val PAYER_TYPES = setOf("PMJAY", "STATE", "CGHS", "ESIC", "ECHS", "RAILWAYS", "DEFENCE", "CORPORATE", "TPA", "INTERNATIONAL")
    val PREAUTH_STATUSES = setOf("DRAFT", "SUBMITTED", "APPROVED", "PARTIAL", "REJECTED")
    val CLAIM_STATUSES = setOf("DRAFT", "SUBMITTED", "QUERY", "APPROVED", "PARTIAL", "SETTLED", "REJECTED")
    val DENIAL_STATUSES = setOf("OPEN", "APPEALED", "RESOLVED", "UPHELD")
    val SETTLEMENT_STATUSES = setOf("PENDING", "PARTIAL", "SETTLED")
    val ESTIMATE_STATUSES = setOf("ISSUED", "ACCEPTED", "EXPIRED")
  }

  // --- Schemes -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun schemes(
    hospitalId: UUID,
    payerType: String?,
    active: Boolean?,
  ): List<PayerOpsSchemeDto> {
    val type = payerType?.trim()?.uppercase()?.ifEmpty { null }
    if (type != null) require(type in PAYER_TYPES) { "PAYEROPS_PAYER_TYPE_INVALID" }
    return schemeRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { type == null || it.payerType == type }
      .filter { active == null || it.active == active }
      .map { PayerOpsSchemeDto.from(it) }
  }

  @Transactional
  fun createScheme(
    hospitalId: UUID,
    req: PayerOpsSchemeRequest,
  ): PayerOpsSchemeDto {
    val code =
      req.payerCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(code.isNotEmpty() && code.length <= 40) { "PAYEROPS_SCHEME_CODE_INVALID" }
    val name = req.payerName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 200) { "PAYEROPS_SCHEME_NAME_INVALID" }
    val type =
      req.payerType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in PAYER_TYPES) { "PAYEROPS_PAYER_TYPE_INVALID" }
    val saved =
      schemeRepository.save(
        PayerOpsPayerScheme(
          hospitalId = hospitalId,
          payerCode = code,
          payerName = name,
          payerType = type,
          empanelmentNo =
            req.empanelmentNo
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          active = true,
        ),
      )
    return PayerOpsSchemeDto.from(saved)
  }

  @Transactional
  fun updateSchemeStatus(
    id: UUID,
    hospitalId: UUID,
    req: PayerOpsActiveRequest,
  ): PayerOpsSchemeDto {
    val scheme =
      schemeRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PAYEROPS_SCHEME_NOT_FOUND")
    scheme.active = resolveActive(req)
    return PayerOpsSchemeDto.from(schemeRepository.save(scheme))
  }

  // --- Packages ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun packages(
    hospitalId: UUID,
    payerSchemeId: UUID?,
    active: Boolean?,
  ): List<PayerOpsPackageDto> =
    packageRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { payerSchemeId == null || it.payerSchemeId == payerSchemeId }
      .filter { active == null || it.active == active }
      .map { PayerOpsPackageDto.from(it) }

  @Transactional
  fun createPackage(
    hospitalId: UUID,
    req: PayerOpsPackageRequest,
  ): PayerOpsPackageDto {
    val code =
      req.packageCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(code.isNotEmpty() && code.length <= 60) { "PAYEROPS_PACKAGE_CODE_INVALID" }
    val name = req.packageName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 200) { "PAYEROPS_PACKAGE_NAME_INVALID" }
    req.payerSchemeId?.let { findScheme(hospitalId, it) }
    val ceiling = req.ceilingAmountInr?.also { requireNonNegative(it, "PAYEROPS_AMOUNT_INVALID") }
    val rate = req.packageRateInr?.also { requireNonNegative(it, "PAYEROPS_AMOUNT_INVALID") }
    if (ceiling != null && rate != null && rate > ceiling) {
      throw IllegalArgumentException("PAYEROPS_CEILING_EXCEEDED")
    }
    val saved =
      packageRepository.save(
        PayerOpsSchemePackage(
          hospitalId = hospitalId,
          payerSchemeId = req.payerSchemeId,
          packageCode = code,
          packageName = name,
          ceilingAmountInr = ceiling,
          packageRateInr = rate,
          preauthRequired = req.preauthRequired ?: true,
          active = true,
        ),
      )
    return PayerOpsPackageDto.from(saved)
  }

  @Transactional
  fun updatePackageStatus(
    id: UUID,
    hospitalId: UUID,
    req: PayerOpsActiveRequest,
  ): PayerOpsPackageDto {
    val pkg =
      packageRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PAYEROPS_PACKAGE_NOT_FOUND")
    pkg.active = resolveActive(req)
    return PayerOpsPackageDto.from(packageRepository.save(pkg))
  }

  // --- Preauths ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun preauths(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    payerSchemeId: UUID?,
  ): List<PayerOpsPreauthDto> {
    val st = normalizeStatus(status, PREAUTH_STATUSES, "PAYEROPS_PREAUTH_STATUS_INVALID")
    return preauthRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { payerSchemeId == null || it.payerSchemeId == payerSchemeId }
      .filter { st == null || it.status == st }
      .map { PayerOpsPreauthDto.from(it) }
  }

  @Transactional
  fun createPreauth(
    hospitalId: UUID,
    req: PayerOpsPreauthRequest,
  ): PayerOpsPreauthDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PAYEROPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    req.payerSchemeId?.let { findScheme(hospitalId, it) }
    req.packageId?.let { findPackage(hospitalId, it) }
    val estimated = req.estimatedCostInr ?: throw IllegalArgumentException("PAYEROPS_AMOUNT_REQUIRED")
    requireNonNegative(estimated, "PAYEROPS_AMOUNT_INVALID")
    val saved =
      preauthRepository.save(
        PayerOpsPreauthEntity(
          hospitalId = hospitalId,
          patientId = patientId,
          payerSchemeId = req.payerSchemeId,
          packageId = req.packageId,
          diagnosis = req.diagnosis?.trim()?.ifEmpty { null },
          estimatedCostInr = estimated,
          status = "DRAFT",
        ),
      )
    return PayerOpsPreauthDto.from(saved)
  }

  @Transactional
  fun updatePreauthStatus(
    id: UUID,
    hospitalId: UUID,
    req: PayerOpsPreauthStatusRequest,
  ): PayerOpsPreauthDto {
    val status =
      normalizeStatus(req.status, PREAUTH_STATUSES, "PAYEROPS_PREAUTH_STATUS_INVALID")
        ?: throw IllegalArgumentException("PAYEROPS_PREAUTH_STATUS_INVALID")
    val preauth =
      preauthRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PAYEROPS_PREAUTH_NOT_FOUND")
    val wasSubmitted = preauth.submittedAt != null
    preauth.status = status
    req.referenceNo?.let { preauth.referenceNo = it.trim().take(80).ifEmpty { null } }
    req.approvedAmountInr?.let {
      requireNonNegative(it, "PAYEROPS_AMOUNT_INVALID")
      preauth.approvedAmountInr = it
    }
    if (status == "SUBMITTED" && preauth.submittedAt == null) preauth.submittedAt = Instant.now()
    if (status in setOf("APPROVED", "PARTIAL", "REJECTED") && preauth.decidedAt == null) {
      preauth.decidedAt = Instant.now()
    }
    val saved = preauthRepository.save(preauth)
    if (status == "SUBMITTED" && !wasSubmitted) {
      publishEvent(
        eventType = "payerops.preauth_submitted",
        entityType = "preauth_request",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "preauthId" to saved.id,
            "patientId" to saved.patientId,
            "payerSchemeId" to saved.payerSchemeId,
            "packageId" to saved.packageId,
            "estimatedCostInr" to saved.estimatedCostInr,
            "status" to saved.status,
            "location" to "PAYER_OPS",
          ),
      )
    }
    return PayerOpsPreauthDto.from(saved)
  }

  // --- Claims --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun claims(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    payerSchemeId: UUID?,
  ): List<PayerOpsClaimDto> {
    val st = normalizeStatus(status, CLAIM_STATUSES, "PAYEROPS_CLAIM_STATUS_INVALID")
    return claimRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { payerSchemeId == null || it.payerSchemeId == payerSchemeId }
      .filter { st == null || it.status == st }
      .map { PayerOpsClaimDto.from(it) }
  }

  @Transactional
  fun createClaim(
    hospitalId: UUID,
    req: PayerOpsClaimRequest,
  ): PayerOpsClaimDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("PAYEROPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    req.payerSchemeId?.let { findScheme(hospitalId, it) }
    req.preauthId?.let {
      preauthRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("PAYEROPS_PREAUTH_NOT_FOUND")
    }
    val claimed = req.claimedAmountInr ?: throw IllegalArgumentException("PAYEROPS_AMOUNT_REQUIRED")
    requireNonNegative(claimed, "PAYEROPS_AMOUNT_INVALID")
    val saved =
      claimRepository.save(
        PayerOpsClaimSubmission(
          hospitalId = hospitalId,
          patientId = patientId,
          payerSchemeId = req.payerSchemeId,
          preauthId = req.preauthId,
          claimNo =
            req.claimNo
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null } ?: "CLM-${UUID.randomUUID().toString().take(8).uppercase()}",
          claimedAmountInr = claimed,
          status = "DRAFT",
        ),
      )
    return PayerOpsClaimDto.from(saved)
  }

  @Transactional
  fun updateClaimStatus(
    id: UUID,
    hospitalId: UUID,
    req: PayerOpsClaimStatusRequest,
  ): PayerOpsClaimDto {
    val status =
      normalizeStatus(req.status, CLAIM_STATUSES, "PAYEROPS_CLAIM_STATUS_INVALID")
        ?: throw IllegalArgumentException("PAYEROPS_CLAIM_STATUS_INVALID")
    val claim =
      claimRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PAYEROPS_CLAIM_NOT_FOUND")
    val wasSubmitted = claim.submittedAt != null
    val wasSettled = claim.status == "SETTLED"
    claim.status = status
    req.claimNo?.let { claim.claimNo = it.trim().take(80).ifEmpty { null } }
    req.settledAmountInr?.let {
      requireNonNegative(it, "PAYEROPS_AMOUNT_INVALID")
      claim.settledAmountInr = it
    }
    if (status == "SUBMITTED" && claim.submittedAt == null) claim.submittedAt = Instant.now()
    val saved = claimRepository.save(claim)
    if (status == "SUBMITTED" && !wasSubmitted) {
      publishEvent(
        eventType = "payerops.claim_submitted",
        entityType = "claim_submission",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "claimId" to saved.id,
            "patientId" to saved.patientId,
            "payerSchemeId" to saved.payerSchemeId,
            "preauthId" to saved.preauthId,
            "claimNo" to saved.claimNo,
            "claimedAmountInr" to saved.claimedAmountInr,
            "status" to saved.status,
            "location" to "PAYER_OPS",
          ),
      )
    }
    if (status == "SETTLED" && !wasSettled) {
      publishEvent(
        eventType = "payerops.claim_settled",
        entityType = "claim_submission",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "claimId" to saved.id,
            "patientId" to saved.patientId,
            "claimNo" to saved.claimNo,
            "claimedAmountInr" to saved.claimedAmountInr,
            "settledAmountInr" to saved.settledAmountInr,
            "status" to saved.status,
            "location" to "PAYER_OPS",
          ),
      )
    }
    return PayerOpsClaimDto.from(saved)
  }

  // --- Denials -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun denials(
    hospitalId: UUID,
    status: String?,
    claimId: UUID?,
  ): List<PayerOpsDenialDto> {
    val st = normalizeStatus(status, DENIAL_STATUSES, "PAYEROPS_DENIAL_STATUS_INVALID")
    return denialRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { claimId == null || it.claimId == claimId }
      .filter { st == null || it.status == st }
      .map { PayerOpsDenialDto.from(it) }
  }

  @Transactional
  fun createDenial(
    hospitalId: UUID,
    req: PayerOpsDenialRequest,
  ): PayerOpsDenialDto {
    req.claimId?.let { findClaim(hospitalId, it) }
    val code =
      req.denialCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(code.isNotEmpty() && code.length <= 60) { "PAYEROPS_DENIAL_CODE_INVALID" }
    val amount = req.deniedAmountInr ?: throw IllegalArgumentException("PAYEROPS_AMOUNT_REQUIRED")
    requireNonNegative(amount, "PAYEROPS_AMOUNT_INVALID")
    val saved =
      denialRepository.save(
        PayerOpsDenialRecord(
          hospitalId = hospitalId,
          claimId = req.claimId,
          denialCode = code,
          denialReason = req.denialReason?.trim()?.ifEmpty { null },
          deniedAmountInr = amount,
          status = "OPEN",
        ),
      )
    return PayerOpsDenialDto.from(saved)
  }

  @Transactional
  fun updateDenialStatus(
    id: UUID,
    hospitalId: UUID,
    req: PayerOpsDenialStatusRequest,
  ): PayerOpsDenialDto {
    val status =
      normalizeStatus(req.status, DENIAL_STATUSES, "PAYEROPS_DENIAL_STATUS_INVALID")
        ?: throw IllegalArgumentException("PAYEROPS_DENIAL_STATUS_INVALID")
    val denial =
      denialRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PAYEROPS_DENIAL_NOT_FOUND")
    val wasResolved = denial.status == "RESOLVED"
    denial.status = status
    req.appealNotes?.let { denial.appealNotes = it.trim().ifEmpty { null } }
    denial.resolvedAt =
      if (status == "RESOLVED" || status == "UPHELD") {
        denial.resolvedAt ?: Instant.now()
      } else {
        null
      }
    val saved = denialRepository.save(denial)
    if (status == "RESOLVED" && !wasResolved) {
      publishEvent(
        eventType = "payerops.denial_resolved",
        entityType = "denial_record",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "denialId" to saved.id,
            "claimId" to saved.claimId,
            "denialCode" to saved.denialCode,
            "deniedAmountInr" to saved.deniedAmountInr,
            "status" to saved.status,
            "location" to "PAYER_OPS",
          ),
      )
    }
    return PayerOpsDenialDto.from(saved)
  }

  // --- Settlements ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun settlements(
    hospitalId: UUID,
    status: String?,
    claimId: UUID?,
  ): List<PayerOpsSettlementDto> {
    val st = normalizeStatus(status, SETTLEMENT_STATUSES, "PAYEROPS_SETTLEMENT_STATUS_INVALID")
    return settlementRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { claimId == null || it.claimId == claimId }
      .filter { st == null || it.status == st }
      .map { PayerOpsSettlementDto.from(it) }
  }

  @Transactional
  fun createSettlement(
    hospitalId: UUID,
    req: PayerOpsSettlementRequest,
  ): PayerOpsSettlementDto {
    req.claimId?.let { findClaim(hospitalId, it) }
    val amount = req.settledAmountInr ?: throw IllegalArgumentException("PAYEROPS_AMOUNT_REQUIRED")
    requireNonNegative(amount, "PAYEROPS_AMOUNT_INVALID")
    val tds = req.tdsInr ?: BigDecimal.ZERO
    requireNonNegative(tds, "PAYEROPS_AMOUNT_INVALID")
    val saved =
      settlementRepository.save(
        PayerOpsSettlementRecord(
          hospitalId = hospitalId,
          claimId = req.claimId,
          settlementRef =
            req.settlementRef
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null } ?: "SET-${UUID.randomUUID().toString().take(8).uppercase()}",
          settledAmountInr = amount,
          tdsInr = tds,
          status = "PENDING",
        ),
      )
    return PayerOpsSettlementDto.from(saved)
  }

  @Transactional
  fun updateSettlementStatus(
    id: UUID,
    hospitalId: UUID,
    req: PayerOpsSettlementStatusRequest,
  ): PayerOpsSettlementDto {
    val status =
      normalizeStatus(req.status, SETTLEMENT_STATUSES, "PAYEROPS_SETTLEMENT_STATUS_INVALID")
        ?: throw IllegalArgumentException("PAYEROPS_SETTLEMENT_STATUS_INVALID")
    val settlement =
      settlementRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PAYEROPS_SETTLEMENT_NOT_FOUND")
    settlement.status = status
    req.settlementRef?.let { settlement.settlementRef = it.trim().take(80).ifEmpty { null } }
    req.settledAmountInr?.let {
      requireNonNegative(it, "PAYEROPS_AMOUNT_INVALID")
      settlement.settledAmountInr = it
    }
    req.tdsInr?.let {
      requireNonNegative(it, "PAYEROPS_AMOUNT_INVALID")
      settlement.tdsInr = it
    }
    settlement.settledAt =
      if (status == "SETTLED") {
        settlement.settledAt ?: Instant.now()
      } else {
        null
      }
    return PayerOpsSettlementDto.from(settlementRepository.save(settlement))
  }

  // --- Price estimates -----------------------------------------------------
  @Transactional(readOnly = true)
  fun priceEstimates(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PayerOpsPriceEstimateDto> {
    val st = normalizeStatus(status, ESTIMATE_STATUSES, "PAYEROPS_ESTIMATE_STATUS_INVALID")
    return estimateRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PayerOpsPriceEstimateDto.from(it) }
  }

  @Transactional
  fun createPriceEstimate(
    hospitalId: UUID,
    req: PayerOpsPriceEstimateRequest,
  ): PayerOpsPriceEstimateDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    req.packageId?.let { findPackage(hospitalId, it) }
    val amount = req.estimateAmountInr ?: throw IllegalArgumentException("PAYEROPS_AMOUNT_REQUIRED")
    requireNonNegative(amount, "PAYEROPS_AMOUNT_INVALID")
    val saved =
      estimateRepository.save(
        PayerOpsPriceEstimate(
          hospitalId = hospitalId,
          patientId = req.patientId,
          packageId = req.packageId,
          estimateAmountInr = amount,
          validUntil = req.validUntil,
          status = "ISSUED",
          notes = req.notes?.trim()?.ifEmpty { null },
        ),
      )
    return PayerOpsPriceEstimateDto.from(saved)
  }

  @Transactional
  fun updatePriceEstimateStatus(
    id: UUID,
    hospitalId: UUID,
    req: PayerOpsPriceEstimateStatusRequest,
  ): PayerOpsPriceEstimateDto {
    val status =
      normalizeStatus(req.status, ESTIMATE_STATUSES, "PAYEROPS_ESTIMATE_STATUS_INVALID")
        ?: throw IllegalArgumentException("PAYEROPS_ESTIMATE_STATUS_INVALID")
    val estimate =
      estimateRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PAYEROPS_ESTIMATE_NOT_FOUND")
    estimate.status = status
    return PayerOpsPriceEstimateDto.from(estimateRepository.save(estimate))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val schemes = schemeRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val packages = packageRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val preauths = preauthRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val claims = claimRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val denials = denialRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val settlements = settlementRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val estimates = estimateRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activeSchemes" to schemes.count { it.active },
      "activePackages" to packages.count { it.active },
      "submittedPreauths" to preauths.count { it.status == "SUBMITTED" },
      "openClaims" to claims.count { it.status in setOf("DRAFT", "SUBMITTED", "QUERY") },
      "openDenials" to denials.count { it.status == "OPEN" || it.status == "APPEALED" },
      "pendingSettlements" to settlements.count { it.status == "PENDING" || it.status == "PARTIAL" },
      "issuedEstimates" to estimates.count { it.status == "ISSUED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalizeStatus(
    raw: String?,
    allowed: Set<String>,
    code: String,
  ): String? {
    val status = raw?.trim()?.uppercase()?.ifEmpty { null }
    if (status != null) require(status in allowed) { code }
    return status
  }

  private fun resolveActive(req: PayerOpsActiveRequest): Boolean {
    req.active?.let { return it }
    return when (req.status?.trim()?.uppercase()) {
      "ACTIVE" -> true
      "INACTIVE" -> false
      else -> throw IllegalArgumentException("PAYEROPS_STATUS_INVALID")
    }
  }

  private fun requireNonNegative(
    value: BigDecimal,
    code: String,
  ) {
    require(value >= BigDecimal.ZERO) { code }
  }

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("PAYEROPS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "PAYEROPS_PATIENT_NOT_FOUND" }
    return patient
  }

  private fun findScheme(
    hospitalId: UUID,
    id: UUID,
  ): PayerOpsPayerScheme =
    schemeRepository.findByIdAndHospitalId(id, hospitalId)
      ?: throw IllegalArgumentException("PAYEROPS_SCHEME_NOT_FOUND")

  private fun findPackage(
    hospitalId: UUID,
    id: UUID,
  ): PayerOpsSchemePackage =
    packageRepository.findByIdAndHospitalId(id, hospitalId)
      ?: throw IllegalArgumentException("PAYEROPS_PACKAGE_NOT_FOUND")

  private fun findClaim(
    hospitalId: UUID,
    id: UUID,
  ): PayerOpsClaimSubmission =
    claimRepository.findByIdAndHospitalId(id, hospitalId)
      ?: throw IllegalArgumentException("PAYEROPS_CLAIM_NOT_FOUND")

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
        source = "payerops",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }
}
