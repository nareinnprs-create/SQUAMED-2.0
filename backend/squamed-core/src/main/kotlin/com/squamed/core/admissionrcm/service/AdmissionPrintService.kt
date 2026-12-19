package com.squamed.core.admissionrcm.service

import com.squamed.core.admissionrcm.api.PrintDocumentView
import com.squamed.core.admissionrcm.api.PrintLineView
import com.squamed.core.admissionrcm.api.PrintSectionView
import com.squamed.core.admissionrcm.repository.AdmissionBillingLinkRepository
import com.squamed.core.admissionrcm.repository.AdmissionConsentRepository
import com.squamed.core.admissionrcm.repository.AdmissionDepositRepository
import com.squamed.core.admissionrcm.repository.AdmissionEstimateRepository
import com.squamed.core.admissionrcm.repository.AdmissionPackageRepository
import com.squamed.core.admissionrcm.repository.AttendantPassRepository
import com.squamed.core.admissionrcm.repository.ClaimDeductionRepository
import com.squamed.core.admissionrcm.repository.CreditPatientRepository
import com.squamed.core.admissionrcm.repository.DischargeClaimPacketRepository
import com.squamed.core.admissionrcm.repository.DischargeExceptionRepository
import com.squamed.core.admissionrcm.repository.DoctorVisitChargeRepository
import com.squamed.core.admissionrcm.repository.FinalBillReconciliationRepository
import com.squamed.core.admissionrcm.repository.TreatingTeamRepository
import com.squamed.core.billing.repository.ChargeRepository
import com.squamed.core.billing.repository.InvoiceLineRepository
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.billing.repository.PaymentRepository
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.hospitalconfig.repository.BedRepository
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.hospitalconfig.repository.RoomRepository
import com.squamed.core.hospitalconfig.repository.WardRepository
import com.squamed.core.ipd.domain.Admission
import com.squamed.core.ipd.repository.AdmissionRepository
import com.squamed.core.ipd.repository.DischargeSummaryRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

