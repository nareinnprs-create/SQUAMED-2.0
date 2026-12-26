package com.squamed.core.ai2027.api

import com.squamed.core.ai2027.domain.Ai2027AmbientSession
import com.squamed.core.ai2027.domain.Ai2027ClinicalLetterDraft
import com.squamed.core.ai2027.domain.Ai2027CopilotQuery
import com.squamed.core.ai2027.domain.Ai2027HandoverSummary
import com.squamed.core.ai2027.domain.Ai2027ImagingAiRoute
import com.squamed.core.ai2027.domain.Ai2027PatientEngagementRun
import com.squamed.core.ai2027.domain.Ai2027SepsisScore
import com.squamed.core.ai2027.domain.Ai2027TriagePrediction
import com.squamed.core.ai2027.domain.Ai2027TrialMatch
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class Ai2027AmbientSessionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val encounterId: UUID?,
  val languageCode: String,
  val status: String,
  val transcript: String?,
  val clinicianAttested: Boolean,
  val attestedBy: UUID?,
  val attestedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: Ai2027AmbientSession) =
      Ai2027AmbientSessionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        encounterId = entity.encounterId,
        languageCode = entity.languageCode,
        status = entity.status,
        transcript = entity.transcript,
        clinicianAttested = entity.clinicianAttested,
        attestedBy = entity.attestedBy,
        attestedAt = entity.attestedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class Ai2027AmbientSessionRequest(
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val languageCode: String? = null,
  val transcript: String? = null,
)

data class Ai2027AmbientStatusRequest(
  val status: String? = null,
  val transcript: String? = null,
  val clinicianAttested: Boolean? = null,
  val attestedBy: UUID? = null,
)

data class Ai2027CopilotQueryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val question: String,
  val answer: String?,
  val citations: String?,
  val status: String,
  val askedBy: UUID?,
  val askedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: Ai2027CopilotQuery) =
      Ai2027CopilotQueryDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        question = entity.question,
        answer = entity.answer,
        citations = entity.citations,
        status = entity.status,
        askedBy = entity.askedBy,
        askedAt = entity.askedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class Ai2027CopilotQueryRequest(
  val patientId: UUID? = null,
  val question: String? = null,
)

data class Ai2027HandoverSummaryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val ward: String?,
  val shift: String?,
  val summary: String?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: Ai2027HandoverSummary) =
      Ai2027HandoverSummaryDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        ward = entity.ward,
        shift = entity.shift,
        summary = entity.summary,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class Ai2027HandoverSummaryRequest(
  val patientId: UUID? = null,
  val ward: String? = null,
  val shift: String? = null,
  val summary: String? = null,
)

data class Ai2027HandoverStatusRequest(
  val status: String? = null,
  val summary: String? = null,
  val approvedBy: UUID? = null,
)

data class Ai2027TriagePredictionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val inputSummary: String?,
  val predictedLevel: String,
  val confidence: BigDecimal?,
  val status: String,
  val reviewedBy: UUID?,
  val reviewedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: Ai2027TriagePrediction) =
      Ai2027TriagePredictionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        inputSummary = entity.inputSummary,
        predictedLevel = entity.predictedLevel,
        confidence = entity.confidence,
        status = entity.status,
        reviewedBy = entity.reviewedBy,
        reviewedAt = entity.reviewedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class Ai2027TriagePredictionRequest(
  val patientId: UUID? = null,
  val inputSummary: String? = null,
)

data class Ai2027TriageStatusRequest(
  val status: String? = null,
  val predictedLevel: String? = null,
  val reviewedBy: UUID? = null,
)

data class Ai2027SepsisScoreDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val score: BigDecimal,
  val risk: String,
  val status: String,
  val reviewedBy: UUID?,
  val reviewedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: Ai2027SepsisScore) =
      Ai2027SepsisScoreDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        score = entity.score,
        risk = entity.risk,
        status = entity.status,
        reviewedBy = entity.reviewedBy,
        reviewedAt = entity.reviewedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class Ai2027SepsisScoreRequest(
  val patientId: UUID? = null,
  val score: BigDecimal? = null,
)

data class Ai2027SepsisStatusRequest(
  val status: String? = null,
  val reviewedBy: UUID? = null,
)

data class Ai2027ClinicalLetterDraftDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val letterType: String,
  val languageCode: String,
  val content: String?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: Ai2027ClinicalLetterDraft) =
      Ai2027ClinicalLetterDraftDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        letterType = entity.letterType,
        languageCode = entity.languageCode,
        content = entity.content,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class Ai2027ClinicalLetterDraftRequest(
  val patientId: UUID? = null,
  val letterType: String? = null,
  val languageCode: String? = null,
  val content: String? = null,
)

data class Ai2027ClinicalLetterStatusRequest(
  val status: String? = null,
  val content: String? = null,
  val approvedBy: UUID? = null,
)

data class Ai2027PatientEngagementRunDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val campaignType: String,
  val channel: String,
  val languageCode: String,
  val status: String,
  val scheduledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: Ai2027PatientEngagementRun) =
      Ai2027PatientEngagementRunDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        campaignType = entity.campaignType,
        channel = entity.channel,
        languageCode = entity.languageCode,
        status = entity.status,
        scheduledAt = entity.scheduledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class Ai2027PatientEngagementRunRequest(
  val patientId: UUID? = null,
  val campaignType: String? = null,
  val channel: String? = null,
  val languageCode: String? = null,
  val scheduledAt: Instant? = null,
)

data class Ai2027PatientEngagementStatusRequest(
  val status: String? = null,
  val scheduledAt: Instant? = null,
)

data class Ai2027TrialMatchDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val trialCode: String,
  val criteriaSummary: String?,
  val matchScore: BigDecimal?,
  val status: String,
  val reviewedBy: UUID?,
  val reviewedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: Ai2027TrialMatch) =
      Ai2027TrialMatchDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        trialCode = entity.trialCode,
        criteriaSummary = entity.criteriaSummary,
        matchScore = entity.matchScore,
        status = entity.status,
        reviewedBy = entity.reviewedBy,
        reviewedAt = entity.reviewedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class Ai2027TrialMatchRequest(
  val patientId: UUID? = null,
  val trialCode: String? = null,
  val criteriaSummary: String? = null,
  val matchScore: BigDecimal? = null,
)

data class Ai2027TrialStatusRequest(
  val status: String? = null,
  val reviewedBy: UUID? = null,
)

data class Ai2027ImagingAiRouteDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val studyUid: String?,
  val priority: String,
  val modelCode: String?,
  val status: String,
  val routedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: Ai2027ImagingAiRoute) =
      Ai2027ImagingAiRouteDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        studyUid = entity.studyUid,
        priority = entity.priority,
        modelCode = entity.modelCode,
        status = entity.status,
        routedAt = entity.routedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class Ai2027ImagingRouteRequest(
  val patientId: UUID? = null,
  val studyUid: String? = null,
  val priority: String? = null,
  val modelCode: String? = null,
)

data class Ai2027ImagingStatusRequest(
  val status: String? = null,
  val modelCode: String? = null,
  val routedAt: Instant? = null,
)
