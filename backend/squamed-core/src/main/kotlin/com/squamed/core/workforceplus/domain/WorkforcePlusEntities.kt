package com.squamed.core.workforceplus.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "shift_swap_request", schema = "workforceplus")
class WorkforcePlusShiftSwapRequest(
  hospitalId: UUID,
  @Column(name = "requester_name", nullable = false, length = 160)
  var requesterName: String,
  @Column(name = "shift_date", nullable = false)
  var shiftDate: LocalDate,
  @Column(name = "shift_code", nullable = false, length = 40)
  var shiftCode: String,
  @Column(name = "target_staff_name", length = 160)
  var targetStaffName: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "leave_request", schema = "workforceplus")
class WorkforcePlusLeaveRequest(
  hospitalId: UUID,
  @Column(name = "staff_name", nullable = false, length = 160)
  var staffName: String,
  @Column(name = "leave_type", nullable = false, length = 20)
  var leaveType: String,
  @Column(name = "from_date", nullable = false)
  var fromDate: LocalDate,
  @Column(name = "to_date", nullable = false)
  var toDate: LocalDate,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "overtime_record", schema = "workforceplus")
class WorkforcePlusOvertimeRecord(
  hospitalId: UUID,
  @Column(name = "staff_name", nullable = false, length = 160)
  var staffName: String,
  @Column(name = "work_date", nullable = false)
  var workDate: LocalDate,
  @Column(name = "overtime_hours", nullable = false, precision = 5, scale = 2)
  var overtimeHours: BigDecimal,
  @Column(name = "reason", length = 600)
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "fatigue_score", schema = "workforceplus")
class WorkforcePlusFatigueScore(
  hospitalId: UUID,
  @Column(name = "staff_name", nullable = false, length = 160)
  var staffName: String,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "consecutive_nights", nullable = false)
  var consecutiveNights: Int = 0,
  @Column(name = "hours_last_7d", nullable = false, precision = 6, scale = 2)
  var hoursLast7d: BigDecimal = BigDecimal.ZERO,
  @Column(name = "score", nullable = false, precision = 5, scale = 2)
  var score: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OK",
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "credential_alert", schema = "workforceplus")
class WorkforcePlusCredentialAlert(
  hospitalId: UUID,
  @Column(name = "staff_name", nullable = false, length = 160)
  var staffName: String,
  @Column(name = "credential_type", nullable = false, length = 120)
  var credentialType: String,
  @Column(name = "expiry_date", nullable = false)
  var expiryDate: LocalDate,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "acknowledged_by")
  var acknowledgedBy: UUID? = null,
  @Column(name = "acknowledged_at")
  var acknowledgedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "training_matrix", schema = "workforceplus")
class WorkforcePlusTrainingMatrix(
  hospitalId: UUID,
  @Column(name = "role_code", nullable = false, length = 60)
  var roleCode: String,
  @Column(name = "course_code", nullable = false, length = 60)
  var courseCode: String,
  @Column(name = "mandatory", nullable = false)
  var mandatory: Boolean = true,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "training_compliance", schema = "workforceplus")
class WorkforcePlusTrainingCompliance(
  hospitalId: UUID,
  @Column(name = "staff_name", nullable = false, length = 160)
  var staffName: String,
  @Column(name = "course_code", nullable = false, length = 60)
  var courseCode: String,
  @Column(name = "due_date")
  var dueDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DUE",
  @Column(name = "completed_on")
  var completedOn: LocalDate? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "roster_forecast", schema = "workforceplus")
class WorkforcePlusRosterForecast(
  hospitalId: UUID,
  @Column(name = "ward", nullable = false, length = 120)
  var ward: String,
  @Column(name = "shift_date", nullable = false)
  var shiftDate: LocalDate,
  @Column(name = "shift_code", nullable = false, length = 40)
  var shiftCode: String,
  @Column(name = "required_staff", nullable = false)
  var requiredStaff: Int,
  @Column(name = "available_staff", nullable = false)
  var availableStaff: Int,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "BALANCED",
) : HospitalScopedEntity(hospitalId)
