package com.squamed.core.aiprod.service

import com.squamed.core.aiprod.api.AiProdAgentRunDto
import com.squamed.core.aiprod.api.AiProdAgentRunRequest
import com.squamed.core.aiprod.api.AiProdAsrSessionDto
import com.squamed.core.aiprod.api.AiProdAsrSessionRequest
import com.squamed.core.aiprod.api.AiProdDeploymentTargetDto
import com.squamed.core.aiprod.api.AiProdDeploymentTargetRequest
import com.squamed.core.aiprod.api.AiProdDriftMetricDto
import com.squamed.core.aiprod.api.AiProdDriftMetricRequest
import com.squamed.core.aiprod.api.AiProdEvalCaseDto
import com.squamed.core.aiprod.api.AiProdEvalCaseRequest
import com.squamed.core.aiprod.api.AiProdEvalDatasetDto
import com.squamed.core.aiprod.api.AiProdEvalDatasetRequest
import com.squamed.core.aiprod.api.AiProdEvalResultDto
import com.squamed.core.aiprod.api.AiProdEvalResultRequest
import com.squamed.core.aiprod.api.AiProdFeedbackDto
import com.squamed.core.aiprod.api.AiProdFeedbackRequest
import com.squamed.core.aiprod.api.AiProdPromptDto
import com.squamed.core.aiprod.api.AiProdPromptRequest
import com.squamed.core.aiprod.api.AiProdRagCitationDto
import com.squamed.core.aiprod.api.AiProdRagCitationRequest
import com.squamed.core.aiprod.api.AiProdRagQueryDto
import com.squamed.core.aiprod.api.AiProdRagQueryRequest
import com.squamed.core.aiprod.api.AiProdRollbackDto
import com.squamed.core.aiprod.api.AiProdRollbackRequest
import com.squamed.core.aiprod.api.AiProdShadowRunDto
import com.squamed.core.aiprod.api.AiProdShadowRunRequest
import com.squamed.core.aiprod.api.AiProdStatusRequest
import com.squamed.core.aiprod.api.AiProdTranscriptSegmentDto
import com.squamed.core.aiprod.api.AiProdTranscriptSegmentRequest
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
import com.squamed.core.aiprod.repository.AiProdAgentSandboxRunRepository
import com.squamed.core.aiprod.repository.AiProdAiFeedbackRepository
import com.squamed.core.aiprod.repository.AiProdAsrSessionRepository
import com.squamed.core.aiprod.repository.AiProdDeploymentTargetRepository
import com.squamed.core.aiprod.repository.AiProdDriftMetricRepository
import com.squamed.core.aiprod.repository.AiProdEvalCaseRepository
import com.squamed.core.aiprod.repository.AiProdEvalDatasetRepository
import com.squamed.core.aiprod.repository.AiProdEvalResultRepository
import com.squamed.core.aiprod.repository.AiProdPromptTemplateRepository
import com.squamed.core.aiprod.repository.AiProdRagCitationRepository
import com.squamed.core.aiprod.repository.AiProdRagQueryRepository
import com.squamed.core.aiprod.repository.AiProdRollbackEventRepository
import com.squamed.core.aiprod.repository.AiProdShadowRunRepository
import com.squamed.core.aiprod.repository.AiProdTranscriptSegmentRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class AiProdService(
  private val asrSessionRepository: AiProdAsrSessionRepository,
  private val transcriptSegmentRepository: AiProdTranscriptSegmentRepository,
  private val ragQueryRepository: AiProdRagQueryRepository,
  private val ragCitationRepository: AiProdRagCitationRepository,
  private val evalDatasetRepository: AiProdEvalDatasetRepository,
  private val evalCaseRepository: AiProdEvalCaseRepository,
  private val evalResultRepository: AiProdEvalResultRepository,
  private val driftMetricRepository: AiProdDriftMetricRepository,
  private val shadowRunRepository: AiProdShadowRunRepository,
  private val feedbackRepository: AiProdAiFeedbackRepository,
  private val promptTemplateRepository: AiProdPromptTemplateRepository,
  private val deploymentTargetRepository: AiProdDeploymentTargetRepository,
  private val agentSandboxRunRepository: AiProdAgentSandboxRunRepository,
  private val rollbackEventRepository: AiProdRollbackEventRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val ASR_STATUSES = setOf("QUEUED", "TRANSCRIBED", "FAILED")
    val SEGMENT_STATUSES = setOf("TRANSCRIBED", "EDITED")
    val RAG_STATUSES = setOf("ANSWERED", "ESCALATED")
    val CITATION_STATUSES = setOf("CITED", "REJECTED")
    val DATASET_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    val CASE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val EVAL_STATUSES = setOf("PASS", "FAIL", "WARN")
    val DRIFT_STATUSES = setOf("OK", "WARN", "CRITICAL")
    val SHADOW_STATUSES = setOf("RUNNING", "COMPLETED", "FAILED")
    val FEEDBACK_STATUSES = setOf("RECORDED", "REVIEWED")
    val PROMPT_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    val DEPLOYMENT_MODES = setOf("ON_PREM", "EDGE", "INDIAN_CLOUD", "CLOUD")
    val DEPLOYMENT_STATUSES = setOf("DRAFT", "ACTIVE", "INACTIVE")
    val AGENT_STATUSES = setOf("QUEUED", "RUNNING", "COMPLETED", "FAILED")
    val ROLLBACK_STATUSES = setOf("ROLLED_BACK", "REVERTED")
    private val LANGUAGE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")
  }

  private fun norm(
    v: String?,
    allowed: Set<String>,
    code: String,
    default: String? = null,
  ): String {
    val s = v?.trim()?.uppercase()?.ifEmpty { null } ?: default ?: throw IllegalArgumentException(code)
    require(s in allowed) { code }
    return s
  }

  private fun optStatus(
    v: String?,
    allowed: Set<String>,
    code: String,
  ): String? {
    val s = v?.trim()?.uppercase()?.ifEmpty { null }
    if (s != null) require(s in allowed) { code }
    return s
  }

  private fun text(
    v: String?,
    max: Int? = null,
  ): String? {
    val s = v?.trim()?.ifEmpty { null } ?: return null
    return if (max != null) s.take(max) else s
  }

  private fun publish(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "aiprod",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload + ("location" to "AI_PRODUCTION"),
      ),
    )
  }

  // --- ASR sessions ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun asrSessions(
    hospitalId: UUID,
    status: String?,
  ): List<AiProdAsrSessionDto> {
    val st = optStatus(status, ASR_STATUSES, "AIPROD_ASR_STATUS_INVALID")
    return asrSessionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { AiProdAsrSessionDto.from(it) }
  }

  @Transactional
  fun createAsrSession(
    hospitalId: UUID,
    req: AiProdAsrSessionRequest,
  ): AiProdAsrSessionDto {
    val language =
      req.languageCode
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "en"
    require(LANGUAGE_PATTERN.matches(language)) { "AIPROD_LANGUAGE_INVALID" }
    val saved =
      asrSessionRepository.save(
        AiProdAsrSession(
          hospitalId = hospitalId,
          patientId = req.patientId,
          languageCode = language,
          audioRef = text(req.audioRef, 240),
          status = "QUEUED",
          startedAt = Instant.now(),
        ),
      )
    return AiProdAsrSessionDto.from(saved)
  }

  @Transactional
  fun updateAsrSessionStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiProdStatusRequest,
  ): AiProdAsrSessionDto {
    val status = norm(req.status, ASR_STATUSES, "AIPROD_ASR_STATUS_INVALID")
    val session =
      asrSessionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIPROD_ASR_NOT_FOUND")
    session.status = status
    req.transcript?.let { session.transcript = text(it) }
    if (status == "TRANSCRIBED" || status == "FAILED") {
      if (session.completedAt == null) session.completedAt = Instant.now()
    } else {
      session.completedAt = null
    }
    return AiProdAsrSessionDto.from(asrSessionRepository.save(session))
  }

  // --- Transcript segments --------------------------------------------------
  @Transactional(readOnly = true)
  fun transcriptSegments(
    hospitalId: UUID,
    asrSessionId: UUID?,
    status: String?,
  ): List<AiProdTranscriptSegmentDto> {
    val st = optStatus(status, SEGMENT_STATUSES, "AIPROD_SEGMENT_STATUS_INVALID")
    return transcriptSegmentRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { asrSessionId == null || it.asrSessionId == asrSessionId }
      .filter { st == null || it.status == st }
      .map { AiProdTranscriptSegmentDto.from(it) }
  }

  @Transactional
  fun createTranscriptSegment(
    hospitalId: UUID,
    req: AiProdTranscriptSegmentRequest,
  ): AiProdTranscriptSegmentDto {
    req.asrSessionId?.let {
      asrSessionRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("AIPROD_ASR_NOT_FOUND")
    }
    val startMs = req.startMs
    val endMs = req.endMs
    require(startMs == null || startMs >= 0) { "AIPROD_SEGMENT_RANGE_INVALID" }
    require(endMs == null || endMs >= 0) { "AIPROD_SEGMENT_RANGE_INVALID" }
    require(startMs == null || endMs == null || endMs >= startMs) { "AIPROD_SEGMENT_RANGE_INVALID" }
    val saved =
      transcriptSegmentRepository.save(
        AiProdTranscriptSegment(
          hospitalId = hospitalId,
          asrSessionId = req.asrSessionId,
          speaker = text(req.speaker, 80),
          segmentText = text(req.segmentText),
          startMs = startMs,
          endMs = endMs,
          status = "TRANSCRIBED",
        ),
      )
    return AiProdTranscriptSegmentDto.from(saved)
  }

  @Transactional
  fun updateTranscriptSegmentStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiProdStatusRequest,
  ): AiProdTranscriptSegmentDto {
    val status = norm(req.status, SEGMENT_STATUSES, "AIPROD_SEGMENT_STATUS_INVALID")
    val segment =
      transcriptSegmentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIPROD_SEGMENT_NOT_FOUND")
    segment.status = status
    req.segmentText?.let { segment.segmentText = text(it) }
    return AiProdTranscriptSegmentDto.from(transcriptSegmentRepository.save(segment))
  }

  // --- RAG queries ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun ragQueries(
    hospitalId: UUID,
    status: String?,
  ): List<AiProdRagQueryDto> {
    val st = optStatus(status, RAG_STATUSES, "AIPROD_RAG_STATUS_INVALID")
    return ragQueryRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { AiProdRagQueryDto.from(it) }
  }

  @Transactional
  fun createRagQuery(
    hospitalId: UUID,
    req: AiProdRagQueryRequest,
  ): AiProdRagQueryDto {
    val query = text(req.query) ?: throw IllegalArgumentException("AIPROD_RAG_QUERY_REQUIRED")
    val saved =
      ragQueryRepository.save(
        AiProdRagQuery(
          hospitalId = hospitalId,
          patientId = req.patientId,
          query = query,
          answer = text(req.answer),
          status = "ANSWERED",
          askedBy = req.askedBy,
          askedAt = Instant.now(),
        ),
      )
    return AiProdRagQueryDto.from(saved)
  }

  @Transactional
  fun updateRagQueryStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiProdStatusRequest,
  ): AiProdRagQueryDto {
    val status = norm(req.status, RAG_STATUSES, "AIPROD_RAG_STATUS_INVALID")
    val query =
      ragQueryRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIPROD_RAG_NOT_FOUND")
    query.status = status
    return AiProdRagQueryDto.from(ragQueryRepository.save(query))
  }

  // --- RAG citations --------------------------------------------------------
  @Transactional(readOnly = true)
  fun ragCitations(
    hospitalId: UUID,
    status: String?,
    ragQueryId: UUID?,
  ): List<AiProdRagCitationDto> {
    val st = optStatus(status, CITATION_STATUSES, "AIPROD_CITATION_STATUS_INVALID")
    return ragCitationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { ragQueryId == null || it.ragQueryId == ragQueryId }
      .filter { st == null || it.status == st }
      .map { AiProdRagCitationDto.from(it) }
  }

  @Transactional
  fun createRagCitation(
    hospitalId: UUID,
    req: AiProdRagCitationRequest,
  ): AiProdRagCitationDto {
    val sourceTitle = text(req.sourceTitle, 240) ?: throw IllegalArgumentException("AIPROD_CITATION_SOURCE_REQUIRED")
    req.ragQueryId?.let {
      ragQueryRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("AIPROD_RAG_NOT_FOUND")
    }
    req.confidence?.let { require(it >= BigDecimal.ZERO && it <= BigDecimal("100")) { "AIPROD_CITATION_CONFIDENCE_INVALID" } }
    val saved =
      ragCitationRepository.save(
        AiProdRagCitation(
          hospitalId = hospitalId,
          ragQueryId = req.ragQueryId,
          sourceTitle = sourceTitle,
          sourceRef = text(req.sourceRef, 240),
          confidence = req.confidence,
          status = "CITED",
        ),
      )
    return AiProdRagCitationDto.from(saved)
  }

  @Transactional
  fun updateRagCitationStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiProdStatusRequest,
  ): AiProdRagCitationDto {
    val status = norm(req.status, CITATION_STATUSES, "AIPROD_CITATION_STATUS_INVALID")
    val citation =
      ragCitationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIPROD_CITATION_NOT_FOUND")
    citation.status = status
    return AiProdRagCitationDto.from(ragCitationRepository.save(citation))
  }

  // --- Eval datasets --------------------------------------------------------
  @Transactional(readOnly = true)
  fun evalDatasets(
    hospitalId: UUID,
    status: String?,
  ): List<AiProdEvalDatasetDto> {
    val st = optStatus(status, DATASET_STATUSES, "AIPROD_DATASET_STATUS_INVALID")
    return evalDatasetRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { AiProdEvalDatasetDto.from(it) }
  }

  @Transactional
  fun createEvalDataset(
    hospitalId: UUID,
    req: AiProdEvalDatasetRequest,
  ): AiProdEvalDatasetDto {
    val code = text(req.datasetCode, 80) ?: throw IllegalArgumentException("AIPROD_DATASET_CODE_REQUIRED")
    val title = text(req.title, 200) ?: throw IllegalArgumentException("AIPROD_DATASET_TITLE_REQUIRED")
    val caseCount = req.caseCount ?: 0
    require(caseCount >= 0) { "AIPROD_DATASET_CASE_COUNT_INVALID" }
    val saved =
      evalDatasetRepository.save(
        AiProdEvalDataset(hospitalId = hospitalId, datasetCode = code, title = title, caseCount = caseCount, status = "DRAFT"),
      )
    return AiProdEvalDatasetDto.from(saved)
  }

  @Transactional
  fun updateEvalDatasetStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiProdStatusRequest,
  ): AiProdEvalDatasetDto {
    val status = norm(req.status, DATASET_STATUSES, "AIPROD_DATASET_STATUS_INVALID")
    val dataset =
      evalDatasetRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIPROD_DATASET_NOT_FOUND")
    dataset.status = status
    return AiProdEvalDatasetDto.from(evalDatasetRepository.save(dataset))
  }

  // --- Eval cases -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun evalCases(
    hospitalId: UUID,
    status: String?,
    datasetId: UUID?,
  ): List<AiProdEvalCaseDto> {
    val st = optStatus(status, CASE_STATUSES, "AIPROD_CASE_STATUS_INVALID")
    return evalCaseRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { datasetId == null || it.datasetId == datasetId }
      .filter { st == null || it.status == st }
      .map { AiProdEvalCaseDto.from(it) }
  }

  @Transactional
  fun createEvalCase(
    hospitalId: UUID,
    req: AiProdEvalCaseRequest,
  ): AiProdEvalCaseDto {
    req.datasetId?.let {
      evalDatasetRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("AIPROD_DATASET_NOT_FOUND")
    }
    val saved =
      evalCaseRepository.save(
        AiProdEvalCase(
          hospitalId = hospitalId,
          datasetId = req.datasetId,
          inputText = text(req.inputText),
          expectedOutput = text(req.expectedOutput),
          status = "ACTIVE",
        ),
      )
    return AiProdEvalCaseDto.from(saved)
  }

  @Transactional
  fun updateEvalCaseStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiProdStatusRequest,
  ): AiProdEvalCaseDto {
    val status = norm(req.status, CASE_STATUSES, "AIPROD_CASE_STATUS_INVALID")
    val evalCase =
      evalCaseRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIPROD_CASE_NOT_FOUND")
    evalCase.status = status
    return AiProdEvalCaseDto.from(evalCaseRepository.save(evalCase))
  }

  // --- Eval results ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun evalResults(
    hospitalId: UUID,
    status: String?,
    modelCode: String?,
  ): List<AiProdEvalResultDto> {
    val st = optStatus(status, EVAL_STATUSES, "AIPROD_EVAL_STATUS_INVALID")
    return evalResultRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { modelCode.isNullOrBlank() || it.modelCode == modelCode.trim() }
      .map { AiProdEvalResultDto.from(it) }
  }

  @Transactional
  fun createEvalResult(
    hospitalId: UUID,
    req: AiProdEvalResultRequest,
  ): AiProdEvalResultDto {
    val modelCode = text(req.modelCode, 80) ?: throw IllegalArgumentException("AIPROD_MODEL_CODE_REQUIRED")
    val metric = text(req.metric, 80) ?: throw IllegalArgumentException("AIPROD_METRIC_REQUIRED")
    val score = req.score ?: throw IllegalArgumentException("AIPROD_EVAL_SCORE_REQUIRED")
    val status = norm(req.status, EVAL_STATUSES, "AIPROD_EVAL_STATUS_INVALID", "PASS")
    req.datasetId?.let {
      evalDatasetRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("AIPROD_DATASET_NOT_FOUND")
    }
    val saved =
      evalResultRepository.save(
        AiProdEvalResult(
          hospitalId = hospitalId,
          datasetId = req.datasetId,
          modelCode = modelCode,
          metric = metric,
          score = score,
          status = status,
          ranAt = req.ranAt ?: Instant.now(),
        ),
      )
    return AiProdEvalResultDto.from(saved)
  }

  // --- Drift metrics --------------------------------------------------------
  @Transactional(readOnly = true)
  fun driftMetrics(
    hospitalId: UUID,
    status: String?,
    modelCode: String?,
  ): List<AiProdDriftMetricDto> {
    val st = optStatus(status, DRIFT_STATUSES, "AIPROD_DRIFT_STATUS_INVALID")
    return driftMetricRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { modelCode.isNullOrBlank() || it.modelCode == modelCode.trim() }
      .map { AiProdDriftMetricDto.from(it) }
  }

  @Transactional
  fun createDriftMetric(
    hospitalId: UUID,
    req: AiProdDriftMetricRequest,
  ): AiProdDriftMetricDto {
    val modelCode = text(req.modelCode, 80) ?: throw IllegalArgumentException("AIPROD_MODEL_CODE_REQUIRED")
    val metricName = text(req.metricName, 80) ?: throw IllegalArgumentException("AIPROD_METRIC_REQUIRED")
    val baseline = req.baselineValue ?: throw IllegalArgumentException("AIPROD_DRIFT_BASELINE_REQUIRED")
    val current = req.currentValue ?: throw IllegalArgumentException("AIPROD_DRIFT_CURRENT_REQUIRED")
    val saved =
      driftMetricRepository.save(
        AiProdDriftMetric(
          hospitalId = hospitalId,
          modelCode = modelCode,
          metricName = metricName,
          baselineValue = baseline,
          currentValue = current,
          status = "OK",
          measuredAt = req.measuredAt ?: Instant.now(),
        ),
      )
    return AiProdDriftMetricDto.from(saved)
  }

  @Transactional
  fun updateDriftMetricStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiProdStatusRequest,
  ): AiProdDriftMetricDto {
    val status = norm(req.status, DRIFT_STATUSES, "AIPROD_DRIFT_STATUS_INVALID")
    val metric =
      driftMetricRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIPROD_DRIFT_NOT_FOUND")
    val wasCritical = metric.status == "CRITICAL"
    metric.status = status
    val saved = driftMetricRepository.save(metric)
    if (status == "CRITICAL" && !wasCritical) {
      publish(
        "aiprod.drift_critical",
        "drift_metric",
        saved.id,
        hospitalId,
        mapOf(
          "driftMetricId" to saved.id,
          "modelCode" to saved.modelCode,
          "metricName" to saved.metricName,
          "baselineValue" to saved.baselineValue,
          "currentValue" to saved.currentValue,
          "status" to saved.status,
        ),
      )
    }
    return AiProdDriftMetricDto.from(saved)
  }

  // --- Shadow runs ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun shadowRuns(
    hospitalId: UUID,
    status: String?,
  ): List<AiProdShadowRunDto> {
    val st = optStatus(status, SHADOW_STATUSES, "AIPROD_SHADOW_STATUS_INVALID")
    return shadowRunRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { AiProdShadowRunDto.from(it) }
  }

  @Transactional
  fun createShadowRun(
    hospitalId: UUID,
    req: AiProdShadowRunRequest,
  ): AiProdShadowRunDto {
    val modelCode = text(req.modelCode, 80) ?: throw IllegalArgumentException("AIPROD_MODEL_CODE_REQUIRED")
    val saved =
      shadowRunRepository.save(
        AiProdShadowRun(
          hospitalId = hospitalId,
          modelCode = modelCode,
          patientId = req.patientId,
          status = "RUNNING",
          startedAt = Instant.now(),
        ),
      )
    return AiProdShadowRunDto.from(saved)
  }

  @Transactional
  fun updateShadowRunStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiProdStatusRequest,
  ): AiProdShadowRunDto {
    val status = norm(req.status, SHADOW_STATUSES, "AIPROD_SHADOW_STATUS_INVALID")
    val run =
      shadowRunRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIPROD_SHADOW_NOT_FOUND")
    run.status = status
    req.shadowOutput?.let { run.shadowOutput = text(it) }
    if (status == "RUNNING") {
      run.completedAt = null
    } else if (run.completedAt == null) {
      run.completedAt = Instant.now()
    }
    return AiProdShadowRunDto.from(shadowRunRepository.save(run))
  }

  // --- Feedback -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun feedback(
    hospitalId: UUID,
    status: String?,
  ): List<AiProdFeedbackDto> {
    val st = optStatus(status, FEEDBACK_STATUSES, "AIPROD_FEEDBACK_STATUS_INVALID")
    return feedbackRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { AiProdFeedbackDto.from(it) }
  }

  @Transactional
  fun createFeedback(
    hospitalId: UUID,
    req: AiProdFeedbackRequest,
  ): AiProdFeedbackDto {
    val modelCode = text(req.modelCode, 80) ?: throw IllegalArgumentException("AIPROD_MODEL_CODE_REQUIRED")
    val rating = req.rating ?: throw IllegalArgumentException("AIPROD_FEEDBACK_RATING_REQUIRED")
    require(rating in 1..5) { "AIPROD_FEEDBACK_RATING_INVALID" }
    val saved =
      feedbackRepository.save(
        AiProdAiFeedback(
          hospitalId = hospitalId,
          modelCode = modelCode,
          userId = req.userId,
          rating = rating,
          comments = text(req.comments),
          status = "RECORDED",
        ),
      )
    return AiProdFeedbackDto.from(saved)
  }

  // --- Prompt templates -----------------------------------------------------
  @Transactional(readOnly = true)
  fun prompts(
    hospitalId: UUID,
    status: String?,
  ): List<AiProdPromptDto> {
    val st = optStatus(status, PROMPT_STATUSES, "AIPROD_PROMPT_STATUS_INVALID")
    return promptTemplateRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { AiProdPromptDto.from(it) }
  }

  @Transactional
  fun createPrompt(
    hospitalId: UUID,
    req: AiProdPromptRequest,
  ): AiProdPromptDto {
    val code = text(req.promptCode, 80) ?: throw IllegalArgumentException("AIPROD_PROMPT_CODE_REQUIRED")
    val name = text(req.name, 200) ?: throw IllegalArgumentException("AIPROD_PROMPT_NAME_REQUIRED")
    val saved =
      promptTemplateRepository.save(
        AiProdPromptTemplate(
          hospitalId = hospitalId,
          promptCode = code,
          name = name,
          promptVersion = text(req.version, 40),
          templateText = text(req.templateText),
          status = "DRAFT",
        ),
      )
    return AiProdPromptDto.from(saved)
  }

  @Transactional
  fun updatePromptStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiProdStatusRequest,
  ): AiProdPromptDto {
    val status = norm(req.status, PROMPT_STATUSES, "AIPROD_PROMPT_STATUS_INVALID")
    val prompt =
      promptTemplateRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIPROD_PROMPT_NOT_FOUND")
    prompt.status = status
    return AiProdPromptDto.from(promptTemplateRepository.save(prompt))
  }

  // --- Deployment targets ---------------------------------------------------
  @Transactional(readOnly = true)
  fun deploymentTargets(
    hospitalId: UUID,
    status: String?,
  ): List<AiProdDeploymentTargetDto> {
    val st = optStatus(status, DEPLOYMENT_STATUSES, "AIPROD_DEPLOYMENT_STATUS_INVALID")
    return deploymentTargetRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { AiProdDeploymentTargetDto.from(it) }
  }

  @Transactional
  fun createDeploymentTarget(
    hospitalId: UUID,
    req: AiProdDeploymentTargetRequest,
  ): AiProdDeploymentTargetDto {
    val targetName = text(req.targetName, 160) ?: throw IllegalArgumentException("AIPROD_DEPLOYMENT_NAME_REQUIRED")
    val mode = norm(req.deploymentMode, DEPLOYMENT_MODES, "AIPROD_DEPLOYMENT_MODE_INVALID")
    val saved =
      deploymentTargetRepository.save(
        AiProdDeploymentTarget(
          hospitalId = hospitalId,
          targetName = targetName,
          deploymentMode = mode,
          endpointUrl = text(req.endpointUrl, 300),
          status = "DRAFT",
        ),
      )
    return AiProdDeploymentTargetDto.from(saved)
  }

  @Transactional
  fun updateDeploymentTargetStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiProdStatusRequest,
  ): AiProdDeploymentTargetDto {
    val status = norm(req.status, DEPLOYMENT_STATUSES, "AIPROD_DEPLOYMENT_STATUS_INVALID")
    val target =
      deploymentTargetRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIPROD_DEPLOYMENT_NOT_FOUND")
    val wasActive = target.status == "ACTIVE"
    target.status = status
    val saved = deploymentTargetRepository.save(target)
    if (status == "ACTIVE" && !wasActive) {
      publish(
        "aiprod.deployment_activated",
        "deployment_target",
        saved.id,
        hospitalId,
        mapOf(
          "deploymentTargetId" to saved.id,
          "targetName" to saved.targetName,
          "deploymentMode" to saved.deploymentMode,
          "endpointUrl" to saved.endpointUrl,
          "status" to saved.status,
        ),
      )
    }
    return AiProdDeploymentTargetDto.from(saved)
  }

  // --- Agent sandbox runs ---------------------------------------------------
  @Transactional(readOnly = true)
  fun agentRuns(
    hospitalId: UUID,
    status: String?,
  ): List<AiProdAgentRunDto> {
    val st = optStatus(status, AGENT_STATUSES, "AIPROD_AGENT_STATUS_INVALID")
    return agentSandboxRunRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { AiProdAgentRunDto.from(it) }
  }

  @Transactional
  fun createAgentRun(
    hospitalId: UUID,
    req: AiProdAgentRunRequest,
  ): AiProdAgentRunDto {
    val agentCode = text(req.agentCode, 80) ?: throw IllegalArgumentException("AIPROD_AGENT_CODE_REQUIRED")
    val saved =
      agentSandboxRunRepository.save(
        AiProdAgentSandboxRun(
          hospitalId = hospitalId,
          agentCode = agentCode,
          task = text(req.task),
          status = "QUEUED",
          startedAt = Instant.now(),
        ),
      )
    return AiProdAgentRunDto.from(saved)
  }

  @Transactional
  fun updateAgentRunStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiProdStatusRequest,
  ): AiProdAgentRunDto {
    val status = norm(req.status, AGENT_STATUSES, "AIPROD_AGENT_STATUS_INVALID")
    val run =
      agentSandboxRunRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIPROD_AGENT_NOT_FOUND")
    run.status = status
    req.output?.let { run.output = text(it) }
    if (status == "RUNNING" && run.startedAt == null) run.startedAt = Instant.now()
    if (status == "COMPLETED" || status == "FAILED") {
      if (run.completedAt == null) run.completedAt = Instant.now()
    } else {
      run.completedAt = null
    }
    return AiProdAgentRunDto.from(agentSandboxRunRepository.save(run))
  }

  // --- Rollback events ------------------------------------------------------
  @Transactional(readOnly = true)
  fun rollbacks(
    hospitalId: UUID,
    status: String?,
  ): List<AiProdRollbackDto> {
    val st = optStatus(status, ROLLBACK_STATUSES, "AIPROD_ROLLBACK_STATUS_INVALID")
    return rollbackEventRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { AiProdRollbackDto.from(it) }
  }

  @Transactional
  fun createRollback(
    hospitalId: UUID,
    req: AiProdRollbackRequest,
  ): AiProdRollbackDto {
    val modelCode = text(req.modelCode, 80) ?: throw IllegalArgumentException("AIPROD_MODEL_CODE_REQUIRED")
    val saved =
      rollbackEventRepository.save(
        AiProdRollbackEvent(
          hospitalId = hospitalId,
          modelCode = modelCode,
          reason = text(req.reason),
          status = "ROLLED_BACK",
          occurredAt = Instant.now(),
        ),
      )
    publishRollback(saved)
    return AiProdRollbackDto.from(saved)
  }

  @Transactional
  fun updateRollbackStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiProdStatusRequest,
  ): AiProdRollbackDto {
    val status = norm(req.status, ROLLBACK_STATUSES, "AIPROD_ROLLBACK_STATUS_INVALID")
    val rollback =
      rollbackEventRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIPROD_ROLLBACK_NOT_FOUND")
    val wasRolledBack = rollback.status == "ROLLED_BACK"
    rollback.status = status
    val saved = rollbackEventRepository.save(rollback)
    if (status == "ROLLED_BACK" && !wasRolledBack) publishRollback(saved)
    return AiProdRollbackDto.from(saved)
  }

  private fun publishRollback(saved: AiProdRollbackEvent) {
    publish(
      "aiprod.rollback_completed",
      "rollback_event",
      saved.id,
      saved.hospitalId,
      mapOf(
        "rollbackEventId" to saved.id,
        "modelCode" to saved.modelCode,
        "reason" to saved.reason,
        "status" to saved.status,
        "occurredAt" to saved.occurredAt,
      ),
    )
  }

  // --- Summary --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val asr = asrSessionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val rag = ragQueryRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val datasets = evalDatasetRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val evalResults = evalResultRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val drift = driftMetricRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val shadow = shadowRunRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val feedback = feedbackRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val prompts = promptTemplateRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val deployments = deploymentTargetRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val agents = agentSandboxRunRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val rollbacks = rollbackEventRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "asrSessions" to asr.size,
      "transcribedAsr" to asr.count { it.status == "TRANSCRIBED" },
      "ragQueries" to rag.size,
      "escalatedRag" to rag.count { it.status == "ESCALATED" },
      "activeDatasets" to datasets.count { it.status == "ACTIVE" },
      "failingEvals" to evalResults.count { it.status == "FAIL" },
      "criticalDrift" to drift.count { it.status == "CRITICAL" },
      "runningShadow" to shadow.count { it.status == "RUNNING" },
      "recordedFeedback" to feedback.size,
      "activePrompts" to prompts.count { it.status == "ACTIVE" },
      "activeDeployments" to deployments.count { it.status == "ACTIVE" },
      "runningAgents" to agents.count { it.status == "RUNNING" || it.status == "QUEUED" },
      "rollbacks" to rollbacks.size,
    )
  }
}
