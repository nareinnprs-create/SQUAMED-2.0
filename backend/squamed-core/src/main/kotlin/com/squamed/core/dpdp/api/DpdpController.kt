package com.squamed.core.dpdp.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.dpdp.service.CareTransitionCreateDto
import com.squamed.core.dpdp.service.CareTransitionView
import com.squamed.core.dpdp.service.DpdpFulfilResult
import com.squamed.core.dpdp.service.DpdpRequestCreateDto
import com.squamed.core.dpdp.service.DpdpRequestView
import com.squamed.core.dpdp.service.DpdpService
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

/** H3.7: DPDP data-principal requests and the care-transition log. */
@RestController
@RequestMapping("/api/v1/dpdp")
class DpdpController(
  private val service: DpdpService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID =
    tenantResolver.pinOrDefault(principal, null) ?: throw IllegalArgumentException("HOSPITAL_REQUIRED")

  @PostMapping("/requests")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patient:write:patient")
  fun raise(
    @RequestBody dto: DpdpRequestCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DpdpRequestView> = ApiResponse.ok(service.raise(hospitalId(principal), dto, principal.userId))

  @GetMapping("/requests")
  @RequiresPermission("patient:read:patient")
  fun requests(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DpdpRequestView>> = ApiResponse.ok(service.requests(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/requests/{id}/fulfil")
  @RequiresPermission("patient:write:patient")
  fun fulfil(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DpdpFulfilResult> = ApiResponse.ok(service.fulfil(hospitalId(principal), id, principal.userId))

  @PostMapping("/transitions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("patient:write:patient")
  fun transition(
    @RequestBody dto: CareTransitionCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CareTransitionView> = ApiResponse.ok(service.transition(hospitalId(principal), dto, principal.userId))

  @GetMapping("/transitions")
  @RequiresPermission("patient:read:patient")
  fun transitions(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CareTransitionView>> = ApiResponse.ok(service.transitions(tenantResolver.pinOrDefault(principal, null)))
}
