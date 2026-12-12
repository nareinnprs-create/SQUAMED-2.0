package com.squamed.core.patient.service

import com.squamed.core.emergency.repository.EmergencyRegistrationRepository
import com.squamed.core.encounter.repository.EncounterRepository
import com.squamed.core.encounter.repository.PrescriptionRepository
import com.squamed.core.ipd.repository.AdmissionRepository
import com.squamed.core.laboratory.repository.LabOrderRepository
import com.squamed.core.radiology.repository.RadOrderRepository
import com.squamed.core.receptionqueue.repository.QueueEntryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

/**
 * One patient, every flow, one ordered list. This is the "unified" surface: a registration, an ED
 * arrival, a consultation, an admission, a lab order and a token all read as one timeline instead of
 * six modules. Read-only and tenant-scoped by the caller's hospital.
 */
data class TimelineEntry(
  val at: Instant,
  val flow: String,
  val type: String,
  val title: String,
  val detail: String? = null,
  val refId: UUID? = null,
  val status: String? = null,
)

@Service
class PatientTimelineService(
  private val encounterRepository: EncounterRepository,
  private val emergencyRepository: EmergencyRegistrationRepository,
  private val admissionRepository: AdmissionRepository,
  private val labOrderRepository: LabOrderRepository,
  private val radOrderRepository: RadOrderRepository,
  private val prescriptionRepository: PrescriptionRepository,
  private val queueEntryRepository: QueueEntryRepository,
) {
  @Transactional(readOnly = true)
  fun timeline(
    patientId: UUID,
    hospitalId: UUID?,
  ): List<TimelineEntry> {
    val entries = mutableListOf<TimelineEntry>()

    encounterRepository.findByPatientId(patientId).forEach { encounter ->
      val started = encounter.startedAt
      if (started != null) {
        entries +=
          TimelineEntry(
            at = started,
            flow = "OPD",
            type = "encounter.started",
            title = "Consultation started",
            detail = encounter.chiefComplaint,
            refId = encounter.id,
            status = encounter.status,
          )
      }
      val ended = encounter.endedAt
      if (ended != null) {
        entries +=
          TimelineEntry(
            at = ended,
            flow = "OPD",
            type = "encounter.completed",
            title = "Consultation completed",
            refId = encounter.id,
            status = encounter.status,
          )
      }
    }

    emergencyRepository.findByPatientId(hospitalId, patientId).forEach { registration ->
      entries +=
        TimelineEntry(
          at = registration.arrivalAt,
          flow = "ED",
          type = "emergency.registered",
          title = "Emergency arrival (${registration.arrivalMode})",
          detail = registration.presentingComplaint,
          refId = registration.id,
          status = registration.status,
        )
      registration.triageEsi?.let { esi ->
        entries +=
          TimelineEntry(
            at = registration.updatedAt ?: registration.arrivalAt,
            flow = "ED",
            type = "emergency.triaged",
            title = "Triaged ESI $esi",
            refId = registration.id,
            status = registration.status,
          )
      }
    }

    admissionRepository.findByPatientId(patientId, hospitalId).forEach { admission ->
      admission.admittedAt?.let {
        entries +=
          TimelineEntry(
            at = it,
            flow = "IPD",
            type = "admission.admitted",
            title = "Admitted (${admission.admissionType})",
            detail = admission.admissionDiagnosis,
            refId = admission.id,
            status = admission.status,
          )
      }
      admission.dischargedAt?.let {
        entries +=
          TimelineEntry(
            at = it,
            flow = "IPD",
            type = "admission.discharged",
            title = "Discharged",
            refId = admission.id,
            status = admission.status,
          )
      }
    }

    labOrderRepository.findByPatientIdOrderByOrderedAtDesc(patientId).forEach { order ->
      order.orderedAt?.let {
        entries +=
          TimelineEntry(
            at = it,
            flow = "LAB",
            type = "lab.ordered",
            title = "Lab order ${order.orderNumber}",
            refId = order.id,
            status = order.status,
          )
      }
      order.startedAt?.let {
        entries +=
          TimelineEntry(
            at = it,
            flow = "LAB",
            type = "lab.processing",
            title = "Lab processing ${order.orderNumber}",
            refId = order.id,
            status = order.status,
          )
      }
    }

    radOrderRepository.findByPatientId(patientId).forEach { order ->
      entries +=
        TimelineEntry(
          at = order.orderedAt,
          flow = "RADIOLOGY",
          type = "radiology.ordered",
          title = "Imaging order",
          refId = order.id,
          status = order.status,
        )
    }

    prescriptionRepository.findByPatientId(patientId).forEach { prescription ->
      entries +=
        TimelineEntry(
          at = prescription.createdAt ?: Instant.now(),
          flow = "PHARMACY",
          type = "prescription.created",
          title = "Prescribed ${prescription.drugName}",
          detail = prescription.dose,
          refId = prescription.id,
          status = prescription.status,
        )
    }

    queueEntryRepository.findByPatientId(patientId).forEach { entry ->
      entries +=
        TimelineEntry(
          at = entry.createdAt ?: Instant.now(),
          flow = "OPD",
          type = "queue.token",
          title = "Token ${entry.tokenNumber} (${entry.queueType})",
          refId = entry.id,
          status = entry.status,
        )
    }

    return entries.sortedByDescending { it.at }
  }
}
