package com.squamed.core.mobileshell.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.mobileshell.service.MobileShellService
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
@RequestMapping("/api/v1/mobile-shell")
class MobileShellController(
  private val service: MobileShellService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/configs")
  @RequiresPermission("mobileshell:read:shell")
  @Transactional(readOnly = true)
  fun configs(
    @RequestParam(name = "audience", required = false) audience: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MobileShellConfigDto>> = ApiResponse.ok(service.configs(tenantResolver.pinOrDefault(principal, null), audience, status))

  @PostMapping("/configs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("mobileshell:manage:config")
  @Transactional
  fun createConfig(
    @RequestBody req: MobileShellConfigRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileShellConfigDto> = ApiResponse.ok(service.createConfig(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/configs/{id}/status")
  @RequiresPermission("mobileshell:manage:config")
  @Transactional
  fun updateConfigStatus(
    @PathVariable id: UUID,
    @RequestBody req: MobileShellStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileShellConfigDto> = ApiResponse.ok(service.updateConfigStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/nav-items")
  @RequiresPermission("mobileshell:read:shell")
  @Transactional(readOnly = true)
  fun navItems(
    @RequestParam(name = "shellId", required = false) shellId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "roleScope", required = false) roleScope: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MobileShellNavItemDto>> = ApiResponse.ok(service.navItems(tenantResolver.pinOrDefault(principal, null), shellId, status, roleScope))

  @PostMapping("/nav-items")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("mobileshell:write:shell")
  @Transactional
  fun createNavItem(
    @RequestBody req: MobileShellNavItemRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileShellNavItemDto> = ApiResponse.ok(service.createNavItem(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/nav-items/{id}/status")
  @RequiresPermission("mobileshell:write:shell")
  @Transactional
  fun updateNavItemStatus(
    @PathVariable id: UUID,
    @RequestBody req: MobileShellStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileShellNavItemDto> = ApiResponse.ok(service.updateNavItemStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/cache-manifests")
  @RequiresPermission("mobileshell:read:shell")
  @Transactional(readOnly = true)
  fun cacheManifests(
    @RequestParam(name = "shellId", required = false) shellId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "cacheStrategy", required = false) cacheStrategy: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MobileShellCacheManifestDto>> =
    ApiResponse.ok(service.cacheManifests(tenantResolver.pinOrDefault(principal, null), shellId, status, cacheStrategy))

  @PostMapping("/cache-manifests")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("mobileshell:write:shell")
  @Transactional
  fun createCacheManifest(
    @RequestBody req: MobileShellCacheManifestRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileShellCacheManifestDto> = ApiResponse.ok(service.createCacheManifest(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/cache-manifests/{id}/status")
  @RequiresPermission("mobileshell:write:shell")
  @Transactional
  fun updateCacheManifestStatus(
    @PathVariable id: UUID,
    @RequestBody req: MobileShellStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileShellCacheManifestDto> = ApiResponse.ok(service.updateCacheManifestStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/install-prompts")
  @RequiresPermission("mobileshell:read:shell")
  @Transactional(readOnly = true)
  fun installPrompts(
    @RequestParam(name = "platform", required = false) platform: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MobileShellInstallPromptDto>> = ApiResponse.ok(service.installPrompts(tenantResolver.pinOrDefault(principal, null), platform, status))

  @PostMapping("/install-prompts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("mobileshell:write:shell")
  @Transactional
  fun createInstallPrompt(
    @RequestBody req: MobileShellInstallPromptRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileShellInstallPromptDto> = ApiResponse.ok(service.createInstallPrompt(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/install-prompts/{id}/status")
  @RequiresPermission("mobileshell:write:shell")
  @Transactional
  fun updateInstallPromptStatus(
    @PathVariable id: UUID,
    @RequestBody req: MobileShellStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileShellInstallPromptDto> = ApiResponse.ok(service.updateInstallPromptStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/push-registrations")
  @RequiresPermission("mobileshell:read:shell")
  @Transactional(readOnly = true)
  fun pushRegistrations(
    @RequestParam(name = "userId", required = false) userId: UUID?,
    @RequestParam(name = "platform", required = false) platform: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MobileShellPushRegistrationDto>> =
    ApiResponse.ok(service.pushRegistrations(tenantResolver.pinOrDefault(principal, null), userId, platform, status))

  @PostMapping("/push-registrations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("mobileshell:write:shell")
  @Transactional
  fun createPushRegistration(
    @RequestBody req: MobileShellPushRegistrationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileShellPushRegistrationDto> = ApiResponse.ok(service.createPushRegistration(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/push-registrations/{id}/status")
  @RequiresPermission("mobileshell:write:shell")
  @Transactional
  fun updatePushRegistrationStatus(
    @PathVariable id: UUID,
    @RequestBody req: MobileShellStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileShellPushRegistrationDto> = ApiResponse.ok(service.updatePushRegistrationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/themes")
  @RequiresPermission("mobileshell:read:shell")
  @Transactional(readOnly = true)
  fun themes(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MobileShellThemeDto>> = ApiResponse.ok(service.themes(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/themes")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("mobileshell:write:shell")
  @Transactional
  fun createTheme(
    @RequestBody req: MobileShellThemeRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileShellThemeDto> = ApiResponse.ok(service.createTheme(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/themes/{id}/status")
  @RequiresPermission("mobileshell:write:shell")
  @Transactional
  fun updateThemeStatus(
    @PathVariable id: UUID,
    @RequestBody req: MobileShellStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileShellThemeDto> = ApiResponse.ok(service.updateThemeStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("mobileshell:read:shell")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
