package com.squamed.core.uxops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.uxops.service.UxOpsService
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
@RequestMapping("/api/v1/ux-ops")
class UxOpsController(
  private val service: UxOpsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/nav-groups")
  @RequiresPermission("uxops:read:ux")
  @Transactional(readOnly = true)
  fun navGroups(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<UxOpsNavGroupDto>> = ApiResponse.ok(service.navGroups(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/nav-groups")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("uxops:manage:nav")
  @Transactional
  fun createNavGroup(
    @RequestBody req: UxOpsNavGroupRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<UxOpsNavGroupDto> = ApiResponse.ok(service.createNavGroup(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/nav-groups/{id}/status")
  @RequiresPermission("uxops:manage:nav")
  @Transactional
  fun updateNavGroupStatus(
    @PathVariable id: UUID,
    @RequestBody req: UxOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<UxOpsNavGroupDto> = ApiResponse.ok(service.updateNavGroupStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/nav-items")
  @RequiresPermission("uxops:read:ux")
  @Transactional(readOnly = true)
  fun navItems(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "groupId", required = false) groupId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<UxOpsNavItemDto>> = ApiResponse.ok(service.navItems(tenantResolver.pinOrDefault(principal, null), status, groupId))

  @PostMapping("/nav-items")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("uxops:manage:nav")
  @Transactional
  fun createNavItem(
    @RequestBody req: UxOpsNavItemRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<UxOpsNavItemDto> = ApiResponse.ok(service.createNavItem(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/nav-items/{id}/status")
  @RequiresPermission("uxops:manage:nav")
  @Transactional
  fun updateNavItemStatus(
    @PathVariable id: UUID,
    @RequestBody req: UxOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<UxOpsNavItemDto> = ApiResponse.ok(service.updateNavItemStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/role-homes")
  @RequiresPermission("uxops:read:ux")
  @Transactional(readOnly = true)
  fun roleHomes(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "roleCode", required = false) roleCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<UxOpsRoleHomeDto>> = ApiResponse.ok(service.roleHomes(tenantResolver.pinOrDefault(principal, null), status, roleCode))

  @PostMapping("/role-homes")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("uxops:write:ux")
  @Transactional
  fun createRoleHome(
    @RequestBody req: UxOpsRoleHomeRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<UxOpsRoleHomeDto> = ApiResponse.ok(service.createRoleHome(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/role-homes/{id}/status")
  @RequiresPermission("uxops:write:ux")
  @Transactional
  fun updateRoleHomeStatus(
    @PathVariable id: UUID,
    @RequestBody req: UxOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<UxOpsRoleHomeDto> = ApiResponse.ok(service.updateRoleHomeStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/widgets")
  @RequiresPermission("uxops:read:ux")
  @Transactional(readOnly = true)
  fun widgets(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "homeId", required = false) homeId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<UxOpsWidgetDto>> = ApiResponse.ok(service.widgets(tenantResolver.pinOrDefault(principal, null), status, homeId))

  @PostMapping("/widgets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("uxops:write:ux")
  @Transactional
  fun createWidget(
    @RequestBody req: UxOpsWidgetRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<UxOpsWidgetDto> = ApiResponse.ok(service.createWidget(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/widgets/{id}/status")
  @RequiresPermission("uxops:write:ux")
  @Transactional
  fun updateWidgetStatus(
    @PathVariable id: UUID,
    @RequestBody req: UxOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<UxOpsWidgetDto> = ApiResponse.ok(service.updateWidgetStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/preferences")
  @RequiresPermission("uxops:read:ux")
  @Transactional(readOnly = true)
  fun preferences(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "userId", required = false) userId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<UxOpsPreferenceDto>> = ApiResponse.ok(service.preferences(tenantResolver.pinOrDefault(principal, null), status, userId))

  @PostMapping("/preferences")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("uxops:write:ux")
  @Transactional
  fun createPreference(
    @RequestBody req: UxOpsPreferenceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<UxOpsPreferenceDto> = ApiResponse.ok(service.createPreference(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/preferences/{id}/status")
  @RequiresPermission("uxops:write:ux")
  @Transactional
  fun updatePreferenceStatus(
    @PathVariable id: UUID,
    @RequestBody req: UxOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<UxOpsPreferenceDto> = ApiResponse.ok(service.updatePreferenceStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/recents")
  @RequiresPermission("uxops:read:ux")
  @Transactional(readOnly = true)
  fun recents(
    @RequestParam(name = "userId", required = false) userId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<UxOpsRecentDto>> = ApiResponse.ok(service.recents(tenantResolver.pinOrDefault(principal, null), userId))

  @PostMapping("/recents")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("uxops:write:ux")
  @Transactional
  fun createRecent(
    @RequestBody req: UxOpsRecentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<UxOpsRecentDto> = ApiResponse.ok(service.createRecent(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/favorites")
  @RequiresPermission("uxops:read:ux")
  @Transactional(readOnly = true)
  fun favorites(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "userId", required = false) userId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<UxOpsFavoriteDto>> = ApiResponse.ok(service.favorites(tenantResolver.pinOrDefault(principal, null), status, userId))

  @PostMapping("/favorites")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("uxops:write:ux")
  @Transactional
  fun createFavorite(
    @RequestBody req: UxOpsFavoriteRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<UxOpsFavoriteDto> = ApiResponse.ok(service.createFavorite(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/favorites/{id}/status")
  @RequiresPermission("uxops:write:ux")
  @Transactional
  fun updateFavoriteStatus(
    @PathVariable id: UUID,
    @RequestBody req: UxOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<UxOpsFavoriteDto> = ApiResponse.ok(service.updateFavoriteStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("uxops:read:ux")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
