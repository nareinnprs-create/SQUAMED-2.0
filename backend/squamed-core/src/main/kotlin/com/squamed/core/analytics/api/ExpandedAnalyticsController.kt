package com.squamed.core.analytics.api

import com.squamed.core.analytics.service.ExpandedAnalyticsService
import com.squamed.core.analytics.service.GroupBenchmarkingView
import com.squamed.core.analytics.service.PopulationHealthView
import com.squamed.core.analytics.service.QualityDashboardView
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/analytics")
class ExpandedAnalyticsController(
  private val service: ExpandedAnalyticsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/quality-dashboard")
  @RequiresPermission("report:read:report")
  fun quality(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<QualityDashboardView> = ApiResponse.ok(service.qualityDashboard(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/population-health")
  @RequiresPermission("report:read:report")
  fun population(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PopulationHealthView> = ApiResponse.ok(service.populationHealth(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/group-benchmarking")
  @RequiresPermission("report:read:report")
  fun groupBenchmarking(
    @RequestParam(name = "metric", required = false) metric: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<GroupBenchmarkingView> = ApiResponse.ok(service.groupBenchmarking(tenantResolver.pinOrDefault(principal, null), metric))
}
