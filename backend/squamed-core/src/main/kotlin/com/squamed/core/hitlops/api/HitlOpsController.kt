package com.squamed.core.hitlops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.hitlops.service.HitlOpsService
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
@RequestMapping("/api/v1/hitl")
class HitlOpsController(
  private val service: HitlOpsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/requests")
  @RequiresPermission("hitlops:read:approval")
  @Transactional(readOnly = true)
  fun requests(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "domain", required = false) domain: String?,
    @RequestParam(name = "assigneeRole", required = false) assigneeRole: String?,
    @RequestParam(name = "priority", required = false) priority: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HitlApprovalRequestDto>> =
    ApiResponse.ok(
      service.requests(
        tenantResolver.pinOrDefault(principal, null),
        status,
        domain,
        assigneeRole,
        priority,
      ),
    )

  @PostMapping("/requests")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hitlops:write:approval")
  @Transactional
  fun createRequest(
    @RequestBody req: HitlCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HitlApprovalRequestDto> = ApiResponse.ok(service.createRequest(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/requests/{id}")
  @RequiresPermission("hitlops:read:approval")
  @Transactional(readOnly = true)
  fun getRequest(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HitlApprovalRequestDto> = ApiResponse.ok(service.getRequest(id, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/requests/{id}/approve")
  @RequiresPermission("hitlops:write:approval")
  @Transactional
  fun approve(
    @PathVariable id: UUID,
    @RequestBody(required = false) req: HitlDecisionRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HitlApprovalRequestDto> = ApiResponse.ok(service.approve(id, tenantResolver.pinOrDefault(principal, null), req ?: HitlDecisionRequest()))

  @PostMapping("/requests/{id}/reject")
  @RequiresPermission("hitlops:write:approval")
  @Transactional
  fun reject(
    @PathVariable id: UUID,
    @RequestBody(required = false) req: HitlDecisionRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HitlApprovalRequestDto> = ApiResponse.ok(service.reject(id, tenantResolver.pinOrDefault(principal, null), req ?: HitlDecisionRequest()))

  @PostMapping("/requests/{id}/escalate")
  @RequiresPermission("hitlops:write:approval")
  @Transactional
  fun escalate(
    @PathVariable id: UUID,
    @RequestBody req: HitlEscalateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HitlApprovalRequestDto> = ApiResponse.ok(service.escalate(id, tenantResolver.pinOrDefault(principal, null), req))

  @PostMapping("/requests/{id}/delegate")
  @RequiresPermission("hitlops:write:approval")
  @Transactional
  fun delegate(
    @PathVariable id: UUID,
    @RequestBody req: HitlDelegateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HitlApprovalDelegationDto> = ApiResponse.ok(service.delegate(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/rules")
  @RequiresPermission("hitlops:read:approval")
  @Transactional(readOnly = true)
  fun rules(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HitlApprovalRuleDto>> = ApiResponse.ok(service.rules(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/rules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hitlops:manage:rule")
  @Transactional
  fun createRule(
    @RequestBody req: HitlCreateRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HitlApprovalRuleDto> = ApiResponse.ok(service.createRule(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/rules/{id}/toggle")
  @RequiresPermission("hitlops:manage:rule")
  @Transactional
  fun toggleRule(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HitlApprovalRuleDto> = ApiResponse.ok(service.toggleRule(id, tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/delegations")
  @RequiresPermission("hitlops:read:approval")
  @Transactional(readOnly = true)
  fun delegations(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HitlApprovalDelegationDto>> = ApiResponse.ok(service.delegations(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/audit")
  @RequiresPermission("hitlops:read:approval")
  @Transactional(readOnly = true)
  fun audit(
    @RequestParam(name = "requestId", required = false) requestId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HitlActionLogDto>> = ApiResponse.ok(service.audit(tenantResolver.pinOrDefault(principal, null), requestId))

  @GetMapping("/summary")
  @RequiresPermission("hitlops:read:approval")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
