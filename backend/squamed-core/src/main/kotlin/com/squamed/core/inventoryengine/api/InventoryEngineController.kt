package com.squamed.core.inventoryengine.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.inventoryengine.service.InventoryEngineService
import org.springframework.format.annotation.DateTimeFormat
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
import java.time.LocalDate
import java.util.UUID

@RestController
@RequestMapping("/api/v1/inventory-engine")
class InventoryEngineController(
  private val service: InventoryEngineService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/stock-items")
  @RequiresPermission("inventoryengine:read:inventory")
  @Transactional(readOnly = true)
  fun stockItems(
    @RequestParam(name = "itemCode", required = false) itemCode: String?,
    @RequestParam(name = "location", required = false) location: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InventoryEngineStockItemDto>> =
    ApiResponse.ok(service.stockItems(tenantResolver.pinOrDefault(principal, null), itemCode, location, status))

  @PostMapping("/stock-items")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("inventoryengine:write:inventory")
  @Transactional
  fun createStockItem(
    @RequestBody req: InventoryEngineStockItemRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InventoryEngineStockItemDto> = ApiResponse.ok(service.createStockItem(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/stock-items/{id}/status")
  @RequiresPermission("inventoryengine:write:inventory")
  @Transactional
  fun updateStockItemStatus(
    @PathVariable id: UUID,
    @RequestBody req: InventoryEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InventoryEngineStockItemDto> = ApiResponse.ok(service.updateStockItemStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/fefo-runs")
  @RequiresPermission("inventoryengine:read:inventory")
  @Transactional(readOnly = true)
  fun fefoRuns(
    @RequestParam(name = "itemCode", required = false) itemCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InventoryEngineFefoRunDto>> = ApiResponse.ok(service.fefoRuns(tenantResolver.pinOrDefault(principal, null), itemCode, status))

  @PostMapping("/fefo-runs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("inventoryengine:write:inventory")
  @Transactional
  fun createFefoRun(
    @RequestBody req: InventoryEngineFefoRunRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InventoryEngineFefoRunDto> = ApiResponse.ok(service.createFefoRun(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/fefo-lines")
  @RequiresPermission("inventoryengine:read:inventory")
  @Transactional(readOnly = true)
  fun fefoLines(
    @RequestParam(name = "runId", required = false) runId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InventoryEngineFefoLineDto>> = ApiResponse.ok(service.fefoLines(tenantResolver.pinOrDefault(principal, null), runId, status))

  @PostMapping("/fefo-lines")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("inventoryengine:write:inventory")
  @Transactional
  fun createFefoLine(
    @RequestBody req: InventoryEngineFefoLineRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InventoryEngineFefoLineDto> = ApiResponse.ok(service.createFefoLine(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/reorder-suggestions")
  @RequiresPermission("inventoryengine:read:inventory")
  @Transactional(readOnly = true)
  fun reorderSuggestions(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "itemCode", required = false) itemCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InventoryEngineReorderSuggestionDto>> =
    ApiResponse.ok(service.reorderSuggestions(tenantResolver.pinOrDefault(principal, null), status, itemCode))

  @PostMapping("/reorder-suggestions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("inventoryengine:manage:reorder")
  @Transactional
  fun createReorderSuggestion(
    @RequestBody req: InventoryEngineReorderSuggestionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InventoryEngineReorderSuggestionDto> = ApiResponse.ok(service.createReorderSuggestion(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/reorder-suggestions/{id}/status")
  @RequiresPermission("inventoryengine:manage:reorder")
  @Transactional
  fun updateReorderStatus(
    @PathVariable id: UUID,
    @RequestBody req: InventoryEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InventoryEngineReorderSuggestionDto> = ApiResponse.ok(service.updateReorderStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/expiry-quarantine")
  @RequiresPermission("inventoryengine:read:inventory")
  @Transactional(readOnly = true)
  fun expiryQuarantine(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "itemCode", required = false) itemCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InventoryEngineExpiryQuarantineDto>> =
    ApiResponse.ok(service.expiryQuarantine(tenantResolver.pinOrDefault(principal, null), status, itemCode))

  @PostMapping("/expiry-quarantine")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("inventoryengine:write:inventory")
  @Transactional
  fun createExpiryQuarantine(
    @RequestBody req: InventoryEngineExpiryQuarantineRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InventoryEngineExpiryQuarantineDto> = ApiResponse.ok(service.createExpiryQuarantine(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/expiry-quarantine/{id}/status")
  @RequiresPermission("inventoryengine:write:inventory")
  @Transactional
  fun updateQuarantineStatus(
    @PathVariable id: UUID,
    @RequestBody req: InventoryEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InventoryEngineExpiryQuarantineDto> =
    ApiResponse.ok(service.updateQuarantineStatus(id, tenantResolver.pinOrDefault(principal, null), principal.userId, req))

  @GetMapping("/stock-billing-recon")
  @RequiresPermission("inventoryengine:read:inventory")
  @Transactional(readOnly = true)
  fun stockBillingRecon(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate?,
    @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InventoryEngineStockBillingReconDto>> =
    ApiResponse.ok(service.stockBillingRecon(tenantResolver.pinOrDefault(principal, null), status, from, to))

  @PostMapping("/stock-billing-recon")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("inventoryengine:write:inventory")
  @Transactional
  fun createStockBillingRecon(
    @RequestBody req: InventoryEngineStockBillingReconRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InventoryEngineStockBillingReconDto> = ApiResponse.ok(service.createStockBillingRecon(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/stock-billing-recon/{id}/status")
  @RequiresPermission("inventoryengine:write:inventory")
  @Transactional
  fun updateReconStatus(
    @PathVariable id: UUID,
    @RequestBody req: InventoryEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InventoryEngineStockBillingReconDto> = ApiResponse.ok(service.updateReconStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("inventoryengine:read:inventory")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
