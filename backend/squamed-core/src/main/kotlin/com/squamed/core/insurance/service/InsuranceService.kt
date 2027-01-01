package com.squamed.core.insurance.service

import com.squamed.core.billing.api.PaymentCreateDto
import com.squamed.core.billing.repository.InvoiceLineRepository
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.billing.service.BillingService
import com.squamed.core.encounter.repository.EncounterRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.identity.service.DepartmentScopeService
import com.squamed.core.insurance.domain.Claim
import com.squamed.core.insurance.domain.ClaimDenial
import com.squamed.core.insurance.domain.ClaimLine
import com.squamed.core.insurance.domain.ClaimStatusHistory
import com.squamed.core.insurance.domain.InsurancePolicy
import com.squamed.core.insurance.domain.Payer
import com.squamed.core.insurance.domain.Preauth
import com.squamed.core.insurance.repository.ClaimDenialRepository
import com.squamed.core.insurance.repository.ClaimLineRepository
import com.squamed.core.insurance.repository.ClaimRepository
import com.squamed.core.insurance.repository.ClaimStatusHistoryRepository
import com.squamed.core.insurance.repository.InsurancePolicyRepository
import com.squamed.core.insurance.repository.PayerRepository
import com.squamed.core.insurance.repository.PreauthRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class PayerView(
  val id: UUID?,
  val code: String,
  val name: String,
  val payerType: String,
  val active: Boolean,
  val schemeCode: String? = null,
  val empanelmentId: String? = null,
  val stateCode: String? = null,
  val contactEmail: String? = null,
)

data class PolicyView(
  val id: UUID?,
  val patientId: UUID,
  val payerId: UUID,
  val policyNumber: String,
  val validFrom: LocalDate,
  val validTo: LocalDate?,
  val coverageLimit: BigDecimal,
  val status: String,
  val approvedPreauthTotal: BigDecimal,
  val remainingCoverage: BigDecimal,
)

data class PreauthView(
  val id: UUID?,
  val policyId: UUID,
  val patientId: UUID,
  val encounterId: UUID?,
  val requestedAmount: BigDecimal,
  val approvedAmount: BigDecimal?,
  val status: String,
  val reason: String?,
  val requestedAt: Instant,
  val decidedAt: Instant?,
  val admissionId: UUID? = null,
)

data class ClaimLineView(
  val description: String,
  val quantity: Int,
  val unitPrice: BigDecimal,
  val totalAmount: BigDecimal,
)

data class DenialRiskView(
  val score: Int,
  /** low | medium | high */
  val band: String,
  val reasons: List<String>,
)

data class ClaimView(
  val id: UUID?,
  val claimNumber: String,
  val patientId: UUID,
  val payerId: UUID,
  val invoiceId: UUID,
  val icdCodes: String? = null,
  // H2.2: what the desk sees before it submits.
  val denialRisk: Int = 0,
  val totalAmount: BigDecimal,
  val settledAmount: BigDecimal?,
  val status: String,
  val submittedAt: Instant?,
  val settledAt: Instant?,
  val lines: List<ClaimLineView>,
  val history: List<String>,
  val denials: List<String>,
  val policyId: UUID? = null,
  val admissionId: UUID? = null,
)

