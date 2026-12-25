package com.squamed.core.mrdops.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** Medical record department chart tracked from receipt through archive/release. */
@Entity
@Table(name = "medical_record_chart", schema = "mrdops")
class MedicalRecordChart(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "encounter_id") var encounterId: UUID? = null,
  @Column(name = "admission_id") var admissionId: UUID? = null,
  @Column(name = "mr_number", nullable = false, length = 80) var mrNumber: String,
  @Column(name = "status", nullable = false, length = 20) var status: String = "ACTIVE",
  @Column(name = "location", length = 200) var location: String? = null,
  @Column(name = "received_at", nullable = false) var receivedAt: Instant = Instant.now(),
  @Column(name = "archived_at") var archivedAt: Instant? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

/** Request by a patient/relative/court to release medical records, with fee and copies. */
@Entity
@Table(name = "record_release", schema = "mrdops")
class RecordRelease(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "chart_id") var chartId: UUID? = null,
  @Column(name = "requester_name", nullable = false, length = 200) var requesterName: String,
  @Column(name = "requester_relation", length = 120) var requesterRelation: String? = null,
  @Column(name = "purpose") var purpose: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "REQUESTED",
  @Column(name = "requested_at", nullable = false) var requestedAt: Instant = Instant.now(),
  @Column(name = "approved_by") var approvedBy: UUID? = null,
  @Column(name = "released_at") var releasedAt: Instant? = null,
  @Column(name = "copies") var copies: Int? = null,
  @Column(name = "fee_inr", precision = 12, scale = 2) var feeInr: BigDecimal? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

/** Medical certificate issued under Indian medical practice / statutory leave rules. */
@Entity
@Table(name = "medical_certificate", schema = "mrdops")
class MedicalCertificate(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "certificate_type", nullable = false, length = 30) var certificateType: String,
  @Column(name = "certificate_number", nullable = false, length = 80) var certificateNumber: String,
  @Column(name = "issued_at", nullable = false) var issuedAt: Instant = Instant.now(),
  @Column(name = "issued_by") var issuedBy: UUID? = null,
  @Column(name = "valid_from") var validFrom: LocalDate? = null,
  @Column(name = "valid_to") var validTo: LocalDate? = null,
  @Column(name = "content") var content: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "ISSUED",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

/** Court summons for medical records / medico-legal testimony with due-date tracking. */
@Entity
@Table(name = "court_summons", schema = "mrdops")
class CourtSummons(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "chart_id") var chartId: UUID? = null,
  @Column(name = "case_number", nullable = false, length = 120) var caseNumber: String,
  @Column(name = "court_name", nullable = false, length = 200) var courtName: String,
  @Column(name = "received_date", nullable = false) var receivedDate: LocalDate = LocalDate.now(),
  @Column(name = "due_date") var dueDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "RECEIVED",
  @Column(name = "submitted_at") var submittedAt: Instant? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

/** Consent capture with language, surrogate, witness and evidence metadata (incl. DPDP). */
@Entity
@Table(name = "consent_record", schema = "mrdops")
class ConsentRecord(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "encounter_id") var encounterId: UUID? = null,
  @Column(name = "consent_type", nullable = false, length = 30) var consentType: String,
  @Column(name = "language_code", nullable = false, length = 10) var languageCode: String = "en",
  @Column(name = "status", nullable = false, length = 20) var status: String = "PENDING",
  @Column(name = "consented_by", length = 200) var consentedBy: String? = null,
  @Column(name = "witness_name", length = 200) var witnessName: String? = null,
  @Column(name = "surrogate_relation", length = 120) var surrogateRelation: String? = null,
  @Column(name = "evidence_type", length = 20) var evidenceType: String? = null,
  @Column(name = "evidence_reference", length = 400) var evidenceReference: String? = null,
  @Column(name = "signed_at") var signedAt: Instant? = null,
  @Column(name = "expires_at") var expiresAt: Instant? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()
