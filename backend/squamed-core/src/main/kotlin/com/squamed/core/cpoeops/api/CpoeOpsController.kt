package com.squamed.core.cpoeops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.cpoeops.service.CpoeOpsService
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
@RequestMapping("/api/v1/cpoe-ops")
class CpoeOpsController(
  private val service: CpoeOpsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/order-sets")
  @RequiresPermission("cpoeops:read:order")
  @Transactional(readOnly = true)
  fun orderSets(
    @RequestParam(name = "specialty", required = false) specialty: String?,
    @RequestParam(name = "active", required = false) active: Boolean?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CpoeOrderSetDto>> = ApiResponse.ok(service.orderSets(tenantResolver.pinOrDefault(principal, null), specialty, active))

  @PostMapping("/order-sets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("cpoeops:write:order")
  @Transactional
  fun createOrderSet(
    @RequestBody req: CpoeOrderSetRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CpoeOrderSetDto> = ApiResponse.ok(service.createOrderSet(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/order-sets/{id}/items")
  @RequiresPermission("cpoeops:read:order")
  @Transactional(readOnly = true)
  fun orderSetItems(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CpoeOrderSetItemDto>> = ApiResponse.ok(service.orderSetItems(id, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/order-sets/{id}/items")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("cpoeops:write:order")
  @Transactional
  fun createOrderSetItem(
    @PathVariable id: UUID,
    @RequestBody req: CpoeOrderSetItemRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CpoeOrderSetItemDto> = ApiResponse.ok(service.createOrderSetItem(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/orders")
  @RequiresPermission("cpoeops:read:order")
  @Transactional(readOnly = true)
  fun orders(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "orderType", required = false) orderType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CpoeOrderDto>> = ApiResponse.ok(service.orders(tenantResolver.pinOrDefault(principal, null), patientId, status, orderType))

  @PostMapping("/orders")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("cpoeops:write:order")
  @Transactional
  fun createOrder(
    @RequestBody req: CpoeOrderRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CpoeOrderDto> = ApiResponse.ok(service.createOrder(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PatchMapping("/orders/{id}/status")
  @RequiresPermission("cpoeops:write:order")
  @Transactional
  fun updateOrderStatus(
    @PathVariable id: UUID,
    @RequestBody req: CpoeOrderStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CpoeOrderDto> = ApiResponse.ok(service.updateOrderStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/emar")
  @RequiresPermission("cpoeops:read:order")
  @Transactional(readOnly = true)
  fun emar(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "cpoeOrderId", required = false) cpoeOrderId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CpoeEmarDto>> = ApiResponse.ok(service.emar(tenantResolver.pinOrDefault(principal, null), patientId, status, cpoeOrderId))

  @PostMapping("/emar")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("cpoeops:write:emar")
  @Transactional
  fun createEmar(
    @RequestBody req: CpoeEmarRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CpoeEmarDto> = ApiResponse.ok(service.createEmar(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/emar/{id}/status")
  @RequiresPermission("cpoeops:write:emar")
  @Transactional
  fun updateEmarStatus(
    @PathVariable id: UUID,
    @RequestBody req: CpoeEmarStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CpoeEmarDto> = ApiResponse.ok(service.updateEmarStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PostMapping("/bcma/scan")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("cpoeops:write:emar")
  @Transactional
  fun scanBcma(
    @RequestBody req: CpoeBcmaScanRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CpoeBcmaScanDto> = ApiResponse.ok(service.scanBcma(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/bcma")
  @RequiresPermission("cpoeops:read:order")
  @Transactional(readOnly = true)
  fun bcmaScans(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "result", required = false) result: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CpoeBcmaScanDto>> = ApiResponse.ok(service.bcmaScans(tenantResolver.pinOrDefault(principal, null), patientId, result))

  @GetMapping("/critical-results")
  @RequiresPermission("cpoeops:read:order")
  @Transactional(readOnly = true)
  fun criticalResults(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "orderType", required = false) orderType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CpoeCriticalResultDto>> =
    ApiResponse.ok(service.criticalResults(tenantResolver.pinOrDefault(principal, null), patientId, status, orderType))

  @PostMapping("/critical-results")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("cpoeops:manage:critical")
  @Transactional
  fun createCriticalResult(
    @RequestBody req: CpoeCriticalResultRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CpoeCriticalResultDto> = ApiResponse.ok(service.createCriticalResult(tenantResolver.pinOrDefault(principal, null), req))

  @PostMapping("/critical-results/{id}/acknowledge")
  @RequiresPermission("cpoeops:manage:critical")
  @Transactional
  fun acknowledgeCriticalResult(
    @PathVariable id: UUID,
    @RequestBody req: CpoeCriticalAckRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CpoeCriticalResultDto> =
    ApiResponse.ok(service.acknowledgeCriticalResult(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PostMapping("/critical-results/{id}/escalate")
  @RequiresPermission("cpoeops:manage:critical")
  @Transactional
  fun escalateCriticalResult(
    @PathVariable id: UUID,
    @RequestBody req: CpoeCriticalEscalateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CpoeCriticalResultDto> = ApiResponse.ok(service.escalateCriticalResult(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("cpoeops:read:order")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
