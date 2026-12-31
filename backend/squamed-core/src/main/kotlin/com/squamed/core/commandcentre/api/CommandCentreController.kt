package com.squamed.core.commandcentre.api

import com.squamed.core.commandcentre.service.CommandCentreService
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/command-centre")
class CommandCentreController(
  private val commandCentreService: CommandCentreService,
  private val tenantResolver: TenantResolver,
) {
  /** Hospital-scoped live operations overview, gated by the command-centre report read right. */
  @GetMapping("/overview")
  @RequiresPermission("report:read:report")
  fun overview(
    @AuthenticationPrincipal principal: SquamedPrincipal,
    @RequestParam(required = false) hospitalId: UUID?,
  ): ApiResponse<CommandCentreOverviewView> = ApiResponse.ok(commandCentreService.overview(tenantResolver.pinOrDefault(principal, hospitalId)))

  @GetMapping("/alerts")
  @RequiresPermission("report:read:report")
  fun alerts(
    @AuthenticationPrincipal principal: SquamedPrincipal,
    @RequestParam(required = false) hospitalId: UUID?,
  ): ApiResponse<List<CommandCentreAlertView>> = ApiResponse.ok(commandCentreService.alerts(tenantResolver.pinOrDefault(principal, hospitalId)))
}
