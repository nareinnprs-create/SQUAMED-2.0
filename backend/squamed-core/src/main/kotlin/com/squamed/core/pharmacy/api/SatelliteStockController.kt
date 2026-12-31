package com.squamed.core.pharmacy.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.pharmacy.service.SatelliteStockService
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
@RequestMapping("/api/v1/pharmacy/satellite")
class SatelliteStockController(
  private val service: SatelliteStockService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/locations")
  @RequiresPermission("pharmacy:read:stock")
  @Transactional(readOnly = true)
  fun locations(): ApiResponse<List<StockLocationView>> = ApiResponse.ok(service.listLocations())

  @GetMapping("/stock")
  @RequiresPermission("pharmacy:read:stock")
  @Transactional(readOnly = true)
  fun stock(
    @RequestParam(name = "location", required = false) location: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SatelliteStockView>> = ApiResponse.ok(service.listStock(principal, tenantResolver.pinOrDefault(principal, null), location))

  @PostMapping("/transfer")
  @RequiresPermission("pharmacy:transfer:satellite")
  @Transactional
  fun transfer(
    @RequestBody dto: SatelliteTransferRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SatelliteTransferResult> = ApiResponse.ok(service.transfer(principal, dto))

  @PostMapping("/dispense")
  @RequiresPermission("pharmacy:dispense:satellite")
  @Transactional
  fun dispense(
    @RequestBody dto: SatelliteDispenseRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SatelliteDispenseResult> = ApiResponse.ok(service.dispense(principal, dto))

  @PostMapping("/dispense/{id}/return")
  @RequiresPermission("pharmacy:write:stock")
  @Transactional
  fun returnDispensation(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: SatelliteReturnRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SatelliteReturnResult> = ApiResponse.ok(service.returnDispensation(principal, id, dto?.quantity, dto?.reason))
}
