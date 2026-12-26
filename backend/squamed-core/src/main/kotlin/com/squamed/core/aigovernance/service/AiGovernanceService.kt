package com.squamed.core.aigovernance.service

import com.squamed.core.aigovernance.api.AiGovernanceSummaryView
import com.squamed.core.aigovernance.api.BiasCheckCreateRequest
import com.squamed.core.aigovernance.api.BiasCheckStatusRequest
import com.squamed.core.aigovernance.api.BiasCheckView
import com.squamed.core.aigovernance.api.ConsentPolicyCreateRequest
import com.squamed.core.aigovernance.api.ConsentPolicyStatusRequest
import com.squamed.core.aigovernance.api.ConsentPolicyView
import com.squamed.core.aigovernance.api.CostCapCreateRequest
import com.squamed.core.aigovernance.api.CostCapStatusRequest
import com.squamed.core.aigovernance.api.CostCapView
import com.squamed.core.aigovernance.api.EvalCreateRequest
import com.squamed.core.aigovernance.api.EvalStatusRequest
import com.squamed.core.aigovernance.api.EvalView
import com.squamed.core.aigovernance.api.IncidentCreateRequest
import com.squamed.core.aigovernance.api.IncidentStatusRequest
import com.squamed.core.aigovernance.api.IncidentView
import com.squamed.core.aigovernance.api.KillSwitchCreateRequest
import com.squamed.core.aigovernance.api.KillSwitchStatusRequest
import com.squamed.core.aigovernance.api.KillSwitchView
import com.squamed.core.aigovernance.api.ModelCreateRequest
import com.squamed.core.aigovernance.api.ModelStatusRequest
import com.squamed.core.aigovernance.api.ModelView
import com.squamed.core.aigovernance.domain.GovBiasCheck
import com.squamed.core.aigovernance.domain.GovConsentPolicy
import com.squamed.core.aigovernance.domain.GovCostCap
import com.squamed.core.aigovernance.domain.GovIncident
import com.squamed.core.aigovernance.domain.GovKillSwitch
import com.squamed.core.aigovernance.domain.GovModel
import com.squamed.core.aigovernance.domain.GovModelEval
import com.squamed.core.aigovernance.repository.GovBiasCheckRepository
import com.squamed.core.aigovernance.repository.GovConsentPolicyRepository
import com.squamed.core.aigovernance.repository.GovCostCapRepository
import com.squamed.core.aigovernance.repository.GovIncidentRepository
import com.squamed.core.aigovernance.repository.GovKillSwitchRepository
import com.squamed.core.aigovernance.repository.GovModelEvalRepository
import com.squamed.core.aigovernance.repository.GovModelRepository
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

/**
 * AI Governance & Model Operations: deterministic registry and governance controls, no external LLM calls.
 */
