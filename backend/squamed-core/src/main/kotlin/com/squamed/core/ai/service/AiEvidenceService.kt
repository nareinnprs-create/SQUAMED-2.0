package com.squamed.core.ai.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.ai.domain.AiModelEvaluation
import com.squamed.core.ai.domain.AiValidationRun
import com.squamed.core.ai.repository.AiCostBudgetRepository
import com.squamed.core.ai.repository.AiIncidentRepository
import com.squamed.core.ai.repository.AiKillSwitchRepository
import com.squamed.core.ai.repository.AiModelEvaluationRepository
import com.squamed.core.ai.repository.AiOutputRecordRepository
import com.squamed.core.ai.repository.AiValidationRunRepository
import com.squamed.core.ai.repository.ClinicalValidationRepository
import com.squamed.core.ai.repository.EvalRunRepository
import com.squamed.core.ai.repository.HitlApprovalRepository
import com.squamed.core.ai.repository.ModelCardRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.util.UUID

data class ModelEvaluationInput(
  val modelKey: String,
  val modelVersion: String = "1.0",
  val evaluationType: String = "EVAL",
  val datasetName: String,
  val datasetSize: Int = 0,
  val metrics: Map<String, Any?>? = null,
  val subgroupMetrics: Map<String, Any?>? = null,
  val fairnessScore: BigDecimal? = null,
  val verdict: String = "PASS",
  val notes: String? = null,
)

data class ValidationRunInput(
  val modelKey: String,
  val modelVersion: String = "1.0",
  val validationType: String = "LOCAL_VALIDATION",
  val protocolRef: String? = null,
  val datasetRef: String? = null,
  val casesTotal: Int = 0,
  val casesPassed: Int = 0,
  val sensitivity: BigDecimal? = null,
  val specificity: BigDecimal? = null,
  val ppv: BigDecimal? = null,
  val npv: BigDecimal? = null,
  val auc: BigDecimal? = null,
  val verdict: String = "PASS",
  val cdscoClass: String? = null,
  val cdscoRegistrationNo: String? = null,
  val evidence: Map<String, Any?>? = null,
  val status: String = "COMPLETED",
  val notes: String? = null,
)

