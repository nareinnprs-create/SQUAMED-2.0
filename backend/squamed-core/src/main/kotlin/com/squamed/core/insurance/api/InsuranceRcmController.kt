package com.squamed.core.insurance.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.insurance.service.ArFollowUpView
import com.squamed.core.insurance.service.ClaimScrubRunView
import com.squamed.core.insurance.service.DenialWorkItemView
import com.squamed.core.insurance.service.RcmInsuranceService
import com.squamed.core.insurance.service.RemittanceBatchView
import com.squamed.core.insurance.service.ScrubWorkItemView
import com.squamed.core.insurance.service.SettlementReconView
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1")
class InsuranceRcmController(
  private val service: RcmInsuranceService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/insurance/schemes")
  @RequiresPermission("insurance:read:claim")
  fun schemes(): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.payerSchemes())

  // -- M17 claim scrubbing --

  @PostMapping("/claims/{id}/scrub")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("insurance:manage:rcm")
  @Transactional
  fun scrubClaim(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClaimScrubRunView> =
    ApiResponse.ok(
      service.scrubClaim(
        tenantResolver.pinOrDefault(principal, null),
        id,
        principal.userId,
      ),
    )

  @GetMapping("/claims/{id}/scrub")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun latestScrub(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClaimScrubRunView?> =
    ApiResponse.ok(
      service.latestScrub(
        tenantResolver.pinOrDefault(principal, null),
        id,
      ),
    )

  @GetMapping("/claims/scrub/worklist")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun scrubWorklist(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ScrubWorkItemView>> =
    ApiResponse.ok(
      service.scrubWorklist(
        tenantResolver.pinOrDefault(principal, null),
        status,
      ),
    )

  // -- M17 denial worklist --

  @GetMapping("/insurance/denials/worklist")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun denialWorklist(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DenialWorkItemView>> =
    ApiResponse.ok(
      service.denialWorklist(
        tenantResolver.pinOrDefault(principal, null),
        status,
      ),
    )

  @PostMapping("/insurance/denials/{id}/assign")
  @RequiresPermission("insurance:manage:rcm")
  @Transactional
  fun assignDenial(
    @PathVariable id: UUID,
    @RequestBody request: DenialAssignRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DenialWorkItemView> =
    ApiResponse.ok(
      service.assignDenial(
        tenantResolver.pinOrDefault(principal, null),
        id,
        request,
        principal.userId,
      ),
    )

  @PostMapping("/insurance/denials/{id}/resolve")
  @RequiresPermission("insurance:manage:rcm")
  @Transactional
  fun resolveDenial(
    @PathVariable id: UUID,
    @RequestBody request: DenialResolveRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DenialWorkItemView> =
    ApiResponse.ok(
      service.resolveDenial(
        tenantResolver.pinOrDefault(principal, null),
        id,
        request,
        principal.userId,
      ),
    )

  // -- M17 AR follow-up --

  @GetMapping("/insurance/ar-follow-ups")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun listArFollowUps(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ArFollowUpView>> =
    ApiResponse.ok(
      service.listArFollowUps(
        tenantResolver.pinOrDefault(principal, null),
        status,
      ),
    )

  @PostMapping("/insurance/ar-follow-ups")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("insurance:manage:rcm")
  @Transactional
  fun createArFollowUp(
    @RequestBody request: ArFollowUpRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ArFollowUpView> =
    ApiResponse.ok(
      service.createArFollowUp(
        tenantResolver.pinOrDefault(principal, request.hospitalId),
        request,
        principal.userId,
      ),
    )

  @PostMapping("/insurance/ar-follow-ups/{id}/activity")
  @RequiresPermission("insurance:manage:rcm")
  @Transactional
  fun recordArActivity(
    @PathVariable id: UUID,
    @RequestBody request: ArFollowUpActivityRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ArFollowUpView> =
    ApiResponse.ok(
      service.recordArActivity(
        tenantResolver.pinOrDefault(principal, null),
        id,
        request,
        principal.userId,
      ),
    )

  // -- M17 remittance / EOB posting --

  @GetMapping("/insurance/remittances")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun listRemittances(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RemittanceBatchView>> = ApiResponse.ok(service.listRemittances(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/insurance/remittances/{id}")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun remittance(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RemittanceBatchView> =
    ApiResponse.ok(
      service.remittance(
        tenantResolver.pinOrDefault(principal, null),
        id,
      ),
    )

  @PostMapping("/insurance/remittances")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("insurance:manage:rcm")
  @Transactional
  fun createRemittance(
    @RequestBody request: RemittanceCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RemittanceBatchView> =
    ApiResponse.ok(
      service.createRemittance(
        tenantResolver.pinOrDefault(principal, request.hospitalId),
        request,
        principal.userId,
      ),
    )

  @PostMapping("/insurance/remittances/{id}/post")
  @RequiresPermission("insurance:manage:rcm")
  @Transactional
  fun postRemittance(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RemittanceBatchView> =
    ApiResponse.ok(
      service.postRemittance(
        tenantResolver.pinOrDefault(principal, null),
        id,
        principal.userId,
      ),
    )

  // -- M17 settlement reconciliation --

  @GetMapping("/insurance/settlements/reconcile")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun settlementRecons(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SettlementReconView>> = ApiResponse.ok(service.settlementRecons(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/insurance/settlements/reconcile")
  @RequiresPermission("insurance:manage:rcm")
  @Transactional
  fun reconcileSettlements(
    @RequestBody request: SettlementReconRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SettlementReconView> =
    ApiResponse.ok(
      service.reconcileSettlements(
        tenantResolver.pinOrDefault(principal, request.hospitalId),
        request,
        principal.userId,
      ),
    )
}
