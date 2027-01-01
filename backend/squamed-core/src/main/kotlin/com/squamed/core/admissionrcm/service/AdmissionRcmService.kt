package com.squamed.core.admissionrcm.service

import com.squamed.core.admissionrcm.api.AdmissionBillingLinkView
import com.squamed.core.admissionrcm.api.AdmissionConsentView
import com.squamed.core.admissionrcm.api.AdmissionDepositApplyDto
import com.squamed.core.admissionrcm.api.AdmissionDepositCreateDto
import com.squamed.core.admissionrcm.api.AdmissionDepositView
import com.squamed.core.admissionrcm.api.AdmissionEstimateView
import com.squamed.core.admissionrcm.api.AdmissionPackageSelectDto
import com.squamed.core.admissionrcm.api.AdmissionPackageView
import com.squamed.core.admissionrcm.api.AdmissionPayerUpdateDto
import com.squamed.core.admissionrcm.api.AdmissionPayerView
import com.squamed.core.admissionrcm.api.AdmissionRcmOptionsView
import com.squamed.core.admissionrcm.api.AdmissionRcmSummaryView
import com.squamed.core.admissionrcm.api.AttendantPassCreateDto
import com.squamed.core.admissionrcm.api.AttendantPassView
import com.squamed.core.admissionrcm.api.ConsultantOptionView
import com.squamed.core.admissionrcm.api.CreditLedgerEntryView
import com.squamed.core.admissionrcm.api.CreditPatientUpdateDto
import com.squamed.core.admissionrcm.api.CreditPatientView
import com.squamed.core.admissionrcm.api.DischargeClaimPacketView
import com.squamed.core.admissionrcm.api.DischargeExceptionView
import com.squamed.core.admissionrcm.api.DoctorVisitChargeView
import com.squamed.core.admissionrcm.api.DoctorVisitCreateDto
import com.squamed.core.admissionrcm.api.EstimateGenerateDto
import com.squamed.core.admissionrcm.api.FinalBillReconciliationView
import com.squamed.core.admissionrcm.api.PackageDeviationDto
import com.squamed.core.admissionrcm.api.PackageOptionView
import com.squamed.core.admissionrcm.api.PackageVersionOptionView
import com.squamed.core.admissionrcm.api.PayerOptionView
import com.squamed.core.admissionrcm.api.PolicyOptionView
import com.squamed.core.admissionrcm.api.PreauthOptionView
import com.squamed.core.admissionrcm.api.TreatingTeamCreateDto
import com.squamed.core.admissionrcm.api.TreatingTeamMemberView
import com.squamed.core.admissionrcm.api.WardStockIssueDto
import com.squamed.core.admissionrcm.api.WardStockIssueView
import com.squamed.core.admissionrcm.api.WardStockItemDto
import com.squamed.core.admissionrcm.api.WardStockItemView
import com.squamed.core.admissionrcm.domain.AdmissionBillingLink
import com.squamed.core.admissionrcm.domain.AttendantPass
import com.squamed.core.admissionrcm.domain.DoctorVisitCharge
import com.squamed.core.admissionrcm.domain.TreatingTeamMember
import com.squamed.core.admissionrcm.domain.WardStockIssue
import com.squamed.core.admissionrcm.domain.WardStockItem
import com.squamed.core.admissionrcm.repository.AdmissionBillingLinkRepository
import com.squamed.core.admissionrcm.repository.AdmissionConsentRepository
import com.squamed.core.admissionrcm.repository.AdmissionDepositRepository
import com.squamed.core.admissionrcm.repository.AdmissionEstimateRepository
import com.squamed.core.admissionrcm.repository.AdmissionPackageRepository
import com.squamed.core.admissionrcm.repository.AttendantPassRepository
import com.squamed.core.admissionrcm.repository.ClaimDeductionRepository
import com.squamed.core.admissionrcm.repository.CreditLedgerEntryRepository
import com.squamed.core.admissionrcm.repository.CreditPatientRepository
import com.squamed.core.admissionrcm.repository.DischargeClaimPacketRepository
import com.squamed.core.admissionrcm.repository.DischargeExceptionRepository
import com.squamed.core.admissionrcm.repository.DoctorVisitChargeRepository
import com.squamed.core.admissionrcm.repository.FinalBillReconciliationRepository
import com.squamed.core.admissionrcm.repository.TreatingTeamRepository
import com.squamed.core.admissionrcm.repository.WardStockIssueRepository
import com.squamed.core.admissionrcm.repository.WardStockItemRepository
import com.squamed.core.billing.api.PostChargeDto
import com.squamed.core.billing.repository.BillingPackageRepository
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.billing.repository.PackageVersionRepository
import com.squamed.core.billing.repository.RateCardRepository
import com.squamed.core.billing.repository.TariffItemRepository
import com.squamed.core.billing.service.BillingService
import com.squamed.core.common.numbering.DocumentNumbering
import com.squamed.core.common.tenant.TenantContext
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.hospitalconfig.repository.RoomRepository
import com.squamed.core.identity.domain.UserStatus
import com.squamed.core.identity.repository.UserAccountRepository
import com.squamed.core.identity.repository.UserProfileRepository
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.identity.service.DepartmentScopeService
import com.squamed.core.insurance.repository.InsurancePolicyRepository
import com.squamed.core.insurance.repository.PayerRepository
import com.squamed.core.insurance.repository.PreauthRepository
import com.squamed.core.ipd.domain.DischargeChecklist
import com.squamed.core.ipd.repository.AdmissionRepository
import com.squamed.core.ipd.repository.BedHousekeepingRepository
import com.squamed.core.ipd.repository.DischargeChecklistRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class AdmissionRcmService(
  private val admissionRepository: AdmissionRepository,
  private val setupService: AdmissionSetupService,
  private val billingService: BillingService,
  private val billingPackageRepository: BillingPackageRepository,
  private val packageVersionRepository: PackageVersionRepository,
  private val rateCardRepository: RateCardRepository,
  private val tariffItemRepository: TariffItemRepository,
  private val roomRepository: RoomRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val userAccountRepository: UserAccountRepository,
  private val userProfileRepository: UserProfileRepository,
  private val payerRepository: PayerRepository,
  private val insurancePolicyRepository: InsurancePolicyRepository,
  private val preauthRepository: PreauthRepository,
  private val admissionConsentRepository: AdmissionConsentRepository,
  private val admissionPackageRepository: AdmissionPackageRepository,
  private val admissionDepositRepository: AdmissionDepositRepository,
  private val creditPatientRepository: CreditPatientRepository,
  private val creditLedgerEntryRepository: CreditLedgerEntryRepository,
  private val treatingTeamRepository: TreatingTeamRepository,
  private val doctorVisitChargeRepository: DoctorVisitChargeRepository,
  private val attendantPassRepository: AttendantPassRepository,
  private val admissionBillingLinkRepository: AdmissionBillingLinkRepository,
  private val admissionEstimateRepository: AdmissionEstimateRepository,
  private val wardStockItemRepository: WardStockItemRepository,
  private val wardStockIssueRepository: WardStockIssueRepository,
  private val invoiceRepository: InvoiceRepository,
  private val dischargeChecklistRepository: DischargeChecklistRepository,
  private val dischargeExceptionRepository: DischargeExceptionRepository,
  private val dischargeClaimPacketRepository: DischargeClaimPacketRepository,
  private val claimDeductionRepository: ClaimDeductionRepository,
  private val finalBillReconciliationRepository: FinalBillReconciliationRepository,
  private val bedHousekeepingRepository: BedHousekeepingRepository,
  private val documentNumbering: DocumentNumbering,
  private val eventPublisher: DomainEventPublisher,
  private val departmentScopeService: DepartmentScopeService,
  private val wardRepository: com.squamed.core.hospitalconfig.repository.WardRepository,
) {
  private fun findAdmission(
    id: UUID,
    hospitalId: UUID?,
  ) = admissionRepository.findById(id).orElseThrow { IllegalArgumentException("ADMISSION_NOT_FOUND") }.also {
    requireSameHospital(hospitalId, it.hospitalId)
    requireCurrentActorWardAccess(it.wardId)
  }

  private fun currentActorId(): UUID? = if (TenantContext.isActive()) TenantContext.userId() else null

  private fun canAccessWard(
    actorId: UUID?,
    wardId: UUID?,
  ): Boolean {
    if (actorId == null || wardId == null) return true
    val ward = wardRepository.findById(wardId).orElse(null) ?: return true
    if (!departmentScopeService.canAccessDepartmentId(actorId, ward.departmentId, ward.hospitalId)) return false
    val scope = departmentScopeService.accessScopeFor(actorId)
    if (scope.isAdmin || !scope.explicitLocationScope) return true
    return wardLocationTokens(ward).any { it in scope.locations }
  }

  private fun requireCurrentActorWardAccess(wardId: UUID?) {
    val actorId = currentActorId() ?: return
    if (!canAccessWard(actorId, wardId)) throw AccessDeniedException("LOCATION_FORBIDDEN")
  }

  private fun wardLocationTokens(ward: com.squamed.core.hospitalconfig.domain.Ward): Set<String> {
    val tokens = linkedSetOf<String>()
    listOfNotNull(ward.type, ward.code, ward.name).forEach { raw ->
      val value = raw.trim().uppercase()
      if (value.isNotEmpty()) tokens.add(value)
      if (value.contains("ICU")) tokens.add("ICU")
      if (value.contains("NICU")) tokens.add("NICU")
      if (value.contains("EMERGENCY") || value == "ER" || value.contains("CASUALTY")) tokens.add("EMERGENCY")
      if (value.contains("THEATRE") || value.contains("OPERATION") || value == "OT") tokens.add("OT")
      if (value.contains("DIALYSIS")) tokens.add("DIALYSIS")
      if (value.contains("LABOUR") || value.contains("MATERNITY")) tokens.add("LABOUR_ROOM")
      if (value.contains("ONCOLOGY")) tokens.add("ONCOLOGY_DAYCARE")
      if (value.contains("WARD") || value.contains("GENERAL")) tokens.add("WARD")
    }
    return tokens
  }

  private fun normalizePayer(raw: String): String {
    val value = raw.trim().lowercase().replace("-", "_")
    val canonical =
      when (value) {
        "pm_jay" -> "pmjay"
        "state" -> "state_scheme"
        "insurance_tpa" -> "tpa"
        "self_pay", "self" -> "cash"
        else -> value
      }
    if (canonical !in PAYER_TYPES) throw IllegalArgumentException("ADMISSION_PAYER_TYPE_INVALID")
    return canonical
  }

  fun payerRateCardClass(payerType: String): String =
    when (payerType.lowercase()) {
      "cash" -> "general"
      "tpa", "insurance" -> "tpa"
      "corporate", "credit" -> "corporate"
      "cghs" -> "cghs"
      "esic" -> "esic"
      "pmjay" -> "pmjay"
      "state_scheme" -> "state_scheme"
      else -> "general"
    }

  private fun patientName(patientId: UUID): String? =
    patientRecordRepository.findById(patientId).orElse(null)?.let {
      listOfNotNull(it.firstName, it.lastName).joinToString(" ").trim().ifBlank { null }
    }

  private fun payerView(admission: com.squamed.core.ipd.domain.Admission): AdmissionPayerView {
    val credit = creditPatientRepository.findByHospitalIdAndPatientId(admission.hospitalId, admission.patientId)
    val outstanding = credit?.outstanding ?: BigDecimal.ZERO
    val available = if (credit == null) BigDecimal.ZERO else (credit.creditLimit - credit.outstanding).coerceAtLeast(BigDecimal.ZERO)
    return AdmissionPayerView(
      admissionId = admission.id ?: throw IllegalStateException("ADMISSION_ID_MISSING"),
      payerType = admission.payerType,
      payerName = admission.payerName,
      policyId = admission.policyId,
      policyNumber = admission.policyNumber,
      memberId = admission.memberId,
      preauthId = admission.preauthId,
      preauthNumber = admission.preauthNumber,
      estimatedCost = admission.estimatedCost,
      advanceDeposit = admission.advanceDeposit,
      creditLimit = admission.creditLimit,
      rateCardClass = payerRateCardClass(admission.payerType),
      creditOutstanding = outstanding,
      creditAvailable = available,
    )
  }

  private fun creditView(credit: com.squamed.core.admissionrcm.domain.CreditPatient): CreditPatientView =
    CreditPatientView.from(
      credit,
      patientName(credit.patientId),
      creditLedgerEntryRepository.findByCreditPatientIdOrderByRecordedAtDesc(credit.id ?: UUID(0, 0)).take(50).map(CreditLedgerEntryView::from),
    )

  private fun packetView(packet: com.squamed.core.admissionrcm.domain.DischargeClaimPacket): DischargeClaimPacketView =
    DischargeClaimPacketView.from(
      packet,
      claimDeductionRepository.findByPacketIdOrderByRecordedAtDesc(packet.id ?: UUID(0, 0)),
    )

  @Transactional(readOnly = true)
  fun getSummary(
    admissionId: UUID,
    hospitalId: UUID?,
  ): AdmissionRcmSummaryView {
    val admission = findAdmission(admissionId, hospitalId)
    val consent =
      admissionConsentRepository
        .findFirstByAdmissionIdAndConsentTypeOrderByCreatedAtDesc(admissionId, "admission")
        ?.let(AdmissionConsentView::from)
    val packageLink = admissionPackageRepository.findFirstByAdmissionIdAndStatusOrderBySelectedAtDesc(admissionId, "ACTIVE")
    val deposits = depositViews(admission)
    val credit = creditPatientRepository.findByHospitalIdAndPatientId(admission.hospitalId, admission.patientId)?.let { creditView(it) }
    val housekeeping =
      bedHousekeepingRepository
        .findByHospitalIdOrderByRequestedAtDesc(admission.hospitalId)
        .firstOrNull { it.admissionId == admissionId || (admission.bedId != null && it.bedId == admission.bedId && it.status != "READY") }
        ?.status
    return AdmissionRcmSummaryView(
      admissionId = admissionId,
      hospitalId = admission.hospitalId,
      patientId = admission.patientId,
      status = admission.status,
      payer = payerView(admission),
      packageLink = packageLink?.let(AdmissionPackageView::from),
      consent = consent,
      deposits = deposits,
      credit = credit,
      team = treatingTeamRepository.findByAdmissionIdOrderByAddedAtAsc(admissionId).map(TreatingTeamMemberView::from),
      doctorVisits = doctorVisitChargeRepository.findByAdmissionIdOrderByVisitDateDescBilledAtDesc(admissionId).map(DoctorVisitChargeView::from),
      attendantPasses = attendantPassRepository.findByAdmissionIdOrderByIssuedAtDesc(admissionId).map(AttendantPassView::from),
      exception = dischargeExceptionRepository.findByAdmissionId(admissionId)?.let(DischargeExceptionView::from),
      claimPacket = dischargeClaimPacketRepository.findByAdmissionId(admissionId)?.let { packetView(it) },
      reconciliation = finalBillReconciliationRepository.findByAdmissionId(admissionId)?.let(FinalBillReconciliationView::from),
      estimate = admissionEstimateRepository.findFirstByAdmissionIdOrderByCreatedAtDesc(admissionId)?.let(AdmissionEstimateView::from),
      billingLinks = admissionBillingLinkRepository.findByAdmissionIdOrderByCreatedAtDesc(admissionId).map(AdmissionBillingLinkView::from),
      wardStockIssues = wardStockIssueRepository.findByAdmissionIdOrderByIssuedAtDesc(admissionId).map(WardStockIssueView::from),
      housekeepingStatus = housekeeping,
    )
  }

  @Transactional
  fun updatePayer(
    admissionId: UUID,
    dto: AdmissionPayerUpdateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): AdmissionPayerView {
    val admission = findAdmission(admissionId, hospitalId)
    if (admission.status != "admitted") throw IllegalArgumentException("ADMISSION_NOT_ADMITTED")
    if (dto.payerType != null) admission.payerType = normalizePayer(dto.payerType)
    if (dto.payerName != null) admission.payerName = dto.payerName.trim().ifBlank { null }
    if (dto.policyNumber != null) admission.policyNumber = dto.policyNumber.trim().ifBlank { null }
    if (dto.memberId != null) admission.memberId = dto.memberId.trim().ifBlank { null }
    if (dto.preauthNumber != null) admission.preauthNumber = dto.preauthNumber.trim().ifBlank { null }
    val policyId = dto.policyId
    if (policyId != null) {
      val policy =
        insurancePolicyRepository.findByIdAndHospitalId(policyId, admission.hospitalId)
          ?: throw IllegalArgumentException("INSURANCE_POLICY_NOT_FOUND")
      if (policy.patientId != admission.patientId) throw IllegalArgumentException("ADMISSION_POLICY_PATIENT_MISMATCH")
      admission.policyId = policyId
      if (dto.policyNumber == null) admission.policyNumber = policy.policyNumber
      if (admission.payerName == null) admission.payerName = payerRepository.findById(policy.payerId).orElse(null)?.name
    }
    val preauthId = dto.preauthId
    if (preauthId != null) {
      val preauth =
        preauthRepository.findByIdAndHospitalId(preauthId, admission.hospitalId)
          ?: throw IllegalArgumentException("INSURANCE_PREAUTH_NOT_FOUND")
      if (preauth.patientId != admission.patientId) throw IllegalArgumentException("ADMISSION_PREAUTH_PATIENT_MISMATCH")
      admission.preauthId = preauthId
      if (dto.preauthNumber == null && admission.preauthNumber == null) {
        admission.preauthNumber = "PA-" + preauthId.toString().take(8).uppercase()
      }
    }
    if (dto.estimatedCost != null) {
      if (dto.estimatedCost.signum() < 0) throw IllegalArgumentException("ADMISSION_ESTIMATED_COST_INVALID")
      admission.estimatedCost = dto.estimatedCost
    }
    if (dto.creditLimit != null) {
      if (dto.creditLimit.signum() < 0) throw IllegalArgumentException("CREDIT_LIMIT_INVALID")
      admission.creditLimit = dto.creditLimit
      setupService.upsertCreditPatient(admission.hospitalId, admission.patientId, dto.creditLimit, null, null, actorId)
    }
    if (admission.payerType == "credit" && admission.creditLimit.signum() > 0 && admission.estimatedCost > admission.creditLimit) {
      throw IllegalStateException("CREDIT_LIMIT_EXCEEDED")
    }
    admission.updatedBy = actorId
    admissionRepository.save(admission)
    publish(admission, "admission.payer_updated", mapOf("payerType" to admission.payerType), actorId)
    return payerView(admission)
  }

  @Transactional
  fun selectPackage(
    admissionId: UUID,
    dto: AdmissionPackageSelectDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): AdmissionPackageView {
    val admission = findAdmission(admissionId, hospitalId)
    if (admission.status != "admitted") throw IllegalArgumentException("ADMISSION_NOT_ADMITTED")
    val link =
      setupService.selectPackage(
        admission = admission,
        packageId = dto.packageId,
        packageCode = dto.packageCode,
        packageVersionId = dto.packageVersionId,
        packageDays = dto.packageDays,
        roomCategory = dto.roomCategory,
        allowedRoomCategories = dto.allowedRoomCategories,
        notes = dto.notes,
        actorId = actorId,
        postCharge = true,
      )
    publish(admission, "admission.package_selected", mapOf("packageCode" to link.packageCode, "packageVersionId" to link.packageVersionId), actorId)
    return AdmissionPackageView.from(link)
  }

  @Transactional
  fun recordPackageDeviation(
    admissionId: UUID,
    dto: PackageDeviationDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): AdmissionPackageView {
    val admission = findAdmission(admissionId, hospitalId)
    if (admission.status != "admitted") throw IllegalArgumentException("ADMISSION_NOT_ADMITTED")
    val link = setupService.activePackage(admissionId) ?: throw IllegalArgumentException("PACKAGE_NOT_ACTIVE")
    val description = dto.description.trim()
    val reason = dto.reason.trim()
    if (description.isEmpty()) throw IllegalArgumentException("PACKAGE_DEVIATION_DESCRIPTION_REQUIRED")
    if (reason.isEmpty()) throw IllegalArgumentException("PACKAGE_DEVIATION_REASON_REQUIRED")
    if (dto.amountInr.signum() <= 0) throw IllegalArgumentException("PACKAGE_DEVIATION_AMOUNT_INVALID")
    val quantity = dto.quantity ?: 1
    if (quantity <= 0) throw IllegalArgumentException("PACKAGE_DEVIATION_QUANTITY_INVALID")
    val total = dto.amountInr.multiply(BigDecimal.valueOf(quantity.toLong()))
    val charge =
      billingService.postCharge(
        PostChargeDto(
          patientId = admission.patientId,
          hospitalId = admission.hospitalId,
          chargeCode = "PACKAGE-DEVIATION",
          chargeName = description,
          category = dto.category?.trim()?.ifBlank { null } ?: "package_deviation",
          quantity = quantity,
          unitPriceInr = dto.amountInr,
          reason = "Package deviation: $reason",
          sourceEventId = UUID.randomUUID(),
        ),
        actorId,
        admission.hospitalId,
      )
    admissionBillingLinkRepository.save(
      AdmissionBillingLink(
        hospitalId = admission.hospitalId,
        admissionId = admissionId,
        patientId = admission.patientId,
        chargeId = charge.id,
        packageVersionId = link.packageVersionId,
        category = "package_deviation",
        description = description,
        amount = total,
        includedInPackage = false,
        deviation = true,
      ).also { it.createdBy = actorId },
    )
    link.deviationAmount = link.deviationAmount.add(total)
    link.deviationReason = reason
    link.status = "DEVIATED"
    link.updatedBy = actorId
    admissionPackageRepository.save(link)
    publish(admission, "admission.package_deviation", mapOf("amount" to total, "reason" to reason), actorId)
    return AdmissionPackageView.from(link)
  }

  private fun depositViews(admission: com.squamed.core.ipd.domain.Admission): List<AdmissionDepositView> {
    val links = admissionDepositRepository.findByAdmissionIdOrderByReceivedAtDesc(admission.id ?: return emptyList())
    val billingDeposits = billingService.listDeposits(admission.patientId, admission.hospitalId).associateBy { it.id }
    return links.map { link ->
      val deposit = link.depositId?.let { billingDeposits[it] }
      if (deposit == null) {
        AdmissionDepositView.from(link)
      } else {
        val normalized =
          when (deposit.status.lowercase()) {
            "held" -> "HELD"
            "applied" -> "APPLIED"
            "refunded" -> "REFUNDED"
            else -> deposit.status.uppercase()
          }
        AdmissionDepositView(
          id = link.id,
          admissionId = link.admissionId,
          depositId = link.depositId,
          receiptNumber = link.receiptNumber,
          amount = link.amount,
          method = link.method,
          reference = link.reference,
          status = normalized,
          receivedAt = link.receivedAt,
          appliedInvoiceId = deposit.appliedInvoiceId ?: link.appliedInvoiceId,
          appliedAt = deposit.appliedAt ?: link.appliedAt,
          notes = link.notes,
        )
      }
    }
  }

  @Transactional(readOnly = true)
  fun deposits(
    admissionId: UUID,
    hospitalId: UUID?,
  ): List<AdmissionDepositView> = depositViews(findAdmission(admissionId, hospitalId))

  @Transactional
  fun addDeposit(
    admissionId: UUID,
    dto: AdmissionDepositCreateDto,
    actorId: UUID,
    principal: SquamedPrincipal,
    hospitalId: UUID?,
  ): AdmissionDepositView {
    val admission = findAdmission(admissionId, hospitalId)
    if (admission.status != "admitted") throw IllegalArgumentException("ADMISSION_NOT_ADMITTED")
    val link = setupService.recordDeposit(admission, dto.amountInr, dto.method, dto.reference, dto.notes, actorId, principal)
    publish(admission, "admission.deposit_received", mapOf("receiptNumber" to link.receiptNumber, "amount" to link.amount), actorId)
    return AdmissionDepositView.from(link)
  }

  @Transactional
  fun applyDeposit(
    admissionId: UUID,
    linkId: UUID,
    dto: AdmissionDepositApplyDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): AdmissionDepositView {
    val admission = findAdmission(admissionId, hospitalId)
    val link = admissionDepositRepository.findByIdAndAdmissionId(linkId, admissionId) ?: throw IllegalArgumentException("ADMISSION_DEPOSIT_NOT_FOUND")
    if (link.status != "HELD") throw IllegalStateException("ADMISSION_DEPOSIT_NOT_HELD")
    val invoice =
      invoiceRepository.findByIdAndHospitalId(dto.invoiceId, admission.hospitalId)
        ?: throw IllegalArgumentException("INVOICE_NOT_FOUND")
    if (invoice.patientId != admission.patientId) throw IllegalArgumentException("INVOICE_PATIENT_MISMATCH")
    if (invoice.status == "cancelled") throw IllegalArgumentException("INVOICE_CANCELLED")
    if (invoice.amountDueInr.signum() <= 0) throw IllegalStateException("INVOICE_ALREADY_PAID")
    val depositId = link.depositId ?: throw IllegalStateException("ADMISSION_DEPOSIT_MISSING_BILLING_REF")
    billingService.applyDeposit(depositId, dto.invoiceId, admission.hospitalId)
    link.status = "APPLIED"
    link.appliedInvoiceId = dto.invoiceId
    link.appliedAt = Instant.now()
    link.updatedBy = actorId
    admissionDepositRepository.save(link)
    publish(admission, "admission.deposit_applied", mapOf("receiptNumber" to link.receiptNumber, "invoiceId" to dto.invoiceId), actorId)
    return AdmissionDepositView.from(link)
  }

  @Transactional(readOnly = true)
  fun creditPatients(
    hospitalId: UUID,
    query: String?,
  ): List<CreditPatientView> {
    val needle = query?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
    return creditPatientRepository
      .findByHospitalIdOrderByOutstandingDesc(hospitalId)
      .map { credit ->
        val name = patientName(credit.patientId)
        credit to name
      }.filter { (credit, name) ->
        if (needle == null) {
          true
        } else {
          val mrn = patientRecordRepository.findById(credit.patientId).orElse(null)?.mrn
          (name?.lowercase()?.contains(needle) == true) || (mrn?.lowercase()?.contains(needle) == true)
        }
      }.map { (credit, name) -> CreditPatientView.from(credit, name) }
  }

  @Transactional(readOnly = true)
  fun creditPatient(
    patientId: UUID,
    hospitalId: UUID,
  ): CreditPatientView {
    val credit = creditPatientRepository.findByHospitalIdAndPatientId(hospitalId, patientId)
    if (credit == null) {
      return CreditPatientView(patientId, patientName(patientId), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, "NOT_CONFIGURED", null)
    }
    return creditView(credit)
  }

  @Transactional(readOnly = true)
  fun admissionCredit(
    admissionId: UUID,
    hospitalId: UUID?,
  ): CreditPatientView {
    val admission = findAdmission(admissionId, hospitalId)
    return creditPatient(admission.patientId, admission.hospitalId)
  }

  @Transactional
  fun updateCreditPatient(
    admissionId: UUID,
    dto: CreditPatientUpdateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): CreditPatientView {
    val admission = findAdmission(admissionId, hospitalId)
    val credit =
      setupService.upsertCreditPatient(
        admission.hospitalId,
        admission.patientId,
        dto.creditLimit ?: admission.creditLimit,
        dto.status,
        dto.notes,
        actorId,
      )
    admission.creditLimit = credit.creditLimit
    admission.updatedBy = actorId
    admissionRepository.save(admission)
    publish(admission, "admission.credit_updated", mapOf("creditLimit" to credit.creditLimit, "status" to credit.status), actorId)
    return creditView(credit)
  }

  @Transactional
  fun recordCreditEntry(
    admissionId: UUID,
    dto: com.squamed.core.admissionrcm.api.CreditLedgerEntryDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): CreditPatientView {
    val admission = findAdmission(admissionId, hospitalId)
    setupService.recordCreditEntry(
      admission.hospitalId,
      admission.patientId,
      admissionId,
      dto.entryType,
      dto.amountInr,
      dto.reference,
      dto.note,
      actorId,
      true,
    )
    publish(admission, "admission.credit_ledger_entry", mapOf("entryType" to dto.entryType, "amount" to dto.amountInr), actorId)
    return creditPatient(admission.patientId, admission.hospitalId)
  }

  @Transactional(readOnly = true)
  fun team(
    admissionId: UUID,
    hospitalId: UUID?,
  ): List<TreatingTeamMemberView> {
    findAdmission(admissionId, hospitalId)
    return treatingTeamRepository.findByAdmissionIdOrderByAddedAtAsc(admissionId).map(TreatingTeamMemberView::from)
  }

  @Transactional
  fun addTeamMember(
    admissionId: UUID,
    dto: TreatingTeamCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): TreatingTeamMemberView {
    val admission = findAdmission(admissionId, hospitalId)
    if (admission.status != "admitted") throw IllegalArgumentException("ADMISSION_NOT_ADMITTED")
    val role = dto.role.trim().uppercase()
    if (role !in TEAM_ROLES) throw IllegalArgumentException("TEAM_ROLE_INVALID")
    val existing = treatingTeamRepository.findFirstByAdmissionIdAndDoctorIdAndRoleAndActiveTrue(admissionId, dto.doctorId, role)
    if (existing != null) return TreatingTeamMemberView.from(existing)
    val saved =
      treatingTeamRepository.save(
        TreatingTeamMember(
          hospitalId = admission.hospitalId,
          admissionId = admissionId,
          doctorId = dto.doctorId,
          doctorName = dto.doctorName?.trim()?.ifBlank { null } ?: setupService.doctorName(dto.doctorId),
          role = role,
          department = dto.department?.trim()?.ifBlank { null },
          referralFrom = dto.referralFrom?.trim()?.ifBlank { null },
          referralReason = dto.referralReason?.trim()?.ifBlank { null },
          active = true,
          addedBy = actorId,
          addedAt = Instant.now(),
        ).also { it.createdBy = actorId },
      )
    if (role == "ADMITTING_CONSULTANT") admission.admittingConsultantId = dto.doctorId
    if (role == "TREATING_CONSULTANT") admission.treatingConsultantId = dto.doctorId
    if (admission.attendingDoctorId == null) admission.attendingDoctorId = dto.doctorId
    admission.updatedBy = actorId
    admissionRepository.save(admission)
    publish(admission, "admission.team_updated", mapOf("doctorId" to dto.doctorId, "role" to role), actorId)
    return TreatingTeamMemberView.from(saved)
  }

  @Transactional
  fun removeTeamMember(
    admissionId: UUID,
    memberId: UUID,
    actorId: UUID,
    hospitalId: UUID?,
  ): TreatingTeamMemberView {
    val admission = findAdmission(admissionId, hospitalId)
    val member = treatingTeamRepository.findByIdAndAdmissionId(memberId, admissionId) ?: throw IllegalArgumentException("TEAM_MEMBER_NOT_FOUND")
    member.active = false
    member.updatedBy = actorId
    treatingTeamRepository.save(member)
    publish(admission, "admission.team_updated", mapOf("doctorId" to member.doctorId, "role" to member.role, "active" to false), actorId)
    return TreatingTeamMemberView.from(member)
  }

  @Transactional(readOnly = true)
  fun doctorVisits(
    admissionId: UUID,
    hospitalId: UUID?,
  ): List<DoctorVisitChargeView> {
    findAdmission(admissionId, hospitalId)
    return doctorVisitChargeRepository.findByAdmissionIdOrderByVisitDateDescBilledAtDesc(admissionId).map(DoctorVisitChargeView::from)
  }

  @Transactional
  fun addDoctorVisit(
    admissionId: UUID,
    dto: DoctorVisitCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): DoctorVisitChargeView {
    val admission = findAdmission(admissionId, hospitalId)
    if (admission.status != "admitted") throw IllegalArgumentException("ADMISSION_NOT_ADMITTED")
    val doctorId = dto.doctorId ?: admission.treatingConsultantId ?: admission.admittingConsultantId ?: admission.attendingDoctorId
    if (doctorId == null) throw IllegalArgumentException("DOCTOR_REQUIRED")
    val visitDate = dto.visitDate ?: LocalDate.now()
    val visitType = (dto.visitType ?: "DAILY_ROUND").trim().uppercase()
    if (visitType !in VISIT_TYPES) throw IllegalArgumentException("DOCTOR_VISIT_TYPE_INVALID")
    if (doctorVisitChargeRepository.findExisting(admissionId, visitDate, visitType, doctorId).isNotEmpty()) {
      throw IllegalStateException("DOCTOR_VISIT_ALREADY_BILLED")
    }
    val doctorName = dto.doctorName?.trim()?.ifBlank { null } ?: setupService.doctorName(doctorId)
    val charge = dto.visitChargeInr ?: resolveVisitCharge(admission, visitType)
    if (charge.signum() < 0) throw IllegalArgumentException("DOCTOR_VISIT_CHARGE_INVALID")
    var chargeId: UUID? = null
    if (dto.postCharge != false && charge.signum() > 0) {
      val sourceId = UUID.nameUUIDFromBytes("doctor-visit:${admission.id}:$doctorId:$visitDate:$visitType".toByteArray())
      val posted =
        billingService.postCharge(
          PostChargeDto(
            patientId = admission.patientId,
            hospitalId = admission.hospitalId,
            chargeCode = "DOCTOR-VISIT-$visitType",
            chargeName = "Doctor visit (${visitType.replace('_', ' ').lowercase()}) - ${doctorName ?: "Doctor"}",
            category = "doctor_visit",
            quantity = 1,
            unitPriceInr = charge,
            reason = "Doctor visit: $visitType on $visitDate",
            sourceEventId = sourceId,
          ),
          actorId,
          admission.hospitalId,
        )
      chargeId = posted.id
      admissionBillingLinkRepository.save(
        AdmissionBillingLink(
          hospitalId = admission.hospitalId,
          admissionId = admissionId,
          patientId = admission.patientId,
          chargeId = chargeId,
          category = "doctor_visit",
          description = "Doctor visit ($visitType)",
          amount = charge,
          includedInPackage = false,
          deviation = false,
        ).also { it.createdBy = actorId },
      )
    }
    val saved =
      doctorVisitChargeRepository.save(
        DoctorVisitCharge(
          hospitalId = admission.hospitalId,
          admissionId = admissionId,
          patientId = admission.patientId,
          doctorId = doctorId,
          doctorName = doctorName,
          visitDate = visitDate,
          visitType = visitType,
          visitCharge = charge,
          chargeId = chargeId,
          notes = dto.notes?.trim()?.ifBlank { null },
          billedBy = actorId,
          billedAt = Instant.now(),
        ).also { it.createdBy = actorId },
      )
    publish(admission, "admission.doctor_visit_billed", mapOf("doctorId" to doctorId, "visitType" to visitType, "charge" to charge), actorId)
    return DoctorVisitChargeView.from(saved)
  }

  private fun resolveVisitCharge(
    admission: com.squamed.core.ipd.domain.Admission,
    visitType: String,
  ): BigDecimal {
    val payerClass = payerRateCardClass(admission.payerType)
    val codes = listOf("DOCTOR-VISIT-$visitType", "DOCTOR-VISIT", "VISIT-$visitType")
    for (code in codes) {
      rateCardRepository.findActive(admission.hospitalId, payerClass, code).firstOrNull()?.let { return it.priceInr }
    }
    for (code in codes) {
      tariffItemRepository.findByCode(admission.hospitalId, code).firstOrNull { it.isActive }?.let { return it.priceInr }
    }
    return BigDecimal.ZERO
  }

  @Transactional(readOnly = true)
  fun attendantPasses(
    admissionId: UUID,
    hospitalId: UUID?,
  ): List<AttendantPassView> {
    findAdmission(admissionId, hospitalId)
    return attendantPassRepository.findByAdmissionIdOrderByIssuedAtDesc(admissionId).map(AttendantPassView::from)
  }

  @Transactional
  fun issueAttendantPass(
    admissionId: UUID,
    dto: AttendantPassCreateDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): AttendantPassView {
    val admission = findAdmission(admissionId, hospitalId)
    if (admission.status != "admitted") throw IllegalArgumentException("ADMISSION_NOT_ADMITTED")
    val name = dto.attendantName.trim()
    if (name.isEmpty()) throw IllegalArgumentException("ATTENDANT_NAME_REQUIRED")
    val now = Instant.now()
    val sequence = documentNumbering.next(admission.hospitalId, "ATTENDANT_PASS")
    val saved =
      attendantPassRepository.save(
        AttendantPass(
          hospitalId = admission.hospitalId,
          admissionId = admissionId,
          patientId = admission.patientId,
          passNumber = "AP-" + String.format("%05d", sequence),
          attendantName = name,
          relationship = dto.relationship?.trim()?.ifBlank { null },
          phone = dto.phone?.trim()?.ifBlank { null },
          idProofType = dto.idProofType?.trim()?.ifBlank { null },
          idProofNumber = dto.idProofNumber?.trim()?.ifBlank { null },
          validFrom = now,
          validUntil = dto.validUntil ?: now.plusSeconds(86_400),
          status = "ACTIVE",
          issuedBy = actorId,
          issuedAt = now,
          notes = dto.notes?.trim()?.ifBlank { null },
        ).also { it.createdBy = actorId },
      )
    publish(admission, "admission.attendant_pass_issued", mapOf("passNumber" to saved.passNumber), actorId)
    return AttendantPassView.from(saved)
  }

  @Transactional
  fun returnAttendantPass(
    admissionId: UUID,
    passId: UUID,
    actorId: UUID,
    hospitalId: UUID?,
  ): AttendantPassView {
    val admission = findAdmission(admissionId, hospitalId)
    val pass = attendantPassRepository.findByIdAndAdmissionId(passId, admissionId) ?: throw IllegalArgumentException("ATTENDANT_PASS_NOT_FOUND")
    if (pass.status != "ACTIVE") throw IllegalStateException("ATTENDANT_PASS_NOT_ACTIVE")
    val now = Instant.now()
    pass.status = "RETURNED"
    pass.returnedAt = now
    pass.returnedBy = actorId
    pass.updatedBy = actorId
    attendantPassRepository.save(pass)
    if (attendantPassRepository.findByAdmissionIdAndStatus(admissionId, "ACTIVE").isEmpty()) {
      val checklist =
        dischargeChecklistRepository.findByAdmissionId(admissionId).orElseGet {
          DischargeChecklist(admissionId = admissionId).also { it.createdBy = actorId }
        }
      checklist.attendantPassReturned = true
      checklist.attendantPassReturnedAt = now
      checklist.updatedBy = actorId
      dischargeChecklistRepository.save(checklist)
    }
    publish(admission, "admission.attendant_pass_returned", mapOf("passNumber" to pass.passNumber), actorId)
    return AttendantPassView.from(pass)
  }

  @Transactional(readOnly = true)
  fun wardStock(
    hospitalId: UUID,
    wardId: UUID?,
  ): List<WardStockItemView> {
    val actorId = currentActorId()
    if (actorId != null && wardId != null && !canAccessWard(actorId, wardId)) {
      throw AccessDeniedException("LOCATION_FORBIDDEN")
    }
    val rows =
      if (wardId != null) {
        wardStockItemRepository.findByHospitalIdAndWardIdOrderByItemNameAsc(hospitalId, wardId)
      } else {
        wardStockItemRepository.findByHospitalIdOrderByItemNameAsc(hospitalId)
      }
    return rows.filter { canAccessWard(actorId, it.wardId) }.map(WardStockItemView::from)
  }

  @Transactional
  fun upsertWardStockItem(
    hospitalId: UUID,
    dto: WardStockItemDto,
    actorId: UUID,
  ): WardStockItemView {
    if (!canAccessWard(currentActorId() ?: actorId, dto.wardId)) throw AccessDeniedException("LOCATION_FORBIDDEN")
    val code = dto.itemCode.trim()
    val name = dto.itemName.trim()
    if (code.isEmpty()) throw IllegalArgumentException("WARD_STOCK_CODE_REQUIRED")
    if (name.isEmpty()) throw IllegalArgumentException("WARD_STOCK_NAME_REQUIRED")
    val quantity = dto.quantityOnHand ?: 0
    val reorder = dto.reorderLevel ?: 0
    if (quantity < 0) throw IllegalArgumentException("WARD_STOCK_QUANTITY_INVALID")
    if (reorder < 0) throw IllegalArgumentException("WARD_STOCK_REORDER_INVALID")
    val existing =
      if (dto.wardId != null) {
        wardStockItemRepository.findByHospitalIdAndWardIdAndItemCode(hospitalId, dto.wardId, code)
      } else {
        wardStockItemRepository.findByHospitalIdAndWardIdIsNullAndItemCode(hospitalId, code)
      }
    val item = existing ?: WardStockItem(hospitalId = hospitalId, wardId = dto.wardId, itemCode = code, itemName = name).also { it.createdBy = actorId }
    item.wardId = dto.wardId
    item.itemName = name
    if (dto.category != null) item.category = dto.category.trim().ifBlank { null }
    if (dto.unit != null) item.unit = dto.unit.trim().ifBlank { "unit" }
    if (dto.quantityOnHand != null) item.quantityOnHand = quantity
    if (dto.reorderLevel != null) item.reorderLevel = reorder
    if (dto.isActive != null) item.isActive = dto.isActive
    if (dto.notes != null) item.notes = dto.notes.trim().ifBlank { null }
    item.updatedBy = actorId
    return WardStockItemView.from(wardStockItemRepository.save(item))
  }

  @Transactional(readOnly = true)
  fun wardStockIssues(
    admissionId: UUID,
    hospitalId: UUID?,
  ): List<WardStockIssueView> {
    findAdmission(admissionId, hospitalId)
    return wardStockIssueRepository.findByAdmissionIdOrderByIssuedAtDesc(admissionId).map(WardStockIssueView::from)
  }

  @Transactional
  fun issueWardStock(
    admissionId: UUID,
    dto: WardStockIssueDto,
    actorId: UUID,
    hospitalId: UUID?,
  ): WardStockIssueView {
    val admission = findAdmission(admissionId, hospitalId)
    if (admission.status != "admitted") throw IllegalArgumentException("ADMISSION_NOT_ADMITTED")
    if (dto.quantity <= 0) throw IllegalArgumentException("WARD_STOCK_QUANTITY_INVALID")
    val item = wardStockItemRepository.findByIdAndHospitalId(dto.itemId, admission.hospitalId) ?: throw IllegalArgumentException("WARD_STOCK_ITEM_NOT_FOUND")
    if (!canAccessWard(currentActorId() ?: actorId, item.wardId ?: admission.wardId)) {
      throw AccessDeniedException("LOCATION_FORBIDDEN")
    }
    if (!item.isActive) throw IllegalStateException("WARD_STOCK_ITEM_INACTIVE")
    if (admission.wardId != null && item.wardId != null && item.wardId != admission.wardId) {
      throw IllegalArgumentException("WARD_STOCK_WARD_MISMATCH")
    }
    if (item.quantityOnHand < dto.quantity) throw IllegalStateException("WARD_STOCK_INSUFFICIENT")
    item.quantityOnHand -= dto.quantity
    item.updatedBy = actorId
    wardStockItemRepository.save(item)
    val saved =
      wardStockIssueRepository.save(
        WardStockIssue(
          hospitalId = admission.hospitalId,
          admissionId = admissionId,
          wardId = item.wardId ?: admission.wardId,
          itemId = item.id ?: throw IllegalStateException("WARD_STOCK_ITEM_ID_MISSING"),
          itemName = item.itemName,
          quantity = dto.quantity,
          issuedBy = actorId,
          issuedAt = Instant.now(),
          notes = dto.notes?.trim()?.ifBlank { null },
        ).also { it.createdBy = actorId },
      )
    publish(admission, "admission.ward_stock_issued", mapOf("itemId" to item.id, "quantity" to dto.quantity), actorId)
    return WardStockIssueView.from(saved)
  }

  @Transactional(readOnly = true)
  fun latestEstimate(
    admissionId: UUID,
    hospitalId: UUID?,
  ): AdmissionEstimateView? {
    findAdmission(admissionId, hospitalId)
    return admissionEstimateRepository.findFirstByAdmissionIdOrderByCreatedAtDesc(admissionId)?.let(AdmissionEstimateView::from)
  }

  @Transactional
  fun createEstimate(
    admissionId: UUID,
    dto: EstimateGenerateDto,
    actorId: UUID,
    principal: SquamedPrincipal,
    hospitalId: UUID?,
  ): AdmissionEstimateView {
    val admission = findAdmission(admissionId, hospitalId)
    if (admission.status != "admitted") throw IllegalArgumentException("ADMISSION_NOT_ADMITTED")
    val packageLink = setupService.activePackage(admissionId)
    val packageAmount = dto.packageAmount ?: packageLink?.packagePrice ?: BigDecimal.ZERO
    val roomTariff = admission.roomId?.let { roomRepository.findById(it).orElse(null)?.tariffPerDay } ?: BigDecimal.ZERO
    val roomDays = packageLink?.packageDays?.takeIf { it > 0 } ?: 1
    val roomAmount = dto.roomAmount ?: roomTariff.multiply(BigDecimal.valueOf(roomDays.toLong()))
    val doctorAmount =
      dto.doctorAmount
        ?: doctorVisitChargeRepository
          .findByAdmissionIdOrderByVisitDateDescBilledAtDesc(admissionId)
          .fold(BigDecimal.ZERO) { acc, visit -> acc.add(visit.visitCharge) }
    val otherAmount =
      dto.otherAmount
        ?: admission.estimatedCost
          .subtract(packageAmount)
          .subtract(roomAmount)
          .subtract(doctorAmount)
          .coerceAtLeast(BigDecimal.ZERO)
    val total = packageAmount.add(roomAmount).add(doctorAmount).add(otherAmount)
    if (total.signum() <= 0) throw IllegalArgumentException("ESTIMATE_AMOUNT_INVALID")
    val saved =
      setupService.generateEstimate(
        admission,
        packageAmount,
        roomAmount,
        doctorAmount,
        otherAmount,
        total,
        dto.notes,
        actorId,
        principal,
        dto.expiresInDays ?: 7,
      )
    publish(admission, "admission.estimate_generated", mapOf("estimateNumber" to saved.estimateNumber, "total" to total), actorId)
    return AdmissionEstimateView.from(saved)
  }

  @Transactional(readOnly = true)
  fun options(
    patientId: UUID?,
    hospitalId: UUID,
  ): AdmissionRcmOptionsView {
    val roomCategories =
      roomRepository
        .findByHospitalId(hospitalId)
        .map { it.type.trim().lowercase() }
        .filter { it.isNotEmpty() }
        .distinct()
        .sorted()
    val packages =
      billingPackageRepository
        .findAllByIsActiveTrue()
        .filter { it.hospitalId == null || it.hospitalId == hospitalId }
        .map { pkg ->
          val versions = packageVersionRepository.findByPackageIdOrderByPackageVersionDesc(pkg.id ?: UUID(0, 0))
          PackageOptionView(
            id = pkg.id,
            code = pkg.code,
            name = pkg.name,
            scheme = pkg.scheme,
            description = pkg.description,
            inclusions = pkg.inclusions,
            exclusions = pkg.exclusions,
            packageType = pkg.packageType,
            versions = versions.map { PackageVersionOptionView(it.id, it.packageVersion, it.priceInr, it.effectiveFrom, it.isActive) },
          )
        }.sortedBy { it.name.lowercase() }
    val payers =
      payerRepository.findByHospitalIdOrderByCodeAsc(hospitalId).map {
        PayerOptionView(it.id, it.code, it.name, it.payerType, it.schemeCode, it.empanelmentId)
      }
    val payerNames = payers.associate { it.id to it.name }
    val policies =
      if (patientId == null) {
        emptyList()
      } else {
        insurancePolicyRepository.findByHospitalIdAndPatientIdOrderByCreatedAtDesc(hospitalId, patientId).map { policy ->
          PolicyOptionView(
            policy.id,
            policy.patientId,
            policy.payerId,
            payerNames[policy.payerId],
            policy.policyNumber,
            policy.validFrom,
            policy.validTo,
            policy.coverageLimit,
            policy.status,
          )
        }
      }
    val preauths =
      if (patientId == null) {
        emptyList()
      } else {
        preauthRepository.findByHospitalIdOrderByRequestedAtDesc(hospitalId).filter { it.patientId == patientId }.map { preauth ->
          PreauthOptionView(
            preauth.id,
            preauth.policyId,
            preauth.patientId,
            preauth.status,
            preauth.requestedAmount,
            preauth.approvedAmount,
            preauth.reason,
            preauth.requestedAt,
          )
        }
      }
    return AdmissionRcmOptionsView(
      payerTypes = PAYER_TYPES.toList(),
      roomCategories = roomCategories,
      packages = packages,
      rateCards = billingService.listRateCards(hospitalId),
      consultants = consultants(hospitalId, null),
      payers = payers,
      policies = policies,
      preauths = preauths,
    )
  }

  @Transactional(readOnly = true)
  fun consultants(
    hospitalId: UUID?,
    query: String?,
  ): List<ConsultantOptionView> {
    val needle = query?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
    return userAccountRepository
      .findByStatus(UserStatus.ACTIVE)
      .mapNotNull { user ->
        val id = user.id ?: return@mapNotNull null
        val assignments = userAccountRepository.findActiveRolesForUser(id)
        val roles = assignments.map { it.role.name }.distinct()
        if (roles.none { it in CONSULTANT_ROLES || it.contains("DOCTOR") || it == "RMO" }) return@mapNotNull null
        if (hospitalId != null && assignments.isNotEmpty() && assignments.none { it.hospitalId == null || it.hospitalId == hospitalId }) return@mapNotNull null
        val name = userProfileRepository.findByUserId(id).orElse(null)?.effectiveDisplayName ?: user.email
        if (needle != null && !name.lowercase().contains(needle) && !user.email.lowercase().contains(needle)) return@mapNotNull null
        ConsultantOptionView(id, name, user.email, roles)
      }.sortedBy { it.displayName.lowercase() }
  }

  private fun publish(
    admission: com.squamed.core.ipd.domain.Admission,
    eventType: String,
    payload: Map<String, Any?>,
    actorId: UUID?,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "admission-rcm-service",
        entityType = "admission",
        entityId = admission.id,
        hospitalId = admission.hospitalId,
        payload = payload,
        actorId = actorId,
      ),
    )
  }

  companion object {
    val PAYER_TYPES = setOf("cash", "tpa", "insurance", "corporate", "cghs", "esic", "pmjay", "state_scheme", "credit")
    val TEAM_ROLES = setOf("ADMITTING_CONSULTANT", "TREATING_CONSULTANT", "RMO", "JUNIOR_DOCTOR", "CROSS_REFERRAL")
    val VISIT_TYPES = setOf("DAILY_ROUND", "SPECIALIST_CONSULT", "FOLLOW_UP", "CROSS_REFERRAL", "RMO_ROUND")
    val CONSULTANT_ROLES = setOf("DOCTOR", "SURGEON", "ANAESTHESIOLOGIST", "RADIOLOGIST", "PATHOLOGIST", "CMO")
  }
}
