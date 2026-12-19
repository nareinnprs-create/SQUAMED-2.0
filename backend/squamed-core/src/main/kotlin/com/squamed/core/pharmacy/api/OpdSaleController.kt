package com.squamed.core.pharmacy.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.pharmacy.service.OpdSaleService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/pharmacy")
class OpdSaleController(
  private val service: OpdSaleService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/opd-sales")
  @RequiresPermission("pharmacy:read:opd_sale")
  @Transactional(readOnly = true)
  fun sales(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OpdSaleView>> = ApiResponse.ok(service.sales(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/opd-sales/{id}")
  @RequiresPermission("pharmacy:read:opd_sale")
  @Transactional(readOnly = true)
  fun sale(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpdSaleView> = ApiResponse.ok(service.sale(id, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/opd-sales")
  @RequiresPermission("pharmacy:write:opd_sale")
  @Transactional
  fun createSale(
    @RequestBody dto: OpdSaleCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpdSaleView> = ApiResponse.ok(service.createSale(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/opd-sales/returns")
  @RequiresPermission("pharmacy:read:opd_sale")
  @Transactional(readOnly = true)
  fun returns(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OpdSaleReturnView>> = ApiResponse.ok(service.returns(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/opd-sales/returns")
  @RequiresPermission("pharmacy:write:opd_sale")
  @Transactional
  fun createReturn(
    @RequestBody dto: OpdSaleReturnCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpdSaleReturnView> = ApiResponse.ok(service.createReturn(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/opd-shifts")
  @RequiresPermission("pharmacy:read:opd_sale")
  @Transactional(readOnly = true)
  fun shifts(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OpdShiftView>> = ApiResponse.ok(service.shifts(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/opd-shifts/open")
  @RequiresPermission("pharmacy:write:opd_sale")
  @Transactional
  fun openShift(
    @RequestBody(required = false) dto: OpdShiftOpenDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpdShiftView> = ApiResponse.ok(service.openShift(tenantResolver.pinOrDefault(principal, null), dto ?: OpdShiftOpenDto(), principal.userId))

  @PostMapping("/opd-shifts/{id}/close")
  @RequiresPermission("pharmacy:write:opd_sale")
  @Transactional
  fun closeShift(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: OpdShiftCloseDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OpdShiftView> =
    ApiResponse.ok(service.closeShift(id, tenantResolver.pinOrDefault(principal, null), dto ?: OpdShiftCloseDto(), principal.userId))
}