@Service
class AdmissionPrintService(
  private val admissionRepository: AdmissionRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val hospitalRepository: HospitalRepository,
  private val bedRepository: BedRepository,
  private val roomRepository: RoomRepository,
  private val wardRepository: WardRepository,
  private val dischargeSummaryRepository: DischargeSummaryRepository,
  private val admissionConsentRepository: AdmissionConsentRepository,
  private val admissionPackageRepository: AdmissionPackageRepository,
  private val admissionEstimateRepository: AdmissionEstimateRepository,
  private val admissionDepositRepository: AdmissionDepositRepository,
  private val admissionBillingLinkRepository: AdmissionBillingLinkRepository,
  private val doctorVisitChargeRepository: DoctorVisitChargeRepository,
  private val treatingTeamRepository: TreatingTeamRepository,
  private val attendantPassRepository: AttendantPassRepository,
  private val dischargeExceptionRepository: DischargeExceptionRepository,
  private val dischargeClaimPacketRepository: DischargeClaimPacketRepository,
  private val claimDeductionRepository: ClaimDeductionRepository,
  private val finalBillReconciliationRepository: FinalBillReconciliationRepository,
  private val creditPatientRepository: CreditPatientRepository,
  private val invoiceRepository: InvoiceRepository,
  private val invoiceLineRepository: InvoiceLineRepository,
  private val paymentRepository: PaymentRepository,
  private val chargeRepository: ChargeRepository,
  private val setupService: AdmissionSetupService,
) {
  private val stamp = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm").withZone(ZoneId.of("Asia/Kolkata"))

  private fun findAdmission(
    id: UUID,
    hospitalId: UUID?,
  ) = admissionRepository.findById(id).orElseThrow { IllegalArgumentException("ADMISSION_NOT_FOUND") }.also {
    requireSameHospital(hospitalId, it.hospitalId)
  }

  private fun fmt(value: Instant?): String = value?.let { stamp.format(it) } ?: "-"

  private fun money(value: BigDecimal?): String = "INR " + (value ?: BigDecimal.ZERO).toPlainString()

  private fun patientName(admission: Admission): String? =
    patientRecordRepository.findById(admission.patientId).orElse(null)?.let {
      listOfNotNull(it.firstName, it.lastName).joinToString(" ").trim().ifBlank { null }
    }

  private fun patientMrn(admission: Admission): String? = patientRecordRepository.findById(admission.patientId).orElse(null)?.mrn

  private fun hospitalName(admission: Admission): String? = hospitalRepository.findById(admission.hospitalId).orElse(null)?.name

  private fun bedLabel(admission: Admission): String? = admission.bedId?.let { bedRepository.findById(it).orElse(null)?.label }

  private fun roomLabel(admission: Admission): String? =
    admission.roomId?.let { roomRepository.findById(it).orElse(null) }?.let { listOfNotNull(it.name, it.type).joinToString(" / ") }

  private fun wardLabel(admission: Admission): String? = admission.wardId?.let { wardRepository.findById(it).orElse(null)?.name }

  private fun consultantName(
    admission: Admission,
    doctorId: UUID?,
  ): String? {
    if (doctorId == null) return null
    val fromTeam = treatingTeamRepository.findByAdmissionIdOrderByAddedAtAsc(admission.id ?: UUID(0, 0)).firstOrNull { it.doctorId == doctorId }?.doctorName
    return fromTeam ?: setupService.doctorName(doctorId)
  }

  @Transactional(readOnly = true)
  fun admissionForm(
    admissionId: UUID,
    hospitalId: UUID?,
  ): PrintDocumentView {
    val admission = findAdmission(admissionId, hospitalId)
    val consent = admissionConsentRepository.findFirstByAdmissionIdAndConsentTypeOrderByCreatedAtDesc(admissionId, "admission")
    val packageLink = admissionPackageRepository.findFirstByAdmissionIdAndStatusOrderBySelectedAtDesc(admissionId, "ACTIVE")
    val team = treatingTeamRepository.findByAdmissionIdOrderByAddedAtAsc(admissionId)
    val passes = attendantPassRepository.findByAdmissionIdOrderByIssuedAtDesc(admissionId)
    val estimate = admissionEstimateRepository.findFirstByAdmissionIdOrderByCreatedAtDesc(admissionId)
    val deposits = admissionDepositRepository.findByAdmissionIdOrderByReceivedAtDesc(admissionId)
    val sections =
      listOf(
        PrintSectionView(
          "Patient & admission",
          listOf(
            PrintLineView("Patient", patientName(admission) ?: "-"),
            PrintLineView("MRN", patientMrn(admission) ?: "-"),
            PrintLineView("Admission ID", admissionId.toString()),
            PrintLineView("Admission type", admission.admissionType),
            PrintLineView("Source", admission.source),
            PrintLineView("Admitted at", fmt(admission.admittedAt)),
            PrintLineView(
              "Ward / Room / Bed",
              listOfNotNull(wardLabel(admission), roomLabel(admission), bedLabel(admission)).joinToString(" / ").ifBlank { "-" },
            ),
            PrintLineView("Room category", admission.roomCategory ?: "-"),
            PrintLineView("Diagnosis", admission.admissionDiagnosis ?: "-"),
            PrintLineView("Isolation", admission.isolationType),
          ),
        ),
        PrintSectionView(
          "Payer & scheme",
          listOf(
            PrintLineView("Payer type", admission.payerType),
            PrintLineView("Payer name", admission.payerName ?: "-"),
            PrintLineView("Policy number", admission.policyNumber ?: "-"),
            PrintLineView("Member ID", admission.memberId ?: "-"),
            PrintLineView("Preauth number", admission.preauthNumber ?: "-"),
            PrintLineView("Estimated cost", money(admission.estimatedCost)),
            PrintLineView("Advance deposit", money(admission.advanceDeposit)),
            PrintLineView("Credit limit", money(admission.creditLimit)),
          ),
        ),
        PrintSectionView(
          "Package & consultants",
          listOf(
            PrintLineView("Package", packageLink?.let { "${it.packageName} (${it.packageCode}) v${it.packageVersionId ?: "-"}" } ?: "-"),
            PrintLineView("Package days", packageLink?.packageDays?.toString() ?: "-"),
            PrintLineView("Package price", money(packageLink?.packagePrice)),
            PrintLineView("Inclusions", packageLink?.inclusions ?: "-"),
            PrintLineView("Exclusions", packageLink?.exclusions ?: "-"),
            PrintLineView("Admitting consultant", consultantName(admission, admission.admittingConsultantId ?: admission.attendingDoctorId) ?: "-"),
            PrintLineView("Treating consultant", consultantName(admission, admission.treatingConsultantId ?: admission.admittingConsultantId) ?: "-"),
            PrintLineView("Treating team", team.joinToString(", ") { "${it.doctorName ?: it.doctorId} (${it.role})" }.ifBlank { "-" }),
          ),
        ),
        PrintSectionView(
          "Consent",
          listOf(
            PrintLineView("Admission consent", if (consent != null || admission.admissionConsentSigned) "Signed" else "Pending"),
            PrintLineView("Signed by", consent?.signedByName ?: admission.admissionConsentByName ?: "-"),
            PrintLineView("Relationship", consent?.relationship ?: "-"),
            PrintLineView("Witness", consent?.witnessName ?: "-"),
            PrintLineView("Signed at", fmt(consent?.signedAt ?: admission.admissionConsentAt)),
          ),
        ),
        PrintSectionView(
          "Attendant passes & estimate",
          listOf(
            PrintLineView("Attendant passes", passes.joinToString(", ") { "${it.passNumber}: ${it.attendantName} (${it.status})" }.ifBlank { "-" }),
            PrintLineView("Estimate number", estimate?.estimateNumber ?: "-"),
            PrintLineView("Estimate total", money(estimate?.total ?: admission.estimatedCost)),
            PrintLineView("Deposits", deposits.joinToString(", ") { "${it.receiptNumber}: ${money(it.amount)} (${it.status})" }.ifBlank { "-" }),
          ),
        ),
      )
    return PrintDocumentView(
      documentType = "admission-form",
      title = "Admission Form",
      hospitalName = hospitalName(admission),
      patientName = patientName(admission),
      mrn = patientMrn(admission),
      admissionId = admissionId,
      generatedAt = Instant.now(),
      sections = sections,
    )
  }

  @Transactional(readOnly = true)
  fun estimatedBill(
    admissionId: UUID,
    hospitalId: UUID?,
  ): PrintDocumentView {
    val admission = findAdmission(admissionId, hospitalId)
    val estimate = admissionEstimateRepository.findFirstByAdmissionIdOrderByCreatedAtDesc(admissionId)
    val packageLink = admissionPackageRepository.findFirstByAdmissionIdAndStatusOrderBySelectedAtDesc(admissionId, "ACTIVE")
    val doctorVisits = doctorVisitChargeRepository.findByAdmissionIdOrderByVisitDateDescBilledAtDesc(admissionId)
    val sections =
      listOf(
        PrintSectionView(
          "Estimate",
          listOf(
            PrintLineView("Estimate number", estimate?.estimateNumber ?: "-"),
            PrintLineView("Patient", patientName(admission) ?: "-"),
            PrintLineView("MRN", patientMrn(admission) ?: "-"),
            PrintLineView("Admission", admissionId.toString()),
            PrintLineView("Package", packageLink?.let { "${it.packageName} (${it.packageCode})" } ?: "-"),
            PrintLineView("Package amount", money(estimate?.packageAmount ?: packageLink?.packagePrice)),
            PrintLineView("Room amount", money(estimate?.roomAmount)),
            PrintLineView("Doctor visits", money(estimate?.doctorAmount)),
            PrintLineView("Other estimated charges", money(estimate?.otherAmount)),
            PrintLineView("Total estimate", money(estimate?.total ?: admission.estimatedCost)),
            PrintLineView("Inclusions", packageLink?.inclusions ?: "-"),
            PrintLineView("Exclusions", packageLink?.exclusions ?: "-"),
            PrintLineView("Doctor visit lines", doctorVisits.joinToString(", ") { "${it.visitDate} ${it.visitType} ${money(it.visitCharge)}" }.ifBlank { "-" }),
            PrintLineView("Notes", estimate?.notes ?: "-"),
          ),
        ),
      )
    return PrintDocumentView(
      documentType = "estimated-bill",
      title = "Estimated Bill",
      hospitalName = hospitalName(admission),
      patientName = patientName(admission),
      mrn = patientMrn(admission),
      admissionId = admissionId,
      generatedAt = Instant.now(),
      sections = sections,
    )
  }

  @Transactional(readOnly = true)
  fun dischargeSummary(
    admissionId: UUID,
    hospitalId: UUID?,
  ): PrintDocumentView {
    val admission = findAdmission(admissionId, hospitalId)
    val summary = dischargeSummaryRepository.findByAdmissionId(admissionId).orElse(null)
    val exception = dischargeExceptionRepository.findByAdmissionId(admissionId)
    val team = treatingTeamRepository.findByAdmissionIdOrderByAddedAtAsc(admissionId)
    val packageLink = admissionPackageRepository.findFirstByAdmissionIdAndStatusOrderBySelectedAtDesc(admissionId, "ACTIVE")
    val sections =
      listOf(
        PrintSectionView(
          "Admission",
          listOf(
            PrintLineView("Patient", patientName(admission) ?: "-"),
            PrintLineView("MRN", patientMrn(admission) ?: "-"),
            PrintLineView("Admission ID", admissionId.toString()),
            PrintLineView("Admitted at", fmt(admission.admittedAt)),
            PrintLineView("Discharged at", fmt(admission.dischargedAt)),
            PrintLineView("Discharge type", admission.dischargeType ?: exception?.dischargeType ?: "-"),
            PrintLineView("Diagnosis", admission.admissionDiagnosis ?: "-"),
            PrintLineView("Treating team", team.joinToString(", ") { "${it.doctorName ?: it.doctorId} (${it.role})" }.ifBlank { "-" }),
            PrintLineView("Package", packageLink?.let { "${it.packageName} (${it.packageCode})" } ?: "-"),
          ),
        ),
        PrintSectionView(
          "Discharge summary",
          listOf(
            PrintLineView("Status", summary?.status ?: "MISSING"),
            PrintLineView("Summary", summary?.summaryText ?: "-"),
            PrintLineView("Follow-up plan", summary?.followUpPlan ?: "-"),
            PrintLineView("Medications at discharge", summary?.medicationsAtDischarge ?: "-"),
            PrintLineView("Instructions", summary?.instructions ?: "-"),
            PrintLineView("ICD codes", summary?.icdCodes ?: "-"),
            PrintLineView("Signed at", fmt(summary?.signedAt)),
            PrintLineView("Submitted at", fmt(summary?.submittedAt)),
          ),
        ),
      ) +
        if (exception != null) {
          listOf(
            PrintSectionView(
              "Exception / death workflow",
              listOf(
                PrintLineView("Risk consent", if (exception.riskConsentSigned) "Signed" else "Not signed"),
                PrintLineView("Risk consent by", exception.riskConsentBy ?: "-"),
                PrintLineView("Risk consent witness", exception.riskConsentWitness ?: "-"),
                PrintLineView("Death summary", exception.deathSummary ?: "-"),
                PrintLineView("Cause of death", exception.causeOfDeath ?: "-"),
                PrintLineView("Death datetime", fmt(exception.deathDatetime)),
                PrintLineView("Brought dead", if (exception.broughtDead) "Yes" else "No"),
                PrintLineView("MLC number", exception.mlcNumber ?: "-"),
                PrintLineView("Body handover to", exception.bodyHandoverTo ?: "-"),
                PrintLineView("Body handover at", fmt(exception.bodyHandoverAt)),
                PrintLineView("Statutory death record", exception.statutoryDeathRecordId?.toString() ?: "-"),
              ),
            ),
          )
        } else {
          emptyList()
        }
    return PrintDocumentView(
      documentType = "discharge-summary",
      title = "Discharge Summary",
      hospitalName = hospitalName(admission),
      patientName = patientName(admission),
      mrn = patientMrn(admission),
      admissionId = admissionId,
      generatedAt = Instant.now(),
      sections = sections,
    )
  }

  @Transactional(readOnly = true)
  fun finalBill(
    admissionId: UUID,
    hospitalId: UUID?,
  ): PrintDocumentView {
    val admission = findAdmission(admissionId, hospitalId)
    val from = admission.admittedAt
    val invoices =
      invoiceRepository
        .findByPatientId(admission.hospitalId, admission.patientId)
        .filter { it.status != "cancelled" && (from == null || !it.issuedAt.isBefore(from)) }
        .sortedBy { it.issuedAt }
    val invoiceLines =
      invoices.flatMap { invoice ->
        invoice.id
          ?.let { invoiceLineRepository.findByInvoiceId(it) }
          .orEmpty()
          .map { invoice to it }
      }
    val payments = invoices.flatMap { invoice -> invoice.id?.let { paymentRepository.findByInvoiceId(it) }.orEmpty() }
    val charges =
      chargeRepository
        .findByPatientIdOrderByPostedAtDesc(admission.hospitalId, admission.patientId)
        .filter { it.status == "posted" && (from == null || !it.postedAt.isBefore(from)) }
    val packet = dischargeClaimPacketRepository.findByAdmissionId(admissionId)
    val deductions = claimDeductionRepository.findByAdmissionIdOrderByRecordedAtDesc(admissionId)
    val reconciliation = finalBillReconciliationRepository.findByAdmissionId(admissionId)
    val deposits = admissionDepositRepository.findByAdmissionIdOrderByReceivedAtDesc(admissionId)
    val links = admissionBillingLinkRepository.findByAdmissionIdOrderByCreatedAtDesc(admissionId)
    val credit = creditPatientRepository.findByHospitalIdAndPatientId(admission.hospitalId, admission.patientId)
    val sections =
      listOf(
        PrintSectionView(
          "Bill header",
          listOf(
            PrintLineView("Patient", patientName(admission) ?: "-"),
            PrintLineView("MRN", patientMrn(admission) ?: "-"),
            PrintLineView("Admission ID", admissionId.toString()),
            PrintLineView("Payer type", admission.payerType),
            PrintLineView("Payer name", admission.payerName ?: "-"),
            PrintLineView("Policy / member", listOfNotNull(admission.policyNumber, admission.memberId).joinToString(" / ").ifBlank { "-" }),
            PrintLineView("Preauth", admission.preauthNumber ?: "-"),
            PrintLineView("Admitted at", fmt(admission.admittedAt)),
            PrintLineView("Discharged at", fmt(admission.dischargedAt)),
          ),
        ),
        PrintSectionView(
          "Invoices & charges",
          listOf(
            PrintLineView(
              "Invoices",
              invoices
                .joinToString(", ") {
                  "${it.invoiceNumber} ${it.invoiceType} ${money(it.totalInr)} paid ${money(it.amountPaidInr)} due ${money(it.amountDueInr)}"
                }.ifBlank { "-" },
            ),
            PrintLineView(
              "Invoice lines",
              invoiceLines
                .joinToString("; ") { (invoice, line) -> "${invoice.invoiceNumber}: ${line.description} x${line.quantity} ${money(line.totalInr)}" }
                .ifBlank { "-" },
            ),
            PrintLineView(
              "Un-invoiced charges",
              charges.joinToString("; ") { "${it.chargeName} x${it.quantity} ${money(it.totalInr)}" }.ifBlank { "-" },
            ),
            PrintLineView(
              "Payments",
              payments.joinToString("; ") { "${it.method} ${money(it.amountInr)} ${it.reference ?: ""}".trim() }.ifBlank { "-" },
            ),
          ),
        ),
        PrintSectionView(
          "Package & deposits",
          listOf(
            PrintLineView(
              "Billing links",
              links
                .joinToString("; ") {
                  val flag =
                    if (it.deviation) {
                      " (deviation)"
                    } else if (it.includedInPackage) {
                      " (included)"
                    } else {
                      ""
                    }
                  "${it.category ?: "-"}: ${it.description ?: "-"} ${money(it.amount)}$flag"
                }.ifBlank { "-" },
            ),
            PrintLineView(
              "Deposits",
              deposits.joinToString("; ") { "${it.receiptNumber} ${money(it.amount)} ${it.method} ${it.status}" }.ifBlank { "-" },
            ),
            PrintLineView("Credit outstanding", credit?.let { "${money(it.outstanding)} of ${money(it.creditLimit)}" } ?: "-"),
          ),
        ),
        PrintSectionView(
          "Claim packet & reconciliation",
          listOf(
            PrintLineView("Packet", packet?.let { "${it.packetNumber} (${it.status})" } ?: "-"),
            PrintLineView(
              "Preauth closure",
              packet?.let { "${it.preauthClosureStatus} ${it.preauthClosureRef ?: ""} ${money(it.preauthClosureAmount)}".trim() } ?: "-",
            ),
            PrintLineView("Gross", money(packet?.grossAmount)),
            PrintLineView("Package amount", money(packet?.packageAmount)),
            PrintLineView("Deductions", money(packet?.deductionAmount)),
            PrintLineView("Short payment", money(packet?.shortPaymentAmount)),
            PrintLineView("Insurer share", money(packet?.insurerShare)),
            PrintLineView("Patient share", money(packet?.patientShare)),
            PrintLineView(
              "Deduction lines",
              deductions.joinToString("; ") { "${it.entryType} ${it.code ?: ""} ${it.reason} ${money(it.amount)} [${it.status}]" }.ifBlank { "-" },
            ),
            PrintLineView("Reconciliation status", reconciliation?.status ?: "-"),
            PrintLineView("Deposit held / applied", "${money(reconciliation?.depositHeld)} / ${money(reconciliation?.depositApplied)}"),
            PrintLineView("Amount paid", money(reconciliation?.amountPaid)),
            PrintLineView("Balance due", money(reconciliation?.balanceDue)),
          ),
        ),
      )
    return PrintDocumentView(
      documentType = "final-bill",
      title = "Final Bill",
      hospitalName = hospitalName(admission),
      patientName = patientName(admission),
      mrn = patientMrn(admission),
      admissionId = admissionId,
      generatedAt = Instant.now(),
      sections = sections,
    )
  }

  @Transactional(readOnly = true)
  fun depositReceipt(
    admissionId: UUID,
    depositId: UUID,
    hospitalId: UUID?,
  ): PrintDocumentView {
    val admission = findAdmission(admissionId, hospitalId)
    val deposit = admissionDepositRepository.findByIdAndAdmissionId(depositId, admissionId) ?: throw IllegalArgumentException("ADMISSION_DEPOSIT_NOT_FOUND")
    val sections =
      listOf(
        PrintSectionView(
          "Deposit receipt",
          listOf(
            PrintLineView("Receipt number", deposit.receiptNumber),
            PrintLineView("Patient", patientName(admission) ?: "-"),
            PrintLineView("MRN", patientMrn(admission) ?: "-"),
            PrintLineView("Admission ID", admissionId.toString()),
            PrintLineView("Amount", money(deposit.amount)),
            PrintLineView("Method", deposit.method),
            PrintLineView("Reference", deposit.reference ?: "-"),
            PrintLineView("Status", deposit.status),
            PrintLineView("Received at", fmt(deposit.receivedAt)),
            PrintLineView("Applied invoice", deposit.appliedInvoiceId?.toString() ?: "-"),
            PrintLineView("Applied at", fmt(deposit.appliedAt)),
            PrintLineView("Notes", deposit.notes ?: "-"),
          ),
        ),
      )
    return PrintDocumentView(
      documentType = "deposit-receipt",
      title = "Deposit Receipt",
      hospitalName = hospitalName(admission),
      patientName = patientName(admission),
      mrn = patientMrn(admission),
      admissionId = admissionId,
      generatedAt = Instant.now(),
      sections = sections,
    )
  }
}
