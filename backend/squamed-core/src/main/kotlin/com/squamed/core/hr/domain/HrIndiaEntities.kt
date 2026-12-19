package com.squamed.core.hr.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

@Entity
@Table(name = "organogram_seat", schema = "hr")
class OrganogramSeat(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "code", nullable = false, length = 80)
  var code: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "department", length = 120)
  var department: String? = null,
  @Column(name = "cadre", nullable = false, length = 40)
  var cadre: String = "ADMIN",
  @Column(name = "role_name", nullable = false, length = 100)
  var roleName: String,
  @Column(name = "reports_to_seat_id")
  var reportsToSeatId: UUID? = null,
  @Column(name = "level_no", nullable = false)
  var levelNo: Int = 1,
  @Column(name = "employment_type", nullable = false, length = 30)
  var employmentType: String = "FULL_TIME",
  @Column(name = "headcount", nullable = false)
  var headcount: Int = 1,
  @Column(name = "nabh_required", nullable = false)
  var nabhRequired: Boolean = false,
  @Column(name = "critical_role", nullable = false)
  var criticalRole: Boolean = false,
  @Column(name = "description", length = 600)
  var description: String? = null,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
) : BaseEntity()

@Entity
@Table(name = "organogram_assignment", schema = "hr")
class OrganogramAssignment(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "seat_id", nullable = false)
  var seatId: UUID,
  @Column(name = "employee_id", nullable = false)
  var employeeId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "effective_from", nullable = false)
  var effectiveFrom: LocalDate = LocalDate.now(),
  @Column(name = "effective_to")
  var effectiveTo: LocalDate? = null,
  @Column(name = "primary_assignment", nullable = false)
  var primaryAssignment: Boolean = true,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "consultant", schema = "hr")
class Consultant(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "employee_id")
  var employeeId: UUID? = null,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "doctor_name", nullable = false, length = 200)
  var doctorName: String,
  @Column(name = "registration_number", length = 80)
  var registrationNumber: String? = null,
  @Column(name = "qualification", length = 255)
  var qualification: String? = null,
  @Column(name = "specialty", length = 160)
  var specialty: String? = null,
  @Column(name = "department", length = 120)
  var department: String? = null,
  @Column(name = "department_id")
  var departmentId: UUID? = null,
  @Column(name = "consultant_type", nullable = false, length = 30)
  var consultantType: String = "VISITING",
  @Column(name = "opd_days", length = 120)
  var opdDays: String? = null,
  @Column(name = "sessions_per_week", nullable = false)
  var sessionsPerWeek: Int = 2,
  @Column(name = "session_fee", nullable = false, precision = 12, scale = 2)
  var sessionFee: BigDecimal = BigDecimal.ZERO,
  @Column(name = "consultation_share_pct", nullable = false, precision = 5, scale = 2)
  var consultationSharePct: BigDecimal = BigDecimal.ZERO,
  @Column(name = "tds_pct", nullable = false, precision = 5, scale = 2)
  var tdsPct: BigDecimal = BigDecimal("10.00"),
  @Column(name = "tds_section", nullable = false, length = 20)
  var tdsSection: String = "194J",
  @Column(name = "billing_service_code", length = 80)
  var billingServiceCode: String? = null,
  @Column(name = "schedule_template_id")
  var scheduleTemplateId: UUID? = null,
  @Column(name = "scheduling_visiting_consultant_id")
  var schedulingVisitingConsultantId: UUID? = null,
  @Column(name = "contract_ref", length = 120)
  var contractRef: String? = null,
  @Column(name = "contract_start")
  var contractStart: LocalDate? = null,
  @Column(name = "contract_end")
  var contractEnd: LocalDate? = null,
  @Column(name = "onboarding_status", nullable = false, length = 20)
  var onboardingStatus: String = "PENDING",
  @Column(name = "pan", length = 20)
  var pan: String? = null,
  @Column(name = "bank_account_number", length = 40)
  var bankAccountNumber: String? = null,
  @Column(name = "bank_ifsc", length = 20)
  var bankIfsc: String? = null,
  @Column(name = "bank_name", length = 120)
  var bankName: String? = null,
  @Column(name = "phone", length = 30)
  var phone: String? = null,
  @Column(name = "email", length = 150)
  var email: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "consultant_session", schema = "hr")
