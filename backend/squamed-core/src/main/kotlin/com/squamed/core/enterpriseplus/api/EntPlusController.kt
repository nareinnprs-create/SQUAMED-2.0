package com.squamed.core.enterpriseplus.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.enterpriseplus.service.EntPlusService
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
@RequestMapping("/api/v1/enterprise-plus")
class EntPlusController(
  private val service: EntPlusService,
  private val tenantResolver: TenantResolver,
) {
  // --- Shared services -----------------------------------------------------
  @GetMapping("/shared-services")
  @RequiresPermission("enterpriseplus:read:ops")
  @Transactional(readOnly = true)
  fun sharedServices(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "groupId", required = false) groupId: UUID?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EntPlusSharedServiceDto>> = ApiResponse.ok(service.sharedServices(status, groupId, tenantResolver.pin(principal, hospitalId)))

  @PostMapping("/shared-services")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("enterpriseplus:write:ops")
  @Transactional
  fun createSharedService(
    @RequestBody req: EntPlusSharedServiceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntPlusSharedServiceDto> =
    ApiResponse.ok(
      service.createSharedService(
        req.copy(hospitalId = tenantResolver.pin(principal, req.hospitalId)),
        tenantResolver.pin(principal, req.hospitalId),
        principal.userId,
      ),
    )

  @PatchMapping("/shared-services/{id}/status")
  @RequiresPermission("enterpriseplus:write:ops")
  @Transactional
  fun updateSharedServiceStatus(
    @PathVariable id: UUID,
    @RequestBody req: EntPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntPlusSharedServiceDto> = ApiResponse.ok(service.updateSharedServiceStatus(id, req, tenantResolver.pin(principal, null), principal.userId))

  // --- Inter-branch transfers ----------------------------------------------
  @GetMapping("/inter-branch-transfers")
  @RequiresPermission("enterpriseplus:read:ops")
  @Transactional(readOnly = true)
  fun transfers(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "groupId", required = false) groupId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EntPlusInterBranchTransferDto>> = ApiResponse.ok(service.transfers(status, groupId, tenantResolver.pin(principal, null)))

  @PostMapping("/inter-branch-transfers")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("enterpriseplus:write:ops")
  @Transactional
  fun createTransfer(
    @RequestBody req: EntPlusInterBranchTransferRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntPlusInterBranchTransferDto> =
    ApiResponse.ok(
      service.createTransfer(
        req.copy(fromHospitalId = tenantResolver.pin(principal, req.fromHospitalId)),
        tenantResolver.pin(principal, req.fromHospitalId),
        principal.userId,
      ),
    )

  @PatchMapping("/inter-branch-transfers/{id}/status")
  @RequiresPermission("enterpriseplus:write:ops")
  @Transactional
  fun updateTransferStatus(
    @PathVariable id: UUID,
    @RequestBody req: EntPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntPlusInterBranchTransferDto> = ApiResponse.ok(service.updateTransferStatus(id, req, tenantResolver.pin(principal, null), principal.userId))

  // --- Transfer pricing ----------------------------------------------------
  @GetMapping("/transfer-pricing")
  @RequiresPermission("enterpriseplus:read:ops")
  @Transactional(readOnly = true)
  fun pricingRules(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "groupId", required = false) groupId: UUID?,
    @RequestParam(name = "serviceCode", required = false) serviceCode: String?,
  ): ApiResponse<List<EntPlusTransferPricingRuleDto>> = ApiResponse.ok(service.pricingRules(status, groupId, serviceCode))

  @PostMapping("/transfer-pricing")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("enterpriseplus:write:ops")
  @Transactional
  fun createPricingRule(
    @RequestBody req: EntPlusTransferPricingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntPlusTransferPricingRuleDto> = ApiResponse.ok(service.createPricingRule(req, principal.userId))

  @PatchMapping("/transfer-pricing/{id}/status")
  @RequiresPermission("enterpriseplus:write:ops")
  @Transactional
  fun updatePricingRuleStatus(
    @PathVariable id: UUID,
    @RequestBody req: EntPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntPlusTransferPricingRuleDto> = ApiResponse.ok(service.updatePricingRuleStatus(id, req, principal.userId))

  // --- SSO configs ---------------------------------------------------------
  @GetMapping("/sso-configs")
  @RequiresPermission("enterpriseplus:read:ops")
  @Transactional(readOnly = true)
  fun ssoConfigs(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EntPlusSsoConfigDto>> = ApiResponse.ok(service.ssoConfigs(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/sso-configs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("enterpriseplus:manage:security")
  @Transactional
  fun createSsoConfig(
    @RequestBody req: EntPlusSsoConfigRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntPlusSsoConfigDto> = ApiResponse.ok(service.createSsoConfig(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PatchMapping("/sso-configs/{id}/status")
  @RequiresPermission("enterpriseplus:manage:security")
  @Transactional
  fun updateSsoConfigStatus(
    @PathVariable id: UUID,
    @RequestBody req: EntPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntPlusSsoConfigDto> = ApiResponse.ok(service.updateSsoConfigStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  // --- SCIM syncs ----------------------------------------------------------
  @GetMapping("/scim-syncs")
  @RequiresPermission("enterpriseplus:read:ops")
  @Transactional(readOnly = true)
  fun scimSyncs(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EntPlusScimSyncDto>> = ApiResponse.ok(service.scimSyncs(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/scim-syncs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("enterpriseplus:manage:security")
  @Transactional
  fun createScimSync(
    @RequestBody req: EntPlusScimSyncRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntPlusScimSyncDto> = ApiResponse.ok(service.createScimSync(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  // --- MFA policies --------------------------------------------------------
  @GetMapping("/mfa-policies")
  @RequiresPermission("enterpriseplus:read:ops")
  @Transactional(readOnly = true)
  fun mfaPolicies(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "roleCode", required = false) roleCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EntPlusMfaPolicyDto>> = ApiResponse.ok(service.mfaPolicies(tenantResolver.pinOrDefault(principal, null), status, roleCode))

  @PostMapping("/mfa-policies")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("enterpriseplus:manage:security")
  @Transactional
  fun createMfaPolicy(
    @RequestBody req: EntPlusMfaPolicyRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntPlusMfaPolicyDto> = ApiResponse.ok(service.createMfaPolicy(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PatchMapping("/mfa-policies/{id}/status")
  @RequiresPermission("enterpriseplus:manage:security")
  @Transactional
  fun updateMfaPolicyStatus(
    @PathVariable id: UUID,
    @RequestBody req: EntPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntPlusMfaPolicyDto> = ApiResponse.ok(service.updateMfaPolicyStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  // --- PAM sessions --------------------------------------------------------
  @GetMapping("/pam-sessions")
  @RequiresPermission("enterpriseplus:read:ops")
  @Transactional(readOnly = true)
  fun pamSessions(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EntPlusPamSessionDto>> = ApiResponse.ok(service.pamSessions(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/pam-sessions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("enterpriseplus:manage:security")
  @Transactional
  fun createPamSession(
    @RequestBody req: EntPlusPamSessionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntPlusPamSessionDto> = ApiResponse.ok(service.createPamSession(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PatchMapping("/pam-sessions/{id}/status")
  @RequiresPermission("enterpriseplus:manage:security")
  @Transactional
  fun updatePamSessionStatus(
    @PathVariable id: UUID,
    @RequestBody req: EntPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntPlusPamSessionDto> = ApiResponse.ok(service.updatePamSessionStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  // --- Release rings -------------------------------------------------------
  @GetMapping("/release-rings")
  @RequiresPermission("enterpriseplus:read:ops")
  @Transactional(readOnly = true)
  fun releaseRings(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "groupId", required = false) groupId: UUID?,
  ): ApiResponse<List<EntPlusReleaseRingDto>> = ApiResponse.ok(service.releaseRings(status, groupId))

  @PostMapping("/release-rings")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("enterpriseplus:write:ops")
  @Transactional
  fun createReleaseRing(
    @RequestBody req: EntPlusReleaseRingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntPlusReleaseRingDto> = ApiResponse.ok(service.createReleaseRing(req, principal.userId))

  @PatchMapping("/release-rings/{id}/status")
  @RequiresPermission("enterpriseplus:write:ops")
  @Transactional
  fun updateReleaseRingStatus(
    @PathVariable id: UUID,
    @RequestBody req: EntPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntPlusReleaseRingDto> = ApiResponse.ok(service.updateReleaseRingStatus(id, req, principal.userId))

  // --- Config drift --------------------------------------------------------
  @GetMapping("/config-drift")
  @RequiresPermission("enterpriseplus:read:ops")
  @Transactional(readOnly = true)
  fun configDrift(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EntPlusConfigDriftDto>> = ApiResponse.ok(service.configDrift(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/config-drift")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("enterpriseplus:write:ops")
  @Transactional
  fun createConfigDrift(
    @RequestBody req: EntPlusConfigDriftRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntPlusConfigDriftDto> = ApiResponse.ok(service.createConfigDrift(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PatchMapping("/config-drift/{id}/status")
  @RequiresPermission("enterpriseplus:write:ops")
  @Transactional
  fun updateConfigDriftStatus(
    @PathVariable id: UUID,
    @RequestBody req: EntPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntPlusConfigDriftDto> =
    ApiResponse.ok(service.updateConfigDriftStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  // --- Benchmarks ----------------------------------------------------------
  @GetMapping("/benchmarks")
  @RequiresPermission("enterpriseplus:read:ops")
  @Transactional(readOnly = true)
  fun benchmarks(
    @RequestParam(name = "metricCode", required = false) metricCode: String?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @RequestParam(name = "groupId", required = false) groupId: UUID?,
    @RequestParam(name = "period", required = false) period: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EntPlusBenchmarkMetricDto>> = ApiResponse.ok(service.benchmarks(metricCode, tenantResolver.pin(principal, hospitalId), groupId, period))

  @PostMapping("/benchmarks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("enterpriseplus:write:ops")
  @Transactional
  fun createBenchmark(
    @RequestBody req: EntPlusBenchmarkMetricRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntPlusBenchmarkMetricDto> =
    ApiResponse.ok(
      service.createBenchmark(
        req.copy(hospitalId = tenantResolver.pin(principal, req.hospitalId)),
        tenantResolver.pin(principal, req.hospitalId),
        principal.userId,
      ),
    )

  // --- Franchise billing ---------------------------------------------------
  @GetMapping("/franchise-billing")
  @RequiresPermission("enterpriseplus:read:ops")
  @Transactional(readOnly = true)
  fun franchiseBilling(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @RequestParam(name = "groupId", required = false) groupId: UUID?,
    @RequestParam(name = "period", required = false) period: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EntPlusFranchiseBillingDto>> =
    ApiResponse.ok(service.franchiseBilling(status, tenantResolver.pin(principal, hospitalId), groupId, period))

  @PostMapping("/franchise-billing")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("enterpriseplus:write:ops")
  @Transactional
  fun createFranchiseBilling(
    @RequestBody req: EntPlusFranchiseBillingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntPlusFranchiseBillingDto> =
    ApiResponse.ok(
      service.createFranchiseBilling(
        req.copy(hospitalId = tenantResolver.pin(principal, req.hospitalId)),
        tenantResolver.pin(principal, req.hospitalId),
        principal.userId,
      ),
    )

  @PatchMapping("/franchise-billing/{id}/status")
  @RequiresPermission("enterpriseplus:write:ops")
  @Transactional
  fun updateFranchiseBillingStatus(
    @PathVariable id: UUID,
    @RequestBody req: EntPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntPlusFranchiseBillingDto> =
    ApiResponse.ok(service.updateFranchiseBillingStatus(id, req, tenantResolver.pin(principal, null), principal.userId))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("enterpriseplus:read:ops")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntPlusSummaryDto> = ApiResponse.ok(service.summary(tenantResolver.pin(principal, null)))
}
