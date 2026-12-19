package com.squamed.core.hr.api

import com.squamed.core.hr.domain.BiometricDevice
import com.squamed.core.hr.domain.BiometricEnrollment
import com.squamed.core.hr.domain.Consultant
import com.squamed.core.hr.domain.ConsultantOnboardingItem
import com.squamed.core.hr.domain.ConsultantPayout
import com.squamed.core.hr.domain.ConsultantSession
import com.squamed.core.hr.domain.EmployeeStatutoryProfile
import com.squamed.core.hr.domain.ExitClearance
import com.squamed.core.hr.domain.ExitClearanceItem
import com.squamed.core.hr.domain.IndemnityInsurance
import com.squamed.core.hr.domain.OrganogramSeat
import com.squamed.core.hr.domain.ProfessionalTaxSlab
import com.squamed.core.hr.domain.StaffHealthCheck
import com.squamed.core.hr.domain.StaffImmunization
import com.squamed.core.hr.domain.StatutoryFiling
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

// ---- organogram ----
data class OrganogramSeatDto(
  val code: String? = null,
  val title: String? = null,
  val department: String? = null,
  val cadre: String? = null,
  val roleName: String? = null,
  val reportsToSeatId: UUID? = null,
  val levelNo: Int? = null,
  val employmentType: String? = null,
  val headcount: Int? = null,
  val nabhRequired: Boolean? = null,
  val criticalRole: Boolean? = null,
  val description: String? = null,
  val active: Boolean? = null,
)

data class OrganogramAssignDto(
  val employeeId: UUID,
  val effectiveFrom: LocalDate? = null,
  val primaryAssignment: Boolean? = null,
  val notes: String? = null,
)

data class OrganogramSeatView(
  val id: UUID?,
  val hospitalId: UUID,
  val code: String,
  val title: String,
  val department: String?,
  val cadre: String,
  val roleName: String,
  val roleDisplayName: String?,
  val permissions: List<String>,
  val reportsToSeatId: UUID?,
  val reportsToCode: String?,
  val reportsToTitle: String?,
  val levelNo: Int,
  val employmentType: String,
  val headcount: Int,
  val nabhRequired: Boolean,
  val criticalRole: Boolean,
  val description: String?,
  val active: Boolean,
  val assignmentId: UUID?,
  val assignedEmployeeId: UUID?,
  val assignedEmployeeName: String?,
  val assignedEmployeeCode: String?,
  val assignedUserId: UUID?,
  val assignmentEffectiveFrom: LocalDate?,
  val activeAssignments: Int,
) {
  companion object {
    fun from(
      e: OrganogramSeat,
      roleDisplayName: String?,
      permissions: List<String>,
      reportsTo: OrganogramSeat?,
      assignment: com.squamed.core.hr.domain.OrganogramAssignment?,
      employeeName: String?,
      employeeCode: String?,
      activeAssignments: Int,
    ) = OrganogramSeatView(
      id = e.id,
      hospitalId = e.hospitalId,
      code = e.code,
      title = e.title,
      department = e.department,
      cadre = e.cadre,
      roleName = e.roleName,
      roleDisplayName = roleDisplayName,
      permissions = permissions,
      reportsToSeatId = e.reportsToSeatId,
      reportsToCode = reportsTo?.code,
      reportsToTitle = reportsTo?.title,
      levelNo = e.levelNo,
      employmentType = e.employmentType,
      headcount = e.headcount,
      nabhRequired = e.nabhRequired,
      criticalRole = e.criticalRole,
      description = e.description,
      active = e.active,
      assignmentId = assignment?.id,
      assignedEmployeeId = assignment?.employeeId,
      assignedEmployeeName = employeeName,
      assignedEmployeeCode = employeeCode,
      assignedUserId = assignment?.userId,
      assignmentEffectiveFrom = assignment?.effectiveFrom,
      activeAssignments = activeAssignments,
    )
  }
}

data class RoleOptionView(
  val id: UUID?,
  val name: String,
  val displayName: String,
  val description: String?,
  val isSystem: Boolean,
  val permissions: List<String>,
)

