package com.squamed.core.rcmops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.rcmops.service.RcmOpsService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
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
@RequestMapping("/api/v1/rcm-ops")
class RcmOpsController(
  private val service: RcmOpsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/schemes")
  @RequiresPermission("rcmops:read:case")
  @Transactional(readOnly = true)
  fun schemes(): ApiResponse<List<SchemeProgramView>> = ApiResponse.ok(service.schemes())

  @GetMapping("/preauths")
  @RequiresPermission("rcmops:read:case")
  @Transactional(readOnly = true)
  fun preauths(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PreauthView>> = ApiResponse.ok(service.preauths(tenantResolver.pinOrDefault(principal, null), status, patientId))

  @PostMapping("/preauths")
  @RequiresPermission("rcmops:write:case")
  @Transactional
  fun createPreauth(
    @RequestBody request: PreauthCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PreauthView> = ApiResponse.ok(service.createPreauth(tenantResolver.pinOrDefault(principal, null), request, principal.userId))

  @PatchMapping("/preauths/{id}/status")
  @RequiresPermission("rcmops:approve:claim")
  @Transactional
  fun updatePreauthStatus(
    @PathVariable id: UUID,
    @RequestBody request: PreauthStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PreauthView> = ApiResponse.ok(service.updatePreauthStatus(tenantResolver.pinOrDefault(principal, null), id, request, principal.userId))

  @GetMapping("/claims")
  @RequiresPermission("rcmops:read:case")
  @Transactional(readOnly = true)
  fun claims(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClaimView>> = ApiResponse.ok(service.claims(tenantResolver.pinOrDefault(principal, null), status, patientId))

  @PostMapping("/claims")
  @RequiresPermission("rcmops:write:case")
  @Transactional
  fun createClaim(
    @RequestBody request: ClaimCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClaimView> = ApiResponse.ok(service.createClaim(tenantResolver.pinOrDefault(principal, null), request, principal.userId))

  @PatchMapping("/claims/{id}/status")
  @RequiresPermission("rcmops:approve:claim")
  @Transactional
  fun updateClaimStatus(
    @PathVariable id: UUID,
    @RequestBody request: ClaimStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClaimView> = ApiResponse.ok(service.updateClaimStatus(tenantResolver.pinOrDefault(principal, null), id, request, principal.userId))

  @PostMapping("/claims/{id}/settle")
  @RequiresPermission("rcmops:approve:claim")
  @Transactional
  fun settleClaim(
    @PathVariable id: UUID,
    @RequestBody(required = false) request: ClaimSettleRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClaimView> = ApiResponse.ok(service.settleClaim(tenantResolver.pinOrDefault(principal, null), id, request, principal.userId))

  @GetMapping("/appeals")
  @RequiresPermission("rcmops:read:case")
  @Transactional(readOnly = true)
  fun appeals(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "claimId", required = false) claimId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AppealView>> = ApiResponse.ok(service.appeals(tenantResolver.pinOrDefault(principal, null), status, claimId))

  @PostMapping("/appeals")
  @RequiresPermission("rcmops:write:case")
  @Transactional
  fun createAppeal(
    @RequestBody request: AppealCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AppealView> = ApiResponse.ok(service.createAppeal(tenantResolver.pinOrDefault(principal, null), request, principal.userId))

  @PatchMapping("/appeals/{id}/decision")
  @RequiresPermission("rcmops:approve:claim")
  @Transactional
  fun decideAppeal(
    @PathVariable id: UUID,
    @RequestBody request: AppealDecisionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AppealView> = ApiResponse.ok(service.decideAppeal(tenantResolver.pinOrDefault(principal, null), id, request, principal.userId))

  @GetMapping("/ar")
  @RequiresPermission("rcmops:read:case")
  @Transactional(readOnly = true)
  fun arFollowups(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "agingBucket", required = false) agingBucket: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ArFollowupView>> = ApiResponse.ok(service.arFollowups(tenantResolver.pinOrDefault(principal, null), status, agingBucket))

  @PostMapping("/ar")
  @RequiresPermission("rcmops:write:case")
  @Transactional
  fun createAr(
    @RequestBody request: ArCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ArFollowupView> = ApiResponse.ok(service.createAr(tenantResolver.pinOrDefault(principal, null), request, principal.userId))

  @PatchMapping("/ar/{id}/status")
  @RequiresPermission("rcmops:write:case")
  @Transactional
  fun updateArStatus(
    @PathVariable id: UUID,
    @RequestBody request: ArStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ArFollowupView> = ApiResponse.ok(service.updateArStatus(tenantResolver.pinOrDefault(principal, null), id, request, principal.userId))

  @GetMapping("/summary")
  @RequiresPermission("rcmops:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmOpsSummaryView> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
