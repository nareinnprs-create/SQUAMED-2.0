package com.squamed.core.opsrunner.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.opsrunner.service.OpsRunnerService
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
@RequestMapping("/api/v1/ops-runner")
class OpsRunnerController(
  private val service: OpsRunnerService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/targets")
  @RequiresPermission("opsrunner:read:runner")
  @Transactional(readOnly = true)
  fun targets(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "targetType", required = false) targetType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OpsRunnerTargetDto>> = ApiResponse.ok(service.targets(tenantResolver.pinOrDefault(principal, null), status, targetType))

  @PostMapping("/targets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("opsrunner:write:runner")
  @Transactional
  fun createTarget(
    @RequestBody req: OpsRunnerTargetRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpsRunnerTargetDto> = ApiResponse.ok(service.createTarget(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/targets/{id}/status")
  @RequiresPermission("opsrunner:write:runner")
  @Transactional
  fun updateTargetStatus(
    @PathVariable id: UUID,
    @RequestBody req: OpsRunnerStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpsRunnerTargetDto> = ApiResponse.ok(service.updateTargetStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/jobs")
  @RequiresPermission("opsrunner:read:runner")
  @Transactional(readOnly = true)
  fun jobs(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "jobType", required = false) jobType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OpsRunnerJobDto>> = ApiResponse.ok(service.jobs(tenantResolver.pinOrDefault(principal, null), status, jobType))

  @PostMapping("/jobs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("opsrunner:execute:job")
  @Transactional
  fun createJob(
    @RequestBody req: OpsRunnerJobRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpsRunnerJobDto> = ApiResponse.ok(service.createJob(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/jobs/{id}/status")
  @RequiresPermission("opsrunner:execute:job")
  @Transactional
  fun updateJobStatus(
    @PathVariable id: UUID,
    @RequestBody req: OpsRunnerStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpsRunnerJobDto> = ApiResponse.ok(service.updateJobStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/steps")
  @RequiresPermission("opsrunner:read:runner")
  @Transactional(readOnly = true)
  fun steps(
    @RequestParam(name = "jobId", required = false) jobId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OpsRunnerStepDto>> = ApiResponse.ok(service.steps(tenantResolver.pinOrDefault(principal, null), jobId, status))

  @PostMapping("/steps")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("opsrunner:write:runner")
  @Transactional
  fun createStep(
    @RequestBody req: OpsRunnerStepRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpsRunnerStepDto> = ApiResponse.ok(service.createStep(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/steps/{id}/status")
  @RequiresPermission("opsrunner:write:runner")
  @Transactional
  fun updateStepStatus(
    @PathVariable id: UUID,
    @RequestBody req: OpsRunnerStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpsRunnerStepDto> = ApiResponse.ok(service.updateStepStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/callbacks")
  @RequiresPermission("opsrunner:read:runner")
  @Transactional(readOnly = true)
  fun callbacks(
    @RequestParam(name = "jobId", required = false) jobId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OpsRunnerCallbackDto>> = ApiResponse.ok(service.callbacks(tenantResolver.pinOrDefault(principal, null), jobId, status))

  @PostMapping("/callbacks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("opsrunner:write:runner")
  @Transactional
  fun createCallback(
    @RequestBody req: OpsRunnerCallbackRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpsRunnerCallbackDto> = ApiResponse.ok(service.createCallback(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/schedules")
  @RequiresPermission("opsrunner:read:runner")
  @Transactional(readOnly = true)
  fun schedules(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OpsRunnerScheduleDto>> = ApiResponse.ok(service.schedules(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/schedules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("opsrunner:write:runner")
  @Transactional
  fun createSchedule(
    @RequestBody req: OpsRunnerScheduleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpsRunnerScheduleDto> = ApiResponse.ok(service.createSchedule(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/schedules/{id}/status")
  @RequiresPermission("opsrunner:write:runner")
  @Transactional
  fun updateScheduleStatus(
    @PathVariable id: UUID,
    @RequestBody req: OpsRunnerStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpsRunnerScheduleDto> = ApiResponse.ok(service.updateScheduleStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/evidence")
  @RequiresPermission("opsrunner:read:runner")
  @Transactional(readOnly = true)
  fun evidence(
    @RequestParam(name = "jobId", required = false) jobId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OpsRunnerEvidenceDto>> = ApiResponse.ok(service.evidence(tenantResolver.pinOrDefault(principal, null), jobId, status))

  @PostMapping("/evidence")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("opsrunner:write:runner")
  @Transactional
  fun createEvidence(
    @RequestBody req: OpsRunnerEvidenceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpsRunnerEvidenceDto> = ApiResponse.ok(service.createEvidence(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("opsrunner:read:runner")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
