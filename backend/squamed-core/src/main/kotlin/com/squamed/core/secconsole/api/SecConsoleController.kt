package com.squamed.core.secconsole.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.secconsole.service.SecConsoleService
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
@RequestMapping("/api/v1/security-console")
class SecConsoleController(
  private val service: SecConsoleService,
  private val tenantResolver: TenantResolver,
) {
  // --- SIEM ----------------------------------------------------------------
  @GetMapping("/siem-alerts")
  @RequiresPermission("secconsole:read:security")
  @Transactional(readOnly = true)
  fun siemAlerts(
    @RequestParam(name = "severity", required = false) severity: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecConsoleSiemAlertDto>> = ApiResponse.ok(service.siemAlerts(tenantResolver.pinOrDefault(principal, null), severity, status))

  @PostMapping("/siem-alerts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("secconsole:write:security")
  @Transactional
  fun createSiemAlert(
    @RequestBody req: SecConsoleSiemAlertRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecConsoleSiemAlertDto> = ApiResponse.ok(service.createSiemAlert(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/siem-alerts/{id}/status")
  @RequiresPermission("secconsole:write:security")
  @Transactional
  fun updateSiemAlertStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecConsoleSiemAlertStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecConsoleSiemAlertDto> = ApiResponse.ok(service.updateSiemAlertStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- SOC -----------------------------------------------------------------
  @GetMapping("/soc-tickets")
  @RequiresPermission("secconsole:read:security")
  @Transactional(readOnly = true)
  fun socTickets(
    @RequestParam(name = "severity", required = false) severity: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecConsoleSocTicketDto>> = ApiResponse.ok(service.socTickets(tenantResolver.pinOrDefault(principal, null), severity, status))

  @PostMapping("/soc-tickets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("secconsole:manage:incident")
  @Transactional
  fun createSocTicket(
    @RequestBody req: SecConsoleSocTicketRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecConsoleSocTicketDto> = ApiResponse.ok(service.createSocTicket(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/soc-tickets/{id}/status")
  @RequiresPermission("secconsole:manage:incident")
  @Transactional
  fun updateSocTicketStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecConsoleSocTicketStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecConsoleSocTicketDto> = ApiResponse.ok(service.updateSocTicketStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- WAF -----------------------------------------------------------------
  @GetMapping("/waf-policies")
  @RequiresPermission("secconsole:read:security")
  @Transactional(readOnly = true)
  fun wafPolicies(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "action", required = false) action: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecConsoleWafPolicyDto>> = ApiResponse.ok(service.wafPolicies(tenantResolver.pinOrDefault(principal, null), status, action))

  @PostMapping("/waf-policies")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("secconsole:write:security")
  @Transactional
  fun createWafPolicy(
    @RequestBody req: SecConsoleWafPolicyRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecConsoleWafPolicyDto> = ApiResponse.ok(service.createWafPolicy(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/waf-policies/{id}/status")
  @RequiresPermission("secconsole:write:security")
  @Transactional
  fun updateWafPolicyStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecConsoleWafPolicyStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecConsoleWafPolicyDto> = ApiResponse.ok(service.updateWafPolicyStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- DDoS ----------------------------------------------------------------
  @GetMapping("/ddos-events")
  @RequiresPermission("secconsole:read:security")
  @Transactional(readOnly = true)
  fun ddosEvents(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecConsoleDdosEventDto>> = ApiResponse.ok(service.ddosEvents(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/ddos-events")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("secconsole:write:security")
  @Transactional
  fun createDdosEvent(
    @RequestBody req: SecConsoleDdosEventRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecConsoleDdosEventDto> = ApiResponse.ok(service.createDdosEvent(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/ddos-events/{id}/status")
  @RequiresPermission("secconsole:write:security")
  @Transactional
  fun updateDdosEventStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecConsoleDdosEventStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecConsoleDdosEventDto> = ApiResponse.ok(service.updateDdosEventStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- PAM -----------------------------------------------------------------
  @GetMapping("/pam-approvals")
  @RequiresPermission("secconsole:read:security")
  @Transactional(readOnly = true)
  fun pamApprovals(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecConsolePamApprovalDto>> = ApiResponse.ok(service.pamApprovals(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/pam-approvals")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("secconsole:write:security")
  @Transactional
  fun createPamApproval(
    @RequestBody req: SecConsolePamApprovalRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecConsolePamApprovalDto> = ApiResponse.ok(service.createPamApproval(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/pam-approvals/{id}/status")
  @RequiresPermission("secconsole:write:security")
  @Transactional
  fun updatePamApprovalStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecConsolePamApprovalStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecConsolePamApprovalDto> = ApiResponse.ok(service.updatePamApprovalStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Break-glass ---------------------------------------------------------
  @GetMapping("/break-glass-reviews")
  @RequiresPermission("secconsole:read:security")
  @Transactional(readOnly = true)
  fun breakGlassReviews(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecConsoleBreakGlassReviewDto>> = ApiResponse.ok(service.breakGlassReviews(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/break-glass-reviews")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("secconsole:write:security")
  @Transactional
  fun createBreakGlassReview(
    @RequestBody req: SecConsoleBreakGlassReviewRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecConsoleBreakGlassReviewDto> = ApiResponse.ok(service.createBreakGlassReview(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/break-glass-reviews/{id}/status")
  @RequiresPermission("secconsole:manage:incident")
  @Transactional
  fun updateBreakGlassReviewStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecConsoleBreakGlassReviewStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecConsoleBreakGlassReviewDto> = ApiResponse.ok(service.updateBreakGlassReviewStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- SBOM ----------------------------------------------------------------
  @GetMapping("/sbom-scans")
  @RequiresPermission("secconsole:read:security")
  @Transactional(readOnly = true)
  fun sbomScans(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecConsoleSbomScanDto>> = ApiResponse.ok(service.sbomScans(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/sbom-scans")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("secconsole:write:security")
  @Transactional
  fun createSbomScan(
    @RequestBody req: SecConsoleSbomScanRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecConsoleSbomScanDto> = ApiResponse.ok(service.createSbomScan(tenantResolver.pinOrDefault(principal, null), req))

  // --- VAPT ----------------------------------------------------------------
  @GetMapping("/vulnerability-scans")
  @RequiresPermission("secconsole:read:security")
  @Transactional(readOnly = true)
  fun vulnerabilityScans(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecConsoleVulnerabilityScanDto>> = ApiResponse.ok(service.vulnerabilityScans(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/vulnerability-scans")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("secconsole:write:security")
  @Transactional
  fun createVulnerabilityScan(
    @RequestBody req: SecConsoleVulnerabilityScanRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecConsoleVulnerabilityScanDto> = ApiResponse.ok(service.createVulnerabilityScan(tenantResolver.pinOrDefault(principal, null), req))

  // --- Red team ------------------------------------------------------------
  @GetMapping("/red-team")
  @RequiresPermission("secconsole:read:security")
  @Transactional(readOnly = true)
  fun redTeamFindings(
    @RequestParam(name = "severity", required = false) severity: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecConsoleRedTeamFindingDto>> = ApiResponse.ok(service.redTeamFindings(tenantResolver.pinOrDefault(principal, null), severity, status))

  @PostMapping("/red-team")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("secconsole:write:security")
  @Transactional
  fun createRedTeamFinding(
    @RequestBody req: SecConsoleRedTeamFindingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecConsoleRedTeamFindingDto> = ApiResponse.ok(service.createRedTeamFinding(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/red-team/{id}/status")
  @RequiresPermission("secconsole:manage:incident")
  @Transactional
  fun updateRedTeamFindingStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecConsoleRedTeamFindingStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecConsoleRedTeamFindingDto> = ApiResponse.ok(service.updateRedTeamFindingStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Forensics -----------------------------------------------------------
  @GetMapping("/forensics")
  @RequiresPermission("secconsole:read:security")
  @Transactional(readOnly = true)
  fun forensicsCases(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecConsoleForensicsCaseDto>> = ApiResponse.ok(service.forensicsCases(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/forensics")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("secconsole:manage:incident")
  @Transactional
  fun createForensicsCase(
    @RequestBody req: SecConsoleForensicsCaseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecConsoleForensicsCaseDto> = ApiResponse.ok(service.createForensicsCase(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/forensics/{id}/status")
  @RequiresPermission("secconsole:manage:incident")
  @Transactional
  fun updateForensicsCaseStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecConsoleForensicsCaseStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecConsoleForensicsCaseDto> = ApiResponse.ok(service.updateForensicsCaseStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Key rotation --------------------------------------------------------
  @GetMapping("/key-rotations")
  @RequiresPermission("secconsole:read:security")
  @Transactional(readOnly = true)
  fun keyRotations(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecConsoleKeyRotationDto>> = ApiResponse.ok(service.keyRotations(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/key-rotations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("secconsole:write:security")
  @Transactional
  fun createKeyRotation(
    @RequestBody req: SecConsoleKeyRotationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecConsoleKeyRotationDto> = ApiResponse.ok(service.createKeyRotation(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/key-rotations/{id}/status")
  @RequiresPermission("secconsole:write:security")
  @Transactional
  fun updateKeyRotationStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecConsoleKeyRotationStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecConsoleKeyRotationDto> = ApiResponse.ok(service.updateKeyRotationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Tenant checks -------------------------------------------------------
  @GetMapping("/tenant-checks")
  @RequiresPermission("secconsole:read:security")
  @Transactional(readOnly = true)
  fun tenantChecks(
    @RequestParam(name = "result", required = false) result: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecConsoleTenantIsolationCheckDto>> = ApiResponse.ok(service.tenantChecks(tenantResolver.pinOrDefault(principal, null), result))

  @PostMapping("/tenant-checks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("secconsole:write:security")
  @Transactional
  fun createTenantCheck(
    @RequestBody req: SecConsoleTenantIsolationCheckRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecConsoleTenantIsolationCheckDto> = ApiResponse.ok(service.createTenantCheck(tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("secconsole:read:security")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
