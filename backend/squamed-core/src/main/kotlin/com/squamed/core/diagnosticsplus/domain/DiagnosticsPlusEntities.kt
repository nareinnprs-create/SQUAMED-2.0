package com.squamed.core.diagnosticsplus.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "histopath_case", schema = "diagnosticsplus")
class DiagPlusHistopathCase(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "specimen_type", nullable = false, length = 120)
  var specimenType: String,
  @Column(name = "accession_no", nullable = false, length = 80)
  var accessionNo: String,
  @Column(name = "gross_finding", columnDefinition = "text")
  var grossFinding: String? = null,
  @Column(name = "microscopy", columnDefinition = "text")
  var microscopy: String? = null,
  @Column(name = "diagnosis", columnDefinition = "text")
  var diagnosis: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECEIVED",
  @Column(name = "reported_by")
  var reportedBy: UUID? = null,
  @Column(name = "reported_at")
  var reportedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "micro_culture", schema = "diagnosticsplus")
class DiagPlusMicroCulture(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "specimen_type", nullable = false, length = 120)
  var specimenType: String,
  @Column(name = "organism", length = 200)
  var organism: String? = null,
  @Column(name = "sensitivity", columnDefinition = "text")
  var sensitivity: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COLLECTED",
  @Column(name = "result_at")
  var resultAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "molecular_test", schema = "diagnosticsplus")
class DiagPlusMolecularTest(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "test_code", nullable = false, length = 60)
  var testCode: String,
  @Column(name = "test_name", nullable = false, length = 200)
  var testName: String,
  @Column(name = "method", length = 120)
  var method: String? = null,
  @Column(name = "result", columnDefinition = "text")
  var result: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ORDERED",
  @Column(name = "resulted_at")
  var resultedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "phlebotomy_round", schema = "diagnosticsplus")
class DiagPlusPhlebotomyRound(
  hospitalId: UUID,
  @Column(name = "ward", nullable = false, length = 120)
  var ward: String,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "collector_id")
  var collectorId: UUID? = null,
  @Column(name = "scheduled_at", nullable = false)
  var scheduledAt: Instant,
  @Column(name = "collected_at")
  var collectedAt: Instant? = null,
  @Column(name = "samples_count", nullable = false)
  var samplesCount: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SCHEDULED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "teleradiology_case", schema = "diagnosticsplus")
class DiagPlusTeleradiologyCase(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "study_type", nullable = false, length = 120)
  var studyType: String,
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
@Table(name = "radiation_dose_record", schema = "diagnosticsplus")
class DiagPlusRadiationDoseRecord(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "modality", nullable = false, length = 60)
  var modality: String,
  @Column(name = "study_type", nullable = false, length = 120)
  var studyType: String,
  @Column(name = "dose_msv", nullable = false, precision = 10, scale = 3)
  var doseMsv: BigDecimal,
  @Column(name = "body_part", length = 120)
  var bodyPart: String? = null,
  @Column(name = "aerb_reference", length = 120)
  var aerbReference: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "contrast_consent", schema = "diagnosticsplus")
class DiagPlusContrastConsent(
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
@Table(name = "dicom_study_link", schema = "diagnosticsplus")
class DiagPlusDicomStudyLink(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "accession_no", nullable = false, length = 80)
  var accessionNo: String,
  @Column(name = "study_uid", nullable = false, length = 200)
  var studyUid: String,
  @Column(name = "pacs_url", length = 400)
  var pacsUrl: String? = null,
  @Column(name = "modality", length = 40)
  var modality: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "LINKED",
  @Column(name = "linked_at", nullable = false)
  var linkedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
