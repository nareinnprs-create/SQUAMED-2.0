package com.squamed.core.insurance.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.billing.api.PaymentCreateDto
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.billing.repository.PaymentRepository
import com.squamed.core.billing.service.BillingService
import com.squamed.core.insurance.api.ArFollowUpActivityRequest
import com.squamed.core.insurance.api.ArFollowUpRequest
import com.squamed.core.insurance.api.DenialAssignRequest
import com.squamed.core.insurance.api.DenialFollowUpRequest
import com.squamed.core.insurance.api.DenialResolveRequest
import com.squamed.core.insurance.api.RemittanceCreateRequest
import com.squamed.core.insurance.api.RemittanceLineRequest
import com.squamed.core.insurance.api.SettlementReconRequest
import com.squamed.core.insurance.domain.ArFollowUp
import com.squamed.core.insurance.domain.Claim
import com.squamed.core.insurance.domain.ClaimDenial
import com.squamed.core.insurance.domain.ClaimScrubRun
import com.squamed.core.insurance.domain.ClaimStatusHistory
import com.squamed.core.insurance.domain.RemittanceBatch
import com.squamed.core.insurance.domain.RemittanceLine
import com.squamed.core.insurance.domain.SettlementRecon
import com.squamed.core.insurance.repository.ArFollowUpRepository
import com.squamed.core.insurance.repository.ClaimDenialRepository
import com.squamed.core.insurance.repository.ClaimLineRepository
import com.squamed.core.insurance.repository.ClaimRepository
import com.squamed.core.insurance.repository.ClaimScrubRunRepository
import com.squamed.core.insurance.repository.ClaimStatusHistoryRepository
import com.squamed.core.insurance.repository.InsurancePolicyRepository
import com.squamed.core.insurance.repository.PreauthRepository
import com.squamed.core.insurance.repository.RemittanceBatchRepository
import com.squamed.core.insurance.repository.RemittanceLineRepository
import com.squamed.core.insurance.repository.SettlementReconRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

data class ClaimScrubRunView(
  val id: UUID?,
  val claimId: UUID,
  val status: String,
  val score: Int,
  val issues: JsonNode,
  val scrubbedBy: UUID?,
  val scrubbedAt: Instant,
) {
  companion object {
    fun from(entity: ClaimScrubRun) =
      ClaimScrubRunView(
        entity.id,
        entity.claimId,
        entity.status,
        entity.score,
        entity.issues,
        entity.scrubbedBy,
        entity.scrubbedAt,
      )
  }
}

data class ScrubWorkItemView(
  val claimId: UUID,
  val claimNumber: String,
  val claimStatus: String,
  val payerId: UUID,
  val totalAmount: BigDecimal,
  val denialRisk: Int,
  val scrubStatus: String?,
  val scrubScore: Int?,
  val scrubbedAt: Instant?,
)

data class DenialWorkItemView(
  val id: UUID?,
  val claimId: UUID,
  val claimNumber: String,
  val patientId: UUID,
  val payerId: UUID,
  val invoiceId: UUID,
  val invoiceNumber: String? = null,
  val invoiceTotalInr: BigDecimal? = null,
  val invoiceAmountDueInr: BigDecimal? = null,
  val patientName: String? = null,
  val admissionId: UUID? = null,
  val code: String,
  val reason: String,
  val status: String,
  val priority: String,
  val assignedTo: UUID?,
  val dueDate: LocalDate?,
  val notes: String?,
  val resolutionNote: String?,
  val resolved: Boolean,
  val resolvedAt: Instant?,
  val createdAt: Instant?,
)

data class ArFollowUpView(
  val id: UUID?,
  val hospitalId: UUID,
  val claimId: UUID?,
  val invoiceId: UUID?,
  val payerId: UUID?,
  val ownerId: UUID?,
  val status: String,
  val promisedAmountInr: BigDecimal?,
  val nextFollowUpDate: LocalDate?,
  val lastContactAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ArFollowUp) =
      ArFollowUpView(
        entity.id,
        entity.hospitalId,
        entity.claimId,
        entity.invoiceId,
        entity.payerId,
        entity.ownerId,
        entity.status,
        entity.promisedAmountInr,
        entity.nextFollowUpDate,
        entity.lastContactAt,
        entity.notes,
        entity.createdAt,
        entity.updatedAt,
      )
  }
}

