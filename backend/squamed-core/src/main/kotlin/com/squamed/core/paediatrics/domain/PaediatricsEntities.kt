package com.squamed.core.paediatrics.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "opd_visit", schema = "paediatrics")
class PaediatricOpdVisit(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "encounter_id") var encounterId: UUID? = null,
  @Column(name = "visit_date", nullable = false) var visitDate: LocalDate = LocalDate.now(),
  @Column(name = "age_months") var ageMonths: Int? = null,
  @Column(name = "weight_kg") var weightKg: Double? = null,
  @Column(name = "height_cm") var heightCm: Double? = null,
  @Column(name = "head_circumference_cm") var headCircumferenceCm: Double? = null,
  @Column(name = "bmi") var bmi: Double? = null,
  @Column(name = "weight_for_age_percentile") var weightForAgePercentile: Double? = null,
  @Column(name = "height_for_age_percentile") var heightForAgePercentile: Double? = null,
  @Column(name = "bmi_percentile") var bmiPercentile: Double? = null,
  @Column(name = "growth_status", length = 30) var growthStatus: String? = null,
  @Column(name = "immunisation_summary") var immunisationSummary: String? = null,
  @Column(name = "chief_complaint") var chiefComplaint: String? = null,
  @Column(name = "diagnosis") var diagnosis: String? = null,
  @Column(name = "treatment_plan") var treatmentPlan: String? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "immunisation_record", schema = "paediatrics")
class ImmunisationRecord(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "vaccine_code", nullable = false, length = 40) var vaccineCode: String,
  @Column(name = "vaccine_name", nullable = false, length = 120) var vaccineName: String,
  @Column(name = "schedule_type", nullable = false, length = 10) var scheduleType: String = "IAP",
  @Column(name = "dose_number", nullable = false) var doseNumber: Int = 1,
  @Column(name = "due_date", nullable = false) var dueDate: LocalDate,
  @Column(name = "administered_date") var administeredDate: LocalDate? = null,
  @Column(name = "batch_number", length = 60) var batchNumber: String? = null,
  @Column(name = "site", length = 40) var site: String? = null,
  @Column(name = "route", length = 30) var route: String? = null,
  @Column(name = "administered_by") var administeredBy: UUID? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "due",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "admission", schema = "paediatrics")
class PaediatricAdmission(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "admission_id") var admissionId: UUID? = null,
  @Column(name = "ward_id") var wardId: UUID? = null,
  @Column(name = "bed_id") var bedId: UUID? = null,
  @Column(name = "admitted_at", nullable = false) var admittedAt: Instant = Instant.now(),
  @Column(name = "reason") var reason: String? = null,
  @Column(name = "diagnosis") var diagnosis: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "admitted",
  @Column(name = "discharged_at") var dischargedAt: Instant? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "newborn_followup", schema = "paediatrics")
class NewbornFollowup(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "mother_patient_id") var motherPatientId: UUID? = null,
  @Column(name = "newborn_record_id") var newbornRecordId: UUID? = null,
  @Column(name = "followup_date", nullable = false) var followupDate: LocalDate = LocalDate.now(),
  @Column(name = "age_days") var ageDays: Int? = null,
  @Column(name = "weight_kg") var weightKg: Double? = null,
  @Column(name = "feeding", length = 60) var feeding: String? = null,
  @Column(name = "jaundice", length = 60) var jaundice: String? = null,
  @Column(name = "temperature") var temperature: Double? = null,
  @Column(name = "complications") var complications: String? = null,
  @Column(name = "immunisation_notes") var immunisationNotes: String? = null,
  @Column(name = "next_followup_date") var nextFollowupDate: LocalDate? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
) : BaseEntity()
