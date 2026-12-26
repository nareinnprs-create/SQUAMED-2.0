package com.squamed.core.specialtyops.api

import com.squamed.core.specialtyops.domain.SpecialtyChronicCarePlan
import com.squamed.core.specialtyops.domain.SpecialtyClinic
import com.squamed.core.specialtyops.domain.SpecialtyProtocol
import com.squamed.core.specialtyops.domain.SpecialtyReferral
import com.squamed.core.specialtyops.domain.SpecialtyRegistryEntry
import com.squamed.core.specialtyops.domain.SpecialtyVisit
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class SpecialtyClinicDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val code: String,
  val name: String,
  val department: String,
  val headDoctor: String?,
  val room: String?,
  val scheduleSummary: String?,
  val active: Boolean,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SpecialtyClinic) =
      SpecialtyClinicDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        code = entity.code,
        name = entity.name,
        department = entity.department,
        headDoctor = entity.headDoctor,
        room = entity.room,
        scheduleSummary = entity.scheduleSummary,
        active = entity.active,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SpecialtyClinicRequest(
  val hospitalId: UUID? = null,
  val code: String? = null,
  val name: String? = null,
  val department: String? = null,
  val headDoctor: String? = null,
  val room: String? = null,
  val scheduleSummary: String? = null,
  val active: Boolean? = null,
)

data class SpecialtyClinicStatusRequest(
  val active: Boolean? = null,
)

data class SpecialtyReferralDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val fromDepartment: String?,
  val toSpecialty: String,
  val reason: String?,
  val priority: String,
  val status: String,
  val referredBy: UUID?,
  val referredAt: Instant?,
  val acceptedBy: UUID?,
  val acceptedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SpecialtyReferral) =
      SpecialtyReferralDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        fromDepartment = entity.fromDepartment,
        toSpecialty = entity.toSpecialty,
        reason = entity.reason,
        priority = entity.priority,
        status = entity.status,
        referredBy = entity.referredBy,
        referredAt = entity.referredAt,
        acceptedBy = entity.acceptedBy,
        acceptedAt = entity.acceptedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SpecialtyReferralRequest(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val fromDepartment: String? = null,
  val toSpecialty: String? = null,
  val reason: String? = null,
  val priority: String? = null,
)

data class SpecialtyReferralStatusRequest(
  val status: String? = null,
)

data class SpecialtyProtocolDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val specialtyCode: String,
  val protocolCode: String,
  val title: String,
  val version: String,
  val summary: String?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SpecialtyProtocol) =
      SpecialtyProtocolDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        specialtyCode = entity.specialtyCode,
        protocolCode = entity.protocolCode,
        title = entity.title,
        version = entity.protocolVersion,
        summary = entity.summary,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SpecialtyProtocolRequest(
  val hospitalId: UUID? = null,
  val specialtyCode: String? = null,
  val protocolCode: String? = null,
  val title: String? = null,
  val version: String? = null,
  val summary: String? = null,
)

data class SpecialtyProtocolStatusRequest(
  val status: String? = null,
)

data class SpecialtyVisitDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val clinicId: UUID?,
  val specialtyCode: String,
  val visitDate: LocalDate,
  val chiefComplaint: String?,
  val assessment: String?,
  val plan: String?,
  val followUpDate: LocalDate?,
  val status: String,
  val doctorId: UUID?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SpecialtyVisit) =
      SpecialtyVisitDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        clinicId = entity.clinicId,
        specialtyCode = entity.specialtyCode,
        visitDate = entity.visitDate,
        chiefComplaint = entity.chiefComplaint,
        assessment = entity.assessment,
        plan = entity.plan,
        followUpDate = entity.followUpDate,
        status = entity.status,
        doctorId = entity.doctorId,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SpecialtyVisitRequest(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val clinicId: UUID? = null,
  val specialtyCode: String? = null,
  val visitDate: LocalDate? = null,
  val chiefComplaint: String? = null,
  val assessment: String? = null,
  val plan: String? = null,
  val followUpDate: LocalDate? = null,
  val status: String? = null,
  val doctorId: UUID? = null,
)

data class SpecialtyCarePlanDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val conditionName: String,
  val goals: String?,
  val medications: String?,
  val monitoringPlan: String?,
  val nextReviewDate: LocalDate?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SpecialtyChronicCarePlan) =
      SpecialtyCarePlanDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        conditionName = entity.conditionName,
        goals = entity.goals,
        medications = entity.medications,
        monitoringPlan = entity.monitoringPlan,
        nextReviewDate = entity.nextReviewDate,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SpecialtyCarePlanRequest(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val conditionName: String? = null,
  val goals: String? = null,
  val medications: String? = null,
  val monitoringPlan: String? = null,
  val nextReviewDate: LocalDate? = null,
)

data class SpecialtyCarePlanStatusRequest(
  val status: String? = null,
)

data class SpecialtyRegistryEntryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val registryCode: String,
  val specialtyCode: String?,
  val enrollmentDate: LocalDate,
  val dataSummary: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SpecialtyRegistryEntry) =
      SpecialtyRegistryEntryDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        registryCode = entity.registryCode,
        specialtyCode = entity.specialtyCode,
        enrollmentDate = entity.enrollmentDate,
        dataSummary = entity.dataSummary,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SpecialtyRegistryEntryRequest(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val registryCode: String? = null,
  val specialtyCode: String? = null,
  val enrollmentDate: LocalDate? = null,
  val dataSummary: String? = null,
)

data class SpecialtyRegistryStatusRequest(
  val status: String? = null,
)

data class SpecialtyOpsSummaryDto(
  val activeClinics: Int,
  val pendingReferrals: Int,
  val activeProtocols: Int,
  val completedVisits: Int,
  val activeCarePlans: Int,
  val enrolledRegistries: Int,
)
