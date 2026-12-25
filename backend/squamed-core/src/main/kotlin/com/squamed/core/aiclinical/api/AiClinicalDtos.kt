package com.squamed.core.aiclinical.api

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.aiclinical.domain.AiAuditEvent
import com.squamed.core.aiclinical.domain.AiEvaluation
import com.squamed.core.aiclinical.domain.ClinicalAiDraft
import java.time.Instant
import java.util.UUID

data class DraftGenerateRequest(
  val hospitalId: UUID? = null,
  val draftType: String? = null,
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val sourceText: String? = null,
)

data class DraftEditRequest(
  val output: JsonNode? = null,
  val notes: String? = null,
)

data class DraftApproveRequest(
  val notes: String? = null,
)

data class DraftRejectRequest(
  val reason: String? = null,
  val notes: String? = null,
)

data class EvaluationCreateRequest(
  val hospitalId: UUID? = null,
  val modelName: String? = null,
  val taskType: String? = null,
  val datasetReference: String? = null,
  val accuracy: Double? = null,
  val precisionScore: Double? = null,
  val recallScore: Double? = null,
  val f1Score: Double? = null,
  val sampleSize: Int? = null,
  val status: String? = null,
  val notes: String? = null,
)

data class DraftView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val encounterId: UUID?,
  val draftType: String,
  val status: String,
  val sourceText: String?,
  val output: JsonNode,
  val modelName: String?,
  val confidence: Double?,
  val phiRedacted: Boolean,
  val humanReviewedBy: UUID?,
  val reviewedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
  val createdBy: UUID?,
  val updatedBy: UUID?,
  val version: Long,
) {
  companion object {
    fun from(e: ClinicalAiDraft) =
      DraftView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.encounterId,
        e.draftType,
        e.status,
        e.sourceText,
        e.output,
        e.modelName,
        e.confidence,
        e.phiRedacted,
        e.humanReviewedBy,
        e.reviewedAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
        e.createdBy,
        e.updatedBy,
        e.version,
      )
  }
}

data class EvaluationView(
  val id: UUID?,
  val hospitalId: UUID,
  val modelName: String,
  val taskType: String,
  val datasetReference: String?,
  val accuracy: Double?,
  val precisionScore: Double?,
  val recallScore: Double?,
  val f1Score: Double?,
  val sampleSize: Int?,
  val evaluatedAt: Instant,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
  val version: Long,
) {
  companion object {
    fun from(e: AiEvaluation) =
      EvaluationView(
        e.id,
        e.hospitalId,
        e.modelName,
        e.taskType,
        e.datasetReference,
        e.accuracy,
        e.precisionScore,
        e.recallScore,
        e.f1Score,
        e.sampleSize,
        e.evaluatedAt,
        e.status,
        e.notes,
        e.createdAt,
        e.updatedAt,
        e.version,
      )
  }
}

data class AuditEventView(
  val id: UUID?,
  val hospitalId: UUID,
  val draftId: UUID?,
  val eventType: String,
  val actorId: UUID?,
  val modelName: String?,
  val details: JsonNode,
  val occurredAt: Instant,
  val createdAt: Instant?,
  val version: Long,
) {
  companion object {
    fun from(e: AiAuditEvent) =
      AuditEventView(
        e.id,
        e.hospitalId,
        e.draftId,
        e.eventType,
        e.actorId,
        e.modelName,
        e.details,
        e.occurredAt,
        e.createdAt,
        e.version,
      )
  }
}

data class AiClinicalSummaryView(
  val totalDrafts: Long,
  val draftsByStatus: Map<String, Long>,
  val approvedRate: Double,
  val totalEvaluations: Long,
  val evaluationsPassCount: Long,
  val auditEvents: Long,
)
