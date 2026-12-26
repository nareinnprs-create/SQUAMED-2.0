package com.squamed.core.hrpay.api

import com.squamed.core.hrpay.domain.HrPayAttendanceRecord
import com.squamed.core.hrpay.domain.HrPayBiometricDevice
import com.squamed.core.hrpay.domain.HrPayCandidateApplication
import com.squamed.core.hrpay.domain.HrPayCompetencyTraining
import com.squamed.core.hrpay.domain.HrPayCredentialPrivilege
import com.squamed.core.hrpay.domain.HrPayPayrollRun
import com.squamed.core.hrpay.domain.HrPayPayslipLine
import com.squamed.core.hrpay.domain.HrPayRecruitmentOpening
import com.squamed.core.hrpay.domain.HrPayVisitingConsultant
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class HrPayPayrollRunDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val periodMonth: String,
  val totalGrossInr: BigDecimal,
  val totalPfInr: BigDecimal,
  val totalEsiInr: BigDecimal,
  val totalPtInr: BigDecimal,
  val totalTdsInr: BigDecimal,
  val totalGratuityInr: BigDecimal,
  val totalBonusInr: BigDecimal,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val paidAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HrPayPayrollRun) =
      HrPayPayrollRunDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        periodMonth = entity.periodMonth,
        totalGrossInr = entity.totalGrossInr,
        totalPfInr = entity.totalPfInr,
        totalEsiInr = entity.totalEsiInr,
        totalPtInr = entity.totalPtInr,
        totalTdsInr = entity.totalTdsInr,
        totalGratuityInr = entity.totalGratuityInr,
        totalBonusInr = entity.totalBonusInr,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        paidAt = entity.paidAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HrPayPayrollRunRequest(
  val periodMonth: String? = null,
  val totalGrossInr: BigDecimal? = null,
  val totalPfInr: BigDecimal? = null,
  val totalEsiInr: BigDecimal? = null,
  val totalPtInr: BigDecimal? = null,
  val totalTdsInr: BigDecimal? = null,
  val totalGratuityInr: BigDecimal? = null,
  val totalBonusInr: BigDecimal? = null,
)

data class HrPayPayrollRunStatusRequest(
  val status: String? = null,
  val approvedBy: UUID? = null,
  val paidAt: Instant? = null,
)

data class HrPayPayslipDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val payrollRunId: UUID?,
  val staffName: String,
  val grossInr: BigDecimal,
  val pfInr: BigDecimal,
  val esiInr: BigDecimal,
  val ptInr: BigDecimal,
  val tdsInr: BigDecimal,
  val netInr: BigDecimal,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HrPayPayslipLine) =
      HrPayPayslipDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        payrollRunId = entity.payrollRunId,
        staffName = entity.staffName,
        grossInr = entity.grossInr,
        pfInr = entity.pfInr,
        esiInr = entity.esiInr,
        ptInr = entity.ptInr,
        tdsInr = entity.tdsInr,
        netInr = entity.netInr,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HrPayPayslipRequest(
  val payrollRunId: UUID? = null,
  val staffName: String? = null,
  val grossInr: BigDecimal? = null,
  val pfInr: BigDecimal? = null,
  val esiInr: BigDecimal? = null,
  val ptInr: BigDecimal? = null,
  val tdsInr: BigDecimal? = null,
  val netInr: BigDecimal? = null,
)

data class HrPayPayslipStatusRequest(
  val status: String? = null,
)

data class HrPayBiometricDeviceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val deviceCode: String,
  val location: String,
  val lastSyncAt: Instant?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HrPayBiometricDevice) =
      HrPayBiometricDeviceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        deviceCode = entity.deviceCode,
        location = entity.location,
        lastSyncAt = entity.lastSyncAt,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HrPayBiometricDeviceRequest(
  val deviceCode: String? = null,
  val location: String? = null,
  val lastSyncAt: Instant? = null,
)

