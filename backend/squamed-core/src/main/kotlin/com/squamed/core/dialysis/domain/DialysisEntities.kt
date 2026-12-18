package com.squamed.core.dialysis.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "patient_profile", schema = "dialysis")
class DialysisPatientProfile(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "access_type", nullable = false, length = 30) var accessType: String,
  @Column(name = "dry_weight_kg") var dryWeightKg: Double? = null,
  @Column(name = "hepatitis_status", nullable = false, length = 30) var hepatitisStatus: String = "unknown",
  @Column(name = "blood_group", length = 10) var bloodGroup: String? = null,
  @Column(name = "dialysis_start_date") var dialysisStartDate: LocalDate? = null,
  @Column(name = "frequency", length = 30) var frequency: String? = null,
  @Column(name = "target_duration_min") var targetDurationMin: Int? = null,
  @Column(name = "nephrologist_name", length = 255) var nephrologistName: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "active",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "session", schema = "dialysis")
class DialysisSession(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "profile_id") var profileId: UUID? = null,
  @Column(name = "scheduled_start_at", nullable = false) var scheduledStartAt: Instant,
  @Column(name = "shift", length = 20) var shift: String? = null,
  @Column(name = "machine_no", length = 50) var machineNo: String? = null,
  @Column(name = "dialyzer_name", length = 100) var dialyzerName: String? = null,
  @Column(name = "uf_goal_ml") var ufGoalMl: Int? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "scheduled",
  @Column(name = "started_at") var startedAt: Instant? = null,
  @Column(name = "completed_at") var completedAt: Instant? = null,
  @Column(name = "pre_weight_kg") var preWeightKg: Double? = null,
  @Column(name = "post_weight_kg") var postWeightKg: Double? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "session_vitals", schema = "dialysis")
class DialysisSessionVitals(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "session_id", nullable = false) var sessionId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "phase", nullable = false, length = 10) var phase: String,
  @Column(name = "systolic") var systolic: Int? = null,
  @Column(name = "diastolic") var diastolic: Int? = null,
  @Column(name = "pulse") var pulse: Int? = null,
  @Column(name = "temperature_c") var temperatureC: Double? = null,
  @Column(name = "spo2") var spo2: Int? = null,
  @Column(name = "weight_kg") var weightKg: Double? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
  @Column(name = "recorded_at", nullable = false) var recordedAt: Instant = Instant.now(),
) : BaseEntity()

@Entity
@Table(name = "session_prescription", schema = "dialysis")
class DialysisPrescription(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "session_id", nullable = false) var sessionId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "blood_flow_ml_min") var bloodFlowMlMin: Int? = null,
  @Column(name = "dialysate_flow_ml_min") var dialysateFlowMlMin: Int? = null,
  @Column(name = "dialysate_temp_c") var dialysateTempC: Double? = null,
  @Column(name = "dialysate_concentration", length = 50) var dialysateConcentration: String? = null,
  @Column(name = "duration_min") var durationMin: Int? = null,
  @Column(name = "uf_goal_ml") var ufGoalMl: Int? = null,
  @Column(name = "uf_rate_ml_hr") var ufRateMlHr: Double? = null,
  @Column(name = "anticoagulation", length = 50) var anticoagulation: String? = null,
  @Column(name = "heparin_dose_units") var heparinDoseUnits: Int? = null,
  @Column(name = "dialyzer_name", length = 100) var dialyzerName: String? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "prescribed_by") var prescribedBy: UUID? = null,
  @Column(name = "prescribed_at", nullable = false) var prescribedAt: Instant = Instant.now(),
) : BaseEntity()

@Entity
@Table(name = "session_medication", schema = "dialysis")
class DialysisSessionMedication(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "session_id", nullable = false) var sessionId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "drug_name", nullable = false, length = 255) var drugName: String,
  @Column(name = "dose", length = 100) var dose: String? = null,
  @Column(name = "route", length = 30) var route: String? = null,
  @Column(name = "given_at", nullable = false) var givenAt: Instant = Instant.now(),
  @Column(name = "administered_by") var administeredBy: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "session_complication", schema = "dialysis")
class DialysisComplication(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "session_id", nullable = false) var sessionId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "complication_type", nullable = false, length = 50) var complicationType: String,
  @Column(name = "severity", nullable = false, length = 20) var severity: String = "mild",
  @Column(name = "description") var description: String? = null,
  @Column(name = "action_taken") var actionTaken: String? = null,
  @Column(name = "occurred_at", nullable = false) var occurredAt: Instant = Instant.now(),
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "session_consumable", schema = "dialysis")
class DialysisConsumable(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "session_id", nullable = false) var sessionId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "name", nullable = false, length = 255) var name: String,
  @Column(name = "quantity", nullable = false) var quantity: Int = 1,
  @Column(name = "unit_price_inr", precision = 12, scale = 2) var unitPriceInr: BigDecimal? = null,
  @Column(name = "charge_event_id") var chargeEventId: UUID? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
  @Column(name = "recorded_at", nullable = false) var recordedAt: Instant = Instant.now(),
) : BaseEntity()