// ---- visiting consultants ----
data class ConsultantUpsertDto(
  val employeeId: UUID? = null,
  val userId: UUID? = null,
  val doctorName: String? = null,
  val registrationNumber: String? = null,
  val qualification: String? = null,
  val specialty: String? = null,
  val department: String? = null,
  val departmentId: UUID? = null,
  val consultantType: String? = null,
  val opdDays: String? = null,
  val sessionsPerWeek: Int? = null,
  val sessionFee: BigDecimal? = null,
  val consultationSharePct: BigDecimal? = null,
  val tdsPct: BigDecimal? = null,
  val tdsSection: String? = null,
  val billingServiceCode: String? = null,
  val scheduleTemplateId: UUID? = null,
  val schedulingVisitingConsultantId: UUID? = null,
  val contractRef: String? = null,
  val contractStart: LocalDate? = null,
  val contractEnd: LocalDate? = null,
  val pan: String? = null,
  val bankAccountNumber: String? = null,
  val bankIfsc: String? = null,
  val bankName: String? = null,
  val phone: String? = null,
  val email: String? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class ConsultantSessionDto(
  val scheduleTemplateId: UUID? = null,
  val opdSessionId: UUID? = null,
  val departmentId: UUID? = null,
  val sessionDate: LocalDate,
  val startTime: LocalTime,
  val endTime: LocalTime,
  val sessionType: String? = null,
  val room: String? = null,
  val tokenCap: Int? = null,
  val feeAmount: BigDecimal? = null,
  val notes: String? = null,
)

data class ConsultantSessionStatusDto(
  val status: String,
)

data class ConsultantOnboardingUpdateDto(
  val status: String? = null,
  val documentRef: String? = null,
  val notes: String? = null,
)

data class ConsultantPayoutCreateDto(
  val periodStart: LocalDate,
  val periodEnd: LocalDate,
  val sessionsCount: Int? = null,
  val consultationGross: BigDecimal? = null,
  val otherDeductions: BigDecimal? = null,
  val invoiceRef: String? = null,
  val billingRef: UUID? = null,
  val notes: String? = null,
)

data class ConsultantView(
  val id: UUID?,
  val hospitalId: UUID,
  val employeeId: UUID?,
  val userId: UUID?,
  val doctorName: String,
  val registrationNumber: String?,
  val qualification: String?,
  val specialty: String?,
  val department: String?,
  val departmentId: UUID?,
  val consultantType: String,
  val opdDays: String?,
  val sessionsPerWeek: Int,
  val sessionFee: BigDecimal,
  val consultationSharePct: BigDecimal,
  val tdsPct: BigDecimal,
  val tdsSection: String,
  val billingServiceCode: String?,
  val scheduleTemplateId: UUID?,
  val schedulingVisitingConsultantId: UUID?,
  val contractRef: String?,
  val contractStart: LocalDate?,
  val contractEnd: LocalDate?,
  val onboardingStatus: String,
  val pan: String?,
  val bankAccountNumber: String?,
  val bankIfsc: String?,
  val bankName: String?,
  val phone: String?,
  val email: String?,
  val status: String,
  val notes: String?,
  val onboardingItems: List<ConsultantOnboardingItemView> = emptyList(),
) {
  companion object {
    fun from(
      e: Consultant,
      items: List<ConsultantOnboardingItemView> = emptyList(),
    ) = ConsultantView(
      id = e.id,
      hospitalId = e.hospitalId,
      employeeId = e.employeeId,
      userId = e.userId,
      doctorName = e.doctorName,
      registrationNumber = e.registrationNumber,
      qualification = e.qualification,
      specialty = e.specialty,
      department = e.department,
      departmentId = e.departmentId,
      consultantType = e.consultantType,
      opdDays = e.opdDays,
      sessionsPerWeek = e.sessionsPerWeek,
      sessionFee = e.sessionFee,
      consultationSharePct = e.consultationSharePct,
      tdsPct = e.tdsPct,
      tdsSection = e.tdsSection,
      billingServiceCode = e.billingServiceCode,
      scheduleTemplateId = e.scheduleTemplateId,
      schedulingVisitingConsultantId = e.schedulingVisitingConsultantId,
      contractRef = e.contractRef,
      contractStart = e.contractStart,
      contractEnd = e.contractEnd,
      onboardingStatus = e.onboardingStatus,
      pan = e.pan,
      bankAccountNumber = e.bankAccountNumber,
      bankIfsc = e.bankIfsc,
      bankName = e.bankName,
      phone = e.phone,
      email = e.email,
      status = e.status,
      notes = e.notes,
      onboardingItems = items,
    )
  }
}

data class ConsultantSessionView(
  val id: UUID?,
  val hospitalId: UUID,
  val consultantId: UUID,
  val scheduleTemplateId: UUID?,
  val opdSessionId: UUID?,
  val departmentId: UUID?,
  val sessionDate: LocalDate,
  val weekday: Int?,
  val startTime: LocalTime,
  val endTime: LocalTime,
  val sessionType: String,
  val room: String?,
  val tokenCap: Int,
  val feeAmount: BigDecimal,
  val status: String,
  val notes: String?,
) {
  companion object {
    fun from(e: ConsultantSession) =
      ConsultantSessionView(
        e.id,
        e.hospitalId,
        e.consultantId,
        e.scheduleTemplateId,
        e.opdSessionId,
        e.departmentId,
        e.sessionDate,
        e.weekday,
        e.startTime,
        e.endTime,
        e.sessionType,
        e.room,
        e.tokenCap,
        e.feeAmount,
        e.status,
        e.notes,
      )
  }
}

data class ConsultantOnboardingItemView(
  val id: UUID?,
  val hospitalId: UUID,
  val consultantId: UUID,
  val itemCode: String,
  val itemName: String,
  val mandatory: Boolean,
  val status: String,
  val dueOn: LocalDate?,
  val completedOn: LocalDate?,
  val verifiedBy: UUID?,
  val documentRef: String?,
  val notes: String?,
) {
  companion object {
    fun from(e: ConsultantOnboardingItem) =
      ConsultantOnboardingItemView(
        e.id,
        e.hospitalId,
        e.consultantId,
        e.itemCode,
        e.itemName,
        e.mandatory,
        e.status,
        e.dueOn,
        e.completedOn,
        e.verifiedBy,
        e.documentRef,
        e.notes,
      )
  }
}

data class ConsultantPayoutView(
  val id: UUID?,
  val hospitalId: UUID,
  val consultantId: UUID,
  val consultantName: String? = null,
  val periodStart: LocalDate,
  val periodEnd: LocalDate,
  val sessionsCount: Int,
  val sessionFeeTotal: BigDecimal,
  val consultationGross: BigDecimal,
  val consultationShareAmount: BigDecimal,
  val tdsSection: String,
  val tdsRate: BigDecimal,
  val tdsAmount: BigDecimal,
  val otherDeductions: BigDecimal,
  val netPayout: BigDecimal,
  val status: String,
  val invoiceRef: String?,
  val billingRef: UUID?,
  val notes: String?,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val paidAt: Instant?,
) {
  companion object {
    fun from(
      e: ConsultantPayout,
      consultantName: String? = null,
    ) = ConsultantPayoutView(
      e.id,
      e.hospitalId,
      e.consultantId,
      consultantName,
      e.periodStart,
      e.periodEnd,
      e.sessionsCount,
      e.sessionFeeTotal,
      e.consultationGross,
      e.consultationShareAmount,
      e.tdsSection,
      e.tdsRate,
      e.tdsAmount,
      e.otherDeductions,
      e.netPayout,
      e.status,
      e.invoiceRef,
      e.billingRef,
      e.notes,
      e.approvedBy,
      e.approvedAt,
      e.paidAt,
    )
  }
}

data class ConsultantPayoutStatementView(
  val hospitalName: String?,
  val payout: ConsultantPayoutView,
  val consultant: ConsultantView,
  val sessions: List<ConsultantSessionView>,
  val generatedOn: LocalDate = LocalDate.now(),
)

// ---- payroll / statutory ----
data class EmployeeStatutoryProfileDto(
  val employeeId: UUID,
  val state: String? = null,
  val pfUan: String? = null,
  val pfMember: Boolean? = null,
  val pfExempt: Boolean? = null,
  val esiIpNumber: String? = null,
  val esiEligible: Boolean? = null,
  val pan: String? = null,
  val aadhaarLast4: String? = null,
  val bankAccountNumber: String? = null,
  val bankIfsc: String? = null,
  val bankName: String? = null,
  val accountHolderName: String? = null,
  val tds194jApplicable: Boolean? = null,
  val tdsRate: BigDecimal? = null,
  val biometricId: String? = null,
  val dateOfJoining: LocalDate? = null,
  val exitDate: LocalDate? = null,
)

data class EmployeeStatutoryProfileView(
  val id: UUID?,
  val hospitalId: UUID,
  val employeeId: UUID,
  val employeeName: String?,
  val employeeCode: String?,
  val state: String,
  val pfUan: String?,
  val pfMember: Boolean,
  val pfExempt: Boolean,
  val esiIpNumber: String?,
  val esiEligible: Boolean,
  val pan: String?,
  val aadhaarLast4: String?,
  val bankAccountNumber: String?,
  val bankIfsc: String?,
  val bankName: String?,
  val accountHolderName: String?,
  val tds194jApplicable: Boolean,
  val tdsRate: BigDecimal,
  val biometricId: String?,
  val dateOfJoining: LocalDate?,
  val exitDate: LocalDate?,
) {
  companion object {
    fun from(
      e: EmployeeStatutoryProfile,
      employeeName: String? = null,
      employeeCode: String? = null,
    ) = EmployeeStatutoryProfileView(
      e.id,
      e.hospitalId,
      e.employeeId,
      employeeName,
      employeeCode,
      e.state,
      e.pfUan,
      e.pfMember,
      e.pfExempt,
      e.esiIpNumber,
      e.esiEligible,
      e.pan,
      e.aadhaarLast4,
      e.bankAccountNumber,
      e.bankIfsc,
      e.bankName,
      e.accountHolderName,
      e.tds194jApplicable,
      e.tdsRate,
      e.biometricId,
      e.dateOfJoining,
      e.exitDate,
    )
  }
}

data class ProfessionalTaxSlabDto(
  val state: String,
  val gender: String? = null,
  val minAmount: BigDecimal,
  val maxAmount: BigDecimal? = null,
  val monthlyPt: BigDecimal,
  val effectiveFrom: LocalDate? = null,
  val active: Boolean? = null,
  val notes: String? = null,
)

data class ProfessionalTaxSlabView(
  val id: UUID?,
  val hospitalId: UUID?,
  val state: String,
  val gender: String,
  val minAmount: BigDecimal,
  val maxAmount: BigDecimal?,
  val monthlyPt: BigDecimal,
  val effectiveFrom: LocalDate,
  val active: Boolean,
  val notes: String?,
) {
  companion object {
    fun from(e: ProfessionalTaxSlab) =
      ProfessionalTaxSlabView(
        e.id,
        e.hospitalId,
        e.state,
        e.gender,
        e.minAmount,
        e.maxAmount,
        e.monthlyPt,
        e.effectiveFrom,
        e.active,
        e.notes,
      )
  }
}

data class BankTransferRowView(
  val employeeId: UUID,
  val employeeCode: String,
  val employeeName: String,
  val accountNumber: String?,
  val ifsc: String?,
  val bankName: String?,
  val pan: String?,
  val amount: BigDecimal,
  val narration: String,
  val bankDetailsComplete: Boolean,
)

data class BankTransferFileView(
  val runId: UUID,
  val fileName: String,
  val content: String,
  val rows: List<BankTransferRowView>,
  val totalAmount: BigDecimal,
  val completeCount: Int,
  val missingBankDetailsCount: Int,
  val filingId: UUID?,
)

data class StatutoryFilingView(
  val id: UUID?,
  val hospitalId: UUID,
  val payrollRunId: UUID?,
  val filingType: String,
  val periodFrom: LocalDate?,
  val periodTo: LocalDate?,
  val format: String,
  val fileName: String?,
  val content: String?,
  val employeeCount: Int,
  val totalAmount: BigDecimal,
  val status: String,
  val referenceNo: String?,
  val generatedBy: UUID?,
  val generatedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: StatutoryFiling) =
      StatutoryFilingView(
        e.id,
        e.hospitalId,
        e.payrollRunId,
        e.filingType,
        e.periodFrom,
        e.periodTo,
        e.format,
        e.fileName,
        e.content,
        e.employeeCount,
        e.totalAmount,
        e.status,
        e.referenceNo,
        e.generatedBy,
        e.generatedAt,
        e.notes,
      )
  }
}

