package com.squamed.core.aiprod.api

import com.squamed.core.aiprod.domain.AiProdAgentSandboxRun
import com.squamed.core.aiprod.domain.AiProdAiFeedback
import com.squamed.core.aiprod.domain.AiProdAsrSession
import com.squamed.core.aiprod.domain.AiProdDeploymentTarget
import com.squamed.core.aiprod.domain.AiProdDriftMetric
import com.squamed.core.aiprod.domain.AiProdEvalCase
import com.squamed.core.aiprod.domain.AiProdEvalDataset
import com.squamed.core.aiprod.domain.AiProdEvalResult
import com.squamed.core.aiprod.domain.AiProdPromptTemplate
import com.squamed.core.aiprod.domain.AiProdRagCitation
import com.squamed.core.aiprod.domain.AiProdRagQuery
import com.squamed.core.aiprod.domain.AiProdRollbackEvent
import com.squamed.core.aiprod.domain.AiProdShadowRun
import com.squamed.core.aiprod.domain.AiProdTranscriptSegment
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class AiProdAsrSessionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val languageCode: String,
  val audioRef: String?,
  val transcript: String?,
  val status: String,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: AiProdAsrSession) =
      AiProdAsrSessionDto(
        e.id,
        e.hospitalId,
        e.patientId,
        e.languageCode,
        e.audioRef,
        e.transcript,
        e.status,
        e.startedAt,
        e.completedAt,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class AiProdTranscriptSegmentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val asrSessionId: UUID?,
  val speaker: String?,
  val segmentText: String?,
  val startMs: Int?,
  val endMs: Int?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: AiProdTranscriptSegment) =
      AiProdTranscriptSegmentDto(e.id, e.hospitalId, e.asrSessionId, e.speaker, e.segmentText, e.startMs, e.endMs, e.status, e.createdAt, e.updatedAt)
  }
}

data class AiProdRagQueryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val query: String,
  val answer: String?,
  val status: String,
  val askedBy: UUID?,
  val askedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: AiProdRagQuery) =
      AiProdRagQueryDto(e.id, e.hospitalId, e.patientId, e.query, e.answer, e.status, e.askedBy, e.askedAt, e.createdAt, e.updatedAt)
  }
}

data class AiProdRagCitationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ragQueryId: UUID?,
  val sourceTitle: String,
  val sourceRef: String?,
  val confidence: BigDecimal?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: AiProdRagCitation) =
      AiProdRagCitationDto(e.id, e.hospitalId, e.ragQueryId, e.sourceTitle, e.sourceRef, e.confidence, e.status, e.createdAt, e.updatedAt)
  }
}

data class AiProdEvalDatasetDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val datasetCode: String,
  val title: String,
  val caseCount: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: AiProdEvalDataset) = AiProdEvalDatasetDto(e.id, e.hospitalId, e.datasetCode, e.title, e.caseCount, e.status, e.createdAt, e.updatedAt)
  }
}

data class AiProdEvalCaseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val datasetId: UUID?,
  val inputText: String?,
  val expectedOutput: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: AiProdEvalCase) = AiProdEvalCaseDto(e.id, e.hospitalId, e.datasetId, e.inputText, e.expectedOutput, e.status, e.createdAt, e.updatedAt)
  }
}

data class AiProdEvalResultDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val datasetId: UUID?,
  val modelCode: String,
  val metric: String,
  val score: BigDecimal,
  val status: String,
  val ranAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: AiProdEvalResult) =
      AiProdEvalResultDto(e.id, e.hospitalId, e.datasetId, e.modelCode, e.metric, e.score, e.status, e.ranAt, e.createdAt, e.updatedAt)
  }
}

data class AiProdDriftMetricDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val modelCode: String,
  val metricName: String,
  val baselineValue: BigDecimal,
  val currentValue: BigDecimal,
  val status: String,
  val measuredAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: AiProdDriftMetric) =
      AiProdDriftMetricDto(e.id, e.hospitalId, e.modelCode, e.metricName, e.baselineValue, e.currentValue, e.status, e.measuredAt, e.createdAt, e.updatedAt)
  }
}

data class AiProdShadowRunDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val modelCode: String,
  val patientId: UUID?,
  val shadowOutput: String?,
  val status: String,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: AiProdShadowRun) =
      AiProdShadowRunDto(e.id, e.hospitalId, e.modelCode, e.patientId, e.shadowOutput, e.status, e.startedAt, e.completedAt, e.createdAt, e.updatedAt)
  }
}

