package com.squamed.core.admissionrcm.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.admissionrcm.api.ClaimDeductionDto
import com.squamed.core.admissionrcm.api.ClaimDeductionResolveDto
import com.squamed.core.admissionrcm.api.ClaimPacketAssembleDto
import com.squamed.core.admissionrcm.api.ClaimShareSplitDto
import com.squamed.core.admissionrcm.api.DischargeClaimPacketView
import com.squamed.core.admissionrcm.api.DischargeExceptionDto
import com.squamed.core.admissionrcm.api.DischargeExceptionView
import com.squamed.core.admissionrcm.api.DischargeSummarySubmitDto
import com.squamed.core.admissionrcm.api.FinalBillReconcileDto
import com.squamed.core.admissionrcm.api.FinalBillReconciliationView
import com.squamed.core.admissionrcm.api.PreauthClosureDto
import com.squamed.core.admissionrcm.domain.ClaimDeduction
import com.squamed.core.admissionrcm.domain.DischargeClaimPacket
import com.squamed.core.admissionrcm.domain.DischargeException
import com.squamed.core.admissionrcm.domain.FinalBillReconciliation
import com.squamed.core.admissionrcm.repository.AdmissionBillingLinkRepository
import com.squamed.core.admissionrcm.repository.AdmissionDepositRepository
import com.squamed.core.admissionrcm.repository.ClaimDeductionRepository
import com.squamed.core.admissionrcm.repository.CreditLedgerEntryRepository
import com.squamed.core.admissionrcm.repository.CreditPatientRepository
import com.squamed.core.admissionrcm.repository.DischargeClaimPacketRepository
import com.squamed.core.admissionrcm.repository.DischargeExceptionRepository
import com.squamed.core.admissionrcm.repository.FinalBillReconciliationRepository
import com.squamed.core.billing.domain.Invoice
import com.squamed.core.billing.repository.ChargeRepository
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.billing.service.BillingService
import com.squamed.core.common.numbering.DocumentNumbering
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.insurance.repository.ClaimRepository
import com.squamed.core.insurance.repository.InsurancePolicyRepository
import com.squamed.core.insurance.repository.PreauthRepository
import com.squamed.core.insurance.service.InsuranceService
import com.squamed.core.ipd.api.DischargeSummaryUpsertDto
import com.squamed.core.ipd.api.DischargeSummaryView
import com.squamed.core.ipd.api.SummarySignDto
import com.squamed.core.ipd.domain.Admission
import com.squamed.core.ipd.domain.DischargeChecklist
import com.squamed.core.ipd.repository.AdmissionRepository
import com.squamed.core.ipd.repository.DischargeChecklistRepository
import com.squamed.core.ipd.repository.DischargeSummaryRepository
import com.squamed.core.ipd.service.AdmissionService
import com.squamed.core.statutory.domain.DeathRegister
import com.squamed.core.statutory.repository.DeathRegisterRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class DischargeClaimService(
  private val admissionRepository: AdmissionRepository,
  private val admissionService: AdmissionService,
  private val setupService: AdmissionSetupService,
  private val billingService: BillingService,
  private val admissionBillingLinkRepository: AdmissionBillingLinkRepository,
  private val admissionDepositRepository: AdmissionDepositRepository,
  private val creditPatientRepository: CreditPatientRepository,
  private val creditLedgerEntryRepository: CreditLedgerEntryRepository,
  private val dischargeChecklistRepository: DischargeChecklistRepository,
  private val dischargeSummaryRepository: DischargeSummaryRepository,
  private val dischargeClaimPacketRepository: DischargeClaimPacketRepository,
  private val claimDeductionRepository: ClaimDeductionRepository,
  private val finalBillReconciliationRepository: FinalBillReconciliationRepository,
  private val dischargeExceptionRepository: DischargeExceptionRepository,
  private val invoiceRepository: InvoiceRepository,
  private val chargeRepository: ChargeRepository,
  private val insurancePolicyRepository: InsurancePolicyRepository,
  private val preauthRepository: PreauthRepository,
  private val claimRepository: ClaimRepository,
  private val insuranceService: InsuranceService,
  private val deathRegisterRepository: DeathRegisterRepository,
  private val documentNumbering: DocumentNumbering,
  private val objectMapper: ObjectMapper,
  private val eventPublisher: DomainEventPublisher,
) {
  private fun findAdmission(
    id: UUID,
    hospitalId: UUID?,
  ) = admissionRepository.findById(id).orElseThrow { IllegalArgumentException("ADMISSION_NOT_FOUND") }.also {
    requireSameHospital(hospitalId, it.hospitalId)
  }

  private fun checklistFor(
    admissionId: UUID,
    actorId: UUID?,
  ): DischargeChecklist =
    dischargeChecklistRepository.findByAdmissionId(admissionId).orElseGet {
      DischargeChecklist(admissionId = admissionId).also { it.createdBy = actorId }
    }

  private fun getOrCreatePacket(
    admission: Admission,
    actorId: UUID,
  ): DischargeClaimPacket {
    val admissionId = admission.id ?: throw IllegalStateException("ADMISSION_ID_MISSING")
    val existing = dischargeClaimPacketRepository.findByAdmissionId(admissionId)
    if (existing != null) {
      if (existing.policyId == null) existing.policyId = admission.policyId
      if (existing.preauthId == null) existing.preauthId = admission.preauthId
      return existing
    }
    val sequence = documentNumbering.next(admission.hospitalId, "CLAIM_PACKET")
    return dischargeClaimPacketRepository.save(
      DischargeClaimPacket(
        hospitalId = admission.hospitalId,
        admissionId = admissionId,
        patientId = admission.patientId,
        packetNumber = "CP-" + String.format("%05d", sequence),
        policyId = admission.policyId,
        preauthId = admission.preauthId,
        status = "DRAFT",
      ).also { it.createdBy = actorId },
    )
  }

  private fun packetView(packet: DischargeClaimPacket): DischargeClaimPacketView =
    DischargeClaimPacketView.from(
      packet,
      claimDeductionRepository.findByPacketIdOrderByRecordedAtDesc(packet.id ?: UUID(0, 0)),
    )

  private fun admissionInvoices(admission: Admission): List<Invoice> {
    val from = admission.admittedAt
    return invoiceRepository
      .findByPatientId(admission.hospitalId, admission.patientId)
      .filter { it.status != "cancelled" && (from == null || !it.issuedAt.isBefore(from)) }
      .sortedBy { it.issuedAt }
  }

  private fun grossBilled(admission: Admission): BigDecimal {
    val invoiceTotal = admissionInvoices(admission).fold(BigDecimal.ZERO) { acc, invoice -> acc.add(invoice.totalInr) }
    val postedTotal =
      chargeRepository
        .findByPatientIdOrderByPostedAtDesc(admission.hospitalId, admission.patientId)
        .filter { it.status == "posted" && (admission.admittedAt == null || !it.postedAt.isBefore(admission.admittedAt)) }
        .fold(BigDecimal.ZERO) { acc, charge -> acc.add(charge.totalInr) }
    return invoiceTotal.add(postedTotal)
  }

  private fun preauthApprovedAmount(
    admission: Admission,
    packet: DischargeClaimPacket,
  ): BigDecimal {
    packet.preauthClosureAmount?.let { return it }
    val preauthId = packet.preauthId ?: admission.preauthId
    if (preauthId != null) {
      val preauth = preauthRepository.findByIdAndHospitalId(preauthId, admission.hospitalId)
      if (preauth != null) return preauth.approvedAmount ?: BigDecimal.ZERO
    }
    return BigDecimal.ZERO
  }

  private fun recomputePacket(
    admission: Admission,
    packet: DischargeClaimPacket,
    actorId: UUID,
  ) {
    val admissionId = admission.id ?: throw IllegalStateException("ADMISSION_ID_MISSING")
    val deductions = claimDeductionRepository.findByAdmissionIdOrderByRecordedAtDesc(admissionId)
    val deductionAmount =
      deductions.filter { it.entryType == "DEDUCTION" && it.status != "REJECTED" }.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.amount) }
    val shortPayment =
      deductions.filter { it.entryType == "SHORT_PAYMENT" && it.status != "REJECTED" }.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.amount) }
    val gross = grossBilled(admission)
    val packageAmount = setupService.activePackage(admissionId)?.packagePrice ?: BigDecimal.ZERO
    val netPayable = gross.subtract(deductionAmount).coerceAtLeast(BigDecimal.ZERO)
    val insured = admission.payerType != "cash" && admission.payerType != "credit"
    val insurerShare =
      if (!insured) {
        BigDecimal.ZERO
      } else {
        val approved = preauthApprovedAmount(admission, packet)
        approved.min(netPayable).subtract(shortPayment).coerceAtLeast(BigDecimal.ZERO)
      }
    val patientShare = netPayable.subtract(insurerShare).coerceAtLeast(BigDecimal.ZERO)
    packet.grossAmount = gross
    packet.packageAmount = packageAmount
    packet.deductionAmount = deductionAmount
    packet.shortPaymentAmount = shortPayment
    packet.netPayable = netPayable
    packet.insurerShare = insurerShare
    packet.patientShare = patientShare
    packet.updatedBy = actorId
  }

  @Transactional
  fun closePreauth(
    admissionId: UUID,
    dto: PreauthClosureDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DischargeClaimPacketView {
    val admission = findAdmission(admissionId, hospitalId)
    if (admission.status != "admitted") throw IllegalArgumentException("ADMISSION_NOT_ADMITTED")
    val packet = getOrCreatePacket(admission, actorId)
    val closureStatus = (dto.status ?: "CLOSED").trim().uppercase()
    if (closureStatus !in setOf("CLOSED", "PARTIAL", "DENIED", "QUERIED")) throw IllegalArgumentException("PREAUTH_CLOSURE_STATUS_INVALID")
    val preauthId = dto.preauthId ?: packet.preauthId ?: admission.preauthId
    val preauth = preauthId?.let { preauthRepository.findByIdAndHospitalId(it, admission.hospitalId) }
    if (preauthId != null && preauth == null) throw IllegalArgumentException("INSURANCE_PREAUTH_NOT_FOUND")
    if (preauth != null && preauth.patientId != admission.patientId) throw IllegalArgumentException("ADMISSION_PREAUTH_PATIENT_MISMATCH")
    val amount = dto.approvedAmount ?: preauth?.approvedAmount
    if (amount != null && amount.signum() < 0) throw IllegalArgumentException("PREAUTH_CLOSURE_AMOUNT_INVALID")
    packet.preauthId = preauthId
    packet.preauthClosureStatus = closureStatus
    packet.preauthClosureRef =
      dto.closureRef?.trim()?.ifBlank { null }
        ?: dto.preauthNumber?.trim()?.ifBlank { null }
        ?: preauthId?.let { "PA-" + it.toString().take(8).uppercase() }
    packet.preauthClosureAmount = amount
    packet.preauthClosureAt = dto.closedAt ?: Instant.now()
    if (dto.notes != null) packet.notes = dto.notes.trim().ifBlank { null }
    if (dto.preauthNumber != null) admission.preauthNumber = dto.preauthNumber.trim().ifBlank { null }
    if (preauthId != null) admission.preauthId = preauthId
    admission.updatedBy = actorId
    admissionRepository.save(admission)
    recomputePacket(admission, packet, actorId)
    dischargeClaimPacketRepository.save(packet)
    val checklist = checklistFor(admissionId, actorId)
    checklist.preauthClosureDone = true
    checklist.preauthClosureAt = packet.preauthClosureAt
    checklist.updatedBy = actorId
    dischargeChecklistRepository.save(checklist)
    publish(admission, "admission.preauth_closed", mapOf("status" to closureStatus, "amount" to amount), actorId)
    return packetView(packet)
  }

  @Transactional
  fun submitSummary(
    admissionId: UUID,
    dto: DischargeSummarySubmitDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DischargeSummaryView {
    val admission = findAdmission(admissionId, hospitalId)
    val checklist = checklistFor(admissionId, actorId)
    if (dto.summaryText != null || dto.followUpPlan != null || dto.medicationsAtDischarge != null || dto.instructions != null) {
      admissionService.upsertDischargeSummary(
        admissionId,
        DischargeSummaryUpsertDto(
          summaryText = dto.summaryText,
          followUpPlan = dto.followUpPlan,
          medicationsAtDischarge = dto.medicationsAtDischarge,
          instructions = dto.instructions,
        ),
        actorId,
      )
    }
    val existing = dischargeSummaryRepository.findByAdmissionId(admissionId).orElseThrow { IllegalArgumentException("ADMISSION_SUMMARY_MISSING") }
    val codes =
      dto.icdCodes
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .ifEmpty {
          existing.icdCodes
            ?.split(",")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() } ?: emptyList()
        }
    if (codes.isEmpty()) throw IllegalArgumentException("SUMMARY_ICD_REQUIRED")
    if (existing.status != "SIGNED") {
      admissionService.signSummary(admissionId, SummarySignDto(icdCodes = codes), actorId)
    }
    val summary = dischargeSummaryRepository.findByAdmissionId(admissionId).orElseThrow { IllegalArgumentException("ADMISSION_SUMMARY_MISSING") }
    val now = Instant.now()
    if (summary.submittedAt == null) {
      summary.submittedAt = now
      summary.submittedBy = actorId
      dischargeSummaryRepository.save(summary)
    }
    checklist.summarySubmitted = true
    checklist.summarySubmittedAt = checklist.summarySubmittedAt ?: now
    checklist.updatedBy = actorId
    dischargeChecklistRepository.save(checklist)
    publish(admission, "admission.discharge_summary_submitted", mapOf("icdCodes" to codes), actorId)
    return DischargeSummaryView.from(summary)
  }

  @Transactional
  fun assemblePacket(
    admissionId: UUID,
    dto: ClaimPacketAssembleDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DischargeClaimPacketView {
    val admission = findAdmission(admissionId, hospitalId)
    if (admission.status != "admitted") throw IllegalArgumentException("ADMISSION_NOT_ADMITTED")
    val packet = getOrCreatePacket(admission, actorId)
    val checklist = checklistFor(admissionId, actorId)
    if (dto.policyId != null) {
      val policy =
        insurancePolicyRepository.findByIdAndHospitalId(dto.policyId, admission.hospitalId)
          ?: throw IllegalArgumentException("INSURANCE_POLICY_NOT_FOUND")
      if (policy.patientId != admission.patientId) throw IllegalArgumentException("ADMISSION_POLICY_PATIENT_MISMATCH")
      packet.policyId = dto.policyId
      admission.policyId = dto.policyId
      if (admission.policyNumber == null) admission.policyNumber = policy.policyNumber
    } else if (packet.policyId == null) {
      packet.policyId = admission.policyId
    }
    if (dto.notes != null) packet.notes = dto.notes.trim().ifBlank { null }
    recomputePacket(admission, packet, actorId)
    val invoices = admissionInvoices(admission)
    val invoiceId =
      when {
        dto.invoiceId != null -> {
          val invoice =
            invoiceRepository.findByIdAndHospitalId(dto.invoiceId, admission.hospitalId)
              ?: throw IllegalArgumentException("INVOICE_NOT_FOUND")
          if (invoice.patientId != admission.patientId) throw IllegalArgumentException("INVOICE_PATIENT_MISMATCH")
          dto.invoiceId
        }

        packet.invoiceId != null -> {
          packet.invoiceId
        }

        else -> {
          (invoices.firstOrNull { it.status == "unpaid" || it.status == "partial" } ?: invoices.lastOrNull())?.id
        }
      }
    packet.invoiceId = invoiceId
    val shouldAssembleClaim = dto.assembleClaim != false
    if (shouldAssembleClaim && packet.policyId != null && invoiceId != null) {
      val existingClaim = claimRepository.findByInvoiceId(invoiceId)
      val claimId =
        existingClaim?.id
          ?: insuranceService
            .assemble(
              admission.hospitalId,
              packet.policyId ?: throw IllegalArgumentException("INSURANCE_POLICY_NOT_FOUND"),
              invoiceId,
              actorId,
              admissionId = admissionId,
            ).id
          ?: throw IllegalStateException("CLAIM_ID_MISSING")
      packet.claimId = claimId
    }
    packet.payloadJson =
      objectMapper.writeValueAsString(
        mapOf(
          "admissionId" to admissionId,
          "patientId" to admission.patientId,
          "payerType" to admission.payerType,
          "policyId" to packet.policyId,
          "preauthId" to packet.preauthId,
          "preauthClosureStatus" to packet.preauthClosureStatus,
          "preauthClosureRef" to packet.preauthClosureRef,
          "preauthClosureAmount" to packet.preauthClosureAmount,
          "invoiceId" to packet.invoiceId,
          "claimId" to packet.claimId,
          "grossAmount" to packet.grossAmount,
          "packageAmount" to packet.packageAmount,
          "deductionAmount" to packet.deductionAmount,
          "shortPaymentAmount" to packet.shortPaymentAmount,
          "insurerShare" to packet.insurerShare,
          "patientShare" to packet.patientShare,
          "netPayable" to packet.netPayable,
          "deductions" to
            claimDeductionRepository.findByAdmissionIdOrderByRecordedAtDesc(admissionId).map {
              mapOf(
                "type" to it.entryType,
                "code" to it.code,
                "reason" to it.reason,
                "amount" to it.amount,
                "status" to it.status,
              )
            },
        ),
      )
    if (packet.status == "DRAFT" || packet.status == "ASSEMBLED") packet.status = "ASSEMBLED"
    packet.assembledBy = actorId
    packet.assembledAt = Instant.now()
    admission.updatedBy = actorId
    admissionRepository.save(admission)
    dischargeClaimPacketRepository.save(packet)
    checklist.claimPacketAssembled = true
    checklist.claimPacketAt = packet.assembledAt
    checklist.shareSplitDone = true
    checklist.shareSplitAt = packet.assembledAt
    checklist.updatedBy = actorId
    dischargeChecklistRepository.save(checklist)
    publish(admission, "admission.claim_packet_assembled", mapOf("packetNumber" to packet.packetNumber, "claimId" to packet.claimId), actorId)
    return packetView(packet)
  }

  @Transactional(readOnly = true)
  fun getPacket(
    admissionId: UUID,
    hospitalId: UUID?,
  ): DischargeClaimPacketView? {
    findAdmission(admissionId, hospitalId)
    return dischargeClaimPacketRepository.findByAdmissionId(admissionId)?.let { packetView(it) }
  }

  @Transactional
  fun recordDeduction(
    admissionId: UUID,
    dto: ClaimDeductionDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DischargeClaimPacketView {
    val admission = findAdmission(admissionId, hospitalId)
    if (admission.status != "admitted") throw IllegalArgumentException("ADMISSION_NOT_ADMITTED")
    val packet = getOrCreatePacket(admission, actorId)
    val entryType = (dto.entryType ?: "DEDUCTION").trim().uppercase()
    if (entryType !in setOf("DEDUCTION", "SHORT_PAYMENT")) throw IllegalArgumentException("CLAIM_DEDUCTION_TYPE_INVALID")
    val reason = dto.reason.trim()
    if (reason.isEmpty()) throw IllegalArgumentException("CLAIM_DEDUCTION_REASON_REQUIRED")
    if (dto.amountInr.signum() <= 0) throw IllegalArgumentException("CLAIM_DEDUCTION_AMOUNT_INVALID")
    claimDeductionRepository.save(
      ClaimDeduction(
        hospitalId = admission.hospitalId,
        admissionId = admissionId,
        packetId = packet.id,
        entryType = entryType,
        code = dto.code?.trim()?.ifBlank { null },
        reason = reason,
        amount = dto.amountInr,
        status = "RECORDED",
        recordedBy = actorId,
        recordedAt = Instant.now(),
      ).also { it.createdBy = actorId },
    )
    recomputePacket(admission, packet, actorId)
    dischargeClaimPacketRepository.save(packet)
    publish(admission, "admission.claim_deduction_recorded", mapOf("entryType" to entryType, "amount" to dto.amountInr), actorId)
    return packetView(packet)
  }

  @Transactional
  fun resolveDeduction(
    admissionId: UUID,
    deductionId: UUID,
    dto: ClaimDeductionResolveDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DischargeClaimPacketView {
    val admission = findAdmission(admissionId, hospitalId)
    val deduction = claimDeductionRepository.findByIdAndAdmissionId(deductionId, admissionId) ?: throw IllegalArgumentException("CLAIM_DEDUCTION_NOT_FOUND")
    val status = dto.status.trim().uppercase()
    if (status !in setOf("ACCEPTED", "REJECTED", "RESOLVED")) throw IllegalArgumentException("CLAIM_DEDUCTION_STATUS_INVALID")
    deduction.status = status
    deduction.resolvedBy = actorId
    deduction.resolvedAt = Instant.now()
    deduction.resolutionNote = dto.resolutionNote?.trim()?.ifBlank { null }
    deduction.updatedBy = actorId
    claimDeductionRepository.save(deduction)
    val packet = dischargeClaimPacketRepository.findByAdmissionId(admissionId) ?: throw IllegalArgumentException("CLAIM_PACKET_NOT_FOUND")
    recomputePacket(admission, packet, actorId)
    dischargeClaimPacketRepository.save(packet)
    publish(admission, "admission.claim_deduction_resolved", mapOf("deductionId" to deductionId, "status" to status), actorId)
    return packetView(packet)
  }

  @Transactional
  fun splitShares(
    admissionId: UUID,
    dto: ClaimShareSplitDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DischargeClaimPacketView {
    val admission = findAdmission(admissionId, hospitalId)
    val packet = dischargeClaimPacketRepository.findByAdmissionId(admissionId) ?: throw IllegalArgumentException("CLAIM_PACKET_NOT_FOUND")
    recomputePacket(admission, packet, actorId)
    if (dto.insurerShare.signum() < 0 || dto.patientShare.signum() < 0) throw IllegalArgumentException("SHARE_SPLIT_INVALID")
    if (dto.insurerShare.add(dto.patientShare).compareTo(packet.netPayable) != 0) throw IllegalArgumentException("SHARE_SPLIT_INVALID")
    packet.insurerShare = dto.insurerShare
    packet.patientShare = dto.patientShare
    if (dto.notes != null) packet.notes = dto.notes.trim().ifBlank { null }
    dischargeClaimPacketRepository.save(packet)
    val checklist = checklistFor(admissionId, actorId)
    checklist.shareSplitDone = true
    checklist.shareSplitAt = Instant.now()
    checklist.updatedBy = actorId
    dischargeChecklistRepository.save(checklist)
    publish(admission, "admission.claim_share_split", mapOf("insurerShare" to dto.insurerShare, "patientShare" to dto.patientShare), actorId)
    return packetView(packet)
  }

  @Transactional
  fun submitPacket(
    admissionId: UUID,
    actorId: UUID,
    hospitalId: UUID?,
  ): DischargeClaimPacketView {
    val admission = findAdmission(admissionId, hospitalId)
    val packet = dischargeClaimPacketRepository.findByAdmissionId(admissionId) ?: throw IllegalArgumentException("CLAIM_PACKET_NOT_FOUND")
    if (packet.status == "SUBMITTED" || packet.status == "SETTLED") return packetView(packet)
    if (packet.status == "DRAFT") throw IllegalStateException("CLAIM_PACKET_NOT_ASSEMBLED")
    val claimId = packet.claimId
    if (claimId != null) {
      val claim = claimRepository.findByIdAndHospitalId(claimId, admission.hospitalId)
      if (claim != null && claim.status == "ASSEMBLED") {
        insuranceService.submit(admission.hospitalId, claimId, actorId)
      }
    }
    packet.status = "SUBMITTED"
    packet.submittedAt = Instant.now()
    packet.updatedBy = actorId
    dischargeClaimPacketRepository.save(packet)
    publish(admission, "admission.claim_packet_submitted", mapOf("packetNumber" to packet.packetNumber, "claimId" to packet.claimId), actorId)
    return packetView(packet)
  }

  @Transactional(readOnly = true)
  fun getReconciliation(
    admissionId: UUID,
    hospitalId: UUID?,
  ): FinalBillReconciliationView? {
    findAdmission(admissionId, hospitalId)
    return finalBillReconciliationRepository.findByAdmissionId(admissionId)?.let(FinalBillReconciliationView::from)
  }

  @Transactional
  fun reconcileFinalBill(
    admissionId: UUID,
    dto: FinalBillReconcileDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): FinalBillReconciliationView {
    val admission = findAdmission(admissionId, hospitalId)
    if (admission.status != "admitted" && admission.status != "discharged") throw IllegalArgumentException("ADMISSION_NOT_ADMITTED")
    val packet = getOrCreatePacket(admission, actorId)
    val invoices = admissionInvoices(admission)
    val targetInvoice =
      if (dto.invoiceId != null) {
        val invoice =
          invoiceRepository.findByIdAndHospitalId(dto.invoiceId, admission.hospitalId)
            ?: throw IllegalArgumentException("INVOICE_NOT_FOUND")
        if (invoice.patientId != admission.patientId) throw IllegalArgumentException("INVOICE_PATIENT_MISMATCH")
        invoice
      } else {
        invoices.firstOrNull { it.status == "unpaid" || it.status == "partial" } ?: invoices.lastOrNull()
      }
    val applyDeposits = dto.applyDeposits != false
    if (applyDeposits && targetInvoice != null && targetInvoice.id != null) {
      val invoiceId = targetInvoice.id ?: throw IllegalStateException("INVOICE_ID_MISSING")
      val billingDeposits = billingService.listDeposits(admission.patientId, admission.hospitalId).associateBy { it.id }
      admissionDepositRepository.findByAdmissionIdOrderByReceivedAtDesc(admissionId).filter { it.status == "HELD" }.forEach { link ->
        val depositId = link.depositId ?: return@forEach
        val current = billingDeposits[depositId]
        if (current != null && current.status.equals("held", ignoreCase = true)) {
          val invoiceNow = invoiceRepository.findByIdAndHospitalId(invoiceId, admission.hospitalId)
          if (invoiceNow != null && invoiceNow.amountDueInr.signum() > 0) {
            billingService.applyDeposit(depositId, invoiceId, admission.hospitalId)
            link.status = "APPLIED"
            link.appliedInvoiceId = invoiceId
            link.appliedAt = Instant.now()
            link.updatedBy = actorId
            admissionDepositRepository.save(link)
          }
        } else if (current != null && current.status.equals("applied", ignoreCase = true)) {
          link.status = "APPLIED"
          link.appliedInvoiceId = current.appliedInvoiceId ?: invoiceId
          link.appliedAt = current.appliedAt ?: Instant.now()
          link.updatedBy = actorId
          admissionDepositRepository.save(link)
        }
      }
    }
    recomputePacket(admission, packet, actorId)
    packet.invoiceId = targetInvoice?.id ?: packet.invoiceId
    dischargeClaimPacketRepository.save(packet)
    val targetInvoiceId = targetInvoice?.id
    if (targetInvoiceId != null) {
      admissionBillingLinkRepository.findByAdmissionIdOrderByCreatedAtDesc(admissionId).filter { it.invoiceId == null }.forEach {
        it.invoiceId = targetInvoiceId
        it.updatedBy = actorId
        admissionBillingLinkRepository.save(it)
      }
    }
    val links = admissionDepositRepository.findByAdmissionIdOrderByReceivedAtDesc(admissionId)
    val depositHeld = links.filter { it.status == "HELD" }.fold(BigDecimal.ZERO) { acc, link -> acc.add(link.amount) }
    val depositApplied = links.filter { it.status == "APPLIED" }.fold(BigDecimal.ZERO) { acc, link -> acc.add(link.amount) }
    val refreshedInvoices = admissionInvoices(admission)
    val amountPaid = refreshedInvoices.fold(BigDecimal.ZERO) { acc, invoice -> acc.add(invoice.amountPaidInr) }
    val balanceDue =
      packet.patientShare
        .subtract(amountPaid)
        .subtract(depositHeld)
        .coerceAtLeast(BigDecimal.ZERO)
    val deviationAmount =
      admissionBillingLinkRepository
        .findByAdmissionIdAndDeviationTrue(admissionId)
        .fold(BigDecimal.ZERO) { acc, link -> acc.add(link.amount) }
    val reconciliation =
      finalBillReconciliationRepository.findByAdmissionId(admissionId)
        ?: FinalBillReconciliation(
          hospitalId = admission.hospitalId,
          admissionId = admissionId,
          patientId = admission.patientId,
        ).also { it.createdBy = actorId }
    reconciliation.invoiceId = targetInvoice?.id ?: reconciliation.invoiceId
    reconciliation.packetId = packet.id
    reconciliation.grossAmount = packet.grossAmount
    reconciliation.packageAmount = packet.packageAmount
    reconciliation.deviationAmount = deviationAmount
    reconciliation.deductionAmount = packet.deductionAmount
    reconciliation.shortPaymentAmount = packet.shortPaymentAmount
    reconciliation.insurerShare = packet.insurerShare
    reconciliation.patientShare = packet.patientShare
    reconciliation.depositHeld = depositHeld
    reconciliation.depositApplied = depositApplied
    reconciliation.amountPaid = amountPaid
    reconciliation.balanceDue = balanceDue
    reconciliation.status = if (balanceDue.signum() <= 0) "RECONCILED" else "PENDING"
    if (dto.notes != null) reconciliation.notes = dto.notes.trim().ifBlank { null }
    reconciliation.reconciledBy = actorId
    reconciliation.reconciledAt = Instant.now()
    reconciliation.updatedBy = actorId
    val saved = finalBillReconciliationRepository.save(reconciliation)
    val checklist = checklistFor(admissionId, actorId)
    checklist.finalBillReconciled = true
    checklist.finalBillReconciledAt = Instant.now()
    if (balanceDue.signum() <= 0) checklist.finalBillVerified = true
    checklist.updatedBy = actorId
    dischargeChecklistRepository.save(checklist)
    if (admission.payerType == "credit" && packet.patientShare.signum() > 0) {
      val reference = "ADMISSION-$admissionId-FINAL"
      val existingEntry = creditLedgerEntryRepository.findFirstByAdmissionIdAndEntryTypeAndReference(admissionId, "CHARGE", reference)
      val credit = creditPatientRepository.findByHospitalIdAndPatientId(admission.hospitalId, admission.patientId)
      if (existingEntry == null && credit != null) {
        setupService.recordCreditEntry(
          admission.hospitalId,
          admission.patientId,
          admissionId,
          "CHARGE",
          packet.patientShare,
          reference,
          "Final bill reconciliation",
          actorId,
          true,
        )
      }
    }
    publish(admission, "admission.final_bill_reconciled", mapOf("balanceDue" to balanceDue, "status" to saved.status), actorId)
    return FinalBillReconciliationView.from(saved)
  }

  @Transactional(readOnly = true)
  fun getException(
    admissionId: UUID,
    hospitalId: UUID?,
  ): DischargeExceptionView? {
    findAdmission(admissionId, hospitalId)
    return dischargeExceptionRepository.findByAdmissionId(admissionId)?.let(DischargeExceptionView::from)
  }

  @Transactional
  fun upsertException(
    admissionId: UUID,
    dto: DischargeExceptionDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DischargeExceptionView {
    val admission = findAdmission(admissionId, hospitalId)
    val type = (dto.dischargeType ?: admission.dischargeType ?: "routine").trim().lowercase()
    if (type !in DISCHARGE_TYPES) throw IllegalArgumentException("DISCHARGE_TYPE_INVALID")
    val exception =
      dischargeExceptionRepository.findByAdmissionId(admissionId)
        ?: DischargeException(
          hospitalId = admission.hospitalId,
          admissionId = admissionId,
          patientId = admission.patientId,
          dischargeType = type,
        ).also { it.createdBy = actorId }
    exception.dischargeType = type
    if (dto.riskConsentSigned != null) exception.riskConsentSigned = dto.riskConsentSigned
    if (dto.riskConsentBy != null) exception.riskConsentBy = dto.riskConsentBy.trim().ifBlank { null }
    if (dto.riskConsentRelationship != null) exception.riskConsentRelationship = dto.riskConsentRelationship.trim().ifBlank { null }
    if (dto.riskConsentWitness != null) exception.riskConsentWitness = dto.riskConsentWitness.trim().ifBlank { null }
    if (dto.riskConsentNotes != null) exception.riskConsentNotes = dto.riskConsentNotes.trim().ifBlank { null }
    if (dto.deathSummary != null) exception.deathSummary = dto.deathSummary.trim().ifBlank { null }
    if (dto.causeOfDeath != null) exception.causeOfDeath = dto.causeOfDeath.trim().ifBlank { null }
    if (dto.deathDatetime != null) exception.deathDatetime = dto.deathDatetime
    if (dto.broughtDead != null) exception.broughtDead = dto.broughtDead
    if (dto.broughtDeadAt != null) exception.broughtDeadAt = dto.broughtDeadAt
    if (dto.mlcNumber != null) exception.mlcNumber = dto.mlcNumber.trim().ifBlank { null }
    if (dto.bodyHandoverTo != null) exception.bodyHandoverTo = dto.bodyHandoverTo.trim().ifBlank { null }
    if (dto.bodyHandoverRelationship != null) exception.bodyHandoverRelationship = dto.bodyHandoverRelationship.trim().ifBlank { null }
    if (dto.bodyHandoverIdProof != null) exception.bodyHandoverIdProof = dto.bodyHandoverIdProof.trim().ifBlank { null }
    if (dto.bodyHandoverAt != null) exception.bodyHandoverAt = dto.bodyHandoverAt
    if (dto.notes != null) exception.notes = dto.notes.trim().ifBlank { null }
    if (exception.riskConsentSigned && exception.riskConsentAt == null) exception.riskConsentAt = Instant.now()
    if (type in DEATH_TYPES) {
      if (type == "brought_dead") exception.broughtDead = true
      if (exception.broughtDead && exception.broughtDeadAt == null) exception.broughtDeadAt = exception.deathDatetime ?: Instant.now()
      if (dto.statutoryDeathRecordId != null) {
        val death =
          deathRegisterRepository.findByIdAndHospitalId(dto.statutoryDeathRecordId, admission.hospitalId)
            ?: throw IllegalArgumentException("DEATH_REGISTER_NOT_FOUND")
        if (death.patientId != admission.patientId) throw IllegalArgumentException("DEATH_REGISTER_PATIENT_MISMATCH")
        exception.statutoryDeathRecordId = dto.statutoryDeathRecordId
      } else if (exception.statutoryDeathRecordId == null && !exception.causeOfDeath.isNullOrBlank()) {
        val deathAt = exception.deathDatetime ?: exception.broughtDeadAt ?: Instant.now()
        val sequence = documentNumbering.next(admission.hospitalId, "DEATH_REGISTER")
        val savedDeath =
          deathRegisterRepository.save(
            DeathRegister(
              hospitalId = admission.hospitalId,
              patientId = admission.patientId,
              registrationNumber = "DR-" + String.format("%05d", sequence),
              deathAt = deathAt,
              immediateCause = exception.causeOfDeath?.take(255) ?: "",
              antecedentCause = null,
              manner = dto.manner?.trim()?.ifBlank { null },
              informant = exception.bodyHandoverTo ?: exception.riskConsentBy,
              registeredBy = actorId,
            ).also { it.createdBy = actorId },
          )
        exception.statutoryDeathRecordId = savedDeath.id
      }
    }
    if (!exception.bodyHandoverTo.isNullOrBlank() && exception.bodyHandoverAt == null) {
      exception.bodyHandoverAt = Instant.now()
      exception.bodyHandoverBy = actorId
    }
    exception.updatedBy = actorId
    val saved = dischargeExceptionRepository.save(exception)
    val checklist = checklistFor(admissionId, actorId)
    val now = Instant.now()
    if (saved.riskConsentSigned) {
      checklist.riskConsentDone = true
      checklist.riskConsentAt = saved.riskConsentAt ?: now
    }
    if (!saved.deathSummary.isNullOrBlank() || !saved.causeOfDeath.isNullOrBlank()) {
      checklist.deathSummaryDone = true
      checklist.deathSummaryAt = now
    }
    if (!saved.bodyHandoverTo.isNullOrBlank() && saved.bodyHandoverAt != null) {
      checklist.bodyHandoverDone = true
      checklist.bodyHandoverAt = saved.bodyHandoverAt
    }
    checklist.updatedBy = actorId
    dischargeChecklistRepository.save(checklist)
    publish(
      admission,
      "admission.discharge_exception_recorded",
      mapOf("dischargeType" to type, "statutoryDeathRecordId" to saved.statutoryDeathRecordId),
      actorId,
    )
    return DischargeExceptionView.from(saved)
  }

  private fun publish(
    admission: Admission,
    eventType: String,
    payload: Map<String, Any?>,
    actorId: UUID?,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "discharge-claim-service",
        entityType = "admission",
        entityId = admission.id,
        hospitalId = admission.hospitalId,
        payload = payload,
        actorId = actorId,
      ),
    )
  }

  companion object {
    val DISCHARGE_TYPES =
      setOf("routine", "home", "against_advice", "dama", "lama", "absconded", "deceased", "death", "brought_dead", "transfer", "referred")
    val DEATH_TYPES = setOf("deceased", "death", "brought_dead")
  }
}
