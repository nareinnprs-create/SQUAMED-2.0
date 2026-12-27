package com.squamed.core.opdflow.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.opdflow.api.FollowupDto
import com.squamed.core.opdflow.api.FollowupRequest
import com.squamed.core.opdflow.api.FollowupStatusRequest
import com.squamed.core.opdflow.api.NoteDto
import com.squamed.core.opdflow.api.NoteRequest
import com.squamed.core.opdflow.api.NoteStatusRequest
import com.squamed.core.opdflow.api.OrderDto
import com.squamed.core.opdflow.api.OrderRequest
import com.squamed.core.opdflow.api.OrderStatusRequest
import com.squamed.core.opdflow.api.PrescriptionDto
import com.squamed.core.opdflow.api.PrescriptionRequest
import com.squamed.core.opdflow.api.PrescriptionStatusRequest
import com.squamed.core.opdflow.api.ResultDto
import com.squamed.core.opdflow.api.ResultRequest
import com.squamed.core.opdflow.api.ResultStatusRequest
import com.squamed.core.opdflow.api.VisitDto
import com.squamed.core.opdflow.api.VisitRequest
import com.squamed.core.opdflow.api.VisitStatusRequest
import com.squamed.core.opdflow.domain.OpdFollowup
import com.squamed.core.opdflow.domain.OpdNote
import com.squamed.core.opdflow.domain.OpdOrder
import com.squamed.core.opdflow.domain.OpdPrescription
import com.squamed.core.opdflow.domain.OpdResultLink
import com.squamed.core.opdflow.domain.OpdVisit
import com.squamed.core.opdflow.repository.OpdFollowupRepository
import com.squamed.core.opdflow.repository.OpdNoteRepository
import com.squamed.core.opdflow.repository.OpdOrderRepository
import com.squamed.core.opdflow.repository.OpdPrescriptionRepository
import com.squamed.core.opdflow.repository.OpdResultLinkRepository
import com.squamed.core.opdflow.repository.OpdVisitRepository
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class OpdFlowService(
  private val visitRepository: OpdVisitRepository,
  private val noteRepository: OpdNoteRepository,
  private val orderRepository: OpdOrderRepository,
  private val resultRepository: OpdResultLinkRepository,
  private val prescriptionRepository: OpdPrescriptionRepository,
  private val followupRepository: OpdFollowupRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val VISIT_STATUSES = setOf("WAITING", "IN_CONSULT", "COMPLETED", "CANCELLED")
    val NOTE_STATUSES = setOf("DRAFT", "SIGNED")
    val ORDER_TYPES = setOf("LAB", "RADIOLOGY", "DRUG", "PROCEDURE", "REFERRAL")
    val ORDER_STATUSES = setOf("ORDERED", "ACKNOWLEDGED", "COMPLETED", "CANCELLED")
    val RESULT_STATUSES = setOf("PENDING", "REVIEWED", "ESCALATED")
    val PRESCRIPTION_STATUSES = setOf("ISSUED", "DISPENSED", "CANCELLED")
    val FOLLOWUP_STATUSES = setOf("PLANNED", "COMPLETED", "MISSED")
    private val LANGUAGE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")
  }

  // --- Visits --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun visits(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    date: LocalDate?,
  ): List<VisitDto> {
    val st = normalize(status)
    if (st != null) require(st in VISIT_STATUSES) { "OPDFLOW_VISIT_STATUS_INVALID" }
    return visitRepository
      .findByHospitalIdOrderByVisitDateDescCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { date == null || it.visitDate == date }
      .map { VisitDto.from(it) }
  }

  @Transactional
  fun createVisit(
    hospitalId: UUID,
    req: VisitRequest,
  ): VisitDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("OPDFLOW_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val visitDate = req.visitDate ?: LocalDate.now()
    val status = normalize(req.status) ?: "WAITING"
    require(status in VISIT_STATUSES) { "OPDFLOW_VISIT_STATUS_INVALID" }
    val now = Instant.now()
    val saved =
      visitRepository.save(
        OpdVisit(
          hospitalId = hospitalId,
          patientId = patientId,
          doctorId = req.doctorId,
          visitDate = visitDate,
          tokenNo =
            req.tokenNo
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
          chiefComplaint = req.chiefComplaint?.trim()?.ifEmpty { null },
          status = status,
          startedAt = if (status == "IN_CONSULT" || status == "COMPLETED") now else null,
          completedAt = if (status == "COMPLETED") now else null,
        ),
      )
    return VisitDto.from(saved)
  }

  @Transactional
  fun updateVisitStatus(
    id: UUID,
    hospitalId: UUID,
    req: VisitStatusRequest,
  ): VisitDto {
    val status = normalize(req.status) ?: ""
    require(status in VISIT_STATUSES) { "OPDFLOW_VISIT_STATUS_INVALID" }
    val visit =
      visitRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OPDFLOW_VISIT_NOT_FOUND")
    val now = Instant.now()
    visit.status = status
    when (status) {
      "IN_CONSULT" -> {
        if (visit.startedAt == null) visit.startedAt = now
      }

      "COMPLETED" -> {
        if (visit.startedAt == null) visit.startedAt = now
        visit.completedAt = now
      }
    }
    return VisitDto.from(visitRepository.save(visit))
  }

  // --- Notes ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun notes(
    hospitalId: UUID,
    patientId: UUID?,
    visitId: UUID?,
    status: String?,
  ): List<NoteDto> {
    val st = normalize(status)
    if (st != null) require(st in NOTE_STATUSES) { "OPDFLOW_NOTE_STATUS_INVALID" }
    return noteRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { visitId == null || it.visitId == visitId }
      .filter { st == null || it.status == st }
      .map { NoteDto.from(it) }
  }

  @Transactional
  fun createNote(
    hospitalId: UUID,
    req: NoteRequest,
  ): NoteDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val language = normalizeLanguage(req.languageCode)
    val status = normalize(req.status) ?: "DRAFT"
    require(status in NOTE_STATUSES) { "OPDFLOW_NOTE_STATUS_INVALID" }
    require(status != "SIGNED") { "OPDFLOW_NOTE_SIGNATURE_REQUIRED" }
    val saved =
      noteRepository.save(
        OpdNote(
          hospitalId = hospitalId,
          visitId = req.visitId,
          patientId = req.patientId,
          subjective = req.subjective?.trim()?.ifEmpty { null },
          objective = req.objective?.trim()?.ifEmpty { null },
          assessment = req.assessment?.trim()?.ifEmpty { null },
          plan = req.plan?.trim()?.ifEmpty { null },
          languageCode = language,
          status = status,
        ),
      )
    return NoteDto.from(saved)
  }

  @Transactional
  fun updateNoteStatus(
    id: UUID,
    hospitalId: UUID,
    req: NoteStatusRequest,
  ): NoteDto {
    val status = normalize(req.status) ?: ""
    require(status in NOTE_STATUSES) { "OPDFLOW_NOTE_STATUS_INVALID" }
    val note =
      noteRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OPDFLOW_NOTE_NOT_FOUND")
    if (status == "SIGNED") {
      val signedBy = req.signedBy ?: throw IllegalArgumentException("OPDFLOW_NOTE_SIGNATURE_REQUIRED")
      val wasSigned = note.status == "SIGNED"
      note.status = "SIGNED"
      note.signedBy = signedBy
      if (note.signedAt == null) note.signedAt = Instant.now()
      val saved = noteRepository.save(note)
      if (!wasSigned) publishNoteSigned(saved)
      return NoteDto.from(saved)
    }
    note.status = "DRAFT"
    note.signedBy = null
    note.signedAt = null
    return NoteDto.from(noteRepository.save(note))
  }

  // --- Orders --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun orders(
    hospitalId: UUID,
    patientId: UUID?,
    visitId: UUID?,
    status: String?,
    orderType: String?,
  ): List<OrderDto> {
    val st = normalize(status)
    if (st != null) require(st in ORDER_STATUSES) { "OPDFLOW_ORDER_STATUS_INVALID" }
    val type = normalize(orderType)
    if (type != null) require(type in ORDER_TYPES) { "OPDFLOW_ORDER_TYPE_INVALID" }
    return orderRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { visitId == null || it.visitId == visitId }
      .filter { st == null || it.status == st }
      .filter { type == null || it.orderType == type }
      .map { OrderDto.from(it) }
  }

  @Transactional
  fun createOrder(
    hospitalId: UUID,
    req: OrderRequest,
  ): OrderDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val type = normalize(req.orderType) ?: ""
    require(type in ORDER_TYPES) { "OPDFLOW_ORDER_TYPE_INVALID" }
    val itemName = req.itemName?.trim().orEmpty()
    require(itemName.isNotEmpty() && itemName.length <= 200) { "OPDFLOW_ORDER_ITEM_INVALID" }
    val status = normalize(req.status) ?: "ORDERED"
    require(status in ORDER_STATUSES) { "OPDFLOW_ORDER_STATUS_INVALID" }
    val saved =
      orderRepository.save(
        OpdOrder(
          hospitalId = hospitalId,
          visitId = req.visitId,
          patientId = req.patientId,
          orderType = type,
          itemName = itemName,
          details = req.details?.trim()?.ifEmpty { null },
          status = status,
          orderedAt = Instant.now(),
        ),
      )
    return OrderDto.from(saved)
  }

  @Transactional
  fun updateOrderStatus(
    id: UUID,
    hospitalId: UUID,
    req: OrderStatusRequest,
  ): OrderDto {
    val status = normalize(req.status) ?: ""
    require(status in ORDER_STATUSES) { "OPDFLOW_ORDER_STATUS_INVALID" }
    val order =
      orderRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OPDFLOW_ORDER_NOT_FOUND")
    order.status = status
    return OrderDto.from(orderRepository.save(order))
  }

  // --- Results -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun results(
    hospitalId: UUID,
    visitId: UUID?,
    orderId: UUID?,
    status: String?,
  ): List<ResultDto> {
    val st = normalize(status)
    if (st != null) require(st in RESULT_STATUSES) { "OPDFLOW_RESULT_STATUS_INVALID" }
    return resultRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { visitId == null || it.visitId == visitId }
      .filter { orderId == null || it.orderId == orderId }
      .filter { st == null || it.status == st }
      .map { ResultDto.from(it) }
  }

  @Transactional
  fun createResult(
    hospitalId: UUID,
    req: ResultRequest,
  ): ResultDto {
    val status = normalize(req.status) ?: "PENDING"
    require(status in RESULT_STATUSES) { "OPDFLOW_RESULT_STATUS_INVALID" }
    val now = Instant.now()
    val saved =
      resultRepository.save(
        OpdResultLink(
          hospitalId = hospitalId,
          visitId = req.visitId,
          orderId = req.orderId,
          resultSummary = req.resultSummary?.trim()?.ifEmpty { null },
          status = status,
          reviewedBy = if (status == "PENDING") null else req.reviewedBy,
          reviewedAt = if (status == "PENDING") null else now,
        ),
      )
    if (status == "ESCALATED") publishResultEscalated(saved)
    return ResultDto.from(saved)
  }

  @Transactional
  fun updateResultStatus(
    id: UUID,
    hospitalId: UUID,
    req: ResultStatusRequest,
  ): ResultDto {
    val status = normalize(req.status) ?: ""
    require(status in RESULT_STATUSES) { "OPDFLOW_RESULT_STATUS_INVALID" }
    val result =
      resultRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OPDFLOW_RESULT_NOT_FOUND")
    val wasEscalated = result.status == "ESCALATED"
    result.status = status
    if (status == "PENDING") {
      result.reviewedBy = null
      result.reviewedAt = null
    } else {
      req.reviewedBy?.let { result.reviewedBy = it }
      if (result.reviewedAt == null) result.reviewedAt = Instant.now()
    }
    req.resultSummary?.let { result.resultSummary = it.trim().ifEmpty { null } }
    val saved = resultRepository.save(result)
    if (status == "ESCALATED" && !wasEscalated) publishResultEscalated(saved)
    return ResultDto.from(saved)
  }

  // --- Prescriptions -------------------------------------------------------
  @Transactional(readOnly = true)
  fun prescriptions(
    hospitalId: UUID,
    patientId: UUID?,
    visitId: UUID?,
    status: String?,
  ): List<PrescriptionDto> {
    val st = normalize(status)
    if (st != null) require(st in PRESCRIPTION_STATUSES) { "OPDFLOW_PRESCRIPTION_STATUS_INVALID" }
    return prescriptionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { visitId == null || it.visitId == visitId }
      .filter { st == null || it.status == st }
      .map { PrescriptionDto.from(it) }
  }

  @Transactional
  fun createPrescription(
    hospitalId: UUID,
    req: PrescriptionRequest,
  ): PrescriptionDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val drugName = req.drugName?.trim().orEmpty()
    require(drugName.isNotEmpty() && drugName.length <= 200) { "OPDFLOW_PRESCRIPTION_DRUG_INVALID" }
    req.durationDays?.let { require(it > 0) { "OPDFLOW_PRESCRIPTION_DURATION_INVALID" } }
    val language = normalizeLanguage(req.languageCode)
    val status = normalize(req.status) ?: "ISSUED"
    require(status in PRESCRIPTION_STATUSES) { "OPDFLOW_PRESCRIPTION_STATUS_INVALID" }
    val saved =
      prescriptionRepository.save(
        OpdPrescription(
          hospitalId = hospitalId,
          visitId = req.visitId,
          patientId = req.patientId,
          drugName = drugName,
          dose =
            req.dose
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          frequency =
            req.frequency
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          durationDays = req.durationDays,
          languageCode = language,
          status = status,
          issuedAt = Instant.now(),
        ),
      )
    if (status == "ISSUED") publishPrescriptionIssued(saved)
    return PrescriptionDto.from(saved)
  }

  @Transactional
  fun updatePrescriptionStatus(
    id: UUID,
    hospitalId: UUID,
    req: PrescriptionStatusRequest,
  ): PrescriptionDto {
    val status = normalize(req.status) ?: ""
    require(status in PRESCRIPTION_STATUSES) { "OPDFLOW_PRESCRIPTION_STATUS_INVALID" }
    val prescription =
      prescriptionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OPDFLOW_PRESCRIPTION_NOT_FOUND")
    val wasIssued = prescription.status == "ISSUED"
    prescription.status = status
    val saved = prescriptionRepository.save(prescription)
    if (status == "ISSUED" && !wasIssued) publishPrescriptionIssued(saved)
    return PrescriptionDto.from(saved)
  }

  // --- Follow-ups ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun followups(
    hospitalId: UUID,
    patientId: UUID?,
    visitId: UUID?,
    status: String?,
  ): List<FollowupDto> {
    val st = normalize(status)
    if (st != null) require(st in FOLLOWUP_STATUSES) { "OPDFLOW_FOLLOWUP_STATUS_INVALID" }
    return followupRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { visitId == null || it.visitId == visitId }
      .filter { st == null || it.status == st }
      .map { FollowupDto.from(it) }
  }

  @Transactional
  fun createFollowup(
    hospitalId: UUID,
    req: FollowupRequest,
  ): FollowupDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val status = normalize(req.status) ?: "PLANNED"
    require(status in FOLLOWUP_STATUSES) { "OPDFLOW_FOLLOWUP_STATUS_INVALID" }
    val saved =
      followupRepository.save(
        OpdFollowup(
          hospitalId = hospitalId,
          visitId = req.visitId,
          patientId = req.patientId,
          followUpDate = req.followUpDate,
          instructions = req.instructions?.trim()?.ifEmpty { null },
          status = status,
        ),
      )
    return FollowupDto.from(saved)
  }

  @Transactional
  fun updateFollowupStatus(
    id: UUID,
    hospitalId: UUID,
    req: FollowupStatusRequest,
  ): FollowupDto {
    val status = normalize(req.status) ?: ""
    require(status in FOLLOWUP_STATUSES) { "OPDFLOW_FOLLOWUP_STATUS_INVALID" }
    val followup =
      followupRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OPDFLOW_FOLLOWUP_NOT_FOUND")
    followup.status = status
    return FollowupDto.from(followupRepository.save(followup))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val today = LocalDate.now()
    val visits = visitRepository.findByHospitalIdOrderByVisitDateDescCreatedAtDesc(hospitalId)
    val notes = noteRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val orders = orderRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val results = resultRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val prescriptions = prescriptionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val followups = followupRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "todayVisits" to visits.count { it.visitDate == today && it.status != "CANCELLED" },
      "waitingVisits" to visits.count { it.status == "WAITING" },
      "inConsultVisits" to visits.count { it.status == "IN_CONSULT" },
      "completedVisits" to visits.count { it.status == "COMPLETED" },
      "draftNotes" to notes.count { it.status == "DRAFT" },
      "signedNotes" to notes.count { it.status == "SIGNED" },
      "openOrders" to orders.count { it.status == "ORDERED" || it.status == "ACKNOWLEDGED" },
      "pendingResults" to results.count { it.status == "PENDING" },
      "escalatedResults" to results.count { it.status == "ESCALATED" },
      "issuedPrescriptions" to prescriptions.count { it.status == "ISSUED" },
      "plannedFollowups" to followups.count { it.status == "PLANNED" },
    )
  }

  // --- Events --------------------------------------------------------------
  private fun publishNoteSigned(note: OpdNote) {
    publish(
      eventType = "opdflow.note_signed",
      entityType = "opd_note",
      entityId = note.id,
      hospitalId = note.hospitalId,
      payload =
        mapOf(
          "noteId" to note.id,
          "visitId" to note.visitId,
          "patientId" to note.patientId,
          "signedBy" to note.signedBy,
          "signedAt" to note.signedAt,
        ),
    )
  }

  private fun publishPrescriptionIssued(prescription: OpdPrescription) {
    publish(
      eventType = "opdflow.prescription_issued",
      entityType = "opd_prescription",
      entityId = prescription.id,
      hospitalId = prescription.hospitalId,
      payload =
        mapOf(
          "prescriptionId" to prescription.id,
          "visitId" to prescription.visitId,
          "patientId" to prescription.patientId,
          "drugName" to prescription.drugName,
          "languageCode" to prescription.languageCode,
        ),
    )
  }

  private fun publishResultEscalated(result: OpdResultLink) {
    publish(
      eventType = "opdflow.result_escalated",
      entityType = "opd_result_link",
      entityId = result.id,
      hospitalId = result.hospitalId,
      payload =
        mapOf(
          "resultId" to result.id,
          "visitId" to result.visitId,
          "orderId" to result.orderId,
          "status" to result.status,
        ),
    )
  }

  private fun publish(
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
        source = "opdflow",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalize(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  private fun normalizeLanguage(value: String?): String {
    val language = value?.trim()?.lowercase()?.ifEmpty { null } ?: "en"
    require(LANGUAGE_PATTERN.matches(language)) { "OPDFLOW_LANGUAGE_INVALID" }
    return language
  }

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("OPDFLOW_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "OPDFLOW_PATIENT_NOT_FOUND" }
    return patient
  }
}