class ConsultantSession(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "consultant_id", nullable = false)
  var consultantId: UUID,
  @Column(name = "schedule_template_id")
  var scheduleTemplateId: UUID? = null,
  @Column(name = "opd_session_id")
  var opdSessionId: UUID? = null,
  @Column(name = "department_id")
  var departmentId: UUID? = null,
  @Column(name = "session_date", nullable = false)
  var sessionDate: LocalDate,
  @Column(name = "weekday")
  var weekday: Int? = null,
  @Column(name = "start_time", nullable = false)
  var startTime: LocalTime,
  @Column(name = "end_time", nullable = false)
  var endTime: LocalTime,
  @Column(name = "session_type", nullable = false, length = 30)
  var sessionType: String = "OPD",
  @Column(name = "room", length = 80)
  var room: String? = null,
  @Column(name = "token_cap", nullable = false)
  var tokenCap: Int = 30,
  @Column(name = "fee_amount", nullable = false, precision = 12, scale = 2)
  var feeAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SCHEDULED",
  @Column(name = "notes", length = 400)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "consultant_onboarding_item", schema = "hr")
class ConsultantOnboardingItem(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "consultant_id", nullable = false)
  var consultantId: UUID,
  @Column(name = "item_code", nullable = false, length = 60)
  var itemCode: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "mandatory", nullable = false)
  var mandatory: Boolean = true,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "due_on")
  var dueOn: LocalDate? = null,
  @Column(name = "completed_on")
  var completedOn: LocalDate? = null,
  @Column(name = "verified_by")
  var verifiedBy: UUID? = null,
  @Column(name = "document_ref", length = 200)
  var documentRef: String? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "consultant_payout", schema = "hr")
class ConsultantPayout(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "consultant_id", nullable = false)
  var consultantId: UUID,
  @Column(name = "period_start", nullable = false)
  var periodStart: LocalDate,
  @Column(name = "period_end", nullable = false)
  var periodEnd: LocalDate,
  @Column(name = "sessions_count", nullable = false)
  var sessionsCount: Int = 0,
  @Column(name = "session_fee_total", nullable = false, precision = 14, scale = 2)
  var sessionFeeTotal: BigDecimal = BigDecimal.ZERO,
  @Column(name = "consultation_gross", nullable = false, precision = 14, scale = 2)
  var consultationGross: BigDecimal = BigDecimal.ZERO,
  @Column(name = "consultation_share_amount", nullable = false, precision = 14, scale = 2)
  var consultationShareAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "tds_section", nullable = false, length = 20)
  var tdsSection: String = "194J",
  @Column(name = "tds_rate", nullable = false, precision = 5, scale = 2)
  var tdsRate: BigDecimal = BigDecimal.ZERO,
  @Column(name = "tds_amount", nullable = false, precision = 14, scale = 2)
  var tdsAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "other_deductions", nullable = false, precision = 14, scale = 2)
  var otherDeductions: BigDecimal = BigDecimal.ZERO,
  @Column(name = "net_payout", nullable = false, precision = 14, scale = 2)
  var netPayout: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "invoice_ref", length = 120)
  var invoiceRef: String? = null,
  @Column(name = "billing_ref")
  var billingRef: UUID? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
  @Column(name = "paid_at")
  var paidAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "employee_statutory_profile", schema = "hr")
