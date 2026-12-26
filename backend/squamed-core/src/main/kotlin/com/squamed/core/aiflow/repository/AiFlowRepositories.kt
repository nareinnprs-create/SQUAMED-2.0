package com.squamed.core.aiflow.repository

import com.squamed.core.aiflow.domain.AiFlowAgenticWorkflow
import com.squamed.core.aiflow.domain.AiFlowApprovalGate
import com.squamed.core.aiflow.domain.AiFlowConsentRoutingRule
import com.squamed.core.aiflow.domain.AiFlowDeploymentProfile
import com.squamed.core.aiflow.domain.AiFlowPhiRedactionRule
import com.squamed.core.aiflow.domain.AiFlowRollbackCheckpoint
import com.squamed.core.aiflow.domain.AiFlowValidationRun
import com.squamed.core.aiflow.domain.AiFlowWorkflowRun
import com.squamed.core.aiflow.domain.AiFlowWorkflowStep
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface AiFlowDeploymentProfileRepository : JpaRepository<AiFlowDeploymentProfile, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiFlowDeploymentProfile>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiFlowDeploymentProfile?
}

interface AiFlowPhiRedactionRuleRepository : JpaRepository<AiFlowPhiRedactionRule, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiFlowPhiRedactionRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiFlowPhiRedactionRule?
}

interface AiFlowConsentRoutingRuleRepository : JpaRepository<AiFlowConsentRoutingRule, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiFlowConsentRoutingRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiFlowConsentRoutingRule?
}

interface AiFlowValidationRunRepository : JpaRepository<AiFlowValidationRun, UUID> {
  fun findByHospitalIdOrderByRanAtDesc(hospitalId: UUID): List<AiFlowValidationRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiFlowValidationRun?
}

interface AiFlowAgenticWorkflowRepository : JpaRepository<AiFlowAgenticWorkflow, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiFlowAgenticWorkflow>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiFlowAgenticWorkflow?
}

interface AiFlowWorkflowRunRepository : JpaRepository<AiFlowWorkflowRun, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiFlowWorkflowRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiFlowWorkflowRun?
}

interface AiFlowWorkflowStepRepository : JpaRepository<AiFlowWorkflowStep, UUID> {
  fun findByHospitalIdOrderByWorkflowRunIdAscStepOrderAsc(hospitalId: UUID): List<AiFlowWorkflowStep>

  fun findByHospitalIdAndWorkflowRunIdOrderByStepOrderAsc(
    hospitalId: UUID,
    workflowRunId: UUID,
  ): List<AiFlowWorkflowStep>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiFlowWorkflowStep?
}

interface AiFlowRollbackCheckpointRepository : JpaRepository<AiFlowRollbackCheckpoint, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiFlowRollbackCheckpoint>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiFlowRollbackCheckpoint?
}

interface AiFlowApprovalGateRepository : JpaRepository<AiFlowApprovalGate, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AiFlowApprovalGate>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AiFlowApprovalGate?
}
