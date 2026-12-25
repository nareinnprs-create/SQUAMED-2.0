package com.squamed.core.aiops.api

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.aiops.domain.OpsAgentAudit
import com.squamed.core.aiops.domain.OpsAgentRun
import com.squamed.core.aiops.domain.OpsInsight
import java.time.Instant
import java.util.UUID

data class AgentRunRequest(
  val hospitalId: UUID? = null,
  val agentCode: String? = null,
  val triggerType: String? = null,
  val input: JsonNode? = null,
  val notes: String? = null,
)

data class InsightStatusRequest(
  val status: String? = null,
  val notes: String? = null,
)

data class InsightView(
  val id: UUID?,
  val hospitalId: UUID,
  val insightType: String,
  val entityType: String,
  val entityId: UUID?,
  val riskScore: Double,
  val confidence: Double?,
  val recommendation: String,
  val factors: JsonNode,
  val status: String,
  val modelName: String?,
  val generatedAt: Instant,
  val reviewedBy: UUID?,
  val reviewedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
  val createdBy: UUID?,
  val updatedBy: UUID?,
  val version: Long,
) {
  companion object {
    fun from(e: OpsInsight) =
      InsightView(
        e.id,
        e.hospitalId,
        e.insightType,
        e.entityType,
        e.entityId,
        e.riskScore,
        e.confidence,
        e.recommendation,
        e.factors,
        e.status,
        e.modelName,
        e.generatedAt,
        e.reviewedBy,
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

data class AgentRunView(
  val id: UUID?,
  val hospitalId: UUID,
  val agentCode: String,
  val triggerType: String,
  val status: String,
  val startedAt: Instant,
  val completedAt: Instant?,
  val insightsCreated: Int,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
  val createdBy: UUID?,
  val updatedBy: UUID?,
  val version: Long,
) {
  companion object {
    fun from(e: OpsAgentRun) =
      AgentRunView(
        e.id,
        e.hospitalId,
        e.agentCode,
        e.triggerType,
        e.status,
        e.startedAt,
        e.completedAt,
        e.insightsCreated,
        e.notes,
        e.createdAt,
        e.updatedAt,
        e.createdBy,
        e.updatedBy,
        e.version,
      )
  }
}

data class AgentRunResultView(
  val run: AgentRunView,
  val insights: List<InsightView>,
)

data class AgentAuditView(
  val id: UUID?,
  val hospitalId: UUID,
  val runId: UUID?,
  val insightId: UUID?,
  val action: String,
  val actorId: UUID?,
  val details: JsonNode,
  val occurredAt: Instant,
  val createdAt: Instant?,
  val version: Long,
) {
  companion object {
    fun from(e: OpsAgentAudit) =
      AgentAuditView(
        e.id,
        e.hospitalId,
        e.runId,
        e.insightId,
        e.action,
        e.actorId,
        e.details,
        e.occurredAt,
        e.createdAt,
        e.version,
      )
  }
}

data class AiOpsSummaryView(
  val openInsights: Long,
  val openInsightsByType: Map<String, Long>,
  val highRiskCount: Long,
  val runsCompleted: Long,
  val actedCount: Long,
  val totalInsights: Long,
  val totalRuns: Long,
)
