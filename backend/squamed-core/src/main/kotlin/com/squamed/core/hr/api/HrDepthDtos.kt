package com.squamed.core.hr.api

import com.squamed.core.hr.domain.Appraisal
import com.squamed.core.hr.domain.BiometricPunch
import com.squamed.core.hr.domain.PayrollLine
import com.squamed.core.hr.domain.PayrollRun
import com.squamed.core.hr.domain.Privilege
import com.squamed.core.hr.domain.StatutorySetting
import com.squamed.core.hr.domain.TrainingAssignment
import com.squamed.core.hr.domain.TrainingProgram
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class StatutorySettingDto(
  val state: String? = null,
  val pfRate: BigDecimal? = null,
  val pfWageCeiling: BigDecimal? = null,
  val esiRateEmployee: BigDecimal? = null,
  val esiRateEmployer: BigDecimal? = null,
  val esiWageLimit: BigDecimal? = null,
  val ptAmount: BigDecimal? = null,
  val ptThreshold: BigDecimal? = null,
  val effectiveFrom: LocalDate? = null,
)

data class StatutorySettingView(
  val id: UUID?,
  val hospitalId: UUID,
  val state: String,
  val pfRate: BigDecimal,
  val pfWageCeiling: BigDecimal,
  val esiRateEmployee: BigDecimal,
  val esiRateEmployer: BigDecimal,
  val esiWageLimit: BigDecimal,
  val ptAmount: BigDecimal,
  val ptThreshold: BigDecimal,
  val effectiveFrom: LocalDate,
  val active: Boolean,
) {
  companion object {
    fun from(e: StatutorySetting) =
      StatutorySettingView(
        e.id,
        e.hospitalId,
        e.state,
        e.pfRate,
        e.pfWageCeiling,
        e.esiRateEmployee,
        e.esiRateEmployer,
        e.esiWageLimit,
        e.ptAmount,
        e.ptThreshold,
        e.effectiveFrom,
        e.active,
      )
  }
}

data class PayrollRunCreateDto(
  val periodStart: LocalDate,
  val periodEnd: LocalDate,
  val notes: String? = null,
)

data class PayrollLineView(
  val id: UUID?,
  val hospitalId: UUID,
  val payrollRunId: UUID,
  val employeeId: UUID,
  val employeeName: String? = null,
  val employeeCode: String? = null,
  val basic: BigDecimal,
  val allowances: BigDecimal,
  val gross: BigDecimal,
  val pfEmployee: BigDecimal,
  val pfEmployer: BigDecimal,
  val esiEmployee: BigDecimal,
  val esiEmployer: BigDecimal,
  val professionalTax: BigDecimal,
  val tds: BigDecimal,
  val otherDeductions: BigDecimal,
  val totalDeductions: BigDecimal,
  val netPay: BigDecimal,
  val daysPresent: Int,
  val daysAbsent: Int,
  val status: String,
) {
  companion object {
    fun from(
      e: PayrollLine,
      employeeName: String? = null,
      employeeCode: String? = null,
    ) = PayrollLineView(
      e.id,
      e.hospitalId,
      e.payrollRunId,
      e.employeeId,
      employeeName,
      employeeCode,
      e.basic,
      e.allowances,
      e.gross,
      e.pfEmployee,
      e.pfEmployer,
      e.esiEmployee,
      e.esiEmployer,
      e.professionalTax,
      e.tds,
      e.otherDeductions,
      e.totalDeductions,
      e.netPay,
      e.daysPresent,
      e.daysAbsent,
      e.status,
    )
  }
}

