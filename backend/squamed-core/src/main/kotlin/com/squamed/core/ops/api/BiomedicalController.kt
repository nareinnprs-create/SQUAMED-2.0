package com.squamed.core.ops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.ops.service.BiomedicalService
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate
import java.util.UUID

@RestController
@RequestMapping("/api/v1/ops/biomedical")
class BiomedicalController(
  private val service: BiomedicalService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/pm-schedules")
  @RequiresPermission("ops:read:ops")
  @Transactional(readOnly = true)
  fun pmSchedules(
    @RequestParam(name = "dueBefore", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) dueBefore: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PmScheduleView>> = ApiResponse.ok(service.pmSchedules(tenantResolver.pinOrDefault(principal, null), dueBefore))

  @PostMapping("/pm-schedules")
  @RequiresPermission("ops:write:facilities")
  @Transactional
  fun createPmSchedule(
    @RequestBody dto: PmScheduleCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PmScheduleView> = ApiResponse.ok(service.createPmSchedule(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/pm-schedules/{id}/complete")
  @RequiresPermission("ops:write:facilities")
  @Transactional
  fun completePmSchedule(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: PmScheduleCompleteDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PmScheduleView> = ApiResponse.ok(service.completePmSchedule(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/pm-schedules/{id}/toggle")
  @RequiresPermission("ops:write:facilities")
  @Transactional
  fun togglePmSchedule(
    @PathVariable id: UUID,
    @RequestParam(name = "active") active: Boolean,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PmScheduleView> = ApiResponse.ok(service.setPmScheduleActive(id, tenantResolver.pinOrDefault(principal, null), active, principal.userId))

  @GetMapping("/downtime")
  @RequiresPermission("ops:read:ops")
  @Transactional(readOnly = true)
  fun downtimes(
    @RequestParam(name = "openOnly", defaultValue = "false") openOnly: Boolean,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AssetDowntimeView>> = ApiResponse.ok(service.downtimes(tenantResolver.pinOrDefault(principal, null), openOnly))

  @PostMapping("/downtime")
  @RequiresPermission("ops:write:facilities")
  @Transactional
  fun openDowntime(
    @RequestBody dto: DowntimeCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AssetDowntimeView> = ApiResponse.ok(service.openDowntime(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/downtime/{id}/end")
  @RequiresPermission("ops:write:facilities")
  @Transactional
  fun endDowntime(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: DowntimeEndDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AssetDowntimeView> = ApiResponse.ok(service.endDowntime(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/vendor-slas")
  @RequiresPermission("ops:read:ops")
  @Transactional(readOnly = true)
  fun vendorSlas(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VendorSlaView>> = ApiResponse.ok(service.vendorSlas(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/vendor-slas")
  @RequiresPermission("ops:write:facilities")
  @Transactional
  fun createVendorSla(
    @RequestBody dto: VendorSlaCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorSlaView> = ApiResponse.ok(service.createVendorSla(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/vendor-slas/{id}/status")
  @RequiresPermission("ops:write:facilities")
  @Transactional
  fun setVendorSlaStatus(
    @PathVariable id: UUID,
    @RequestBody dto: VendorSlaStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorSlaView> = ApiResponse.ok(service.setVendorSlaStatus(id, tenantResolver.pinOrDefault(principal, null), dto.status, principal.userId))

  @GetMapping("/vendor-slas/performance")
  @RequiresPermission("ops:read:ops")
  @Transactional(readOnly = true)
  fun vendorSlaPerformance(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VendorSlaPerformanceView>> = ApiResponse.ok(service.vendorSlaPerformance(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/safety-checks")
  @RequiresPermission("ops:read:ops")
  @Transactional(readOnly = true)
  fun safetyChecks(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SafetyCheckView>> = ApiResponse.ok(service.safetyChecks(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/safety-checks")
  @RequiresPermission("ops:write:facilities")
  @Transactional
  fun createSafetyCheck(
    @RequestBody dto: SafetyCheckCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SafetyCheckView> = ApiResponse.ok(service.createSafetyCheck(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/safety-checks/{id}/perform")
  @RequiresPermission("ops:write:facilities")
  @Transactional
  fun performSafetyCheck(
    @PathVariable id: UUID,
    @RequestBody dto: SafetyCheckPerformDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SafetyCheckView> = ApiResponse.ok(service.performSafetyCheck(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))
}
