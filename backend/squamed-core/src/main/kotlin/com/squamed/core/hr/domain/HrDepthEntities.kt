package com.squamed.core.hr.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "statutory_setting", schema = "hr")
class StatutorySetting(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "state", nullable = false, length = 100)
  var state: String = "DEFAULT",
  @Column(name = "pf_rate", nullable = false, precision = 5, scale = 2)
  var pfRate: BigDecimal = BigDecimal("12.00"),
  @Column(name = "pf_wage_ceiling", nullable = false, precision = 12, scale = 2)
  var pfWageCeiling: BigDecimal = BigDecimal("15000.00"),
  @Column(name = "esi_rate_employee", nullable = false, precision = 5, scale = 2)
  var esiRateEmployee: BigDecimal = BigDecimal("0.75"),
  @Column(name = "esi_rate_employer", nullable = false, precision = 5, scale = 2)
  var esiRateEmployer: BigDecimal = BigDecimal("3.25"),
  @Column(name = "esi_wage_limit", nullable = false, precision = 12, scale = 2)
  var esiWageLimit: BigDecimal = BigDecimal("21000.00"),
  @Column(name = "pt_amount", nullable = false, precision = 10, scale = 2)
  var ptAmount: BigDecimal = BigDecimal("200.00"),
  @Column(name = "pt_threshold", nullable = false, precision = 12, scale = 2)
  var ptThreshold: BigDecimal = BigDecimal("15000.00"),
  @Column(name = "effective_from", nullable = false)
  var effectiveFrom: LocalDate = LocalDate.now(),
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
) : BaseEntity()

@Entity
@Table(name = "payroll_run", schema = "hr")
class PayrollRun(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "period_start", nullable = false)
  var periodStart: LocalDate,
  @Column(name = "period_end", nullable = false)
  var periodEnd: LocalDate,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "total_gross", nullable = false, precision = 14, scale = 2)
  var totalGross: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total_deductions", nullable = false, precision = 14, scale = 2)
  var totalDeductions: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total_net", nullable = false, precision = 14, scale = 2)
  var totalNet: BigDecimal = BigDecimal.ZERO,
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
  @Column(name = "paid_at")
  var paidAt: Instant? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "payroll_line", schema = "hr")
class PayrollLine(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "payroll_run_id", nullable = false)
  var payrollRunId: UUID,
  @Column(name = "employee_id", nullable = false)
  var employeeId: UUID,
  @Column(name = "basic", nullable = false, precision = 12, scale = 2)
  var basic: BigDecimal = BigDecimal.ZERO,
  @Column(name = "allowances", nullable = false, precision = 12, scale = 2)
  var allowances: BigDecimal = BigDecimal.ZERO,
  @Column(name = "gross", nullable = false, precision = 12, scale = 2)
  var gross: BigDecimal = BigDecimal.ZERO,
  @Column(name = "pf_employee", nullable = false, precision = 12, scale = 2)
  var pfEmployee: BigDecimal = BigDecimal.ZERO,
  @Column(name = "pf_employer", nullable = false, precision = 12, scale = 2)
  var pfEmployer: BigDecimal = BigDecimal.ZERO,
  @Column(name = "esi_employee", nullable = false, precision = 12, scale = 2)
  var esiEmployee: BigDecimal = BigDecimal.ZERO,
  @Column(name = "esi_employer", nullable = false, precision = 12, scale = 2)
  var esiEmployer: BigDecimal = BigDecimal.ZERO,
  @Column(name = "professional_tax", nullable = false, precision = 12, scale = 2)
  var professionalTax: BigDecimal = BigDecimal.ZERO,
  @Column(name = "tds", nullable = false, precision = 12, scale = 2)
  var tds: BigDecimal = BigDecimal.ZERO,
  @Column(name = "other_deductions", nullable = false, precision = 12, scale = 2)
  var otherDeductions: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total_deductions", nullable = false, precision = 12, scale = 2)
  var totalDeductions: BigDecimal = BigDecimal.ZERO,
  @Column(name = "net_pay", nullable = false, precision = 12, scale = 2)
  var netPay: BigDecimal = BigDecimal.ZERO,
  @Column(name = "days_present", nullable = false)
  var daysPresent: Int = 0,
  @Column(name = "days_absent", nullable = false)
  var daysAbsent: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : BaseEntity()

