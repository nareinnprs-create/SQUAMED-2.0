package com.squamed.core.ecosystem.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.ecosystem.service.InstallView
import com.squamed.core.ecosystem.service.ListingView
import com.squamed.core.ecosystem.service.MarketplaceService
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.math.BigDecimal
import java.util.UUID

data class ListingSubmitRequest(
  val code: String,
  val name: String,
  val listingType: String,
  val developerId: UUID,
  val description: String? = null,
  val version: String = "1.0.0",
  val linkedAgentCode: String? = null,
  val listingFee: BigDecimal = BigDecimal.ZERO,
  val countryCode: String? = null,
  val feeCurrency: String = "USD",
)

data class SecurityGateRequest(
  val passed: Boolean,
  val notes: String? = null,
)

data class ListingInstallRequest(
  val hospitalId: UUID,
)

data class ListingRevokeRequest(
  val reason: String,
)

data class CertificationRequest(
  val results: Map<String, Boolean>,
  val notes: String? = null,
)

data class ListingUpgradeRequest(
  // Omitted: upgrade to the newest published version of the same listing code.
  val listingId: UUID? = null,
  val hospitalId: UUID? = null,
)

@RestController
@RequestMapping("/api/v1/marketplace")
class MarketplaceController(
  private val marketplaceService: MarketplaceService,
  private val certificationService: com.squamed.core.ecosystem.service.CertificationService,
  private val tenantResolver: com.squamed.core.common.tenant.TenantResolver,
) {
  @GetMapping("/listings")
  @RequiresPermission("marketplace:read:listing")
  fun listings(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "type", required = false) listingType: String?,
    @RequestParam(name = "q", required = false) query: String?,
  ): ApiResponse<List<ListingView>> = ApiResponse.ok(marketplaceService.listings(status, listingType, query))

  @GetMapping("/listings/{id}")
  @RequiresPermission("marketplace:read:listing")
  fun listing(
    @PathVariable id: UUID,
  ): ApiResponse<ListingView> = ApiResponse.ok(marketplaceService.listing(id))

  @PostMapping("/listings")
  @RequiresPermission("marketplace:manage:listing")
  fun submit(
    @RequestBody req: ListingSubmitRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ListingView> =
    ApiResponse.ok(
      marketplaceService.submit(
        req.code,
        req.name,
        req.listingType,
        req.developerId,
        req.description,
        req.version,
        req.linkedAgentCode,
        req.listingFee,
        req.countryCode,
        req.feeCurrency,
        principal.userId,
      ),
    )

  @PostMapping("/listings/{id}/security-gate")
  @RequiresPermission("marketplace:manage:listing")
  fun securityGate(
    @PathVariable id: UUID,
    @RequestBody req: SecurityGateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ListingView> = ApiResponse.ok(marketplaceService.recordSecurityGate(id, req.passed, req.notes, principal.userId))

  @PostMapping("/listings/{id}/certify")
  @RequiresPermission("marketplace:manage:listing")
  fun certify(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ListingView> = ApiResponse.ok(marketplaceService.certify(id, principal.userId))

  @PostMapping("/listings/{id}/publish")
  @RequiresPermission("marketplace:manage:listing")
  fun publish(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ListingView> = ApiResponse.ok(marketplaceService.publish(id, principal.userId))

  @PostMapping("/listings/{id}/install")
  @RequiresPermission("marketplace:manage:listing")
  fun install(
    @PathVariable id: UUID,
    @RequestBody req: ListingInstallRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InstallView> = ApiResponse.ok(marketplaceService.install(id, req.hospitalId, principal.userId))

  @GetMapping("/installs")
  @RequiresPermission("marketplace:read:listing")
  fun installs(
    @RequestParam(name = "listingId", required = false) listingId: UUID?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
  ): ApiResponse<List<InstallView>> = ApiResponse.ok(marketplaceService.installs(listingId, hospitalId))

  @PostMapping("/installs/{id}/upgrade")
  @RequiresPermission("marketplace:manage:listing")
  fun upgrade(
    @PathVariable id: UUID,
    @RequestBody req: ListingUpgradeRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InstallView> =
    ApiResponse.ok(marketplaceService.upgrade(id, req.listingId, tenantResolver.pinOrDefault(principal, req.hospitalId), principal.userId))

  @PostMapping("/listings/{id}/revoke")
  @RequiresPermission("marketplace:manage:listing")
  fun revoke(
    @PathVariable id: UUID,
    @RequestBody req: ListingRevokeRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ListingView> = ApiResponse.ok(marketplaceService.revoke(id, req.reason, principal.userId))

  @GetMapping("/listings/{id}/certification")
  @RequiresPermission("marketplace:read:listing")
  fun certification(
    @PathVariable id: UUID,
    @RequestParam(name = "version", required = false) version: String?,
  ): ApiResponse<com.squamed.core.ecosystem.service.CertificationView?> = ApiResponse.ok(certificationService.certification(id, version))

  @PostMapping("/listings/{id}/certification")
  @RequiresPermission("marketplace:manage:listing")
  fun certify(
    @PathVariable id: UUID,
    @RequestBody req: CertificationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.ecosystem.service.CertificationView> =
    ApiResponse.ok(certificationService.certify(id, req.results, req.notes, principal.userId))
}
