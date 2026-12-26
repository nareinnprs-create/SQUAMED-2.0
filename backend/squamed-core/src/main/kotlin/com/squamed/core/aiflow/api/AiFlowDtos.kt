package com.squamed.core.aiflow.api

import com.squamed.core.aiflow.domain.AiFlowAgenticWorkflow
import com.squamed.core.aiflow.domain.AiFlowApprovalGate
import com.squamed.core.aiflow.domain.AiFlowConsentRoutingRule
import com.squamed.core.aiflow.domain.AiFlowDeploymentProfile
import com.squamed.core.aiflow.domain.AiFlowPhiRedactionRule
import com.squamed.core.aiflow.domain.AiFlowRollbackCheckpoint
import com.squamed.core.aiflow.domain.AiFlowValidationRun
import com.squamed.core.aiflow.domain.AiFlowWorkflowRun
import com.squamed.core.aiflow.domain.AiFlowWorkflowStep
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class AiFlowStatusRequest(
  val status: String? = null,
)

data class AiFlowDeploymentProfileDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val profileName: String,
  val deploymentMode: String,
  val region: String?,
  val modelEndpoint: String?,
  val status: String,
  val activatedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AiFlowDeploymentProfile) =
      AiFlowDeploymentProfileDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        profileName = entity.profileName,
        deploymentMode = entity.deploymentMode,
        region = entity.region,
        modelEndpoint = entity.modelEndpoint,
        status = entity.status,
        activatedAt = entity.activatedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AiFlowDeploymentProfileRequest(
  val profileName: String? = null,
  val deploymentMode: String? = null,
  val region: String? = null,
  val modelEndpoint: String? = null,
)

data class AiFlowRedactionRuleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val entityType: String,
  val action: String,
  val active: Boolean,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AiFlowPhiRedactionRule) =
      AiFlowRedactionRuleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        entityType = entity.entityType,
        action = entity.action,
        active = entity.active,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AiFlowRedactionRuleRequest(
  val entityType: String? = null,
  val action: String? = null,
  val active: Boolean? = null,
)

data class AiFlowConsentRoutingRuleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val purpose: String,
  val consentRequired: Boolean,
  val routingScope: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AiFlowConsentRoutingRule) =
      AiFlowConsentRoutingRuleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        purpose = entity.purpose,
        consentRequired = entity.consentRequired,
        routingScope = entity.routingScope,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AiFlowConsentRoutingRuleRequest(
  val purpose: String? = null,
  val consentRequired: Boolean? = null,
  val routingScope: String? = null,
)

data class AiFlowValidationRunDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val modelCode: String,
  val datasetRef: String?,
  val metric: String,
  val score: BigDecimal,
  val threshold: BigDecimal,
  val status: String,
  val ranAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AiFlowValidationRun) =
      AiFlowValidationRunDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        modelCode = entity.modelCode,
        datasetRef = entity.datasetRef,
        metric = entity.metric,
        score = entity.score,
        threshold = entity.threshold,
        status = entity.status,
        ranAt = entity.ranAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AiFlowValidationRunRequest(
  val modelCode: String? = null,
  val datasetRef: String? = null,
  val metric: String? = null,
  val score: BigDecimal? = null,
  val threshold: BigDecimal? = null,
  val status: String? = null,
  val ranAt: Instant? = null,
)

data class AiFlowWorkflowDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val workflowCode: String,
  val name: String,
  val triggerType: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AiFlowAgenticWorkflow) =
      AiFlowWorkflowDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        workflowCode = entity.workflowCode,
        name = entity.name,
        triggerType = entity.triggerType,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AiFlowWorkflowRequest(
  val workflowCode: String? = null,
  val name: String? = null,
  val triggerType: String? = null,
)

data class AiFlowWorkflowRunDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val workflowId: UUID?,
  val status: String,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val outcome: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AiFlowWorkflowRun) =
      AiFlowWorkflowRunDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        workflowId = entity.workflowId,
        status = entity.status,
        startedAt = entity.startedAt,
        completedAt = entity.completedAt,
        outcome = entity.outcome,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AiFlowWorkflowRunRequest(
  val workflowId: UUID? = null,
  val outcome: String? = null,
)

data class AiFlowWorkflowRunStatusRequest(
  val status: String? = null,
  val outcome: String? = null,
)

data class AiFlowWorkflowStepDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val workflowRunId: UUID?,
  val stepOrder: Int,
  val stepName: String,
  val status: String,
  val requiresApproval: Boolean,
  val output: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AiFlowWorkflowStep) =
      AiFlowWorkflowStepDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        workflowRunId = entity.workflowRunId,
        stepOrder = entity.stepOrder,
        stepName = entity.stepName,
        status = entity.status,
        requiresApproval = entity.requiresApproval,
        output = entity.output,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AiFlowWorkflowStepRequest(
  val workflowRunId: UUID? = null,
  val stepOrder: Int? = null,
  val stepName: String? = null,
  val requiresApproval: Boolean? = null,
  val status: String? = null,
  val output: String? = null,
)

data class AiFlowWorkflowStepStatusRequest(
  val status: String? = null,
  val output: String? = null,
)

data class AiFlowRollbackCheckpointDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val workflowRunId: UUID?,
  val checkpointRef: String,
  val status: String,
  val rolledBackAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AiFlowRollbackCheckpoint) =
      AiFlowRollbackCheckpointDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        workflowRunId = entity.workflowRunId,
        checkpointRef = entity.checkpointRef,
        status = entity.status,
        rolledBackAt = entity.rolledBackAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AiFlowRollbackCheckpointRequest(
  val workflowRunId: UUID? = null,
  val checkpointRef: String? = null,
)

data class AiFlowApprovalGateDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val workflowId: UUID?,
  val gateName: String,
  val approverRole: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AiFlowApprovalGate) =
      AiFlowApprovalGateDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        workflowId = entity.workflowId,
        gateName = entity.gateName,
        approverRole = entity.approverRole,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AiFlowApprovalGateRequest(
  val workflowId: UUID? = null,
  val gateName: String? = null,
  val approverRole: String? = null,
)
