package com.squamed.core.entops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.entops.service.EntOpsService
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
@RequestMapping("/api/v1/enterprise-ops")
class EntOpsController(
  private val service: EntOpsService,
  private val tenantResolver: TenantResolver,
) {
  // --- SSO -----------------------------------------------------------------
  @GetMapping("/sso-providers")
  @RequiresPermission("entops:read:ops")
  @Transactional(readOnly = true)
  fun ssoProviders(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EntOpsSsoProviderDto>> = ApiResponse.ok(service.ssoProviders(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/sso-providers")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("entops:write:ops")
  @Transactional
  fun createSsoProvider(
    @RequestBody req: EntOpsSsoProviderRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntOpsSsoProviderDto> = ApiResponse.ok(service.createSsoProvider(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/sso-providers/{id}/status")
  @RequiresPermission("entops:manage:security")
  @Transactional
  fun updateSsoProviderStatus(
    @PathVariable id: UUID,
    @RequestBody req: EntOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntOpsSsoProviderDto> = ApiResponse.ok(service.updateSsoProviderStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- SCIM ----------------------------------------------------------------
  @GetMapping("/scim-syncs")
  @RequiresPermission("entops:read:ops")
  @Transactional(readOnly = true)
  fun scimSyncs(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EntOpsScimSyncDto>> = ApiResponse.ok(service.scimSyncs(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/scim-syncs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("entops:write:ops")
  @Transactional
  fun createScimSync(
    @RequestBody req: EntOpsScimSyncRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntOpsScimSyncDto> = ApiResponse.ok(service.createScimSync(tenantResolver.pinOrDefault(principal, null), req))

  // --- MFA -----------------------------------------------------------------
  @GetMapping("/mfa-enrollments")
  @RequiresPermission("entops:read:ops")
  @Transactional(readOnly = true)
  fun mfaEnrollments(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EntOpsMfaEnrollmentDto>> = ApiResponse.ok(service.mfaEnrollments(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/mfa-enrollments")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("entops:write:ops")
  @Transactional
  fun createMfaEnrollment(
    @RequestBody req: EntOpsMfaEnrollmentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntOpsMfaEnrollmentDto> = ApiResponse.ok(service.createMfaEnrollment(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/mfa-enrollments/{id}/status")
  @RequiresPermission("entops:manage:security")
  @Transactional
  fun updateMfaStatus(
    @PathVariable id: UUID,
    @RequestBody req: EntOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntOpsMfaEnrollmentDto> = ApiResponse.ok(service.updateMfaStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- PAM -----------------------------------------------------------------
  @GetMapping("/pam-sessions")
  @RequiresPermission("entops:read:ops")
  @Transactional(readOnly = true)
  fun pamSessions(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EntOpsPamSessionDto>> = ApiResponse.ok(service.pamSessions(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/pam-sessions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("entops:write:ops")
  @Transactional
  fun createPamSession(
    @RequestBody req: EntOpsPamSessionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntOpsPamSessionDto> = ApiResponse.ok(service.createPamSession(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/pam-sessions/{id}/status")
  @RequiresPermission("entops:manage:security")
  @Transactional
  fun updatePamStatus(
    @PathVariable id: UUID,
    @RequestBody req: EntOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntOpsPamSessionDto> = ApiResponse.ok(service.updatePamStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Break-glass ---------------------------------------------------------
  @GetMapping("/break-glass")
  @RequiresPermission("entops:read:ops")
  @Transactional(readOnly = true)
  fun breakGlass(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EntOpsBreakGlassDto>> = ApiResponse.ok(service.breakGlass(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/break-glass")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("entops:write:ops")
  @Transactional
  fun createBreakGlass(
    @RequestBody req: EntOpsBreakGlassRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntOpsBreakGlassDto> = ApiResponse.ok(service.createBreakGlass(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/break-glass/{id}/status")
  @RequiresPermission("entops:manage:security")
  @Transactional
  fun updateBreakGlassStatus(
    @PathVariable id: UUID,
    @RequestBody req: EntOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntOpsBreakGlassDto> = ApiResponse.ok(service.updateBreakGlassStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Shared services -----------------------------------------------------
  @GetMapping("/shared-services")
  @RequiresPermission("entops:read:ops")
  @Transactional(readOnly = true)
  fun sharedServices(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EntOpsSharedServiceDto>> = ApiResponse.ok(service.sharedServices(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/shared-services")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("entops:write:ops")
  @Transactional
  fun createSharedService(
    @RequestBody req: EntOpsSharedServiceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntOpsSharedServiceDto> = ApiResponse.ok(service.createSharedService(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/shared-services/{id}/status")
  @RequiresPermission("entops:write:ops")
  @Transactional
  fun updateSharedServiceStatus(
    @PathVariable id: UUID,
    @RequestBody req: EntOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntOpsSharedServiceDto> = ApiResponse.ok(service.updateSharedServiceStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Transfers -----------------------------------------------------------
  @GetMapping("/transfer-orders")
  @RequiresPermission("entops:read:ops")
  @Transactional(readOnly = true)
  fun transferOrders(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EntOpsTransferOrderDto>> = ApiResponse.ok(service.transferOrders(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/transfer-orders")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("entops:write:ops")
  @Transactional
  fun createTransferOrder(
    @RequestBody req: EntOpsTransferOrderRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntOpsTransferOrderDto> = ApiResponse.ok(service.createTransferOrder(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/transfer-orders/{id}/status")
  @RequiresPermission("entops:write:ops")
  @Transactional
  fun updateTransferStatus(
    @PathVariable id: UUID,
    @RequestBody req: EntOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntOpsTransferOrderDto> = ApiResponse.ok(service.updateTransferStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Franchise invoices --------------------------------------------------
  @GetMapping("/franchise-invoices")
  @RequiresPermission("entops:read:ops")
  @Transactional(readOnly = true)
  fun franchiseInvoices(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EntOpsFranchiseInvoiceDto>> = ApiResponse.ok(service.franchiseInvoices(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/franchise-invoices")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("entops:write:ops")
  @Transactional
  fun createFranchiseInvoice(
    @RequestBody req: EntOpsFranchiseInvoiceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntOpsFranchiseInvoiceDto> = ApiResponse.ok(service.createFranchiseInvoice(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/franchise-invoices/{id}/status")
  @RequiresPermission("entops:write:ops")
  @Transactional
  fun updateFranchiseStatus(
    @PathVariable id: UUID,
    @RequestBody req: EntOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntOpsFranchiseInvoiceDto> = ApiResponse.ok(service.updateFranchiseStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Benchmarks ----------------------------------------------------------
  @GetMapping("/benchmarks")
  @RequiresPermission("entops:read:ops")
  @Transactional(readOnly = true)
  fun benchmarks(
    @RequestParam(name = "metricCode", required = false) metricCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EntOpsBenchmarkDto>> = ApiResponse.ok(service.benchmarks(tenantResolver.pinOrDefault(principal, null), metricCode))

  @PostMapping("/benchmarks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("entops:write:ops")
  @Transactional
  fun createBenchmark(
    @RequestBody req: EntOpsBenchmarkRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntOpsBenchmarkDto> = ApiResponse.ok(service.createBenchmark(tenantResolver.pinOrDefault(principal, null), req))

  // --- Release rings -------------------------------------------------------
  @GetMapping("/release-rings")
  @RequiresPermission("entops:read:ops")
  @Transactional(readOnly = true)
  fun releaseRings(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EntOpsReleaseRingDto>> = ApiResponse.ok(service.releaseRings(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/release-rings")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("entops:write:ops")
  @Transactional
  fun createReleaseRing(
    @RequestBody req: EntOpsReleaseRingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntOpsReleaseRingDto> = ApiResponse.ok(service.createReleaseRing(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/release-rings/{id}/status")
  @RequiresPermission("entops:write:ops")
  @Transactional
  fun updateReleaseStatus(
    @PathVariable id: UUID,
    @RequestBody req: EntOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntOpsReleaseRingDto> = ApiResponse.ok(service.updateReleaseStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Config drift --------------------------------------------------------
  @GetMapping("/config-drift")
  @RequiresPermission("entops:read:ops")
  @Transactional(readOnly = true)
  fun configDrift(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EntOpsConfigDriftDto>> = ApiResponse.ok(service.configDrift(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/config-drift")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("entops:write:ops")
  @Transactional
  fun createConfigDrift(
    @RequestBody req: EntOpsConfigDriftRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntOpsConfigDriftDto> = ApiResponse.ok(service.createConfigDrift(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/config-drift/{id}/status")
  @RequiresPermission("entops:write:ops")
  @Transactional
  fun updateDriftStatus(
    @PathVariable id: UUID,
    @RequestBody req: EntOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EntOpsConfigDriftDto> = ApiResponse.ok(service.updateDriftStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("entops:read:ops")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
