package com.squamed.core.dialysis.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "machine_flowsheet", schema = "dialysis")
class DialysisMachineFlowsheet(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "session_id", nullable = false) var sessionId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "recorded_at", nullable = false) var recordedAt: Instant = Instant.now(),
  @Column(name = "blood_flow_ml_min") var bloodFlowMlMin: Int? = null,
  @Column(name = "dialysate_flow_ml_min") var dialysateFlowMlMin: Int? = null,
  @Column(name = "arterial_pressure") var arterialPressure: Int? = null,
  @Column(name = "venous_pressure") var venousPressure: Int? = null,
  @Column(name = "tmp_mmhg") var tmpMmhg: Int? = null,
  @Column(name = "uf_removed_ml") var ufRemovedMl: Int? = null,
  @Column(name = "conductivity") var conductivity: Double? = null,
  @Column(name = "dialysate_temp_c") var dialysateTempC: Double? = null,
  @Column(name = "alarms", length = 200) var alarms: String? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "dialyzer_reuse", schema = "dialysis")
class DialyzerReuse(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "session_id") var sessionId: UUID? = null,
  @Column(name = "patient_id") var patientId: UUID? = null,
  @Column(name = "dialyzer_serial", nullable = false, length = 80) var dialyzerSerial: String,
  @Column(name = "reuse_number", nullable = false) var reuseNumber: Int = 1,
  @Column(name = "reuse_date", nullable = false) var reuseDate: LocalDate = LocalDate.now(),
  @Column(name = "disinfectant", length = 60) var disinfectant: String? = null,
  @Column(name = "residual_test_result", length = 60) var residualTestResult: String? = null,
  @Column(name = "passed", nullable = false) var passed: Boolean = true,
  @Column(name = "performed_by") var performedBy: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "water_quality_log", schema = "dialysis")
class DialysisWaterQualityLog(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "log_date", nullable = false) var logDate: LocalDate = LocalDate.now(),
  @Column(name = "sample_point", nullable = false, length = 80) var samplePoint: String,
  @Column(name = "test_type", nullable = false, length = 60) var testType: String,
  @Column(name = "result_value") var resultValue: Double? = null,
  @Column(name = "unit", length = 20) var unit: String? = null,
  @Column(name = "limit_value") var limitValue: Double? = null,
  @Column(name = "passed", nullable = false) var passed: Boolean = true,
  @Column(name = "action_taken") var actionTaken: String? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "anemia_tracking", schema = "dialysis")
class DialysisAnemiaTracking(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "recorded_date", nullable = false) var recordedDate: LocalDate = LocalDate.now(),
  @Column(name = "hemoglobin") var hemoglobin: Double? = null,
  @Column(name = "hematocrit") var hematocrit: Double? = null,
  @Column(name = "ferritin") var ferritin: Double? = null,
  @Column(name = "tsat") var tsat: Double? = null,
  @Column(name = "esa_dose", length = 80) var esaDose: String? = null,
  @Column(name = "iron_dose", length = 80) var ironDose: String? = null,
  @Column(name = "transfusion_required", nullable = false) var transfusionRequired: Boolean = false,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "vascular_access", schema = "dialysis")
class DialysisVascularAccess(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "access_type", nullable = false, length = 40) var accessType: String,
  @Column(name = "site", length = 80) var site: String? = null,
  @Column(name = "insertion_date") var insertionDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "active",
  @Column(name = "last_cannulation_date") var lastCannulationDate: LocalDate? = null,
  @Column(name = "complications") var complications: String? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
) : BaseEntity()
