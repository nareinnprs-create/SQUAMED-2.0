package com.squamed.core.imagingops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.imagingops.api.ImagingOpsAiRouteDto
import com.squamed.core.imagingops.api.ImagingOpsAiRouteRequest
import com.squamed.core.imagingops.api.ImagingOpsContrastConsentDto
import com.squamed.core.imagingops.api.ImagingOpsContrastConsentRequest
import com.squamed.core.imagingops.api.ImagingOpsContrastConsentStatusRequest
import com.squamed.core.imagingops.api.ImagingOpsDicomViewerSessionDto
import com.squamed.core.imagingops.api.ImagingOpsDicomViewerSessionRequest
import com.squamed.core.imagingops.api.ImagingOpsDoseRecordDto
import com.squamed.core.imagingops.api.ImagingOpsDoseRecordRequest
import com.squamed.core.imagingops.api.ImagingOpsPacsConnectionDto
import com.squamed.core.imagingops.api.ImagingOpsPacsConnectionRequest
import com.squamed.core.imagingops.api.ImagingOpsRadiologyReportDto
import com.squamed.core.imagingops.api.ImagingOpsRadiologyReportRequest
import com.squamed.core.imagingops.api.ImagingOpsRadiologyReportStatusRequest
import com.squamed.core.imagingops.api.ImagingOpsRisWorklistItemDto
import com.squamed.core.imagingops.api.ImagingOpsRisWorklistItemRequest
import com.squamed.core.imagingops.api.ImagingOpsStatusRequest
import com.squamed.core.imagingops.api.ImagingOpsTeleradiologyConsultDto
import com.squamed.core.imagingops.api.ImagingOpsTeleradiologyConsultRequest
import com.squamed.core.imagingops.api.ImagingOpsTeleradiologyStatusRequest
import com.squamed.core.imagingops.domain.ImagingOpsAiRoute
import com.squamed.core.imagingops.domain.ImagingOpsContrastConsent
import com.squamed.core.imagingops.domain.ImagingOpsDicomViewerSession
import com.squamed.core.imagingops.domain.ImagingOpsDoseRecord
import com.squamed.core.imagingops.domain.ImagingOpsPacsConnection
import com.squamed.core.imagingops.domain.ImagingOpsRadiologyReport
import com.squamed.core.imagingops.domain.ImagingOpsRisWorklistItem
import com.squamed.core.imagingops.domain.ImagingOpsTeleradiologyConsult
import com.squamed.core.imagingops.repository.ImagingOpsAiRouteRepository
import com.squamed.core.imagingops.repository.ImagingOpsContrastConsentRepository
import com.squamed.core.imagingops.repository.ImagingOpsDicomViewerSessionRepository
import com.squamed.core.imagingops.repository.ImagingOpsDoseRecordRepository
import com.squamed.core.imagingops.repository.ImagingOpsPacsConnectionRepository
import com.squamed.core.imagingops.repository.ImagingOpsRadiologyReportRepository
import com.squamed.core.imagingops.repository.ImagingOpsRisWorklistItemRepository
import com.squamed.core.imagingops.repository.ImagingOpsTeleradiologyConsultRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class ImagingOpsService(
  private val pacsConnectionRepository: ImagingOpsPacsConnectionRepository,
  private val risWorklistItemRepository: ImagingOpsRisWorklistItemRepository,
  private val viewerSessionRepository: ImagingOpsDicomViewerSessionRepository,
  private val radiologyReportRepository: ImagingOpsRadiologyReportRepository,
  private val teleradiologyConsultRepository: ImagingOpsTeleradiologyConsultRepository,
  private val doseRecordRepository: ImagingOpsDoseRecordRepository,
  private val contrastConsentRepository: ImagingOpsContrastConsentRepository,
  private val aiRouteRepository: ImagingOpsAiRouteRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val PACS_STATUSES = setOf("ACTIVE", "INACTIVE", "ERROR")
    val WORKLIST_STATUSES = setOf("SCHEDULED", "ACQUIRED", "READ", "REPORTED", "CANCELLED")
    val PRIORITIES = setOf("ROUTINE", "URGENT", "STAT")
    val VIEWER_STATUSES = setOf("OPENED", "CLOSED")
    val REPORT_STATUSES = setOf("DRAFT", "SIGNED", "AMENDED")
    val TELERADIOLOGY_STATUSES = setOf("SENT", "REPORTED", "ESCALATED")
    val CONSENT_STATUSES = setOf("PENDING", "CONSENTED", "DECLINED")
    val AI_ROUTE_STATUSES = setOf("QUEUED", "ROUTED", "REPORTED")
  }

  // --- PACS connections ----------------------------------------------------
  @Transactional(readOnly = true)
  fun pacsConnections(
    hospitalId: UUID,
    status: String?,
  ): List<ImagingOpsPacsConnectionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PACS_STATUSES) { "IMAGINGOPS_PACS_STATUS_INVALID" }
    return pacsConnectionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ImagingOpsPacsConnectionDto.from(it) }
  }

  @Transactional
  fun createPacsConnection(
    hospitalId: UUID,
    req: ImagingOpsPacsConnectionRequest,
  ): ImagingOpsPacsConnectionDto {
    val pacsName = req.pacsName?.trim().orEmpty()
    require(pacsName.isNotEmpty() && pacsName.length <= 160) { "IMAGINGOPS_PACS_NAME_INVALID" }
    req.port?.let { require(it in 1..65535) { "IMAGINGOPS_PACS_PORT_INVALID" } }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in PACS_STATUSES) { "IMAGINGOPS_PACS_STATUS_INVALID" }
    val saved =
      pacsConnectionRepository.save(
        ImagingOpsPacsConnection(
          hospitalId = hospitalId,
          pacsName = pacsName,
          aeTitle =
            req.aeTitle
              ?.trim()
              ?.take(60)
              ?.ifEmpty { null },
          host =
            req.host
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          port = req.port,
          status = status,
        ),
      )
    return ImagingOpsPacsConnectionDto.from(saved)
  }

  @Transactional
  fun updatePacsStatus(
    id: UUID,
    hospitalId: UUID,
    req: ImagingOpsStatusRequest,
  ): ImagingOpsPacsConnectionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in PACS_STATUSES) { "IMAGINGOPS_PACS_STATUS_INVALID" }
    val conn =
      pacsConnectionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("IMAGINGOPS_PACS_NOT_FOUND")
    conn.status = status
    return ImagingOpsPacsConnectionDto.from(pacsConnectionRepository.save(conn))
  }

  // --- RIS worklist --------------------------------------------------------
  @Transactional(readOnly = true)
  fun risWorklist(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ImagingOpsRisWorklistItemDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in WORKLIST_STATUSES) { "IMAGINGOPS_WORKLIST_STATUS_INVALID" }
    return risWorklistItemRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ImagingOpsRisWorklistItemDto.from(it) }
  }

  @Transactional
  fun createRisWorklistItem(
    hospitalId: UUID,
    req: ImagingOpsRisWorklistItemRequest,
  ): ImagingOpsRisWorklistItemDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("IMAGINGOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val modality =
      req.modality
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(modality.isNotEmpty() && modality.length <= 30) { "IMAGINGOPS_MODALITY_INVALID" }
    val studyType = req.studyType?.trim().orEmpty()
    require(studyType.isNotEmpty() && studyType.length <= 120) { "IMAGINGOPS_STUDY_TYPE_INVALID" }
    val priority =
      req.priority
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ROUTINE"
    require(priority in PRIORITIES) { "IMAGINGOPS_PRIORITY_INVALID" }
    val accessionNo = req.accessionNo?.trim().orEmpty()
    require(accessionNo.isNotEmpty() && accessionNo.length <= 60) { "IMAGINGOPS_ACCESSION_INVALID" }
    val saved =
      risWorklistItemRepository.save(
        ImagingOpsRisWorklistItem(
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
    return ImagingOpsRisWorklistItemDto.from(saved)
  }

  @Transactional
  fun updateRisWorklistStatus(
    id: UUID,
    hospitalId: UUID,
    req: ImagingOpsStatusRequest,
  ): ImagingOpsRisWorklistItemDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in WORKLIST_STATUSES) { "IMAGINGOPS_WORKLIST_STATUS_INVALID" }
    val item =
      risWorklistItemRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("IMAGINGOPS_WORKLIST_NOT_FOUND")
    item.status = status
    return ImagingOpsRisWorklistItemDto.from(risWorklistItemRepository.save(item))
  }

  // --- DICOM viewer sessions -----------------------------------------------
  @Transactional(readOnly = true)
  fun viewerSessions(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ImagingOpsDicomViewerSessionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in VIEWER_STATUSES) { "IMAGINGOPS_VIEWER_STATUS_INVALID" }
    return viewerSessionRepository
      .findByHospitalIdOrderByOpenedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ImagingOpsDicomViewerSessionDto.from(it) }
  }

  @Transactional
  fun createViewerSession(
    hospitalId: UUID,
    req: ImagingOpsDicomViewerSessionRequest,
  ): ImagingOpsDicomViewerSessionDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val studyUid = req.studyUid?.trim().orEmpty()
    require(studyUid.isNotEmpty() && studyUid.length <= 160) { "IMAGINGOPS_STUDY_UID_INVALID" }
    val saved =
      viewerSessionRepository.save(
        ImagingOpsDicomViewerSession(
          hospitalId = hospitalId,
          patientId = req.patientId,
          studyUid = studyUid,
          viewerUrl =
            req.viewerUrl
              ?.trim()
              ?.take(500)
              ?.ifEmpty { null },
          layout =
            req.layout
              ?.trim()
              ?.take(30)
              ?.ifEmpty { null },
          status = "OPENED",
          openedBy = req.openedBy,
          openedAt = Instant.now(),
        ),
      )
    return ImagingOpsDicomViewerSessionDto.from(saved)
  }

  @Transactional
  fun updateViewerSessionStatus(
    id: UUID,
    hospitalId: UUID,
    req: ImagingOpsStatusRequest,
  ): ImagingOpsDicomViewerSessionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in VIEWER_STATUSES) { "IMAGINGOPS_VIEWER_STATUS_INVALID" }
    val session =
      viewerSessionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("IMAGINGOPS_VIEWER_NOT_FOUND")
    session.status = status
    return ImagingOpsDicomViewerSessionDto.from(viewerSessionRepository.save(session))
  }

  // --- Radiology reports ---------------------------------------------------
  @Transactional(readOnly = true)
  fun reports(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ImagingOpsRadiologyReportDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in REPORT_STATUSES) { "IMAGINGOPS_REPORT_STATUS_INVALID" }
    return radiologyReportRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ImagingOpsRadiologyReportDto.from(it) }
  }

  @Transactional
  fun createReport(
    hospitalId: UUID,
    req: ImagingOpsRadiologyReportRequest,
  ): ImagingOpsRadiologyReportDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("IMAGINGOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "DRAFT"
    require(status in REPORT_STATUSES) { "IMAGINGOPS_REPORT_STATUS_INVALID" }
    require(status != "SIGNED") { "IMAGINGOPS_REPORT_SIGNER_REQUIRED" }
    val saved =
      radiologyReportRepository.save(
        ImagingOpsRadiologyReport(
          hospitalId = hospitalId,
          patientId = patientId,
          studyUid =
            req.studyUid
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          accessionNo =
            req.accessionNo
              ?.trim()
              ?.take(60)
              ?.ifEmpty { null },
          findings = req.findings?.trim()?.ifEmpty { null },
          impression = req.impression?.trim()?.ifEmpty { null },
          radiologistName =
            req.radiologistName
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return ImagingOpsRadiologyReportDto.from(saved)
  }

  @Transactional
  fun updateReportStatus(
    id: UUID,
    hospitalId: UUID,
    req: ImagingOpsRadiologyReportStatusRequest,
  ): ImagingOpsRadiologyReportDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in REPORT_STATUSES) { "IMAGINGOPS_REPORT_STATUS_INVALID" }
    val report =
      radiologyReportRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("IMAGINGOPS_REPORT_NOT_FOUND")
    if (status == "SIGNED") {
      val signer = req.signedBy ?: report.signedBy ?: throw IllegalArgumentException("IMAGINGOPS_REPORT_SIGNER_REQUIRED")
      report.signedBy = signer
      if (report.signedAt == null) report.signedAt = Instant.now()
    }
    val wasSigned = report.status == "SIGNED"
    report.status = status
    val saved = radiologyReportRepository.save(report)
    if (status == "SIGNED" && !wasSigned) {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "imagingops.report_signed",
          occurredAt = Instant.now(),
          source = "imagingops",
          entityType = "radiology_report",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "reportId" to saved.id,
              "patientId" to saved.patientId,
              "studyUid" to saved.studyUid,
              "accessionNo" to saved.accessionNo,
              "signedBy" to saved.signedBy,
              "status" to saved.status,
              "location" to "IMAGING_OPS",
            ),
        ),
      )
    }
    return ImagingOpsRadiologyReportDto.from(saved)
  }

  // --- Teleradiology -------------------------------------------------------
  @Transactional(readOnly = true)
  fun teleradiology(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ImagingOpsTeleradiologyConsultDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TELERADIOLOGY_STATUSES) { "IMAGINGOPS_TELERADIOLOGY_STATUS_INVALID" }
    return teleradiologyConsultRepository
      .findByHospitalIdOrderBySentAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ImagingOpsTeleradiologyConsultDto.from(it) }
  }

  @Transactional
  fun createTeleradiologyConsult(
    hospitalId: UUID,
    req: ImagingOpsTeleradiologyConsultRequest,
  ): ImagingOpsTeleradiologyConsultDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val studyUid = req.studyUid?.trim().orEmpty()
    require(studyUid.isNotEmpty() && studyUid.length <= 160) { "IMAGINGOPS_STUDY_UID_INVALID" }
    val priority =
      req.priority
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ROUTINE"
    require(priority in PRIORITIES) { "IMAGINGOPS_PRIORITY_INVALID" }
    val saved =
      teleradiologyConsultRepository.save(
        ImagingOpsTeleradiologyConsult(
          hospitalId = hospitalId,
          patientId = req.patientId,
          studyUid = studyUid,
          remoteRadiologist =
            req.remoteRadiologist
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          priority = priority,
          status = "SENT",
          sentAt = Instant.now(),
          reportSummary = req.reportSummary?.trim()?.ifEmpty { null },
        ),
      )
    return ImagingOpsTeleradiologyConsultDto.from(saved)
  }

  @Transactional
  fun updateTeleradiologyStatus(
    id: UUID,
    hospitalId: UUID,
    req: ImagingOpsTeleradiologyStatusRequest,
  ): ImagingOpsTeleradiologyConsultDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in TELERADIOLOGY_STATUSES) { "IMAGINGOPS_TELERADIOLOGY_STATUS_INVALID" }
    val consult =
      teleradiologyConsultRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("IMAGINGOPS_TELERADIOLOGY_NOT_FOUND")
    val wasReported = consult.status == "REPORTED"
    consult.status = status
    req.reportSummary?.let { consult.reportSummary = it.trim().ifEmpty { null } }
    if (status == "REPORTED" && consult.reportedAt == null) consult.reportedAt = Instant.now()
    val saved = teleradiologyConsultRepository.save(consult)
    if (status == "REPORTED" && !wasReported) {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "imagingops.teleradiology_reported",
          occurredAt = Instant.now(),
          source = "imagingops",
          entityType = "teleradiology_consult",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "consultId" to saved.id,
              "patientId" to saved.patientId,
              "studyUid" to saved.studyUid,
              "remoteRadiologist" to saved.remoteRadiologist,
              "priority" to saved.priority,
              "status" to saved.status,
              "location" to "IMAGING_OPS",
            ),
        ),
      )
    }
    return ImagingOpsTeleradiologyConsultDto.from(saved)
  }

  // --- Dose records --------------------------------------------------------
  @Transactional(readOnly = true)
  fun doseRecords(
    hospitalId: UUID,
    patientId: UUID?,
  ): List<ImagingOpsDoseRecordDto> =
    doseRecordRepository
      .findByHospitalIdOrderByRecordedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .map { ImagingOpsDoseRecordDto.from(it) }

  @Transactional
  fun createDoseRecord(
    hospitalId: UUID,
    req: ImagingOpsDoseRecordRequest,
  ): ImagingOpsDoseRecordDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("IMAGINGOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val modality =
      req.modality
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(modality.isNotEmpty() && modality.length <= 30) { "IMAGINGOPS_MODALITY_INVALID" }
    val studyType = req.studyType?.trim().orEmpty()
    require(studyType.isNotEmpty() && studyType.length <= 120) { "IMAGINGOPS_STUDY_TYPE_INVALID" }
    val dose = req.doseMsv ?: throw IllegalArgumentException("IMAGINGOPS_DOSE_REQUIRED")
    require(dose >= BigDecimal.ZERO) { "IMAGINGOPS_DOSE_INVALID" }
    val saved =
      doseRecordRepository.save(
        ImagingOpsDoseRecord(
          hospitalId = hospitalId,
          patientId = patientId,
          modality = modality,
          studyType = studyType,
          doseMsv = dose,
          aerbReference =
            req.aerbReference
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          status = "RECORDED",
          recordedAt = Instant.now(),
        ),
      )
    return ImagingOpsDoseRecordDto.from(saved)
  }

  // --- Contrast consents ---------------------------------------------------
  @Transactional(readOnly = true)
  fun contrastConsents(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ImagingOpsContrastConsentDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CONSENT_STATUSES) { "IMAGINGOPS_CONSENT_STATUS_INVALID" }
    return contrastConsentRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ImagingOpsContrastConsentDto.from(it) }
  }

  @Transactional
  fun createContrastConsent(
    hospitalId: UUID,
    req: ImagingOpsContrastConsentRequest,
  ): ImagingOpsContrastConsentDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("IMAGINGOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    val studyType = req.studyType?.trim().orEmpty()
    require(studyType.isNotEmpty() && studyType.length <= 120) { "IMAGINGOPS_STUDY_TYPE_INVALID" }
    req.egfr?.let { require(it >= BigDecimal.ZERO) { "IMAGINGOPS_EGFR_INVALID" } }
    val saved =
      contrastConsentRepository.save(
        ImagingOpsContrastConsent(
          hospitalId = hospitalId,
          patientId = patientId,
          studyType = studyType,
          contrastAgent =
            req.contrastAgent
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          egfr = req.egfr,
          allergyScreened = req.allergyScreened ?: false,
          status = "PENDING",
          consentedBy = req.consentedBy,
        ),
      )
    return ImagingOpsContrastConsentDto.from(saved)
  }

  @Transactional
  fun updateContrastConsentStatus(
    id: UUID,
    hospitalId: UUID,
    req: ImagingOpsContrastConsentStatusRequest,
  ): ImagingOpsContrastConsentDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CONSENT_STATUSES) { "IMAGINGOPS_CONSENT_STATUS_INVALID" }
    val consent =
      contrastConsentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("IMAGINGOPS_CONSENT_NOT_FOUND")
    consent.status = status
    req.consentedBy?.let { consent.consentedBy = it }
    req.allergyScreened?.let { consent.allergyScreened = it }
    if (status == "CONSENTED") {
      if (consent.consentedAt == null) consent.consentedAt = Instant.now()
    } else {
      consent.consentedAt = null
    }
    return ImagingOpsContrastConsentDto.from(contrastConsentRepository.save(consent))
  }

  // --- AI routes -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun aiRoutes(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<ImagingOpsAiRouteDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in AI_ROUTE_STATUSES) { "IMAGINGOPS_AI_ROUTE_STATUS_INVALID" }
    return aiRouteRepository
      .findByHospitalIdOrderByRoutedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { ImagingOpsAiRouteDto.from(it) }
  }

  @Transactional
  fun createAiRoute(
    hospitalId: UUID,
    req: ImagingOpsAiRouteRequest,
  ): ImagingOpsAiRouteDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val priority =
      req.priority
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ROUTINE"
    require(priority in PRIORITIES) { "IMAGINGOPS_PRIORITY_INVALID" }
    val saved =
      aiRouteRepository.save(
        ImagingOpsAiRoute(
          hospitalId = hospitalId,
          patientId = req.patientId,
          studyUid =
            req.studyUid
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          modelCode =
            req.modelCode
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          priority = priority,
          status = "QUEUED",
          routedAt = Instant.now(),
        ),
      )
    return ImagingOpsAiRouteDto.from(saved)
  }

  @Transactional
  fun updateAiRouteStatus(
    id: UUID,
    hospitalId: UUID,
    req: ImagingOpsStatusRequest,
  ): ImagingOpsAiRouteDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in AI_ROUTE_STATUSES) { "IMAGINGOPS_AI_ROUTE_STATUS_INVALID" }
    val route =
      aiRouteRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("IMAGINGOPS_AI_ROUTE_NOT_FOUND")
    val wasRouted = route.status == "ROUTED"
    route.status = status
    val saved = aiRouteRepository.save(route)
    if (status == "ROUTED" && !wasRouted) {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "imagingops.ai_routed",
          occurredAt = Instant.now(),
          source = "imagingops",
          entityType = "imaging_ai_route",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "aiRouteId" to saved.id,
              "patientId" to saved.patientId,
              "studyUid" to saved.studyUid,
              "modelCode" to saved.modelCode,
              "priority" to saved.priority,
              "status" to saved.status,
              "location" to "IMAGING_OPS",
            ),
        ),
      )
    }
    return ImagingOpsAiRouteDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val pacs = pacsConnectionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val worklist = risWorklistItemRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val sessions = viewerSessionRepository.findByHospitalIdOrderByOpenedAtDesc(hospitalId)
    val reports = radiologyReportRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val consults = teleradiologyConsultRepository.findByHospitalIdOrderBySentAtDesc(hospitalId)
    val doses = doseRecordRepository.findByHospitalIdOrderByRecordedAtDesc(hospitalId)
    val consents = contrastConsentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val routes = aiRouteRepository.findByHospitalIdOrderByRoutedAtDesc(hospitalId)
    return mapOf(
      "activePacs" to pacs.count { it.status == "ACTIVE" },
      "scheduledWorklist" to worklist.count { it.status == "SCHEDULED" || it.status == "ACQUIRED" },
      "openViewerSessions" to sessions.count { it.status == "OPENED" },
      "draftReports" to reports.count { it.status == "DRAFT" },
      "pendingTeleradiology" to consults.count { it.status == "SENT" || it.status == "ESCALATED" },
      "doseRecords" to doses.size,
      "pendingContrastConsents" to consents.count { it.status == "PENDING" },
      "queuedAiRoutes" to routes.count { it.status == "QUEUED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ) {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("IMAGINGOPS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "IMAGINGOPS_PATIENT_NOT_FOUND" }
  }
}
