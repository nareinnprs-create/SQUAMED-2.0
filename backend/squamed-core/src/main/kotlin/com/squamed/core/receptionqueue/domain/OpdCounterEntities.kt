package com.squamed.core.receptionqueue.domain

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
@Table(name = "opd_fee_rule", schema = "reception")
class OpdFeeRule(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "department_id")
  var departmentId: UUID? = null,
  @Column(name = "doctor_id")
  var doctorId: UUID? = null,
  @Column(name = "case_type", nullable = false, length = 20)
  var caseType: String = "new_case",
  @Column(name = "consultation_fee_inr", nullable = false, precision = 12, scale = 2)
  var consultationFeeInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "case_paper_fee_inr", nullable = false, precision = 12, scale = 2)
  var casePaperFeeInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "free_follow_up_days")
  var freeFollowUpDays: Int? = null,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
) : BaseEntity()

@Entity
@Table(name = "opd_case_paper", schema = "reception")
class OpdCasePaper(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "visit_id", nullable = false)
  var visitId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "doctor_id")
  var doctorId: UUID? = null,
  @Column(name = "department_id")
  var departmentId: UUID? = null,
  @Column(name = "chief_complaint", columnDefinition = "text")
  var chiefComplaint: String? = null,
  @Column(name = "history", columnDefinition = "text")
  var history: String? = null,
  @Column(name = "examination", columnDefinition = "text")
  var examination: String? = null,
  @Column(name = "diagnosis", columnDefinition = "text")
  var diagnosis: String? = null,
  @Column(name = "advice", columnDefinition = "text")
  var advice: String? = null,
  @Column(name = "investigations", columnDefinition = "text")
  var investigations: String? = null,
  @Column(name = "follow_up_date")
  var followUpDate: LocalDate? = null,
  @Column(name = "follow_up_instructions", columnDefinition = "text")
  var followUpInstructions: String? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "external_referral", schema = "reception")
class ExternalReferral(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "visit_id")
  var visitId: UUID? = null,
  @Column(name = "referral_number", nullable = false, length = 40)
  var referralNumber: String,
  @Column(name = "referral_date", nullable = false)
  var referralDate: LocalDate = LocalDate.now(),
  @Column(name = "referring_doctor_name", nullable = false, length = 160)
  var referringDoctorName: String,
  @Column(name = "referring_doctor_registration", length = 60)
  var referringDoctorRegistration: String? = null,
  @Column(name = "referring_hospital", length = 200)
  var referringHospital: String? = null,
  @Column(name = "referring_phone", length = 30)
  var referringPhone: String? = null,
  @Column(name = "referring_email", length = 150)
  var referringEmail: String? = null,
  @Column(name = "referred_to_department_id")
  var referredToDepartmentId: UUID? = null,
  @Column(name = "referred_to_doctor_name", length = 160)
  var referredToDoctorName: String? = null,
  @Column(name = "referred_to_facility", length = 200)
  var referredToFacility: String? = null,
  @Column(name = "diagnosis", columnDefinition = "text")
  var diagnosis: String? = null,
  @Column(name = "reason", columnDefinition = "text")
  var reason: String? = null,
  @Column(name = "referral_letter", columnDefinition = "text")
  var referralLetter: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "received",
  @Column(name = "tracking_notes", columnDefinition = "text")
  var trackingNotes: String? = null,
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "external_referral_commission", schema = "reception")
class ExternalReferralCommission(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "referral_id", nullable = false)
  var referralId: UUID,
  @Column(name = "referring_doctor_name", nullable = false, length = 160)
  var referringDoctorName: String,
  @Column(name = "referring_doctor_registration", length = 60)
  var referringDoctorRegistration: String? = null,
  @Column(name = "referring_hospital", length = 200)
  var referringHospital: String? = null,
  @Column(name = "commission_type", nullable = false, length = 20)
  var commissionType: String = "fixed",
  @Column(name = "commission_value", nullable = false, precision = 12, scale = 2)
  var commissionValue: BigDecimal = BigDecimal.ZERO,
  @Column(name = "base_amount_inr", precision = 12, scale = 2)
  var baseAmountInr: BigDecimal? = null,
  @Column(name = "commission_amount_inr", nullable = false, precision = 12, scale = 2)
  var commissionAmountInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "payout_status", nullable = false, length = 20)
  var payoutStatus: String = "pending",
  @Column(name = "payout_date")
  var payoutDate: LocalDate? = null,
  @Column(name = "payout_reference", length = 80)
  var payoutReference: String? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "visiting_consultant", schema = "scheduling")
class VisitingConsultant(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "doctor_id")
  var doctorId: UUID? = null,
  @Column(name = "full_name", nullable = false, length = 160)
  var fullName: String,
  @Column(name = "registration_number", length = 60)
  var registrationNumber: String? = null,
  @Column(name = "qualification", length = 160)
  var qualification: String? = null,
  @Column(name = "specialty", length = 120)
  var specialty: String? = null,
  @Column(name = "department_id")
  var departmentId: UUID? = null,
  @Column(name = "phone", length = 30)
  var phone: String? = null,
  @Column(name = "email", length = 150)
  var email: String? = null,
  @Column(name = "visit_fee_inr", nullable = false, precision = 12, scale = 2)
  var visitFeeInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "commission_percent", nullable = false, precision = 5, scale = 2)
  var commissionPercent: BigDecimal = BigDecimal.ZERO,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
) : BaseEntity()

@Entity
@Table(name = "opd_session", schema = "scheduling")
class OpdSession(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "doctor_id")
  var doctorId: UUID? = null,
  @Column(name = "visiting_consultant_id")
  var visitingConsultantId: UUID? = null,
  @Column(name = "department_id")
  var departmentId: UUID? = null,
  @Column(name = "weekday", nullable = false)
  var weekday: Int,
  @Column(name = "session", nullable = false, length = 20)
  var session: String = "morning",
  @Column(name = "start_time", nullable = false)
  var startTime: LocalTime,
  @Column(name = "end_time", nullable = false)
  var endTime: LocalTime,
  @Column(name = "token_cap", nullable = false)
  var tokenCap: Int = 30,
  @Column(name = "room_number", length = 40)
  var roomNumber: String? = null,
  @Column(name = "consultant_type", nullable = false, length = 20)
  var consultantType: String = "regular",
  @Column(name = "valid_from")
  var validFrom: LocalDate? = null,
  @Column(name = "valid_to")
  var validTo: LocalDate? = null,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
) : BaseEntity()

@Entity
@Table(name = "emergency_duty_roster", schema = "scheduling")
class EmergencyDutyRoster(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "duty_date", nullable = false)
  var dutyDate: LocalDate,
  @Column(name = "shift", nullable = false, length = 20)
  var shift: String = "morning",
  @Column(name = "doctor_id")
  var doctorId: UUID? = null,
  @Column(name = "staff_name", length = 160)
  var staffName: String? = null,
  @Column(name = "department_id")
  var departmentId: UUID? = null,
  @Column(name = "duty_role", nullable = false, length = 60)
  var dutyRole: String = "duty_doctor",
  @Column(name = "phone", length = 30)
  var phone: String? = null,
  @Column(name = "notes", length = 500)
  var notes: String? = null,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
) : BaseEntity()
