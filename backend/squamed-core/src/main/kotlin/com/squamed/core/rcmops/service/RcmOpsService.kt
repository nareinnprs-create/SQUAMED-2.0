package com.squamed.core.rcmops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.rcmops.api.AppealCreateRequest
import com.squamed.core.rcmops.api.AppealDecisionRequest
import com.squamed.core.rcmops.api.AppealView
import com.squamed.core.rcmops.api.ArCreateRequest
import com.squamed.core.rcmops.api.ArFollowupView
import com.squamed.core.rcmops.api.ArStatusRequest
import com.squamed.core.rcmops.api.ClaimCreateRequest
import com.squamed.core.rcmops.api.ClaimSettleRequest
import com.squamed.core.rcmops.api.ClaimStatusRequest
import com.squamed.core.rcmops.api.ClaimView
import com.squamed.core.rcmops.api.PreauthCreateRequest
import com.squamed.core.rcmops.api.PreauthStatusRequest
import com.squamed.core.rcmops.api.PreauthView
import com.squamed.core.rcmops.api.RcmOpsSummaryView
import com.squamed.core.rcmops.api.SchemeProgramView
import com.squamed.core.rcmops.domain.ClaimSubmission
import com.squamed.core.rcmops.domain.DenialAppeal
import com.squamed.core.rcmops.domain.PreauthRequest
import com.squamed.core.rcmops.domain.RcmArFollowup
import com.squamed.core.rcmops.repository.ClaimSubmissionRepository
import com.squamed.core.rcmops.repository.DenialAppealRepository
import com.squamed.core.rcmops.repository.PreauthRequestRepository
import com.squamed.core.rcmops.repository.RcmArFollowupRepository
import com.squamed.core.rcmops.repository.SchemeProgramRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.util.UUID

