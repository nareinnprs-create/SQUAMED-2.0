package com.squamed.core.workforceplus.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.workforceplus.service.WorkforcePlusService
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
@RequestMapping("/api/v1/workforce-plus")
class WorkforcePlusController(
  private val service: WorkforcePlusService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/shift-swaps")
  @RequiresPermission("workforceplus:read:case")
  @Transactional(readOnly = true)
  fun shiftSwaps(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorkforcePlusShiftSwapDto>> = ApiResponse.ok(service.shiftSwaps(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/shift-swaps")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("workforceplus:write:case")
  @Transactional
  fun createShiftSwap(
    @RequestBody req: WorkforcePlusShiftSwapRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkforcePlusShiftSwapDto> = ApiResponse.ok(service.createShiftSwap(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/shift-swaps/{id}/status")
  @RequiresPermission("workforceplus:write:case")
  @Transactional
  fun updateShiftSwapStatus(
    @PathVariable id: UUID,
    @RequestBody req: WorkforcePlusShiftSwapStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkforcePlusShiftSwapDto> = ApiResponse.ok(service.updateShiftSwapStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/leave")
  @RequiresPermission("workforceplus:read:case")
  @Transactional(readOnly = true)
  fun leave(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorkforcePlusLeaveDto>> = ApiResponse.ok(service.leave(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/leave")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("workforceplus:write:case")
  @Transactional
  fun createLeave(
    @RequestBody req: WorkforcePlusLeaveRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkforcePlusLeaveDto> = ApiResponse.ok(service.createLeave(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/leave/{id}/status")
  @RequiresPermission("workforceplus:write:case")
  @Transactional
  fun updateLeaveStatus(
    @PathVariable id: UUID,
    @RequestBody req: WorkforcePlusLeaveStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkforcePlusLeaveDto> = ApiResponse.ok(service.updateLeaveStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/overtime")
  @RequiresPermission("workforceplus:read:case")
  @Transactional(readOnly = true)
  fun overtime(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorkforcePlusOvertimeDto>> = ApiResponse.ok(service.overtime(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/overtime")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("workforceplus:write:case")
  @Transactional
  fun createOvertime(
    @RequestBody req: WorkforcePlusOvertimeRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkforcePlusOvertimeDto> = ApiResponse.ok(service.createOvertime(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/overtime/{id}/status")
  @RequiresPermission("workforceplus:write:case")
  @Transactional
  fun updateOvertimeStatus(
    @PathVariable id: UUID,
    @RequestBody req: WorkforcePlusOvertimeStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkforcePlusOvertimeDto> = ApiResponse.ok(service.updateOvertimeStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/fatigue")
  @RequiresPermission("workforceplus:read:case")
  @Transactional(readOnly = true)
  fun fatigue(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorkforcePlusFatigueDto>> = ApiResponse.ok(service.fatigue(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/fatigue")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("workforceplus:write:case")
  @Transactional
  fun createFatigue(
    @RequestBody req: WorkforcePlusFatigueRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkforcePlusFatigueDto> = ApiResponse.ok(service.createFatigue(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/fatigue/{id}/status")
  @RequiresPermission("workforceplus:write:case")
  @Transactional
  fun updateFatigueStatus(
    @PathVariable id: UUID,
    @RequestBody req: WorkforcePlusFatigueStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkforcePlusFatigueDto> = ApiResponse.ok(service.updateFatigueStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/credential-alerts")
  @RequiresPermission("workforceplus:read:case")
  @Transactional(readOnly = true)
  fun credentialAlerts(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorkforcePlusCredentialAlertDto>> = ApiResponse.ok(service.credentialAlerts(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/credential-alerts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("workforceplus:write:case")
  @Transactional
  fun createCredentialAlert(
    @RequestBody req: WorkforcePlusCredentialAlertRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkforcePlusCredentialAlertDto> = ApiResponse.ok(service.createCredentialAlert(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/credential-alerts/{id}/status")
  @RequiresPermission("workforceplus:write:case")
  @Transactional
  fun updateCredentialAlertStatus(
    @PathVariable id: UUID,
    @RequestBody req: WorkforcePlusCredentialAlertStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkforcePlusCredentialAlertDto> = ApiResponse.ok(service.updateCredentialAlertStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/training-matrix")
  @RequiresPermission("workforceplus:read:case")
  @Transactional(readOnly = true)
  fun trainingMatrix(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorkforcePlusTrainingMatrixDto>> = ApiResponse.ok(service.trainingMatrix(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/training-matrix")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("workforceplus:manage:roster")
  @Transactional
  fun createTrainingMatrix(
    @RequestBody req: WorkforcePlusTrainingMatrixRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkforcePlusTrainingMatrixDto> = ApiResponse.ok(service.createTrainingMatrix(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/training-matrix/{id}/status")
  @RequiresPermission("workforceplus:manage:roster")
  @Transactional
  fun updateTrainingMatrixStatus(
    @PathVariable id: UUID,
    @RequestBody req: WorkforcePlusTrainingMatrixStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkforcePlusTrainingMatrixDto> = ApiResponse.ok(service.updateTrainingMatrixStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/training-compliance")
  @RequiresPermission("workforceplus:read:case")
  @Transactional(readOnly = true)
  fun trainingCompliance(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorkforcePlusTrainingComplianceDto>> = ApiResponse.ok(service.trainingCompliance(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/training-compliance")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("workforceplus:write:case")
  @Transactional
  fun createTrainingCompliance(
    @RequestBody req: WorkforcePlusTrainingComplianceRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkforcePlusTrainingComplianceDto> = ApiResponse.ok(service.createTrainingCompliance(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/training-compliance/{id}/status")
  @RequiresPermission("workforceplus:write:case")
  @Transactional
  fun updateTrainingComplianceStatus(
    @PathVariable id: UUID,
    @RequestBody req: WorkforcePlusTrainingComplianceStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkforcePlusTrainingComplianceDto> =
    ApiResponse.ok(service.updateTrainingComplianceStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/roster-forecast")
  @RequiresPermission("workforceplus:read:case")
  @Transactional(readOnly = true)
  fun rosterForecast(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorkforcePlusRosterForecastDto>> = ApiResponse.ok(service.rosterForecast(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/roster-forecast")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("workforceplus:manage:roster")
  @Transactional
  fun createRosterForecast(
    @RequestBody req: WorkforcePlusRosterForecastRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkforcePlusRosterForecastDto> = ApiResponse.ok(service.createRosterForecast(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/roster-forecast/{id}/status")
  @RequiresPermission("workforceplus:manage:roster")
  @Transactional
  fun updateRosterForecastStatus(
    @PathVariable id: UUID,
    @RequestBody req: WorkforcePlusRosterForecastStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorkforcePlusRosterForecastDto> = ApiResponse.ok(service.updateRosterForecastStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("workforceplus:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