data class PayslipView(
  val hospitalName: String?,
  val hospitalAddress: String?,
  val hospitalCity: String?,
  val hospitalRegion: String?,
  val hospitalPhone: String?,
  val hospitalEmail: String?,
  val hospitalLicense: String?,
  val runId: UUID,
  val periodStart: LocalDate,
  val periodEnd: LocalDate,
  val runStatus: String,
  val lineId: UUID?,
  val employeeId: UUID,
  val employeeCode: String?,
  val employeeName: String?,
  val designation: String?,
  val department: String?,
  val dateOfJoining: LocalDate?,
  val pan: String?,
  val uan: String?,
  val esiIpNumber: String?,
  val bankAccountMasked: String?,
  val bankName: String?,
  val bankIfsc: String?,
  val daysPresent: Int,
  val daysAbsent: Int,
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
  val generatedOn: LocalDate = LocalDate.now(),
)

// ---- biometric / coverage ----
data class BiometricDeviceDto(
  val deviceCode: String? = null,
  val name: String? = null,
  val vendor: String? = null,
  val model: String? = null,
  val serialNumber: String? = null,
  val ipAddress: String? = null,
  val port: Int? = null,
  val protocol: String? = null,
  val apiKey: String? = null,
  val location: String? = null,
  val wardId: UUID? = null,
  val syncIntervalMinutes: Int? = null,
  val directionMode: String? = null,
  val active: Boolean? = null,
  val notes: String? = null,
)

