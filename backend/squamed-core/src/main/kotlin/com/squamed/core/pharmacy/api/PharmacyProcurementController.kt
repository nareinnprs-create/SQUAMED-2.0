package com.squamed.core.pharmacy.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.ops.api.OrderView
import com.squamed.core.ops.api.ReceiptCreateDto
import com.squamed.core.ops.api.ReceiptView
import com.squamed.core.ops.service.ProcurementService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/** Pharmacy-side view of procurement purchase orders and GRN receiving into pharmacy stock. */
@RestController
@RequestMapping("/api/v1/pharmacy/purchase-orders")
class PharmacyProcurementController(
  private val procurementService: ProcurementService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping
  @RequiresPermission("pharmacy:read:stock")
  @Transactional(readOnly = true)
  fun listPurchaseOrders(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OrderView>> = ApiResponse.ok(procurementService.orders(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/{id}/receive")
  @RequiresPermission("pharmacy:write:stock")
  @Transactional
  fun receivePurchaseOrder(
    @PathVariable id: UUID,
    @RequestBody dto: ReceiptCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReceiptView> = ApiResponse.ok(procurementService.receive(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))
}
