package com.squamed.core.receptionqueue.api

import com.squamed.core.receptionqueue.domain.EmergencyDutyRoster
import com.squamed.core.receptionqueue.domain.ExternalReferral
import com.squamed.core.receptionqueue.domain.ExternalReferralCommission
import com.squamed.core.receptionqueue.domain.OpdCasePaper
import com.squamed.core.receptionqueue.domain.OpdFeeRule
import com.squamed.core.receptionqueue.domain.OpdSession
import com.squamed.core.receptionqueue.domain.VisitingConsultant
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

// -- OPD fee rules and quote ---------------------------------------------------------------

data class OpdFeeRuleCreateDto(
  val hospitalId: UUID? = null,
  val departmentId: UUID? = null,
  val doctorId: UUID? = null,
  val caseType: String? = null,
  val consultationFeeInr: BigDecimal? = null,
  val casePaperFeeInr: BigDecimal? = null,
  val freeFollowUpDays: Int? = null,
  val active: Boolean? = null,
)

data class OpdFeeRuleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val departmentId: UUID?,
  val doctorId: UUID?,
  val caseType: String,
  val consultationFeeInr: BigDecimal,
  val casePaperFeeInr: BigDecimal,
  val freeFollowUpDays: Int?,
  val active: Boolean,
  val createdAt: Instant? = null,
) {
  companion object {
    fun from(entity: OpdFeeRule) =
      OpdFeeRuleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        departmentId = entity.departmentId,
        doctorId = entity.doctorId,
        caseType = entity.caseType,
        consultationFeeInr = entity.consultationFeeInr,
        casePaperFeeInr = entity.casePaperFeeInr,
        freeFollowUpDays = entity.freeFollowUpDays,
        active = entity.active,
        createdAt = entity.createdAt,
      )
  }
}

data class OpdFeeQuoteDto(
  val caseType: String,
  val consultationFeeInr: BigDecimal,
  val casePaperFeeInr: BigDecimal,
  val totalFeeInr: BigDecimal,
  val feeWaived: Boolean,
  val freeFollowUpDays: Int?,
  val feeRuleId: UUID?,
  val followUpOf: UUID? = null,
  val priorVisitNumber: String? = null,
  val priorVisitAt: Instant? = null,
)

// -- OPD case paper ------------------------------------------------------------------------

data class OpdCasePaperSaveDto(
  val doctorId: UUID? = null,
  val departmentId: UUID? = null,
  val chiefComplaint: String? = null,
  val history: String? = null,
  val examination: String? = null,
  val diagnosis: String? = null,
  val advice: String? = null,
  val investigations: String? = null,
  val followUpDate: LocalDate? = null,
  val followUpInstructions: String? = null,
  val notes: String? = null,
)

data class OpdCasePaperDto(
  val id: UUID? = null,
  val hospitalId: UUID?,
  val visitId: UUID?,
  val patientId: UUID?,
  val doctorId: UUID? = null,
  val departmentId: UUID? = null,
  val chiefComplaint: String? = null,
  val history: String? = null,
  val examination: String? = null,
  val diagnosis: String? = null,
  val advice: String? = null,
  val investigations: String? = null,
  val followUpDate: LocalDate? = null,
  val followUpInstructions: String? = null,
  val notes: String? = null,
  val updatedAt: Instant? = null,
) {
  companion object {
    fun from(entity: OpdCasePaper) =
      OpdCasePaperDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        visitId = entity.visitId,
        patientId = entity.patientId,
        doctorId = entity.doctorId,
        departmentId = entity.departmentId,
        chiefComplaint = entity.chiefComplaint,
        history = entity.history,
        examination = entity.examination,
        diagnosis = entity.diagnosis,
        advice = entity.advice,
        investigations = entity.investigations,
        followUpDate = entity.followUpDate,
        followUpInstructions = entity.followUpInstructions,
        notes = entity.notes,
        updatedAt = entity.updatedAt,
      )
  }
}

