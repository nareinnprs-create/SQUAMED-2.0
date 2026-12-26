package com.squamed.core.adtops.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "adt_admission", schema = "adtops")
class AdtAdmission(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "encounter_id")
  var encounterId: UUID? = null,
  @Column(name = "admission_type", nullable = false, length = 30)
  var admissionType: String,
  @Column(name = "ward", length = 80)
  var ward: String? = null,
  @Column(name = "bed_code", length = 40)
  var bedCode: String? = null,
  @Column(name = "admitting_doctor", length = 160)
  var admittingDoctor: String? = null,
  @Column(name = "reason", columnDefinition = "text")
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ADMITTED",
  @Column(name = "admitted_at", nullable = false)
  var admittedAt: Instant = Instant.now(),
  @Column(name = "expected_discharge_at")
  var expectedDischargeAt: Instant? = null,
  @Column(name = "discharged_at")
  var dischargedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "bed_reservation", schema = "adtops")
class AdtBedReservation(
  hospitalId: UUID,
  @Column(name = "bed_code", nullable = false, length = 40)
  var bedCode: String,
  @Column(name = "ward", nullable = false, length = 80)
  var ward: String,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "reserved_for", length = 160)
  var reservedFor: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "HELD",
  @Column(name = "starts_at", nullable = false)
  var startsAt: Instant = Instant.now(),
  @Column(name = "ends_at")
  var endsAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "transfer_request", schema = "adtops")
class AdtTransferRequest(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "from_ward", nullable = false, length = 80)
  var fromWard: String,
  @Column(name = "from_bed", nullable = false, length = 40)
  var fromBed: String,
  @Column(name = "to_ward", nullable = false, length = 80)
  var toWard: String,
  @Column(name = "to_bed", nullable = false, length = 40)
  var toBed: String,
  @Column(name = "reason", columnDefinition = "text")
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "requested_at", nullable = false)
  var requestedAt: Instant = Instant.now(),
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "discharge_plan", schema = "adtops")
class AdtDischargePlan(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "admission_id")
  var admissionId: UUID? = null,
  @Column(name = "planned_date", nullable = false)
  var plannedDate: LocalDate,
  @Column(name = "discharge_type", nullable = false, length = 30)
  var dischargeType: String,
  @Column(name = "summary", columnDefinition = "text")
  var summary: String? = null,
  @Column(name = "medications", columnDefinition = "text")
  var medications: String? = null,
  @Column(name = "follow_up_date")
  var followUpDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "discharge_summary", schema = "adtops")
class AdtDischargeSummary(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "admission_id")
  var admissionId: UUID? = null,
  @Column(name = "diagnosis", columnDefinition = "text")
  var diagnosis: String? = null,
  @Column(name = "course", columnDefinition = "text")
  var course: String? = null,
  @Column(name = "discharge_condition", length = 200)
  var dischargeCondition: String? = null,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "finalized_by")
  var finalizedBy: UUID? = null,
  @Column(name = "finalized_at")
  var finalizedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "tto_item", schema = "adtops")
class AdtTtoItem(
  hospitalId: UUID,
  @Column(name = "discharge_plan_id", nullable = false)
  var dischargePlanId: UUID,
  @Column(name = "drug_name", nullable = false, length = 160)
  var drugName: String,
  @Column(name = "dose", nullable = false, length = 80)
  var dose: String,
  @Column(name = "frequency", nullable = false, length = 80)
  var frequency: String,
  @Column(name = "duration_days", nullable = false)
  var durationDays: Int,
  @Column(name = "instructions", columnDefinition = "text")
  var instructions: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "birth_death_record", schema = "adtops")
class AdtBirthDeathRecord(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "record_type", nullable = false, length = 10)
  var recordType: String,
  @Column(name = "event_at", nullable = false)
  var eventAt: Instant,
  @Column(name = "certificate_no", length = 80)
  var certificateNo: String? = null,
  @Column(name = "informant", length = 160)
  var informant: String? = null,
  @Column(name = "municipal_reported", nullable = false)
  var municipalReported: Boolean = false,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
) : HospitalScopedEntity(hospitalId)
