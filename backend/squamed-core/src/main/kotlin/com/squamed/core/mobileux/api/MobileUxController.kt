package com.squamed.core.mobileux.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.mobileux.service.MobileUxService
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
@RequestMapping("/api/v1/mobile-ux")
class MobileUxController(
  private val service: MobileUxService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/pwa-configs")
  @RequiresPermission("mobileux:read:ux")
  @Transactional(readOnly = true)
  fun pwaConfigs(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MobileUxPwaConfigDto>> = ApiResponse.ok(service.pwaConfigs(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/pwa-configs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("mobileux:write:ux")
  @Transactional
  fun createPwaConfig(
    @RequestBody req: MobileUxPwaConfigRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileUxPwaConfigDto> = ApiResponse.ok(service.createPwaConfig(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/pwa-configs/{id}/status")
  @RequiresPermission("mobileux:write:ux")
  @Transactional
  fun updatePwaConfigStatus(
    @PathVariable id: UUID,
    @RequestBody req: MobileUxStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileUxPwaConfigDto> = ApiResponse.ok(service.updatePwaConfigStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/push-tokens")
  @RequiresPermission("mobileux:read:ux")
  @Transactional(readOnly = true)
  fun pushTokens(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MobileUxPushTokenDto>> = ApiResponse.ok(service.pushTokens(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/push-tokens")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("mobileux:write:ux")
  @Transactional
  fun createPushToken(
    @RequestBody req: MobileUxPushTokenRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileUxPushTokenDto> = ApiResponse.ok(service.createPushToken(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/push-tokens/{id}/status")
  @RequiresPermission("mobileux:write:ux")
  @Transactional
  fun updatePushTokenStatus(
    @PathVariable id: UUID,
    @RequestBody req: MobileUxStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileUxPushTokenDto> = ApiResponse.ok(service.updatePushTokenStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/mobile-sessions")
  @RequiresPermission("mobileux:read:ux")
  @Transactional(readOnly = true)
  fun mobileSessions(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MobileUxMobileSessionDto>> = ApiResponse.ok(service.mobileSessions(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/mobile-sessions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("mobileux:write:ux")
  @Transactional
  fun createMobileSession(
    @RequestBody req: MobileUxMobileSessionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileUxMobileSessionDto> = ApiResponse.ok(service.createMobileSession(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/mobile-sessions/{id}/status")
  @RequiresPermission("mobileux:write:ux")
  @Transactional
  fun updateMobileSessionStatus(
    @PathVariable id: UUID,
    @RequestBody req: MobileUxStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileUxMobileSessionDto> = ApiResponse.ok(service.updateMobileSessionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/sync-batches")
  @RequiresPermission("mobileux:read:ux")
  @Transactional(readOnly = true)
  fun syncBatches(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MobileUxSyncBatchDto>> = ApiResponse.ok(service.syncBatches(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/sync-batches")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("mobileux:write:ux")
  @Transactional
  fun createSyncBatch(
    @RequestBody req: MobileUxSyncBatchRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileUxSyncBatchDto> = ApiResponse.ok(service.createSyncBatch(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/sync-batches/{id}/status")
  @RequiresPermission("mobileux:write:ux")
  @Transactional
  fun updateSyncBatchStatus(
    @PathVariable id: UUID,
    @RequestBody req: MobileUxStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileUxSyncBatchDto> = ApiResponse.ok(service.updateSyncBatchStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/conflicts")
  @RequiresPermission("mobileux:read:ux")
  @Transactional(readOnly = true)
  fun conflicts(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MobileUxConflictDto>> = ApiResponse.ok(service.conflicts(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/conflicts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("mobileux:write:ux")
  @Transactional
  fun createConflict(
    @RequestBody req: MobileUxConflictRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileUxConflictDto> = ApiResponse.ok(service.createConflict(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/conflicts/{id}/status")
  @RequiresPermission("mobileux:write:ux")
  @Transactional
  fun updateConflictStatus(
    @PathVariable id: UUID,
    @RequestBody req: MobileUxStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileUxConflictDto> = ApiResponse.ok(service.updateConflictStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/locale-packs")
  @RequiresPermission("mobileux:read:ux")
  @Transactional(readOnly = true)
  fun localePacks(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MobileUxLocalePackDto>> = ApiResponse.ok(service.localePacks(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/locale-packs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("mobileux:manage:locale")
  @Transactional
  fun createLocalePack(
    @RequestBody req: MobileUxLocalePackRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileUxLocalePackDto> = ApiResponse.ok(service.createLocalePack(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/locale-packs/{id}/status")
  @RequiresPermission("mobileux:manage:locale")
  @Transactional
  fun updateLocalePackStatus(
    @PathVariable id: UUID,
    @RequestBody req: MobileUxStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileUxLocalePackDto> = ApiResponse.ok(service.updateLocalePackStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/translations")
  @RequiresPermission("mobileux:read:ux")
  @Transactional(readOnly = true)
  fun translations(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "localeCode", required = false) localeCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MobileUxTranslationDto>> = ApiResponse.ok(service.translations(tenantResolver.pinOrDefault(principal, null), status, localeCode))

  @PostMapping("/translations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("mobileux:manage:locale")
  @Transactional
  fun createTranslation(
    @RequestBody req: MobileUxTranslationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileUxTranslationDto> = ApiResponse.ok(service.createTranslation(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/translations/{id}/status")
  @RequiresPermission("mobileux:manage:locale")
  @Transactional
  fun updateTranslationStatus(
    @PathVariable id: UUID,
    @RequestBody req: MobileUxStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileUxTranslationDto> = ApiResponse.ok(service.updateTranslationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/accessibility-audits")
  @RequiresPermission("mobileux:read:ux")
  @Transactional(readOnly = true)
  fun accessibilityAudits(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MobileUxAccessibilityAuditDto>> = ApiResponse.ok(service.accessibilityAudits(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/accessibility-audits")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("mobileux:write:ux")
  @Transactional
  fun createAccessibilityAudit(
    @RequestBody req: MobileUxAccessibilityAuditRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileUxAccessibilityAuditDto> = ApiResponse.ok(service.createAccessibilityAudit(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/accessibility-audits/{id}/status")
  @RequiresPermission("mobileux:write:ux")
  @Transactional
  fun updateAccessibilityAuditStatus(
    @PathVariable id: UUID,
    @RequestBody req: MobileUxStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileUxAccessibilityAuditDto> = ApiResponse.ok(service.updateAccessibilityAuditStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/low-literacy")
  @RequiresPermission("mobileux:read:ux")
  @Transactional(readOnly = true)
  fun lowLiteracy(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MobileUxLowLiteracyDto>> = ApiResponse.ok(service.lowLiteracy(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/low-literacy")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("mobileux:write:ux")
  @Transactional
  fun createLowLiteracy(
    @RequestBody req: MobileUxLowLiteracyRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileUxLowLiteracyDto> = ApiResponse.ok(service.createLowLiteracy(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/low-literacy/{id}/status")
  @RequiresPermission("mobileux:write:ux")
  @Transactional
  fun updateLowLiteracyStatus(
    @PathVariable id: UUID,
    @RequestBody req: MobileUxStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileUxLowLiteracyDto> = ApiResponse.ok(service.updateLowLiteracyStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/deep-links")
  @RequiresPermission("mobileux:read:ux")
  @Transactional(readOnly = true)
  fun deepLinks(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MobileUxDeepLinkDto>> = ApiResponse.ok(service.deepLinks(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/deep-links")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("mobileux:write:ux")
  @Transactional
  fun createDeepLink(
    @RequestBody req: MobileUxDeepLinkRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileUxDeepLinkDto> = ApiResponse.ok(service.createDeepLink(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/deep-links/{id}/status")
  @RequiresPermission("mobileux:write:ux")
  @Transactional
  fun updateDeepLinkStatus(
    @PathVariable id: UUID,
    @RequestBody req: MobileUxStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MobileUxDeepLinkDto> = ApiResponse.ok(service.updateDeepLinkStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("mobileux:read:ux")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
