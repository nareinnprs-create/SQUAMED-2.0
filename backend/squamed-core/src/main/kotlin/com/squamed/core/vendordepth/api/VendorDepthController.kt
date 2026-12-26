package com.squamed.core.vendordepth.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.vendordepth.service.VendorDepthService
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
@RequestMapping("/api/v1/vendor-depth")
class VendorDepthController(
  private val service: VendorDepthService,
  private val tenantResolver: TenantResolver,
) {
  // --- Vendors -------------------------------------------------------------
  @GetMapping("/vendors")
  @RequiresPermission("vendordepth:read:supply")
  @Transactional(readOnly = true)
  fun vendors(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VendorDepthVendorDto>> = ApiResponse.ok(service.vendors(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/vendors")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("vendordepth:manage:vendor")
  @Transactional
  fun createVendor(
    @RequestBody req: VendorDepthVendorRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorDepthVendorDto> = ApiResponse.ok(service.createVendor(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/vendors/{id}/status")
  @RequiresPermission("vendordepth:manage:vendor")
  @Transactional
  fun updateVendorStatus(
    @PathVariable id: UUID,
    @RequestBody req: VendorDepthVendorStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorDepthVendorDto> = ApiResponse.ok(service.updateVendorStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- GeM Tenders ---------------------------------------------------------
  @GetMapping("/gem-tenders")
  @RequiresPermission("vendordepth:read:supply")
  @Transactional(readOnly = true)
  fun gemTenders(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VendorDepthTenderDto>> = ApiResponse.ok(service.gemTenders(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/gem-tenders")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("vendordepth:write:supply")
  @Transactional
  fun createTender(
    @RequestBody req: VendorDepthTenderRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorDepthTenderDto> = ApiResponse.ok(service.createTender(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/gem-tenders/{id}/status")
  @RequiresPermission("vendordepth:write:supply")
  @Transactional
  fun updateTenderStatus(
    @PathVariable id: UUID,
    @RequestBody req: VendorDepthTenderStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorDepthTenderDto> = ApiResponse.ok(service.updateTenderStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Purchase Orders -----------------------------------------------------
  @GetMapping("/purchase-orders")
  @RequiresPermission("vendordepth:read:supply")
  @Transactional(readOnly = true)
  fun purchaseOrders(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VendorDepthPurchaseOrderDto>> = ApiResponse.ok(service.purchaseOrders(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/purchase-orders")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("vendordepth:write:supply")
  @Transactional
  fun createPurchaseOrder(
    @RequestBody req: VendorDepthPurchaseOrderRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorDepthPurchaseOrderDto> = ApiResponse.ok(service.createPurchaseOrder(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/purchase-orders/{id}/status")
  @RequiresPermission("vendordepth:write:supply")
  @Transactional
  fun updatePurchaseOrderStatus(
    @PathVariable id: UUID,
    @RequestBody req: VendorDepthPurchaseOrderStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorDepthPurchaseOrderDto> = ApiResponse.ok(service.updatePurchaseOrderStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- GRNs ----------------------------------------------------------------
  @GetMapping("/grns")
  @RequiresPermission("vendordepth:read:supply")
  @Transactional(readOnly = true)
  fun grns(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VendorDepthGrnDto>> = ApiResponse.ok(service.grns(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/grns")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("vendordepth:write:supply")
  @Transactional
  fun createGrn(
    @RequestBody req: VendorDepthGrnRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorDepthGrnDto> = ApiResponse.ok(service.createGrn(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/grns/{id}/status")
  @RequiresPermission("vendordepth:write:supply")
  @Transactional
  fun updateGrnStatus(
    @PathVariable id: UUID,
    @RequestBody req: VendorDepthGrnStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorDepthGrnDto> = ApiResponse.ok(service.updateGrnStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Returns -------------------------------------------------------------
  @GetMapping("/returns")
  @RequiresPermission("vendordepth:read:supply")
  @Transactional(readOnly = true)
  fun returns(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VendorDepthReturnDto>> = ApiResponse.ok(service.returns(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/returns")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("vendordepth:write:supply")
  @Transactional
  fun createReturn(
    @RequestBody req: VendorDepthReturnRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorDepthReturnDto> = ApiResponse.ok(service.createReturn(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/returns/{id}/status")
  @RequiresPermission("vendordepth:write:supply")
  @Transactional
  fun updateReturnStatus(
    @PathVariable id: UUID,
    @RequestBody req: VendorDepthReturnStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorDepthReturnDto> = ApiResponse.ok(service.updateReturnStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- ITC Claims ----------------------------------------------------------
  @GetMapping("/itc-claims")
  @RequiresPermission("vendordepth:read:supply")
  @Transactional(readOnly = true)
  fun itcClaims(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VendorDepthItcDto>> = ApiResponse.ok(service.itcClaims(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/itc-claims")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("vendordepth:write:supply")
  @Transactional
  fun createItcClaim(
    @RequestBody req: VendorDepthItcRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorDepthItcDto> = ApiResponse.ok(service.createItcClaim(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/itc-claims/{id}/status")
  @RequiresPermission("vendordepth:write:supply")
  @Transactional
  fun updateItcStatus(
    @PathVariable id: UUID,
    @RequestBody req: VendorDepthItcStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorDepthItcDto> = ApiResponse.ok(service.updateItcStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Expiry Alerts -------------------------------------------------------
  @GetMapping("/expiry-alerts")
  @RequiresPermission("vendordepth:read:supply")
  @Transactional(readOnly = true)
  fun expiryAlerts(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VendorDepthExpiryDto>> = ApiResponse.ok(service.expiryAlerts(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/expiry-alerts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("vendordepth:write:supply")
  @Transactional
  fun createExpiryAlert(
    @RequestBody req: VendorDepthExpiryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorDepthExpiryDto> = ApiResponse.ok(service.createExpiryAlert(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/expiry-alerts/{id}/status")
  @RequiresPermission("vendordepth:write:supply")
  @Transactional
  fun updateExpiryStatus(
    @PathVariable id: UUID,
    @RequestBody req: VendorDepthExpiryStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorDepthExpiryDto> = ApiResponse.ok(service.updateExpiryStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Forecasts -----------------------------------------------------------
  @GetMapping("/forecasts")
  @RequiresPermission("vendordepth:read:supply")
  @Transactional(readOnly = true)
  fun forecasts(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VendorDepthForecastDto>> = ApiResponse.ok(service.forecasts(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/forecasts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("vendordepth:write:supply")
  @Transactional
  fun createForecast(
    @RequestBody req: VendorDepthForecastRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorDepthForecastDto> = ApiResponse.ok(service.createForecast(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/forecasts/{id}/status")
  @RequiresPermission("vendordepth:write:supply")
  @Transactional
  fun updateForecastStatus(
    @PathVariable id: UUID,
    @RequestBody req: VendorDepthForecastStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorDepthForecastDto> = ApiResponse.ok(service.updateForecastStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Cold Chain ----------------------------------------------------------
  @GetMapping("/cold-chain")
  @RequiresPermission("vendordepth:read:supply")
  @Transactional(readOnly = true)
  fun coldChainExcursions(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VendorDepthColdChainDto>> = ApiResponse.ok(service.coldChainExcursions(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/cold-chain")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("vendordepth:write:supply")
  @Transactional
  fun createColdChainExcursion(
    @RequestBody req: VendorDepthColdChainRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorDepthColdChainDto> = ApiResponse.ok(service.createColdChainExcursion(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/cold-chain/{id}/status")
  @RequiresPermission("vendordepth:write:supply")
  @Transactional
  fun updateColdChainStatus(
    @PathVariable id: UUID,
    @RequestBody req: VendorDepthColdChainStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorDepthColdChainDto> = ApiResponse.ok(service.updateColdChainStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("vendordepth:read:supply")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
