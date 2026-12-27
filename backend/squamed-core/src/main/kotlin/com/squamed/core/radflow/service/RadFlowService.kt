package com.squamed.core.radflow.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.radflow.api.RadFlowAcquisitionDto
import com.squamed.core.radflow.api.RadFlowAcquisitionRequest
import com.squamed.core.radflow.api.RadFlowAcquisitionStatusRequest
import com.squamed.core.radflow.api.RadFlowDicomLinkDto
import com.squamed.core.radflow.api.RadFlowDicomLinkRequest
import com.squamed.core.radflow.api.RadFlowDicomLinkStatusRequest
import com.squamed.core.radflow.api.RadFlowReadingSessionDto
import com.squamed.core.radflow.api.RadFlowReadingSessionRequest
import com.squamed.core.radflow.api.RadFlowReadingSessionStatusRequest
import com.squamed.core.radflow.api.RadFlowReportDto
import com.squamed.core.radflow.api.RadFlowReportRequest
import com.squamed.core.radflow.api.RadFlowReportStatusRequest
import com.squamed.core.radflow.api.RadFlowTeleradDto
import com.squamed.core.radflow.api.RadFlowTeleradRequest
import com.squamed.core.radflow.api.RadFlowTeleradStatusRequest
import com.squamed.core.radflow.api.RadFlowWorklistDto
import com.squamed.core.radflow.api.RadFlowWorklistRequest
import com.squamed.core.radflow.api.RadFlowWorklistStatusRequest
import com.squamed.core.radflow.domain.RadFlowAcquisition
import com.squamed.core.radflow.domain.RadFlowDicomLink
import com.squamed.core.radflow.domain.RadFlowReadingSession
import com.squamed.core.radflow.domain.RadFlowReportDraft
import com.squamed.core.radflow.domain.RadFlowTeleradHandoff
import com.squamed.core.radflow.domain.RadFlowWorklistEntry
import com.squamed.core.radflow.repository.RadFlowAcquisitionRepository
import com.squamed.core.radflow.repository.RadFlowDicomLinkRepository
import com.squamed.core.radflow.repository.RadFlowReadingSessionRepository
import com.squamed.core.radflow.repository.RadFlowReportDraftRepository
import com.squamed.core.radflow.repository.RadFlowTeleradHandoffRepository
import com.squamed.core.radflow.repository.RadFlowWorklistRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class RadFlowService(
  private val worklistRepository: RadFlowWorklistRepository,
  private val acquisitionRepository: RadFlowAcquisitionRepository,
  private val readingSessionRepository: RadFlowReadingSessionRepository,
  private val reportRepository: RadFlowReportDraftRepository,
  private val dicomLinkRepository: RadFlowDicomLinkRepository,
  private val teleradRepository: RadFlowTeleradHandoffRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val WORKLIST_STATUSES = setOf("SCHEDULED", "ACQUIRED", "READING", "REPORTED", "CANCELLED")
    val PRIORITIES = setOf("ROUTINE", "URGENT", "STAT")
    val ACQUISITION_STATUSES = setOf("PENDING", "COMPLETED", "FAILED")
    val READING_STATUSES = setOf("IN_PROGRESS", "COMPLETED")
    val REPORT_STATUSES = setOf("DRAFT", "SIGNED", "AMENDED")
    val DICOM_STATUSES = setOf("LINKED", "UNLINKED")
    val TELERAD_STATUSES = setOf("SENT", "REPORTED", "ESCALATED")
  }

  // --- Worklist ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun worklist(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
    modality: String?,
  ): List<RadFlowWorklistDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in WORKLIST_STATUSES) { "RADFLOW_WORKLIST_STATUS_INVALID" }
    val mod = modality?.trim()?.uppercase()?.ifEmpty { null }
    return worklistRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { mod == null || it.modality == mod }
      .map { RadFlowWorklistDto.from(it) }
  }

  @Transactional
  fun createWorklist(
    hospitalId: UUID,
    req: RadFlowWorklistRequest,
  ): RadFlowWorklistDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("RADFLOW_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val modality =
      req.modality
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(modality.isNotEmpty() && modality.length <= 20) { "RADFLOW_MODALITY_INVALID" }
    val studyType = req.studyType?.trim().orEmpty()
    require(studyType.isNotEmpty() && studyType.length <= 120) { "RADFLOW_STUDY_TYPE_INVALID" }
    val priority =
      req.priority
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ROUTINE"
    require(priority in PRIORITIES) { "RADFLOW_PRIORITY_INVALID" }
    val accessionNo = req.accessionNo?.trim().orEmpty()
    require(accessionNo.isNotEmpty() && accessionNo.length <= 60) { "RADFLOW_ACCESSION_INVALID" }
    val saved =
      worklistRepository.save(
        RadFlowWorklistEntry(
          hospitalId = hospitalId,
          patientId = patientId,
          modality = modality,
          studyType = studyType,
          priority = priority,
          accessionNo = accessionNo,
          status = "SCHEDULED",
          scheduledAt = req.scheduledAt,
        ),
      )
    return RadFlowWorklistDto.from(saved)
  }

  @Transactional
  fun updateWorklistStatus(
    id: UUID,
    hospitalId: UUID,
    req: RadFlowWorklistStatusRequest,
  ): RadFlowWorklistDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in WORKLIST_STATUSES) { "RADFLOW_WORKLIST_STATUS_INVALID" }
    val entry =
      worklistRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RADFLOW_WORKLIST_NOT_FOUND")
    entry.status = status
    return RadFlowWorklistDto.from(worklistRepository.save(entry))
  }

  // --- Acquisitions --------------------------------------------------------
  @Transactional(readOnly = true)
  fun acquisitions(
    hospitalId: UUID,
    status: String?,
    worklistId: UUID?,
  ): List<RadFlowAcquisitionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ACQUISITION_STATUSES) { "RADFLOW_ACQUISITION_STATUS_INVALID" }
    return acquisitionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { worklistId == null || it.worklistId == worklistId }
      .map { RadFlowAcquisitionDto.from(it) }
  }

  @Transactional
  fun createAcquisition(
    hospitalId: UUID,
    req: RadFlowAcquisitionRequest,
  ): RadFlowAcquisitionDto {
    val worklist = req.worklistId?.let { findWorklist(hospitalId, it) }
    val patientId = req.patientId ?: worklist?.patientId
    if (req.patientId != null) findPatient(hospitalId, req.patientId)
    val imageCount = req.imageCount ?: 0
    require(imageCount >= 0) { "RADFLOW_IMAGE_COUNT_INVALID" }
    val saved =
      acquisitionRepository.save(
        RadFlowAcquisition(
          hospitalId = hospitalId,
          worklistId = worklist?.id,
          patientId = patientId,
          studyUid =
            req.studyUid
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          imageCount = imageCount,
          status = "PENDING",
        ),
      )
    return RadFlowAcquisitionDto.from(saved)
  }

  @Transactional
  fun updateAcquisitionStatus(
    id: UUID,
    hospitalId: UUID,
    req: RadFlowAcquisitionStatusRequest,
  ): RadFlowAcquisitionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ACQUISITION_STATUSES) { "RADFLOW_ACQUISITION_STATUS_INVALID" }
    val acquisition =
      acquisitionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RADFLOW_ACQUISITION_NOT_FOUND")
    req.studyUid?.let { acquisition.studyUid = it.trim().take(200).ifEmpty { null } }
    req.imageCount?.let {
      require(it >= 0) { "RADFLOW_IMAGE_COUNT_INVALID" }
      acquisition.imageCount = it
    }
    val wasCompleted = acquisition.status == "COMPLETED"
    acquisition.status = status
    acquisition.acquiredAt =
      when (status) {
        "COMPLETED" -> req.acquiredAt ?: acquisition.acquiredAt ?: Instant.now()
        else -> req.acquiredAt
      }
    val saved = acquisitionRepository.save(acquisition)
    if (status == "COMPLETED" && !wasCompleted) publishAcquired(saved)
    return RadFlowAcquisitionDto.from(saved)
  }

  private fun publishAcquired(acquisition: RadFlowAcquisition) {
    publish(
      eventType = "radflow.acquired",
      entityType = "rad_acquisition",
      entityId = acquisition.id!!,
      hospitalId = acquisition.hospitalId,
      payload =
        mapOf(
          "acquisitionId" to acquisition.id,
          "worklistId" to acquisition.worklistId,
          "patientId" to acquisition.patientId,
          "studyUid" to acquisition.studyUid,
          "imageCount" to acquisition.imageCount,
          "status" to acquisition.status,
          "location" to "RADIOLOGY_WORKLIST",
        ),
    )
  }

  // --- Reading sessions ----------------------------------------------------
  @Transactional(readOnly = true)
  fun readingSessions(
    hospitalId: UUID,
    status: String?,
    worklistId: UUID?,
  ): List<RadFlowReadingSessionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in READING_STATUSES) { "RADFLOW_READING_STATUS_INVALID" }
    return readingSessionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { worklistId == null || it.worklistId == worklistId }
      .map { RadFlowReadingSessionDto.from(it) }
  }

  @Transactional
  fun createReadingSession(
    hospitalId: UUID,
    req: RadFlowReadingSessionRequest,
  ): RadFlowReadingSessionDto {
    val worklist = req.worklistId?.let { findWorklist(hospitalId, it) }
    val saved =
      readingSessionRepository.save(
        RadFlowReadingSession(
          hospitalId = hospitalId,
          worklistId = worklist?.id,
          radiologistId = req.radiologistId,
          startedAt = req.startedAt ?: Instant.now(),
          status = "IN_PROGRESS",
        ),
      )
    return RadFlowReadingSessionDto.from(saved)
  }

  @Transactional
  fun updateReadingSessionStatus(
    id: UUID,
    hospitalId: UUID,
    req: RadFlowReadingSessionStatusRequest,
  ): RadFlowReadingSessionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in READING_STATUSES) { "RADFLOW_READING_STATUS_INVALID" }
    val session =
      readingSessionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RADFLOW_READING_NOT_FOUND")
    session.status = status
    session.completedAt = if (status == "COMPLETED") session.completedAt ?: Instant.now() else null
    return RadFlowReadingSessionDto.from(readingSessionRepository.save(session))
  }

  // --- Reports -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun reports(
    hospitalId: UUID,
    status: String?,
    worklistId: UUID?,
  ): List<RadFlowReportDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in REPORT_STATUSES) { "RADFLOW_REPORT_STATUS_INVALID" }
    return reportRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { worklistId == null || it.worklistId == worklistId }
      .map { RadFlowReportDto.from(it) }
  }

  @Transactional
  fun createReport(
    hospitalId: UUID,
    req: RadFlowReportRequest,
  ): RadFlowReportDto {
    val worklist = req.worklistId?.let { findWorklist(hospitalId, it) }
    val patientId = req.patientId ?: worklist?.patientId
    if (req.patientId != null) findPatient(hospitalId, req.patientId)
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "DRAFT"
    require(status in REPORT_STATUSES) { "RADFLOW_REPORT_STATUS_INVALID" }
    val signedBy = if (status == "SIGNED") (req.signedBy ?: throw IllegalArgumentException("RADFLOW_REPORT_SIGNER_REQUIRED")) else req.signedBy
    val saved =
      reportRepository.save(
        RadFlowReportDraft(
          hospitalId = hospitalId,
          worklistId = worklist?.id,
          patientId = patientId,
          findings = req.findings?.trim()?.ifEmpty { null },
          impression = req.impression?.trim()?.ifEmpty { null },
          status = status,
          signedBy = signedBy,
          signedAt = if (status == "SIGNED") Instant.now() else null,
        ),
      )
    if (status == "SIGNED") publishReportSigned(saved)
    return RadFlowReportDto.from(saved)
  }

  @Transactional
  fun updateReportStatus(
    id: UUID,
    hospitalId: UUID,
    req: RadFlowReportStatusRequest,
  ): RadFlowReportDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in REPORT_STATUSES) { "RADFLOW_REPORT_STATUS_INVALID" }
    val report =
      reportRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RADFLOW_REPORT_NOT_FOUND")
    val wasSigned = report.status == "SIGNED"
    req.findings?.let { report.findings = it.trim().ifEmpty { null } }
    req.impression?.let { report.impression = it.trim().ifEmpty { null } }
    if (status == "SIGNED") {
      val signer = req.signedBy ?: report.signedBy ?: throw IllegalArgumentException("RADFLOW_REPORT_SIGNER_REQUIRED")
      report.signedBy = signer
      report.signedAt = report.signedAt ?: Instant.now()
    } else {
      req.signedBy?.let { report.signedBy = it }
    }
    report.status = status
    val saved = reportRepository.save(report)
    if (status == "SIGNED" && !wasSigned) publishReportSigned(saved)
    return RadFlowReportDto.from(saved)
  }

  private fun publishReportSigned(report: RadFlowReportDraft) {
    publish(
      eventType = "radflow.report_signed",
      entityType = "rad_report_draft",
      entityId = report.id!!,
      hospitalId = report.hospitalId,
      payload =
        mapOf(
          "reportId" to report.id,
          "worklistId" to report.worklistId,
          "patientId" to report.patientId,
          "signedBy" to report.signedBy,
          "status" to report.status,
          "location" to "RADIOLOGY_WORKLIST",
        ),
    )
  }

  // --- DICOM links ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun dicomLinks(
    hospitalId: UUID,
    status: String?,
    worklistId: UUID?,
  ): List<RadFlowDicomLinkDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DICOM_STATUSES) { "RADFLOW_DICOM_STATUS_INVALID" }
    return dicomLinkRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { worklistId == null || it.worklistId == worklistId }
      .map { RadFlowDicomLinkDto.from(it) }
  }

  @Transactional
  fun createDicomLink(
    hospitalId: UUID,
    req: RadFlowDicomLinkRequest,
  ): RadFlowDicomLinkDto {
    val worklist = req.worklistId?.let { findWorklist(hospitalId, it) }
    val studyUid = req.studyUid?.trim().orEmpty()
    require(studyUid.isNotEmpty() && studyUid.length <= 200) { "RADFLOW_STUDY_UID_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "LINKED"
    require(status in DICOM_STATUSES) { "RADFLOW_DICOM_STATUS_INVALID" }
    val saved =
      dicomLinkRepository.save(
        RadFlowDicomLink(
          hospitalId = hospitalId,
          worklistId = worklist?.id,
          studyUid = studyUid,
          viewerUrl =
            req.viewerUrl
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return RadFlowDicomLinkDto.from(saved)
  }

  @Transactional
  fun updateDicomLinkStatus(
    id: UUID,
    hospitalId: UUID,
    req: RadFlowDicomLinkStatusRequest,
  ): RadFlowDicomLinkDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in DICOM_STATUSES) { "RADFLOW_DICOM_STATUS_INVALID" }
    val link =
      dicomLinkRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RADFLOW_DICOM_NOT_FOUND")
    req.viewerUrl?.let { link.viewerUrl = it.trim().take(600).ifEmpty { null } }
    link.status = status
    return RadFlowDicomLinkDto.from(dicomLinkRepository.save(link))
  }

  // --- Teleradiology -------------------------------------------------------
  @Transactional(readOnly = true)
  fun telerad(
    hospitalId: UUID,
    status: String?,
    worklistId: UUID?,
  ): List<RadFlowTeleradDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TELERAD_STATUSES) { "RADFLOW_TELERAD_STATUS_INVALID" }
    return teleradRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { worklistId == null || it.worklistId == worklistId }
      .map { RadFlowTeleradDto.from(it) }
  }

  @Transactional
  fun createTelerad(
    hospitalId: UUID,
    req: RadFlowTeleradRequest,
  ): RadFlowTeleradDto {
    val worklist = req.worklistId?.let { findWorklist(hospitalId, it) }
    val saved =
      teleradRepository.save(
        RadFlowTeleradHandoff(
          hospitalId = hospitalId,
          worklistId = worklist?.id,
          remoteRadiologist =
            req.remoteRadiologist
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          status = "SENT",
          sentAt = req.sentAt ?: Instant.now(),
        ),
      )
    return RadFlowTeleradDto.from(saved)
  }

  @Transactional
  fun updateTeleradStatus(
    id: UUID,
    hospitalId: UUID,
    req: RadFlowTeleradStatusRequest,
  ): RadFlowTeleradDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in TELERAD_STATUSES) { "RADFLOW_TELERAD_STATUS_INVALID" }
    val handoff =
      teleradRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RADFLOW_TELERAD_NOT_FOUND")
    req.remoteRadiologist?.let { handoff.remoteRadiologist = it.trim().take(160).ifEmpty { null } }
    val wasReported = handoff.status == "REPORTED"
    handoff.status = status
    handoff.reportedAt =
      when (status) {
        "REPORTED" -> req.reportedAt ?: handoff.reportedAt ?: Instant.now()
        else -> req.reportedAt
      }
    val saved = teleradRepository.save(handoff)
    if (status == "REPORTED" && !wasReported) publishTeleradReported(saved)
    return RadFlowTeleradDto.from(saved)
  }

  private fun publishTeleradReported(handoff: RadFlowTeleradHandoff) {
    publish(
      eventType = "radflow.telerad_reported",
      entityType = "rad_telerad_handoff",
      entityId = handoff.id!!,
      hospitalId = handoff.hospitalId,
      payload =
        mapOf(
          "handoffId" to handoff.id,
          "worklistId" to handoff.worklistId,
          "remoteRadiologist" to handoff.remoteRadiologist,
          "status" to handoff.status,
          "location" to "RADIOLOGY_WORKLIST",
        ),
    )
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val worklist = worklistRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val acquisitions = acquisitionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val sessions = readingSessionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val reports = reportRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val links = dicomLinkRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val handoffs = teleradRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "worklistTotal" to worklist.size,
      "scheduledWorklists" to worklist.count { it.status == "SCHEDULED" },
      "acquiredWorklists" to worklist.count { it.status == "ACQUIRED" },
      "readingWorklists" to worklist.count { it.status == "READING" },
      "reportedWorklists" to worklist.count { it.status == "REPORTED" },
      "pendingAcquisitions" to acquisitions.count { it.status == "PENDING" },
      "completedAcquisitions" to acquisitions.count { it.status == "COMPLETED" },
      "activeReadingSessions" to sessions.count { it.status == "IN_PROGRESS" },
      "draftReports" to reports.count { it.status == "DRAFT" },
      "signedReports" to reports.count { it.status == "SIGNED" },
      "linkedDicoms" to links.count { it.status == "LINKED" },
      "teleradSent" to handoffs.count { it.status == "SENT" },
      "teleradReported" to handoffs.count { it.status == "REPORTED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ) {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("RADFLOW_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "RADFLOW_PATIENT_NOT_FOUND" }
  }

  private fun findWorklist(
    hospitalId: UUID,
    worklistId: UUID,
  ): RadFlowWorklistEntry =
    worklistRepository.findByIdAndHospitalId(worklistId, hospitalId)
      ?: throw IllegalArgumentException("RADFLOW_WORKLIST_NOT_FOUND")

  private fun publish(
    eventType: String,
    entityType: String,
    entityId: UUID,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "radflow",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }
}
