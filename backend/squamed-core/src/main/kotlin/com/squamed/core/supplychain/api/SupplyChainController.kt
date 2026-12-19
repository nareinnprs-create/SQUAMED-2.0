package com.squamed.core.supplychain.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.supplychain.service.SupplyChainService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/supplychain")
class SupplyChainController(
  private val service: SupplyChainService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/consumables")
  @RequiresPermission("supplychain:read:consumable")
  @Transactional(readOnly = true)
  fun consumables(
    @RequestParam(name = "search", required = false) search: String?,
    @RequestParam(name = "implantOnly", required = false) implantOnly: Boolean?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsumableStockView>> = ApiResponse.ok(service.consumables(tenantResolver.pinOrDefault(principal, null), search, implantOnly))

  @PostMapping("/consumables")
  @RequiresPermission("supplychain:write:consumable")
  @Transactional
  fun createStock(
    @RequestBody dto: ConsumableStockCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsumableStockView> = ApiResponse.ok(service.createStock(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/consumables/{id}/adjust")
  @RequiresPermission("supplychain:write:consumable")
  @Transactional
  fun adjustStock(
    @PathVariable id: UUID,
    @RequestBody dto: ConsumableStockAdjustDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsumableStockView> = ApiResponse.ok(service.adjustStock(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/ot-issues")
  @RequiresPermission("supplychain:read:consumable")
  @Transactional(readOnly = true)
  fun issues(
    @RequestParam(name = "surgeryScheduleId", required = false) surgeryScheduleId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OtIssueView>> = ApiResponse.ok(service.issues(tenantResolver.pinOrDefault(principal, null), surgeryScheduleId))

  @GetMapping("/ot-issues/{id}")
  @RequiresPermission("supplychain:read:consumable")
  @Transactional(readOnly = true)
  fun issue(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtIssueView> = ApiResponse.ok(service.issue(id, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/ot-issues")
  @RequiresPermission("supplychain:write:consumable")
  @Transactional
  fun createIssue(
    @RequestBody dto: OtIssueCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtIssueView> = ApiResponse.ok(service.createIssue(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/ot-issues/{id}/bill")
  @RequiresPermission("supplychain:write:consumable")
  @Transactional
  fun billIssue(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtIssueView> = ApiResponse.ok(service.billIssue(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @GetMapping("/implants")
  @RequiresPermission("supplychain:read:consumable")
  @Transactional(readOnly = true)
  fun implants(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "surgeryScheduleId", required = false) surgeryScheduleId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ImplantTraceView>> = ApiResponse.ok(service.implants(tenantResolver.pinOrDefault(principal, null), patientId, surgeryScheduleId))

  @PostMapping("/implants/{id}/update")
  @RequiresPermission("supplychain:write:consumable")
  @Transactional
  fun updateImplant(
    @PathVariable id: UUID,
    @RequestBody dto: ImplantTraceUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImplantTraceView> = ApiResponse.ok(service.updateImplantTrace(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))
}
