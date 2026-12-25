package com.squamed.core.dialysisops.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "dialysis_session", schema = "dialysisops")
class DialysisOpsSession(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "admission_id") var admissionId: UUID? = null,
  @Column(name = "session_date", nullable = false) var sessionDate: LocalDate = LocalDate.now(),
  @Column(name = "shift", nullable = false, length = 20) var shift: String,
  @Column(name = "pre_weight_kg") var preWeightKg: Double? = null,
  @Column(name = "post_weight_kg") var postWeightKg: Double? = null,
  @Column(name = "pre_bp_sys") var preBpSys: Int? = null,
  @Column(name = "pre_bp_dia") var preBpDia: Int? = null,
  @Column(name = "post_bp_sys") var postBpSys: Int? = null,
  @Column(name = "post_bp_dia") var postBpDia: Int? = null,
  @Column(name = "uf_goal_ml") var ufGoalMl: Int? = null,
  @Column(name = "uf_achieved_ml") var ufAchievedMl: Int? = null,
  @Column(name = "blood_flow_ml_min") var bloodFlowMlMin: Int? = null,
  @Column(name = "dialysate_flow_ml_min") var dialysateFlowMlMin: Int? = null,
  @Column(name = "duration_min") var durationMin: Int? = null,
  @Column(name = "access_type", nullable = false, length = 20) var accessType: String,
  @Column(name = "dialyzer_reuse_count") var dialyzerReuseCount: Int? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "SCHEDULED",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "dialysis_prescription", schema = "dialysisops")
class DialysisOpsPrescription(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "dry_weight_kg") var dryWeightKg: Double? = null,
  @Column(name = "dialysate_potassium") var dialysatePotassium: Double? = null,
  @Column(name = "dialysate_calcium") var dialysateCalcium: Double? = null,
  @Column(name = "dialysate_bicarbonate") var dialysateBicarbonate: Double? = null,
  @Column(name = "blood_flow_ml_min") var bloodFlowMlMin: Int? = null,
  @Column(name = "duration_min") var durationMin: Int? = null,
  @Column(name = "dialyzer_type", length = 100) var dialyzerType: String? = null,
  @Column(name = "target_uf_ml") var targetUfMl: Int? = null,
  @Column(name = "active", nullable = false) var active: Boolean = true,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "dialysis_water_quality", schema = "dialysisops")
class DialysisWaterQuality(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "test_date", nullable = false) var testDate: LocalDate = LocalDate.now(),
  @Column(name = "sample_point", nullable = false, length = 120) var samplePoint: String,
  @Column(name = "total_chlorine_mg_l") var totalChlorineMgL: Double? = null,
  @Column(name = "hardness_mg_l") var hardnessMgL: Double? = null,
  @Column(name = "bacterial_cfu_ml") var bacterialCfuMl: Double? = null,
  @Column(name = "endotoxin_eu_ml") var endotoxinEuMl: Double? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "PENDING",
  @Column(name = "action_taken") var actionTaken: String? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "dialysis_access", schema = "dialysisops")
class DialysisAccess(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "access_type", nullable = false, length = 20) var accessType: String,
  @Column(name = "site", length = 120) var site: String? = null,
  @Column(name = "created_date", nullable = false) var createdDate: LocalDate = LocalDate.now(),
  @Column(name = "status", nullable = false, length = 20) var status: String = "ACTIVE",
  @Column(name = "last_cannulation_date") var lastCannulationDate: LocalDate? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "dialysis_lab", schema = "dialysisops")
class DialysisLab(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "session_id") var sessionId: UUID? = null,
  @Column(name = "test_date", nullable = false) var testDate: LocalDate = LocalDate.now(),
  @Column(name = "hemoglobin_g_dl") var hemoglobinGDl: Double? = null,
  @Column(name = "potassium_meq_l") var potassiumMeqL: Double? = null,
  @Column(name = "creatinine_mg_dl") var creatinineMgDl: Double? = null,
  @Column(name = "urea_mg_dl") var ureaMgDl: Double? = null,
  @Column(name = "albumin_g_dl") var albuminGDl: Double? = null,
  @Column(name = "calcium_mg_dl") var calciumMgDl: Double? = null,
  @Column(name = "phosphorus_mg_dl") var phosphorusMgDl: Double? = null,
  @Column(name = "pth_pg_ml") var pthPgMl: Double? = null,
  @Column(name = "epo_dose", length = 100) var epoDose: String? = null,
  @Column(name = "iron_dose", length = 100) var ironDose: String? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()