class EmployeeStatutoryProfile(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "employee_id", nullable = false)
  var employeeId: UUID,
  @Column(name = "state", nullable = false, length = 100)
  var state: String = "DEFAULT",
  @Column(name = "pf_uan", length = 30)
  var pfUan: String? = null,
  @Column(name = "pf_member", nullable = false)
  var pfMember: Boolean = true,
  @Column(name = "pf_exempt", nullable = false)
  var pfExempt: Boolean = false,
  @Column(name = "esi_ip_number", length = 40)
  var esiIpNumber: String? = null,
  @Column(name = "esi_eligible", nullable = false)
  var esiEligible: Boolean = true,
  @Column(name = "pan", length = 20)
  var pan: String? = null,
  @Column(name = "aadhaar_last4", length = 4)
  var aadhaarLast4: String? = null,
  @Column(name = "bank_account_number", length = 40)
  var bankAccountNumber: String? = null,
  @Column(name = "bank_ifsc", length = 20)
  var bankIfsc: String? = null,
  @Column(name = "bank_name", length = 120)
  var bankName: String? = null,
  @Column(name = "account_holder_name", length = 200)
  var accountHolderName: String? = null,
  @Column(name = "tds_194j_applicable", nullable = false)
  var tds194jApplicable: Boolean = false,
  @Column(name = "tds_rate", nullable = false, precision = 5, scale = 2)
  var tdsRate: BigDecimal = BigDecimal("10.00"),
  @Column(name = "biometric_id", length = 120)
  var biometricId: String? = null,
  @Column(name = "date_of_joining")
  var dateOfJoining: LocalDate? = null,
  @Column(name = "exit_date")
  var exitDate: LocalDate? = null,
) : BaseEntity()

@Entity
@Table(name = "professional_tax_slab", schema = "hr")
class ProfessionalTaxSlab(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "state", nullable = false, length = 100)
  var state: String,
  @Column(name = "gender", nullable = false, length = 20)
  var gender: String = "ALL",
  @Column(name = "min_amount", nullable = false, precision = 12, scale = 2)
  var minAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "max_amount", precision = 12, scale = 2)
  var maxAmount: BigDecimal? = null,
  @Column(name = "monthly_pt", nullable = false, precision = 10, scale = 2)
  var monthlyPt: BigDecimal = BigDecimal.ZERO,
  @Column(name = "effective_from", nullable = false)
  var effectiveFrom: LocalDate = LocalDate.of(2026, 4, 1),
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "statutory_filing", schema = "hr")
class StatutoryFiling(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "payroll_run_id")
  var payrollRunId: UUID? = null,
  @Column(name = "filing_type", nullable = false, length = 30)
  var filingType: String,
  @Column(name = "period_from")
  var periodFrom: LocalDate? = null,
  @Column(name = "period_to")
  var periodTo: LocalDate? = null,
  @Column(name = "format", nullable = false, length = 20)
  var format: String = "CSV",
  @Column(name = "file_name", length = 200)
  var fileName: String? = null,
  @Column(name = "content")
  var content: String? = null,
  @Column(name = "employee_count", nullable = false)
  var employeeCount: Int = 0,
  @Column(name = "total_amount", nullable = false, precision = 14, scale = 2)
  var totalAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "GENERATED",
  @Column(name = "reference_no", length = 80)
  var referenceNo: String? = null,
  @Column(name = "generated_by")
  var generatedBy: UUID? = null,
  @Column(name = "generated_at", nullable = false)
  var generatedAt: Instant = Instant.now(),
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "biometric_device", schema = "hr")
class BiometricDevice(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "device_code", nullable = false, length = 80)
  var deviceCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "vendor", length = 120)
  var vendor: String? = null,
  @Column(name = "model", length = 120)
  var model: String? = null,
  @Column(name = "serial_number", length = 120)
  var serialNumber: String? = null,
  @Column(name = "ip_address", length = 60)
  var ipAddress: String? = null,
  @Column(name = "port")
  var port: Int? = null,
  @Column(name = "protocol", nullable = false, length = 40)
  var protocol: String = "PUSH_API",
  @Column(name = "api_key", length = 200)
  var apiKey: String? = null,
  @Column(name = "location", length = 160)
  var location: String? = null,
  @Column(name = "ward_id")
  var wardId: UUID? = null,
  @Column(name = "sync_interval_minutes", nullable = false)
  var syncIntervalMinutes: Int = 15,
  @Column(name = "direction_mode", nullable = false, length = 20)
  var directionMode: String = "BOTH",
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
  @Column(name = "last_sync_at")
  var lastSyncAt: Instant? = null,
  @Column(name = "last_punch_at")
  var lastPunchAt: Instant? = null,
  @Column(name = "last_sync_status", length = 30)
  var lastSyncStatus: String? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "biometric_enrollment", schema = "hr")