data class BiometricDeviceView(
  val id: UUID?,
  val hospitalId: UUID,
  val deviceCode: String,
  val name: String,
  val vendor: String?,
  val model: String?,
  val serialNumber: String?,
  val ipAddress: String?,
  val port: Int?,
  val protocol: String,
  val hasApiKey: Boolean,
  val location: String?,
  val wardId: UUID?,
  val syncIntervalMinutes: Int,
  val directionMode: String,
  val active: Boolean,
  val lastSyncAt: Instant?,
  val lastPunchAt: Instant?,
  val lastSyncStatus: String?,
  val notes: String?,
) {
  companion object {
    fun from(e: BiometricDevice) =
      BiometricDeviceView(
        e.id,
        e.hospitalId,
        e.deviceCode,
        e.name,
        e.vendor,
        e.model,
        e.serialNumber,
        e.ipAddress,
        e.port,
        e.protocol,
        !e.apiKey.isNullOrBlank(),
        e.location,
        e.wardId,
        e.syncIntervalMinutes,
        e.directionMode,
        e.active,
        e.lastSyncAt,
        e.lastPunchAt,
        e.lastSyncStatus,
        e.notes,
      )
  }
}

data class BiometricEnrollmentDto(
  val employeeId: UUID,
  val biometricId: String,
  val deviceId: UUID? = null,
  val fingerLabel: String? = null,
  val notes: String? = null,
)