// -- External referral doctor workflow -----------------------------------------------------

data class ExternalReferralCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val visitId: UUID? = null,
  val referralDate: LocalDate? = null,
  val referringDoctorName: String? = null,
  val referringDoctorRegistration: String? = null,
  val referringHospital: String? = null,
  val referringPhone: String? = null,
  val referringEmail: String? = null,
  val referredToDepartmentId: UUID? = null,
  val referredToDoctorName: String? = null,
  val referredToFacility: String? = null,
  val diagnosis: String? = null,
  val reason: String? = null,
  val referralLetter: String? = null,
  val status: String? = null,
  val trackingNotes: String? = null,
)

data class ExternalReferralStatusUpdateDto(
  val status: String? = null,
  val trackingNotes: String? = null,
)

data class ExternalReferralDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val patientName: String? = null,
  val patientMrn: String? = null,
  val visitId: UUID? = null,
  val visitNumber: String? = null,
  val referralNumber: String,
  val referralDate: LocalDate,
  val referringDoctorName: String,
  val referringDoctorRegistration: String? = null,
  val referringHospital: String? = null,
  val referringPhone: String? = null,
  val referringEmail: String? = null,
  val referredToDepartmentId: UUID? = null,
  val referredToDepartmentName: String? = null,
  val referredToDoctorName: String? = null,
  val referredToFacility: String? = null,
  val diagnosis: String? = null,
  val reason: String? = null,
  val referralLetter: String? = null,
  val status: String,
  val trackingNotes: String? = null,
  val closedAt: Instant? = null,
  val createdAt: Instant? = null,
  val updatedAt: Instant? = null,
) {
  companion object {
    fun from(
      entity: ExternalReferral,
      patientName: String? = null,
      patientMrn: String? = null,
      visitNumber: String? = null,
      departmentName: String? = null,
    ) = ExternalReferralDto(
      id = entity.id,
      hospitalId = entity.hospitalId,
      patientId = entity.patientId,
      patientName = patientName,
      patientMrn = patientMrn,
      visitId = entity.visitId,
      visitNumber = visitNumber,
      referralNumber = entity.referralNumber,
      referralDate = entity.referralDate,
      referringDoctorName = entity.referringDoctorName,
      referringDoctorRegistration = entity.referringDoctorRegistration,
      referringHospital = entity.referringHospital,
      referringPhone = entity.referringPhone,
      referringEmail = entity.referringEmail,
      referredToDepartmentId = entity.referredToDepartmentId,
      referredToDepartmentName = departmentName,
      referredToDoctorName = entity.referredToDoctorName,
      referredToFacility = entity.referredToFacility,
      diagnosis = entity.diagnosis,
      reason = entity.reason,
      referralLetter = entity.referralLetter,
      status = entity.status,
      trackingNotes = entity.trackingNotes,
      closedAt = entity.closedAt,
      createdAt = entity.createdAt,
      updatedAt = entity.updatedAt,
    )
  }
}

data class ExternalReferralCommissionCreateDto(
  val referringDoctorName: String? = null,
  val referringDoctorRegistration: String? = null,
  val referringHospital: String? = null,
  val commissionType: String? = null,
  val commissionValue: BigDecimal? = null,
  val baseAmountInr: BigDecimal? = null,
  val commissionAmountInr: BigDecimal? = null,
  val payoutStatus: String? = null,
  val payoutDate: LocalDate? = null,
  val payoutReference: String? = null,
  val notes: String? = null,
)

data class ExternalReferralCommissionStatusDto(
  val payoutStatus: String? = null,
  val payoutDate: LocalDate? = null,
  val payoutReference: String? = null,
  val notes: String? = null,
)

