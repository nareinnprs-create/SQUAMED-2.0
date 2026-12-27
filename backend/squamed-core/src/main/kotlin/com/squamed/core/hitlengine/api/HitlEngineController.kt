package com.squamed.core.hitlengine.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.hitlengine.service.HitlEngineService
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
@RequestMapping("/api/v1/hitl-engine")
class HitlEngineController(
  private val service: HitlEngineService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/rules")
  @RequiresPermission("hitlengine:read:routing")
  @Transactional(readOnly = true)
  fun rules(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "domain", required = false) domain: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HitlEngineRuleDto>> = ApiResponse.ok(service.rules(tenantResolver.pinOrDefault(principal, null), status, domain))

  @PostMapping("/rules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hitlengine:manage:rule")
  @Transactional
  fun createRule(
    @RequestBody req: HitlEngineRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HitlEngineRuleDto> = ApiResponse.ok(service.createRule(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PatchMapping("/rules/{id}/status")
  @RequiresPermission("hitlengine:manage:rule")
  @Transactional
  fun updateRuleStatus(
    @PathVariable id: UUID,
    @RequestBody req: HitlEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HitlEngineRuleDto> = ApiResponse.ok(service.updateRuleStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/requests")
  @RequiresPermission("hitlengine:read:routing")
  @Transactional(readOnly = true)
  fun requests(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "domain", required = false) domain: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HitlEngineRequestDto>> = ApiResponse.ok(service.requests(tenantResolver.pinOrDefault(principal, null), status, domain))

  @PostMapping("/requests")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hitlengine:write:routing")
  @Transactional
  fun createRequest(
    @RequestBody req: HitlEngineRequestCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HitlEngineRequestDto> = ApiResponse.ok(service.createRequest(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PatchMapping("/requests/{id}/status")
  @RequiresPermission("hitlengine:write:routing")
  @Transactional
  fun updateRequestStatus(
    @PathVariable id: UUID,
    @RequestBody req: HitlEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HitlEngineRequestDto> = ApiResponse.ok(service.updateRequestStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/steps")
  @RequiresPermission("hitlengine:read:routing")
  @Transactional(readOnly = true)
  fun steps(
    @RequestParam(name = "requestId", required = false) requestId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HitlEngineStepDto>> = ApiResponse.ok(service.steps(tenantResolver.pinOrDefault(principal, null), requestId, status))

  @PostMapping("/steps")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hitlengine:write:routing")
  @Transactional
  fun createStep(
    @RequestBody req: HitlEngineStepCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HitlEngineStepDto> = ApiResponse.ok(service.createStep(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PatchMapping("/steps/{id}/status")
  @RequiresPermission("hitlengine:write:routing")
  @Transactional
  fun updateStepStatus(
    @PathVariable id: UUID,
    @RequestBody req: HitlEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HitlEngineStepDto> = ApiResponse.ok(service.updateStepStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/delegations")
  @RequiresPermission("hitlengine:read:routing")
  @Transactional(readOnly = true)
  fun delegations(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HitlEngineDelegationDto>> = ApiResponse.ok(service.delegations(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/delegations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hitlengine:write:routing")
  @Transactional
  fun createDelegation(
    @RequestBody req: HitlEngineDelegationCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HitlEngineDelegationDto> = ApiResponse.ok(service.createDelegation(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/delegations/{id}/status")
  @RequiresPermission("hitlengine:write:routing")
  @Transactional
  fun updateDelegationStatus(
    @PathVariable id: UUID,
    @RequestBody req: HitlEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HitlEngineDelegationDto> = ApiResponse.ok(service.updateDelegationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/breaches")
  @RequiresPermission("hitlengine:read:routing")
  @Transactional(readOnly = true)
  fun breaches(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HitlEngineBreachDto>> = ApiResponse.ok(service.breaches(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/breaches")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hitlengine:write:routing")
  @Transactional
  fun createBreach(
    @RequestBody req: HitlEngineBreachCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HitlEngineBreachDto> = ApiResponse.ok(service.createBreach(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PatchMapping("/breaches/{id}/status")
  @RequiresPermission("hitlengine:write:routing")
  @Transactional
  fun updateBreachStatus(
    @PathVariable id: UUID,
    @RequestBody req: HitlEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HitlEngineBreachDto> = ApiResponse.ok(service.updateBreachStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/audit")
  @RequiresPermission("hitlengine:read:routing")
  @Transactional(readOnly = true)
  fun audit(
    @RequestParam(name = "requestId", required = false) requestId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HitlEngineAuditDto>> = ApiResponse.ok(service.audit(tenantResolver.pinOrDefault(principal, null), requestId))

  @GetMapping("/summary")
  @RequiresPermission("hitlengine:read:routing")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