class BiometricEnrollment(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "employee_id", nullable = false)
  var employeeId: UUID,
  @Column(name = "biometric_id", nullable = false, length = 120)
  var biometricId: String,
  @Column(name = "device_id")
  var deviceId: UUID? = null,
  @Column(name = "finger_label", length = 40)
  var fingerLabel: String? = null,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
  @Column(name = "enrolled_on", nullable = false)
  var enrolledOn: LocalDate = LocalDate.now(),
  @Column(name = "notes", length = 400)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "staff_health_check", schema = "hr")
class StaffHealthCheck(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "employee_id", nullable = false)
  var employeeId: UUID,
  @Column(name = "check_type", nullable = false, length = 60)
  var checkType: String = "ANNUAL_MEDICAL",
  @Column(name = "checked_on", nullable = false)
  var checkedOn: LocalDate,
  @Column(name = "valid_until")
  var validUntil: LocalDate? = null,
  @Column(name = "fitness_status", nullable = false, length = 30)
  var fitnessStatus: String = "FIT",
  @Column(name = "findings", length = 1000)
  var findings: String? = null,
  @Column(name = "doctor_name", length = 160)
  var doctorName: String? = null,
  @Column(name = "facility", length = 160)
  var facility: String? = null,
  @Column(name = "certificate_ref", length = 160)
  var certificateRef: String? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "staff_immunization", schema = "hr")
class StaffImmunization(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "employee_id", nullable = false)
  var employeeId: UUID,
  @Column(name = "vaccine_name", nullable = false, length = 120)
  var vaccineName: String,
  @Column(name = "dose_number", nullable = false)
  var doseNumber: Int = 1,
  @Column(name = "administered_on", nullable = false)
  var administeredOn: LocalDate,
  @Column(name = "next_due_on")
  var nextDueOn: LocalDate? = null,
  @Column(name = "batch_number", length = 80)
  var batchNumber: String? = null,
  @Column(name = "administered_by", length = 160)
  var administeredBy: String? = null,
  @Column(name = "facility", length = 160)
  var facility: String? = null,
  @Column(name = "certificate_ref", length = 160)
  var certificateRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPLETED",
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "indemnity_insurance", schema = "hr")
class IndemnityInsurance(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "employee_id", nullable = false)
  var employeeId: UUID,
  @Column(name = "policy_number", nullable = false, length = 100)
  var policyNumber: String,
  @Column(name = "insurer", nullable = false, length = 200)
  var insurer: String,
  @Column(name = "policy_type", nullable = false, length = 40)
  var policyType: String = "PROFESSIONAL_INDEMNITY",
  @Column(name = "sum_insured", nullable = false, precision = 14, scale = 2)
  var sumInsured: BigDecimal = BigDecimal.ZERO,
  @Column(name = "premium_amount", nullable = false, precision = 12, scale = 2)
  var premiumAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "coverage_start", nullable = false)
  var coverageStart: LocalDate,
  @Column(name = "coverage_end", nullable = false)
  var coverageEnd: LocalDate,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "certificate_ref", length = 160)
  var certificateRef: String? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "exit_clearance", schema = "hr")
class ExitClearance(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "employee_id", nullable = false)
  var employeeId: UUID,
  @Column(name = "resignation_date")
  var resignationDate: LocalDate? = null,
  @Column(name = "last_working_date")
  var lastWorkingDate: LocalDate? = null,
  @Column(name = "reason", length = 400)
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "INITIATED",
  @Column(name = "full_and_final_amount", nullable = false, precision = 14, scale = 2)
  var fullAndFinalAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
  @Column(name = "completed_by")
  var completedBy: UUID? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "exit_clearance_item", schema = "hr")
class ExitClearanceItem(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "exit_clearance_id", nullable = false)
  var exitClearanceId: UUID,
  @Column(name = "department", nullable = false, length = 80)
  var department: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "mandatory", nullable = false)
  var mandatory: Boolean = true,
  @Column(name = "cleared", nullable = false)
  var cleared: Boolean = false,
  @Column(name = "cleared_by")
  var clearedBy: UUID? = null,
  @Column(name = "cleared_at")
  var clearedAt: Instant? = null,
  @Column(name = "remarks", length = 400)
  var remarks: String? = null,
) : BaseEntity()
