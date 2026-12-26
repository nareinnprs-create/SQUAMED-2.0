package com.squamed.core.imagingops.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "pacs_connection", schema = "imagingops")
class ImagingOpsPacsConnection(
  hospitalId: UUID,
  @Column(name = "pacs_name", nullable = false, length = 160)
  var pacsName: String,
  @Column(name = "ae_title", length = 60)
  var aeTitle: String? = null,
  @Column(name = "host", length = 160)
  var host: String? = null,
  @Column(name = "port")
  var port: Int? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ris_worklist_item", schema = "imagingops")
class ImagingOpsRisWorklistItem(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "modality", nullable = false, length = 30)
  var modality: String,
  @Column(name = "study_type", nullable = false, length = 120)
  var studyType: String,
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "ROUTINE",
  @Column(name = "accession_no", nullable = false, length = 60)
  var accessionNo: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SCHEDULED",
  @Column(name = "scheduled_at")
  var scheduledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "dicom_viewer_session", schema = "imagingops")
class ImagingOpsDicomViewerSession(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "study_uid", nullable = false, length = 160)
  var studyUid: String,
  @Column(name = "viewer_url", length = 500)
  var viewerUrl: String? = null,
  @Column(name = "layout", length = 30)
  var layout: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPENED",
  @Column(name = "opened_by")
  var openedBy: UUID? = null,
  @Column(name = "opened_at", nullable = false)
  var openedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "radiology_report", schema = "imagingops")
class ImagingOpsRadiologyReport(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "study_uid", length = 160)
  var studyUid: String? = null,
  @Column(name = "accession_no", length = 60)
  var accessionNo: String? = null,
  @Column(name = "findings", columnDefinition = "text")
  var findings: String? = null,
  @Column(name = "impression", columnDefinition = "text")
  var impression: String? = null,
  @Column(name = "radiologist_name", length = 160)
  var radiologistName: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "signed_by")
  var signedBy: UUID? = null,
  @Column(name = "signed_at")
  var signedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "teleradiology_consult", schema = "imagingops")
class ImagingOpsTeleradiologyConsult(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "study_uid", nullable = false, length = 160)
  var studyUid: String,
  @Column(name = "remote_radiologist", length = 160)
  var remoteRadiologist: String? = null,
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "ROUTINE",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SENT",
  @Column(name = "sent_at", nullable = false)
  var sentAt: Instant = Instant.now(),
  @Column(name = "reported_at")
  var reportedAt: Instant? = null,
  @Column(name = "report_summary", columnDefinition = "text")
  var reportSummary: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "imaging_dose_record", schema = "imagingops")
class ImagingOpsDoseRecord(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "modality", nullable = false, length = 30)
  var modality: String,
  @Column(name = "study_type", nullable = false, length = 120)
  var studyType: String,
  @Column(name = "dose_msv", nullable = false, precision = 10, scale = 3)
  var doseMsv: BigDecimal,
  @Column(name = "aerb_reference", length = 120)
  var aerbReference: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "imaging_contrast_consent", schema = "imagingops")
class ImagingOpsContrastConsent(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "study_type", nullable = false, length = 120)
  var studyType: String,
  @Column(name = "contrast_agent", length = 120)
  var contrastAgent: String? = null,
  @Column(name = "egfr", precision = 6, scale = 2)
  var egfr: BigDecimal? = null,
  @Column(name = "allergy_screened", nullable = false)
  var allergyScreened: Boolean = false,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "consented_by")
  var consentedBy: UUID? = null,
  @Column(name = "consented_at")
  var consentedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "imaging_ai_route", schema = "imagingops")
class ImagingOpsAiRoute(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "study_uid", length = 160)
  var studyUid: String? = null,
  @Column(name = "model_code", length = 80)
  var modelCode: String? = null,
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "ROUTINE",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "routed_at", nullable = false)
  var routedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
