package com.squamed.core.paedplus.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "picu_admission", schema = "paedplus")
class PaedPlusPicuAdmission(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "weight_kg", precision = 5, scale = 2)
  var weightKg: BigDecimal? = null,
  @Column(name = "picu_level", nullable = false, length = 10)
  var picuLevel: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ADMITTED",
  @Column(name = "admitted_at", nullable = false)
  var admittedAt: Instant = Instant.now(),
  @Column(name = "discharged_at")
  var dischargedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "imnci_case", schema = "paedplus")
class PaedPlusImnciCase(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "age_months", nullable = false)
  var ageMonths: Int,
  @Column(name = "danger_signs", columnDefinition = "text")
  var dangerSigns: String? = null,
  @Column(name = "classification", length = 160)
  var classification: String? = null,
  @Column(name = "treatment", columnDefinition = "text")
  var treatment: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPLETED",
  @Column(name = "assessed_at", nullable = false)
  var assessedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "sam_mam_case", schema = "paedplus")
class PaedPlusSamMamCase(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "weight_for_height", length = 80)
  var weightForHeight: String? = null,
  @Column(name = "grade", nullable = false, length = 10)
  var grade: String,
  @Column(name = "appetite_test", length = 80)
  var appetiteTest: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ENROLLED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ors_zinc_record", schema = "paedplus")
class PaedPlusOrsZincRecord(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "dehydration", length = 80)
  var dehydration: String? = null,
  @Column(name = "ors_given", nullable = false)
  var orsGiven: Boolean = true,
  @Column(name = "zinc_given", nullable = false)
  var zincGiven: Boolean = true,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "GIVEN",
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "vitamin_a_deworming", schema = "paedplus")
class PaedPlusVitaminADeworming(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "dose_type", nullable = false, length = 20)
  var doseType: String,
  @Column(name = "dose", length = 80)
  var dose: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DUE",
  @Column(name = "administered_at")
  var administeredAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "uip_schedule", schema = "paedplus")
class PaedPlusUipSchedule(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "vaccine_code", nullable = false, length = 60)
  var vaccineCode: String,
  @Column(name = "due_date", nullable = false)
  var dueDate: LocalDate,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DUE",
  @Column(name = "administered_at")
  var administeredAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "aefi_report", schema = "paedplus")
class PaedPlusAefiReport(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "vaccine_code", nullable = false, length = 60)
  var vaccineCode: String,
  @Column(name = "reaction", columnDefinition = "text")
  var reaction: String? = null,
  @Column(name = "severity", nullable = false, length = 40)
  var severity: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REPORTED",
  @Column(name = "reviewed_by")
  var reviewedBy: UUID? = null,
  @Column(name = "reviewed_at")
  var reviewedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "growth_measurement", schema = "paedplus")
class PaedPlusGrowthMeasurement(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "age_months", nullable = false)
  var ageMonths: Int,
  @Column(name = "weight_kg", nullable = false, precision = 5, scale = 2)
  var weightKg: BigDecimal,
  @Column(name = "height_cm", precision = 5, scale = 2)
  var heightCm: BigDecimal? = null,
  @Column(name = "muac_cm", precision = 4, scale = 1)
  var muacCm: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "paediatric_dose_order", schema = "paedplus")
class PaedPlusPaediatricDoseOrder(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "drug_name", nullable = false, length = 200)
  var drugName: String,
  @Column(name = "weight_kg", nullable = false, precision = 5, scale = 2)
  var weightKg: BigDecimal,
  @Column(name = "calculated_dose", length = 120)
  var calculatedDose: String? = null,
  @Column(name = "max_dose", length = 120)
  var maxDose: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "CHECKED",
  @Column(name = "checked_by")
  var checkedBy: UUID? = null,
  @Column(name = "checked_at")
  var checkedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "school_health_screening", schema = "paedplus")
class PaedPlusSchoolHealthScreening(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "school_name", length = 200)
  var schoolName: String? = null,
  @Column(name = "screening_type", nullable = false, length = 80)
  var screeningType: String,
  @Column(name = "result", length = 200)
  var result: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SCREENED",
  @Column(name = "screened_at", nullable = false)
  var screenedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
