package com.squamed.core.hrplus.api

import com.squamed.core.hrplus.domain.HrPlusBiometricAttendance
import com.squamed.core.hrplus.domain.HrPlusCredentialingRecord
import com.squamed.core.hrplus.domain.HrPlusDutyHoursLog
import com.squamed.core.hrplus.domain.HrPlusDutyRoster
import com.squamed.core.hrplus.domain.HrPlusEmployeeHealthRecord
import com.squamed.core.hrplus.domain.HrPlusPayrollRun
import com.squamed.core.hrplus.domain.HrPlusTrainingRecord
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class HrPlusRosterDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val staffId: UUID?,
  val staffName: String,
  val department: String,
  val roleCode: String?,
  val shiftDate: LocalDate,
  val shiftCode: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HrPlusDutyRoster) =
      HrPlusRosterDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        staffId = entity.staffId,
        staffName = entity.staffName,
        department = entity.department,
        roleCode = entity.roleCode,
        shiftDate = entity.shiftDate,
        shiftCode = entity.shiftCode,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HrPlusRosterRequest(
  val staffId: UUID? = null,
  val staffName: String? = null,
  val department: String? = null,
  val roleCode: String? = null,
  val shiftDate: LocalDate? = null,
  val shiftCode: String? = null,
  val status: String? = null,
)

data class HrPlusStatusRequest(
  val status: String? = null,
)

data class HrPlusDutyHoursDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val staffId: UUID?,
  val staffName: String,
  val workDate: LocalDate,
  val hoursWorked: BigDecimal,
  val overtimeHours: BigDecimal,
  val nightShift: Boolean,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HrPlusDutyHoursLog) =
      HrPlusDutyHoursDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        staffId = entity.staffId,
        staffName = entity.staffName,
        workDate = entity.workDate,
        hoursWorked = entity.hoursWorked,
        overtimeHours = entity.overtimeHours,
        nightShift = entity.nightShift,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HrPlusDutyHoursRequest(
  val staffId: UUID? = null,
  val staffName: String? = null,
  val workDate: LocalDate? = null,
  val hoursWorked: BigDecimal? = null,
  val overtimeHours: BigDecimal? = null,
  val nightShift: Boolean? = null,
  val status: String? = null,
)

data class HrPlusCredentialingDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val staffId: UUID?,
  val staffName: String,
  val councilRegNo: String?,
  val qualification: String?,
  val specialty: String?,
  val privileges: String?,
  val validUntil: LocalDate?,
  val status: String,
  val verifiedBy: UUID?,
  val verifiedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HrPlusCredentialingRecord) =
      HrPlusCredentialingDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        staffId = entity.staffId,
        staffName = entity.staffName,
        councilRegNo = entity.councilRegNo,
        qualification = entity.qualification,
        specialty = entity.specialty,
        privileges = entity.privileges,
        validUntil = entity.validUntil,
        status = entity.status,
        verifiedBy = entity.verifiedBy,
        verifiedAt = entity.verifiedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HrPlusCredentialingRequest(
  val staffId: UUID? = null,
  val staffName: String? = null,
  val councilRegNo: String? = null,
  val qualification: String? = null,
  val specialty: String? = null,
  val privileges: String? = null,
  val validUntil: LocalDate? = null,
  val status: String? = null,
)

data class HrPlusCredentialingStatusRequest(
  val status: String? = null,
  val verifiedBy: UUID? = null,
)

data class HrPlusTrainingDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val staffId: UUID?,
  val staffName: String,
  val courseName: String,
  val category: String?,
  val completedOn: LocalDate?,
  val scorePct: Int?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HrPlusTrainingRecord) =
      HrPlusTrainingDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        staffId = entity.staffId,
        staffName = entity.staffName,
        courseName = entity.courseName,
        category = entity.category,
        completedOn = entity.completedOn,
        scorePct = entity.scorePct,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HrPlusTrainingRequest(
  val staffId: UUID? = null,
  val staffName: String? = null,
  val courseName: String? = null,
  val category: String? = null,
  val completedOn: LocalDate? = null,
  val scorePct: Int? = null,
  val status: String? = null,
)

data class HrPlusEmployeeHealthDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val staffId: UUID?,
  val staffName: String,
  val recordType: String,
  val details: String?,
  val dueDate: LocalDate?,
  val status: String,
  val clearedBy: UUID?,
  val clearedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HrPlusEmployeeHealthRecord) =
      HrPlusEmployeeHealthDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        staffId = entity.staffId,
        staffName = entity.staffName,
        recordType = entity.recordType,
        details = entity.details,
        dueDate = entity.dueDate,
        status = entity.status,
        clearedBy = entity.clearedBy,
        clearedAt = entity.clearedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HrPlusEmployeeHealthRequest(
  val staffId: UUID? = null,
  val staffName: String? = null,
  val recordType: String? = null,
  val details: String? = null,
  val dueDate: LocalDate? = null,
  val status: String? = null,
)

data class HrPlusEmployeeHealthStatusRequest(
  val status: String? = null,
  val clearedBy: UUID? = null,
)

data class HrPlusBiometricDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val staffId: UUID?,
  val staffName: String,
  val punchIn: Instant,
  val punchOut: Instant?,
  val deviceCode: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HrPlusBiometricAttendance) =
      HrPlusBiometricDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        staffId = entity.staffId,
        staffName = entity.staffName,
        punchIn = entity.punchIn,
        punchOut = entity.punchOut,
        deviceCode = entity.deviceCode,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HrPlusBiometricRequest(
  val staffId: UUID? = null,
  val staffName: String? = null,
  val punchIn: Instant? = null,
  val punchOut: Instant? = null,
  val deviceCode: String? = null,
  val status: String? = null,
)

data class HrPlusPayrollRunDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val periodMonth: String,
  val totalGrossInr: BigDecimal,
  val totalPfInr: BigDecimal,
  val totalEsiInr: BigDecimal,
  val totalPtInr: BigDecimal,
  val totalTdsInr: BigDecimal,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HrPlusPayrollRun) =
      HrPlusPayrollRunDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        periodMonth = entity.periodMonth,
        totalGrossInr = entity.totalGrossInr,
        totalPfInr = entity.totalPfInr,
        totalEsiInr = entity.totalEsiInr,
        totalPtInr = entity.totalPtInr,
        totalTdsInr = entity.totalTdsInr,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HrPlusPayrollRunRequest(
  val periodMonth: String? = null,
  val totalGrossInr: BigDecimal? = null,
  val totalPfInr: BigDecimal? = null,
  val totalEsiInr: BigDecimal? = null,
  val totalPtInr: BigDecimal? = null,
  val totalTdsInr: BigDecimal? = null,
  val status: String? = null,
)

data class HrPlusPayrollStatusRequest(
  val status: String? = null,
  val approvedBy: UUID? = null,
)