data class RemittanceLineView(
  val id: UUID?,
  val batchId: UUID,
  val claimId: UUID?,
  val claimNumber: String?,
  val invoiceId: UUID?,
  val billedAmountInr: BigDecimal,
  val allowedAmountInr: BigDecimal,
  val paidAmountInr: BigDecimal,
  val patientResponsibilityInr: BigDecimal,
  val denialCode: String?,
  val denialReason: String?,
  val status: String,
  val postedAt: Instant?,
) {
  companion object {
    fun from(entity: RemittanceLine) =
      RemittanceLineView(
        entity.id,
        entity.batchId,
        entity.claimId,
        entity.claimNumber,
        entity.invoiceId,
        entity.billedAmountInr,
        entity.allowedAmountInr,
        entity.paidAmountInr,
        entity.patientResponsibilityInr,
        entity.denialCode,
        entity.denialReason,
        entity.status,
        entity.postedAt,
      )
  }
}

data class RemittanceBatchView(
  val id: UUID?,
  val hospitalId: UUID,
  val payerId: UUID?,
  val batchNumber: String,
  val remittanceDate: LocalDate,
  val totalBilledInr: BigDecimal,
  val totalAllowedInr: BigDecimal,
  val totalPaidInr: BigDecimal,
  val totalPatientRespInr: BigDecimal,
  val status: String,
  val sourceReference: String?,
  val notes: String?,
  val lines: List<RemittanceLineView> = emptyList(),
) {
  companion object {
    fun from(
      entity: RemittanceBatch,
      lines: List<RemittanceLine>,
    ) = RemittanceBatchView(
      entity.id,
      entity.hospitalId,
      entity.payerId,
      entity.batchNumber,
      entity.remittanceDate,
      entity.totalBilledInr,
      entity.totalAllowedInr,
      entity.totalPaidInr,
      entity.totalPatientRespInr,
      entity.status,
      entity.sourceReference,
      entity.notes,
      lines.map { RemittanceLineView.from(it) },
    )
  }
}

data class SettlementReconView(
  val id: UUID?,
  val hospitalId: UUID,
  val payerId: UUID?,
  val periodStart: LocalDate,
  val periodEnd: LocalDate,
  val expectedAmountInr: BigDecimal,
  val postedAmountInr: BigDecimal,
  val varianceInr: BigDecimal,
  val status: String,
  val notes: String?,
) {
  companion object {
    fun from(entity: SettlementRecon) =
      SettlementReconView(
        entity.id,
        entity.hospitalId,
        entity.payerId,
        entity.periodStart,
        entity.periodEnd,
        entity.expectedAmountInr,
        entity.postedAmountInr,
        entity.varianceInr,
        entity.status,
        entity.notes,
      )
  }
}