data class PayrollRunView(
  val id: UUID?,
  val hospitalId: UUID,
  val periodStart: LocalDate,
  val periodEnd: LocalDate,
  val status: String,
  val totalGross: BigDecimal,
  val totalDeductions: BigDecimal,
  val totalNet: BigDecimal,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val paidAt: Instant?,
  val notes: String?,
  val lines: List<PayrollLineView> = emptyList(),
) {
  companion object {
    fun from(
      e: PayrollRun,
      lines: List<PayrollLineView> = emptyList(),
    ) = PayrollRunView(
      e.id,
      e.hospitalId,
      e.periodStart,
      e.periodEnd,
      e.status,
      e.totalGross,
      e.totalDeductions,
      e.totalNet,
      e.approvedBy,
      e.approvedAt,
      e.paidAt,
      e.notes,
      lines,
    )
  }
}

data class PayrollStatutorySummaryView(
  val payrollRunId: UUID?,
  val periodStart: LocalDate,
  val periodEnd: LocalDate,
  val employees: Int,
  val totalGross: BigDecimal,
  val totalPfEmployee: BigDecimal,
  val totalPfEmployer: BigDecimal,
  val totalEsiEmployee: BigDecimal,
  val totalEsiEmployer: BigDecimal,
  val totalProfessionalTax: BigDecimal,
  val totalTds: BigDecimal,
  val totalDeductions: BigDecimal,
  val totalNet: BigDecimal,
)

data class BiometricPunchDto(
  val deviceId: String,
  val employeeId: UUID,
  val biometricId: String? = null,
  val punchedAt: Instant? = null,
  val direction: String? = null,
  val rawPayload: String? = null,
  val notes: String? = null,
)

data class BiometricPunchView(
  val id: UUID?,
  val hospitalId: UUID,
  val deviceId: String,
  val employeeId: UUID,
  val biometricId: String?,
  val punchedAt: Instant?,
  val direction: String,
  val source: String,
  val processed: Boolean,
  val attendanceId: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(e: BiometricPunch) =
      BiometricPunchView(e.id, e.hospitalId, e.deviceId, e.employeeId, e.biometricId, e.punchedAt, e.direction, e.source, e.processed, e.attendanceId, e.notes)
  }
}

data class PrivilegeCreateDto(
  val employeeId: UUID,
  val privilegeCode: String,
  val privilegeName: String,
  val scope: String? = null,
  val department: String? = null,
  val expiresOn: LocalDate? = null,
  val evidenceRef: String? = null,
  val notes: String? = null,
)

data class PrivilegeView(
  val id: UUID?,
  val hospitalId: UUID,
  val employeeId: UUID,
  val privilegeCode: String,
  val privilegeName: String,
  val scope: String?,
  val department: String?,
  val grantedOn: LocalDate?,
  val expiresOn: LocalDate?,
  val status: String,
  val requestedBy: UUID?,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val evidenceRef: String?,
  val notes: String?,
) {
  companion object {
    fun from(e: Privilege) =
      PrivilegeView(
        e.id,
        e.hospitalId,
        e.employeeId,
        e.privilegeCode,
        e.privilegeName,
        e.scope,
        e.department,
        e.grantedOn,
        e.expiresOn,
        e.status,
        e.requestedBy,
        e.approvedBy,
        e.approvedAt,
        e.evidenceRef,
        e.notes,
      )
  }
}

data class TrainingProgramDto(
  val title: String,
  val category: String? = null,
  val mandatory: Boolean? = null,
  val description: String? = null,
  val durationHours: BigDecimal? = null,
  val provider: String? = null,
  val validForMonths: Int? = null,
)

data class TrainingProgramView(
  val id: UUID?,
  val hospitalId: UUID,
  val title: String,
  val category: String?,
  val mandatory: Boolean,
  val description: String?,
  val durationHours: BigDecimal,
  val provider: String?,
  val validForMonths: Int?,
  val active: Boolean,
) {
  companion object {
    fun from(e: TrainingProgram) =
      TrainingProgramView(e.id, e.hospitalId, e.title, e.category, e.mandatory, e.description, e.durationHours, e.provider, e.validForMonths, e.active)
  }
}

data class TrainingAssignDto(
  val programId: UUID,
  val employeeId: UUID,
  val dueOn: LocalDate? = null,
  val notes: String? = null,
)

