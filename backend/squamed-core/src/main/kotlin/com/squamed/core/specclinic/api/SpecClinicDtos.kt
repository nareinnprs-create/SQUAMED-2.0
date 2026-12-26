package com.squamed.core.specclinic.api

import com.squamed.core.specclinic.domain.SpecClinicFollowup
import com.squamed.core.specclinic.domain.SpecClinicPage
import com.squamed.core.specclinic.domain.SpecClinicProcedure
import com.squamed.core.specclinic.domain.SpecClinicRegistry
import com.squamed.core.specclinic.domain.SpecClinicScore
import com.squamed.core.specclinic.domain.SpecClinicScreening
import com.squamed.core.specclinic.domain.SpecClinicVisit
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class SpecClinicVisitDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val specialtyCode: String,
  val clinicCode: String?,
  val visitDate: LocalDate,
  val chiefComplaint: String?,
  val structuredNotes: String?,
  val assessment: String?,
  val plan: String?,
  val followUpDate: LocalDate?,
  val status: String,
  val doctorId: UUID?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SpecClinicVisit) =
      SpecClinicVisitDto(
        e.id,
        e.hospitalId,
        e.patientId,
        e.specialtyCode,
        e.clinicCode,
        e.visitDate,
        e.chiefComplaint,
        e.structuredNotes,
        e.assessment,
        e.plan,
        e.followUpDate,
        e.status,
        e.doctorId,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class SpecClinicVisitRequest(
  val patientId: UUID? = null,
  val specialtyCode: String? = null,
  val clinicCode: String? = null,
  val visitDate: LocalDate? = null,
  val chiefComplaint: String? = null,
  val structuredNotes: String? = null,
  val assessment: String? = null,
  val plan: String? = null,
  val followUpDate: LocalDate? = null,
  val status: String? = null,
  val doctorId: UUID? = null,
)

data class SpecClinicScoreDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val specialtyCode: String,
  val scoreType: String,
  val scoreValue: BigDecimal,
  val riskLevel: String?,
  val status: String,
  val recordedBy: UUID?,
  val recordedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SpecClinicScore) =
      SpecClinicScoreDto(
        e.id,
        e.hospitalId,
        e.patientId,
        e.specialtyCode,
        e.scoreType,
        e.scoreValue,
        e.riskLevel,
        e.status,
        e.recordedBy,
        e.recordedAt,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class SpecClinicScoreRequest(
  val patientId: UUID? = null,
  val specialtyCode: String? = null,
  val scoreType: String? = null,
  val scoreValue: BigDecimal? = null,
  val riskLevel: String? = null,
  val recordedBy: UUID? = null,
)

data class SpecClinicScreeningDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val specialtyCode: String,
  val screeningType: String,
  val result: String?,
  val status: String,
  val screenedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SpecClinicScreening) =
      SpecClinicScreeningDto(
        e.id,
        e.hospitalId,
        e.patientId,
        e.specialtyCode,
        e.screeningType,
        e.result,
        e.status,
        e.screenedAt,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class SpecClinicScreeningRequest(
  val patientId: UUID? = null,
  val specialtyCode: String? = null,
  val screeningType: String? = null,
  val result: String? = null,
  val status: String? = null,
)

data class SpecClinicProcedureDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val specialtyCode: String,
  val procedureName: String,
  val procedureDate: LocalDate,
  val status: String,
  val performedBy: UUID?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SpecClinicProcedure) =
      SpecClinicProcedureDto(
        e.id,
        e.hospitalId,
        e.patientId,
        e.specialtyCode,
        e.procedureName,
        e.procedureDate,
        e.status,
        e.performedBy,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class SpecClinicProcedureRequest(
  val patientId: UUID? = null,
  val specialtyCode: String? = null,
  val procedureName: String? = null,
  val procedureDate: LocalDate? = null,
  val performedBy: UUID? = null,
)

data class SpecClinicFollowupDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val specialtyCode: String,
  val dueDate: LocalDate,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SpecClinicFollowup) =
      SpecClinicFollowupDto(
        e.id,
        e.hospitalId,
        e.patientId,
        e.specialtyCode,
        e.dueDate,
        e.status,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class SpecClinicFollowupRequest(
  val patientId: UUID? = null,
  val specialtyCode: String? = null,
  val dueDate: LocalDate? = null,
  val notes: String? = null,
)

data class SpecClinicRegistryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val specialtyCode: String,
  val registryCode: String,
  val patientId: UUID?,
  val enrolledOn: LocalDate,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SpecClinicRegistry) =
      SpecClinicRegistryDto(
        e.id,
        e.hospitalId,
        e.specialtyCode,
        e.registryCode,
        e.patientId,
        e.enrolledOn,
        e.status,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class SpecClinicRegistryRequest(
  val specialtyCode: String? = null,
  val registryCode: String? = null,
  val patientId: UUID? = null,
  val enrolledOn: LocalDate? = null,
)

data class SpecClinicPageDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val specialtyCode: String,
  val title: String,
  val description: String?,
  val sections: String?,
  val active: Boolean,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SpecClinicPage) =
      SpecClinicPageDto(
        e.id,
        e.hospitalId,
        e.specialtyCode,
        e.title,
        e.description,
        e.sections,
        e.active,
        if (e.active) "ACTIVE" else "INACTIVE",
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class SpecClinicPageRequest(
  val specialtyCode: String? = null,
  val title: String? = null,
  val description: String? = null,
  val sections: String? = null,
)

data class SpecClinicStatusRequest(
  val status: String? = null,
)
