package com.squamed.core.payerops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.payerops.service.PayerOpsService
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
@RequestMapping("/api/v1/payer-ops")
class PayerOpsController(
  private val service: PayerOpsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/schemes")
  @RequiresPermission("payerops:read:case")
  @Transactional(readOnly = true)
  fun schemes(
    @RequestParam(name = "payerType", required = false) payerType: String?,
    @RequestParam(name = "active", required = false) active: Boolean?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PayerOpsSchemeDto>> = ApiResponse.ok(service.schemes(tenantResolver.pinOrDefault(principal, null), payerType, active))

  @PostMapping("/schemes")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("payerops:manage:scheme")
  @Transactional
  fun createScheme(
    @RequestBody req: PayerOpsSchemeRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayerOpsSchemeDto> = ApiResponse.ok(service.createScheme(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/schemes/{id}/status")
  @RequiresPermission("payerops:manage:scheme")
  @Transactional
  fun updateSchemeStatus(
    @PathVariable id: UUID,
    @RequestBody req: PayerOpsActiveRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayerOpsSchemeDto> = ApiResponse.ok(service.updateSchemeStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/packages")
  @RequiresPermission("payerops:read:case")
  @Transactional(readOnly = true)
  fun packages(
    @RequestParam(name = "payerSchemeId", required = false) payerSchemeId: UUID?,
    @RequestParam(name = "active", required = false) active: Boolean?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PayerOpsPackageDto>> = ApiResponse.ok(service.packages(tenantResolver.pinOrDefault(principal, null), payerSchemeId, active))

  @PostMapping("/packages")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("payerops:manage:scheme")
  @Transactional
  fun createPackage(
    @RequestBody req: PayerOpsPackageRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayerOpsPackageDto> = ApiResponse.ok(service.createPackage(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/packages/{id}/status")
  @RequiresPermission("payerops:manage:scheme")
  @Transactional
  fun updatePackageStatus(
    @PathVariable id: UUID,
    @RequestBody req: PayerOpsActiveRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayerOpsPackageDto> = ApiResponse.ok(service.updatePackageStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/preauths")
  @RequiresPermission("payerops:read:case")
  @Transactional(readOnly = true)
  fun preauths(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "payerSchemeId", required = false) payerSchemeId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PayerOpsPreauthDto>> = ApiResponse.ok(service.preauths(tenantResolver.pinOrDefault(principal, null), patientId, status, payerSchemeId))

  @PostMapping("/preauths")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("payerops:write:case")
  @Transactional
  fun createPreauth(
    @RequestBody req: PayerOpsPreauthRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayerOpsPreauthDto> = ApiResponse.ok(service.createPreauth(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/preauths/{id}/status")
  @RequiresPermission("payerops:write:case")
  @Transactional
  fun updatePreauthStatus(
    @PathVariable id: UUID,
    @RequestBody req: PayerOpsPreauthStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayerOpsPreauthDto> = ApiResponse.ok(service.updatePreauthStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/claims")
  @RequiresPermission("payerops:read:case")
  @Transactional(readOnly = true)
  fun claims(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "payerSchemeId", required = false) payerSchemeId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PayerOpsClaimDto>> = ApiResponse.ok(service.claims(tenantResolver.pinOrDefault(principal, null), patientId, status, payerSchemeId))

  @PostMapping("/claims")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("payerops:write:case")
  @Transactional
  fun createClaim(
    @RequestBody req: PayerOpsClaimRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayerOpsClaimDto> = ApiResponse.ok(service.createClaim(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/claims/{id}/status")
  @RequiresPermission("payerops:write:case")
  @Transactional
  fun updateClaimStatus(
    @PathVariable id: UUID,
    @RequestBody req: PayerOpsClaimStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayerOpsClaimDto> = ApiResponse.ok(service.updateClaimStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/denials")
  @RequiresPermission("payerops:read:case")
  @Transactional(readOnly = true)
  fun denials(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "claimId", required = false) claimId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PayerOpsDenialDto>> = ApiResponse.ok(service.denials(tenantResolver.pinOrDefault(principal, null), status, claimId))

  @PostMapping("/denials")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("payerops:write:case")
  @Transactional
  fun createDenial(
    @RequestBody req: PayerOpsDenialRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayerOpsDenialDto> = ApiResponse.ok(service.createDenial(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/denials/{id}/status")
  @RequiresPermission("payerops:write:case")
  @Transactional
  fun updateDenialStatus(
    @PathVariable id: UUID,
    @RequestBody req: PayerOpsDenialStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayerOpsDenialDto> = ApiResponse.ok(service.updateDenialStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/settlements")
  @RequiresPermission("payerops:read:case")
  @Transactional(readOnly = true)
  fun settlements(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "claimId", required = false) claimId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PayerOpsSettlementDto>> = ApiResponse.ok(service.settlements(tenantResolver.pinOrDefault(principal, null), status, claimId))

  @PostMapping("/settlements")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("payerops:write:case")
  @Transactional
  fun createSettlement(
    @RequestBody req: PayerOpsSettlementRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayerOpsSettlementDto> = ApiResponse.ok(service.createSettlement(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/settlements/{id}/status")
  @RequiresPermission("payerops:write:case")
  @Transactional
  fun updateSettlementStatus(
    @PathVariable id: UUID,
    @RequestBody req: PayerOpsSettlementStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayerOpsSettlementDto> = ApiResponse.ok(service.updateSettlementStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/price-estimates")
  @RequiresPermission("payerops:read:case")
  @Transactional(readOnly = true)
  fun priceEstimates(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PayerOpsPriceEstimateDto>> = ApiResponse.ok(service.priceEstimates(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/price-estimates")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("payerops:write:case")
  @Transactional
  fun createPriceEstimate(
    @RequestBody req: PayerOpsPriceEstimateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayerOpsPriceEstimateDto> = ApiResponse.ok(service.createPriceEstimate(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/price-estimates/{id}/status")
  @RequiresPermission("payerops:write:case")
  @Transactional
  fun updatePriceEstimateStatus(
    @PathVariable id: UUID,
    @RequestBody req: PayerOpsPriceEstimateStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayerOpsPriceEstimateDto> = ApiResponse.ok(service.updatePriceEstimateStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("payerops:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
