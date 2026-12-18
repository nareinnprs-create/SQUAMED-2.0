package com.squamed.core.paediatrics.api

import com.squamed.core.paediatrics.domain.ImmunisationRecord
import com.squamed.core.paediatrics.domain.NewbornFollowup
import com.squamed.core.paediatrics.domain.PaediatricAdmission
import com.squamed.core.paediatrics.domain.PaediatricOpdVisit
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class PaediatricOpdVisitCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val visitDate: LocalDate? = null,
  val ageMonths: Int? = null,
  val weightKg: Double? = null,
  val heightCm: Double? = null,
  val headCircumferenceCm: Double? = null,
  val chiefComplaint: String? = null,
  val diagnosis: String? = null,
  val treatmentPlan: String? = null,
  val notes: String? = null,
)

data class PaediatricOpdVisitView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val encounterId: UUID?,
  val visitDate: LocalDate?,
  val ageMonths: Int?,
  val weightKg: Double?,
  val heightCm: Double?,
  val headCircumferenceCm: Double?,
  val bmi: Double?,
  val weightForAgePercentile: Double?,
  val heightForAgePercentile: Double?,
  val bmiPercentile: Double?,
  val growthStatus: String?,
  val immunisationSummary: String?,
  val chiefComplaint: String?,
  val diagnosis: String?,
  val treatmentPlan: String?,
  val notes: String?,
  val recordedBy: UUID?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: PaediatricOpdVisit) =
      PaediatricOpdVisitView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.encounterId,
        e.visitDate,
        e.ageMonths,
        e.weightKg,
        e.heightCm,
        e.headCircumferenceCm,
        e.bmi,
        e.weightForAgePercentile,
        e.heightForAgePercentile,
        e.bmiPercentile,
        e.growthStatus,
        e.immunisationSummary,
        e.chiefComplaint,
        e.diagnosis,
        e.treatmentPlan,
        e.notes,
        e.recordedBy,
        e.createdAt,
      )
  }
}

data class ImmunisationScheduleCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val scheduleType: String? = null,
  val birthDate: LocalDate? = null,
)

data class ImmunisationAdministerDto(
  val administeredDate: LocalDate? = null,
  val batchNumber: String? = null,
  val site: String? = null,
  val route: String? = null,
  val notes: String? = null,
)

data class ImmunisationRecordView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val vaccineCode: String,
  val vaccineName: String,
  val scheduleType: String,
  val doseNumber: Int,
  val dueDate: LocalDate?,
  val administeredDate: LocalDate?,
  val batchNumber: String?,
  val site: String?,
  val route: String?,
  val administeredBy: UUID?,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(
      e: ImmunisationRecord,
      today: LocalDate = LocalDate.now(),
    ): ImmunisationRecordView {
      val tracking =
        when {
          e.administeredDate != null -> "administered"
          e.dueDate.isBefore(today) -> "overdue"
          !e.dueDate.isAfter(today.plusDays(14)) -> "due"
          else -> "upcoming"
        }
      return ImmunisationRecordView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.vaccineCode,
        e.vaccineName,
        e.scheduleType,
        e.doseNumber,
        e.dueDate,
        e.administeredDate,
        e.batchNumber,
        e.site,
        e.route,
        e.administeredBy,
        tracking,
        e.notes,
        e.createdAt,
      )
    }
  }
}

data class PaediatricAdmissionCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val admissionId: UUID? = null,
  val wardId: UUID? = null,
  val bedId: UUID? = null,
  val admittedAt: Instant? = null,
  val reason: String? = null,
  val diagnosis: String? = null,
  val notes: String? = null,
)

data class PaediatricAdmissionStatusDto(
  val status: String? = null,
)

data class PaediatricAdmissionView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val admissionId: UUID?,
  val wardId: UUID?,
  val bedId: UUID?,
  val admittedAt: Instant?,
  val reason: String?,
  val diagnosis: String?,
  val status: String,
  val dischargedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: PaediatricAdmission) =
      PaediatricAdmissionView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.admissionId,
        e.wardId,
        e.bedId,
        e.admittedAt,
        e.reason,
        e.diagnosis,
        e.status,
        e.dischargedAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class NewbornFollowupCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val motherPatientId: UUID? = null,
  val newbornRecordId: UUID? = null,
  val followupDate: LocalDate? = null,
  val ageDays: Int? = null,
  val weightKg: Double? = null,
  val feeding: String? = null,
  val jaundice: String? = null,
  val temperature: Double? = null,
  val complications: String? = null,
  val immunisationNotes: String? = null,
  val nextFollowupDate: LocalDate? = null,
  val notes: String? = null,
)

data class NewbornFollowupView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val motherPatientId: UUID?,
  val newbornRecordId: UUID?,
  val followupDate: LocalDate?,
  val ageDays: Int?,
  val weightKg: Double?,
  val feeding: String?,
  val jaundice: String?,
  val temperature: Double?,
  val complications: String?,
  val immunisationNotes: String?,
  val nextFollowupDate: LocalDate?,
  val notes: String?,
  val recordedBy: UUID?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: NewbornFollowup) =
      NewbornFollowupView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.motherPatientId,
        e.newbornRecordId,
        e.followupDate,
        e.ageDays,
        e.weightKg,
        e.feeding,
        e.jaundice,
        e.temperature,
        e.complications,
        e.immunisationNotes,
        e.nextFollowupDate,
        e.notes,
        e.recordedBy,
        e.createdAt,
      )
  }
}
