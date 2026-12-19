package com.squamed.core.twin.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.twin.service.ForecastRunView
import com.squamed.core.twin.service.ForecastService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

data class TwinForecastRequest(
  val horizonHours: Int = 24,
)

@RestController
@RequestMapping("/api/v1/twin")
class ForecastController(
  private val service: ForecastService,
  private val tenantResolver: TenantResolver,
) {
  @PostMapping("/forecast")
  @RequiresPermission("twin:write:forecast")
  fun generate(
    @RequestBody(required = false) req: TwinForecastRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ForecastRunView> =
    ApiResponse.ok(
      service.generate(
        tenantResolver.pinOrDefault(principal, null),
        req?.horizonHours ?: 24,
        principal.userId,
      ),
    )

  @GetMapping("/forecast/latest")
  @RequiresPermission("twin:read:twin")
  fun latest(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ForecastRunView?> = ApiResponse.ok(service.latest(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/forecast/history")
  @RequiresPermission("twin:read:twin")
  fun history(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ForecastRunView>> = ApiResponse.ok(service.history(tenantResolver.pinOrDefault(principal, null)))
}
