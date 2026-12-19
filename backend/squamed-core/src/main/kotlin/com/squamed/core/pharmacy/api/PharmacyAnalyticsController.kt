package com.squamed.core.pharmacy.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.pharmacy.service.PharmacyAnalyticsService
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

@RestController
@RequestMapping("/api/v1/pharmacy/analytics")
class PharmacyAnalyticsController(
  private val service: PharmacyAnalyticsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/consumption")
  @RequiresPermission("pharmacy:read:stock")
  @Transactional(readOnly = true)
  fun consumption(
    @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate?,
    @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsumptionRowView>> = ApiResponse.ok(service.consumption(tenantResolver.pinOrDefault(principal, null), from, to))

  @GetMapping("/expiry-risk")
  @RequiresPermission("pharmacy:read:stock")
  @Transactional(readOnly = true)
  fun expiryRisk(
    @RequestParam(name = "days", defaultValue = "90") days: Long,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ExpiryRiskSummaryView> = ApiResponse.ok(service.expiryRisk(tenantResolver.pinOrDefault(principal, null), days))

  @GetMapping("/auto-reorder-suggestions")
  @RequiresPermission("pharmacy:read:stock")
  @Transactional(readOnly = true)
  fun autoReorderSuggestions(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AutoReorderSuggestionView>> = ApiResponse.ok(service.autoReorderSuggestions(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/vendor-performance")
  @RequiresPermission("ops:read:ops")
  @Transactional(readOnly = true)
  fun vendorPerformance(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VendorPerformanceAnalyticsView>> = ApiResponse.ok(service.vendorPerformance(tenantResolver.pinOrDefault(principal, null)))
}