@Service
class AiGovernanceOpsService(
  private val modelRepository: GovModelRepository,
  private val evalRepository: GovModelEvalRepository,
  private val biasCheckRepository: GovBiasCheckRepository,
  private val incidentRepository: GovIncidentRepository,
  private val consentPolicyRepository: GovConsentPolicyRepository,
  private val killSwitchRepository: GovKillSwitchRepository,
  private val costCapRepository: GovCostCapRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  // --- models ---------------------------------------------------------------

  @Transactional(readOnly = true)
  fun listModels(
    status: String?,
    modelType: String?,
    hospitalId: UUID?,
  ): List<ModelView> {
    val normalizedStatus = enumOrNull(status, MODEL_STATUSES, "AIGOV_MODEL_STATUS_INVALID")
    val normalizedType = enumOrNull(modelType, MODEL_TYPES, "AIGOV_MODEL_TYPE_INVALID")
    return modelRepository.search(hospitalId, normalizedStatus, normalizedType).map { ModelView.from(it) }
  }

  @Transactional
  fun createModel(
    dto: ModelCreateRequest,
    hospitalId: UUID,
    actorId: UUID,
  ): ModelView {
    val modelCode = required(dto.modelCode, "AIGOV_MODEL_CODE_REQUIRED").uppercase()
    val name = required(dto.name, "AIGOV_MODEL_NAME_REQUIRED")
    val provider = required(dto.provider, "AIGOV_PROVIDER_REQUIRED")
    val modelType = enumRequired(dto.modelType, MODEL_TYPES, "AIGOV_MODEL_TYPE_INVALID")
    val status = enumOrNull(dto.status, MODEL_STATUSES, "AIGOV_MODEL_STATUS_INVALID") ?: "SHADOW"
    val riskLevel = enumOrNull(dto.riskLevel, RISK_LEVELS, "AIGOV_RISK_LEVEL_INVALID") ?: "MEDIUM"
    val modelVersion = dto.version?.trim()?.ifEmpty { null } ?: "1.0.0"
    val approved = dto.approvedForClinical ?: false
    val now = Instant.now()
    val row =
      GovModel(
        hospitalId = hospitalId,
        modelCode = modelCode,
        name = name,
        provider = provider,
        modelType = modelType,
        modelVersion = modelVersion,
        status = status,
        dataRegion = dto.dataRegion?.trim()?.ifEmpty { null },
        riskLevel = riskLevel,
        approvedForClinical = approved,
        approvedBy = if (approved) dto.approvedBy ?: actorId else dto.approvedBy,
        approvedAt = if (approved) dto.approvedAt ?: now else dto.approvedAt,
        notes = dto.notes?.trim()?.ifEmpty { null },
      ).also {
        it.createdBy = actorId
        it.updatedBy = actorId
      }
    val saved = modelRepository.save(row)
    if (saved.status == "BLOCKED") publishModelBlocked(saved, actorId, now)
    return ModelView.from(saved)
  }

  @Transactional
  fun updateModelStatus(
    id: UUID,
    dto: ModelStatusRequest,
    hospitalId: UUID?,
    actorId: UUID,
  ): ModelView {
    val nextStatus = enumRequired(dto.status, MODEL_STATUSES, "AIGOV_MODEL_STATUS_INVALID")
    val row = findModel(id, hospitalId)
    val now = Instant.now()
    row.status = nextStatus
    dto.approvedForClinical?.let { approved ->
      row.approvedForClinical = approved
      if (approved) {
        row.approvedBy = dto.approvedBy ?: actorId
        row.approvedAt = now
      }
    }
    dto.approvedBy?.let { row.approvedBy = it }
    row.updatedBy = actorId
    val saved = modelRepository.save(row)
    if (nextStatus == "BLOCKED") publishModelBlocked(saved, actorId, now)
    return ModelView.from(saved)
  }

  // --- evaluations ----------------------------------------------------------

  @Transactional(readOnly = true)
  fun listEvaluations(
    modelId: UUID?,
    status: String?,
    hospitalId: UUID?,
  ): List<EvalView> {
    val normalizedStatus = enumOrNull(status, EVAL_STATUSES, "AIGOV_EVAL_STATUS_INVALID")
    return evalRepository.search(hospitalId, modelId, normalizedStatus).map { EvalView.from(it) }
  }

  @Transactional
  fun createEvaluation(
    dto: EvalCreateRequest,
    hospitalId: UUID,
    actorId: UUID,
  ): EvalView {
    val modelId = dto.modelId ?: throw IllegalArgumentException("AIGOV_MODEL_ID_REQUIRED")
    val model = findModel(modelId, hospitalId)
    val evalType = enumRequired(dto.evalType, EVAL_TYPES, "AIGOV_EVAL_TYPE_INVALID")
    val datasetReference = required(dto.datasetReference, "AIGOV_DATASET_REFERENCE_REQUIRED")
    val score = dto.score ?: throw IllegalArgumentException("AIGOV_SCORE_REQUIRED")
    val threshold = dto.threshold ?: throw IllegalArgumentException("AIGOV_THRESHOLD_REQUIRED")
    val status = enumOrNull(dto.status, EVAL_STATUSES, "AIGOV_EVAL_STATUS_INVALID") ?: "REVIEW"
    val row =
      GovModelEval(
        hospitalId = model.hospitalId,
        modelId = model.id!!,
        evalType = evalType,
        datasetReference = datasetReference,
        score = score,
        threshold = threshold,
        status = status,
        evaluatedAt = dto.evaluatedAt ?: Instant.now(),
        evaluatedBy = dto.evaluatedBy ?: actorId,
        notes = dto.notes?.trim()?.ifEmpty { null },
      ).also {
        it.createdBy = actorId
        it.updatedBy = actorId
      }
    return EvalView.from(evalRepository.save(row))
  }

  @Transactional
  fun updateEvaluationStatus(
    id: UUID,
    dto: EvalStatusRequest,
    hospitalId: UUID?,
    actorId: UUID,
  ): EvalView {
    val nextStatus = enumRequired(dto.status, EVAL_STATUSES, "AIGOV_EVAL_STATUS_INVALID")
    val row = evalRepository.findById(id).orElseThrow { IllegalArgumentException("AIGOV_EVAL_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    row.status = nextStatus
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    return EvalView.from(evalRepository.save(row))
  }

  // --- bias checks ----------------------------------------------------------

  @Transactional(readOnly = true)
  fun listBiasChecks(
    modelId: UUID?,
    status: String?,
    hospitalId: UUID?,
  ): List<BiasCheckView> {
    val normalizedStatus = enumOrNull(status, BIAS_STATUSES, "AIGOV_BIAS_STATUS_INVALID")
    return biasCheckRepository.search(hospitalId, modelId, normalizedStatus).map { BiasCheckView.from(it) }
  }

  @Transactional
  fun createBiasCheck(
    dto: BiasCheckCreateRequest,
    hospitalId: UUID,
    actorId: UUID,
  ): BiasCheckView {
    val modelId = dto.modelId ?: throw IllegalArgumentException("AIGOV_MODEL_ID_REQUIRED")
    val model = findModel(modelId, hospitalId)
    val attribute = enumRequired(dto.attribute, BIAS_ATTRIBUTES, "AIGOV_BIAS_ATTRIBUTE_INVALID")
    val groupName = required(dto.groupName, "AIGOV_GROUP_NAME_REQUIRED")
    val sampleSize = dto.sampleSize ?: 0
    if (sampleSize < 0) throw IllegalArgumentException("AIGOV_SAMPLE_SIZE_INVALID")
    val metricValue = dto.metricValue ?: throw IllegalArgumentException("AIGOV_METRIC_VALUE_REQUIRED")
    val disparityRatio = dto.disparityRatio ?: throw IllegalArgumentException("AIGOV_DISPARITY_RATIO_REQUIRED")
    val status = enumOrNull(dto.status, BIAS_STATUSES, "AIGOV_BIAS_STATUS_INVALID") ?: "ACCEPTABLE"
    val row =
      GovBiasCheck(
        hospitalId = model.hospitalId,
        modelId = model.id!!,
        attribute = attribute,
        groupName = groupName,
        sampleSize = sampleSize,
        metricValue = metricValue,
        disparityRatio = disparityRatio,
        status = status,
        checkedAt = dto.checkedAt ?: Instant.now(),
        notes = dto.notes?.trim()?.ifEmpty { null },
      ).also {
        it.createdBy = actorId
        it.updatedBy = actorId
      }
    return BiasCheckView.from(biasCheckRepository.save(row))
  }

  @Transactional
  fun updateBiasCheckStatus(
    id: UUID,
    dto: BiasCheckStatusRequest,
    hospitalId: UUID?,
    actorId: UUID,
  ): BiasCheckView {
    val nextStatus = enumRequired(dto.status, BIAS_STATUSES, "AIGOV_BIAS_STATUS_INVALID")
    val row = biasCheckRepository.findById(id).orElseThrow { IllegalArgumentException("AIGOV_BIAS_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    row.status = nextStatus
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    return BiasCheckView.from(biasCheckRepository.save(row))
  }

  // --- incidents ------------------------------------------------------------

  @Transactional(readOnly = true)
  fun listIncidents(
    status: String?,
    severity: String?,
    modelId: UUID?,
    hospitalId: UUID?,
  ): List<IncidentView> {
    val normalizedStatus = enumOrNull(status, INCIDENT_STATUSES, "AIGOV_INCIDENT_STATUS_INVALID")
    val normalizedSeverity = enumOrNull(severity, SEVERITIES, "AIGOV_SEVERITY_INVALID")
    return incidentRepository.search(hospitalId, normalizedStatus, normalizedSeverity, modelId).map { IncidentView.from(it) }
  }

  @Transactional
  fun createIncident(
    dto: IncidentCreateRequest,
    hospitalId: UUID,
    actorId: UUID,
  ): IncidentView {
    val title = required(dto.title, "AIGOV_INCIDENT_TITLE_REQUIRED")
    val incidentType = enumRequired(dto.incidentType, INCIDENT_TYPES, "AIGOV_INCIDENT_TYPE_INVALID")
    val severity = enumOrNull(dto.severity, SEVERITIES, "AIGOV_SEVERITY_INVALID") ?: "MEDIUM"
    val description = required(dto.description, "AIGOV_INCIDENT_DESCRIPTION_REQUIRED")
    val status = enumOrNull(dto.status, INCIDENT_STATUSES, "AIGOV_INCIDENT_STATUS_INVALID") ?: "OPEN"
    val model = dto.modelId?.let { findModel(it, hospitalId) }
    val now = Instant.now()
    val row =
      GovIncident(
        hospitalId = hospitalId,
        modelId = model?.id,
        title = title,
        incidentType = incidentType,
        severity = severity,
        description = description,
        status = status,
        reportedBy = dto.reportedBy ?: actorId,
        reportedAt = dto.reportedAt ?: now,
        resolvedAt = if (status == "CLOSED" || status == "MITIGATED") now else null,
        notes = dto.notes?.trim()?.ifEmpty { null },
      ).also {
        it.createdBy = actorId
        it.updatedBy = actorId
      }
    return IncidentView.from(incidentRepository.save(row))
  }

  @Transactional
  fun updateIncidentStatus(
    id: UUID,
    dto: IncidentStatusRequest,
    hospitalId: UUID?,
    actorId: UUID,
  ): IncidentView {
    val nextStatus = enumRequired(dto.status, INCIDENT_STATUSES, "AIGOV_INCIDENT_STATUS_INVALID")
    val row = incidentRepository.findById(id).orElseThrow { IllegalArgumentException("AIGOV_INCIDENT_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    row.status = nextStatus
    dto.resolvedAt?.let { row.resolvedAt = it }
    if (dto.resolvedAt == null && (nextStatus == "CLOSED" || nextStatus == "MITIGATED") && row.resolvedAt == null) {
      row.resolvedAt = Instant.now()
    }
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    return IncidentView.from(incidentRepository.save(row))
  }

  // --- consent policies -----------------------------------------------------

  @Transactional(readOnly = true)
  fun listConsentPolicies(
    status: String?,
    hospitalId: UUID?,
  ): List<ConsentPolicyView> {
    val normalizedStatus = enumOrNull(status, CONSENT_STATUSES, "AIGOV_CONSENT_STATUS_INVALID")
    return consentPolicyRepository.search(hospitalId, normalizedStatus).map { ConsentPolicyView.from(it) }
  }

  @Transactional
  fun createConsentPolicy(
    dto: ConsentPolicyCreateRequest,
    hospitalId: UUID,
    actorId: UUID,
  ): ConsentPolicyView {
    val policyName = required(dto.policyName, "AIGOV_POLICY_NAME_REQUIRED")
    val purpose = required(dto.purpose, "AIGOV_PURPOSE_REQUIRED")
    val retentionDays = dto.retentionDays ?: 365
    if (retentionDays <= 0) throw IllegalArgumentException("AIGOV_RETENTION_DAYS_INVALID")
    val status = enumOrNull(dto.status, CONSENT_STATUSES, "AIGOV_CONSENT_STATUS_INVALID") ?: "DRAFT"
    val row =
      GovConsentPolicy(
        hospitalId = hospitalId,
        policyName = policyName,
        purpose = purpose,
        consentRequired = dto.consentRequired ?: true,
        phiRedactionRequired = dto.phiRedactionRequired ?: true,
        retentionDays = retentionDays,
        status = status,
        notes = dto.notes?.trim()?.ifEmpty { null },
      ).also {
        it.createdBy = actorId
        it.updatedBy = actorId
      }
    return ConsentPolicyView.from(consentPolicyRepository.save(row))
  }

  @Transactional
  fun updateConsentPolicyStatus(
    id: UUID,
    dto: ConsentPolicyStatusRequest,
    hospitalId: UUID?,
    actorId: UUID,
  ): ConsentPolicyView {
    val nextStatus = enumRequired(dto.status, CONSENT_STATUSES, "AIGOV_CONSENT_STATUS_INVALID")
    val row = consentPolicyRepository.findById(id).orElseThrow { IllegalArgumentException("AIGOV_CONSENT_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    row.status = nextStatus
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    return ConsentPolicyView.from(consentPolicyRepository.save(row))
  }

  // --- kill switches --------------------------------------------------------

  @Transactional(readOnly = true)
  fun listKillSwitches(
    active: Boolean?,
    scope: String?,
    hospitalId: UUID?,
  ): List<KillSwitchView> {
    val normalizedScope = enumOrNull(scope, KILL_SWITCH_SCOPES, "AIGOV_KILL_SWITCH_SCOPE_INVALID")
    return killSwitchRepository.search(hospitalId, active, normalizedScope).map { KillSwitchView.from(it) }
  }

  @Transactional
  fun createKillSwitch(
    dto: KillSwitchCreateRequest,
    hospitalId: UUID,
    actorId: UUID,
  ): KillSwitchView {
    val scope = enumRequired(dto.scope, KILL_SWITCH_SCOPES, "AIGOV_KILL_SWITCH_SCOPE_INVALID")
    val targetCode = required(dto.targetCode, "AIGOV_TARGET_CODE_REQUIRED").uppercase()
    val active = dto.active ?: true
    val now = Instant.now()
    val row =
      GovKillSwitch(
        hospitalId = hospitalId,
        scope = scope,
        targetCode = targetCode,
        active = active,
        reason = dto.reason?.trim()?.ifEmpty { null },
        activatedBy = if (active) actorId else null,
        activatedAt = if (active) now else null,
        notes = dto.notes?.trim()?.ifEmpty { null },
      ).also {
        it.createdBy = actorId
        it.updatedBy = actorId
      }
    val saved = killSwitchRepository.save(row)
    if (saved.active) publishKillSwitchActivated(saved, actorId, now)
    return KillSwitchView.from(saved)
  }

  @Transactional
  fun updateKillSwitchStatus(
    id: UUID,
    dto: KillSwitchStatusRequest,
    hospitalId: UUID?,
    actorId: UUID,
  ): KillSwitchView {
    val active = dto.active ?: throw IllegalArgumentException("AIGOV_KILL_SWITCH_ACTIVE_REQUIRED")
    val row = killSwitchRepository.findById(id).orElseThrow { IllegalArgumentException("AIGOV_KILL_SWITCH_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    val now = Instant.now()
    val wasActive = row.active
    row.active = active
    dto.reason?.let { row.reason = it.trim().ifEmpty { null } }
    if (active) {
      row.activatedBy = actorId
      row.activatedAt = now
      row.deactivatedAt = null
    } else {
      row.deactivatedAt = now
    }
    row.updatedBy = actorId
    val saved = killSwitchRepository.save(row)
    if (active && !wasActive) publishKillSwitchActivated(saved, actorId, now)
    return KillSwitchView.from(saved)
  }

  // --- cost caps ------------------------------------------------------------

  @Transactional(readOnly = true)
  fun listCostCaps(
    periodMonth: String?,
    status: String?,
    hospitalId: UUID?,
  ): List<CostCapView> {
    val normalizedMonth = periodMonth?.trim()?.ifEmpty { null }
    if (normalizedMonth != null && !MONTH_REGEX.matches(normalizedMonth)) {
      throw IllegalArgumentException("AIGOV_PERIOD_MONTH_INVALID")
    }
    val normalizedStatus = enumOrNull(status, COST_STATUSES, "AIGOV_COST_STATUS_INVALID")
    return costCapRepository.search(hospitalId, normalizedMonth, normalizedStatus).map { CostCapView.from(it) }
  }

  @Transactional
  fun createOrUpdateCostCap(
    dto: CostCapCreateRequest,
    hospitalId: UUID,
    actorId: UUID,
  ): CostCapView {
    val periodMonth = required(dto.periodMonth, "AIGOV_PERIOD_MONTH_REQUIRED")
    if (!MONTH_REGEX.matches(periodMonth)) throw IllegalArgumentException("AIGOV_PERIOD_MONTH_INVALID")
    val costCapInr = dto.costCapInr ?: throw IllegalArgumentException("AIGOV_COST_CAP_REQUIRED")
    if (costCapInr.signum() < 0) throw IllegalArgumentException("AIGOV_COST_CAP_INVALID")
    val spentInr = dto.spentInr ?: BigDecimal.ZERO
    if (spentInr.signum() < 0) throw IllegalArgumentException("AIGOV_SPENT_INVALID")
    val status =
      enumOrNull(dto.status, COST_STATUSES, "AIGOV_COST_STATUS_INVALID")
        ?: deriveCostStatus(spentInr, costCapInr)
    val existing = costCapRepository.findByHospitalIdAndPeriodMonth(hospitalId, periodMonth)
    val row =
      existing?.also {
        it.costCapInr = costCapInr
        it.spentInr = spentInr
        it.status = status
        dto.notes?.let { note -> it.notes = note.trim().ifEmpty { null } }
        it.updatedBy = actorId
      }
        ?: GovCostCap(
          hospitalId = hospitalId,
          periodMonth = periodMonth,
          costCapInr = costCapInr,
          spentInr = spentInr,
          status = status,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also {
          it.createdBy = actorId
          it.updatedBy = actorId
        }
    return CostCapView.from(costCapRepository.save(row))
  }

  @Transactional
  fun updateCostCapStatus(
    id: UUID,
    dto: CostCapStatusRequest,
    hospitalId: UUID?,
    actorId: UUID,
  ): CostCapView {
    val row = costCapRepository.findById(id).orElseThrow { IllegalArgumentException("AIGOV_COST_CAP_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    dto.spentInr?.let { spent ->
      if (spent.signum() < 0) throw IllegalArgumentException("AIGOV_SPENT_INVALID")
      row.spentInr = spent
      row.status = deriveCostStatus(spent, row.costCapInr)
    }
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    return CostCapView.from(costCapRepository.save(row))
  }

  // --- summary --------------------------------------------------------------

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID?): AiGovernanceSummaryView =
    AiGovernanceSummaryView(
      activeModels = modelRepository.search(hospitalId, "ACTIVE", null).size.toLong(),
      failedEvaluations = evalRepository.search(hospitalId, null, "FAIL").size.toLong(),
      openIncidents = incidentRepository.search(hospitalId, "OPEN", null, null).size.toLong(),
      activeKillSwitches = killSwitchRepository.search(hospitalId, true, null).size.toLong(),
      costCapExceeded = costCapRepository.search(hospitalId, null, "EXCEEDED").size.toLong(),
      activeConsentPolicies = consentPolicyRepository.search(hospitalId, "ACTIVE").size.toLong(),
    )

  // --- helpers --------------------------------------------------------------

  private fun findModel(
    id: UUID,
    hospitalId: UUID?,
  ): GovModel {
    val row = modelRepository.findById(id).orElseThrow { IllegalArgumentException("AIGOV_MODEL_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    return row
  }

  private fun publishModelBlocked(
    model: GovModel,
    actorId: UUID,
    now: Instant,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "aigovernance.model_blocked",
        occurredAt = now,
        source = "ai-governance-service",
        entityType = "ai_model",
        entityId = model.id,
        hospitalId = model.hospitalId,
        actorId = actorId,
        payload =
          mapOf(
            "modelId" to model.id?.toString(),
            "modelCode" to model.modelCode,
            "version" to model.modelVersion,
            "status" to model.status,
            "location" to "AI_GOVERNANCE",
          ),
      ),
    )
  }

  private fun publishKillSwitchActivated(
    killSwitch: GovKillSwitch,
    actorId: UUID,
    now: Instant,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "aigovernance.kill_switch_activated",
        occurredAt = now,
        source = "ai-governance-service",
        entityType = "ai_kill_switch",
        entityId = killSwitch.id,
        hospitalId = killSwitch.hospitalId,
        actorId = actorId,
        payload =
          mapOf(
            "killSwitchId" to killSwitch.id?.toString(),
            "scope" to killSwitch.scope,
            "targetCode" to killSwitch.targetCode,
            "reason" to killSwitch.reason,
            "location" to "AI_GOVERNANCE",
          ),
      ),
    )
  }

  private fun deriveCostStatus(
    spent: BigDecimal,
    cap: BigDecimal,
  ): String =
    when {
      spent > cap -> "EXCEEDED"
      cap.signum() > 0 && spent >= cap.multiply(BigDecimal("0.8")) -> "WARNING"
      else -> "OK"
    }

  private fun required(
    value: String?,
    code: String,
  ): String = value?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException(code)

  private fun enumOrNull(
    value: String?,
    allowed: Set<String>,
    code: String,
  ): String? {
    val normalized = value?.trim()?.uppercase()?.ifEmpty { null } ?: return null
    if (normalized !in allowed) throw IllegalArgumentException(code)
    return normalized
  }

  private fun enumRequired(
    value: String?,
    allowed: Set<String>,
    code: String,
  ): String = enumOrNull(value, allowed, code) ?: throw IllegalArgumentException(code)

  companion object {
    val MODEL_TYPES = setOf("LLM", "CLASSIFIER", "FORECAST", "RULES")
    val MODEL_STATUSES = setOf("ACTIVE", "SHADOW", "RETIRED", "BLOCKED")
    val RISK_LEVELS = setOf("LOW", "MEDIUM", "HIGH")
    val EVAL_TYPES = setOf("ACCURACY", "BIAS", "SAFETY", "LATENCY")
    val EVAL_STATUSES = setOf("PASS", "FAIL", "REVIEW")
    val BIAS_ATTRIBUTES = setOf("GENDER", "AGE", "REGION", "LANGUAGE", "CASTE")
    val BIAS_STATUSES = setOf("ACCEPTABLE", "REVIEW", "FAIL")
    val INCIDENT_TYPES = setOf("HALLUCINATION", "BIAS", "PRIVACY", "OUTAGE", "MISUSE", "OTHER")
    val SEVERITIES = setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")
    val INCIDENT_STATUSES = setOf("OPEN", "INVESTIGATING", "MITIGATED", "CLOSED")
    val CONSENT_STATUSES = setOf("ACTIVE", "DRAFT", "RETIRED")
    val KILL_SWITCH_SCOPES = setOf("GLOBAL", "MODEL", "TASK_TYPE")
    val COST_STATUSES = setOf("OK", "WARNING", "EXCEEDED")
    val MONTH_REGEX = Regex("^\\d{4}-(0[1-9]|1[0-2])$")
  }
}
