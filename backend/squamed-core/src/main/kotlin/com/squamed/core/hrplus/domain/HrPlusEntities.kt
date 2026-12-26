package com.squamed.core.hrplus.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "duty_roster", schema = "hrplus")
class HrPlusDutyRoster(
  hospitalId: UUID,
  @Column(name = "staff_id")
  var staffId: UUID? = null,
  @Column(name = "staff_name", nullable = false, length = 160)
  var staffName: String,
  @Column(name = "department", nullable = false, length = 120)
  var department: String,
  @Column(name = "role_code", length = 40)
  var roleCode: String? = null,
  @Column(name = "shift_date", nullable = false)
  var shiftDate: LocalDate,
  @Column(name = "shift_code", nullable = false, length = 20)
  var shiftCode: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "duty_hours_log", schema = "hrplus")
class HrPlusDutyHoursLog(
  hospitalId: UUID,
  @Column(name = "staff_id")
  var staffId: UUID? = null,
  @Column(name = "staff_name", nullable = false, length = 160)
  var staffName: String,
  @Column(name = "work_date", nullable = false)
  var workDate: LocalDate,
  @Column(name = "hours_worked", nullable = false, precision = 5, scale = 2)
  var hoursWorked: BigDecimal,
  @Column(name = "overtime_hours", nullable = false, precision = 5, scale = 2)
  var overtimeHours: BigDecimal = BigDecimal.ZERO,
  @Column(name = "night_shift", nullable = false)
  var nightShift: Boolean = false,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "credentialing_record", schema = "hrplus")
class HrPlusCredentialingRecord(
  hospitalId: UUID,
  @Column(name = "staff_id")
  var staffId: UUID? = null,
  @Column(name = "staff_name", nullable = false, length = 160)
  var staffName: String,
  @Column(name = "council_reg_no", length = 80)
  var councilRegNo: String? = null,
  @Column(name = "qualification", length = 160)
  var qualification: String? = null,
  @Column(name = "specialty", length = 120)
  var specialty: String? = null,
  @Column(name = "privileges", columnDefinition = "text")
  var privileges: String? = null,
  @Column(name = "valid_until")
  var validUntil: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "verified_by")
  var verifiedBy: UUID? = null,
  @Column(name = "verified_at")
  var verifiedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "training_record", schema = "hrplus")
class HrPlusTrainingRecord(
  hospitalId: UUID,
  @Column(name = "staff_id")
  var staffId: UUID? = null,
  @Column(name = "staff_name", nullable = false, length = 160)
  var staffName: String,
  @Column(name = "course_name", nullable = false, length = 200)
  var courseName: String,
  @Column(name = "category", length = 80)
  var category: String? = null,
  @Column(name = "completed_on")
  var completedOn: LocalDate? = null,
  @Column(name = "score_pct")
  var scorePct: Int? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ENROLLED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "employee_health_record", schema = "hrplus")
class HrPlusEmployeeHealthRecord(
  hospitalId: UUID,
  @Column(name = "staff_id")
  var staffId: UUID? = null,
  @Column(name = "staff_name", nullable = false, length = 160)
  var staffName: String,
  @Column(name = "record_type", nullable = false, length = 20)
  var recordType: String,
  @Column(name = "details", columnDefinition = "text")
  var details: String? = null,
  @Column(name = "due_date")
  var dueDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "cleared_by")
  var clearedBy: UUID? = null,
  @Column(name = "cleared_at")
  var clearedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "biometric_attendance", schema = "hrplus")
class HrPlusBiometricAttendance(
  hospitalId: UUID,
  @Column(name = "staff_id")
  var staffId: UUID? = null,
  @Column(name = "staff_name", nullable = false, length = 160)
  var staffName: String,
  @Column(name = "punch_in", nullable = false)
  var punchIn: Instant,
  @Column(name = "punch_out")
  var punchOut: Instant? = null,
  @Column(name = "device_code", length = 60)
  var deviceCode: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PRESENT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "payroll_run", schema = "hrplus")
class HrPlusPayrollRun(
  hospitalId: UUID,
  @Column(name = "period_month", nullable = false, length = 7)
  var periodMonth: String,
  @Column(name = "total_gross_inr", nullable = false, precision = 14, scale = 2)
  var totalGrossInr: BigDecimal,
  @Column(name = "total_pf_inr", nullable = false, precision = 14, scale = 2)
  var totalPfInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total_esi_inr", nullable = false, precision = 14, scale = 2)
  var totalEsiInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total_pt_inr", nullable = false, precision = 14, scale = 2)
  var totalPtInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total_tds_inr", nullable = false, precision = 14, scale = 2)
  var totalTdsInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
