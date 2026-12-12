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

data class DischargePacketView(
  val admissionId: UUID,
  val summaryDraft: String,
  val checklist: DischargeChecklistView,
  val billDraft: List<BillDraftLine>,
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
    val billDraft = charges.map { BillDraftLine(it.chargeName, it.quantity, it.totalQar) }
    val billTotal = charges.fold(BigDecimal.ZERO) { sum, charge -> sum.add(charge.totalQar) }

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
      billTotal = billTotal,
      openItems = openItems,
      readyToDischarge = openItems.isEmpty(),
    )
  }
}