data class BiometricEnrollmentView(
  val id: UUID?,
  val hospitalId: UUID,
  val employeeId: UUID,
  val employeeName: String? = null,
  val biometricId: String,
  val deviceId: UUID?,
  val fingerLabel: String?,
  val active: Boolean,
  val enrolledOn: LocalDate,
  val notes: String?,
) {
  companion object {
    fun from(
      e: BiometricEnrollment,
      employeeName: String? = null,
    ) = BiometricEnrollmentView(
      e.id,
      e.hospitalId,
      e.employeeId,
      employeeName,
      e.biometricId,
      e.deviceId,
      e.fingerLabel,
      e.active,
      e.enrolledOn,
      e.notes,
    )
  }
}

data class BiometricSyncPunchDto(
  val employeeId: UUID? = null,
  val biometricId: String? = null,
  val punchedAt: Instant? = null,
  val direction: String? = null,
  val rawPayload: String? = null,
  val notes: String? = null,
)

data class BiometricSyncRequestDto(
  val punches: List<BiometricSyncPunchDto> = emptyList(),
)

data class BiometricSyncResultView(
  val deviceId: UUID?,
  val deviceCode: String,
  val received: Int,
  val processed: Int,
  val skipped: Int,
  val punches: List<BiometricPunchView>,
  val errors: List<String>,
  val syncedAt: Instant,
)

