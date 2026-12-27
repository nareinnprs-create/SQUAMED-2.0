package com.squamed.core.abacengine.api

import com.squamed.core.abacengine.service.AbacEngineService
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
@RequestMapping("/api/v1/abac-engine")
class AbacEngineController(
  private val service: AbacEngineService,
  private val tenantResolver: TenantResolver,
) {
  // --- Policies ------------------------------------------------------------
  @GetMapping("/policies")
  @RequiresPermission("abacengine:read:abac")
  @Transactional(readOnly = true)
  fun policies(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "roleCode", required = false) roleCode: String?,
    @RequestParam(name = "resourceType", required = false) resourceType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AbacEnginePolicyDto>> = ApiResponse.ok(service.policies(tenantResolver.pinOrDefault(principal, null), status, roleCode, resourceType))

  @PostMapping("/policies")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("abacengine:write:abac")
  @Transactional
  fun createPolicy(
    @RequestBody req: AbacEnginePolicyRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AbacEnginePolicyDto> = ApiResponse.ok(service.createPolicy(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/policies/{id}/status")
  @RequiresPermission("abacengine:write:abac")
  @Transactional
  fun updatePolicyStatus(
    @PathVariable id: UUID,
    @RequestBody req: AbacEnginePolicyStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AbacEnginePolicyDto> = ApiResponse.ok(service.updatePolicyStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Scope assignments ---------------------------------------------------
  @GetMapping("/assignments")
  @RequiresPermission("abacengine:read:abac")
  @Transactional(readOnly = true)
  fun assignments(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "userId", required = false) userId: UUID?,
    @RequestParam(name = "roleCode", required = false) roleCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AbacEngineScopeAssignmentDto>> =
    ApiResponse.ok(service.assignments(tenantResolver.pinOrDefault(principal, null), status, userId, roleCode))

  @PostMapping("/assignments")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("abacengine:write:abac")
  @Transactional
  fun createAssignment(
    @RequestBody req: AbacEngineScopeAssignmentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AbacEngineScopeAssignmentDto> = ApiResponse.ok(service.createAssignment(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/assignments/{id}/status")
  @RequiresPermission("abacengine:write:abac")
  @Transactional
  fun updateAssignmentStatus(
    @PathVariable id: UUID,
    @RequestBody req: AbacEngineScopeAssignmentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AbacEngineScopeAssignmentDto> = ApiResponse.ok(service.updateAssignmentStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Access checks & evaluation ------------------------------------------
  @GetMapping("/checks")
  @RequiresPermission("abacengine:read:abac")
  @Transactional(readOnly = true)
  fun checks(
    @RequestParam(name = "decision", required = false) decision: String?,
    @RequestParam(name = "userId", required = false) userId: UUID?,
    @RequestParam(name = "resourceType", required = false) resourceType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AbacEngineAccessCheckDto>> = ApiResponse.ok(service.checks(tenantResolver.pinOrDefault(principal, null), decision, userId, resourceType))

  @PostMapping("/checks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("abacengine:write:abac")
  @Transactional
  fun createCheck(
    @RequestBody req: AbacEngineEvaluateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AbacEngineAccessCheckDto> = ApiResponse.ok(service.evaluate(tenantResolver.pinOrDefault(principal, null), req))

  @PostMapping("/evaluate")
  @RequiresPermission("abacengine:write:abac")
  @Transactional
  fun evaluate(
    @RequestBody req: AbacEngineEvaluateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AbacEngineAccessCheckDto> = ApiResponse.ok(service.evaluate(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("abacengine:read:abac")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))

  // --- Break-glass grants --------------------------------------------------
  @GetMapping("/break-glass")
  @RequiresPermission("abacengine:read:abac")
  @Transactional(readOnly = true)
  fun breakGlassGrants(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "userId", required = false) userId: UUID?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AbacEngineBreakGlassGrantDto>> =
    ApiResponse.ok(service.breakGlassGrants(tenantResolver.pinOrDefault(principal, null), status, userId, patientId))

  @PostMapping("/break-glass")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("abacengine:manage:breakglass")
  @Transactional
  fun createBreakGlass(
    @RequestBody req: AbacEngineBreakGlassRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AbacEngineBreakGlassGrantDto> = ApiResponse.ok(service.createBreakGlass(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/break-glass/{id}/status")
  @RequiresPermission("abacengine:manage:breakglass")
  @Transactional
  fun updateBreakGlassStatus(
    @PathVariable id: UUID,
    @RequestBody req: AbacEngineBreakGlassStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AbacEngineBreakGlassGrantDto> = ApiResponse.ok(service.updateBreakGlassStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Break-glass reviews -------------------------------------------------
  @GetMapping("/break-glass-reviews")
  @RequiresPermission("abacengine:read:abac")
  @Transactional(readOnly = true)
  fun breakGlassReviews(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "grantId", required = false) grantId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AbacEngineBreakGlassReviewDto>> = ApiResponse.ok(service.breakGlassReviews(tenantResolver.pinOrDefault(principal, null), status, grantId))

  @PostMapping("/break-glass-reviews")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("abacengine:manage:breakglass")
  @Transactional
  fun createBreakGlassReview(
    @RequestBody req: AbacEngineBreakGlassReviewRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AbacEngineBreakGlassReviewDto> = ApiResponse.ok(service.createBreakGlassReview(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/break-glass-reviews/{id}/status")
  @RequiresPermission("abacengine:manage:breakglass")
  @Transactional
  fun updateBreakGlassReviewStatus(
    @PathVariable id: UUID,
    @RequestBody req: AbacEngineBreakGlassReviewStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AbacEngineBreakGlassReviewDto> = ApiResponse.ok(service.updateBreakGlassReviewStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Session policies ----------------------------------------------------
  @GetMapping("/session-policies")
  @RequiresPermission("abacengine:read:abac")
  @Transactional(readOnly = true)
  fun sessionPolicies(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "roleCode", required = false) roleCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AbacEngineSessionPolicyDto>> = ApiResponse.ok(service.sessionPolicies(tenantResolver.pinOrDefault(principal, null), status, roleCode))

  @PostMapping("/session-policies")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("abacengine:write:abac")
  @Transactional
  fun createSessionPolicy(
    @RequestBody req: AbacEngineSessionPolicyRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AbacEngineSessionPolicyDto> = ApiResponse.ok(service.createSessionPolicy(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/session-policies/{id}/status")
  @RequiresPermission("abacengine:write:abac")
  @Transactional
  fun updateSessionPolicyStatus(
    @PathVariable id: UUID,
    @RequestBody req: AbacEngineSessionPolicyStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AbacEngineSessionPolicyDto> = ApiResponse.ok(service.updateSessionPolicyStatus(id, tenantResolver.pinOrDefault(principal, null), req))
}
