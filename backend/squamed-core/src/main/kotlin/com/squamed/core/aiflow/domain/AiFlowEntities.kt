package com.squamed.core.aiflow.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "deployment_profile", schema = "aiflow")
class AiFlowDeploymentProfile(
  hospitalId: UUID,
  @Column(name = "profile_name", nullable = false, length = 200)
  var profileName: String,
  @Column(name = "deployment_mode", nullable = false, length = 20)
  var deploymentMode: String,
  @Column(name = "region", length = 120)
  var region: String? = null,
  @Column(name = "model_endpoint", length = 300)
  var modelEndpoint: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "activated_at")
  var activatedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "phi_redaction_rule", schema = "aiflow")
class AiFlowPhiRedactionRule(
  hospitalId: UUID,
  @Column(name = "entity_type", nullable = false, length = 20)
  var entityType: String,
  @Column(name = "action", nullable = false, length = 20)
  var action: String,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "consent_routing_rule", schema = "aiflow")
class AiFlowConsentRoutingRule(
  hospitalId: UUID,
  @Column(name = "purpose", nullable = false, length = 160)
  var purpose: String,
  @Column(name = "consent_required", nullable = false)
  var consentRequired: Boolean = true,
  @Column(name = "routing_scope", length = 160)
  var routingScope: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "validation_run", schema = "aiflow")
class AiFlowValidationRun(
  hospitalId: UUID,
  @Column(name = "model_code", nullable = false, length = 80)
  var modelCode: String,
  @Column(name = "dataset_ref", length = 200)
  var datasetRef: String? = null,
  @Column(name = "metric", nullable = false, length = 80)
  var metric: String,
  @Column(name = "score", nullable = false, precision = 8, scale = 4)
  var score: BigDecimal,
  @Column(name = "threshold", nullable = false, precision = 8, scale = 4)
  var threshold: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PASS",
  @Column(name = "ran_at", nullable = false)
  var ranAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "agentic_workflow", schema = "aiflow")
class AiFlowAgenticWorkflow(
  hospitalId: UUID,
  @Column(name = "workflow_code", nullable = false, length = 80)
  var workflowCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "trigger_type", length = 40)
  var triggerType: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "workflow_run", schema = "aiflow")
class AiFlowWorkflowRun(
  hospitalId: UUID,
  @Column(name = "workflow_id")
  var workflowId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "started_at")
  var startedAt: Instant? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
  @Column(name = "outcome", columnDefinition = "text")
  var outcome: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "workflow_step", schema = "aiflow")
class AiFlowWorkflowStep(
  hospitalId: UUID,
  @Column(name = "workflow_run_id")
  var workflowRunId: UUID? = null,
  @Column(name = "step_order", nullable = false)
  var stepOrder: Int,
  @Column(name = "step_name", nullable = false, length = 200)
  var stepName: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "requires_approval", nullable = false)
  var requiresApproval: Boolean = true,
  @Column(name = "output", columnDefinition = "text")
  var output: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "rollback_checkpoint", schema = "aiflow")
class AiFlowRollbackCheckpoint(
  hospitalId: UUID,
  @Column(name = "workflow_run_id")
  var workflowRunId: UUID? = null,
  @Column(name = "checkpoint_ref", nullable = false, length = 160)
  var checkpointRef: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "CREATED",
  @Column(name = "rolled_back_at")
  var rolledBackAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "approval_gate", schema = "aiflow")
class AiFlowApprovalGate(
  hospitalId: UUID,
  @Column(name = "workflow_id")
  var workflowId: UUID? = null,
  @Column(name = "gate_name", nullable = false, length = 160)
  var gateName: String,
  @Column(name = "approver_role", nullable = false, length = 80)
  var approverRole: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)
