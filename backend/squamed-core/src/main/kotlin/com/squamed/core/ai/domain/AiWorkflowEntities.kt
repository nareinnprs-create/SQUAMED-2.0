package com.squamed.core.ai.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

// Indian-hospital audit: every AI suggestion, draft, scrub or check is stored with model/prompt
// versions, confidence and the human review trail so CDSCO / NABH evidence can be assembled.
@Entity
@Table(name = "output_record", schema = "ai")
class AiOutputRecord(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "output_type", nullable = false, length = 40) var outputType: String,
  @Column(name = "source_type", length = 40) var sourceType: String? = null,
  @Column(name = "source_id") var sourceId: UUID? = null,
  @Column(name = "patient_id") var patientId: UUID? = null,
  @Column(name = "encounter_id") var encounterId: UUID? = null,
  @Column(name = "admission_id") var admissionId: UUID? = null,
  @Column(name = "model_key", nullable = false, length = 160) var modelKey: String,
  @Column(name = "model_version", nullable = false, length = 60) var modelVersion: String = "1.0",
  @Column(name = "prompt_version", nullable = false, length = 120) var promptVersion: String,
  @Column(name = "provider", length = 60) var provider: String = "ECHO",
  @Column(name = "language", nullable = false, length = 10) var language: String = "en",
  @Column(name = "risk_class", nullable = false, length = 20) var riskClass: String = "MEDIUM",
  @Column(name = "confidence", precision = 5, scale = 2) var confidence: BigDecimal? = null,
  @Column(name = "input_summary", columnDefinition = "TEXT") var inputSummary: String? = null,
  @Column(name = "redacted_input", columnDefinition = "TEXT") var redactedInput: String? = null,
  @Column(name = "output_text", columnDefinition = "TEXT") var outputText: String? = null,
  @Column(name = "structured_json", columnDefinition = "TEXT") var structuredJson: String? = null,
  @Column(name = "human_review_status", nullable = false, length = 20) var humanReviewStatus: String = "PENDING",
  @Column(name = "reviewed_by") var reviewedBy: UUID? = null,
  @Column(name = "reviewed_at") var reviewedAt: Instant? = null,
  @Column(name = "review_notes", length = 400) var reviewNotes: String? = null,
  @Column(name = "task_id") var taskId: UUID? = null,
  @Column(name = "worklist", length = 80) var worklist: String? = null,
  @Column(name = "worklist_status", length = 20) var worklistStatus: String? = null,
  @Column(name = "linked_at") var linkedAt: Instant? = null,
  @Column(name = "approval_id") var approvalId: UUID? = null,
) : BaseEntity()

// Model eval / bias / fairness registry entries for clinical validation evidence.
@Entity
@Table(name = "model_evaluation", schema = "ai")
class AiModelEvaluation(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "model_key", nullable = false, length = 160) var modelKey: String,
  @Column(name = "model_version", nullable = false, length = 60) var modelVersion: String = "1.0",
  @Column(name = "evaluation_type", nullable = false, length = 20) var evaluationType: String = "EVAL",
  @Column(name = "dataset_name", nullable = false, length = 200) var datasetName: String,
  @Column(name = "dataset_size", nullable = false) var datasetSize: Int = 0,
  @Column(name = "metrics_json", columnDefinition = "TEXT") var metricsJson: String? = null,
  @Column(name = "subgroup_json", columnDefinition = "TEXT") var subgroupJson: String? = null,
  @Column(name = "fairness_score", precision = 6, scale = 2) var fairnessScore: BigDecimal? = null,
  @Column(name = "verdict", nullable = false, length = 20) var verdict: String = "PASS",
  @Column(name = "notes", columnDefinition = "TEXT") var notes: String? = null,
  @Column(name = "evaluated_by") var evaluatedBy: UUID? = null,
  @Column(name = "evaluated_at", nullable = false) var evaluatedAt: Instant = Instant.now(),
) : BaseEntity()

// Validation run record: local clinical validation / CDSCO submission evidence per model version.
@Entity
@Table(name = "validation_run", schema = "ai")
class AiValidationRun(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "model_key", nullable = false, length = 160) var modelKey: String,
  @Column(name = "model_version", nullable = false, length = 60) var modelVersion: String = "1.0",
  @Column(name = "validation_type", nullable = false, length = 30) var validationType: String = "LOCAL_VALIDATION",
  @Column(name = "protocol_ref", length = 160) var protocolRef: String? = null,
  @Column(name = "dataset_ref", length = 160) var datasetRef: String? = null,
  @Column(name = "cases_total", nullable = false) var casesTotal: Int = 0,
  @Column(name = "cases_passed", nullable = false) var casesPassed: Int = 0,
  @Column(name = "sensitivity", precision = 6, scale = 2) var sensitivity: BigDecimal? = null,
  @Column(name = "specificity", precision = 6, scale = 2) var specificity: BigDecimal? = null,
  @Column(name = "ppv", precision = 6, scale = 2) var ppv: BigDecimal? = null,
  @Column(name = "npv", precision = 6, scale = 2) var npv: BigDecimal? = null,
  @Column(name = "auc", precision = 6, scale = 2) var auc: BigDecimal? = null,
  @Column(name = "verdict", nullable = false, length = 20) var verdict: String = "PASS",
  @Column(name = "cdsco_class", length = 20) var cdscoClass: String? = null,
  @Column(name = "cdsco_registration_no", length = 80) var cdscoRegistrationNo: String? = null,
  @Column(name = "evidence_json", columnDefinition = "TEXT") var evidenceJson: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "COMPLETED",
  @Column(name = "notes", columnDefinition = "TEXT") var notes: String? = null,
  @Column(name = "run_by") var runBy: UUID? = null,
  @Column(name = "run_at", nullable = false) var runAt: Instant = Instant.now(),
) : BaseEntity()

// Unified operational forecast insight (beds / OT / inventory / no-show) with explanation + confidence.
@Entity
@Table(name = "forecast_insight", schema = "ai")
class AiForecastInsight(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "forecast_type", nullable = false, length = 30) var forecastType: String,
  @Column(name = "horizon_hours", nullable = false) var horizonHours: Int = 24,
  @Column(name = "generated_at", nullable = false) var generatedAt: Instant = Instant.now(),
  @Column(name = "summary", nullable = false, length = 500) var summary: String,
  @Column(name = "explanation", columnDefinition = "TEXT") var explanation: String? = null,
  @Column(name = "confidence", nullable = false, precision = 5, scale = 2) var confidence: BigDecimal = BigDecimal.ZERO,
  @Column(name = "metrics_json", columnDefinition = "TEXT") var metricsJson: String? = null,
  @Column(name = "basis_json", columnDefinition = "TEXT") var basisJson: String? = null,
  @Column(name = "model_version", nullable = false, length = 60) var modelVersion: String = "1.0",
  @Column(name = "prompt_version", nullable = false, length = 120) var promptVersion: String = "in-forecast-v1",
) : BaseEntity()
