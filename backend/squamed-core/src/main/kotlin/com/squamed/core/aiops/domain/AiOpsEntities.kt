package com.squamed.core.aiops.domain

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.JsonNodeFactory
import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EntityListeners
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.Version
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.annotations.UuidGenerator
import org.hibernate.type.SqlTypes
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "ops_insight", schema = "aiops")
class OpsInsight(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "insight_type", nullable = false, length = 30) var insightType: String,
  @Column(name = "entity_type", nullable = false, length = 60) var entityType: String,
  @Column(name = "entity_id") var entityId: UUID? = null,
  @Column(name = "risk_score", nullable = false) var riskScore: Double,
  @Column(name = "confidence") var confidence: Double? = null,
  @Column(name = "recommendation", nullable = false, columnDefinition = "text") var recommendation: String,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "factors", columnDefinition = "jsonb", nullable = false)
  var factors: JsonNode = JsonNodeFactory.instance.objectNode(),
  @Column(name = "status", nullable = false, length = 20) var status: String = "OPEN",
  @Column(name = "model_name", length = 100) var modelName: String? = null,
  @Column(name = "generated_at", nullable = false) var generatedAt: Instant = Instant.now(),
  @Column(name = "reviewed_by") var reviewedBy: UUID? = null,
  @Column(name = "reviewed_at") var reviewedAt: Instant? = null,
  @Column(name = "notes", length = 1000) var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_agent_run", schema = "aiops")
class OpsAgentRun(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "agent_code", nullable = false, length = 30) var agentCode: String,
  @Column(name = "trigger_type", nullable = false, length = 20) var triggerType: String = "MANUAL",
  @Column(name = "status", nullable = false, length = 20) var status: String = "RUNNING",
  @Column(name = "started_at", nullable = false) var startedAt: Instant = Instant.now(),
  @Column(name = "completed_at") var completedAt: Instant? = null,
  @Column(name = "insights_created", nullable = false) var insightsCreated: Int = 0,
  @Column(name = "notes", length = 1000) var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_agent_audit", schema = "aiops")
@EntityListeners(AuditingEntityListener::class)
class OpsAgentAudit(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "run_id") var runId: UUID? = null,
  @Column(name = "insight_id") var insightId: UUID? = null,
  @Column(name = "action", nullable = false, length = 20) var action: String,
  @Column(name = "actor_id") var actorId: UUID? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "details", columnDefinition = "jsonb", nullable = false)
  var details: JsonNode = JsonNodeFactory.instance.objectNode(),
  @Column(name = "occurred_at", nullable = false) var occurredAt: Instant = Instant.now(),
) {
  @Id
  @GeneratedValue
  @UuidGenerator
  @Column(name = "id", updatable = false, nullable = false)
  var id: UUID? = null

  @CreatedDate
  @Column(name = "created_at", nullable = false, updatable = false)
  var createdAt: Instant? = null

  @Version
  @Column(name = "version", nullable = false)
  var version: Long = 0
}
