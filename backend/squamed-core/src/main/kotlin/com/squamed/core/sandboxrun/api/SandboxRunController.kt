package com.squamed.core.sandboxrun.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.sandboxrun.service.SandboxRunService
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
@RequestMapping("/api/v1/sandbox-runner")
class SandboxRunController(
  private val service: SandboxRunService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/endpoints")
  @RequiresPermission("sandboxrun:read:sandbox")
  @Transactional(readOnly = true)
  fun endpoints(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SandboxRunEndpointDto>> = ApiResponse.ok(service.endpoints(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/endpoints")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("sandboxrun:write:sandbox")
  @Transactional
  fun createEndpoint(
    @RequestBody req: SandboxRunEndpointRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SandboxRunEndpointDto> = ApiResponse.ok(service.createEndpoint(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/endpoints/{id}/status")
  @RequiresPermission("sandboxrun:write:sandbox")
  @Transactional
  fun updateEndpointStatus(
    @PathVariable id: UUID,
    @RequestBody req: SandboxRunStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SandboxRunEndpointDto> = ApiResponse.ok(service.updateEndpointStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/cases")
  @RequiresPermission("sandboxrun:read:sandbox")
  @Transactional(readOnly = true)
  fun cases(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "endpointId", required = false) endpointId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SandboxRunCaseDto>> = ApiResponse.ok(service.cases(tenantResolver.pinOrDefault(principal, null), status, endpointId))

  @PostMapping("/cases")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("sandboxrun:write:sandbox")
  @Transactional
  fun createCase(
    @RequestBody req: SandboxRunCaseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SandboxRunCaseDto> = ApiResponse.ok(service.createCase(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/cases/{id}/status")
  @RequiresPermission("sandboxrun:write:sandbox")
  @Transactional
  fun updateCaseStatus(
    @PathVariable id: UUID,
    @RequestBody req: SandboxRunStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SandboxRunCaseDto> = ApiResponse.ok(service.updateCaseStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/runs")
  @RequiresPermission("sandboxrun:read:sandbox")
  @Transactional(readOnly = true)
  fun runs(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "caseId", required = false) caseId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SandboxRunTestRunDto>> = ApiResponse.ok(service.runs(tenantResolver.pinOrDefault(principal, null), status, caseId))

  @PostMapping("/runs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("sandboxrun:execute:test")
  @Transactional
  fun createRun(
    @RequestBody req: SandboxRunTestRunRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SandboxRunTestRunDto> = ApiResponse.ok(service.createRun(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/runs/{id}/status")
  @RequiresPermission("sandboxrun:execute:test")
  @Transactional
  fun updateRunStatus(
    @PathVariable id: UUID,
    @RequestBody req: SandboxRunStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SandboxRunTestRunDto> = ApiResponse.ok(service.updateRunStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/evidence")
  @RequiresPermission("sandboxrun:read:sandbox")
  @Transactional(readOnly = true)
  fun evidence(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "runId", required = false) runId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SandboxRunEvidenceDto>> = ApiResponse.ok(service.evidence(tenantResolver.pinOrDefault(principal, null), status, runId))

  @PostMapping("/evidence")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("sandboxrun:write:sandbox")
  @Transactional
  fun createEvidence(
    @RequestBody req: SandboxRunEvidenceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SandboxRunEvidenceDto> = ApiResponse.ok(service.createEvidence(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/schedules")
  @RequiresPermission("sandboxrun:read:sandbox")
  @Transactional(readOnly = true)
  fun schedules(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SandboxRunScheduleDto>> = ApiResponse.ok(service.schedules(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/schedules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("sandboxrun:write:sandbox")
  @Transactional
  fun createSchedule(
    @RequestBody req: SandboxRunScheduleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SandboxRunScheduleDto> = ApiResponse.ok(service.createSchedule(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/schedules/{id}/status")
  @RequiresPermission("sandboxrun:write:sandbox")
  @Transactional
  fun updateScheduleStatus(
    @PathVariable id: UUID,
    @RequestBody req: SandboxRunStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SandboxRunScheduleDto> = ApiResponse.ok(service.updateScheduleStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/certificates")
  @RequiresPermission("sandboxrun:read:sandbox")
  @Transactional(readOnly = true)
  fun certificates(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "suiteCode", required = false) suiteCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SandboxRunCertificateDto>> = ApiResponse.ok(service.certificates(tenantResolver.pinOrDefault(principal, null), status, suiteCode))

  @PostMapping("/certificates")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("sandboxrun:write:sandbox")
  @Transactional
  fun createCertificate(
    @RequestBody req: SandboxRunCertificateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SandboxRunCertificateDto> = ApiResponse.ok(service.createCertificate(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/certificates/{id}/status")
  @RequiresPermission("sandboxrun:write:sandbox")
  @Transactional
  fun updateCertificateStatus(
    @PathVariable id: UUID,
    @RequestBody req: SandboxRunStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SandboxRunCertificateDto> = ApiResponse.ok(service.updateCertificateStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("sandboxrun:read:sandbox")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