data class CoverageRowView(
  val workDate: LocalDate,
  val wardId: UUID?,
  val wardName: String?,
  val role: String,
  val scheduled: Int,
  val present: Int,
  val leave: Int,
  val absent: Int,
  val coveragePct: Double?,
  val status: String,
)

// ---- staff health / immunization / indemnity / exit ----
data class StaffHealthCheckDto(
  val employeeId: UUID,
  val checkType: String? = null,
  val checkedOn: LocalDate,
  val validUntil: LocalDate? = null,
  val fitnessStatus: String? = null,
  val findings: String? = null,
  val doctorName: String? = null,
  val facility: String? = null,
  val certificateRef: String? = null,
  val notes: String? = null,
)

data class StaffHealthCheckView(
  val id: UUID?,
  val hospitalId: UUID,
  val employeeId: UUID,
  val employeeName: String?,
  val employeeCode: String?,
  val checkType: String,
  val checkedOn: LocalDate,
  val validUntil: LocalDate?,
  val fitnessStatus: String,
  val findings: String?,
  val doctorName: String?,
  val facility: String?,
  val certificateRef: String?,
  val notes: String?,
  val expired: Boolean,
) {
  companion object {
    fun from(
      e: StaffHealthCheck,
      employeeName: String?,
      employeeCode: String?,
      today: LocalDate = LocalDate.now(),
    ): StaffHealthCheckView {
      val validUntil = e.validUntil
      return StaffHealthCheckView(
        e.id,
        e.hospitalId,
        e.employeeId,
        employeeName,
        employeeCode,
        e.checkType,
        e.checkedOn,
        validUntil,
        e.fitnessStatus,
        e.findings,
        e.doctorName,
        e.facility,
        e.certificateRef,
        e.notes,
        validUntil != null && validUntil.isBefore(today),
      )
    }
  }
}

