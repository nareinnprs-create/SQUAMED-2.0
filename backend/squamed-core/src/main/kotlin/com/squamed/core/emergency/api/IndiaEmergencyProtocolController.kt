package com.squamed.core.emergency.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.emergency.service.IndiaEmergencyProtocolService
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/emergency/india")
class IndiaEmergencyProtocolController(
  private val service: IndiaEmergencyProtocolService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/protocols")
  @RequiresPermission("emergency:read:india_protocol")
  fun listProtocols(
    @RequestParam(name = "category", required = false) category: String?,
  ): ApiResponse<List<IndiaProtocolTemplateView>> = ApiResponse.ok(service.listProtocols(category))

  @GetMapping("/protocols/{code}")
  @RequiresPermission("emergency:read:india_protocol")
  fun getProtocol(
    @PathVariable code: String,
  ): ApiResponse<IndiaProtocolTemplateView> = ApiResponse.ok(service.getProtocol(code))

  @PostMapping("/protocols/{code}/apply")
  @RequiresPermission("emergency:write:india_protocol")
  fun applyProtocol(
    @PathVariable code: String,
    @RequestBody dto: IndiaProtocolApplyDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IndiaProtocolApplicationView> = ApiResponse.ok(service.applyProtocol(code, dto, principal, tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/applications")
  @RequiresPermission("emergency:read:india_protocol")
  fun listApplications(
    @RequestParam(name = "registrationId", required = false) registrationId: UUID?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<IndiaProtocolApplicationView>> = ApiResponse.ok(service.listApplications(registrationId, patientId, status, principal.hospitalId))

  @PatchMapping("/applications/{id}/step")
  @RequiresPermission("emergency:write:india_protocol")
  fun updateStep(
    @PathVariable id: UUID,
    @RequestBody dto: IndiaProtocolStepUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IndiaProtocolApplicationView> = ApiResponse.ok(service.updateStep(id, dto, principal.userId, principal.hospitalId))

  @PostMapping("/applications/{id}/complete")
  @RequiresPermission("emergency:write:india_protocol")
  fun completeApplication(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IndiaProtocolApplicationView> = ApiResponse.ok(service.completeApplication(id, principal.userId, principal.hospitalId))

  @PostMapping("/applications/{id}/cancel")
  @RequiresPermission("emergency:write:india_protocol")
  fun cancelApplication(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IndiaProtocolApplicationView> = ApiResponse.ok(service.cancelApplication(id, principal.userId, principal.hospitalId))
}
