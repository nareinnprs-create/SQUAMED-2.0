package com.squamed.core.aiclinical.domain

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
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "clinical_ai_draft", schema = "aiclinical")
class ClinicalAiDraft(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "encounter_id") var encounterId: UUID? = null,
  @Column(name = "draft_type", nullable = false, length = 30) var draftType: String,
  @Column(name = "status", nullable = false, length = 20) var status: String = "DRAFT",
  @Column(name = "source_text", columnDefinition = "text") var sourceText: String? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "output", columnDefinition = "jsonb", nullable = false)
  var output: JsonNode = JsonNodeFactory.instance.objectNode(),
  @Column(name = "model_name", length = 100) var modelName: String? = null,
  @Column(name = "confidence") var confidence: Double? = null,
  @Column(name = "phi_redacted", nullable = false) var phiRedacted: Boolean = false,
  @Column(name = "human_reviewed_by") var humanReviewedBy: UUID? = null,
  @Column(name = "reviewed_at") var reviewedAt: Instant? = null,
  @Column(name = "notes", length = 1000) var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ai_evaluation", schema = "aiclinical")
@EntityListeners(AuditingEntityListener::class)
class AiEvaluation(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "model_name", nullable = false, length = 100) var modelName: String,
  @Column(name = "task_type", nullable = false, length = 50) var taskType: String,
  @Column(name = "dataset_reference", length = 255) var datasetReference: String? = null,
  @Column(name = "accuracy") var accuracy: Double? = null,
  @Column(name = "precision_score") var precisionScore: Double? = null,
  @Column(name = "recall_score") var recallScore: Double? = null,
  @Column(name = "f1_score") var f1Score: Double? = null,
  @Column(name = "sample_size") var sampleSize: Int? = null,
  @Column(name = "evaluated_at", nullable = false) var evaluatedAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20) var status: String = "REVIEW",
  @Column(name = "notes", length = 1000) var notes: String? = null,
) {
  @Id
  @GeneratedValue
  @UuidGenerator
  @Column(name = "id", updatable = false, nullable = false)
  var id: UUID? = null

  @CreatedDate
  @Column(name = "created_at", nullable = false, updatable = false)
  var createdAt: Instant? = null

  @LastModifiedDate
  @Column(name = "updated_at", nullable = false)
  var updatedAt: Instant? = null

  @Version
  @Column(name = "version", nullable = false)
  var version: Long = 0
}

@Entity
@Table(name = "ai_audit_event", schema = "aiclinical")
@EntityListeners(AuditingEntityListener::class)
class AiAuditEvent(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "draft_id") var draftId: UUID? = null,
  @Column(name = "event_type", nullable = false, length = 30) var eventType: String,
  @Column(name = "actor_id") var actorId: UUID? = null,
  @Column(name = "model_name", length = 100) var modelName: String? = null,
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
