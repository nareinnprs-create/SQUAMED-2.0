package com.squamed.core.workforceplus.api

import com.squamed.core.workforceplus.domain.WorkforcePlusCredentialAlert
import com.squamed.core.workforceplus.domain.WorkforcePlusFatigueScore
import com.squamed.core.workforceplus.domain.WorkforcePlusLeaveRequest
import com.squamed.core.workforceplus.domain.WorkforcePlusOvertimeRecord
import com.squamed.core.workforceplus.domain.WorkforcePlusRosterForecast
import com.squamed.core.workforceplus.domain.WorkforcePlusShiftSwapRequest
import com.squamed.core.workforceplus.domain.WorkforcePlusTrainingCompliance
import com.squamed.core.workforceplus.domain.WorkforcePlusTrainingMatrix
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class WorkforcePlusShiftSwapDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val requesterName: String,
  val shiftDate: LocalDate,
  val shiftCode: String,
  val targetStaffName: String?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: WorkforcePlusShiftSwapRequest) =
      WorkforcePlusShiftSwapDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        requesterName = entity.requesterName,
        shiftDate = entity.shiftDate,
        shiftCode = entity.shiftCode,
        targetStaffName = entity.targetStaffName,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class WorkforcePlusShiftSwapRequestDto(
  val requesterName: String? = null,
  val shiftDate: LocalDate? = null,
  val shiftCode: String? = null,
  val targetStaffName: String? = null,
)

data class WorkforcePlusShiftSwapStatusRequest(
  val status: String? = null,
  val approvedBy: UUID? = null,
)

data class WorkforcePlusLeaveDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val staffName: String,
  val leaveType: String,
  val fromDate: LocalDate,
  val toDate: LocalDate,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: WorkforcePlusLeaveRequest) =
      WorkforcePlusLeaveDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        staffName = entity.staffName,
        leaveType = entity.leaveType,
        fromDate = entity.fromDate,
        toDate = entity.toDate,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class WorkforcePlusLeaveRequestDto(
  val staffName: String? = null,
  val leaveType: String? = null,
  val fromDate: LocalDate? = null,
  val toDate: LocalDate? = null,
)

data class WorkforcePlusLeaveStatusRequest(
  val status: String? = null,
  val approvedBy: UUID? = null,
)

data class WorkforcePlusOvertimeDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val staffName: String,
  val workDate: LocalDate,
  val overtimeHours: BigDecimal,
  val reason: String?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: WorkforcePlusOvertimeRecord) =
      WorkforcePlusOvertimeDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        staffName = entity.staffName,
        workDate = entity.workDate,
        overtimeHours = entity.overtimeHours,
        reason = entity.reason,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class WorkforcePlusOvertimeRequestDto(
  val staffName: String? = null,
  val workDate: LocalDate? = null,
  val overtimeHours: BigDecimal? = null,
  val reason: String? = null,
)

data class WorkforcePlusOvertimeStatusRequest(
  val status: String? = null,
  val approvedBy: UUID? = null,
)

data class WorkforcePlusFatigueDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val staffName: String,
  val period: String,
  val consecutiveNights: Int,
  val hoursLast7d: BigDecimal,
  val score: BigDecimal,
  val status: String,
  val recordedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: WorkforcePlusFatigueScore) =
      WorkforcePlusFatigueDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        staffName = entity.staffName,
        period = entity.period,
        consecutiveNights = entity.consecutiveNights,
        hoursLast7d = entity.hoursLast7d,
        score = entity.score,
        status = entity.status,
        recordedAt = entity.recordedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class WorkforcePlusFatigueRequestDto(
  val staffName: String? = null,
  val period: String? = null,
  val consecutiveNights: Int? = null,
  val hoursLast7d: BigDecimal? = null,
  val score: BigDecimal? = null,
  val status: String? = null,
)

data class WorkforcePlusFatigueStatusRequest(
  val status: String? = null,
)

data class WorkforcePlusCredentialAlertDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val staffName: String,
  val credentialType: String,
  val expiryDate: LocalDate,
  val status: String,
  val acknowledgedBy: UUID?,
  val acknowledgedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: WorkforcePlusCredentialAlert) =
      WorkforcePlusCredentialAlertDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        staffName = entity.staffName,
        credentialType = entity.credentialType,
        expiryDate = entity.expiryDate,
        status = entity.status,
        acknowledgedBy = entity.acknowledgedBy,
        acknowledgedAt = entity.acknowledgedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class WorkforcePlusCredentialAlertRequestDto(
  val staffName: String? = null,
  val credentialType: String? = null,
  val expiryDate: LocalDate? = null,
)

data class WorkforcePlusCredentialAlertStatusRequest(
  val status: String? = null,
  val acknowledgedBy: UUID? = null,
)

data class WorkforcePlusTrainingMatrixDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val roleCode: String,
  val courseCode: String,
  val mandatory: Boolean,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: WorkforcePlusTrainingMatrix) =
      WorkforcePlusTrainingMatrixDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        roleCode = entity.roleCode,
        courseCode = entity.courseCode,
        mandatory = entity.mandatory,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class WorkforcePlusTrainingMatrixRequestDto(
  val roleCode: String? = null,
  val courseCode: String? = null,
  val mandatory: Boolean? = null,
)

data class WorkforcePlusTrainingMatrixStatusRequest(
  val status: String? = null,
)

data class WorkforcePlusTrainingComplianceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val staffName: String,
  val courseCode: String,
  val dueDate: LocalDate?,
  val status: String,
  val completedOn: LocalDate?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: WorkforcePlusTrainingCompliance) =
      WorkforcePlusTrainingComplianceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        staffName = entity.staffName,
        courseCode = entity.courseCode,
        dueDate = entity.dueDate,
        status = entity.status,
        completedOn = entity.completedOn,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class WorkforcePlusTrainingComplianceRequestDto(
  val staffName: String? = null,
  val courseCode: String? = null,
  val dueDate: LocalDate? = null,
  val status: String? = null,
  val completedOn: LocalDate? = null,
)

data class WorkforcePlusTrainingComplianceStatusRequest(
  val status: String? = null,
  val completedOn: LocalDate? = null,
)

data class WorkforcePlusRosterForecastDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ward: String,
  val shiftDate: LocalDate,
  val shiftCode: String,
  val requiredStaff: Int,
  val availableStaff: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: WorkforcePlusRosterForecast) =
      WorkforcePlusRosterForecastDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        ward = entity.ward,
        shiftDate = entity.shiftDate,
        shiftCode = entity.shiftCode,
        requiredStaff = entity.requiredStaff,
        availableStaff = entity.availableStaff,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class WorkforcePlusRosterForecastRequestDto(
  val ward: String? = null,
  val shiftDate: LocalDate? = null,
  val shiftCode: String? = null,
  val requiredStaff: Int? = null,
  val availableStaff: Int? = null,
  val status: String? = null,
)

data class WorkforcePlusRosterForecastStatusRequest(
  val status: String? = null,
  val requiredStaff: Int? = null,
  val availableStaff: Int? = null,
)
