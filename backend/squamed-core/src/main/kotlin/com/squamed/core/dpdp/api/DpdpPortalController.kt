package com.squamed.core.dpdp.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.dpdp.service.DpdpPortalService
import com.squamed.core.dpdp.service.DpdpRequestCreateDto
import com.squamed.core.dpdp.service.PortalNoticeAckDto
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

/** Data-principal self-service rights portal (patient account is resolved from the authenticated user). */
@RestController
@RequestMapping("/api/v1/dpdp/portal")
class DpdpPortalController(
  private val service: DpdpPortalService,
) {
  @GetMapping("/rights")
  @RequiresPermission("portal:read:self")
  fun rights(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.rights(principal.userId))

  @PostMapping("/requests")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("portal:update:self")
  fun raiseRequest(
    @RequestBody dto: DpdpRequestCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.raiseRequest(principal.userId, dto))

  @GetMapping("/requests/{id}")
  @RequiresPermission("portal:read:self")
  fun requestDetail(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.requestDetail(principal.userId, id))

  @PostMapping("/notices/{id}/acknowledge")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("portal:update:self")
  fun acknowledgeNotice(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: PortalNoticeAckDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(service.acknowledgeNotice(principal.userId, id, dto ?: PortalNoticeAckDto()))
}