@Service
class RcmInsuranceService(
  private val claimRepository: ClaimRepository,
  private val claimLineRepository: ClaimLineRepository,
  private val historyRepository: ClaimStatusHistoryRepository,
  private val denialRepository: ClaimDenialRepository,
  private val policyRepository: InsurancePolicyRepository,
  private val preauthRepository: PreauthRepository,
  private val scrubRunRepository: ClaimScrubRunRepository,
  private val arFollowUpRepository: ArFollowUpRepository,
  private val remittanceBatchRepository: RemittanceBatchRepository,
  private val remittanceLineRepository: RemittanceLineRepository,
  private val settlementReconRepository: SettlementReconRepository,
  private val invoiceRepository: InvoiceRepository,
  private val paymentRepository: PaymentRepository,
  private val billingService: BillingService,
  private val objectMapper: ObjectMapper,
  private val jdbcTemplate: org.springframework.jdbc.core.JdbcTemplate,
) {
  private val money = BigDecimal("0.01")
  private val denialPriorities = setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")
  private val arStatuses = setOf("OPEN", "CONTACTED", "PROMISED", "ESCALATED", "CLOSED")

  private fun claim(
    id: UUID,
    hospitalId: UUID,
  ): Claim =
    claimRepository.findByIdAndHospitalId(id, hospitalId)
      ?: throw IllegalArgumentException("INSURANCE_CLAIM_NOT_FOUND")

  private fun history(
    claim: Claim,
    status: String,
    note: String?,
    actorId: UUID?,
  ) {
    historyRepository.save(ClaimStatusHistory(claimId = claim.id!!, status = status, note = note?.take(400)).also { it.createdBy = actorId })
  }

  // -- M17 claim scrubbing ---------------------------------------------------

  @Transactional
  fun scrubClaim(
    hospitalId: UUID,
    claimId: UUID,
    actorId: UUID?,
  ): ClaimScrubRunView {
    val claim = claim(claimId, hospitalId)
    val policy = policyRepository.findByIdAndHospitalId(claim.policyId, hospitalId)
    val lines = claimLineRepository.findByClaimIdOrderByOrdinalAsc(claimId)
    val invoice = invoiceRepository.findById(claim.invoiceId).orElse(null)
    val issues = mutableListOf<Map<String, Any?>>()

    fun issue(
      code: String,
      severity: String,
      message: String,
    ) {
      issues += mapOf("code" to code, "severity" to severity, "message" to message)
    }

    if (lines.isEmpty()) issue("NO_LINES", "HIGH", "Claim has no lines")
    if (claim.totalAmount.signum() <= 0) issue("ZERO_TOTAL", "HIGH", "Claim total must be positive")
    if (claim.icdCodes.isNullOrBlank()) issue("ICD_MISSING", "HIGH", "No ICD diagnosis codes on the claim")
    if (policy == null) {
      issue("POLICY_MISSING", "HIGH", "Policy not found for this hospital")
    } else {
      if (policy.status != "ACTIVE") issue("POLICY_INACTIVE", "HIGH", "Policy status is ${policy.status}")
      if (claim.patientId != policy.patientId) issue("PATIENT_MISMATCH", "HIGH", "Claim patient does not match policy patient")
      val today = LocalDate.now()
      if (today.isBefore(policy.validFrom) || (policy.validTo != null && today.isAfter(policy.validTo))) {
        issue("POLICY_EXPIRED", "HIGH", "Policy is outside its validity window")
      }
    }
    val approvedPreauth =
      preauthRepository.findByPolicyIdAndStatus(claim.policyId, "APPROVED").fold(BigDecimal.ZERO) { acc, p ->
        acc + (p.approvedAmount ?: BigDecimal.ZERO)
      }
    if (claim.totalAmount >= BigDecimal("25000") && approvedPreauth < claim.totalAmount) {
      issue("PREAUTH_MISSING", "MEDIUM", "No approved pre-authorisation covering ${claim.totalAmount}")
    }
    if (invoice == null) {
      issue("INVOICE_MISSING", "HIGH", "Linked invoice not found")
    } else if (invoice.status == "cancelled") {
      issue("INVOICE_CANCELLED", "HIGH", "Linked invoice is cancelled")
    }
    val lineTotal = lines.fold(BigDecimal.ZERO) { acc, line -> acc + line.totalAmount }
    if (lines.isNotEmpty() && lineTotal.subtract(claim.totalAmount).abs() > money) {
      issue("LINE_TOTAL_MISMATCH", "MEDIUM", "Claim lines total $lineTotal does not match claim total ${claim.totalAmount}")
    }
    val duplicates = lines.groupBy { Triple(it.description, it.quantity, it.unitPrice) }.filter { it.value.size > 1 }
    if (duplicates.isNotEmpty()) issue("DUPLICATE_LINES", "LOW", "${duplicates.size} duplicate line group(s)")
    if (claim.denialRisk >= 60) issue("HIGH_DENIAL_RISK", "MEDIUM", "Predicted denial risk is ${claim.denialRisk}/100")

    val deduction =
      issues.fold(0) { acc, row ->
        acc +
          when (row["severity"]) {
            "HIGH" -> 35
            "MEDIUM" -> 15
            else -> 5
          }
      }
    val score = (100 - deduction).coerceIn(0, 100)
    val hasHigh = issues.any { it["severity"] == "HIGH" }
    val status =
      if (hasHigh) {
        "FAILED"
      } else if (issues.isNotEmpty()) {
        "WARN"
      } else {
        "PASSED"
      }
    val saved =
      scrubRunRepository.save(
        ClaimScrubRun(
          hospitalId = hospitalId,
          claimId = claimId,
          status = status,
          score = score,
          issues = objectMapper.valueToTree<JsonNode>(issues),
          scrubbedBy = actorId,
          scrubbedAt = Instant.now(),
        ).also { it.createdBy = actorId },
      )
    return ClaimScrubRunView.from(saved)
  }

  @Transactional(readOnly = true)
  fun latestScrub(
    hospitalId: UUID,
    claimId: UUID,
  ): ClaimScrubRunView? {
    claim(claimId, hospitalId)
    return scrubRunRepository.findFirstByClaimIdOrderByScrubbedAtDesc(claimId)?.let { ClaimScrubRunView.from(it) }
  }

  @Transactional(readOnly = true)
  fun scrubWorklist(
    hospitalId: UUID,
    status: String?,
  ): List<ScrubWorkItemView> {
    val filter = status?.trim()?.uppercase()?.ifBlank { null }
    return claimRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .map { claim ->
        val run = scrubRunRepository.findFirstByClaimIdOrderByScrubbedAtDesc(claim.id!!)
        ScrubWorkItemView(
          claimId = claim.id!!,
          claimNumber = claim.claimNumber,
          claimStatus = claim.status,
          payerId = claim.payerId,
          totalAmount = claim.totalAmount,
          denialRisk = claim.denialRisk,
          scrubStatus = run?.status,
          scrubScore = run?.score,
          scrubbedAt = run?.scrubbedAt,
        )
      }.filter { filter == null || it.scrubStatus == filter || it.claimStatus == filter }
  }

  // -- M17 denial worklist ---------------------------------------------------

  private fun denialView(denial: ClaimDenial): DenialWorkItemView {
    val claim =
      claimRepository.findById(denial.claimId).orElseThrow { IllegalArgumentException("INSURANCE_CLAIM_NOT_FOUND") }
    val effectiveStatus = if (denial.resolved) "RESOLVED" else denial.status
    val invoiceId = denial.invoiceId ?: claim.invoiceId
    val invoice = invoiceRepository.findById(invoiceId).orElse(null)
    val patientName =
      jdbcTemplate
        .queryForList(
          "select trim(coalesce(first_name, '') || ' ' || coalesce(last_name, '')) as name from patient.patient_record where id = ?",
          claim.patientId,
        ).firstOrNull()
        ?.get("name")
        ?.toString()
        ?.trim()
        ?.ifBlank { null }
    return DenialWorkItemView(
      id = denial.id,
      claimId = denial.claimId,
      claimNumber = claim.claimNumber,
      patientId = claim.patientId,
      payerId = claim.payerId,
      invoiceId = invoiceId,
      invoiceNumber = invoice?.invoiceNumber,
      invoiceTotalInr = invoice?.totalInr,
      invoiceAmountDueInr = invoice?.amountDueInr,
      patientName = patientName,
      admissionId = claim.admissionId,
      code = denial.code,
      reason = denial.reason,
      status = effectiveStatus,
      priority = denial.priority,
      assignedTo = denial.assignedTo,
      dueDate = denial.dueDate,
      notes = denial.notes,
      resolutionNote = denial.resolutionNote,
      resolved = denial.resolved,
      resolvedAt = denial.resolvedAt,
      createdAt = denial.createdAt,
    )
  }

  @Transactional(readOnly = true)
  fun denialWorklist(
    hospitalId: UUID,
    status: String?,
    assignedTo: UUID? = null,
  ): List<DenialWorkItemView> {
    val filter = status?.trim()?.uppercase()?.ifBlank { null }
    return denialRepository
      .findAllForHospital(hospitalId)
      .map(::denialView)
      .filter { (filter == null || it.status == filter) && (assignedTo == null || it.assignedTo == assignedTo) }
  }

  @Transactional
  fun assignDenial(
    hospitalId: UUID,
    denialId: UUID,
    request: DenialAssignRequest,
    actorId: UUID?,
  ): DenialWorkItemView {
    val denial =
      denialRepository.findByIdForHospital(denialId, hospitalId)
        ?: throw IllegalArgumentException("INSURANCE_DENIAL_NOT_FOUND")
    if (denial.resolved) throw IllegalStateException("INSURANCE_DENIAL_ALREADY_RESOLVED")
    if (request.priority != null) {
      val priority = request.priority.trim().uppercase()
      if (priority !in denialPriorities) throw IllegalArgumentException("INSURANCE_DENIAL_PRIORITY_INVALID")
      denial.priority = priority
    }
    if (request.assignedTo != null) denial.assignedTo = request.assignedTo
    if (request.dueDate != null) denial.dueDate = request.dueDate
    if (request.notes != null) {
      denial.notes =
        request.notes
          .trim()
          .ifBlank { null }
          ?.take(400)
    }
    if (denial.status == "OPEN") denial.status = "IN_PROGRESS"
    denial.updatedBy = actorId
    return denialView(denialRepository.save(denial))
  }

  @Transactional
  fun createDenialFollowUp(
    hospitalId: UUID,
    denialId: UUID,
    request: DenialFollowUpRequest,
    actorId: UUID?,
  ): ArFollowUpView {
    val denial =
      denialRepository.findByIdForHospital(denialId, hospitalId)
        ?: throw IllegalArgumentException("INSURANCE_DENIAL_NOT_FOUND")
    if (denial.resolved) throw IllegalStateException("INSURANCE_DENIAL_ALREADY_RESOLVED")
    val claim =
      claimRepository.findByIdAndHospitalId(denial.claimId, hospitalId)
        ?: throw IllegalArgumentException("INSURANCE_CLAIM_NOT_FOUND")
    val promised = request.promisedAmountInr?.setScale(2, RoundingMode.HALF_UP)
    if (promised != null && promised.signum() < 0) throw IllegalArgumentException("AR_PROMISED_AMOUNT_INVALID")
    val noteParts =
      listOfNotNull(
        "Denial ${denial.code}: ${denial.reason}",
        request.notes?.trim()?.ifBlank { null },
        request.promisedDate?.let { "Promised date $it" },
      )
    val saved =
      arFollowUpRepository.save(
        ArFollowUp(
          hospitalId = hospitalId,
          claimId = claim.id,
          invoiceId = denial.invoiceId ?: claim.invoiceId,
          payerId = claim.payerId,
          ownerId = request.ownerId ?: actorId,
          status = "OPEN",
          promisedAmountInr = promised,
          nextFollowUpDate = request.nextFollowUpDate ?: LocalDate.now().plusDays(7),
          notes = noteParts.joinToString(" | ").take(400),
        ).also { it.createdBy = actorId },
      )
    return ArFollowUpView.from(saved)
  }

  @Transactional
  fun resolveDenial(
    hospitalId: UUID,
    denialId: UUID,
    request: DenialResolveRequest,
    actorId: UUID?,
  ): DenialWorkItemView {
    val denial =
      denialRepository.findByIdForHospital(denialId, hospitalId)
        ?: throw IllegalArgumentException("INSURANCE_DENIAL_NOT_FOUND")
    if (denial.resolved) throw IllegalStateException("INSURANCE_DENIAL_ALREADY_RESOLVED")
    val note = request.resolutionNote.trim()
    if (note.isEmpty()) throw IllegalArgumentException("INSURANCE_DENIAL_RESOLUTION_REQUIRED")
    denial.resolved = true
    denial.status = "RESOLVED"
    denial.resolutionNote = note.take(400)
    denial.resolvedAt = Instant.now()
    denial.updatedBy = actorId
    return denialView(denialRepository.save(denial))
  }

  // -- M17 AR follow-up ------------------------------------------------------

  @Transactional
  fun createArFollowUp(
    hospitalId: UUID,
    request: ArFollowUpRequest,
    actorId: UUID?,
  ): ArFollowUpView {
    if (request.claimId == null && request.invoiceId == null) throw IllegalArgumentException("AR_FOLLOWUP_TARGET_REQUIRED")
    var payerId = request.payerId
    var invoiceId = request.invoiceId
    request.claimId?.let { claimId ->
      val claim = claim(claimId, hospitalId)
      if (payerId == null) payerId = claim.payerId
      if (invoiceId == null) invoiceId = claim.invoiceId
    }
    invoiceId?.let { id ->
      val invoice = invoiceRepository.findById(id).orElseThrow { IllegalArgumentException("INVOICE_NOT_FOUND") }
      if (invoice.hospitalId != hospitalId) throw IllegalArgumentException("INVOICE_NOT_FOUND")
    }
    val promised = request.promisedAmountInr?.setScale(2, RoundingMode.HALF_UP)
    if (promised != null && promised.signum() < 0) throw IllegalArgumentException("AR_PROMISED_AMOUNT_INVALID")
    val saved =
      arFollowUpRepository.save(
        ArFollowUp(
          hospitalId = hospitalId,
          claimId = request.claimId,
          invoiceId = invoiceId,
          payerId = payerId,
          ownerId = request.ownerId ?: actorId,
          status = "OPEN",
          promisedAmountInr = promised,
          nextFollowUpDate = request.nextFollowUpDate ?: LocalDate.now().plusDays(7),
          notes =
            request.notes
              ?.trim()
              ?.ifBlank { null }
              ?.take(400),
        ).also { it.createdBy = actorId },
      )
    return ArFollowUpView.from(saved)
  }

  @Transactional(readOnly = true)
  fun listArFollowUps(
    hospitalId: UUID,
    status: String?,
  ): List<ArFollowUpView> {
    val filter = status?.trim()?.uppercase()?.ifBlank { null }
    val rows = arFollowUpRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return rows.filter { filter == null || it.status == filter }.map { ArFollowUpView.from(it) }
  }

  @Transactional
  fun recordArActivity(
    hospitalId: UUID,
    id: UUID,
    request: ArFollowUpActivityRequest,
    actorId: UUID?,
  ): ArFollowUpView {
    val row =
      arFollowUpRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AR_FOLLOWUP_NOT_FOUND")
    val status = request.status.trim().uppercase()
    if (status !in arStatuses) throw IllegalArgumentException("AR_STATUS_INVALID")
    if (request.promisedAmountInr != null && request.promisedAmountInr.signum() < 0) {
      throw IllegalArgumentException("AR_PROMISED_AMOUNT_INVALID")
    }
    row.status = status
    row.lastContactAt = Instant.now()
    if (request.note != null) {
      row.notes =
        request.note
          .trim()
          .ifBlank { null }
          ?.take(400)
    }
    if (request.nextFollowUpDate != null) row.nextFollowUpDate = request.nextFollowUpDate
    if (request.promisedAmountInr != null) row.promisedAmountInr = request.promisedAmountInr.setScale(2, RoundingMode.HALF_UP)
    if (request.ownerId != null) row.ownerId = request.ownerId
    row.updatedBy = actorId
    return ArFollowUpView.from(arFollowUpRepository.save(row))
  }

  // -- M17 remittance / EOB posting -----------------------------------------

  @Transactional
  fun createRemittance(
    hospitalId: UUID,
    request: RemittanceCreateRequest,
    actorId: UUID?,
  ): RemittanceBatchView {
    if (request.lines.isEmpty()) throw IllegalArgumentException("REMITTANCE_LINES_REQUIRED")
    val batchNumber =
      request.batchNumber?.trim()?.ifBlank { null } ?: (
        "RMT-" +
          UUID
            .randomUUID()
            .toString()
            .take(8)
            .uppercase()
      )
    if (remittanceBatchRepository.findByHospitalIdAndBatchNumber(hospitalId, batchNumber) != null) {
      throw IllegalArgumentException("REMITTANCE_BATCH_EXISTS")
    }
    val resolvedLines = request.lines.map { line -> resolveRemittanceLine(hospitalId, line) }
    val totalBilled = resolvedLines.fold(BigDecimal.ZERO) { acc, row -> acc + row.billedAmountInr }
    val totalAllowed = resolvedLines.fold(BigDecimal.ZERO) { acc, row -> acc + row.allowedAmountInr }
    val totalPaid = resolvedLines.fold(BigDecimal.ZERO) { acc, row -> acc + row.paidAmountInr }
    val totalPatient = resolvedLines.fold(BigDecimal.ZERO) { acc, row -> acc + row.patientResponsibilityInr }
    val batch =
      remittanceBatchRepository.save(
        RemittanceBatch(
          hospitalId = hospitalId,
          payerId = request.payerId,
          batchNumber = batchNumber,
          remittanceDate = request.remittanceDate ?: LocalDate.now(),
          totalBilledInr = totalBilled.setScale(2, RoundingMode.HALF_UP),
          totalAllowedInr = totalAllowed.setScale(2, RoundingMode.HALF_UP),
          totalPaidInr = totalPaid.setScale(2, RoundingMode.HALF_UP),
          totalPatientRespInr = totalPatient.setScale(2, RoundingMode.HALF_UP),
          status = "RECEIVED",
          sourceReference = request.sourceReference?.trim()?.ifBlank { null },
          notes =
            request.notes
              ?.trim()
              ?.ifBlank { null }
              ?.take(400),
        ).also { it.createdBy = actorId },
      )
    val savedLines =
      resolvedLines.map { row ->
        remittanceLineRepository.save(
          RemittanceLine(
            hospitalId = hospitalId,
            batchId = batch.id!!,
            claimId = row.claimId,
            claimNumber = row.claimNumber,
            invoiceId = row.invoiceId,
            billedAmountInr = row.billedAmountInr,
            allowedAmountInr = row.allowedAmountInr,
            paidAmountInr = row.paidAmountInr,
            patientResponsibilityInr = row.patientResponsibilityInr,
            denialCode = row.denialCode,
            denialReason = row.denialReason,
          ).also { it.createdBy = actorId },
        )
      }
    return RemittanceBatchView.from(batch, savedLines)
  }

  private fun resolveRemittanceLine(
    hospitalId: UUID,
    line: RemittanceLineRequest,
  ): RemittanceLine {
    val amounts = listOf(line.billedAmountInr, line.allowedAmountInr, line.paidAmountInr, line.patientResponsibilityInr)
    if (amounts.any { it.signum() < 0 }) throw IllegalArgumentException("REMITTANCE_AMOUNT_INVALID")
    var claimId = line.claimId
    var claimNumber = line.claimNumber?.trim()?.ifBlank { null }
    var invoiceId = line.invoiceId
    if (claimId == null && claimNumber != null) {
      val match = claimRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).firstOrNull { it.claimNumber == claimNumber }
      if (match != null) {
        claimId = match.id
        invoiceId = invoiceId ?: match.invoiceId
      }
    }
    if (claimId != null) {
      val claim = claim(claimId, hospitalId)
      if (claimNumber == null) claimNumber = claim.claimNumber
      if (invoiceId == null) invoiceId = claim.invoiceId
    }
    if (claimId == null && invoiceId == null && claimNumber == null) {
      throw IllegalArgumentException("REMITTANCE_LINE_TARGET_REQUIRED")
    }
    return RemittanceLine(
      hospitalId = hospitalId,
      batchId = UUID.randomUUID(),
      claimId = claimId,
      claimNumber = claimNumber,
      invoiceId = invoiceId,
      billedAmountInr = line.billedAmountInr.setScale(2, RoundingMode.HALF_UP),
      allowedAmountInr = line.allowedAmountInr.setScale(2, RoundingMode.HALF_UP),
      paidAmountInr = line.paidAmountInr.setScale(2, RoundingMode.HALF_UP),
      patientResponsibilityInr = line.patientResponsibilityInr.setScale(2, RoundingMode.HALF_UP),
      denialCode =
        line.denialCode
          ?.trim()
          ?.ifBlank { null }
          ?.take(40),
      denialReason =
        line.denialReason
          ?.trim()
          ?.ifBlank { null }
          ?.take(400),
    )
  }

  @Transactional(readOnly = true)
  fun listRemittances(hospitalId: UUID): List<RemittanceBatchView> =
    remittanceBatchRepository.findByHospitalIdOrderByRemittanceDateDesc(hospitalId).map { batch ->
      RemittanceBatchView.from(batch, remittanceLineRepository.findByBatchIdOrderByCreatedAtAsc(batch.id!!))
    }

  @Transactional(readOnly = true)
  fun remittance(
    hospitalId: UUID,
    batchId: UUID,
  ): RemittanceBatchView {
    val batch =
      remittanceBatchRepository.findByIdAndHospitalId(batchId, hospitalId)
        ?: throw IllegalArgumentException("REMITTANCE_BATCH_NOT_FOUND")
    return RemittanceBatchView.from(batch, remittanceLineRepository.findByBatchIdOrderByCreatedAtAsc(batchId))
  }

  @Transactional
  fun postRemittance(
    hospitalId: UUID,
    batchId: UUID,
    actorId: UUID?,
  ): RemittanceBatchView {
    val batch =
      remittanceBatchRepository.findByIdAndHospitalId(batchId, hospitalId)
        ?: throw IllegalArgumentException("REMITTANCE_BATCH_NOT_FOUND")
    if (batch.status == "POSTED") throw IllegalStateException("REMITTANCE_ALREADY_POSTED")
    val lines = remittanceLineRepository.findByBatchIdOrderByCreatedAtAsc(batchId)
    val now = Instant.now()
    lines.forEach { line ->
      if (line.status != "PENDING") return@forEach
      val claim =
        line.claimId?.let { claimId -> claimRepository.findByIdAndHospitalId(claimId, hospitalId) }
          ?: line.claimNumber?.let { number ->
            claimRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).firstOrNull { it.claimNumber == number }
          }
      val denialCode = line.denialCode
      if (!denialCode.isNullOrBlank()) {
        if (claim != null) {
          denialRepository.save(
            ClaimDenial(
              claimId = claim.id!!,
              code = denialCode.take(40),
              reason = (line.denialReason ?: "Denied in remittance ${batch.batchNumber}").take(400),
              hospitalId = hospitalId,
              invoiceId = claim.invoiceId,
              priority = "HIGH",
            ).also { it.createdBy = actorId },
          )
          claim.status = "DENIED"
          claim.updatedBy = actorId
          claimRepository.save(claim)
          history(claim, "DENIED", "EOB ${batch.batchNumber}: $denialCode", actorId)
          val invoice = invoiceRepository.findById(claim.invoiceId).orElse(null)
          if (invoice != null) {
            invoice.insuranceClaimStatus = "DENIED"
            invoiceRepository.save(invoice)
          }
        }
        line.status = "DENIED"
        line.postedAt = now
        remittanceLineRepository.save(line)
        return@forEach
      }
      if (line.paidAmountInr.signum() > 0) {
        val invoiceId = claim?.invoiceId ?: line.invoiceId
        if (invoiceId == null) throw IllegalArgumentException("REMITTANCE_INVOICE_NOT_FOUND")
        val invoice = invoiceRepository.findById(invoiceId).orElseThrow { IllegalArgumentException("REMITTANCE_INVOICE_NOT_FOUND") }
        if (invoice.hospitalId != hospitalId) throw IllegalArgumentException("REMITTANCE_INVOICE_NOT_FOUND")
        if (invoice.status != "cancelled") {
          val postable = line.paidAmountInr.min(invoice.amountDueInr)
          if (postable.signum() > 0) {
            billingService.recordPayment(
              invoice.id!!,
              PaymentCreateDto(
                method = "insurance",
                amountInr = postable,
                reference = "EOB ${batch.batchNumber} claim ${line.claimNumber ?: claim?.claimNumber ?: ""}".trim(),
              ),
              actorId,
              hospitalId,
            )
          }
          val refreshed = invoiceRepository.findById(invoice.id!!).orElse(invoice)
          refreshed.insuranceClaimStatus = "SETTLED"
          invoiceRepository.save(refreshed)
        }
        if (claim != null) {
          claim.settledAmount = (claim.settledAmount ?: BigDecimal.ZERO).add(line.paidAmountInr).setScale(2, RoundingMode.HALF_UP)
          claim.settledAt = now
          claim.status = "SETTLED"
          claim.updatedBy = actorId
          claimRepository.save(claim)
          history(claim, "SETTLED", "EOB ${batch.batchNumber}: paid ${line.paidAmountInr}", actorId)
        }
      }
      line.status = "POSTED"
      line.postedAt = now
      remittanceLineRepository.save(line)
    }
    batch.status = "POSTED"
    batch.updatedBy = actorId
    val saved = remittanceBatchRepository.save(batch)
    return RemittanceBatchView.from(saved, remittanceLineRepository.findByBatchIdOrderByCreatedAtAsc(batchId))
  }

  // -- M17 settlement reconciliation -----------------------------------------

  @Transactional
  fun reconcileSettlements(
    hospitalId: UUID,
    request: SettlementReconRequest,
    actorId: UUID?,
  ): SettlementReconView {
    if (request.periodEnd.isBefore(request.periodStart)) throw IllegalArgumentException("SETTLEMENT_PERIOD_INVALID")
    val claims =
      claimRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).filter { claim ->
        (request.payerId == null || claim.payerId == request.payerId) &&
          claim.status == "SETTLED" &&
          claim.settledAt != null &&
          !claim.settledAt!!
            .atZone(ZoneOffset.UTC)
            .toLocalDate()
            .isBefore(request.periodStart) &&
          !claim.settledAt!!
            .atZone(ZoneOffset.UTC)
            .toLocalDate()
            .isAfter(request.periodEnd)
      }
    val expected = claims.fold(BigDecimal.ZERO) { acc, claim -> acc + (claim.settledAmount ?: BigDecimal.ZERO) }
    val posted =
      claims.fold(BigDecimal.ZERO) { acc, claim ->
        val payments =
          paymentRepository.findByInvoiceId(claim.invoiceId).filter { payment ->
            payment.method == "insurance" &&
              payment.reference?.contains(claim.claimNumber) == true &&
              !payment.receivedAt
                .atZone(ZoneOffset.UTC)
                .toLocalDate()
                .isBefore(request.periodStart) &&
              !payment.receivedAt
                .atZone(ZoneOffset.UTC)
                .toLocalDate()
                .isAfter(request.periodEnd)
          }
        acc + payments.fold(BigDecimal.ZERO) { sum, payment -> sum + payment.amountInr }
      }
    val variance = expected.subtract(posted).setScale(2, RoundingMode.HALF_UP)
    val saved =
      settlementReconRepository.save(
        SettlementRecon(
          hospitalId = hospitalId,
          payerId = request.payerId,
          periodStart = request.periodStart,
          periodEnd = request.periodEnd,
          expectedAmountInr = expected.setScale(2, RoundingMode.HALF_UP),
          postedAmountInr = posted.setScale(2, RoundingMode.HALF_UP),
          varianceInr = variance,
          status = if (variance.abs() <= money) "MATCHED" else "VARIANCE",
          notes =
            request.notes
              ?.trim()
              ?.ifBlank { null }
              ?.take(400),
        ).also { it.createdBy = actorId },
      )
    return SettlementReconView.from(saved)
  }

  @Transactional(readOnly = true)
  fun settlementRecons(hospitalId: UUID): List<SettlementReconView> =
    settlementReconRepository.findByHospitalIdOrderByPeriodEndDesc(hospitalId).map { SettlementReconView.from(it) }

  @Transactional(readOnly = true)
  fun payerSchemes(): List<Map<String, Any?>> =
    listOf<Map<String, Any?>>(
      mapOf("code" to "PMJAY", "name" to "Ayushman Bharat PM-JAY", "payerType" to "PMJAY", "stateScheme" to false),
      mapOf("code" to "CGHS", "name" to "Central Government Health Scheme", "payerType" to "CGHS", "stateScheme" to false),
      mapOf("code" to "ESIC", "name" to "Employees' State Insurance Corporation", "payerType" to "ESIC", "stateScheme" to false),
      mapOf("code" to "RAILWAY", "name" to "Indian Railways Health Scheme", "payerType" to "RAILWAY", "stateScheme" to false),
      mapOf("code" to "DEFENCE", "name" to "Ex-servicemen Contributory Health Scheme (ECHS)", "payerType" to "DEFENCE", "stateScheme" to false),
      mapOf("code" to "STATE_SCHEME", "name" to "State government health scheme", "payerType" to "STATE_SCHEME", "stateScheme" to true),
      mapOf("code" to "AYUSHMAN", "name" to "Ayushman Bharat / state empanelled scheme", "payerType" to "AYUSHMAN", "stateScheme" to true),
    )
}
