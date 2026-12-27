package com.squamed.core.radflow.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "rad_worklist_entry", schema = "radflow")
class RadFlowWorklistEntry(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "modality", nullable = false, length = 20)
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
@Table(name = "rad_acquisition", schema = "radflow")
class RadFlowAcquisition(
  hospitalId: UUID,
  @Column(name = "worklist_id")
  var worklistId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "study_uid", length = 200)
  var studyUid: String? = null,
  @Column(name = "image_count", nullable = false)
  var imageCount: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "acquired_at")
  var acquiredAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "rad_reading_session", schema = "radflow")
class RadFlowReadingSession(
  hospitalId: UUID,
  @Column(name = "worklist_id")
  var worklistId: UUID? = null,
  @Column(name = "radiologist_id")
  var radiologistId: UUID? = null,
  @Column(name = "started_at", nullable = false)
  var startedAt: Instant = Instant.now(),
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "IN_PROGRESS",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "rad_report_draft", schema = "radflow")
class RadFlowReportDraft(
  hospitalId: UUID,
  @Column(name = "worklist_id")
  var worklistId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "findings", columnDefinition = "text")
  var findings: String? = null,
  @Column(name = "impression", columnDefinition = "text")
  var impression: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "signed_by")
  var signedBy: UUID? = null,
  @Column(name = "signed_at")
  var signedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "rad_dicom_link", schema = "radflow")
class RadFlowDicomLink(
  hospitalId: UUID,
  @Column(name = "worklist_id")
  var worklistId: UUID? = null,
  @Column(name = "study_uid", nullable = false, length = 200)
  var studyUid: String,
  @Column(name = "viewer_url", length = 600)
  var viewerUrl: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "LINKED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "rad_telerad_handoff", schema = "radflow")
class RadFlowTeleradHandoff(
  hospitalId: UUID,
  @Column(name = "worklist_id")
  var worklistId: UUID? = null,
  @Column(name = "remote_radiologist", length = 160)
  var remoteRadiologist: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SENT",
  @Column(name = "sent_at", nullable = false)
  var sentAt: Instant = Instant.now(),
  @Column(name = "reported_at")
  var reportedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
