package com.squamed.core.opdflow.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "opd_visit", schema = "opdflow")
class OpdVisit(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "doctor_id")
  var doctorId: UUID? = null,
  @Column(name = "visit_date", nullable = false)
  var visitDate: LocalDate,
  @Column(name = "token_no", length = 40)
  var tokenNo: String? = null,
  @Column(name = "chief_complaint", columnDefinition = "text")
  var chiefComplaint: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "WAITING",
  @Column(name = "started_at")
  var startedAt: Instant? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "opd_note", schema = "opdflow")
class OpdNote(
  hospitalId: UUID,
  @Column(name = "visit_id")
  var visitId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "subjective", columnDefinition = "text")
  var subjective: String? = null,
  @Column(name = "objective", columnDefinition = "text")
  var objective: String? = null,
  @Column(name = "assessment", columnDefinition = "text")
  var assessment: String? = null,
  @Column(name = "plan", columnDefinition = "text")
  var plan: String? = null,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "signed_by")
  var signedBy: UUID? = null,
  @Column(name = "signed_at")
  var signedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "opd_order", schema = "opdflow")
class OpdOrder(
  hospitalId: UUID,
  @Column(name = "visit_id")
  var visitId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "order_type", nullable = false, length = 20)
  var orderType: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "details", columnDefinition = "text")
  var details: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ORDERED",
  @Column(name = "ordered_at", nullable = false)
  var orderedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "opd_result_link", schema = "opdflow")
class OpdResultLink(
  hospitalId: UUID,
  @Column(name = "visit_id")
  var visitId: UUID? = null,
  @Column(name = "order_id")
  var orderId: UUID? = null,
  @Column(name = "result_summary", columnDefinition = "text")
  var resultSummary: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "reviewed_by")
  var reviewedBy: UUID? = null,
  @Column(name = "reviewed_at")
  var reviewedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "opd_prescription", schema = "opdflow")
class OpdPrescription(
  hospitalId: UUID,
  @Column(name = "visit_id")
  var visitId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "drug_name", nullable = false, length = 200)
  var drugName: String,
  @Column(name = "dose", length = 80)
  var dose: String? = null,
  @Column(name = "frequency", length = 80)
  var frequency: String? = null,
  @Column(name = "duration_days")
  var durationDays: Int? = null,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ISSUED",
  @Column(name = "issued_at", nullable = false)
  var issuedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "opd_followup", schema = "opdflow")
class OpdFollowup(
  hospitalId: UUID,
  @Column(name = "visit_id")
  var visitId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "follow_up_date")
  var followUpDate: LocalDate? = null,
  @Column(name = "instructions", columnDefinition = "text")
  var instructions: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
) : HospitalScopedEntity(hospitalId)
