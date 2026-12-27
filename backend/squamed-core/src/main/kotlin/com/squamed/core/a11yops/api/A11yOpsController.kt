package com.squamed.core.a11yops.api

import com.squamed.core.a11yops.service.A11yOpsService
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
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
@RequestMapping("/api/v1/a11y-ops")
class A11yOpsController(
  private val service: A11yOpsService,
  private val tenantResolver: TenantResolver,
) {
  // --- Preferences ---------------------------------------------------------
  @GetMapping("/preferences")
  @RequiresPermission("a11yops:read:a11y")
  @Transactional(readOnly = true)
  fun preferences(
    @RequestParam(name = "userId", required = false) userId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<A11yOpsPreferenceDto>> = ApiResponse.ok(service.preferences(tenantResolver.pinOrDefault(principal, null), userId, status))

  @PostMapping("/preferences")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("a11yops:write:a11y")
  @Transactional
  fun savePreference(
    @RequestBody req: A11yOpsPreferenceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<A11yOpsPreferenceDto> = ApiResponse.ok(service.savePreference(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/preferences/{id}/status")
  @RequiresPermission("a11yops:write:a11y")
  @Transactional
  fun updatePreferenceStatus(
    @PathVariable id: UUID,
    @RequestBody req: A11yOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<A11yOpsPreferenceDto> = ApiResponse.ok(service.updatePreferenceStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Issues --------------------------------------------------------------
  @GetMapping("/issues")
  @RequiresPermission("a11yops:read:a11y")
  @Transactional(readOnly = true)
  fun issues(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "pageRef", required = false) pageRef: String?,
    @RequestParam(name = "severity", required = false) severity: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<A11yOpsIssueDto>> = ApiResponse.ok(service.issues(tenantResolver.pinOrDefault(principal, null), status, pageRef, severity))

  @PostMapping("/issues")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("a11yops:manage:audit")
  @Transactional
  fun createIssue(
    @RequestBody req: A11yOpsIssueRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<A11yOpsIssueDto> = ApiResponse.ok(service.createIssue(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/issues/{id}/status")
  @RequiresPermission("a11yops:manage:audit")
  @Transactional
  fun updateIssueStatus(
    @PathVariable id: UUID,
    @RequestBody req: A11yOpsIssueStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<A11yOpsIssueDto> = ApiResponse.ok(service.updateIssueStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Shortcuts -----------------------------------------------------------
  @GetMapping("/shortcuts")
  @RequiresPermission("a11yops:read:a11y")
  @Transactional(readOnly = true)
  fun shortcuts(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "roleScope", required = false) roleScope: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<A11yOpsShortcutDto>> = ApiResponse.ok(service.shortcuts(tenantResolver.pinOrDefault(principal, null), status, roleScope))

  @PostMapping("/shortcuts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("a11yops:write:a11y")
  @Transactional
  fun createShortcut(
    @RequestBody req: A11yOpsShortcutRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<A11yOpsShortcutDto> = ApiResponse.ok(service.createShortcut(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/shortcuts/{id}/status")
  @RequiresPermission("a11yops:write:a11y")
  @Transactional
  fun updateShortcutStatus(
    @PathVariable id: UUID,
    @RequestBody req: A11yOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<A11yOpsShortcutDto> = ApiResponse.ok(service.updateShortcutStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Focus order rules ---------------------------------------------------
  @GetMapping("/focus-rules")
  @RequiresPermission("a11yops:read:a11y")
  @Transactional(readOnly = true)
  fun focusRules(
    @RequestParam(name = "pageRef", required = false) pageRef: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<A11yOpsFocusRuleDto>> = ApiResponse.ok(service.focusRules(tenantResolver.pinOrDefault(principal, null), pageRef, status))

  @PostMapping("/focus-rules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("a11yops:write:a11y")
  @Transactional
  fun createFocusRule(
    @RequestBody req: A11yOpsFocusRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<A11yOpsFocusRuleDto> = ApiResponse.ok(service.createFocusRule(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/focus-rules/{id}/status")
  @RequiresPermission("a11yops:write:a11y")
  @Transactional
  fun updateFocusRuleStatus(
    @PathVariable id: UUID,
    @RequestBody req: A11yOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<A11yOpsFocusRuleDto> = ApiResponse.ok(service.updateFocusRuleStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Screen reader labels ------------------------------------------------
  @GetMapping("/sr-labels")
  @RequiresPermission("a11yops:read:a11y")
  @Transactional(readOnly = true)
  fun screenReaderLabels(
    @RequestParam(name = "pageRef", required = false) pageRef: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<A11yOpsScreenReaderLabelDto>> = ApiResponse.ok(service.screenReaderLabels(tenantResolver.pinOrDefault(principal, null), pageRef, status))

  @PostMapping("/sr-labels")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("a11yops:write:a11y")
  @Transactional
  fun createScreenReaderLabel(
    @RequestBody req: A11yOpsScreenReaderLabelRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<A11yOpsScreenReaderLabelDto> = ApiResponse.ok(service.createScreenReaderLabel(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/sr-labels/{id}/status")
  @RequiresPermission("a11yops:write:a11y")
  @Transactional
  fun updateScreenReaderLabelStatus(
    @PathVariable id: UUID,
    @RequestBody req: A11yOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<A11yOpsScreenReaderLabelDto> = ApiResponse.ok(service.updateScreenReaderLabelStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Contrast themes -----------------------------------------------------
  @GetMapping("/themes")
  @RequiresPermission("a11yops:read:a11y")
  @Transactional(readOnly = true)
  fun contrastThemes(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<A11yOpsContrastThemeDto>> = ApiResponse.ok(service.contrastThemes(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/themes")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("a11yops:write:a11y")
  @Transactional
  fun createContrastTheme(
    @RequestBody req: A11yOpsContrastThemeRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<A11yOpsContrastThemeDto> = ApiResponse.ok(service.createContrastTheme(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/themes/{id}/status")
  @RequiresPermission("a11yops:write:a11y")
  @Transactional
  fun updateContrastThemeStatus(
    @PathVariable id: UUID,
    @RequestBody req: A11yOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<A11yOpsContrastThemeDto> = ApiResponse.ok(service.updateContrastThemeStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("a11yops:read:a11y")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
