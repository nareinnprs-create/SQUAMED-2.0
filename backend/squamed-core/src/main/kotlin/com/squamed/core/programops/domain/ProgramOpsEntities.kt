package com.squamed.core.programops.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "immunization_record", schema = "programops")
class ImmunizationRecord(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "vaccine_code", nullable = false, length = 60) var vaccineCode: String,
  @Column(name = "vaccine_name", nullable = false, length = 160) var vaccineName: String,
  @Column(name = "dose_number", nullable = false) var doseNumber: Int = 1,
  @Column(name = "administered_date") var administeredDate: LocalDate? = null,
  @Column(name = "batch_number", length = 120) var batchNumber: String? = null,
  @Column(name = "administered_by") var administeredBy: UUID? = null,
  @Column(name = "next_due_date") var nextDueDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "DUE",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "program_followup_task", schema = "programops")
class ProgramFollowupTask(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "program_code", nullable = false, length = 30) var programCode: String,
  @Column(name = "task_type", nullable = false, length = 20) var taskType: String,
  @Column(name = "due_date") var dueDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "OPEN",
  @Column(name = "assigned_to") var assignedTo: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ntep_treatment", schema = "programops")
class NtepTreatment(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "nikshay_reference", length = 120) var nikshayReference: String? = null,
  @Column(name = "regimen", nullable = false, length = 20) var regimen: String,
  @Column(name = "phase", nullable = false, length = 20) var phase: String,
  @Column(name = "start_date", nullable = false) var startDate: LocalDate = LocalDate.now(),
  @Column(name = "planned_end_date") var plannedEndDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 30) var status: String = "ON_TREATMENT",
  @Column(name = "adherence_pct") var adherencePct: Int? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ncd_screening", schema = "programops")
class NcdScreening(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "condition", nullable = false, length = 20) var condition: String,
  @Column(name = "screening_date", nullable = false) var screeningDate: LocalDate = LocalDate.now(),
  @Column(name = "bp_sys") var bpSys: Int? = null,
  @Column(name = "bp_dia") var bpDia: Int? = null,
  @Column(name = "blood_sugar_mg_dl") var bloodSugarMgDl: Int? = null,
  @Column(name = "risk_level", nullable = false, length = 20) var riskLevel: String = "LOW",
  @Column(name = "referred", nullable = false) var referred: Boolean = false,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "tele_manas_referral", schema = "programops")
class TeleManasReferral(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "reason") var reason: String? = null,
  @Column(name = "risk_assessment", nullable = false, length = 20) var riskAssessment: String = "LOW",
  @Column(name = "referred_at", nullable = false) var referredAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20) var status: String = "REFERRED",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "sickle_thalassemia_followup", schema = "programops")
class SickleThalassemiaFollowup(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "condition", nullable = false, length = 20) var condition: String,
  @Column(name = "visit_date", nullable = false) var visitDate: LocalDate = LocalDate.now(),
  @Column(name = "hemoglobin_g_dl") var hemoglobinGDl: Double? = null,
  @Column(name = "transfusion_required", nullable = false) var transfusionRequired: Boolean = false,
  @Column(name = "hydroxyurea", nullable = false) var hydroxyurea: Boolean = false,
  @Column(name = "pain_crisis", nullable = false) var painCrisis: Boolean = false,
  @Column(name = "status", nullable = false, length = 20) var status: String = "STABLE",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()