data class ExternalReferralCommissionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val referralId: UUID?,
  val referringDoctorName: String,
  val referringDoctorRegistration: String? = null,
  val referringHospital: String? = null,
  val commissionType: String,
  val commissionValue: BigDecimal,
  val baseAmountInr: BigDecimal? = null,
  val commissionAmountInr: BigDecimal,
  val payoutStatus: String,
  val payoutDate: LocalDate? = null,
  val payoutReference: String? = null,
  val notes: String? = null,
  val createdAt: Instant? = null,
  val updatedAt: Instant? = null,
) {
  companion object {
    fun from(entity: ExternalReferralCommission) =
      ExternalReferralCommissionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        referralId = entity.referralId,
        referringDoctorName = entity.referringDoctorName,
        referringDoctorRegistration = entity.referringDoctorRegistration,
        referringHospital = entity.referringHospital,
        commissionType = entity.commissionType,
        commissionValue = entity.commissionValue,
        baseAmountInr = entity.baseAmountInr,
        commissionAmountInr = entity.commissionAmountInr,
        payoutStatus = entity.payoutStatus,
        payoutDate = entity.payoutDate,
        payoutReference = entity.payoutReference,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

// -- OPD scheduling ------------------------------------------------------------------------

data class OpdSessionSaveDto(
  val hospitalId: UUID? = null,
  val doctorId: UUID? = null,
  val visitingConsultantId: UUID? = null,
  val departmentId: UUID? = null,
  val weekday: Int? = null,
  val session: String? = null,
  val startTime: LocalTime? = null,
  val endTime: LocalTime? = null,
  val tokenCap: Int? = null,
  val roomNumber: String? = null,
  val consultantType: String? = null,
  val validFrom: LocalDate? = null,
  val validTo: LocalDate? = null,
  val active: Boolean? = null,
)

data class OpdSessionView(
  val id: UUID?,
  val hospitalId: UUID?,
  val doctorId: UUID? = null,
  val doctorName: String? = null,
  val visitingConsultantId: UUID? = null,
  val visitingConsultantName: String? = null,
  val departmentId: UUID? = null,
  val departmentName: String? = null,
  val weekday: Int,
  val session: String,
  val startTime: LocalTime,
  val endTime: LocalTime,
  val tokenCap: Int,
  val roomNumber: String? = null,
  val consultantType: String,
  val validFrom: LocalDate? = null,
  val validTo: LocalDate? = null,
  val active: Boolean,
) {
  companion object {
    fun from(
      entity: OpdSession,
      doctorName: String? = null,
      visitingConsultantName: String? = null,
      departmentName: String? = null,
    ) = OpdSessionView(
      id = entity.id,
      hospitalId = entity.hospitalId,
      doctorId = entity.doctorId,
      doctorName = doctorName,
      visitingConsultantId = entity.visitingConsultantId,
      visitingConsultantName = visitingConsultantName,
      departmentId = entity.departmentId,
      departmentName = departmentName,
      weekday = entity.weekday,
      session = entity.session,
      startTime = entity.startTime,
      endTime = entity.endTime,
      tokenCap = entity.tokenCap,
      roomNumber = entity.roomNumber,
      consultantType = entity.consultantType,
      validFrom = entity.validFrom,
      validTo = entity.validTo,
      active = entity.active,
    )
  }
}

data class VisitingConsultantSaveDto(
  val hospitalId: UUID? = null,
  val doctorId: UUID? = null,
  val fullName: String? = null,
  val registrationNumber: String? = null,
  val qualification: String? = null,
  val specialty: String? = null,
  val departmentId: UUID? = null,
  val phone: String? = null,
  val email: String? = null,
  val visitFeeInr: BigDecimal? = null,
  val commissionPercent: BigDecimal? = null,
  val active: Boolean? = null,
)

data class VisitingConsultantView(
  val id: UUID?,
  val hospitalId: UUID?,
  val doctorId: UUID? = null,
  val fullName: String,
  val registrationNumber: String? = null,
  val qualification: String? = null,
  val specialty: String? = null,
  val departmentId: UUID? = null,
  val departmentName: String? = null,
  val phone: String? = null,
  val email: String? = null,
  val visitFeeInr: BigDecimal,
  val commissionPercent: BigDecimal,
  val active: Boolean,
) {
  companion object {
    fun from(
      entity: VisitingConsultant,
      departmentName: String? = null,
    ) = VisitingConsultantView(
      id = entity.id,
      hospitalId = entity.hospitalId,
      doctorId = entity.doctorId,
      fullName = entity.fullName,
      registrationNumber = entity.registrationNumber,
      qualification = entity.qualification,
      specialty = entity.specialty,
      departmentId = entity.departmentId,
      departmentName = departmentName,
      phone = entity.phone,
      email = entity.email,
      visitFeeInr = entity.visitFeeInr,
      commissionPercent = entity.commissionPercent,
      active = entity.active,
    )
  }
}

data class EmergencyDutyRosterSaveDto(
  val hospitalId: UUID? = null,
  val dutyDate: LocalDate? = null,
  val shift: String? = null,
  val doctorId: UUID? = null,
  val staffName: String? = null,
  val departmentId: UUID? = null,
  val dutyRole: String? = null,
  val phone: String? = null,
  val notes: String? = null,
  val active: Boolean? = null,
)

data class EmergencyDutyRosterView(
  val id: UUID?,
  val hospitalId: UUID?,
  val dutyDate: LocalDate,
  val shift: String,
  val doctorId: UUID? = null,
  val doctorName: String? = null,
  val staffName: String? = null,
  val departmentId: UUID? = null,
  val departmentName: String? = null,
  val dutyRole: String,
  val phone: String? = null,
  val notes: String? = null,
  val active: Boolean,
) {
  companion object {
    fun from(
      entity: EmergencyDutyRoster,
      doctorName: String? = null,
      departmentName: String? = null,
    ) = EmergencyDutyRosterView(
      id = entity.id,
      hospitalId = entity.hospitalId,
      dutyDate = entity.dutyDate,
      shift = entity.shift,
      doctorId = entity.doctorId,
      doctorName = doctorName,
      staffName = entity.staffName,
      departmentId = entity.departmentId,
      departmentName = departmentName,
      dutyRole = entity.dutyRole,
      phone = entity.phone,
      notes = entity.notes,
      active = entity.active,
    )
  }
}

data class OpdCalendarEntryView(
  val date: LocalDate,
  val weekday: Int,
  val sessionId: UUID?,
  val session: String,
  val startTime: LocalTime,
  val endTime: LocalTime,
  val tokenCap: Int,
  val bookedCount: Long,
  val remainingTokens: Long,
  val full: Boolean,
  val roomNumber: String? = null,
  val doctorId: UUID? = null,
  val doctorName: String? = null,
  val visitingConsultantId: UUID? = null,
  val visitingConsultantName: String? = null,
  val departmentId: UUID? = null,
  val departmentName: String? = null,
  val consultantType: String,
  val active: Boolean,
)

data class OpdSessionAvailabilityView(
  val sessionId: UUID?,
  val date: LocalDate,
  val matchesWeekday: Boolean,
  val tokenCap: Int,
  val bookedCount: Long,
  val remainingTokens: Long,
  val full: Boolean,
)

// -- Pickers / options ---------------------------------------------------------------------

data class OpdOptionDepartmentDto(
  val id: UUID,
  val name: String,
  val code: String? = null,
  val type: String? = null,
)

data class OpdOptionDoctorDto(
  val id: UUID,
  val name: String,
  val email: String? = null,
  val registrationNumber: String? = null,
  val qualification: String? = null,
)

data class OpdOptionsView(
  val departments: List<OpdOptionDepartmentDto> = emptyList(),
  val doctors: List<OpdOptionDoctorDto> = emptyList(),
  val visitingConsultants: List<VisitingConsultantView> = emptyList(),
)

// -- Printable documents -------------------------------------------------------------------

data class PrintableHospitalView(
  val id: UUID? = null,
  val name: String,
  val code: String? = null,
  val legalName: String? = null,
  val addressLine1: String? = null,
  val addressLine2: String? = null,
  val city: String? = null,
  val region: String? = null,
  val country: String? = null,
  val postalCode: String? = null,
  val phone: String? = null,
  val email: String? = null,
  val licenseNumber: String? = null,
)

data class PrintablePatientView(
  val id: UUID?,
  val mrn: String?,
  val name: String,
  val firstName: String? = null,
  val lastName: String? = null,
  val dateOfBirth: LocalDate? = null,
  val ageYears: Int? = null,
  val gender: String? = null,
  val phone: String? = null,
  val address: String? = null,
  val city: String? = null,
  val state: String? = null,
  val qid: String? = null,
  val bloodGroup: String? = null,
  val fatherName: String? = null,
  val spouseName: String? = null,
  val identifiers: List<String> = emptyList(),
)

data class PrintableDoctorView(
  val id: UUID? = null,
  val name: String,
  val registrationNumber: String? = null,
  val qualification: String? = null,
  val departmentName: String? = null,
)

data class PrintableVisitView(
  val id: UUID? = null,
  val visitNumber: String,
  val visitType: String,
  val caseType: String,
  val status: String,
  val priority: String,
  val reason: String? = null,
  val registeredAt: Instant? = null,
  val createdAt: Instant? = null,
  val feeWaived: Boolean = false,
  val consultationFeeInr: BigDecimal = BigDecimal.ZERO,
  val casePaperFeeInr: BigDecimal = BigDecimal.ZERO,
  val totalFeeInr: BigDecimal = BigDecimal.ZERO,
)

data class PrintableQueueView(
  val tokenNumber: String,
  val queueType: String,
  val queueDate: LocalDate? = null,
  val status: String? = null,
  val qrPayload: String? = null,
)

data class PrintableReceiptView(
  val receiptNumber: String,
  val amountInr: BigDecimal,
  val mode: String,
  val status: String,
  val issuedAt: Instant? = null,
)

data class PrintableCasePaperView(
  val chiefComplaint: String? = null,
  val history: String? = null,
  val examination: String? = null,
  val diagnosis: String? = null,
  val advice: String? = null,
  val investigations: String? = null,
  val followUpDate: LocalDate? = null,
  val followUpInstructions: String? = null,
)

data class PrintableDiagnosisView(
  val code: String,
  val system: String,
  val name: String,
  val type: String,
  val notes: String? = null,
)

data class PrintablePrescriptionView(
  val drugName: String,
  val strength: String? = null,
  val form: String? = null,
  val dose: String? = null,
  val frequency: String? = null,
  val frequencyCode: String? = null,
  val route: String? = null,
  val duration: String? = null,
  val instructions: String? = null,
  val quantity: Int? = null,
  val isPrn: Boolean = false,
  val status: String = "prescribed",
)

data class PrintableInvestigationView(
  val orderType: String,
  val orderCode: String? = null,
  val orderName: String,
  val status: String,
  val priority: String,
  val instructions: String? = null,
  val orderedAt: Instant? = null,
)

data class PrintableDocumentView(
  val documentType: String,
  val title: String,
  val hospital: PrintableHospitalView?,
  val patient: PrintablePatientView,
  val doctor: PrintableDoctorView? = null,
  val visit: PrintableVisitView? = null,
  val queue: PrintableQueueView? = null,
  val receipt: PrintableReceiptView? = null,
  val casePaper: PrintableCasePaperView? = null,
  val diagnoses: List<PrintableDiagnosisView> = emptyList(),
  val prescriptions: List<PrintablePrescriptionView> = emptyList(),
  val investigations: List<PrintableInvestigationView> = emptyList(),
  val advice: String? = null,
  val followUpDate: LocalDate? = null,
  val followUpInstructions: String? = null,
  val referral: ExternalReferralDto? = null,
  val barcodeValue: String,
  val qrPayload: String,
  val printedAt: Instant,
)
