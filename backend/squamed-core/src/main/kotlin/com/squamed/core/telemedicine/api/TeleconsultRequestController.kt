package com.squamed.core.telemedicine.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.telemedicine.service.TeleconsultRequestService
import com.squamed.core.telemedicine.service.TeleconsultScheduleDto
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/telemedicine/consult-requests")
class TeleconsultRequestController(
  private val service: TeleconsultRequestService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping
  @RequiresPermission("telemedicine:read:consult")
  fun list(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.list(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/{id}/schedule")
  @RequiresPermission("telemedicine:manage:consult")
  fun schedule(
    @PathVariable id: UUID,
    @RequestBody dto: TeleconsultScheduleDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.schedule(tenantResolver.pinOrDefault(principal, null), id, dto, principal.userId))

  @PostMapping("/{id}/cancel")
  @RequiresPermission("telemedicine:manage:consult")
  fun cancel(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.cancel(tenantResolver.pinOrDefault(principal, null), id, principal.userId))
}