data class HrPayBiometricDeviceStatusRequest(
  val status: String? = null,
  val lastSyncAt: Instant? = null,
)

data class HrPayAttendanceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val staffName: String,
  val workDate: LocalDate,
  val punchIn: Instant?,
  val punchOut: Instant?,
  val hoursWorked: BigDecimal?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HrPayAttendanceRecord) =
      HrPayAttendanceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        staffName = entity.staffName,
        workDate = entity.workDate,
        punchIn = entity.punchIn,
        punchOut = entity.punchOut,
        hoursWorked = entity.hoursWorked,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HrPayAttendanceRequest(
  val staffName: String? = null,
  val workDate: LocalDate? = null,
  val punchIn: Instant? = null,
  val punchOut: Instant? = null,
  val hoursWorked: BigDecimal? = null,
  val status: String? = null,
)

data class HrPayAttendanceStatusRequest(
  val status: String? = null,
  val punchOut: Instant? = null,
  val hoursWorked: BigDecimal? = null,
)

data class HrPayCredentialDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val staffName: String,
  val councilRegNo: String?,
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
    fun from(entity: HrPayCredentialPrivilege) =
      HrPayCredentialDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        staffName = entity.staffName,
        councilRegNo = entity.councilRegNo,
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

data class HrPayCredentialRequest(
  val staffName: String? = null,
  val councilRegNo: String? = null,
  val specialty: String? = null,
  val privileges: String? = null,
  val validUntil: LocalDate? = null,
)

data class HrPayCredentialStatusRequest(
  val status: String? = null,
  val verifiedBy: UUID? = null,
  val validUntil: LocalDate? = null,
)

data class HrPayVisitingConsultantDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val consultantName: String,
  val specialty: String?,
  val payoutModel: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HrPayVisitingConsultant) =
      HrPayVisitingConsultantDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        consultantName = entity.consultantName,
        specialty = entity.specialty,
        payoutModel = entity.payoutModel,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HrPayVisitingConsultantRequest(
  val consultantName: String? = null,
  val specialty: String? = null,
  val payoutModel: String? = null,
)

data class HrPayVisitingConsultantStatusRequest(
  val status: String? = null,
)

data class HrPayRecruitmentOpeningDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val position: String,
  val department: String?,
  val vacancies: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HrPayRecruitmentOpening) =
      HrPayRecruitmentOpeningDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        position = entity.position,
        department = entity.department,
        vacancies = entity.vacancies,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HrPayRecruitmentOpeningRequest(
  val position: String? = null,
  val department: String? = null,
  val vacancies: Int? = null,
)

data class HrPayRecruitmentOpeningStatusRequest(
  val status: String? = null,
)

data class HrPayCandidateApplicationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val openingId: UUID?,
  val candidateName: String,
  val stage: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HrPayCandidateApplication) =
      HrPayCandidateApplicationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        openingId = entity.openingId,
        candidateName = entity.candidateName,
        stage = entity.stage,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HrPayCandidateApplicationRequest(
  val openingId: UUID? = null,
  val candidateName: String? = null,
  val stage: String? = null,
)

data class HrPayCandidateApplicationStatusRequest(
  val status: String? = null,
)

data class HrPayCompetencyTrainingDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val staffName: String,
  val courseName: String,
  val dueDate: LocalDate?,
  val status: String,
  val completedOn: LocalDate?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HrPayCompetencyTraining) =
      HrPayCompetencyTrainingDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        staffName = entity.staffName,
        courseName = entity.courseName,
        dueDate = entity.dueDate,
        status = entity.status,
        completedOn = entity.completedOn,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HrPayCompetencyTrainingRequest(
  val staffName: String? = null,
  val courseName: String? = null,
  val dueDate: LocalDate? = null,
)

data class HrPayCompetencyTrainingStatusRequest(
  val status: String? = null,
  val completedOn: LocalDate? = null,
)
