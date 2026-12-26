package com.squamed.core.programops.api

import com.squamed.core.programops.domain.ImmunizationRecord
import com.squamed.core.programops.domain.NcdScreening
import com.squamed.core.programops.domain.NtepTreatment
import com.squamed.core.programops.domain.ProgramFollowupTask
import com.squamed.core.programops.domain.SickleThalassemiaFollowup
import com.squamed.core.programops.domain.TeleManasReferral
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class ImmunizationCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val vaccineCode: String? = null,
  val vaccineName: String? = null,
  val doseNumber: Int? = null,
  val administeredDate: LocalDate? = null,
  val batchNumber: String? = null,
  val administeredBy: UUID? = null,
  val nextDueDate: LocalDate? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class ImmunizationStatusDto(
  val status: String? = null,
  val administeredDate: LocalDate? = null,
  val nextDueDate: LocalDate? = null,
  val notes: String? = null,
)

data class ImmunizationView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val vaccineCode: String,
  val vaccineName: String,
  val doseNumber: Int,
  val administeredDate: LocalDate?,
  val batchNumber: String?,
  val administeredBy: UUID?,
  val nextDueDate: LocalDate?,
  val status: String,
  val notes: String?,
) {
  companion object {
    fun from(e: ImmunizationRecord) =
      ImmunizationView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.vaccineCode,
        e.vaccineName,
        e.doseNumber,
        e.administeredDate,
        e.batchNumber,
        e.administeredBy,
        e.nextDueDate,
        e.status,
        e.notes,
      )
  }
}

data class FollowupCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val programCode: String? = null,
  val taskType: String? = null,
  val dueDate: LocalDate? = null,
  val assignedTo: UUID? = null,
  val notes: String? = null,
)

data class FollowupStatusDto(
  val status: String? = null,
  val assignedTo: UUID? = null,
  val notes: String? = null,
)

data class FollowupView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val programCode: String,
  val taskType: String,
  val dueDate: LocalDate?,
  val status: String,
  val assignedTo: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(e: ProgramFollowupTask) =
      FollowupView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.programCode,
        e.taskType,
        e.dueDate,
        e.status,
        e.assignedTo,
        e.notes,
      )
  }
}

data class NtepCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val nikshayReference: String? = null,
  val regimen: String? = null,
  val phase: String? = null,
  val startDate: LocalDate? = null,
  val plannedEndDate: LocalDate? = null,
  val adherencePct: Int? = null,
  val notes: String? = null,
)

data class NtepStatusDto(
  val status: String? = null,
  val adherencePct: Int? = null,
  val notes: String? = null,
)

data class NtepView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val nikshayReference: String?,
  val regimen: String,
  val phase: String,
  val startDate: LocalDate,
  val plannedEndDate: LocalDate?,
  val status: String,
  val adherencePct: Int?,
  val notes: String?,
) {
  companion object {
    fun from(e: NtepTreatment) =
      NtepView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.nikshayReference,
        e.regimen,
        e.phase,
        e.startDate,
        e.plannedEndDate,
        e.status,
        e.adherencePct,
        e.notes,
      )
  }
}

data class NcdCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val condition: String? = null,
  val screeningDate: LocalDate? = null,
  val bpSys: Int? = null,
  val bpDia: Int? = null,
  val bloodSugarMgDl: Int? = null,
  val riskLevel: String? = null,
  val referred: Boolean? = null,
  val notes: String? = null,
)

data class NcdStatusDto(
  val referred: Boolean? = null,
)

data class NcdView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val condition: String,
  val screeningDate: LocalDate,
  val bpSys: Int?,
  val bpDia: Int?,
  val bloodSugarMgDl: Int?,
  val riskLevel: String,
  val referred: Boolean,
  val notes: String?,
) {
  companion object {
    fun from(e: NcdScreening) =
      NcdView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.condition,
        e.screeningDate,
        e.bpSys,
        e.bpDia,
        e.bloodSugarMgDl,
        e.riskLevel,
        e.referred,
        e.notes,
      )
  }
}

data class TeleManasCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val reason: String? = null,
  val riskAssessment: String? = null,
  val notes: String? = null,
)

data class TeleManasStatusDto(
  val status: String? = null,
  val notes: String? = null,
)

data class TeleManasView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val reason: String?,
  val riskAssessment: String,
  val referredAt: Instant,
  val status: String,
  val notes: String?,
) {
  companion object {
    fun from(e: TeleManasReferral) =
      TeleManasView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.reason,
        e.riskAssessment,
        e.referredAt,
        e.status,
        e.notes,
      )
  }
}

data class SickleThalCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val condition: String? = null,
  val visitDate: LocalDate? = null,
  val hemoglobinGDl: Double? = null,
  val transfusionRequired: Boolean? = null,
  val hydroxyurea: Boolean? = null,
  val painCrisis: Boolean? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class SickleThalStatusDto(
  val status: String? = null,
  val notes: String? = null,
)

data class SickleThalView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val condition: String,
  val visitDate: LocalDate,
  val hemoglobinGDl: Double?,
  val transfusionRequired: Boolean,
  val hydroxyurea: Boolean,
  val painCrisis: Boolean,
  val status: String,
  val notes: String?,
) {
  companion object {
    fun from(e: SickleThalassemiaFollowup) =
      SickleThalView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.condition,
        e.visitDate,
        e.hemoglobinGDl,
        e.transfusionRequired,
        e.hydroxyurea,
        e.painCrisis,
        e.status,
        e.notes,
      )
  }
}

data class ProgramOpsSummaryView(
  val immunizationsDue: Long,
  val openFollowupTasks: Long,
  val ntepOnTreatment: Long,
  val ncdHighRisk: Long,
  val teleManasOpen: Long,
  val sickleThalUnstable: Long,
)
