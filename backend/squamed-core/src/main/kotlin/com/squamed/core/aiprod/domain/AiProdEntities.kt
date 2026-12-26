package com.squamed.core.aiprod.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "asr_session", schema = "aiprod")
class AiProdAsrSession(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "audio_ref", length = 240)
  var audioRef: String? = null,
  @Column(name = "transcript", columnDefinition = "text")
  var transcript: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "started_at")
  var startedAt: Instant? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "transcript_segment", schema = "aiprod")
class AiProdTranscriptSegment(
  hospitalId: UUID,
  @Column(name = "asr_session_id")
  var asrSessionId: UUID? = null,
  @Column(name = "speaker", length = 80)
  var speaker: String? = null,
  @Column(name = "segment_text", columnDefinition = "text")
  var segmentText: String? = null,
  @Column(name = "start_ms")
  var startMs: Int? = null,
  @Column(name = "end_ms")
  var endMs: Int? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "TRANSCRIBED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "rag_query", schema = "aiprod")
class AiProdRagQuery(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "query", nullable = false, columnDefinition = "text")
  var query: String,
  @Column(name = "answer", columnDefinition = "text")
  var answer: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ANSWERED",
  @Column(name = "asked_by")
  var askedBy: UUID? = null,
  @Column(name = "asked_at")
  var askedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "rag_citation", schema = "aiprod")
class AiProdRagCitation(
  hospitalId: UUID,
  @Column(name = "rag_query_id")
  var ragQueryId: UUID? = null,
  @Column(name = "source_title", nullable = false, length = 240)
  var sourceTitle: String,
  @Column(name = "source_ref", length = 240)
  var sourceRef: String? = null,
  @Column(name = "confidence", precision = 5, scale = 2)
  var confidence: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "CITED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "eval_dataset", schema = "aiprod")
class AiProdEvalDataset(
  hospitalId: UUID,
  @Column(name = "dataset_code", nullable = false, length = 80)
  var datasetCode: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "case_count", nullable = false)
  var caseCount: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "eval_case", schema = "aiprod")
class AiProdEvalCase(
  hospitalId: UUID,
  @Column(name = "dataset_id")
  var datasetId: UUID? = null,
  @Column(name = "input_text", columnDefinition = "text")
  var inputText: String? = null,
  @Column(name = "expected_output", columnDefinition = "text")
  var expectedOutput: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "eval_result", schema = "aiprod")
class AiProdEvalResult(
  hospitalId: UUID,
  @Column(name = "dataset_id")
  var datasetId: UUID? = null,
  @Column(name = "model_code", nullable = false, length = 80)
  var modelCode: String,
  @Column(name = "metric", nullable = false, length = 80)
  var metric: String,
  @Column(name = "score", nullable = false, precision = 8, scale = 4)
  var score: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PASS",
  @Column(name = "ran_at")
  var ranAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "drift_metric", schema = "aiprod")
class AiProdDriftMetric(
  hospitalId: UUID,
  @Column(name = "model_code", nullable = false, length = 80)
  var modelCode: String,
  @Column(name = "metric_name", nullable = false, length = 80)
  var metricName: String,
  @Column(name = "baseline_value", nullable = false, precision = 12, scale = 4)
  var baselineValue: BigDecimal,
  @Column(name = "current_value", nullable = false, precision = 12, scale = 4)
  var currentValue: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OK",
  @Column(name = "measured_at")
  var measuredAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "shadow_run", schema = "aiprod")
class AiProdShadowRun(
  hospitalId: UUID,
  @Column(name = "model_code", nullable = false, length = 80)
  var modelCode: String,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "shadow_output", columnDefinition = "text")
  var shadowOutput: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RUNNING",
  @Column(name = "started_at")
  var startedAt: Instant? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ai_feedback", schema = "aiprod")
class AiProdAiFeedback(
  hospitalId: UUID,
  @Column(name = "model_code", nullable = false, length = 80)
  var modelCode: String,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "rating", nullable = false)
  var rating: Int,
  @Column(name = "comments", columnDefinition = "text")
  var comments: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "prompt_template", schema = "aiprod")
class AiProdPromptTemplate(
  hospitalId: UUID,
  @Column(name = "prompt_code", nullable = false, length = 80)
  var promptCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "prompt_version", length = 40)
  var promptVersion: String? = null,
  @Column(name = "template_text", columnDefinition = "text")
  var templateText: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "deployment_target", schema = "aiprod")
class AiProdDeploymentTarget(
  hospitalId: UUID,
  @Column(name = "target_name", nullable = false, length = 160)
  var targetName: String,
  @Column(name = "deployment_mode", nullable = false, length = 20)
  var deploymentMode: String,
  @Column(name = "endpoint_url", length = 300)
  var endpointUrl: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "agent_sandbox_run", schema = "aiprod")
class AiProdAgentSandboxRun(
  hospitalId: UUID,
  @Column(name = "agent_code", nullable = false, length = 80)
  var agentCode: String,
  @Column(name = "task", columnDefinition = "text")
  var task: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "output", columnDefinition = "text")
  var output: String? = null,
  @Column(name = "started_at")
  var startedAt: Instant? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "rollback_event", schema = "aiprod")
class AiProdRollbackEvent(
  hospitalId: UUID,
  @Column(name = "model_code", nullable = false, length = 80)
  var modelCode: String,
  @Column(name = "reason", columnDefinition = "text")
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ROLLED_BACK",
  @Column(name = "occurred_at")
  var occurredAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
