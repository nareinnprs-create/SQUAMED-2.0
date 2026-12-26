package com.squamed.core.localeplus.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.localeplus.service.LocalePlusService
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
@RequestMapping("/api/v1/locales-plus")
class LocalePlusController(
  private val service: LocalePlusService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/locales")
  @RequiresPermission("localeplus:read:locale")
  @Transactional(readOnly = true)
  fun locales(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "localeCode", required = false) localeCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LocalePlusLocaleDto>> = ApiResponse.ok(service.locales(tenantResolver.pinOrDefault(principal, null), status, localeCode))

  @PostMapping("/locales")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("localeplus:write:locale")
  @Transactional
  fun createLocale(
    @RequestBody req: LocalePlusLocaleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LocalePlusLocaleDto> = ApiResponse.ok(service.createLocale(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/locales/{id}/status")
  @RequiresPermission("localeplus:write:locale")
  @Transactional
  fun updateLocaleStatus(
    @PathVariable id: UUID,
    @RequestBody req: LocalePlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LocalePlusLocaleDto> = ApiResponse.ok(service.updateLocaleStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/bundles")
  @RequiresPermission("localeplus:read:locale")
  @Transactional(readOnly = true)
  fun bundles(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "localeCode", required = false) localeCode: String?,
    @RequestParam(name = "namespace", required = false) namespace: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LocalePlusBundleDto>> = ApiResponse.ok(service.bundles(tenantResolver.pinOrDefault(principal, null), status, localeCode, namespace))

  @PostMapping("/bundles")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("localeplus:manage:bundle")
  @Transactional
  fun createBundle(
    @RequestBody req: LocalePlusBundleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LocalePlusBundleDto> = ApiResponse.ok(service.createBundle(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/bundles/{id}/status")
  @RequiresPermission("localeplus:manage:bundle")
  @Transactional
  fun updateBundleStatus(
    @PathVariable id: UUID,
    @RequestBody req: LocalePlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LocalePlusBundleDto> = ApiResponse.ok(service.updateBundleStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/a11y-rules")
  @RequiresPermission("localeplus:read:locale")
  @Transactional(readOnly = true)
  fun a11yRules(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "standard", required = false) standard: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LocalePlusA11yRuleDto>> = ApiResponse.ok(service.a11yRules(tenantResolver.pinOrDefault(principal, null), status, standard))

  @PostMapping("/a11y-rules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("localeplus:write:locale")
  @Transactional
  fun createA11yRule(
    @RequestBody req: LocalePlusA11yRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LocalePlusA11yRuleDto> = ApiResponse.ok(service.createA11yRule(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/a11y-rules/{id}/status")
  @RequiresPermission("localeplus:write:locale")
  @Transactional
  fun updateA11yRuleStatus(
    @PathVariable id: UUID,
    @RequestBody req: LocalePlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LocalePlusA11yRuleDto> = ApiResponse.ok(service.updateA11yRuleStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/a11y-fixes")
  @RequiresPermission("localeplus:read:locale")
  @Transactional(readOnly = true)
  fun a11yFixes(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "pageRef", required = false) pageRef: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LocalePlusA11yFixDto>> = ApiResponse.ok(service.a11yFixes(tenantResolver.pinOrDefault(principal, null), status, pageRef))

  @PostMapping("/a11y-fixes")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("localeplus:write:locale")
  @Transactional
  fun createA11yFix(
    @RequestBody req: LocalePlusA11yFixRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LocalePlusA11yFixDto> = ApiResponse.ok(service.createA11yFix(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/a11y-fixes/{id}/status")
  @RequiresPermission("localeplus:write:locale")
  @Transactional
  fun updateA11yFixStatus(
    @PathVariable id: UUID,
    @RequestBody req: LocalePlusA11yFixStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LocalePlusA11yFixDto> = ApiResponse.ok(service.updateA11yFixStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/low-literacy")
  @RequiresPermission("localeplus:read:locale")
  @Transactional(readOnly = true)
  fun lowLiteracyAssets(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "localeCode", required = false) localeCode: String?,
    @RequestParam(name = "topic", required = false) topic: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LocalePlusLowLiteracyDto>> =
    ApiResponse.ok(service.lowLiteracyAssets(tenantResolver.pinOrDefault(principal, null), status, localeCode, topic))

  @PostMapping("/low-literacy")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("localeplus:write:locale")
  @Transactional
  fun createLowLiteracyAsset(
    @RequestBody req: LocalePlusLowLiteracyRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LocalePlusLowLiteracyDto> = ApiResponse.ok(service.createLowLiteracyAsset(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/low-literacy/{id}/status")
  @RequiresPermission("localeplus:write:locale")
  @Transactional
  fun updateLowLiteracyStatus(
    @PathVariable id: UUID,
    @RequestBody req: LocalePlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LocalePlusLowLiteracyDto> = ApiResponse.ok(service.updateLowLiteracyStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/language-prefs")
  @RequiresPermission("localeplus:read:locale")
  @Transactional(readOnly = true)
  fun languagePrefs(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "userId", required = false) userId: UUID?,
    @RequestParam(name = "localeCode", required = false) localeCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LocalePlusLanguagePrefDto>> =
    ApiResponse.ok(service.languagePrefs(tenantResolver.pinOrDefault(principal, null), status, userId, localeCode))

  @PostMapping("/language-prefs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("localeplus:write:locale")
  @Transactional
  fun createLanguagePref(
    @RequestBody req: LocalePlusLanguagePrefRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LocalePlusLanguagePrefDto> = ApiResponse.ok(service.createLanguagePref(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/language-prefs/{id}/status")
  @RequiresPermission("localeplus:write:locale")
  @Transactional
  fun updateLanguagePrefStatus(
    @PathVariable id: UUID,
    @RequestBody req: LocalePlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LocalePlusLanguagePrefDto> = ApiResponse.ok(service.updateLanguagePrefStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("localeplus:read:locale")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
