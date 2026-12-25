package com.squamed.core.migrationops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.migrationops.service.MigrationOpsService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/migration-ops")
class MigrationOpsController(
  private val service: MigrationOpsService,
  private val tenantResolver: TenantResolver,
) {
  private fun scope(principal: SquamedPrincipal): UUID? = tenantResolver.pin(principal, null)

  // --- source mappings -------------------------------------------------------
  @GetMapping("/mappings")
  @RequiresPermission("migrationops:read:batch")
  @Transactional(readOnly = true)
  fun mappings(
    @RequestParam(name = "entityType", required = false) entityType: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MappingView>> = ApiResponse.ok(service.listMappings(scope(principal), entityType, status))

  @PostMapping("/mappings")
  @RequiresPermission("migrationops:write:batch")
  @Transactional
  fun createMapping(
    @RequestBody dto: MappingCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MappingView> = ApiResponse.ok(service.createMapping(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/mappings/{id}/status")
  @RequiresPermission("migrationops:write:batch")
  @Transactional
  fun updateMappingStatus(
    @PathVariable id: UUID,
    @RequestBody dto: MappingStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MappingView> = ApiResponse.ok(service.updateMappingStatus(scope(principal), id, dto, principal.userId))

  // --- migration batches -----------------------------------------------------
  @GetMapping("/batches")
  @RequiresPermission("migrationops:read:batch")
  @Transactional(readOnly = true)
  fun batches(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "entityType", required = false) entityType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BatchView>> = ApiResponse.ok(service.listBatches(scope(principal), status, entityType))

  @PostMapping("/batches")
  @RequiresPermission("migrationops:write:batch")
  @Transactional
  fun createBatch(
    @RequestBody dto: BatchCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BatchView> = ApiResponse.ok(service.createBatch(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/batches/{id}/status")
  @RequiresPermission("migrationops:write:batch")
  @Transactional
  fun updateBatchStatus(
    @PathVariable id: UUID,
    @RequestBody dto: BatchStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BatchView> = ApiResponse.ok(service.updateBatchStatus(scope(principal), id, dto, principal.userId))

  // --- row errors ------------------------------------------------------------
  @GetMapping("/errors")
  @RequiresPermission("migrationops:read:batch")
  @Transactional(readOnly = true)
  fun rowErrors(
    @RequestParam(name = "batchId", required = false) batchId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RowErrorView>> = ApiResponse.ok(service.listRowErrors(scope(principal), batchId, status))

  @PostMapping("/errors")
  @RequiresPermission("migrationops:write:batch")
  @Transactional
  fun createRowError(
    @RequestBody dto: RowErrorCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RowErrorView> = ApiResponse.ok(service.createRowError(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/errors/{id}/status")
  @RequiresPermission("migrationops:write:batch")
  @Transactional
  fun updateRowErrorStatus(
    @PathVariable id: UUID,
    @RequestBody dto: RowErrorStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RowErrorView> = ApiResponse.ok(service.updateRowErrorStatus(scope(principal), id, dto, principal.userId))

  // --- dual-run comparisons --------------------------------------------------
  @GetMapping("/dual-run")
  @RequiresPermission("migrationops:read:batch")
  @Transactional(readOnly = true)
  fun dualRuns(
    @RequestParam(name = "module", required = false) module: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DualRunView>> = ApiResponse.ok(service.listDualRuns(scope(principal), module, status))

  @PostMapping("/dual-run")
  @RequiresPermission("migrationops:write:batch")
  @Transactional
  fun createDualRun(
    @RequestBody dto: DualRunCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DualRunView> = ApiResponse.ok(service.createDualRun(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/dual-run/{id}/status")
  @RequiresPermission("migrationops:write:batch")
  @Transactional
  fun updateDualRunStatus(
    @PathVariable id: UUID,
    @RequestBody dto: DualRunStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DualRunView> = ApiResponse.ok(service.updateDualRunStatus(scope(principal), id, dto, principal.userId))

  // --- cutover checklist -----------------------------------------------------
  @GetMapping("/cutover")
  @RequiresPermission("migrationops:read:batch")
  @Transactional(readOnly = true)
  fun cutover(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "category", required = false) category: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CutoverView>> = ApiResponse.ok(service.listCutover(scope(principal), status, category))

  @PostMapping("/cutover")
  @RequiresPermission("migrationops:write:batch")
  @Transactional
  fun createCutover(
    @RequestBody dto: CutoverCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CutoverView> = ApiResponse.ok(service.createCutover(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/cutover/{id}/status")
  @RequiresPermission("migrationops:approve:cutover")
  @Transactional
  fun updateCutoverStatus(
    @PathVariable id: UUID,
    @RequestBody dto: CutoverStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CutoverView> = ApiResponse.ok(service.updateCutoverStatus(scope(principal), id, dto, principal.userId))

  // --- rollback plans --------------------------------------------------------
  @GetMapping("/rollback-plans")
  @RequiresPermission("migrationops:read:batch")
  @Transactional(readOnly = true)
  fun rollbackPlans(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RollbackPlanView>> = ApiResponse.ok(service.listRollbackPlans(scope(principal), status))

  @PostMapping("/rollback-plans")
  @RequiresPermission("migrationops:write:batch")
  @Transactional
  fun createRollbackPlan(
    @RequestBody dto: RollbackPlanCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RollbackPlanView> = ApiResponse.ok(service.createRollbackPlan(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/rollback-plans/{id}/status")
  @RequiresPermission("migrationops:approve:cutover")
  @Transactional
  fun updateRollbackPlanStatus(
    @PathVariable id: UUID,
    @RequestBody dto: RollbackStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RollbackPlanView> = ApiResponse.ok(service.updateRollbackPlanStatus(scope(principal), id, dto, principal.userId))

  // --- summary ---------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("migrationops:read:batch")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MigrationOpsSummaryView> = ApiResponse.ok(service.summary(scope(principal)))
}