@Service
class AiEvidenceService(
  private val evaluationRepository: AiModelEvaluationRepository,
  private val validationRunRepository: AiValidationRunRepository,
  private val modelCardRepository: ModelCardRepository,
  private val clinicalValidationRepository: ClinicalValidationRepository,
  private val evalRunRepository: EvalRunRepository,
  private val incidentRepository: AiIncidentRepository,
  private val killSwitchRepository: AiKillSwitchRepository,
  private val budgetRepository: AiCostBudgetRepository,
  private val approvalRepository: HitlApprovalRepository,
  private val outputRepository: AiOutputRecordRepository,
  private val objectMapper: ObjectMapper,
  @Value("\${squamed.ai.stt.provider:echo}") private val sttProvider: String = "echo",
) {
  companion object {
    private val EVALUATION_TYPES = setOf("EVAL", "BIAS", "FAIRNESS")
    private val VERDICTS = setOf("PASS", "FAIL", "REVIEW")
    private val VALIDATION_TYPES = setOf("LOCAL_VALIDATION", "CLINICAL_VALIDATION", "CDSCO_SUBMISSION", "EXTERNAL_AUDIT")
    private val RUN_STATUSES = setOf("COMPLETED", "IN_REVIEW", "SUBMITTED", "APPROVED", "REJECTED")
  }

  @Transactional
  fun recordEvaluation(
    hospitalId: UUID,
    input: ModelEvaluationInput,
    actorId: UUID?,
  ): AiModelEvaluation {
    val modelKey = input.modelKey.trim()
    val datasetName = input.datasetName.trim()
    if (modelKey.isBlank() || datasetName.isBlank()) throw IllegalArgumentException("AI_EVALUATION_INCOMPLETE")
    if (input.datasetSize < 0) throw IllegalArgumentException("AI_EVALUATION_DATASET_SIZE_INVALID")
    val type = input.evaluationType.trim().uppercase()
    if (type !in EVALUATION_TYPES) throw IllegalArgumentException("AI_EVALUATION_TYPE_INVALID")
    val verdict = input.verdict.trim().uppercase()
    if (verdict !in VERDICTS) throw IllegalArgumentException("AI_EVALUATION_VERDICT_INVALID")
    input.fairnessScore?.let {
      if (it < BigDecimal.ZERO || it > BigDecimal("100")) throw IllegalArgumentException("AI_FAIRNESS_SCORE_INVALID")
    }
    return evaluationRepository.save(
      AiModelEvaluation(
        hospitalId = hospitalId,
        modelKey = modelKey,
        modelVersion = input.modelVersion.trim().ifBlank { "1.0" },
        evaluationType = type,
        datasetName = datasetName.take(200),
        datasetSize = input.datasetSize,
        metricsJson = input.metrics?.let { objectMapper.writeValueAsString(it) },
        subgroupJson = input.subgroupMetrics?.let { objectMapper.writeValueAsString(it) },
        fairnessScore = input.fairnessScore?.setScale(2, RoundingMode.HALF_UP),
        verdict = verdict,
        notes = input.notes?.trim(),
        evaluatedBy = actorId,
        evaluatedAt = Instant.now(),
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional(readOnly = true)
  fun evaluations(
    hospitalId: UUID,
    modelKey: String?,
  ): List<AiModelEvaluation> =
    if (modelKey.isNullOrBlank()) {
      evaluationRepository.findByHospitalIdOrderByEvaluatedAtDesc(hospitalId)
    } else {
      evaluationRepository.findByHospitalIdAndModelKeyOrderByEvaluatedAtDesc(hospitalId, modelKey.trim())
    }

  @Transactional
  fun recordValidationRun(
    hospitalId: UUID,
    input: ValidationRunInput,
    actorId: UUID?,
  ): AiValidationRun {
    val modelKey = input.modelKey.trim()
    if (modelKey.isBlank()) throw IllegalArgumentException("AI_VALIDATION_MODEL_REQUIRED")
    val type = input.validationType.trim().uppercase()
    if (type !in VALIDATION_TYPES) throw IllegalArgumentException("AI_VALIDATION_TYPE_INVALID")
    if (input.casesTotal < 0 || input.casesPassed < 0 || input.casesPassed > input.casesTotal) {
      throw IllegalArgumentException("AI_VALIDATION_CASES_INVALID")
    }
    val verdict = input.verdict.trim().uppercase()
    if (verdict !in VERDICTS) throw IllegalArgumentException("AI_VALIDATION_VERDICT_INVALID")
    val status = input.status.trim().uppercase()
    if (status !in RUN_STATUSES) throw IllegalArgumentException("AI_VALIDATION_STATUS_INVALID")
    listOfNotNull(input.sensitivity, input.specificity, input.ppv, input.npv, input.auc).forEach {
      if (it < BigDecimal.ZERO || it > BigDecimal("100")) throw IllegalArgumentException("AI_VALIDATION_METRIC_INVALID")
    }
    if (type == "CDSCO_SUBMISSION" && input.cdscoRegistrationNo.isNullOrBlank() && status == "SUBMITTED") {
      throw IllegalArgumentException("AI_CDSCO_REGISTRATION_REQUIRED")
    }
    return validationRunRepository.save(
      AiValidationRun(
        hospitalId = hospitalId,
        modelKey = modelKey,
        modelVersion = input.modelVersion.trim().ifBlank { "1.0" },
        validationType = type,
        protocolRef = input.protocolRef?.trim()?.take(160),
        datasetRef = input.datasetRef?.trim()?.take(160),
        casesTotal = input.casesTotal,
        casesPassed = input.casesPassed,
        sensitivity = input.sensitivity?.setScale(2, RoundingMode.HALF_UP),
        specificity = input.specificity?.setScale(2, RoundingMode.HALF_UP),
        ppv = input.ppv?.setScale(2, RoundingMode.HALF_UP),
        npv = input.npv?.setScale(2, RoundingMode.HALF_UP),
        auc = input.auc?.setScale(2, RoundingMode.HALF_UP),
        verdict = verdict,
        cdscoClass =
          input.cdscoClass
            ?.trim()
            ?.uppercase()
            ?.take(20),
        cdscoRegistrationNo = input.cdscoRegistrationNo?.trim()?.take(80),
        evidenceJson = input.evidence?.let { objectMapper.writeValueAsString(it) },
        status = status,
        notes = input.notes?.trim(),
        runBy = actorId,
        runAt = Instant.now(),
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional(readOnly = true)
  fun validationRuns(
    hospitalId: UUID,
    modelKey: String?,
  ): List<AiValidationRun> =
    if (modelKey.isNullOrBlank()) {
      validationRunRepository.findByHospitalIdOrderByRunAtDesc(hospitalId)
    } else {
      validationRunRepository.findByHospitalIdAndModelKeyOrderByRunAtDesc(hospitalId, modelKey.trim())
    }

  @Transactional(readOnly = true)
  fun evidence(
    hospitalId: UUID,
    modelKey: String?,
  ): Map<String, Any?> {
    val keyFilter = modelKey?.trim()?.takeIf { it.isNotBlank() }
    val models = modelCardRepository.findByHospitalIdOrderByModelKeyAscModelVersionDesc(hospitalId).filter { keyFilter == null || it.modelKey == keyFilter }
    val clinicalValidations =
      clinicalValidationRepository
        .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
        .filter { keyFilter == null || it.modelKey == keyFilter }
    val evaluations = evaluations(hospitalId, keyFilter)
    val runs = validationRuns(hospitalId, keyFilter)
    val evalRuns =
      evalRunRepository
        .findByHospitalIdOrderByRecordedAtDesc(hospitalId)
        .filter { keyFilter == null || it.subject.contains(keyFilter, ignoreCase = true) }
    val incidents =
      incidentRepository
        .findByHospitalIdOrderByReportedAtDesc(hospitalId)
        .filter { keyFilter == null || it.modelKey == keyFilter }
    val outputs = outputRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val killSwitch = killSwitchRepository.findByHospitalId(hospitalId)
    val approvals = approvalRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val budgets = budgetRepository.findByHospitalIdOrderByCapabilityAsc(hospitalId)
    val cdscoReadiness =
      models.map { card ->
        val cardValidations = clinicalValidations.filter { it.modelKey == card.modelKey && it.modelVersion == card.modelVersion }
        val cardRuns = runs.filter { it.modelKey == card.modelKey && it.modelVersion == card.modelVersion }
        val cardEvals = evaluations.filter { it.modelKey == card.modelKey && it.modelVersion == card.modelVersion }
        val latestValidation = cardValidations.maxByOrNull { it.createdAt ?: Instant.EPOCH }
        val registration = latestValidation?.cdscoRegistrationNo ?: cardRuns.mapNotNull { it.cdscoRegistrationNo }.firstOrNull()
        val readiness =
          when {
            latestValidation != null &&
              latestValidation.status == "APPROVED" &&
              (latestValidation.deviceClass == "CLASS_A" || !registration.isNullOrBlank()) -> "READY"

            cardRuns.any { it.verdict == "PASS" && !registration.isNullOrBlank() } -> "READY"

            cardRuns.isNotEmpty() || cardEvals.isNotEmpty() || cardValidations.isNotEmpty() -> "IN_REVIEW"

            else -> "PENDING"
          }
        mapOf(
          "modelKey" to card.modelKey,
          "modelVersion" to card.modelVersion,
          "name" to card.name,
          "riskClass" to card.riskClass,
          "validationStatus" to card.validationStatus,
          "deviceClass" to latestValidation?.deviceClass,
          "cdscoRegistrationNo" to registration,
          "evaluationCount" to cardEvals.size,
          "validationRunCount" to cardRuns.size,
          "latestVerdict" to (cardRuns.firstOrNull()?.verdict ?: cardEvals.firstOrNull()?.verdict),
          "readiness" to readiness,
        )
      }
    val byType = outputs.groupingBy { it.outputType }.eachCount()
    val pendingReview = outputs.count { it.humanReviewStatus == "PENDING" }
    val outputStats =
      mapOf(
        "total" to outputs.size,
        "pendingReview" to pendingReview,
        "approved" to outputs.count { it.humanReviewStatus == "APPROVED" },
        "rejected" to outputs.count { it.humanReviewStatus == "REJECTED" },
        "edited" to outputs.count { it.humanReviewStatus == "EDITED" },
        "highRisk" to outputs.count { it.riskClass == "HIGH" || it.riskClass == "CRITICAL" },
        "byType" to byType,
      )
    return mapOf(
      "generatedAt" to Instant.now(),
      "hospitalId" to hospitalId,
      "modelKey" to keyFilter,
      "providerConfig" to
        mapOf(
          "llmProvider" to (System.getenv("SQUAMED_AI_PROVIDER") ?: "ECHO"),
          "sttProvider" to sttProvider,
          "fallback" to "echo/local",
        ),
      "killSwitch" to
        mapOf(
          "engaged" to (killSwitch?.engaged ?: false),
          "reason" to killSwitch?.reason,
          "engagedAt" to killSwitch?.engagedAt,
        ),
      "models" to models,
      "clinicalValidations" to clinicalValidations,
      "modelEvaluations" to evaluations,
      "validationRuns" to runs,
      "evalRuns" to evalRuns,
      "incidents" to incidents,
      "costBudgets" to budgets,
      "hitlApprovals" to
        mapOf(
          "total" to approvals.size,
          "pending" to approvals.count { it.status == "PENDING" },
          "items" to approvals.take(50),
        ),
      "outputStats" to outputStats,
      "cdscoReadiness" to cdscoReadiness,
    )
  }

  @Transactional(readOnly = true)
  fun exportEvidenceCsv(
    hospitalId: UUID,
    modelKey: String?,
  ): String {
    val keyFilter = modelKey?.trim()?.takeIf { it.isNotBlank() }
    val rows = mutableListOf<List<String>>()
    modelCardRepository
      .findByHospitalIdOrderByModelKeyAscModelVersionDesc(hospitalId)
      .filter { keyFilter == null || it.modelKey == keyFilter }
      .forEach { card ->
        rows +=
          listOf(
            "MODEL_CARD",
            card.modelKey,
            card.modelVersion,
            card.riskClass,
            card.name,
            "",
            card.evalScore?.toString() ?: "",
            card.validationStatus,
            "",
            (card.updatedAt ?: card.createdAt)?.toString() ?: "",
            card.purpose ?: "",
          )
      }
    evaluations(hospitalId, keyFilter).forEach { row ->
      rows +=
        listOf(
          "MODEL_EVALUATION",
          row.modelKey,
          row.modelVersion,
          row.evaluationType,
          row.datasetName,
          row.datasetSize.toString(),
          row.fairnessScore?.toString() ?: "",
          row.verdict,
          "",
          row.evaluatedAt.toString(),
          row.notes ?: "",
        )
    }
    validationRuns(hospitalId, keyFilter).forEach { row ->
      rows +=
        listOf(
          "VALIDATION_RUN",
          row.modelKey,
          row.modelVersion,
          row.validationType,
          row.protocolRef ?: row.datasetRef ?: "",
          "${row.casesPassed}/${row.casesTotal}",
          row.auc?.toString() ?: row.sensitivity?.toString() ?: "",
          row.verdict,
          row.cdscoRegistrationNo ?: "",
          row.runAt.toString(),
          row.notes ?: "",
        )
    }
    clinicalValidationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { keyFilter == null || it.modelKey == keyFilter }
      .forEach { row ->
        rows +=
          listOf(
            "CLINICAL_VALIDATION",
            row.modelKey,
            row.modelVersion,
            row.deviceClass,
            row.intendedUse,
            "",
            "",
            row.status,
            row.cdscoRegistrationNo ?: "",
            (row.updatedAt ?: row.createdAt)?.toString() ?: "",
            row.reviewerNotes ?: "",
          )
      }
    val header = "recordType,modelKey,modelVersion,type,nameOrProtocol,datasetOrCases,score,verdictOrStatus,cdscoRegistrationNo,recordedAt,notes"
    return (listOf(header) + rows.map { row -> row.joinToString(",") { csvCell(it) } }).joinToString("\n")
  }

  private fun csvCell(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""
}
