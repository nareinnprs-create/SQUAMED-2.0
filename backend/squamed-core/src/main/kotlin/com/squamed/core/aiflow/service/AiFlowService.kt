package com.squamed.core.aiflow.service

import com.squamed.core.aiflow.api.AiFlowApprovalGateDto
import com.squamed.core.aiflow.api.AiFlowApprovalGateRequest
import com.squamed.core.aiflow.api.AiFlowConsentRoutingRuleDto
import com.squamed.core.aiflow.api.AiFlowConsentRoutingRuleRequest
import com.squamed.core.aiflow.api.AiFlowDeploymentProfileDto
import com.squamed.core.aiflow.api.AiFlowDeploymentProfileRequest
import com.squamed.core.aiflow.api.AiFlowRedactionRuleDto
import com.squamed.core.aiflow.api.AiFlowRedactionRuleRequest
import com.squamed.core.aiflow.api.AiFlowRollbackCheckpointDto
import com.squamed.core.aiflow.api.AiFlowRollbackCheckpointRequest
import com.squamed.core.aiflow.api.AiFlowStatusRequest
import com.squamed.core.aiflow.api.AiFlowValidationRunDto
import com.squamed.core.aiflow.api.AiFlowValidationRunRequest
import com.squamed.core.aiflow.api.AiFlowWorkflowDto
import com.squamed.core.aiflow.api.AiFlowWorkflowRequest
import com.squamed.core.aiflow.api.AiFlowWorkflowRunDto
import com.squamed.core.aiflow.api.AiFlowWorkflowRunRequest
import com.squamed.core.aiflow.api.AiFlowWorkflowRunStatusRequest
import com.squamed.core.aiflow.api.AiFlowWorkflowStepDto
import com.squamed.core.aiflow.api.AiFlowWorkflowStepRequest
import com.squamed.core.aiflow.api.AiFlowWorkflowStepStatusRequest
import com.squamed.core.aiflow.domain.AiFlowAgenticWorkflow
import com.squamed.core.aiflow.domain.AiFlowApprovalGate
import com.squamed.core.aiflow.domain.AiFlowConsentRoutingRule
import com.squamed.core.aiflow.domain.AiFlowDeploymentProfile
import com.squamed.core.aiflow.domain.AiFlowPhiRedactionRule
import com.squamed.core.aiflow.domain.AiFlowRollbackCheckpoint
import com.squamed.core.aiflow.domain.AiFlowValidationRun
import com.squamed.core.aiflow.domain.AiFlowWorkflowRun
import com.squamed.core.aiflow.domain.AiFlowWorkflowStep
import com.squamed.core.aiflow.repository.AiFlowAgenticWorkflowRepository
import com.squamed.core.aiflow.repository.AiFlowApprovalGateRepository
import com.squamed.core.aiflow.repository.AiFlowConsentRoutingRuleRepository
import com.squamed.core.aiflow.repository.AiFlowDeploymentProfileRepository
import com.squamed.core.aiflow.repository.AiFlowPhiRedactionRuleRepository
import com.squamed.core.aiflow.repository.AiFlowRollbackCheckpointRepository
import com.squamed.core.aiflow.repository.AiFlowValidationRunRepository
import com.squamed.core.aiflow.repository.AiFlowWorkflowRunRepository
import com.squamed.core.aiflow.repository.AiFlowWorkflowStepRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class AiFlowService(
  private val deploymentProfileRepository: AiFlowDeploymentProfileRepository,
  private val redactionRuleRepository: AiFlowPhiRedactionRuleRepository,
  private val consentRoutingRuleRepository: AiFlowConsentRoutingRuleRepository,
  private val validationRunRepository: AiFlowValidationRunRepository,
  private val workflowRepository: AiFlowAgenticWorkflowRepository,
  private val workflowRunRepository: AiFlowWorkflowRunRepository,
  private val workflowStepRepository: AiFlowWorkflowStepRepository,
  private val rollbackCheckpointRepository: AiFlowRollbackCheckpointRepository,
  private val approvalGateRepository: AiFlowApprovalGateRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val DEPLOYMENT_MODES = setOf("ON_PREM", "EDGE", "INDIAN_CLOUD", "CLOUD")
    val DEPLOYMENT_STATUSES = setOf("DRAFT", "ACTIVE", "INACTIVE")
    val REDACTION_ENTITY_TYPES = setOf("NAME", "PHONE", "ABHA", "AADHAAR", "ADDRESS")
    val REDACTION_ACTIONS = setOf("MASK", "REDACT", "BLOCK")
    val ACTIVE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val VALIDATION_STATUSES = setOf("PASS", "FAIL", "WARN")
    val WORKFLOW_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    val RUN_STATUSES = setOf("QUEUED", "RUNNING", "COMPLETED", "FAILED", "ROLLED_BACK")
    val STEP_STATUSES = setOf("PENDING", "APPROVED", "REJECTED", "COMPLETED", "FAILED")
    val CHECKPOINT_STATUSES = setOf("CREATED", "ROLLED_BACK")
  }

  private fun normalize(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  private fun trimmed(
    value: String?,
    max: Int,
  ): String? = value?.trim()?.take(max)?.ifEmpty { null }

  // --- Deployment profiles -------------------------------------------------
  @Transactional(readOnly = true)
  fun deploymentProfiles(
    hospitalId: UUID,
    status: String?,
  ): List<AiFlowDeploymentProfileDto> {
    val st = normalize(status)
    if (st != null) require(st in DEPLOYMENT_STATUSES) { "AIFLOW_DEPLOYMENT_STATUS_INVALID" }
    return deploymentProfileRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { AiFlowDeploymentProfileDto.from(it) }
  }

  @Transactional
  fun createDeploymentProfile(
    hospitalId: UUID,
    req: AiFlowDeploymentProfileRequest,
  ): AiFlowDeploymentProfileDto {
    val profileName = req.profileName?.trim().orEmpty()
    require(profileName.isNotEmpty() && profileName.length <= 200) { "AIFLOW_PROFILE_NAME_INVALID" }
    val mode = normalize(req.deploymentMode)
    require(mode != null && mode in DEPLOYMENT_MODES) { "AIFLOW_DEPLOYMENT_MODE_INVALID" }
    val saved =
      deploymentProfileRepository.save(
        AiFlowDeploymentProfile(
          hospitalId = hospitalId,
          profileName = profileName,
          deploymentMode = mode!!,
          region = trimmed(req.region, 120),
          modelEndpoint = trimmed(req.modelEndpoint, 300),
          status = "DRAFT",
        ),
      )
    return AiFlowDeploymentProfileDto.from(saved)
  }

  @Transactional
  fun updateDeploymentProfileStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiFlowStatusRequest,
  ): AiFlowDeploymentProfileDto {
    val status = normalize(req.status)
    require(status != null && status in DEPLOYMENT_STATUSES) { "AIFLOW_DEPLOYMENT_STATUS_INVALID" }
    val profile =
      deploymentProfileRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIFLOW_DEPLOYMENT_PROFILE_NOT_FOUND")
    val previous = profile.status
    profile.status = status!!
    if (status == "ACTIVE" && previous != "ACTIVE") profile.activatedAt = Instant.now()
    val saved = deploymentProfileRepository.save(profile)
    if (status == "ACTIVE" && previous != "ACTIVE") {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "aiflow.deployment_activated",
          occurredAt = Instant.now(),
          source = "aiflow",
          entityType = "deployment_profile",
          entityId = saved.id,
          hospitalId = saved.hospitalId,
          payload =
            mapOf(
              "profileId" to saved.id,
              "profileName" to saved.profileName,
              "deploymentMode" to saved.deploymentMode,
              "region" to saved.region,
              "status" to saved.status,
              "location" to "AI_FLOW",
            ),
        ),
      )
    }
    return AiFlowDeploymentProfileDto.from(saved)
  }

  // --- PHI redaction rules -------------------------------------------------
  @Transactional(readOnly = true)
  fun redactionRules(
    hospitalId: UUID,
    entityType: String?,
    status: String?,
  ): List<AiFlowRedactionRuleDto> {
    val entity = normalize(entityType)
    if (entity != null) require(entity in REDACTION_ENTITY_TYPES) { "AIFLOW_REDACTION_ENTITY_INVALID" }
    val st = normalize(status)
    if (st != null) require(st in ACTIVE_STATUSES) { "AIFLOW_REDACTION_STATUS_INVALID" }
    return redactionRuleRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { entity == null || it.entityType == entity }
      .filter { st == null || (st == "ACTIVE") == it.active }
      .map { AiFlowRedactionRuleDto.from(it) }
  }

  @Transactional
  fun createRedactionRule(
    hospitalId: UUID,
    req: AiFlowRedactionRuleRequest,
  ): AiFlowRedactionRuleDto {
    val entityType = normalize(req.entityType)
    require(entityType != null && entityType in REDACTION_ENTITY_TYPES) { "AIFLOW_REDACTION_ENTITY_INVALID" }
    val action = normalize(req.action)
    require(action != null && action in REDACTION_ACTIONS) { "AIFLOW_REDACTION_ACTION_INVALID" }
    val saved =
      redactionRuleRepository.save(
        AiFlowPhiRedactionRule(
          hospitalId = hospitalId,
          entityType = entityType!!,
          action = action!!,
          active = req.active ?: true,
        ),
      )
    return AiFlowRedactionRuleDto.from(saved)
  }

  @Transactional
  fun updateRedactionRuleStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiFlowStatusRequest,
  ): AiFlowRedactionRuleDto {
    val status = normalize(req.status)
    require(status != null && status in ACTIVE_STATUSES) { "AIFLOW_REDACTION_STATUS_INVALID" }
    val rule =
      redactionRuleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIFLOW_REDACTION_RULE_NOT_FOUND")
    rule.active = status == "ACTIVE"
    return AiFlowRedactionRuleDto.from(redactionRuleRepository.save(rule))
  }

  // --- Consent routing rules ----------------------------------------------
  @Transactional(readOnly = true)
  fun consentRoutingRules(
    hospitalId: UUID,
    status: String?,
  ): List<AiFlowConsentRoutingRuleDto> {
    val st = normalize(status)
    if (st != null) require(st in ACTIVE_STATUSES) { "AIFLOW_CONSENT_STATUS_INVALID" }
    return consentRoutingRuleRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { AiFlowConsentRoutingRuleDto.from(it) }
  }

  @Transactional
  fun createConsentRoutingRule(
    hospitalId: UUID,
    req: AiFlowConsentRoutingRuleRequest,
  ): AiFlowConsentRoutingRuleDto {
    val purpose = req.purpose?.trim().orEmpty()
    require(purpose.isNotEmpty() && purpose.length <= 160) { "AIFLOW_CONSENT_PURPOSE_INVALID" }
    val saved =
      consentRoutingRuleRepository.save(
        AiFlowConsentRoutingRule(
          hospitalId = hospitalId,
          purpose = purpose,
          consentRequired = req.consentRequired ?: true,
          routingScope = trimmed(req.routingScope, 160),
          status = "ACTIVE",
        ),
      )
    return AiFlowConsentRoutingRuleDto.from(saved)
  }

  @Transactional
  fun updateConsentRoutingRuleStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiFlowStatusRequest,
  ): AiFlowConsentRoutingRuleDto {
    val status = normalize(req.status)
    require(status != null && status in ACTIVE_STATUSES) { "AIFLOW_CONSENT_STATUS_INVALID" }
    val rule =
      consentRoutingRuleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIFLOW_CONSENT_ROUTING_NOT_FOUND")
    rule.status = status!!
    return AiFlowConsentRoutingRuleDto.from(consentRoutingRuleRepository.save(rule))
  }

  // --- Validation runs -----------------------------------------------------
  @Transactional(readOnly = true)
  fun validationRuns(
    hospitalId: UUID,
    status: String?,
    modelCode: String?,
  ): List<AiFlowValidationRunDto> {
    val st = normalize(status)
    if (st != null) require(st in VALIDATION_STATUSES) { "AIFLOW_VALIDATION_STATUS_INVALID" }
    val model = trimmed(modelCode, 80)?.uppercase()
    return validationRunRepository
      .findByHospitalIdOrderByRanAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { model == null || it.modelCode == model }
      .map { AiFlowValidationRunDto.from(it) }
  }

  @Transactional
  fun createValidationRun(
    hospitalId: UUID,
    req: AiFlowValidationRunRequest,
  ): AiFlowValidationRunDto {
    val modelCode = req.modelCode?.trim().orEmpty()
    require(modelCode.isNotEmpty() && modelCode.length <= 80) { "AIFLOW_VALIDATION_MODEL_INVALID" }
    val metric = req.metric?.trim().orEmpty()
    require(metric.isNotEmpty() && metric.length <= 80) { "AIFLOW_VALIDATION_METRIC_INVALID" }
    val score = req.score ?: throw IllegalArgumentException("AIFLOW_VALIDATION_SCORE_REQUIRED")
    val threshold = req.threshold ?: throw IllegalArgumentException("AIFLOW_VALIDATION_THRESHOLD_REQUIRED")
    require(score >= BigDecimal.ZERO && threshold >= BigDecimal.ZERO) { "AIFLOW_VALIDATION_VALUE_INVALID" }
    val requested = normalize(req.status)
    if (requested != null) require(requested in VALIDATION_STATUSES) { "AIFLOW_VALIDATION_STATUS_INVALID" }
    val status =
      when {
        requested == "FAIL" || score < threshold -> "FAIL"
        requested == "WARN" -> "WARN"
        else -> "PASS"
      }
    val saved =
      validationRunRepository.save(
        AiFlowValidationRun(
          hospitalId = hospitalId,
          modelCode = modelCode,
          datasetRef = trimmed(req.datasetRef, 200),
          metric = metric,
          score = score,
          threshold = threshold,
          status = status,
          ranAt = req.ranAt ?: Instant.now(),
        ),
      )
    return AiFlowValidationRunDto.from(saved)
  }

  // --- Agentic workflows ---------------------------------------------------
  @Transactional(readOnly = true)
  fun workflows(
    hospitalId: UUID,
    status: String?,
  ): List<AiFlowWorkflowDto> {
    val st = normalize(status)
    if (st != null) require(st in WORKFLOW_STATUSES) { "AIFLOW_WORKFLOW_STATUS_INVALID" }
    return workflowRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { AiFlowWorkflowDto.from(it) }
  }

  @Transactional
  fun createWorkflow(
    hospitalId: UUID,
    req: AiFlowWorkflowRequest,
  ): AiFlowWorkflowDto {
    val code = req.workflowCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "AIFLOW_WORKFLOW_CODE_INVALID" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 200) { "AIFLOW_WORKFLOW_NAME_INVALID" }
    val saved =
      workflowRepository.save(
        AiFlowAgenticWorkflow(
          hospitalId = hospitalId,
          workflowCode = code,
          name = name,
          triggerType = trimmed(req.triggerType, 40)?.uppercase(),
          status = "DRAFT",
        ),
      )
    return AiFlowWorkflowDto.from(saved)
  }

  @Transactional
  fun updateWorkflowStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiFlowStatusRequest,
  ): AiFlowWorkflowDto {
    val status = normalize(req.status)
    require(status != null && status in WORKFLOW_STATUSES) { "AIFLOW_WORKFLOW_STATUS_INVALID" }
    val workflow =
      workflowRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIFLOW_WORKFLOW_NOT_FOUND")
    workflow.status = status!!
    return AiFlowWorkflowDto.from(workflowRepository.save(workflow))
  }

  // --- Workflow runs -------------------------------------------------------
  @Transactional(readOnly = true)
  fun workflowRuns(
    hospitalId: UUID,
    status: String?,
    workflowId: UUID?,
  ): List<AiFlowWorkflowRunDto> {
    val st = normalize(status)
    if (st != null) require(st in RUN_STATUSES) { "AIFLOW_RUN_STATUS_INVALID" }
    return workflowRunRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { workflowId == null || it.workflowId == workflowId }
      .map { AiFlowWorkflowRunDto.from(it) }
  }

  @Transactional
  fun createWorkflowRun(
    hospitalId: UUID,
    req: AiFlowWorkflowRunRequest,
  ): AiFlowWorkflowRunDto {
    req.workflowId?.let {
      workflowRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("AIFLOW_WORKFLOW_NOT_FOUND")
    }
    val saved =
      workflowRunRepository.save(
        AiFlowWorkflowRun(
          hospitalId = hospitalId,
          workflowId = req.workflowId,
          status = "QUEUED",
          outcome = trimmed(req.outcome, 4000),
        ),
      )
    return AiFlowWorkflowRunDto.from(saved)
  }

  @Transactional
  fun updateWorkflowRunStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiFlowWorkflowRunStatusRequest,
  ): AiFlowWorkflowRunDto {
    val status = normalize(req.status)
    require(status != null && status in RUN_STATUSES) { "AIFLOW_RUN_STATUS_INVALID" }
    val run =
      workflowRunRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIFLOW_WORKFLOW_RUN_NOT_FOUND")
    val runId = run.id ?: throw IllegalArgumentException("AIFLOW_WORKFLOW_RUN_NOT_FOUND")
    if (status == "COMPLETED") {
      val steps = workflowStepRepository.findByHospitalIdAndWorkflowRunIdOrderByStepOrderAsc(hospitalId, runId)
      if (steps.any { it.status == "PENDING" || it.status == "REJECTED" }) {
        throw IllegalArgumentException("AIFLOW_STEPS_INCOMPLETE")
      }
    }
    val previous = run.status
    run.status = status!!
    req.outcome?.let { run.outcome = trimmed(it, 4000) }
    val now = Instant.now()
    when (status) {
      "RUNNING" -> if (run.startedAt == null) run.startedAt = now
      "COMPLETED", "FAILED" -> run.completedAt = now
      "ROLLED_BACK" -> if (run.completedAt == null) run.completedAt = now
    }
    val saved = workflowRunRepository.save(run)
    if (status == "RUNNING" && previous != "RUNNING") publishWorkflowStarted(saved)
    if (status == "ROLLED_BACK" && previous != "ROLLED_BACK") publishWorkflowRolledBack(saved, null, null)
    return AiFlowWorkflowRunDto.from(saved)
  }

  // --- Workflow steps ------------------------------------------------------
  @Transactional(readOnly = true)
  fun workflowSteps(
    hospitalId: UUID,
    workflowRunId: UUID?,
    status: String?,
  ): List<AiFlowWorkflowStepDto> {
    val st = normalize(status)
    if (st != null) require(st in STEP_STATUSES) { "AIFLOW_STEP_STATUS_INVALID" }
    return workflowStepRepository
      .findByHospitalIdOrderByWorkflowRunIdAscStepOrderAsc(hospitalId)
      .filter { workflowRunId == null || it.workflowRunId == workflowRunId }
      .filter { st == null || it.status == st }
      .map { AiFlowWorkflowStepDto.from(it) }
  }

  @Transactional
  fun createWorkflowStep(
    hospitalId: UUID,
    req: AiFlowWorkflowStepRequest,
  ): AiFlowWorkflowStepDto {
    req.workflowRunId?.let {
      workflowRunRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("AIFLOW_WORKFLOW_RUN_NOT_FOUND")
    }
    val stepOrder = req.stepOrder ?: throw IllegalArgumentException("AIFLOW_STEP_ORDER_REQUIRED")
    require(stepOrder >= 0) { "AIFLOW_STEP_ORDER_INVALID" }
    val stepName = req.stepName?.trim().orEmpty()
    require(stepName.isNotEmpty() && stepName.length <= 200) { "AIFLOW_STEP_NAME_INVALID" }
    val status = normalize(req.status) ?: "PENDING"
    require(status in STEP_STATUSES) { "AIFLOW_STEP_STATUS_INVALID" }
    val saved =
      workflowStepRepository.save(
        AiFlowWorkflowStep(
          hospitalId = hospitalId,
          workflowRunId = req.workflowRunId,
          stepOrder = stepOrder,
          stepName = stepName,
          status = status,
          requiresApproval = req.requiresApproval ?: true,
          output = trimmed(req.output, 4000),
        ),
      )
    if (status == "APPROVED") publishStepApproved(saved)
    return AiFlowWorkflowStepDto.from(saved)
  }

  @Transactional
  fun updateWorkflowStepStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiFlowWorkflowStepStatusRequest,
  ): AiFlowWorkflowStepDto {
    val status = normalize(req.status)
    require(status != null && status in STEP_STATUSES) { "AIFLOW_STEP_STATUS_INVALID" }
    val step =
      workflowStepRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIFLOW_STEP_NOT_FOUND")
    val previous = step.status
    step.status = status!!
    req.output?.let { step.output = trimmed(it, 4000) }
    val saved = workflowStepRepository.save(step)
    if (status == "APPROVED" && previous != "APPROVED") publishStepApproved(saved)
    return AiFlowWorkflowStepDto.from(saved)
  }

  // --- Rollback checkpoints ------------------------------------------------
  @Transactional(readOnly = true)
  fun rollbackCheckpoints(
    hospitalId: UUID,
    workflowRunId: UUID?,
    status: String?,
  ): List<AiFlowRollbackCheckpointDto> {
    val st = normalize(status)
    if (st != null) require(st in CHECKPOINT_STATUSES) { "AIFLOW_CHECKPOINT_STATUS_INVALID" }
    return rollbackCheckpointRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { workflowRunId == null || it.workflowRunId == workflowRunId }
      .filter { st == null || it.status == st }
      .map { AiFlowRollbackCheckpointDto.from(it) }
  }

  @Transactional
  fun createRollbackCheckpoint(
    hospitalId: UUID,
    req: AiFlowRollbackCheckpointRequest,
  ): AiFlowRollbackCheckpointDto {
    req.workflowRunId?.let {
      workflowRunRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("AIFLOW_WORKFLOW_RUN_NOT_FOUND")
    }
    val ref = req.checkpointRef?.trim().orEmpty()
    require(ref.isNotEmpty() && ref.length <= 160) { "AIFLOW_CHECKPOINT_REF_INVALID" }
    val saved =
      rollbackCheckpointRepository.save(
        AiFlowRollbackCheckpoint(
          hospitalId = hospitalId,
          workflowRunId = req.workflowRunId,
          checkpointRef = ref,
          status = "CREATED",
        ),
      )
    return AiFlowRollbackCheckpointDto.from(saved)
  }

  @Transactional
  fun updateRollbackCheckpointStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiFlowStatusRequest,
  ): AiFlowRollbackCheckpointDto {
    val status = normalize(req.status)
    require(status != null && status in CHECKPOINT_STATUSES) { "AIFLOW_CHECKPOINT_STATUS_INVALID" }
    val checkpoint =
      rollbackCheckpointRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIFLOW_CHECKPOINT_NOT_FOUND")
    val previous = checkpoint.status
    checkpoint.status = status!!
    val saved: AiFlowRollbackCheckpoint
    if (status == "ROLLED_BACK" && previous != "ROLLED_BACK") {
      val now = Instant.now()
      checkpoint.rolledBackAt = now
      saved = rollbackCheckpointRepository.save(checkpoint)
      val runId = saved.workflowRunId
      if (runId != null) {
        workflowRunRepository.findByIdAndHospitalId(runId, hospitalId)?.let { run ->
          run.status = "ROLLED_BACK"
          if (run.completedAt == null) run.completedAt = now
          val savedRun = workflowRunRepository.save(run)
          publishWorkflowRolledBack(savedRun, saved.id, saved.checkpointRef)
        }
      }
    } else {
      saved = rollbackCheckpointRepository.save(checkpoint)
    }
    return AiFlowRollbackCheckpointDto.from(saved)
  }

  // --- Approval gates ------------------------------------------------------
  @Transactional(readOnly = true)
  fun approvalGates(
    hospitalId: UUID,
    workflowId: UUID?,
    status: String?,
  ): List<AiFlowApprovalGateDto> {
    val st = normalize(status)
    if (st != null) require(st in ACTIVE_STATUSES) { "AIFLOW_GATE_STATUS_INVALID" }
    return approvalGateRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { workflowId == null || it.workflowId == workflowId }
      .filter { st == null || it.status == st }
      .map { AiFlowApprovalGateDto.from(it) }
  }

  @Transactional
  fun createApprovalGate(
    hospitalId: UUID,
    req: AiFlowApprovalGateRequest,
  ): AiFlowApprovalGateDto {
    req.workflowId?.let {
      workflowRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("AIFLOW_WORKFLOW_NOT_FOUND")
    }
    val gateName = req.gateName?.trim().orEmpty()
    require(gateName.isNotEmpty() && gateName.length <= 160) { "AIFLOW_GATE_NAME_INVALID" }
    val approverRole = normalize(req.approverRole)
    require(approverRole != null && approverRole.length <= 80) { "AIFLOW_GATE_ROLE_INVALID" }
    val saved =
      approvalGateRepository.save(
        AiFlowApprovalGate(
          hospitalId = hospitalId,
          workflowId = req.workflowId,
          gateName = gateName,
          approverRole = approverRole!!,
          status = "ACTIVE",
        ),
      )
    return AiFlowApprovalGateDto.from(saved)
  }

  @Transactional
  fun updateApprovalGateStatus(
    id: UUID,
    hospitalId: UUID,
    req: AiFlowStatusRequest,
  ): AiFlowApprovalGateDto {
    val status = normalize(req.status)
    require(status != null && status in ACTIVE_STATUSES) { "AIFLOW_GATE_STATUS_INVALID" }
    val gate =
      approvalGateRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("AIFLOW_GATE_NOT_FOUND")
    gate.status = status!!
    return AiFlowApprovalGateDto.from(approvalGateRepository.save(gate))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val profiles = deploymentProfileRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val redactions = redactionRuleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val consents = consentRoutingRuleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val validations = validationRunRepository.findByHospitalIdOrderByRanAtDesc(hospitalId)
    val workflows = workflowRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val runs = workflowRunRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val steps = workflowStepRepository.findByHospitalIdOrderByWorkflowRunIdAscStepOrderAsc(hospitalId)
    val checkpoints = rollbackCheckpointRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val gates = approvalGateRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "deploymentProfiles" to profiles.size,
      "activeDeployments" to profiles.count { it.status == "ACTIVE" },
      "activeRedactionRules" to redactions.count { it.active },
      "activeConsentRules" to consents.count { it.status == "ACTIVE" },
      "validationPassed" to validations.count { it.status == "PASS" },
      "validationFailed" to validations.count { it.status == "FAIL" },
      "activeWorkflows" to workflows.count { it.status == "ACTIVE" },
      "openRuns" to runs.count { it.status == "QUEUED" || it.status == "RUNNING" },
      "rolledBackRuns" to runs.count { it.status == "ROLLED_BACK" },
      "pendingSteps" to steps.count { it.status == "PENDING" },
      "rollbackCheckpoints" to checkpoints.size,
      "activeGates" to gates.count { it.status == "ACTIVE" },
    )
  }

  // --- Events --------------------------------------------------------------
  private fun publishWorkflowStarted(run: AiFlowWorkflowRun) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "aiflow.workflow_started",
        occurredAt = Instant.now(),
        source = "aiflow",
        entityType = "workflow_run",
        entityId = run.id,
        hospitalId = run.hospitalId,
        payload =
          mapOf(
            "runId" to run.id,
            "workflowId" to run.workflowId,
            "status" to run.status,
            "startedAt" to run.startedAt,
            "location" to "AI_FLOW",
          ),
      ),
    )
  }

  private fun publishWorkflowRolledBack(
    run: AiFlowWorkflowRun,
    checkpointId: UUID?,
    checkpointRef: String?,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "aiflow.workflow_rolled_back",
        occurredAt = Instant.now(),
        source = "aiflow",
        entityType = "workflow_run",
        entityId = run.id,
        hospitalId = run.hospitalId,
        payload =
          mapOf(
            "runId" to run.id,
            "workflowId" to run.workflowId,
            "status" to run.status,
            "checkpointId" to checkpointId,
            "checkpointRef" to checkpointRef,
            "location" to "AI_FLOW",
          ),
      ),
    )
  }

  private fun publishStepApproved(step: AiFlowWorkflowStep) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "aiflow.step_approved",
        occurredAt = Instant.now(),
        source = "aiflow",
        entityType = "workflow_step",
        entityId = step.id,
        hospitalId = step.hospitalId,
        payload =
          mapOf(
            "stepId" to step.id,
            "workflowRunId" to step.workflowRunId,
            "stepOrder" to step.stepOrder,
            "stepName" to step.stepName,
            "status" to step.status,
            "location" to "AI_FLOW",
          ),
      ),
    )
  }
}