// 03.04: pre-auth, claim assembly, submission and the denial loop. The payer adapter (TPA / PM-JAY /
// CGHS byte-stable files) and the bank-recon statement format are external; this service owns the
// lifecycle those adapters will consume and feed.
@Service
class InsuranceService(
  private val payerRepository: PayerRepository,
  private val policyRepository: InsurancePolicyRepository,
  private val preauthRepository: PreauthRepository,
  private val claimRepository: ClaimRepository,
  private val claimLineRepository: ClaimLineRepository,
  private val historyRepository: ClaimStatusHistoryRepository,
  private val denialRepository: ClaimDenialRepository,
  private val invoiceRepository: InvoiceRepository,
  private val invoiceLineRepository: InvoiceLineRepository,
  private val eventPublisher: DomainEventPublisher,
  // H2.1: the coder's assignment is what makes a claim documentation-backed.
  private val codingAssignmentRepository: com.squamed.core.him.repository.CodingAssignmentRepository,
  // Settlement posts the payer's share against the invoice as an insurance payment.
  private val billingService: BillingService,
  // Cross-domain read of the admission package owned by ipd (IDs/API only, no ipd edits).
  private val jdbcTemplate: org.springframework.jdbc.core.JdbcTemplate,
  private val schemeRuleRepository: com.squamed.core.insurance.repository.SchemeRuleRepository,
  private val departmentScopeService: DepartmentScopeService,
  private val encounterRepository: EncounterRepository,
  private val admissionRepository: com.squamed.core.ipd.repository.AdmissionRepository,
  private val wardRepository: com.squamed.core.hospitalconfig.repository.WardRepository,
) {
  companion object {
    private val PAYER_TYPES =
      setOf("TPA", "PMJAY", "CGHS", "CORPORATE", "GOVERNMENT", "STATE_SCHEME", "ESIC", "RAILWAY", "DEFENCE", "AYUSHMAN", "PRIVATE")
    private val CLAIM_STATUSES = setOf("SUBMITTED", "QUERIED", "APPROVED", "REJECTED", "DENIED", "SETTLED")
  }

  fun payers(hospitalId: UUID): List<PayerView> = payerRepository.findByHospitalIdOrderByCodeAsc(hospitalId).map(::view)

  @Transactional
  fun createPayer(
    hospitalId: UUID,
    code: String,
    name: String,
    payerType: String,
    actorId: UUID?,
    schemeCode: String? = null,
    empanelmentId: String? = null,
    stateCode: String? = null,
    contactEmail: String? = null,
  ): PayerView {
    val type = payerType.trim().uppercase()
    require(type in PAYER_TYPES) { "INSURANCE_PAYER_TYPE_INVALID" }
    val normalizedCode = code.trim()
    require(normalizedCode.isNotBlank() && name.isNotBlank()) { "INSURANCE_PAYER_INCOMPLETE" }
    require(payerRepository.findByHospitalIdAndCode(hospitalId, normalizedCode) == null) { "INSURANCE_PAYER_EXISTS" }
    return view(
      payerRepository.save(
        Payer(
          hospitalId = hospitalId,
          code = normalizedCode,
          name = name.trim(),
          payerType = type,
          schemeCode = schemeCode?.trim()?.ifBlank { null } ?: if (type in setOf("PMJAY", "CGHS", "STATE_SCHEME", "ESIC")) type else null,
          empanelmentId = empanelmentId?.trim()?.ifBlank { null },
          stateCode = stateCode?.trim()?.ifBlank { null },
          contactEmail = contactEmail?.trim()?.ifBlank { null },
        ).also { it.createdBy = actorId },
      ),
    )
  }

  fun policies(hospitalId: UUID): List<PolicyView> = policyRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).map(::view)

  fun policiesFor(
    hospitalId: UUID,
    patientId: UUID,
  ): List<PolicyView> = policyRepository.findByHospitalIdAndPatientIdOrderByCreatedAtDesc(hospitalId, patientId).map(::view)

  @Transactional
  fun capturePolicy(
    hospitalId: UUID,
    patientId: UUID,
    payerId: UUID,
    policyNumber: String,
    validFrom: LocalDate,
    validTo: LocalDate?,
    coverageLimit: BigDecimal,
    actorId: UUID?,
  ): PolicyView {
    require(coverageLimit.signum() > 0) { "INSURANCE_COVERAGE_INVALID" }
    require(validTo == null || !validTo.isBefore(validFrom)) { "INSURANCE_POLICY_DATES_INVALID" }
    require(policyRepository.findByHospitalIdAndPolicyNumber(hospitalId, policyNumber) == null) { "INSURANCE_POLICY_EXISTS" }
    val payer = payerRepository.findById(payerId).orElseThrow { IllegalArgumentException("INSURANCE_PAYER_NOT_FOUND") }
    require(payer.hospitalId == hospitalId) { "INSURANCE_PAYER_NOT_FOUND" }
    val policy =
      policyRepository.save(
        InsurancePolicy(
          hospitalId = hospitalId,
          patientId = patientId,
          payerId = payerId,
          policyNumber = policyNumber,
          validFrom = validFrom,
          validTo = validTo,
          coverageLimit = coverageLimit,
        ).also { it.createdBy = actorId },
      )
    return view(policy)
  }

  fun preauths(
    hospitalId: UUID,
    actorId: UUID? = null,
  ): List<PreauthView> =
    preauthRepository
      .findByHospitalIdOrderByRequestedAtDesc(hospitalId)
      .filter { actorId == null || departmentScopeService.canAccessDepartmentId(actorId, preauthDepartmentId(it), hospitalId) }
      .map(::view)

  private fun encounterDepartmentId(encounterId: UUID?): UUID? = encounterId?.let { encounterRepository.findById(it).orElse(null)?.departmentId }

  private fun admissionDepartmentId(admissionId: UUID?): UUID? {
    if (admissionId == null) return null
    val admission = admissionRepository.findById(admissionId).orElse(null) ?: return null
    admission.encounterId?.let { encounterId ->
      encounterRepository
        .findById(encounterId)
        .orElse(null)
        ?.departmentId
        ?.let { return it }
    }
    return admission.wardId?.let { wardId -> wardRepository.findById(wardId).orElse(null)?.departmentId }
  }

  private fun preauthDepartmentId(preauth: Preauth): UUID? = encounterDepartmentId(preauth.encounterId) ?: admissionDepartmentId(preauth.admissionId)

  private fun claimDepartmentId(claim: Claim): UUID? = admissionDepartmentId(claim.admissionId)

  private fun requirePreauthScope(
    actorId: UUID?,
    preauth: Preauth,
  ) {
    if (actorId != null) {
      departmentScopeService.requireDepartmentAccess(actorId, preauthDepartmentId(preauth), preauth.hospitalId)
    }
  }

  private fun requireClaimScope(
    actorId: UUID?,
    claim: Claim,
  ) {
    if (actorId != null) {
      departmentScopeService.requireDepartmentAccess(actorId, claimDepartmentId(claim), claim.hospitalId)
    }
  }

  @Transactional
  fun requestPreauth(
    hospitalId: UUID,
    policyId: UUID,
    encounterId: UUID?,
    requestedAmount: BigDecimal,
    actorId: UUID?,
    admissionId: UUID? = null,
  ): PreauthView {
    require(requestedAmount.signum() > 0) { "INSURANCE_PREAUTH_AMOUNT_INVALID" }
    if (actorId != null) {
      departmentScopeService.requireDepartmentAccess(
        actorId,
        encounterDepartmentId(encounterId) ?: admissionDepartmentId(admissionId),
        hospitalId,
      )
    }
    val policy = policyRepository.findByIdAndHospitalId(policyId, hospitalId) ?: throw IllegalArgumentException("INSURANCE_POLICY_NOT_FOUND")
    require(isCovered(policy)) { "INSURANCE_POLICY_NOT_ACTIVE" }
    val remaining = remainingCoverage(policy)
    require(requestedAmount <= remaining) { "INSURANCE_PREAUTH_EXCEEDS_COVERAGE" }
    if (admissionId != null) {
      val admission = admission(admissionId, hospitalId)
      require(admission["patientId"] == policy.patientId) { "INSURANCE_PREAUTH_ADMISSION_PATIENT_MISMATCH" }
    }
    val preauth =
      preauthRepository.save(
        Preauth(
          hospitalId = hospitalId,
          policyId = policyId,
          patientId = policy.patientId,
          encounterId = encounterId,
          admissionId = admissionId,
          requestedAmount = requestedAmount,
        ).also { it.createdBy = actorId },
      )
    publish(
      "insurance.preauth_requested",
      hospitalId,
      "Preauth",
      preauth.id,
      actorId,
      mapOf("requestedAmount" to requestedAmount, "admissionId" to admissionId),
    )
    return view(preauth)
  }

  @Transactional
  fun decidePreauth(
    hospitalId: UUID,
    preauthId: UUID,
    approve: Boolean,
    approvedAmount: BigDecimal?,
    reason: String?,
    actorId: UUID?,
  ): PreauthView {
    val preauth = preauthRepository.findByIdAndHospitalId(preauthId, hospitalId) ?: throw IllegalArgumentException("INSURANCE_PREAUTH_NOT_FOUND")
    requirePreauthScope(actorId, preauth)
    require(preauth.status == "REQUESTED" || preauth.status == "QUERIED") { "INSURANCE_PREAUTH_ALREADY_DECIDED" }
    val policy = policyRepository.findByIdAndHospitalId(preauth.policyId, hospitalId) ?: throw IllegalArgumentException("INSURANCE_POLICY_NOT_FOUND")
    if (!approve) {
      require(!reason.isNullOrBlank()) { "INSURANCE_PREAUTH_REASON_REQUIRED" }
      preauth.status = "REJECTED"
      preauth.approvedAmount = null
      preauth.reason = reason!!.take(400)
      preauth.decidedAt = Instant.now()
      preauth.updatedBy = actorId
      publish("insurance.preauth_rejected", hospitalId, "Preauth", preauth.id, actorId, mapOf("reason" to reason))
      return view(preauthRepository.save(preauth))
    }
    val amount = approvedAmount ?: preauth.requestedAmount
    require(amount.signum() > 0 && amount <= preauth.requestedAmount) { "INSURANCE_PREAUTH_AMOUNT_INVALID" }
    // Quota: the sum of approved pre-auths may never exceed the policy's coverage limit.
    require(approvedTotal(policy.id!!) + amount <= policy.coverageLimit) { "INSURANCE_PREAUTH_EXCEEDS_COVERAGE" }
    preauth.status = "APPROVED"
    preauth.approvedAmount = amount
    preauth.reason = reason?.take(400)
    preauth.decidedAt = Instant.now()
    preauth.updatedBy = actorId
    publish("insurance.preauth_approved", hospitalId, "Preauth", preauth.id, actorId, mapOf("approvedAmount" to amount))
    return view(preauthRepository.save(preauth))
  }

  @Transactional
  fun queryPreauth(
    hospitalId: UUID,
    preauthId: UUID,
    reason: String?,
    actorId: UUID?,
  ): PreauthView {
    require(!reason.isNullOrBlank()) { "INSURANCE_PREAUTH_REASON_REQUIRED" }
    val preauth = preauthRepository.findByIdAndHospitalId(preauthId, hospitalId) ?: throw IllegalArgumentException("INSURANCE_PREAUTH_NOT_FOUND")
    requirePreauthScope(actorId, preauth)
    require(preauth.status == "REQUESTED" || preauth.status == "QUERIED") { "INSURANCE_PREAUTH_ALREADY_DECIDED" }
    preauth.status = "QUERIED"
    preauth.reason = reason!!.take(400)
    preauth.decidedAt = Instant.now()
    preauth.updatedBy = actorId
    publish("insurance.preauth_queried", hospitalId, "Preauth", preauth.id, actorId, mapOf("reason" to reason))
    return view(preauthRepository.save(preauth))
  }

  fun claims(
    hospitalId: UUID,
    actorId: UUID? = null,
  ): List<ClaimView> =
    claimRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { actorId == null || departmentScopeService.canAccessDepartmentId(actorId, claimDepartmentId(it), hospitalId) }
      .map(::detail)

  fun claim(
    hospitalId: UUID,
    claimId: UUID,
    actorId: UUID? = null,
  ): ClaimView {
    val claim = find(claimId, hospitalId)
    requireClaimScope(actorId, claim)
    return detail(claim)
  }

  // Claim lines are copied from the invoice at assembly time: a later invoice edit must not silently
  // change a claim that was already submitted.
  @Transactional
  fun assemble(
    hospitalId: UUID,
    policyId: UUID,
    invoiceId: UUID,
    actorId: UUID?,
    encounterId: UUID? = null,
    admissionId: UUID? = null,
    icdCodesOverride: String? = null,
  ): ClaimView {
    if (actorId != null) {
      departmentScopeService.requireDepartmentAccess(
        actorId,
        encounterDepartmentId(encounterId) ?: admissionDepartmentId(admissionId),
        hospitalId,
      )
    }
    val policy = policyRepository.findByIdAndHospitalId(policyId, hospitalId) ?: throw IllegalArgumentException("INSURANCE_POLICY_NOT_FOUND")
    require(isCovered(policy)) { "INSURANCE_POLICY_NOT_ACTIVE" }
    val invoice = invoiceRepository.findById(invoiceId).orElseThrow { IllegalArgumentException("INSURANCE_INVOICE_NOT_FOUND") }
    require(invoice.hospitalId == hospitalId) { "INSURANCE_INVOICE_NOT_FOUND" }
    require(invoice.patientId == policy.patientId) { "INSURANCE_INVOICE_PATIENT_MISMATCH" }
    require(claimRepository.findByInvoiceId(invoiceId) == null) { "INSURANCE_CLAIM_ALREADY_EXISTS" }
    if (admissionId != null) {
      val admission = admission(admissionId, hospitalId)
      require(admission["patientId"] == policy.patientId) { "INSURANCE_CLAIM_ADMISSION_PATIENT_MISMATCH" }
    }
    val lines = invoiceLineRepository.findByInvoiceId(invoiceId)
    require(lines.isNotEmpty()) { "INSURANCE_INVOICE_EMPTY" }
    // H2.1: a claim built on a named encounter must carry that encounter's coding, or it is refused.
    val icdCodes =
      encounterId?.let { id ->
        val assignment =
          codingAssignmentRepository.findByEncounterId(id)
            ?: throw IllegalStateException("CLAIM_CODING_REQUIRED")
        assignment.icdCodes
      } ?: icdCodesOverride?.trim()?.ifBlank { null } ?: admissionId?.let { dischargeIcdCodes(it) }
    val grossTotal = lines.fold(BigDecimal.ZERO) { acc, line -> acc + line.totalInr }
    val schemeTerms = schemeTerms(hospitalId, policy)
    val roomRent =
      lines
        .filter { it.description.lowercase().contains("room") }
        .fold(BigDecimal.ZERO) { acc, line -> acc + line.totalInr }
    val settlement =
      SchemeSettlementCalculator.calculate(
        grossInr = grossTotal,
        roomRentInr = roomRent,
        terms = schemeTerms,
      )
    val total = settlement.payableInr
    // H2.2: predict the denial before the payer does, from the facts the desk can still fix.
    val risk = denialRisk(hospitalId, policy, icdCodes, grossTotal)
    val claim =
      claimRepository.save(
        Claim(
          hospitalId = hospitalId,
          policyId = policyId,
          patientId = policy.patientId,
          payerId = policy.payerId,
          invoiceId = invoiceId,
          admissionId = admissionId,
          claimNumber =
            "CLM-" +
              UUID
                .randomUUID()
                .toString()
                .take(8)
                .uppercase(),
          icdCodes = icdCodes,
          denialRisk = risk.score,
          totalAmount = total,
          grossAmount = grossTotal,
          patientShareAmount = settlement.patientShareInr,
        ).also { it.createdBy = actorId },
      )
    claimLineRepository.saveAll(
      lines.mapIndexed { index, line ->
        ClaimLine(
          claimId = claim.id!!,
          ordinal = index,
          description = line.description,
          quantity = line.quantity,
          unitPrice = line.unitPriceInr,
          totalAmount = line.totalInr,
        ).also { it.createdBy = actorId }
      },
    )
    history(claim, "ASSEMBLED", "assembled from invoice ${invoice.invoiceNumber}", actorId)
    return detail(claim)
  }

  @Transactional
  fun submit(
    hospitalId: UUID,
    claimId: UUID,
    actorId: UUID?,
  ): ClaimView {
    val claim = find(claimId, hospitalId)
    requireClaimScope(actorId, claim)
    require(claim.status == "ASSEMBLED") { "INSURANCE_CLAIM_NOT_ASSEMBLED" }
    claim.status = "SUBMITTED"
    claim.submittedAt = Instant.now()
    claimRepository.save(claim)
    history(claim, "SUBMITTED", null, actorId)
    publish("insurance.claim_submitted", hospitalId, "Claim", claim.id, actorId, mapOf("claimNumber" to claim.claimNumber, "totalAmount" to claim.totalAmount))
    return detail(claim)
  }

  // The payer adapter reports the outcome back here; a denial keeps its code and reason so the
  // reason-code analysis has data instead of a boolean.
  @Transactional
  fun recordStatus(
    hospitalId: UUID,
    claimId: UUID,
    status: String,
    note: String?,
    denialCode: String?,
    denialReason: String?,
    settledAmount: BigDecimal?,
    actorId: UUID?,
  ): ClaimView {
    val next = status.trim().uppercase()
    require(next in CLAIM_STATUSES) { "INSURANCE_CLAIM_STATUS_INVALID" }
    val claim = find(claimId, hospitalId)
    requireClaimScope(actorId, claim)
    require(claim.status == "SUBMITTED" || claim.status == "QUERIED" || claim.status == "APPROVED") {
      "INSURANCE_CLAIM_NOT_SUBMITTED"
    }
    when (next) {
      "REJECTED", "DENIED" -> {
        require(!denialCode.isNullOrBlank() && !denialReason.isNullOrBlank()) { "INSURANCE_DENIAL_CODE_REQUIRED" }
        denialRepository.save(
          ClaimDenial(
            claimId = claim.id!!,
            code = denialCode!!.take(40),
            reason = denialReason!!.take(400),
            hospitalId = hospitalId,
            invoiceId = claim.invoiceId,
            priority = "HIGH",
          ).also {
            it.createdBy = actorId
          },
        )
        publish("insurance.claim_denied", hospitalId, "Claim", claim.id, actorId, mapOf("code" to denialCode))
      }

      "APPROVED" -> {
        publish("insurance.claim_approved", hospitalId, "Claim", claim.id, actorId, mapOf("note" to note))
      }

      "SETTLED" -> {
        val amount = settledAmount ?: claim.totalAmount
        require(amount.signum() >= 0 && amount <= claim.totalAmount) { "INSURANCE_SETTLEMENT_AMOUNT_INVALID" }
        claim.settledAmount = amount
        claim.settledAt = Instant.now()
        // Post the payer's share against the invoice as an insurance payment (partial if the payer
        // settled less than the bill or the patient already paid part).
        val invoice = invoiceRepository.findById(claim.invoiceId).orElse(null)
        if (invoice != null && invoice.status != "cancelled") {
          val postable = amount.min(invoice.amountDueInr)
          if (postable.signum() > 0) {
            billingService.recordPayment(
              claim.invoiceId,
              PaymentCreateDto(
                method = "insurance",
                amountInr = postable,
                reference = "Claim ${claim.claimNumber}",
              ),
              actorId,
              hospitalId,
            )
          }
        }
        publish("insurance.claim_settled", hospitalId, "Claim", claim.id, actorId, mapOf("settledAmount" to amount))
      }

      "SUBMITTED" -> {
        require(claim.status == "QUERIED") { "INSURANCE_CLAIM_NOT_SUBMITTED" }
        claim.submittedAt = Instant.now()
        publish("insurance.claim_resubmitted", hospitalId, "Claim", claim.id, actorId, mapOf("note" to note))
      }

      else -> {
        publish("insurance.claim_queried", hospitalId, "Claim", claim.id, actorId, mapOf("note" to note))
      }
    }
    claim.status = next
    claim.updatedBy = actorId
    claimRepository.save(claim)
    syncInvoiceStatus(claim, next)
    history(claim, next, note ?: denialReason, actorId)
    return detail(claim)
  }

  // Appeal/rework: a rejected or queried claim goes back to the payer with a fresh submission.
  @Transactional
  fun appeal(
    hospitalId: UUID,
    claimId: UUID,
    note: String?,
    actorId: UUID?,
  ): ClaimView {
    require(!note.isNullOrBlank()) { "INSURANCE_APPEAL_NOTE_REQUIRED" }
    val claim = find(claimId, hospitalId)
    requireClaimScope(actorId, claim)
    require(claim.status == "REJECTED" || claim.status == "DENIED" || claim.status == "QUERIED") {
      "INSURANCE_CLAIM_NOT_APPEALABLE"
    }
    claim.status = "SUBMITTED"
    claim.submittedAt = Instant.now()
    claim.updatedBy = actorId
    claimRepository.save(claim)
    denialRepository.findByClaimIdOrderByCreatedAtDesc(claim.id!!).filter { !it.resolved }.forEach {
      it.resolved = true
      denialRepository.save(it)
    }
    syncInvoiceStatus(claim, "SUBMITTED")
    history(claim, "APPEALED", note, actorId)
    publish("insurance.claim_appealed", hospitalId, "Claim", claim.id, actorId, mapOf("note" to note))
    return detail(claim)
  }

  private fun syncInvoiceStatus(
    claim: Claim,
    status: String,
  ) {
    val invoice = invoiceRepository.findById(claim.invoiceId).orElse(null) ?: return
    invoice.insuranceClaimStatus = status
    invoiceRepository.save(invoice)
  }

  private fun find(
    claimId: UUID,
    hospitalId: UUID,
  ): Claim = claimRepository.findByIdAndHospitalId(claimId, hospitalId) ?: throw IllegalArgumentException("INSURANCE_CLAIM_NOT_FOUND")

  private fun isCovered(policy: InsurancePolicy): Boolean {
    if (policy.status != "ACTIVE") return false
    val today = LocalDate.now()
    if (today.isBefore(policy.validFrom)) return false
    return policy.validTo == null || !today.isAfter(policy.validTo)
  }

  private fun approvedTotal(policyId: UUID): BigDecimal =
    preauthRepository.findByPolicyIdAndStatus(policyId, "APPROVED").fold(BigDecimal.ZERO) { acc, preauth ->
      acc + (preauth.approvedAmount ?: BigDecimal.ZERO)
    }

  private fun remainingCoverage(policy: InsurancePolicy): BigDecimal = policy.coverageLimit - approvedTotal(policy.id!!)

  private fun schemeTerms(
    hospitalId: UUID,
    policy: InsurancePolicy,
  ): SchemeSettlementCalculator.Terms {
    val payer = payerRepository.findById(policy.payerId).orElse(null) ?: return SchemeSettlementCalculator.Terms()
    val scheme =
      payer.schemeCode
        ?.trim()
        ?.uppercase()
        ?.ifBlank { null } ?: payer.payerType.trim().uppercase()
    val today = LocalDate.now()
    val rules =
      schemeRuleRepository
        .findByHospitalIdAndSchemeCodeOrderByStateCodeAscPackageCodeAsc(hospitalId, scheme)
        .filter { rule ->
          rule.isActive &&
            (rule.effectiveFrom == null || !today.isBefore(rule.effectiveFrom)) &&
            (rule.effectiveTo == null || !today.isAfter(rule.effectiveTo))
        }
    // Prefer a scheme-wide rule (no package/state restriction); fall back to the most specific active row.
    val rule = rules.firstOrNull { it.packageCode == null && it.stateCode == null } ?: rules.firstOrNull() ?: return SchemeSettlementCalculator.Terms()
    return SchemeSettlementCalculator.Terms(
      coPayPct = rule.coPayPct,
      deductibleInr = rule.deductibleInr,
      subLimitInr = rule.subLimitInr,
      roomRentCapInr = rule.roomRentCapInr,
    )
  }

  private fun history(
    claim: Claim,
    status: String,
    note: String?,
    actorId: UUID?,
  ) {
    historyRepository.save(ClaimStatusHistory(claimId = claim.id!!, status = status, note = note?.take(400)).also { it.createdBy = actorId })
  }

  private fun publish(
    type: String,
    hospitalId: UUID,
    entityType: String,
    entityId: UUID?,
    actorId: UUID?,
    payload: Map<String, Any?>,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = type,
        occurredAt = Instant.now(),
        source = "insurance-service",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
        actorId = actorId,
      ),
    )
  }

  private fun view(payer: Payer): PayerView =
    PayerView(
      payer.id,
      payer.code,
      payer.name,
      payer.payerType,
      payer.active,
      payer.schemeCode,
      payer.empanelmentId,
      payer.stateCode,
      payer.contactEmail,
    )

  private fun view(policy: InsurancePolicy): PolicyView {
    val approved = approvedTotal(policy.id!!)
    return PolicyView(
      id = policy.id,
      patientId = policy.patientId,
      payerId = policy.payerId,
      policyNumber = policy.policyNumber,
      validFrom = policy.validFrom,
      validTo = policy.validTo,
      coverageLimit = policy.coverageLimit,
      status = policy.status,
      approvedPreauthTotal = approved,
      remainingCoverage = policy.coverageLimit - approved,
    )
  }

  private fun view(preauth: Preauth): PreauthView =
    PreauthView(
      id = preauth.id,
      policyId = preauth.policyId,
      patientId = preauth.patientId,
      encounterId = preauth.encounterId,
      requestedAmount = preauth.requestedAmount,
      approvedAmount = preauth.approvedAmount,
      status = preauth.status,
      reason = preauth.reason,
      requestedAt = preauth.requestedAt,
      decidedAt = preauth.decidedAt,
      admissionId = preauth.admissionId,
    )

  /**
   * H2.2: a denial score from the three things payers actually reject on - undocumented diagnosis,
   * missing pre-authorisation for a large claim, and this payer's own denial record.
   */
  @Transactional(readOnly = true)
  fun denialRisk(
    hospitalId: UUID,
    policyId: UUID,
    invoiceId: UUID,
  ): DenialRiskView {
    val policy =
      policyRepository.findByIdAndHospitalId(policyId, hospitalId)
        ?: throw IllegalArgumentException("INSURANCE_POLICY_NOT_FOUND")
    val claim = claimRepository.findByInvoiceId(invoiceId)
    val lines = invoiceLineRepository.findByInvoiceId(invoiceId)
    val total = lines.fold(BigDecimal.ZERO) { acc, line -> acc + line.totalInr }
    return denialRisk(hospitalId, policy, claim?.icdCodes, total)
  }

  private fun denialRisk(
    hospitalId: UUID,
    policy: InsurancePolicy,
    icdCodes: String?,
    total: BigDecimal,
  ): DenialRiskView {
    val reasons = mutableListOf<String>()
    var score = 0
    if (icdCodes.isNullOrBlank()) {
      score += 45
      reasons += "No ICD codes on the claim (documentation gap)"
    }
    val approvedPreauth = preauthRepository.findByPolicyIdAndStatus(policy.id!!, "APPROVED")
    val preauthCovers = approvedPreauth.any { (it.approvedAmount ?: BigDecimal.ZERO) >= total }
    if (!preauthCovers && total >= BigDecimal.valueOf(25_000)) {
      score += 20
      reasons += "No approved pre-authorisation covering ${total.toPlainString()}"
    }
    val payerClaims = claimRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).filter { it.payerId == policy.payerId }
    val decided = payerClaims.filter { it.status in setOf("DENIED", "SETTLED", "SUBMITTED", "QUERIED") }
    if (decided.isNotEmpty()) {
      val denialRate = payerClaims.count { it.status == "DENIED" }.toDouble() / decided.size
      val points = Math.round(denialRate * 30).toInt()
      if (points > 0) {
        score += points
        reasons += "This payer denied ${Math.round(denialRate * 100)}% of ${decided.size} prior claims"
      }
    }
    val capped = score.coerceIn(0, 100)
    val band =
      when {
        capped >= 60 -> "high"
        capped >= 30 -> "medium"
        else -> "low"
      }
    return DenialRiskView(
      score = capped,
      band = band,
      reasons = reasons,
    )
  }

  private fun detail(claim: Claim): ClaimView =
    ClaimView(
      id = claim.id,
      claimNumber = claim.claimNumber,
      patientId = claim.patientId,
      payerId = claim.payerId,
      invoiceId = claim.invoiceId,
      icdCodes = claim.icdCodes,
      denialRisk = claim.denialRisk,
      totalAmount = claim.totalAmount,
      settledAmount = claim.settledAmount,
      status = claim.status,
      submittedAt = claim.submittedAt,
      settledAt = claim.settledAt,
      lines =
        claimLineRepository.findByClaimIdOrderByOrdinalAsc(claim.id!!).map {
          ClaimLineView(it.description, it.quantity, it.unitPrice, it.totalAmount)
        },
      history = historyRepository.findByClaimIdOrderByChangedAtAsc(claim.id!!).map { "${it.status}${it.note?.let { note -> ": $note" } ?: ""}" },
      denials = denialRepository.findByClaimIdOrderByCreatedAtDesc(claim.id!!).map { "${it.code} - ${it.reason}" },
      policyId = claim.policyId,
      admissionId = claim.admissionId,
    )

  // -- admission linkage (read-only against ipd tables; admission package is owned by ipd) ------

  private fun admission(
    admissionId: UUID,
    hospitalId: UUID,
  ): Map<String, Any?> {
    val rows =
      jdbcTemplate.queryForList(
        "select id, hospital_id, patient_id, status, admission_type, bed_id, ward_id, attending_doctor_id, admitted_at, discharged_at " +
          "from ipd.admission where id = ? and hospital_id = ?",
        admissionId,
        hospitalId,
      )
    val row = rows.firstOrNull() ?: throw IllegalArgumentException("INSURANCE_ADMISSION_NOT_FOUND")
    return mapOf(
      "id" to row["id"],
      "hospitalId" to row["hospital_id"],
      "patientId" to row["patient_id"],
      "status" to row["status"],
      "admissionType" to row["admission_type"],
      "bedId" to row["bed_id"],
      "wardId" to row["ward_id"],
      "attendingDoctorId" to row["attending_doctor_id"],
      "admittedAt" to row["admitted_at"],
      "dischargedAt" to row["discharged_at"],
    )
  }

  private fun dischargeIcdCodes(admissionId: UUID): String? =
    jdbcTemplate
      .queryForList(
        "select icd_codes from ipd.discharge_summary where admission_id = ? order by created_at desc limit 1",
        admissionId,
      ).firstOrNull()
      ?.get("icd_codes")
      ?.toString()
      ?.trim()
      ?.ifBlank { null }

  @Transactional(readOnly = true)
  fun admissions(hospitalId: UUID): List<Map<String, Any?>> =
    jdbcTemplate
      .queryForList(
        "select a.id, a.patient_id, a.admission_type, a.status, a.bed_id, a.ward_id, a.attending_doctor_id, " +
          "a.admitted_at, a.discharged_at, p.mrn, " +
          "trim(coalesce(p.first_name, '') || ' ' || coalesce(p.last_name, '')) as patient_name " +
          "from ipd.admission a left join patient.patient_record p on p.id = a.patient_id " +
          "where a.hospital_id = ? order by a.admitted_at desc nulls last limit 200",
        hospitalId,
      ).map { row ->
        mapOf(
          "id" to row["id"],
          "patientId" to row["patient_id"],
          "patientName" to row["patient_name"],
          "mrn" to row["mrn"],
          "admissionType" to row["admission_type"],
          "status" to row["status"],
          "bedId" to row["bed_id"],
          "wardId" to row["ward_id"],
          "attendingDoctorId" to row["attending_doctor_id"],
          "admittedAt" to row["admitted_at"],
          "dischargedAt" to row["discharged_at"],
        )
      }

  @Transactional(readOnly = true)
  fun dischargePacket(
    hospitalId: UUID,
    admissionId: UUID,
  ): Map<String, Any?> {
    val admission = admission(admissionId, hospitalId)
    val patientId = admission["patientId"] as UUID
    val summary =
      jdbcTemplate
        .queryForList("select * from ipd.discharge_summary where admission_id = ? order by created_at desc limit 1", admissionId)
        .firstOrNull()
    val checklist =
      jdbcTemplate
        .queryForList("select * from ipd.discharge_checklist where admission_id = ? limit 1", admissionId)
        .firstOrNull()
    val invoices =
      invoiceRepository.findByPatientId(hospitalId, patientId).filter { it.status != "cancelled" }.sortedByDescending { it.issuedAt }
    val preauths = preauthRepository.findByHospitalIdOrderByRequestedAtDesc(hospitalId).filter { it.patientId == patientId }
    val claims = claimRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).filter { it.patientId == patientId }
    val selectedInvoice = invoices.firstOrNull()
    val icdCodes =
      summary
        ?.get("icd_codes")
        ?.toString()
        ?.trim()
        ?.ifBlank { null }
    val approvedPreauth = preauths.filter { it.status == "APPROVED" }
    val readiness =
      mapOf(
        "hasAdmission" to true,
        "hasDischargeSummary" to (summary != null),
        "dischargeSummarySigned" to (summary?.get("status")?.toString() == "SIGNED" || summary?.get("signed_at") != null),
        "hasIcdCodes" to (icdCodes != null),
        "hasFinalBill" to (selectedInvoice != null),
        "finalBillVerified" to (checklist?.get("final_bill_verified") == true),
        "hasApprovedPreauth" to approvedPreauth.isNotEmpty(),
        "readyForClaim" to (selectedInvoice != null && summary != null),
      )
    return mapOf(
      "admission" to admission,
      "dischargeSummary" to summary,
      "checklist" to checklist,
      "icdCodes" to (icdCodes?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList<String>()),
      "invoices" to
        invoices.map {
          mapOf(
            "id" to it.id,
            "invoiceNumber" to it.invoiceNumber,
            "totalInr" to it.totalInr,
            "amountDueInr" to it.amountDueInr,
            "status" to it.status,
            "issuedAt" to it.issuedAt,
          )
        },
      "preauths" to preauths.map(::view),
      "claims" to claims.map { mapOf("id" to it.id, "claimNumber" to it.claimNumber, "status" to it.status, "totalAmount" to it.totalAmount) },
      "readiness" to readiness,
    )
  }

  @Transactional
  fun assembleFromAdmission(
    hospitalId: UUID,
    admissionId: UUID,
    policyId: UUID,
    invoiceId: UUID?,
    actorId: UUID?,
  ): ClaimView {
    val admission = admission(admissionId, hospitalId)
    val patientId = admission["patientId"] as UUID
    val resolvedInvoiceId =
      invoiceId ?: invoiceRepository
        .findByPatientId(hospitalId, patientId)
        .filter { it.status != "cancelled" }
        .maxByOrNull { it.issuedAt }
        ?.id
        ?: throw IllegalArgumentException("INSURANCE_INVOICE_NOT_FOUND")
    return assemble(hospitalId, policyId, resolvedInvoiceId, actorId, null, admissionId, dischargeIcdCodes(admissionId))
  }
}
