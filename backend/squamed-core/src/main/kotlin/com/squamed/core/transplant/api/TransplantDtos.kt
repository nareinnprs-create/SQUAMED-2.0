package com.squamed.core.transplant.api

import com.squamed.core.transplant.domain.DonorWorkup
import com.squamed.core.transplant.domain.FollowupVisit
import com.squamed.core.transplant.domain.ImmunosuppressionPlan
import com.squamed.core.transplant.domain.TransplantCase
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class TransplantCaseCreateDto(
  val hospitalId: UUID? = null,
  val patientId: UUID? = null,
  val donorPatientId: UUID? = null,
  val organType: String? = null,
  val caseType: String? = null,
  val nottoReference: String? = null,
  val brainDeathCertified: Boolean? = null,
  val brainDeathCertifiedAt: Instant? = null,
  val transplantDate: LocalDate? = null,
  val surgeonName: String? = null,
  val coordinatorName: String? = null,
  val hlaMatching: String? = null,
  val crossmatchResult: String? = null,
  val notes: String? = null,
)

data class TransplantCaseStatusDto(
  val status: String? = null,
  val transplantDate: LocalDate? = null,
)

data class TransplantCaseNottoDto(
  val nottoReference: String? = null,
  val brainDeathCertified: Boolean? = null,
  val brainDeathCertifiedAt: Instant? = null,
)

data class DonorWorkupUpdateDto(
  val status: String? = null,
  val notes: String? = null,
  val completedAt: Instant? = null,
)

data class ImmunosuppressionPlanCreateDto(
  val hospitalId: UUID? = null,
  val caseId: UUID? = null,
  val drugName: String? = null,
  val dose: String? = null,
  val frequency: String? = null,
  val startDate: LocalDate? = null,
  val endDate: LocalDate? = null,
  val notes: String? = null,
)

data class ImmunosuppressionPlanStatusDto(
  val status: String? = null,
)

data class FollowupVisitCreateDto(
  val hospitalId: UUID? = null,
  val caseId: UUID? = null,
  val patientId: UUID? = null,
  val visitDate: LocalDate? = null,
  val creatinine: Double? = null,
  val egfr: Double? = null,
  val tacrolimusLevel: Double? = null,
  val bpSystolic: Int? = null,
  val bpDiastolic: Int? = null,
  val rejectionEpisode: Boolean? = null,
  val infection: Boolean? = null,
  val notes: String? = null,
)

data class TransplantCaseView(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val donorPatientId: UUID?,
  val caseNumber: String,
  val organType: String,
  val caseType: String,
  val status: String,
  val nottoReference: String?,
  val brainDeathCertified: Boolean,
  val brainDeathCertifiedAt: Instant?,
  val transplantDate: LocalDate?,
  val surgeonName: String?,
  val coordinatorName: String?,
  val hlaMatching: String?,
  val crossmatchResult: String?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: TransplantCase) =
      TransplantCaseView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        donorPatientId = entity.donorPatientId,
        caseNumber = entity.caseNumber,
        organType = entity.organType,
        caseType = entity.caseType,
        status = entity.status,
        nottoReference = entity.nottoReference,
        brainDeathCertified = entity.brainDeathCertified,
        brainDeathCertifiedAt = entity.brainDeathCertifiedAt,
        transplantDate = entity.transplantDate,
        surgeonName = entity.surgeonName,
        coordinatorName = entity.coordinatorName,
        hlaMatching = entity.hlaMatching,
        crossmatchResult = entity.crossmatchResult,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DonorWorkupView(
  val id: UUID?,
  val hospitalId: UUID?,
  val transplantCaseId: UUID?,
  val stepCode: String,
  val stepName: String,
  val status: String,
  val completedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DonorWorkup) =
      DonorWorkupView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        transplantCaseId = entity.transplantCaseId,
        stepCode = entity.stepCode,
        stepName = entity.stepName,
        status = entity.status,
        completedAt = entity.completedAt,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ImmunosuppressionPlanView(
  val id: UUID?,
  val hospitalId: UUID?,
  val transplantCaseId: UUID?,
  val drugName: String,
  val dose: String?,
  val frequency: String?,
  val startDate: LocalDate?,
  val endDate: LocalDate?,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ImmunosuppressionPlan) =
      ImmunosuppressionPlanView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        transplantCaseId = entity.transplantCaseId,
        drugName = entity.drugName,
        dose = entity.dose,
        frequency = entity.frequency,
        startDate = entity.startDate,
        endDate = entity.endDate,
        status = entity.status,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FollowupVisitView(
  val id: UUID?,
  val hospitalId: UUID?,
  val transplantCaseId: UUID?,
  val patientId: UUID?,
  val visitDate: LocalDate,
  val creatinine: Double?,
  val egfr: Double?,
  val tacrolimusLevel: Double?,
  val bpSystolic: Int?,
  val bpDiastolic: Int?,
  val rejectionEpisode: Boolean,
  val infection: Boolean,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FollowupVisit) =
      FollowupVisitView(
        id = entity.id,
        hospitalId = entity.hospitalId,
        transplantCaseId = entity.transplantCaseId,
        patientId = entity.patientId,
        visitDate = entity.visitDate,
        creatinine = entity.creatinine,
        egfr = entity.egfr,
        tacrolimusLevel = entity.tacrolimusLevel,
        bpSystolic = entity.bpSystolic,
        bpDiastolic = entity.bpDiastolic,
        rejectionEpisode = entity.rejectionEpisode,
        infection = entity.infection,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class TransplantCaseDetailView(
  val case: TransplantCaseView,
  val workup: List<DonorWorkupView>,
  val plans: List<ImmunosuppressionPlanView>,
  val visits: List<FollowupVisitView>,
)

data class TransplantSummaryView(
  val totalCases: Int,
  val byStatus: Map<String, Int>,
  val byOrgan: Map<String, Int>,
  val activeImmunosuppression: Int,
  val pendingWorkup: Int,
)
