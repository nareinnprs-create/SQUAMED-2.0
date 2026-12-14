package com.squamed.core.research.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.research.service.DeidentifiedCohortView
import com.squamed.core.research.service.ResearchDeidentService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

/** H4.4: the de-identified research extract. Read-only and tenant-scoped. */
@RestController
@RequestMapping("/api/v1/research")
class ResearchController(
  private val service: ResearchDeidentService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/deidentified-patients")
  @RequiresPermission("bi:read:bi")
  fun cohort(
    @RequestParam(name = "limit", defaultValue = "50") limit: Int,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeidentifiedCohortView> =
    ApiResponse.ok(
      service.cohort(
        tenantResolver.pinOrDefault(principal, null) ?: throw IllegalArgumentException("HOSPITAL_REQUIRED"),
        limit,
      ),
    )
}
