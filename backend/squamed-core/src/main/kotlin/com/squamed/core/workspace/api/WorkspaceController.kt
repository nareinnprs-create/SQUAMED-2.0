package com.squamed.core.workspace.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.workspace.service.WorkspaceCockpitService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/workspace")
class WorkspaceController(
  private val cockpitService: WorkspaceCockpitService,
  private val tenantResolver: TenantResolver,
) {
  /** Any authenticated user gets the modules/actions/scope their roles and permissions allow. */
  @GetMapping("/cockpit")
  fun cockpit(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CockpitView> = ApiResponse.ok(cockpitService.cockpit(principal.userId, tenantResolver.pinOrDefault(principal, null)))
}
