package com.squamed.core.journeyops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.journeyops.service.JourneyOpsService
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
@RequestMapping("/api/v1/journeys")
class JourneyOpsController(
  private val service: JourneyOpsService,
  private val tenantResolver: TenantResolver,
) {
  // --- Definitions ---------------------------------------------------------
  @GetMapping("/definitions")
  @RequiresPermission("journeyops:read:journey")
  @Transactional(readOnly = true)
  fun definitions(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "journeyType", required = false) journeyType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<JourneyOpsDefinitionDto>> = ApiResponse.ok(service.definitions(tenantResolver.pinOrDefault(principal, null), status, journeyType))

  @PostMapping("/definitions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("journeyops:manage:definition")
  @Transactional
  fun createDefinition(
    @RequestBody req: JourneyOpsDefinitionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<JourneyOpsDefinitionDto> = ApiResponse.ok(service.createDefinition(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/definitions/{id}/status")
  @RequiresPermission("journeyops:manage:definition")
  @Transactional
  fun updateDefinitionStatus(
    @PathVariable id: UUID,
    @RequestBody req: JourneyOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<JourneyOpsDefinitionDto> = ApiResponse.ok(service.updateDefinitionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Steps ---------------------------------------------------------------
  @GetMapping("/steps")
  @RequiresPermission("journeyops:read:journey")
  @Transactional(readOnly = true)
  fun steps(
    @RequestParam(name = "journeyId", required = false) journeyId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<JourneyOpsStepDto>> = ApiResponse.ok(service.steps(tenantResolver.pinOrDefault(principal, null), journeyId, status))

  @PostMapping("/steps")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("journeyops:manage:definition")
  @Transactional
  fun createStep(
    @RequestBody req: JourneyOpsStepRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<JourneyOpsStepDto> = ApiResponse.ok(service.createStep(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/steps/{id}/status")
  @RequiresPermission("journeyops:manage:definition")
  @Transactional
  fun updateStepStatus(
    @PathVariable id: UUID,
    @RequestBody req: JourneyOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<JourneyOpsStepDto> = ApiResponse.ok(service.updateStepStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Runs ----------------------------------------------------------------
  @GetMapping("/runs")
  @RequiresPermission("journeyops:read:journey")
  @Transactional(readOnly = true)
  fun runs(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "journeyId", required = false) journeyId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<JourneyOpsRunDto>> = ApiResponse.ok(service.runs(tenantResolver.pinOrDefault(principal, null), status, patientId, journeyId))

  @PostMapping("/runs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("journeyops:write:journey")
  @Transactional
  fun createRun(
    @RequestBody req: JourneyOpsRunRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<JourneyOpsRunDto> = ApiResponse.ok(service.createRun(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/runs/{id}/status")
  @RequiresPermission("journeyops:write:journey")
  @Transactional
  fun updateRunStatus(
    @PathVariable id: UUID,
    @RequestBody req: JourneyOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<JourneyOpsRunDto> = ApiResponse.ok(service.updateRunStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Run steps -----------------------------------------------------------
  @GetMapping("/run-steps")
  @RequiresPermission("journeyops:read:journey")
  @Transactional(readOnly = true)
  fun runSteps(
    @RequestParam(name = "runId", required = false) runId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<JourneyOpsRunStepDto>> = ApiResponse.ok(service.runSteps(tenantResolver.pinOrDefault(principal, null), runId, status))

  @PostMapping("/run-steps")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("journeyops:write:journey")
  @Transactional
  fun createRunStep(
    @RequestBody req: JourneyOpsRunStepRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<JourneyOpsRunStepDto> = ApiResponse.ok(service.createRunStep(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/run-steps/{id}/status")
  @RequiresPermission("journeyops:write:journey")
  @Transactional
  fun updateRunStepStatus(
    @PathVariable id: UUID,
    @RequestBody req: JourneyOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<JourneyOpsRunStepDto> = ApiResponse.ok(service.updateRunStepStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Events --------------------------------------------------------------
  @GetMapping("/events")
  @RequiresPermission("journeyops:read:journey")
  @Transactional(readOnly = true)
  fun events(
    @RequestParam(name = "runId", required = false) runId: UUID?,
    @RequestParam(name = "eventType", required = false) eventType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<JourneyOpsEventDto>> = ApiResponse.ok(service.events(tenantResolver.pinOrDefault(principal, null), runId, eventType))

  @PostMapping("/events")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("journeyops:write:journey")
  @Transactional
  fun createEvent(
    @RequestBody req: JourneyOpsEventRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<JourneyOpsEventDto> = ApiResponse.ok(service.createEvent(tenantResolver.pinOrDefault(principal, null), req))

  // --- Bottlenecks ---------------------------------------------------------
  @GetMapping("/bottlenecks")
  @RequiresPermission("journeyops:read:journey")
  @Transactional(readOnly = true)
  fun bottlenecks(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "journeyId", required = false) journeyId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<JourneyOpsBottleneckDto>> = ApiResponse.ok(service.bottlenecks(tenantResolver.pinOrDefault(principal, null), status, journeyId))

  @PostMapping("/bottlenecks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("journeyops:write:journey")
  @Transactional
  fun createBottleneck(
    @RequestBody req: JourneyOpsBottleneckRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<JourneyOpsBottleneckDto> = ApiResponse.ok(service.createBottleneck(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/bottlenecks/{id}/status")
  @RequiresPermission("journeyops:write:journey")
  @Transactional
  fun updateBottleneckStatus(
    @PathVariable id: UUID,
    @RequestBody req: JourneyOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<JourneyOpsBottleneckDto> = ApiResponse.ok(service.updateBottleneckStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("journeyops:read:journey")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
