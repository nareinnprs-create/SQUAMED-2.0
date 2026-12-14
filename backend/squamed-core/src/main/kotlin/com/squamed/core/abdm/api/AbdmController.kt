package com.squamed.core.abdm.api

import com.squamed.core.abdm.service.AbdmService
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/** H3.3: the HIP-side consent lifecycle and the care-context bundle it unlocks. */
@RestController
@RequestMapping("/api/v1/abdm")
class AbdmController(
  private val service: AbdmService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID =
    tenantResolver.pinOrDefault(principal, null) ?: throw IllegalArgumentException("HOSPITAL_REQUIRED")

  @PostMapping("/consents")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patient:read:patient")
  fun request(
    @RequestBody dto: ConsentRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentArtefactView> = ApiResponse.ok(service.request(hospitalId(principal), dto, principal.userId))

  @GetMapping("/consents")
  @RequiresPermission("patient:read:patient")
  fun list(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentArtefactView>> = ApiResponse.ok(service.list(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/consents/{id}/grant")
  @RequiresPermission("patient:write:patient")
  fun grant(
    @PathVariable id: UUID,
    @RequestBody dto: ConsentDecisionDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentArtefactView> = ApiResponse.ok(service.decide(hospitalId(principal), id, true, dto, principal.userId))

  @PostMapping("/consents/{id}/deny")
  @RequiresPermission("patient:write:patient")
  fun deny(
    @PathVariable id: UUID,
    @RequestBody dto: ConsentDecisionDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentArtefactView> = ApiResponse.ok(service.decide(hospitalId(principal), id, false, dto, principal.userId))

  @PostMapping("/consents/{id}/revoke")
  @RequiresPermission("patient:write:patient")
  fun revoke(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentArtefactView> = ApiResponse.ok(service.revoke(hospitalId(principal), id, principal.userId))

  @GetMapping("/care-context/{id}")
  @RequiresPermission("patient:read:patient")
  fun careContext(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.careContext(hospitalId(principal), id))
}