data class AiProdFeedbackDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val modelCode: String,
  val userId: UUID?,
  val rating: Int,
  val comments: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: AiProdAiFeedback) = AiProdFeedbackDto(e.id, e.hospitalId, e.modelCode, e.userId, e.rating, e.comments, e.status, e.createdAt, e.updatedAt)
  }
}

data class AiProdPromptDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val promptCode: String,
  val name: String,
  val version: String?,
  val templateText: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: AiProdPromptTemplate) =
      AiProdPromptDto(e.id, e.hospitalId, e.promptCode, e.name, e.promptVersion, e.templateText, e.status, e.createdAt, e.updatedAt)
  }
}

data class AiProdDeploymentTargetDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val targetName: String,
  val deploymentMode: String,
  val endpointUrl: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: AiProdDeploymentTarget) =
      AiProdDeploymentTargetDto(e.id, e.hospitalId, e.targetName, e.deploymentMode, e.endpointUrl, e.status, e.createdAt, e.updatedAt)
  }
}

data class AiProdAgentRunDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val agentCode: String,
  val task: String?,
  val status: String,
  val output: String?,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: AiProdAgentSandboxRun) =
      AiProdAgentRunDto(e.id, e.hospitalId, e.agentCode, e.task, e.status, e.output, e.startedAt, e.completedAt, e.createdAt, e.updatedAt)
  }
}

data class AiProdRollbackDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val modelCode: String,
  val reason: String?,
  val status: String,
  val occurredAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: AiProdRollbackEvent) = AiProdRollbackDto(e.id, e.hospitalId, e.modelCode, e.reason, e.status, e.occurredAt, e.createdAt, e.updatedAt)
  }
}

data class AiProdAsrSessionRequest(
  val patientId: UUID? = null,
  val languageCode: String? = null,
  val audioRef: String? = null,
)

data class AiProdTranscriptSegmentRequest(
  val asrSessionId: UUID? = null,
  val speaker: String? = null,
  val segmentText: String? = null,
  val startMs: Int? = null,
  val endMs: Int? = null,
)

data class AiProdRagQueryRequest(
  val patientId: UUID? = null,
  val query: String? = null,
  val answer: String? = null,
  val askedBy: UUID? = null,
)

data class AiProdRagCitationRequest(
  val ragQueryId: UUID? = null,
  val sourceTitle: String? = null,
  val sourceRef: String? = null,
  val confidence: BigDecimal? = null,
)

data class AiProdEvalDatasetRequest(
  val datasetCode: String? = null,
  val title: String? = null,
  val caseCount: Int? = null,
)

data class AiProdEvalCaseRequest(
  val datasetId: UUID? = null,
  val inputText: String? = null,
  val expectedOutput: String? = null,
)

data class AiProdEvalResultRequest(
  val datasetId: UUID? = null,
  val modelCode: String? = null,
  val metric: String? = null,
  val score: BigDecimal? = null,
  val status: String? = null,
  val ranAt: Instant? = null,
)

data class AiProdDriftMetricRequest(
  val modelCode: String? = null,
  val metricName: String? = null,
  val baselineValue: BigDecimal? = null,
  val currentValue: BigDecimal? = null,
  val measuredAt: Instant? = null,
)

data class AiProdShadowRunRequest(
  val modelCode: String? = null,
  val patientId: UUID? = null,
)

data class AiProdFeedbackRequest(
  val modelCode: String? = null,
  val userId: UUID? = null,
  val rating: Int? = null,
  val comments: String? = null,
)

data class AiProdPromptRequest(
  val promptCode: String? = null,
  val name: String? = null,
  val version: String? = null,
  val templateText: String? = null,
)

data class AiProdDeploymentTargetRequest(
  val targetName: String? = null,
  val deploymentMode: String? = null,
  val endpointUrl: String? = null,
)

data class AiProdAgentRunRequest(
  val agentCode: String? = null,
  val task: String? = null,
)

data class AiProdRollbackRequest(
  val modelCode: String? = null,
  val reason: String? = null,
)

data class AiProdStatusRequest(
  val status: String? = null,
  val transcript: String? = null,
  val segmentText: String? = null,
  val shadowOutput: String? = null,
  val output: String? = null,
)
