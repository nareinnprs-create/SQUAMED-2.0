package com.squamed.core.hrpay.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "payroll_run", schema = "hrpay")
class HrPayPayrollRun(
  hospitalId: UUID,
  @Column(name = "period_month", nullable = false, length = 20)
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
  @Column(name = "total_gratuity_inr", nullable = false, precision = 14, scale = 2)
  var totalGratuityInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total_bonus_inr", nullable = false, precision = 14, scale = 2)
  var totalBonusInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
  @Column(name = "paid_at")
  var paidAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "payslip_line", schema = "hrpay")
class HrPayPayslipLine(
  hospitalId: UUID,
  @Column(name = "payroll_run_id")
  var payrollRunId: UUID? = null,
  @Column(name = "staff_name", nullable = false, length = 160)
  var staffName: String,
  @Column(name = "gross_inr", nullable = false, precision = 14, scale = 2)
  var grossInr: BigDecimal,
  @Column(name = "pf_inr", nullable = false, precision = 14, scale = 2)
  var pfInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "esi_inr", nullable = false, precision = 14, scale = 2)
  var esiInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "pt_inr", nullable = false, precision = 14, scale = 2)
  var ptInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "tds_inr", nullable = false, precision = 14, scale = 2)
  var tdsInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "net_inr", nullable = false, precision = 14, scale = 2)
  var netInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPUTED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "biometric_device", schema = "hrpay")
class HrPayBiometricDevice(
  hospitalId: UUID,
  @Column(name = "device_code", nullable = false, length = 80)
  var deviceCode: String,
  @Column(name = "location", nullable = false, length = 160)
  var location: String,
  @Column(name = "last_sync_at")
  var lastSyncAt: Instant? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "attendance_record", schema = "hrpay")
class HrPayAttendanceRecord(
  hospitalId: UUID,
  @Column(name = "staff_name", nullable = false, length = 160)
  var staffName: String,
  @Column(name = "work_date", nullable = false)
  var workDate: LocalDate,
  @Column(name = "punch_in")
  var punchIn: Instant? = null,
  @Column(name = "punch_out")
  var punchOut: Instant? = null,
  @Column(name = "hours_worked", precision = 5, scale = 2)
  var hoursWorked: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PRESENT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "credential_privilege", schema = "hrpay")
class HrPayCredentialPrivilege(
  hospitalId: UUID,
  @Column(name = "staff_name", nullable = false, length = 160)
  var staffName: String,
  @Column(name = "council_reg_no", length = 80)
  var councilRegNo: String? = null,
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
@Table(name = "visiting_consultant", schema = "hrpay")
class HrPayVisitingConsultant(
  hospitalId: UUID,
  @Column(name = "consultant_name", nullable = false, length = 160)
  var consultantName: String,
  @Column(name = "specialty", length = 120)
  var specialty: String? = null,
  @Column(name = "payout_model", length = 80)
  var payoutModel: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "recruitment_opening", schema = "hrpay")
class HrPayRecruitmentOpening(
  hospitalId: UUID,
  @Column(name = "position", nullable = false, length = 160)
  var position: String,
  @Column(name = "department", length = 120)
  var department: String? = null,
  @Column(name = "vacancies", nullable = false)
  var vacancies: Int = 1,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "candidate_application", schema = "hrpay")
class HrPayCandidateApplication(
  hospitalId: UUID,
  @Column(name = "opening_id")
  var openingId: UUID? = null,
  @Column(name = "candidate_name", nullable = false, length = 160)
  var candidateName: String,
  @Column(name = "stage", nullable = false, length = 20)
  var stage: String = "APPLIED",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "APPLIED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "competency_training", schema = "hrpay")
class HrPayCompetencyTraining(
  hospitalId: UUID,
  @Column(name = "staff_name", nullable = false, length = 160)
  var staffName: String,
  @Column(name = "course_name", nullable = false, length = 200)
  var courseName: String,
  @Column(name = "due_date")
  var dueDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ASSIGNED",
  @Column(name = "completed_on")
  var completedOn: LocalDate? = null,
) : HospitalScopedEntity(hospitalId)
