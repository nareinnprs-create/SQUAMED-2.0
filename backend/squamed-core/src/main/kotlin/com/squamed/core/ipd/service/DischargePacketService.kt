package com.squamed.core.ipd.service

import com.squamed.core.billing.repository.ChargeRepository
import com.squamed.core.encounter.repository.PrescriptionRepository
import com.squamed.core.ipd.api.DischargeChecklistView
import com.squamed.core.ipd.repository.AdmissionRepository
import com.squamed.core.ipd.repository.DischargeChecklistRepository
import com.squamed.core.patient.service.PatientTimelineService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

data class BillDraftLine(
  val description: String,
  val quantity: Int,
  val amount: BigDecimal,
)

data class OpenInvoiceLine(
  val invoiceId: UUID? = null,
  val invoiceNumber: String,
  val total: BigDecimal,
  val due: BigDecimal,
)

data class DischargePacketView(
  val admissionId: UUID,
  val summaryDraft: String,
  val checklist: DischargeChecklistView,
  val billDraft: List<BillDraftLine>,
  val openInvoices: List<OpenInvoiceLine>,
  val billTotal: BigDecimal,
  val openItems: List<String>,
  val readyToDischarge: Boolean,
)

/**
 * H1.14 discharge copilot MVP: assemble what the discharge desk needs in one read - a summary draft
 * built from the admission's own timeline and medication list, the open checklist items, and the bill
 * draft from posted charges. Read-only: nothing is written until a human signs.
 */
@Service
class DischargePacketService(
  private val admissionRepository: AdmissionRepository,
  private val checklistRepository: DischargeChecklistRepository,
  private val chargeRepository: ChargeRepository,
  private val invoiceRepository: com.squamed.core.billing.repository.InvoiceRepository,
  private val prescriptionRepository: PrescriptionRepository,
  private val timelineService: PatientTimelineService,
) {
  private val stamp = DateTimeFormatter.ofPattern("dd MMM HH:mm").withZone(ZoneId.of("Asia/Kolkata"))

  @Transactional(readOnly = true)
  fun packet(
    admissionId: UUID,
    hospitalId: UUID?,
  ): DischargePacketView {
    val admission =
      admissionRepository.findById(admissionId).orElseThrow {
        IllegalArgumentException("ADMISSION_NOT_FOUND")
      }
    if (hospitalId != null && admission.hospitalId != hospitalId) throw IllegalArgumentException("TENANT_FORBIDDEN")
    val admittedAt = admission.admittedAt
    val checklist =
      checklistRepository.findByAdmissionId(admissionId).map { DischargeChecklistView.from(it) }.orElseGet {
        DischargeChecklistView(admissionId, false, null, false, null, null)
      }

    val charges =
      chargeRepository.findByPatientIdOrderByPostedAtDesc(admission.hospitalId, admission.patientId).filter {
        it.status == "posted" && (admittedAt == null || !it.postedAt.isBefore(admittedAt))
      }
    val billDraft = charges.map { BillDraftLine(it.chargeName, it.quantity, it.totalInr) }
    // An interim bill has already consumed its charges into an invoice, so the desk needs the dues too.
    val openInvoices =
      invoiceRepository.findByPatientId(admission.hospitalId, admission.patientId).filter {
        it.status == "unpaid" || it.status == "partial"
      }
    val chargeTotal = charges.fold(BigDecimal.ZERO) { sum, charge -> sum.add(charge.totalInr) }
    val invoiceDue = openInvoices.fold(BigDecimal.ZERO) { sum, invoice -> sum.add(invoice.amountDueInr) }
    val billTotal = chargeTotal.add(invoiceDue)

    val meds =
      prescriptionRepository.findByPatientId(admission.patientId).filter { prescription ->
        admittedAt == null || prescription.createdAt?.isBefore(admittedAt) != true
      }
    val course =
      timelineService.timeline(admission.patientId, admission.hospitalId).filter { entry ->
        admittedAt == null || !entry.at.isBefore(admittedAt)
      }

    val openItems =
      buildList {
        if (!checklist.pharmacyReturnDone) add("pharmacy_return")
        if (!checklist.finalBillVerified) add("final_bill")
        if (admission.payerType != "cash" && admission.payerType != "credit") {
          if (!checklist.preauthClosureDone) add("preauth_closure")
          if (!checklist.summarySubmitted) add("summary_submitted")
          if (!checklist.claimPacketAssembled) add("claim_packet")
          if (!checklist.shareSplitDone) add("share_split")
          if (!checklist.finalBillReconciled) add("final_bill_reconciled")
        } else if (admission.payerType == "credit") {
          if (!checklist.summarySubmitted) add("summary_submitted")
          if (!checklist.finalBillReconciled) add("final_bill_reconciled")
        }
      }

    val draft =
      buildString {
        appendLine("DISCHARGE SUMMARY (DRAFT — clinician to review and sign)")
        appendLine("Admission: ${admission.id} · ${admission.admissionType} · source ${admission.source}")
        admittedAt?.let { appendLine("Admitted: ${stamp.format(it)} IST") }
        appendLine("Diagnosis: ${admission.admissionDiagnosis ?: "(not recorded)"}")
        admission.attendingDoctorId?.let { appendLine("Attending doctor: $it") }
        appendLine()
        appendLine("Course:")
        course.forEach { appendLine("- ${stamp.format(it.at)} ${it.flow}: ${it.title}${it.detail?.let { d -> " — $d" } ?: ""}") }
        appendLine()
        appendLine("Medications on discharge:")
        if (meds.isEmpty()) {
          appendLine("- (none recorded)")
        } else {
          meds.forEach { m ->
            appendLine("- ${m.drugName} ${m.dose ?: ""} ${m.frequencyCode ?: m.frequency ?: ""} ${m.route ?: ""}".trim())
          }
        }
        appendLine()
        appendLine("Open items: ${if (openItems.isEmpty()) "none" else openItems.joinToString(", ")}")
        appendLine("Follow-up: (clinician to complete)")
      }

    return DischargePacketView(
      admissionId = admissionId,
      summaryDraft = draft,
      checklist = checklist,
      billDraft = billDraft,
      openInvoices = openInvoices.map { OpenInvoiceLine(it.id, it.invoiceNumber, it.totalInr, it.amountDueInr) },
      billTotal = billTotal,
      openItems = openItems,
      readyToDischarge = openItems.isEmpty(),
    )
  }
}
