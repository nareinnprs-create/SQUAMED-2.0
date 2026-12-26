package com.squamed.core.resilops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.resilops.service.ResilOpsService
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
@RequestMapping("/api/v1/resilience-ops")
class ResilOpsController(
  private val service: ResilOpsService,
  private val tenantResolver: TenantResolver,
) {
  // --- Backups -------------------------------------------------------------
  @GetMapping("/backups")
  @RequiresPermission("resilops:read:resilience")
  @Transactional(readOnly = true)
  fun backups(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "backupType", required = false) backupType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ResilOpsBackupDto>> = ApiResponse.ok(service.backups(tenantResolver.pinOrDefault(principal, null), status, backupType))

  @PostMapping("/backups")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("resilops:write:resilience")
  @Transactional
  fun createBackup(
    @RequestBody req: ResilOpsBackupRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsBackupDto> = ApiResponse.ok(service.createBackup(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/backups/{id}/status")
  @RequiresPermission("resilops:write:resilience")
  @Transactional
  fun updateBackupStatus(
    @PathVariable id: UUID,
    @RequestBody req: ResilOpsBackupStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsBackupDto> = ApiResponse.ok(service.updateBackupStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Restore tests -------------------------------------------------------
  @GetMapping("/restore-tests")
  @RequiresPermission("resilops:read:resilience")
  @Transactional(readOnly = true)
  fun restoreTests(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ResilOpsRestoreTestDto>> = ApiResponse.ok(service.restoreTests(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/restore-tests")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("resilops:write:resilience")
  @Transactional
  fun createRestoreTest(
    @RequestBody req: ResilOpsRestoreTestRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsRestoreTestDto> = ApiResponse.ok(service.createRestoreTest(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/restore-tests/{id}/status")
  @RequiresPermission("resilops:write:resilience")
  @Transactional
  fun updateRestoreStatus(
    @PathVariable id: UUID,
    @RequestBody req: ResilOpsRestoreStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsRestoreTestDto> = ApiResponse.ok(service.updateRestoreStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- DR plans ------------------------------------------------------------
  @GetMapping("/dr-plans")
  @RequiresPermission("resilops:read:resilience")
  @Transactional(readOnly = true)
  fun drPlans(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ResilOpsDrPlanDto>> = ApiResponse.ok(service.drPlans(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/dr-plans")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("resilops:manage:dr")
  @Transactional
  fun createDrPlan(
    @RequestBody req: ResilOpsDrPlanRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsDrPlanDto> = ApiResponse.ok(service.createDrPlan(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/dr-plans/{id}/status")
  @RequiresPermission("resilops:manage:dr")
  @Transactional
  fun updateDrPlanStatus(
    @PathVariable id: UUID,
    @RequestBody req: ResilOpsDrPlanStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsDrPlanDto> = ApiResponse.ok(service.updateDrPlanStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- DR drills -----------------------------------------------------------
  @GetMapping("/dr-drills")
  @RequiresPermission("resilops:read:resilience")
  @Transactional(readOnly = true)
  fun drDrills(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ResilOpsDrDrillDto>> = ApiResponse.ok(service.drDrills(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/dr-drills")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("resilops:manage:dr")
  @Transactional
  fun createDrDrill(
    @RequestBody req: ResilOpsDrDrillRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsDrDrillDto> = ApiResponse.ok(service.createDrDrill(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/dr-drills/{id}/status")
  @RequiresPermission("resilops:manage:dr")
  @Transactional
  fun updateDrDrillStatus(
    @PathVariable id: UUID,
    @RequestBody req: ResilOpsDrillStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsDrDrillDto> = ApiResponse.ok(service.updateDrDrillStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Chaos ---------------------------------------------------------------
  @GetMapping("/chaos")
  @RequiresPermission("resilops:read:resilience")
  @Transactional(readOnly = true)
  fun chaos(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ResilOpsChaosDto>> = ApiResponse.ok(service.chaosExperiments(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/chaos")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("resilops:write:resilience")
  @Transactional
  fun createChaos(
    @RequestBody req: ResilOpsChaosRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsChaosDto> = ApiResponse.ok(service.createChaos(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/chaos/{id}/status")
  @RequiresPermission("resilops:write:resilience")
  @Transactional
  fun updateChaosStatus(
    @PathVariable id: UUID,
    @RequestBody req: ResilOpsChaosStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsChaosDto> = ApiResponse.ok(service.updateChaosStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Load tests ----------------------------------------------------------
  @GetMapping("/load-tests")
  @RequiresPermission("resilops:read:resilience")
  @Transactional(readOnly = true)
  fun loadTests(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ResilOpsLoadTestDto>> = ApiResponse.ok(service.loadTests(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/load-tests")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("resilops:write:resilience")
  @Transactional
  fun createLoadTest(
    @RequestBody req: ResilOpsLoadTestRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsLoadTestDto> = ApiResponse.ok(service.createLoadTest(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/load-tests/{id}/status")
  @RequiresPermission("resilops:write:resilience")
  @Transactional
  fun updateLoadTestStatus(
    @PathVariable id: UUID,
    @RequestBody req: ResilOpsLoadTestStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsLoadTestDto> = ApiResponse.ok(service.updateLoadTestStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Tenant isolation tests ----------------------------------------------
  @GetMapping("/tenant-tests")
  @RequiresPermission("resilops:read:resilience")
  @Transactional(readOnly = true)
  fun tenantTests(
    @RequestParam(name = "result", required = false) result: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ResilOpsTenantTestDto>> = ApiResponse.ok(service.tenantTests(tenantResolver.pinOrDefault(principal, null), result))

  @PostMapping("/tenant-tests")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("resilops:write:resilience")
  @Transactional
  fun createTenantTest(
    @RequestBody req: ResilOpsTenantTestRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsTenantTestDto> = ApiResponse.ok(service.createTenantTest(tenantResolver.pinOrDefault(principal, null), req))

  // --- SLOs ----------------------------------------------------------------
  @GetMapping("/slos")
  @RequiresPermission("resilops:read:resilience")
  @Transactional(readOnly = true)
  fun slos(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ResilOpsSloDto>> = ApiResponse.ok(service.slos(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/slos")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("resilops:write:resilience")
  @Transactional
  fun createSlo(
    @RequestBody req: ResilOpsSloRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsSloDto> = ApiResponse.ok(service.createSlo(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/slos/{id}/status")
  @RequiresPermission("resilops:write:resilience")
  @Transactional
  fun updateSloStatus(
    @PathVariable id: UUID,
    @RequestBody req: ResilOpsSloStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsSloDto> = ApiResponse.ok(service.updateSloStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/slo-measurements")
  @RequiresPermission("resilops:read:resilience")
  @Transactional(readOnly = true)
  fun sloMeasurements(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "sloId", required = false) sloId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ResilOpsSloMeasurementDto>> = ApiResponse.ok(service.sloMeasurements(tenantResolver.pinOrDefault(principal, null), status, sloId))

  @PostMapping("/slo-measurements")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("resilops:write:resilience")
  @Transactional
  fun createSloMeasurement(
    @RequestBody req: ResilOpsSloMeasurementRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsSloMeasurementDto> = ApiResponse.ok(service.createSloMeasurement(tenantResolver.pinOrDefault(principal, null), req))

  // --- Runbooks ------------------------------------------------------------
  @GetMapping("/runbooks")
  @RequiresPermission("resilops:read:resilience")
  @Transactional(readOnly = true)
  fun runbooks(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ResilOpsRunbookDto>> = ApiResponse.ok(service.runbooks(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/runbooks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("resilops:manage:dr")
  @Transactional
  fun createRunbook(
    @RequestBody req: ResilOpsRunbookRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsRunbookDto> = ApiResponse.ok(service.createRunbook(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/runbooks/{id}/status")
  @RequiresPermission("resilops:manage:dr")
  @Transactional
  fun updateRunbookStatus(
    @PathVariable id: UUID,
    @RequestBody req: ResilOpsRunbookStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsRunbookDto> = ApiResponse.ok(service.updateRunbookStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Status page components ---------------------------------------------
  @GetMapping("/status-components")
  @RequiresPermission("resilops:read:resilience")
  @Transactional(readOnly = true)
  fun statusComponents(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ResilOpsStatusComponentDto>> = ApiResponse.ok(service.statusComponents(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/status-components")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("resilops:write:resilience")
  @Transactional
  fun createStatusComponent(
    @RequestBody req: ResilOpsStatusComponentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsStatusComponentDto> = ApiResponse.ok(service.createStatusComponent(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/status-components/{id}/status")
  @RequiresPermission("resilops:write:resilience")
  @Transactional
  fun updateStatusComponentStatus(
    @PathVariable id: UUID,
    @RequestBody req: ResilOpsStatusComponentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsStatusComponentDto> = ApiResponse.ok(service.updateStatusComponentStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Breach drills -------------------------------------------------------
  @GetMapping("/breach-drills")
  @RequiresPermission("resilops:read:resilience")
  @Transactional(readOnly = true)
  fun breachDrills(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ResilOpsBreachDrillDto>> = ApiResponse.ok(service.breachDrills(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/breach-drills")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("resilops:write:resilience")
  @Transactional
  fun createBreachDrill(
    @RequestBody req: ResilOpsBreachDrillRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsBreachDrillDto> = ApiResponse.ok(service.createBreachDrill(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/breach-drills/{id}/status")
  @RequiresPermission("resilops:write:resilience")
  @Transactional
  fun updateBreachDrillStatus(
    @PathVariable id: UUID,
    @RequestBody req: ResilOpsBreachDrillStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResilOpsBreachDrillDto> = ApiResponse.ok(service.updateBreachDrillStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("resilops:read:resilience")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
