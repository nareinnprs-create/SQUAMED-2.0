package com.squamed.core.deeplinks.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.deeplinks.service.DeepLinksService
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/deep-links")
class DeepLinksController(
  private val service: DeepLinksService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/routes")
  @RequiresPermission("deeplinks:read:route")
  @Transactional(readOnly = true)
  fun routes(
    @RequestParam(name = "routeGroup", required = false) routeGroup: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DeepLinksRouteDto>> = ApiResponse.ok(service.routes(tenantResolver.pinOrDefault(principal, null), routeGroup, status))

  @PostMapping("/routes")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("deeplinks:write:route")
  @Transactional
  fun createRoute(
    @RequestBody req: DeepLinksRouteRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeepLinksRouteDto> = ApiResponse.ok(service.createRoute(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/routes/{id}/status")
  @RequiresPermission("deeplinks:manage:route")
  @Transactional
  fun updateRouteStatus(
    @PathVariable id: UUID,
    @RequestBody req: DeepLinksStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeepLinksRouteDto> = ApiResponse.ok(service.updateRouteStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/specialty-views")
  @RequiresPermission("deeplinks:read:route")
  @Transactional(readOnly = true)
  fun specialtyViews(
    @RequestParam(name = "specialtyCode", required = false) specialtyCode: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DeepLinksSpecialtyViewDto>> =
    ApiResponse.ok(service.specialtyViews(tenantResolver.pinOrDefault(principal, null), specialtyCode, patientId, status))

  @PostMapping("/specialty-views")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("deeplinks:write:route")
  @Transactional
  fun createSpecialtyView(
    @RequestBody req: DeepLinksSpecialtyViewRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeepLinksSpecialtyViewDto> = ApiResponse.ok(service.createSpecialtyView(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/shortcuts")
  @RequiresPermission("deeplinks:read:route")
  @Transactional(readOnly = true)
  fun shortcuts(
    @RequestParam(name = "roleScope", required = false) roleScope: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DeepLinksShortcutDto>> = ApiResponse.ok(service.shortcuts(tenantResolver.pinOrDefault(principal, null), roleScope, status))

  @PostMapping("/shortcuts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("deeplinks:write:route")
  @Transactional
  fun createShortcut(
    @RequestBody req: DeepLinksShortcutRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeepLinksShortcutDto> = ApiResponse.ok(service.createShortcut(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/shortcuts/{id}/status")
  @RequiresPermission("deeplinks:manage:route")
  @Transactional
  fun updateShortcutStatus(
    @PathVariable id: UUID,
    @RequestBody req: DeepLinksStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeepLinksShortcutDto> = ApiResponse.ok(service.updateShortcutStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("deeplinks:read:route")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
