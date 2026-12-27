package com.squamed.core.workflowengine.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.workflowengine.service.WorkflowEngineService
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
@RequestMapping("/api/v1/workflow-engine")
class WorkflowEngineController(
  private val service: WorkflowEngineService,
  private val tenantResolver: TenantResolver,
) {
  // --- Machines -------------------------------------------------------------
  @GetMapping("/machines")
  @RequiresPermission("workflowengine:read:workflow")
  @Transactional(readOnly = true)
  fun machines(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorkflowEngineMachineDto>> = ApiResponse.ok(service.machines(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/machines")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("workflowengine:manage:machine")
  @Transactional
  fun createMachine(
    @RequestBody req: WorkflowEngineMachineRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkflowEngineMachineDto> = ApiResponse.ok(service.createMachine(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/machines/{id}/status")
  @RequiresPermission("workflowengine:manage:machine")
  @Transactional
  fun updateMachineStatus(
    @PathVariable id: UUID,
    @RequestBody req: WorkflowEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkflowEngineMachineDto> = ApiResponse.ok(service.updateMachineStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- States ---------------------------------------------------------------
  @GetMapping("/states")
  @RequiresPermission("workflowengine:read:workflow")
  @Transactional(readOnly = true)
  fun states(
    @RequestParam(name = "machineId", required = false) machineId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorkflowEngineStateDto>> = ApiResponse.ok(service.states(tenantResolver.pinOrDefault(principal, null), machineId, status))

  @PostMapping("/states")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("workflowengine:manage:machine")
  @Transactional
  fun createState(
    @RequestBody req: WorkflowEngineStateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkflowEngineStateDto> = ApiResponse.ok(service.createState(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/states/{id}/status")
  @RequiresPermission("workflowengine:manage:machine")
  @Transactional
  fun updateStateStatus(
    @PathVariable id: UUID,
    @RequestBody req: WorkflowEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkflowEngineStateDto> = ApiResponse.ok(service.updateStateStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Transitions ----------------------------------------------------------
  @GetMapping("/transitions")
  @RequiresPermission("workflowengine:read:workflow")
  @Transactional(readOnly = true)
  fun transitions(
    @RequestParam(name = "machineId", required = false) machineId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorkflowEngineTransitionDto>> = ApiResponse.ok(service.transitions(tenantResolver.pinOrDefault(principal, null), machineId, status))

  @PostMapping("/transitions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("workflowengine:manage:machine")
  @Transactional
  fun createTransition(
    @RequestBody req: WorkflowEngineTransitionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkflowEngineTransitionDto> = ApiResponse.ok(service.createTransition(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/transitions/{id}/status")
  @RequiresPermission("workflowengine:manage:machine")
  @Transactional
  fun updateTransitionStatus(
    @PathVariable id: UUID,
    @RequestBody req: WorkflowEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkflowEngineTransitionDto> = ApiResponse.ok(service.updateTransitionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Transition logs ------------------------------------------------------
  @GetMapping("/transition-logs")
  @RequiresPermission("workflowengine:read:workflow")
  @Transactional(readOnly = true)
  fun transitionLogs(
    @RequestParam(name = "machineCode", required = false) machineCode: String?,
    @RequestParam(name = "entityRef", required = false) entityRef: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorkflowEngineTransitionLogDto>> =
    ApiResponse.ok(service.transitionLogs(tenantResolver.pinOrDefault(principal, null), machineCode, entityRef, status))

  @PostMapping("/transition-logs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("workflowengine:write:workflow")
  @Transactional
  fun createTransitionLog(
    @RequestBody req: WorkflowEngineTransitionLogRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkflowEngineTransitionLogDto> = ApiResponse.ok(service.createTransitionLog(tenantResolver.pinOrDefault(principal, null), req))

  // --- Evaluate -------------------------------------------------------------
  @PostMapping("/evaluate")
  @RequiresPermission("workflowengine:write:workflow")
  @Transactional
  fun evaluate(
    @RequestBody req: WorkflowEngineEvaluateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkflowEngineTransitionLogDto> = ApiResponse.ok(service.evaluate(tenantResolver.pinOrDefault(principal, null), req))

  // --- SLA timers -----------------------------------------------------------
  @GetMapping("/sla-timers")
  @RequiresPermission("workflowengine:read:workflow")
  @Transactional(readOnly = true)
  fun slaTimers(
    @RequestParam(name = "machineCode", required = false) machineCode: String?,
    @RequestParam(name = "entityRef", required = false) entityRef: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorkflowEngineSlaTimerDto>> =
    ApiResponse.ok(service.slaTimers(tenantResolver.pinOrDefault(principal, null), machineCode, entityRef, status))

  @PostMapping("/sla-timers")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("workflowengine:write:workflow")
  @Transactional
  fun createSlaTimer(
    @RequestBody req: WorkflowEngineSlaTimerRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkflowEngineSlaTimerDto> = ApiResponse.ok(service.createSlaTimer(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/sla-timers/{id}/status")
  @RequiresPermission("workflowengine:write:workflow")
  @Transactional
  fun updateSlaTimerStatus(
    @PathVariable id: UUID,
    @RequestBody req: WorkflowEngineSlaTimerStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkflowEngineSlaTimerDto> = ApiResponse.ok(service.updateSlaTimerStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Escalations ----------------------------------------------------------
  @GetMapping("/escalations")
  @RequiresPermission("workflowengine:read:workflow")
  @Transactional(readOnly = true)
  fun escalations(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "timerId", required = false) timerId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorkflowEngineEscalationDto>> = ApiResponse.ok(service.escalations(tenantResolver.pinOrDefault(principal, null), status, timerId))

  @PostMapping("/escalations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("workflowengine:write:workflow")
  @Transactional
  fun createEscalation(
    @RequestBody req: WorkflowEngineEscalationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkflowEngineEscalationDto> = ApiResponse.ok(service.createEscalation(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/escalations/{id}/status")
  @RequiresPermission("workflowengine:write:workflow")
  @Transactional
  fun updateEscalationStatus(
    @PathVariable id: UUID,
    @RequestBody req: WorkflowEngineEscalationStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkflowEngineEscalationDto> = ApiResponse.ok(service.updateEscalationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary --------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("workflowengine:read:workflow")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