data class TrainingCompleteDto(
  val status: String? = null,
  val completedOn: LocalDate? = null,
  val score: BigDecimal? = null,
  val certificateRef: String? = null,
  val notes: String? = null,
)

data class TrainingAssignmentView(
  val id: UUID?,
  val hospitalId: UUID,
  val programId: UUID,
  val programTitle: String? = null,
  val employeeId: UUID,
  val employeeName: String? = null,
  val assignedOn: LocalDate,
  val dueOn: LocalDate?,
  val status: String,
  val completedOn: LocalDate?,
  val score: BigDecimal?,
  val certificateRef: String?,
  val notes: String?,
) {
  companion object {
    fun from(
      e: TrainingAssignment,
      programTitle: String? = null,
      employeeName: String? = null,
      today: LocalDate = LocalDate.now(),
    ): TrainingAssignmentView {
      val dueOn = e.dueOn
      val effective =
        if (e.status != "COMPLETED" && dueOn != null && dueOn.isBefore(today)) "OVERDUE" else e.status
      return TrainingAssignmentView(
        e.id,
        e.hospitalId,
        e.programId,
        programTitle,
        e.employeeId,
        employeeName,
        e.assignedOn,
        e.dueOn,
        effective,
        e.completedOn,
        e.score,
        e.certificateRef,
        e.notes,
      )
    }
  }
}

data class AppraisalCreateDto(
  val employeeId: UUID,
  val reviewerId: UUID? = null,
  val periodLabel: String,
  val periodStart: LocalDate? = null,
  val periodEnd: LocalDate? = null,
  val goalsScore: BigDecimal? = null,
  val competencyScore: BigDecimal? = null,
  val behaviourScore: BigDecimal? = null,
  val strengths: String? = null,
  val improvements: String? = null,
  val comments: String? = null,
)

data class AppraisalUpdateDto(
  val reviewerId: UUID? = null,
  val goalsScore: BigDecimal? = null,
  val competencyScore: BigDecimal? = null,
  val behaviourScore: BigDecimal? = null,
  val strengths: String? = null,
  val improvements: String? = null,
  val comments: String? = null,
)

data class AppraisalView(
  val id: UUID?,
  val hospitalId: UUID,
  val employeeId: UUID,
  val employeeName: String? = null,
  val reviewerId: UUID?,
  val periodLabel: String,
  val periodStart: LocalDate?,
  val periodEnd: LocalDate?,
  val goalsScore: BigDecimal?,
  val competencyScore: BigDecimal?,
  val behaviourScore: BigDecimal?,
  val overallScore: BigDecimal?,
  val strengths: String?,
  val improvements: String?,
  val comments: String?,
  val status: String,
  val submittedAt: Instant?,
  val reviewedAt: Instant?,
  val acknowledgedAt: Instant?,
) {
  companion object {
    fun from(
      e: Appraisal,
      employeeName: String? = null,
    ) = AppraisalView(
      e.id,
      e.hospitalId,
      e.employeeId,
      employeeName,
      e.reviewerId,
      e.periodLabel,
      e.periodStart,
      e.periodEnd,
      e.goalsScore,
      e.competencyScore,
      e.behaviourScore,
      e.overallScore,
      e.strengths,
      e.improvements,
      e.comments,
      e.status,
      e.submittedAt,
      e.reviewedAt,
      e.acknowledgedAt,
    )
  }
}

data class HrSelfProfileView(
  val employeeId: UUID?,
  val code: String,
  val name: String,
  val department: String?,
  val designation: String?,
  val email: String?,
  val phone: String?,
  val licenseNumber: String?,
  val licenseExpiry: LocalDate?,
)

data class HrSelfSummaryView(
  val profile: HrSelfProfileView,
  val leaveBalances: List<LeaveBalanceView>,
  val recentPayslips: List<PayrollLineView>,
  val training: List<TrainingAssignmentView>,
  val appraisals: List<AppraisalView>,
)
