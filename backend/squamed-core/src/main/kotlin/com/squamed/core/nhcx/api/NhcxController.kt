package com.squamed.core.nhcx.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.nhcx.service.NhcxBundleService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/** H3.4: the NHCX claim bundle, tenant-scoped and read-only. */
@RestController
@RequestMapping("/api/v1/nhcx")
class NhcxController(
  private val service: NhcxBundleService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/claims/{id}/bundle")
  @RequiresPermission("insurance:read:claim")
  fun bundle(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> =
    ApiResponse.ok(
      service.bundle(
        tenantResolver.pinOrDefault(principal, null) ?: throw IllegalArgumentException("HOSPITAL_REQUIRED"),
        id,
      ),
    )
}
