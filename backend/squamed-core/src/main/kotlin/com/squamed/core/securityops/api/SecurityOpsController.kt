package com.squamed.core.securityops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.securityops.service.SecurityOpsService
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
@RequestMapping("/api/v1/security-ops")
class SecurityResilienceController(
  private val service: SecurityOpsService,
  private val tenantResolver: TenantResolver,
) {
  private fun scope(principal: SquamedPrincipal): UUID? = tenantResolver.pin(principal, null)

  // --- vulnerabilities -------------------------------------------------------
  @GetMapping("/vulnerabilities")
  @RequiresPermission("securityops:read:assurance")
  @Transactional(readOnly = true)
  fun vulnerabilities(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "severity", required = false) severity: String?,
    @RequestParam(name = "scanType", required = false) scanType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VulnerabilityView>> = ApiResponse.ok(service.listVulnerabilities(scope(principal), status, severity, scanType))

  @PostMapping("/vulnerabilities")
  @RequiresPermission("securityops:write:assurance")
  @Transactional
  fun createVulnerability(
    @RequestBody dto: VulnerabilityCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VulnerabilityView> = ApiResponse.ok(service.createVulnerability(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/vulnerabilities/{id}/status")
  @RequiresPermission("securityops:write:assurance")
  @Transactional
  fun updateVulnerabilityStatus(
    @PathVariable id: UUID,
    @RequestBody dto: VulnerabilityStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VulnerabilityView> = ApiResponse.ok(service.updateVulnerabilityStatus(scope(principal), id, dto, principal.userId))

  // --- incidents -------------------------------------------------------------
  @GetMapping("/incidents")
  @RequiresPermission("securityops:read:assurance")
  @Transactional(readOnly = true)
  fun incidents(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "severity", required = false) severity: String?,
    @RequestParam(name = "incidentType", required = false) incidentType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<IncidentView>> = ApiResponse.ok(service.listIncidents(scope(principal), status, severity, incidentType))

  @PostMapping("/incidents")
  @RequiresPermission("securityops:write:assurance")
  @Transactional
  fun createIncident(
    @RequestBody dto: IncidentCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IncidentView> = ApiResponse.ok(service.createIncident(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/incidents/{id}/status")
  @RequiresPermission("securityops:approve:incident")
  @Transactional
  fun updateIncidentStatus(
    @PathVariable id: UUID,
    @RequestBody dto: IncidentStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IncidentView> = ApiResponse.ok(service.updateIncidentStatus(scope(principal), id, dto, principal.userId))

  // --- access reviews --------------------------------------------------------
  @GetMapping("/access-reviews")
  @RequiresPermission("securityops:read:assurance")
  @Transactional(readOnly = true)
  fun accessReviews(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "reviewPeriod", required = false) reviewPeriod: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AccessReviewView>> = ApiResponse.ok(service.listAccessReviews(scope(principal), status, reviewPeriod))

  @PostMapping("/access-reviews")
  @RequiresPermission("securityops:write:assurance")
  @Transactional
  fun createAccessReview(
    @RequestBody dto: AccessReviewCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AccessReviewView> = ApiResponse.ok(service.createAccessReview(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/access-reviews/{id}/status")
  @RequiresPermission("securityops:write:assurance")
  @Transactional
  fun updateAccessReviewStatus(
    @PathVariable id: UUID,
    @RequestBody dto: AccessReviewStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AccessReviewView> = ApiResponse.ok(service.updateAccessReviewStatus(scope(principal), id, dto, principal.userId))

  // --- key rotations ---------------------------------------------------------
  @GetMapping("/key-rotations")
  @RequiresPermission("securityops:read:assurance")
  @Transactional(readOnly = true)
  fun keyRotations(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "keyType", required = false) keyType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<KeyRotationView>> = ApiResponse.ok(service.listKeyRotations(scope(principal), status, keyType))

  @PostMapping("/key-rotations")
  @RequiresPermission("securityops:write:assurance")
  @Transactional
  fun createKeyRotation(
    @RequestBody dto: KeyRotationCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<KeyRotationView> = ApiResponse.ok(service.createKeyRotation(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/key-rotations/{id}/status")
  @RequiresPermission("securityops:write:assurance")
  @Transactional
  fun updateKeyRotationStatus(
    @PathVariable id: UUID,
    @RequestBody dto: KeyRotationStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<KeyRotationView> = ApiResponse.ok(service.updateKeyRotationStatus(scope(principal), id, dto, principal.userId))

  // --- DR drills -------------------------------------------------------------
  @GetMapping("/dr-drills")
  @RequiresPermission("securityops:read:assurance")
  @Transactional(readOnly = true)
  fun drDrills(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "drillType", required = false) drillType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DrDrillView>> = ApiResponse.ok(service.listDrDrills(scope(principal), status, drillType))

  @PostMapping("/dr-drills")
  @RequiresPermission("securityops:write:assurance")
  @Transactional
  fun createDrDrill(
    @RequestBody dto: DrDrillCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DrDrillView> = ApiResponse.ok(service.createDrDrill(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/dr-drills/{id}/status")
  @RequiresPermission("securityops:write:assurance")
  @Transactional
  fun updateDrDrillStatus(
    @PathVariable id: UUID,
    @RequestBody dto: DrDrillStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DrDrillView> = ApiResponse.ok(service.updateDrDrillStatus(scope(principal), id, dto, principal.userId))

  // --- data residency --------------------------------------------------------
  @GetMapping("/residency")
  @RequiresPermission("securityops:read:assurance")
  @Transactional(readOnly = true)
  fun residency(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "region", required = false) region: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ResidencyView>> = ApiResponse.ok(service.listResidency(scope(principal), status, region))

  @PostMapping("/residency")
  @RequiresPermission("securityops:write:assurance")
  @Transactional
  fun createResidency(
    @RequestBody dto: ResidencyCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResidencyView> = ApiResponse.ok(service.createResidency(tenantResolver.pinOrDefault(principal, dto.hospitalId), dto, principal.userId))

  @PatchMapping("/residency/{id}/status")
  @RequiresPermission("securityops:write:assurance")
  @Transactional
  fun updateResidencyStatus(
    @PathVariable id: UUID,
    @RequestBody dto: ResidencyStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ResidencyView> = ApiResponse.ok(service.updateResidencyStatus(scope(principal), id, dto, principal.userId))

  // --- summary ---------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("securityops:read:assurance")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecurityOpsSummaryView> = ApiResponse.ok(service.summary(scope(principal)))
}
