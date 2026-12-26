package com.squamed.core.aiflow.api

import com.squamed.core.aiflow.service.AiFlowService
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/ai-flow")
class AiFlowController(
  private val service: AiFlowService,
  private val tenantResolver: TenantResolver,
) {
  // --- Deployment profiles -------------------------------------------------
  @GetMapping("/deployment-profiles")
  @RequiresPermission("aiflow:read:workflow")
  @Transactional(readOnly = true)
  fun deploymentProfiles(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiFlowDeploymentProfileDto>> = ApiResponse.ok(service.deploymentProfiles(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/deployment-profiles")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiflow:manage:deployment")
  @Transactional
  fun createDeploymentProfile(
    @RequestBody req: AiFlowDeploymentProfileRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiFlowDeploymentProfileDto> = ApiResponse.ok(service.createDeploymentProfile(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/deployment-profiles/{id}/status")
  @RequiresPermission("aiflow:manage:deployment")
  @Transactional
  fun updateDeploymentProfileStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiFlowStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiFlowDeploymentProfileDto> = ApiResponse.ok(service.updateDeploymentProfileStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- PHI redaction rules -------------------------------------------------
  @GetMapping("/redaction-rules")
  @RequiresPermission("aiflow:read:workflow")
  @Transactional(readOnly = true)
  fun redactionRules(
    @RequestParam(name = "entityType", required = false) entityType: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiFlowRedactionRuleDto>> = ApiResponse.ok(service.redactionRules(tenantResolver.pinOrDefault(principal, null), entityType, status))

  @PostMapping("/redaction-rules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiflow:manage:deployment")
  @Transactional
  fun createRedactionRule(
    @RequestBody req: AiFlowRedactionRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiFlowRedactionRuleDto> = ApiResponse.ok(service.createRedactionRule(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/redaction-rules/{id}/status")
  @RequiresPermission("aiflow:manage:deployment")
  @Transactional
  fun updateRedactionRuleStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiFlowStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiFlowRedactionRuleDto> = ApiResponse.ok(service.updateRedactionRuleStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Consent routing rules ----------------------------------------------
  @GetMapping("/consent-routing")
  @RequiresPermission("aiflow:read:workflow")
  @Transactional(readOnly = true)
  fun consentRoutingRules(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiFlowConsentRoutingRuleDto>> = ApiResponse.ok(service.consentRoutingRules(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/consent-routing")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiflow:manage:deployment")
  @Transactional
  fun createConsentRoutingRule(
    @RequestBody req: AiFlowConsentRoutingRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiFlowConsentRoutingRuleDto> = ApiResponse.ok(service.createConsentRoutingRule(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/consent-routing/{id}/status")
  @RequiresPermission("aiflow:manage:deployment")
  @Transactional
  fun updateConsentRoutingRuleStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiFlowStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiFlowConsentRoutingRuleDto> = ApiResponse.ok(service.updateConsentRoutingRuleStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Validation runs -----------------------------------------------------
  @GetMapping("/validation-runs")
  @RequiresPermission("aiflow:read:workflow")
  @Transactional(readOnly = true)
  fun validationRuns(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "modelCode", required = false) modelCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiFlowValidationRunDto>> = ApiResponse.ok(service.validationRuns(tenantResolver.pinOrDefault(principal, null), status, modelCode))

  @PostMapping("/validation-runs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiflow:manage:deployment")
  @Transactional
  fun createValidationRun(
    @RequestBody req: AiFlowValidationRunRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiFlowValidationRunDto> = ApiResponse.ok(service.createValidationRun(tenantResolver.pinOrDefault(principal, null), req))

  // --- Agentic workflows ---------------------------------------------------
  @GetMapping("/workflows")
  @RequiresPermission("aiflow:read:workflow")
  @Transactional(readOnly = true)
  fun workflows(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiFlowWorkflowDto>> = ApiResponse.ok(service.workflows(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/workflows")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiflow:write:workflow")
  @Transactional
  fun createWorkflow(
    @RequestBody req: AiFlowWorkflowRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiFlowWorkflowDto> = ApiResponse.ok(service.createWorkflow(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/workflows/{id}/status")
  @RequiresPermission("aiflow:write:workflow")
  @Transactional
  fun updateWorkflowStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiFlowStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiFlowWorkflowDto> = ApiResponse.ok(service.updateWorkflowStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Workflow runs -------------------------------------------------------
  @GetMapping("/workflow-runs")
  @RequiresPermission("aiflow:read:workflow")
  @Transactional(readOnly = true)
  fun workflowRuns(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "workflowId", required = false) workflowId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiFlowWorkflowRunDto>> = ApiResponse.ok(service.workflowRuns(tenantResolver.pinOrDefault(principal, null), status, workflowId))

  @PostMapping("/workflow-runs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiflow:write:workflow")
  @Transactional
  fun createWorkflowRun(
    @RequestBody req: AiFlowWorkflowRunRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiFlowWorkflowRunDto> = ApiResponse.ok(service.createWorkflowRun(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/workflow-runs/{id}/status")
  @RequiresPermission("aiflow:write:workflow")
  @Transactional
  fun updateWorkflowRunStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiFlowWorkflowRunStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiFlowWorkflowRunDto> = ApiResponse.ok(service.updateWorkflowRunStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Workflow steps ------------------------------------------------------
  @GetMapping("/workflow-steps")
  @RequiresPermission("aiflow:read:workflow")
  @Transactional(readOnly = true)
  fun workflowSteps(
    @RequestParam(name = "workflowRunId", required = false) workflowRunId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiFlowWorkflowStepDto>> = ApiResponse.ok(service.workflowSteps(tenantResolver.pinOrDefault(principal, null), workflowRunId, status))

  @PostMapping("/workflow-steps")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiflow:write:workflow")
  @Transactional
  fun createWorkflowStep(
    @RequestBody req: AiFlowWorkflowStepRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiFlowWorkflowStepDto> = ApiResponse.ok(service.createWorkflowStep(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/workflow-steps/{id}/status")
  @RequiresPermission("aiflow:write:workflow")
  @Transactional
  fun updateWorkflowStepStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiFlowWorkflowStepStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiFlowWorkflowStepDto> = ApiResponse.ok(service.updateWorkflowStepStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Rollback checkpoints ------------------------------------------------
  @GetMapping("/rollback-checkpoints")
  @RequiresPermission("aiflow:read:workflow")
  @Transactional(readOnly = true)
  fun rollbackCheckpoints(
    @RequestParam(name = "workflowRunId", required = false) workflowRunId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiFlowRollbackCheckpointDto>> =
    ApiResponse.ok(service.rollbackCheckpoints(tenantResolver.pinOrDefault(principal, null), workflowRunId, status))

  @PostMapping("/rollback-checkpoints")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiflow:write:workflow")
  @Transactional
  fun createRollbackCheckpoint(
    @RequestBody req: AiFlowRollbackCheckpointRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiFlowRollbackCheckpointDto> = ApiResponse.ok(service.createRollbackCheckpoint(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/rollback-checkpoints/{id}/status")
  @RequiresPermission("aiflow:write:workflow")
  @Transactional
  fun updateRollbackCheckpointStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiFlowStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiFlowRollbackCheckpointDto> = ApiResponse.ok(service.updateRollbackCheckpointStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Approval gates ------------------------------------------------------
  @GetMapping("/approval-gates")
  @RequiresPermission("aiflow:read:workflow")
  @Transactional(readOnly = true)
  fun approvalGates(
    @RequestParam(name = "workflowId", required = false) workflowId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiFlowApprovalGateDto>> = ApiResponse.ok(service.approvalGates(tenantResolver.pinOrDefault(principal, null), workflowId, status))

  @PostMapping("/approval-gates")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiflow:write:workflow")
  @Transactional
  fun createApprovalGate(
    @RequestBody req: AiFlowApprovalGateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiFlowApprovalGateDto> = ApiResponse.ok(service.createApprovalGate(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/approval-gates/{id}/status")
  @RequiresPermission("aiflow:write:workflow")
  @Transactional
  fun updateApprovalGateStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiFlowStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiFlowApprovalGateDto> = ApiResponse.ok(service.updateApprovalGateStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("aiflow:read:workflow")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