@Service
class RcmOpsService(
  private val schemeProgramRepository: SchemeProgramRepository,
  private val preauthRepository: PreauthRequestRepository,
  private val claimRepository: ClaimSubmissionRepository,
  private val appealRepository: DenialAppealRepository,
  private val arRepository: RcmArFollowupRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  companion object {
    private val ZERO = BigDecimal.ZERO.setScale(2)
    private val ZERO_RATE = BigDecimal.ZERO.setScale(4)

    val PREAUTH_STATUSES = setOf("DRAFT", "SUBMITTED", "QUERY", "APPROVED", "REJECTED", "EXPIRED")
    val CLAIM_STATUSES = setOf("DRAFT", "SUBMITTED", "QUERY", "APPROVED", "PARTIALLY_APPROVED", "REJECTED", "SETTLED")
    val APPEAL_DECISION_STATUSES = setOf("UPHELD", "OVERTURNED", "CLOSED")
    val AR_STATUSES = setOf("OPEN", "PROMISED", "ESCALATED", "RESOLVED")
    val AGING_BUCKETS = listOf("0_30", "31_60", "61_90", "90_PLUS")
  }

  private fun scale(value: BigDecimal): BigDecimal = value.setScale(2, RoundingMode.HALF_UP)

  private fun nonNegative(
    value: BigDecimal,
    code: String,
  ): BigDecimal {
    if (value.signum() < 0) throw IllegalArgumentException(code)
    return scale(value)
  }

  private fun clean(
    value: String?,
    max: Int = 1000,
  ): String? = value?.trim()?.ifBlank { null }?.take(max)

  private fun scheme(code: String) {
    val normalized = code.trim().uppercase()
    if (normalized.isEmpty()) throw IllegalArgumentException("RCMOPS_SCHEME_REQUIRED")
    val row = schemeProgramRepository.findById(normalized).orElse(null)
    if (row == null || !row.isActive) throw IllegalArgumentException("RCMOPS_SCHEME_INVALID")
  }

  private fun publish(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "rcm-ops",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload + mapOf("location" to "RCM"),
      ),
    )
  }

  // -- schemes -------------------------------------------------------------------------------

  @Transactional(readOnly = true)
  fun schemes(): List<SchemeProgramView> =
    schemeProgramRepository.findAllByOrderBySortOrderAscCodeAsc().map {
      SchemeProgramView(
        code = it.code,
        name = it.name,
        authority = it.authority,
        packageCode = it.packageCode,
        packageName = it.packageName,
        ceilingInr = it.ceilingInr,
        preauthRequired = it.preauthRequired,
        isActive = it.isActive,
        sortOrder = it.sortOrder,
      )
    }

  // -- preauths ------------------------------------------------------------------------------

  private fun preauthView(row: PreauthRequest) =
    PreauthView(
      id = row.id,
      hospitalId = row.hospitalId,
      patientId = row.patientId,
      encounterId = row.encounterId,
      schemeCode = row.schemeCode,
      packageCode = row.packageCode,
      diagnosis = row.diagnosis,
      estimatedCostInr = row.estimatedCostInr,
      status = row.status,
      referenceNumber = row.referenceNumber,
      submittedAt = row.submittedAt,
      decidedAt = row.decidedAt,
      queryNotes = row.queryNotes,
      decisionNotes = row.decisionNotes,
      approvedAmountInr = row.approvedAmountInr,
      createdAt = row.createdAt,
      updatedAt = row.updatedAt,
    )

  @Transactional(readOnly = true)
  fun preauths(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<PreauthView> {
    val filter = status?.trim()?.uppercase()?.ifBlank { null }
    val rows =
      if (patientId != null) {
        preauthRepository.findByHospitalIdAndPatientIdOrderByCreatedAtDesc(hospitalId, patientId)
      } else {
        preauthRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      }
    return rows.filter { filter == null || it.status == filter }.map(::preauthView)
  }

  @Transactional
  fun createPreauth(
    hospitalId: UUID,
    request: PreauthCreateRequest,
    actorId: UUID?,
  ): PreauthView {
    scheme(request.schemeCode)
    val estimated = request.estimatedCostInr?.let { nonNegative(it, "RCMOPS_PREAUTH_COST_INVALID") }
    val saved =
      preauthRepository.save(
        PreauthRequest(
          hospitalId = hospitalId,
          patientId = request.patientId,
          encounterId = request.encounterId,
          schemeCode = request.schemeCode.trim().uppercase(),
          packageCode = clean(request.packageCode, 80),
          diagnosis = clean(request.diagnosis),
          estimatedCostInr = estimated,
          status = "DRAFT",
        ).also { it.createdBy = actorId },
      )
    return preauthView(saved)
  }

  @Transactional
  fun updatePreauthStatus(
    hospitalId: UUID,
    id: UUID,
    request: PreauthStatusRequest,
    actorId: UUID?,
  ): PreauthView {
    val row =
      preauthRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RCMOPS_PREAUTH_NOT_FOUND")
    val status = request.status.trim().uppercase()
    if (status !in PREAUTH_STATUSES) throw IllegalArgumentException("RCMOPS_PREAUTH_STATUS_INVALID")
    request.approvedAmountInr?.let { row.approvedAmountInr = nonNegative(it, "RCMOPS_PREAUTH_AMOUNT_INVALID") }
    request.referenceNumber?.let { row.referenceNumber = clean(it, 120) }
    request.queryNotes?.let { row.queryNotes = clean(it) }
    request.decisionNotes?.let { row.decisionNotes = clean(it) }
    row.status = status
    if (status == "SUBMITTED" && row.submittedAt == null) row.submittedAt = Instant.now()
    if (status in setOf("APPROVED", "REJECTED", "EXPIRED")) row.decidedAt = Instant.now()
    row.updatedBy = actorId
    val saved = preauthRepository.save(row)
    publish(
      eventType = "rcmops.preauth_updated",
      entityType = "preauth_request",
      entityId = saved.id,
      hospitalId = hospitalId,
      payload =
        mapOf(
          "preauthId" to saved.id,
          "patientId" to saved.patientId,
          "schemeCode" to saved.schemeCode,
          "status" to saved.status,
          "approvedAmountInr" to saved.approvedAmountInr,
        ),
    )
    return preauthView(saved)
  }

  // -- claims --------------------------------------------------------------------------------

  private fun claimView(row: ClaimSubmission) =
    ClaimView(
      id = row.id,
      hospitalId = row.hospitalId,
      patientId = row.patientId,
      encounterId = row.encounterId,
      invoiceId = row.invoiceId,
      schemeCode = row.schemeCode,
      claimNumber = row.claimNumber,
      claimAmountInr = row.claimAmountInr,
      approvedAmountInr = row.approvedAmountInr,
      status = row.status,
      submittedAt = row.submittedAt,
      settledAt = row.settledAt,
      denialReason = row.denialReason,
      shortfallInr = row.shortfallInr,
      notes = row.notes,
      createdAt = row.createdAt,
      updatedAt = row.updatedAt,
    )

  @Transactional(readOnly = true)
  fun claims(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
  ): List<ClaimView> {
    val filter = status?.trim()?.uppercase()?.ifBlank { null }
    val rows =
      if (patientId != null) {
        claimRepository.findByHospitalIdAndPatientIdOrderByCreatedAtDesc(hospitalId, patientId)
      } else {
        claimRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      }
    return rows.filter { filter == null || it.status == filter }.map(::claimView)
  }

  @Transactional
  fun createClaim(
    hospitalId: UUID,
    request: ClaimCreateRequest,
    actorId: UUID?,
  ): ClaimView {
    scheme(request.schemeCode)
    val amount = nonNegative(request.claimAmountInr, "RCMOPS_CLAIM_AMOUNT_INVALID")
    val claimNumber =
      clean(request.claimNumber, 80) ?: (
        "CLM-" +
          UUID
            .randomUUID()
            .toString()
            .take(8)
            .uppercase()
      )
    if (claimRepository.findByHospitalIdAndClaimNumber(hospitalId, claimNumber) != null) {
      throw IllegalArgumentException("RCMOPS_CLAIM_NUMBER_EXISTS")
    }
    val saved =
      claimRepository.save(
        ClaimSubmission(
          hospitalId = hospitalId,
          patientId = request.patientId,
          encounterId = request.encounterId,
          invoiceId = request.invoiceId,
          schemeCode = request.schemeCode.trim().uppercase(),
          claimNumber = claimNumber,
          claimAmountInr = amount,
          status = "DRAFT",
        ).also { it.createdBy = actorId },
      )
    return claimView(saved)
  }

  @Transactional
  fun updateClaimStatus(
    hospitalId: UUID,
    id: UUID,
    request: ClaimStatusRequest,
    actorId: UUID?,
  ): ClaimView {
    val row =
      claimRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RCMOPS_CLAIM_NOT_FOUND")
    val status = request.status.trim().uppercase()
    if (status !in CLAIM_STATUSES) throw IllegalArgumentException("RCMOPS_CLAIM_STATUS_INVALID")
    request.approvedAmountInr?.let { row.approvedAmountInr = nonNegative(it, "RCMOPS_CLAIM_APPROVED_AMOUNT_INVALID") }
    request.shortfallInr?.let { row.shortfallInr = nonNegative(it, "RCMOPS_CLAIM_SHORTFALL_INVALID") }
    request.denialReason?.let { row.denialReason = clean(it) }
    request.notes?.let { row.notes = clean(it) }
    row.status = status
    if (status == "SUBMITTED" && row.submittedAt == null) row.submittedAt = Instant.now()
    if (status == "SETTLED") row.settledAt = Instant.now()
    row.updatedBy = actorId
    val saved = claimRepository.save(row)
    publish(
      eventType = "rcmops.claim_updated",
      entityType = "claim_submission",
      entityId = saved.id,
      hospitalId = hospitalId,
      payload =
        mapOf(
          "claimId" to saved.id,
          "claimNumber" to saved.claimNumber,
          "schemeCode" to saved.schemeCode,
          "status" to saved.status,
          "claimAmountInr" to saved.claimAmountInr,
          "approvedAmountInr" to saved.approvedAmountInr,
          "shortfallInr" to saved.shortfallInr,
        ),
    )
    return claimView(saved)
  }

  @Transactional
  fun settleClaim(
    hospitalId: UUID,
    id: UUID,
    request: ClaimSettleRequest?,
    actorId: UUID?,
  ): ClaimView {
    val row =
      claimRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RCMOPS_CLAIM_NOT_FOUND")
    val settled =
      request?.settledAmount?.let { nonNegative(it, "RCMOPS_SETTLED_AMOUNT_INVALID") }
        ?: row.approvedAmountInr
        ?: row.claimAmountInr
    row.approvedAmountInr = settled
    row.status = "SETTLED"
    row.settledAt = Instant.now()
    row.updatedBy = actorId
    val saved = claimRepository.save(row)
    publish(
      eventType = "rcmops.claim_updated",
      entityType = "claim_submission",
      entityId = saved.id,
      hospitalId = hospitalId,
      payload =
        mapOf(
          "claimId" to saved.id,
          "claimNumber" to saved.claimNumber,
          "schemeCode" to saved.schemeCode,
          "status" to saved.status,
          "settledAmountInr" to settled,
          "settledAt" to saved.settledAt,
        ),
    )
    return claimView(saved)
  }

  // -- denials & appeals ---------------------------------------------------------------------

  private fun appealView(row: DenialAppeal) =
    AppealView(
      id = row.id,
      hospitalId = row.hospitalId,
      claimId = row.claimId,
      appealNumber = row.appealNumber,
      reasonCode = row.reasonCode,
      reason = row.reason,
      status = row.status,
      filedAt = row.filedAt,
      decidedAt = row.decidedAt,
      recoveredAmountInr = row.recoveredAmountInr,
      notes = row.notes,
      createdAt = row.createdAt,
      updatedAt = row.updatedAt,
    )

  @Transactional(readOnly = true)
  fun appeals(
    hospitalId: UUID,
    status: String?,
    claimId: UUID?,
  ): List<AppealView> {
    val filter = status?.trim()?.uppercase()?.ifBlank { null }
    val rows =
      if (claimId != null) {
        appealRepository.findByHospitalIdAndClaimIdOrderByCreatedAtDesc(hospitalId, claimId)
      } else {
        appealRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      }
    return rows.filter { filter == null || it.status == filter }.map(::appealView)
  }

  @Transactional
  fun createAppeal(
    hospitalId: UUID,
    request: AppealCreateRequest,
    actorId: UUID?,
  ): AppealView {
    claimRepository.findByIdAndHospitalId(request.claimId, hospitalId)
      ?: throw IllegalArgumentException("RCMOPS_CLAIM_NOT_FOUND")
    val reasonCode = clean(request.reasonCode, 40) ?: throw IllegalArgumentException("RCMOPS_APPEAL_REASON_CODE_REQUIRED")
    val reason = clean(request.reason) ?: throw IllegalArgumentException("RCMOPS_APPEAL_REASON_REQUIRED")
    val appealNumber =
      "APL-" +
        UUID
          .randomUUID()
          .toString()
          .take(8)
          .uppercase()
    val saved =
      appealRepository.save(
        DenialAppeal(
          hospitalId = hospitalId,
          claimId = request.claimId,
          appealNumber = appealNumber,
          reasonCode = reasonCode,
          reason = reason,
          status = "OPEN",
        ).also { it.createdBy = actorId },
      )
    return appealView(saved)
  }

  @Transactional
  fun decideAppeal(
    hospitalId: UUID,
    id: UUID,
    request: AppealDecisionRequest,
    actorId: UUID?,
  ): AppealView {
    val row =
      appealRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RCMOPS_APPEAL_NOT_FOUND")
    val status = request.status.trim().uppercase()
    if (status !in APPEAL_DECISION_STATUSES) throw IllegalArgumentException("RCMOPS_APPEAL_STATUS_INVALID")
    request.recoveredAmountInr?.let { row.recoveredAmountInr = nonNegative(it, "RCMOPS_RECOVERED_AMOUNT_INVALID") }
    request.notes?.let { row.notes = clean(it) }
    row.status = status
    row.decidedAt = Instant.now()
    row.updatedBy = actorId
    val saved = appealRepository.save(row)
    publish(
      eventType = "rcmops.appeal_decided",
      entityType = "denial_appeal",
      entityId = saved.id,
      hospitalId = hospitalId,
      payload =
        mapOf(
          "appealId" to saved.id,
          "appealNumber" to saved.appealNumber,
          "claimId" to saved.claimId,
          "status" to saved.status,
          "recoveredAmountInr" to saved.recoveredAmountInr,
        ),
    )
    return appealView(saved)
  }

  // -- AR follow-up --------------------------------------------------------------------------

  private fun arView(row: RcmArFollowup) =
    ArFollowupView(
      id = row.id,
      hospitalId = row.hospitalId,
      claimId = row.claimId,
      invoiceId = row.invoiceId,
      payerName = row.payerName,
      outstandingInr = row.outstandingInr,
      agingBucket = row.agingBucket,
      nextActionDate = row.nextActionDate,
      status = row.status,
      notes = row.notes,
      createdAt = row.createdAt,
      updatedAt = row.updatedAt,
    )

  @Transactional(readOnly = true)
  fun arFollowups(
    hospitalId: UUID,
    status: String?,
    agingBucket: String?,
  ): List<ArFollowupView> {
    val statusFilter = status?.trim()?.uppercase()?.ifBlank { null }
    val bucketFilter = agingBucket?.trim()?.uppercase()?.ifBlank { null }
    return arRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { (statusFilter == null || it.status == statusFilter) && (bucketFilter == null || it.agingBucket == bucketFilter) }
      .map(::arView)
  }

  @Transactional
  fun createAr(
    hospitalId: UUID,
    request: ArCreateRequest,
    actorId: UUID?,
  ): ArFollowupView {
    val payerName = clean(request.payerName, 200) ?: throw IllegalArgumentException("RCMOPS_AR_PAYER_REQUIRED")
    val outstanding = nonNegative(request.outstandingInr, "RCMOPS_AR_OUTSTANDING_INVALID")
    if (outstanding.signum() <= 0) throw IllegalArgumentException("RCMOPS_AR_OUTSTANDING_INVALID")
    val bucket = (
      request.agingBucket
        ?.trim()
        ?.uppercase()
        ?.ifBlank { null } ?: "0_30"
    )
    if (bucket !in AGING_BUCKETS) throw IllegalArgumentException("RCMOPS_AR_AGING_BUCKET_INVALID")
    request.claimId?.let {
      claimRepository.findByIdAndHospitalId(it, hospitalId) ?: throw IllegalArgumentException("RCMOPS_CLAIM_NOT_FOUND")
    }
    val saved =
      arRepository.save(
        RcmArFollowup(
          hospitalId = hospitalId,
          payerName = payerName,
          outstandingInr = outstanding,
          agingBucket = bucket,
          claimId = request.claimId,
          invoiceId = request.invoiceId,
          nextActionDate = request.nextActionDate,
          notes = clean(request.notes),
          status = "OPEN",
        ).also { it.createdBy = actorId },
      )
    return arView(saved)
  }

  @Transactional
  fun updateArStatus(
    hospitalId: UUID,
    id: UUID,
    request: ArStatusRequest,
    actorId: UUID?,
  ): ArFollowupView {
    val row =
      arRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RCMOPS_AR_NOT_FOUND")
    val status = request.status.trim().uppercase()
    if (status !in AR_STATUSES) throw IllegalArgumentException("RCMOPS_AR_STATUS_INVALID")
    row.status = status
    request.notes?.let { row.notes = clean(it) }
    request.nextActionDate?.let { row.nextActionDate = it }
    row.updatedBy = actorId
    return arView(arRepository.save(row))
  }

  // -- summary -------------------------------------------------------------------------------

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): RcmOpsSummaryView {
    val preauths = preauthRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val claims = claimRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val arRows = arRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)

    val pendingPreauths = preauths.count { it.status in setOf("DRAFT", "SUBMITTED", "QUERY") }
    val submittedClaims = claims.count { it.status != "DRAFT" }
    val deniedAmount =
      scale(claims.filter { it.status == "REJECTED" }.fold(ZERO) { acc, row -> acc.add(row.claimAmountInr) })

    val byBucket =
      AGING_BUCKETS.associateWith { bucket ->
        scale(
          arRows
            .filter { it.status != "RESOLVED" && it.agingBucket == bucket }
            .fold(ZERO) { acc, row -> acc.add(row.outstandingInr) },
        )
      }
    val arTotal = scale(byBucket.values.fold(ZERO) { acc, value -> acc.add(value) })

    val submitted = claims.filter { it.status != "DRAFT" }
    val billed = submitted.fold(ZERO) { acc, row -> acc.add(row.claimAmountInr) }
    val collected =
      scale(
        submitted
          .filter { it.status in setOf("APPROVED", "PARTIALLY_APPROVED", "SETTLED") }
          .fold(ZERO) { acc, row -> acc.add(row.approvedAmountInr ?: BigDecimal.ZERO) },
      )
    val collectionRate = if (billed.signum() > 0) collected.divide(billed, 4, RoundingMode.HALF_UP) else ZERO_RATE

    return RcmOpsSummaryView(
      pendingPreauths = pendingPreauths,
      submittedClaims = submittedClaims,
      deniedAmountInr = deniedAmount,
      arOutstandingByBucket = byBucket,
      collectionRate = collectionRate,
      arOutstandingTotalInr = arTotal,
    )
  }
}
