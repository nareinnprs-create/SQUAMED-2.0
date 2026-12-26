package com.squamed.core.securityplus.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.securityplus.service.SecPlusService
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
@RequestMapping("/api/v1/security-plus")
class SecPlusController(
  private val service: SecPlusService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID = tenantResolver.pinOrDefault(principal, null)

  @GetMapping("/zero-trust")
  @RequiresPermission("securityplus:read:assurance")
  @Transactional(readOnly = true)
  fun zeroTrustPolicies(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecPlusZeroTrustPolicyDto>> = ApiResponse.ok(service.zeroTrustPolicies(hospitalId(principal), status))

  @PostMapping("/zero-trust")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("securityplus:write:assurance")
  @Transactional
  fun createZeroTrustPolicy(
    @RequestBody req: SecPlusZeroTrustPolicyRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusZeroTrustPolicyDto> = ApiResponse.ok(service.createZeroTrustPolicy(hospitalId(principal), req))

  @PatchMapping("/zero-trust/{id}/status")
  @RequiresPermission("securityplus:write:assurance")
  @Transactional
  fun updateZeroTrustStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusZeroTrustPolicyDto> = ApiResponse.ok(service.updateZeroTrustStatus(id, hospitalId(principal), req))

  @GetMapping("/siem-events")
  @RequiresPermission("securityplus:read:assurance")
  @Transactional(readOnly = true)
  fun siemEvents(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "severity", required = false) severity: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecPlusSiemEventDto>> = ApiResponse.ok(service.siemEvents(hospitalId(principal), status, severity))

  @PostMapping("/siem-events")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("securityplus:write:assurance")
  @Transactional
  fun createSiemEvent(
    @RequestBody req: SecPlusSiemEventRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusSiemEventDto> = ApiResponse.ok(service.createSiemEvent(hospitalId(principal), req))

  @PatchMapping("/siem-events/{id}/status")
  @RequiresPermission("securityplus:write:assurance")
  @Transactional
  fun updateSiemStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusSiemEventDto> = ApiResponse.ok(service.updateSiemStatus(id, hospitalId(principal), req))

  @GetMapping("/soc-incidents")
  @RequiresPermission("securityplus:read:assurance")
  @Transactional(readOnly = true)
  fun socIncidents(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecPlusSocIncidentDto>> = ApiResponse.ok(service.socIncidents(hospitalId(principal), status))

  @PostMapping("/soc-incidents")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("securityplus:manage:incident")
  @Transactional
  fun createSocIncident(
    @RequestBody req: SecPlusSocIncidentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusSocIncidentDto> = ApiResponse.ok(service.createSocIncident(hospitalId(principal), req))

  @PatchMapping("/soc-incidents/{id}/status")
  @RequiresPermission("securityplus:manage:incident")
  @Transactional
  fun updateSocStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecPlusSocIncidentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusSocIncidentDto> = ApiResponse.ok(service.updateSocStatus(id, hospitalId(principal), req))

  @GetMapping("/waf-rules")
  @RequiresPermission("securityplus:read:assurance")
  @Transactional(readOnly = true)
  fun wafRules(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecPlusWafRuleDto>> = ApiResponse.ok(service.wafRules(hospitalId(principal), status))

  @PostMapping("/waf-rules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("securityplus:write:assurance")
  @Transactional
  fun createWafRule(
    @RequestBody req: SecPlusWafRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusWafRuleDto> = ApiResponse.ok(service.createWafRule(hospitalId(principal), req))

  @PatchMapping("/waf-rules/{id}/status")
  @RequiresPermission("securityplus:write:assurance")
  @Transactional
  fun updateWafStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusWafRuleDto> = ApiResponse.ok(service.updateWafStatus(id, hospitalId(principal), req))

  @GetMapping("/pam-credentials")
  @RequiresPermission("securityplus:read:assurance")
  @Transactional(readOnly = true)
  fun pamCredentials(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecPlusPamCredentialDto>> = ApiResponse.ok(service.pamCredentials(hospitalId(principal), status))

  @PostMapping("/pam-credentials")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("securityplus:write:assurance")
  @Transactional
  fun createPamCredential(
    @RequestBody req: SecPlusPamCredentialRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusPamCredentialDto> = ApiResponse.ok(service.createPamCredential(hospitalId(principal), req))

  @PatchMapping("/pam-credentials/{id}/status")
  @RequiresPermission("securityplus:write:assurance")
  @Transactional
  fun updatePamStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecPlusPamCredentialStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusPamCredentialDto> = ApiResponse.ok(service.updatePamStatus(id, hospitalId(principal), req))

  @GetMapping("/backups")
  @RequiresPermission("securityplus:read:assurance")
  @Transactional(readOnly = true)
  fun backups(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecPlusImmutableBackupDto>> = ApiResponse.ok(service.backups(hospitalId(principal), status))

  @PostMapping("/backups")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("securityplus:write:assurance")
  @Transactional
  fun createBackup(
    @RequestBody req: SecPlusImmutableBackupRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusImmutableBackupDto> = ApiResponse.ok(service.createBackup(hospitalId(principal), req))

  @PatchMapping("/backups/{id}/status")
  @RequiresPermission("securityplus:write:assurance")
  @Transactional
  fun updateBackupStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusImmutableBackupDto> = ApiResponse.ok(service.updateBackupStatus(id, hospitalId(principal), req))

  @GetMapping("/restore-drills")
  @RequiresPermission("securityplus:read:assurance")
  @Transactional(readOnly = true)
  fun restoreDrills(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecPlusRestoreDrillDto>> = ApiResponse.ok(service.restoreDrills(hospitalId(principal), status))

  @PostMapping("/restore-drills")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("securityplus:write:assurance")
  @Transactional
  fun createRestoreDrill(
    @RequestBody req: SecPlusRestoreDrillRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusRestoreDrillDto> = ApiResponse.ok(service.createRestoreDrill(hospitalId(principal), req))

  @PatchMapping("/restore-drills/{id}/status")
  @RequiresPermission("securityplus:write:assurance")
  @Transactional
  fun updateRestoreStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecPlusRestoreDrillStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusRestoreDrillDto> = ApiResponse.ok(service.updateRestoreStatus(id, hospitalId(principal), req))

  @GetMapping("/load-tests")
  @RequiresPermission("securityplus:read:assurance")
  @Transactional(readOnly = true)
  fun loadTests(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecPlusLoadTestRunDto>> = ApiResponse.ok(service.loadTests(hospitalId(principal), status))

  @PostMapping("/load-tests")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("securityplus:write:assurance")
  @Transactional
  fun createLoadTest(
    @RequestBody req: SecPlusLoadTestRunRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusLoadTestRunDto> = ApiResponse.ok(service.createLoadTest(hospitalId(principal), req))

  @PatchMapping("/load-tests/{id}/status")
  @RequiresPermission("securityplus:write:assurance")
  @Transactional
  fun updateLoadTestStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecPlusLoadTestStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusLoadTestRunDto> = ApiResponse.ok(service.updateLoadTestStatus(id, hospitalId(principal), req))

  @GetMapping("/chaos")
  @RequiresPermission("securityplus:read:assurance")
  @Transactional(readOnly = true)
  fun chaosExperiments(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecPlusChaosExperimentDto>> = ApiResponse.ok(service.chaosExperiments(hospitalId(principal), status))

  @PostMapping("/chaos")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("securityplus:write:assurance")
  @Transactional
  fun createChaosExperiment(
    @RequestBody req: SecPlusChaosExperimentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusChaosExperimentDto> = ApiResponse.ok(service.createChaosExperiment(hospitalId(principal), req))

  @PatchMapping("/chaos/{id}/status")
  @RequiresPermission("securityplus:write:assurance")
  @Transactional
  fun updateChaosStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecPlusChaosStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusChaosExperimentDto> = ApiResponse.ok(service.updateChaosStatus(id, hospitalId(principal), req))

  @GetMapping("/incident-response")
  @RequiresPermission("securityplus:read:assurance")
  @Transactional(readOnly = true)
  fun incidentResponseCases(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecPlusIncidentResponseCaseDto>> = ApiResponse.ok(service.incidentResponseCases(hospitalId(principal), status))

  @PostMapping("/incident-response")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("securityplus:manage:incident")
  @Transactional
  fun createIncidentResponse(
    @RequestBody req: SecPlusIncidentResponseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusIncidentResponseCaseDto> = ApiResponse.ok(service.createIncidentResponse(hospitalId(principal), req))

  @PatchMapping("/incident-response/{id}/status")
  @RequiresPermission("securityplus:manage:incident")
  @Transactional
  fun updateIncidentResponseStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecPlusIncidentResponseStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusIncidentResponseCaseDto> = ApiResponse.ok(service.updateIncidentResponseStatus(id, hospitalId(principal), req))

  @GetMapping("/breach-notifications")
  @RequiresPermission("securityplus:read:assurance")
  @Transactional(readOnly = true)
  fun breachNotifications(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecPlusBreachNotificationDto>> = ApiResponse.ok(service.breachNotifications(hospitalId(principal), status))

  @PostMapping("/breach-notifications")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("securityplus:manage:incident")
  @Transactional
  fun createBreachNotification(
    @RequestBody req: SecPlusBreachNotificationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusBreachNotificationDto> = ApiResponse.ok(service.createBreachNotification(hospitalId(principal), req))

  @PatchMapping("/breach-notifications/{id}/status")
  @RequiresPermission("securityplus:manage:incident")
  @Transactional
  fun updateBreachStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecPlusBreachStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusBreachNotificationDto> = ApiResponse.ok(service.updateBreachStatus(id, hospitalId(principal), req))

  @GetMapping("/vapt")
  @RequiresPermission("securityplus:read:assurance")
  @Transactional(readOnly = true)
  fun vaptEngagements(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecPlusVaptEngagementDto>> = ApiResponse.ok(service.vaptEngagements(hospitalId(principal), status))

  @PostMapping("/vapt")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("securityplus:write:assurance")
  @Transactional
  fun createVaptEngagement(
    @RequestBody req: SecPlusVaptEngagementRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusVaptEngagementDto> = ApiResponse.ok(service.createVaptEngagement(hospitalId(principal), req))

  @PatchMapping("/vapt/{id}/status")
  @RequiresPermission("securityplus:write:assurance")
  @Transactional
  fun updateVaptStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecPlusVaptStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusVaptEngagementDto> = ApiResponse.ok(service.updateVaptStatus(id, hospitalId(principal), req))

  @GetMapping("/sbom")
  @RequiresPermission("securityplus:read:assurance")
  @Transactional(readOnly = true)
  fun sbomComponents(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecPlusSbomComponentDto>> = ApiResponse.ok(service.sbomComponents(hospitalId(principal), status))

  @PostMapping("/sbom")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("securityplus:write:assurance")
  @Transactional
  fun createSbomComponent(
    @RequestBody req: SecPlusSbomComponentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusSbomComponentDto> = ApiResponse.ok(service.createSbomComponent(hospitalId(principal), req))

  @GetMapping("/key-custody")
  @RequiresPermission("securityplus:read:assurance")
  @Transactional(readOnly = true)
  fun keyCustodyRecords(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SecPlusKeyCustodyRecordDto>> = ApiResponse.ok(service.keyCustodyRecords(hospitalId(principal), status))

  @PostMapping("/key-custody")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("securityplus:write:assurance")
  @Transactional
  fun createKeyCustodyRecord(
    @RequestBody req: SecPlusKeyCustodyRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusKeyCustodyRecordDto> = ApiResponse.ok(service.createKeyCustodyRecord(hospitalId(principal), req))

  @PatchMapping("/key-custody/{id}/status")
  @RequiresPermission("securityplus:write:assurance")
  @Transactional
  fun updateKeyCustodyStatus(
    @PathVariable id: UUID,
    @RequestBody req: SecPlusKeyCustodyStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SecPlusKeyCustodyRecordDto> = ApiResponse.ok(service.updateKeyCustodyStatus(id, hospitalId(principal), req))

  @GetMapping("/summary")
  @RequiresPermission("securityplus:read:assurance")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(hospitalId(principal)))
}