@Entity
@Table(name = "biometric_punch", schema = "hr")
class BiometricPunch(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "device_id", nullable = false, length = 100)
  var deviceId: String,
  @Column(name = "employee_id", nullable = false)
  var employeeId: UUID,
  @Column(name = "biometric_id", length = 120)
  var biometricId: String? = null,
  @Column(name = "punched_at", nullable = false)
  var punchedAt: Instant,
  @Column(name = "direction", nullable = false, length = 10)
  var direction: String = "IN",
  @Column(name = "source", nullable = false, length = 30)
  var source: String = "BIOMETRIC",
  @Column(name = "raw_payload", length = 1000)
  var rawPayload: String? = null,
  @Column(name = "processed", nullable = false)
  var processed: Boolean = false,
  @Column(name = "attendance_id")
  var attendanceId: UUID? = null,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "privilege", schema = "hr")
class Privilege(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "employee_id", nullable = false)
  var employeeId: UUID,
  @Column(name = "privilege_code", nullable = false, length = 80)
  var privilegeCode: String,
  @Column(name = "privilege_name", nullable = false, length = 200)
  var privilegeName: String,
  @Column(name = "scope", length = 200)
  var scope: String? = null,
  @Column(name = "department", length = 100)
  var department: String? = null,
  @Column(name = "granted_on")
  var grantedOn: LocalDate? = null,
  @Column(name = "expires_on")
  var expiresOn: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "requested_by")
  var requestedBy: UUID? = null,
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
  @Column(name = "evidence_ref", length = 200)
  var evidenceRef: String? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "training_program", schema = "hr")
class TrainingProgram(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "title", nullable = false, length = 240)
  var title: String,
  @Column(name = "category", length = 100)
  var category: String? = null,
  @Column(name = "mandatory", nullable = false)
  var mandatory: Boolean = false,
  @Column(name = "description", length = 1000)
  var description: String? = null,
  @Column(name = "duration_hours", nullable = false, precision = 6, scale = 2)
  var durationHours: BigDecimal = BigDecimal("1.00"),
  @Column(name = "provider", length = 160)
  var provider: String? = null,
  @Column(name = "valid_for_months")
  var validForMonths: Int? = null,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
) : BaseEntity()

@Entity
@Table(name = "training_assignment", schema = "hr")
class TrainingAssignment(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "program_id", nullable = false)
  var programId: UUID,
  @Column(name = "employee_id", nullable = false)
  var employeeId: UUID,
  @Column(name = "assigned_on", nullable = false)
  var assignedOn: LocalDate = LocalDate.now(),
  @Column(name = "due_on")
  var dueOn: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ASSIGNED",
  @Column(name = "completed_on")
  var completedOn: LocalDate? = null,
  @Column(name = "score", precision = 5, scale = 2)
  var score: BigDecimal? = null,
  @Column(name = "certificate_ref", length = 160)
  var certificateRef: String? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "appraisal", schema = "hr")
class Appraisal(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "employee_id", nullable = false)
  var employeeId: UUID,
  @Column(name = "reviewer_id")
  var reviewerId: UUID? = null,
  @Column(name = "period_label", nullable = false, length = 100)
  var periodLabel: String,
  @Column(name = "period_start")
  var periodStart: LocalDate? = null,
  @Column(name = "period_end")
  var periodEnd: LocalDate? = null,
  @Column(name = "goals_score", precision = 5, scale = 2)
  var goalsScore: BigDecimal? = null,
  @Column(name = "competency_score", precision = 5, scale = 2)
  var competencyScore: BigDecimal? = null,
  @Column(name = "behaviour_score", precision = 5, scale = 2)
  var behaviourScore: BigDecimal? = null,
  @Column(name = "overall_score", precision = 5, scale = 2)
  var overallScore: BigDecimal? = null,
  @Column(name = "strengths", length = 1000)
  var strengths: String? = null,
  @Column(name = "improvements", length = 1000)
  var improvements: String? = null,
  @Column(name = "comments", length = 1000)
  var comments: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
  @Column(name = "reviewed_at")
  var reviewedAt: Instant? = null,
  @Column(name = "acknowledged_at")
  var acknowledgedAt: Instant? = null,
) : BaseEntity()