data class StaffImmunizationDto(
  val employeeId: UUID,
  val vaccineName: String,
  val doseNumber: Int? = null,
  val administeredOn: LocalDate,
  val nextDueOn: LocalDate? = null,
  val batchNumber: String? = null,
  val administeredBy: String? = null,
  val facility: String? = null,
  val certificateRef: String? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class StaffImmunizationView(
  val id: UUID?,
  val hospitalId: UUID,
  val employeeId: UUID,
  val employeeName: String?,
  val employeeCode: String?,
  val vaccineName: String,
  val doseNumber: Int,
  val administeredOn: LocalDate,
  val nextDueOn: LocalDate?,
  val batchNumber: String?,
  val administeredBy: String?,
  val facility: String?,
  val certificateRef: String?,
  val status: String,
  val notes: String?,
  val daysToNextDue: Long?,
) {
  companion object {
    fun from(
      e: StaffImmunization,
      employeeName: String?,
      employeeCode: String?,
      today: LocalDate = LocalDate.now(),
    ) = StaffImmunizationView(
      e.id,
      e.hospitalId,
      e.employeeId,
      employeeName,
      employeeCode,
      e.vaccineName,
      e.doseNumber,
      e.administeredOn,
      e.nextDueOn,
      e.batchNumber,
      e.administeredBy,
      e.facility,
      e.certificateRef,
      e.status,
      e.notes,
      e.nextDueOn?.let {
        java.time.temporal.ChronoUnit.DAYS
          .between(today, it)
      },
    )
  }
}

data class IndemnityInsuranceDto(
  val employeeId: UUID,
  val policyNumber: String,
  val insurer: String,
  val policyType: String? = null,
  val sumInsured: BigDecimal? = null,
  val premiumAmount: BigDecimal? = null,
  val coverageStart: LocalDate,
  val coverageEnd: LocalDate,
  val status: String? = null,
  val certificateRef: String? = null,
  val notes: String? = null,
)

data class IndemnityInsuranceView(
  val id: UUID?,
  val hospitalId: UUID,
  val employeeId: UUID,
  val employeeName: String?,
  val employeeCode: String?,
  val policyNumber: String,
  val insurer: String,
  val policyType: String,
  val sumInsured: BigDecimal,
  val premiumAmount: BigDecimal,
  val coverageStart: LocalDate,
  val coverageEnd: LocalDate,
  val status: String,
  val certificateRef: String?,
  val notes: String?,
  val daysToExpiry: Long,
  val effectiveStatus: String,
) {
  companion object {
    fun from(
      e: IndemnityInsurance,
      employeeName: String?,
      employeeCode: String?,
      today: LocalDate = LocalDate.now(),
    ): IndemnityInsuranceView {
      val days =
        java.time.temporal.ChronoUnit.DAYS
          .between(today, e.coverageEnd)
      val effective =
        when {
          e.status == "CANCELLED" -> "CANCELLED"
          e.coverageEnd.isBefore(today) -> "EXPIRED"
          days <= 30 -> "EXPIRING"
          else -> e.status
        }
      return IndemnityInsuranceView(
        e.id,
        e.hospitalId,
        e.employeeId,
        employeeName,
        employeeCode,
        e.policyNumber,
        e.insurer,
        e.policyType,
        e.sumInsured,
        e.premiumAmount,
        e.coverageStart,
        e.coverageEnd,
        e.status,
        e.certificateRef,
        e.notes,
        days,
        effective,
      )
    }
  }
}

data class ExitClearanceCreateDto(
  val employeeId: UUID,
  val resignationDate: LocalDate? = null,
  val lastWorkingDate: LocalDate? = null,
  val reason: String? = null,
  val notes: String? = null,
)

data class ExitClearanceItemUpdateDto(
  val cleared: Boolean,
  val remarks: String? = null,
)

data class ExitClearanceCompleteDto(
  val fullAndFinalAmount: BigDecimal? = null,
  val notes: String? = null,
)

data class ExitClearanceItemView(
  val id: UUID?,
  val exitClearanceId: UUID,
  val department: String,
  val itemName: String,
  val mandatory: Boolean,
  val cleared: Boolean,
  val clearedBy: UUID?,
  val clearedAt: Instant?,
  val remarks: String?,
) {
  companion object {
    fun from(e: ExitClearanceItem) =
      ExitClearanceItemView(
        e.id,
        e.exitClearanceId,
        e.department,
        e.itemName,
        e.mandatory,
        e.cleared,
        e.clearedBy,
        e.clearedAt,
        e.remarks,
      )
  }
}

data class ExitClearanceView(
  val id: UUID?,
  val hospitalId: UUID,
  val employeeId: UUID,
  val employeeName: String?,
  val employeeCode: String?,
  val designation: String?,
  val department: String?,
  val resignationDate: LocalDate?,
  val lastWorkingDate: LocalDate?,
  val reason: String?,
  val status: String,
  val fullAndFinalAmount: BigDecimal,
  val notes: String?,
  val completedBy: UUID?,
  val completedAt: Instant?,
  val items: List<ExitClearanceItemView>,
) {
  companion object {
    fun from(
      e: ExitClearance,
      employeeName: String?,
      employeeCode: String?,
      designation: String?,
      department: String?,
      items: List<ExitClearanceItemView>,
    ) = ExitClearanceView(
      e.id,
      e.hospitalId,
      e.employeeId,
      employeeName,
      employeeCode,
      designation,
      department,
      e.resignationDate,
      e.lastWorkingDate,
      e.reason,
      e.status,
      e.fullAndFinalAmount,
      e.notes,
      e.completedBy,
      e.completedAt,
      items,
    )
  }
}

data class ExitClearanceCertificateView(
  val hospitalName: String?,
  val clearance: ExitClearanceView,
  val generatedOn: LocalDate = LocalDate.now(),
)
