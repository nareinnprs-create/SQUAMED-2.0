package com.squamed.core.reliabilityops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.reliabilityops.service.ReliabilityOpsService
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
@RequestMapping("/api/v1/reliability-ops")
class ReliabilityOpsController(
  private val service: ReliabilityOpsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/slos")
  @RequiresPermission("reliabilityops:read:reliability")
  @Transactional(readOnly = true)
  fun slos(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "serviceName", required = false) serviceName: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReliabilityOpsSloDto>> = ApiResponse.ok(service.slos(tenantResolver.pinOrDefault(principal, null), status, serviceName))

  @PostMapping("/slos")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("reliabilityops:write:reliability")
  @Transactional
  fun createSlo(
    @RequestBody req: ReliabilityOpsSloRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReliabilityOpsSloDto> = ApiResponse.ok(service.createSlo(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/slos/{id}/status")
  @RequiresPermission("reliabilityops:write:reliability")
  @Transactional
  fun updateSloStatus(
    @PathVariable id: UUID,
    @RequestBody req: ReliabilityOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReliabilityOpsSloDto> = ApiResponse.ok(service.updateSloStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/alert-rules")
  @RequiresPermission("reliabilityops:read:reliability")
  @Transactional(readOnly = true)
  fun alertRules(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "severity", required = false) severity: String?,
    @RequestParam(name = "sloId", required = false) sloId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReliabilityOpsAlertRuleDto>> = ApiResponse.ok(service.alertRules(tenantResolver.pinOrDefault(principal, null), status, severity, sloId))

  @PostMapping("/alert-rules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("reliabilityops:manage:alert")
  @Transactional
  fun createAlertRule(
    @RequestBody req: ReliabilityOpsAlertRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReliabilityOpsAlertRuleDto> = ApiResponse.ok(service.createAlertRule(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/alert-rules/{id}/status")
  @RequiresPermission("reliabilityops:manage:alert")
  @Transactional
  fun updateAlertRuleStatus(
    @PathVariable id: UUID,
    @RequestBody req: ReliabilityOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReliabilityOpsAlertRuleDto> = ApiResponse.ok(service.updateAlertRuleStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/alert-events")
  @RequiresPermission("reliabilityops:read:reliability")
  @Transactional(readOnly = true)
  fun alertEvents(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "ruleId", required = false) ruleId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReliabilityOpsAlertEventDto>> = ApiResponse.ok(service.alertEvents(tenantResolver.pinOrDefault(principal, null), status, ruleId))

  @PostMapping("/alert-events")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("reliabilityops:manage:alert")
  @Transactional
  fun createAlertEvent(
    @RequestBody req: ReliabilityOpsAlertEventRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReliabilityOpsAlertEventDto> = ApiResponse.ok(service.createAlertEvent(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/alert-events/{id}/status")
  @RequiresPermission("reliabilityops:manage:alert")
  @Transactional
  fun updateAlertEventStatus(
    @PathVariable id: UUID,
    @RequestBody req: ReliabilityOpsAlertEventStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReliabilityOpsAlertEventDto> = ApiResponse.ok(service.updateAlertEventStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/workers")
  @RequiresPermission("reliabilityops:read:reliability")
  @Transactional(readOnly = true)
  fun workers(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReliabilityOpsWorkerDto>> = ApiResponse.ok(service.workers(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/workers")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("reliabilityops:write:reliability")
  @Transactional
  fun createWorker(
    @RequestBody req: ReliabilityOpsWorkerRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReliabilityOpsWorkerDto> = ApiResponse.ok(service.createWorker(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/workers/{id}/status")
  @RequiresPermission("reliabilityops:write:reliability")
  @Transactional
  fun updateWorkerStatus(
    @PathVariable id: UUID,
    @RequestBody req: ReliabilityOpsWorkerStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReliabilityOpsWorkerDto> = ApiResponse.ok(service.updateWorkerStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/circuit-breakers")
  @RequiresPermission("reliabilityops:read:reliability")
  @Transactional(readOnly = true)
  fun circuitBreakers(
    @RequestParam(name = "state", required = false) state: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReliabilityOpsCircuitBreakerDto>> = ApiResponse.ok(service.circuitBreakers(tenantResolver.pinOrDefault(principal, null), state))

  @PostMapping("/circuit-breakers")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("reliabilityops:write:reliability")
  @Transactional
  fun createCircuitBreaker(
    @RequestBody req: ReliabilityOpsCircuitBreakerRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReliabilityOpsCircuitBreakerDto> = ApiResponse.ok(service.createCircuitBreaker(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/circuit-breakers/{id}/status")
  @RequiresPermission("reliabilityops:write:reliability")
  @Transactional
  fun updateCircuitBreakerStatus(
    @PathVariable id: UUID,
    @RequestBody req: ReliabilityOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReliabilityOpsCircuitBreakerDto> = ApiResponse.ok(service.updateCircuitBreakerStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/backup-automation")
  @RequiresPermission("reliabilityops:read:reliability")
  @Transactional(readOnly = true)
  fun backupAutomation(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReliabilityOpsBackupDto>> = ApiResponse.ok(service.backupAutomation(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/backup-automation")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("reliabilityops:write:reliability")
  @Transactional
  fun createBackupJob(
    @RequestBody req: ReliabilityOpsBackupRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReliabilityOpsBackupDto> = ApiResponse.ok(service.createBackupJob(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/backup-automation/{id}/status")
  @RequiresPermission("reliabilityops:write:reliability")
  @Transactional
  fun updateBackupJobStatus(
    @PathVariable id: UUID,
    @RequestBody req: ReliabilityOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReliabilityOpsBackupDto> = ApiResponse.ok(service.updateBackupJobStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/scripts")
  @RequiresPermission("reliabilityops:read:reliability")
  @Transactional(readOnly = true)
  fun scripts(
    @RequestParam(name = "scriptType", required = false) scriptType: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReliabilityOpsScriptDto>> = ApiResponse.ok(service.scripts(tenantResolver.pinOrDefault(principal, null), scriptType, status))

  @PostMapping("/scripts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("reliabilityops:write:reliability")
  @Transactional
  fun createScript(
    @RequestBody req: ReliabilityOpsScriptRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReliabilityOpsScriptDto> = ApiResponse.ok(service.createScript(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/scripts/{id}/status")
  @RequiresPermission("reliabilityops:write:reliability")
  @Transactional
  fun updateScriptStatus(
    @PathVariable id: UUID,
    @RequestBody req: ReliabilityOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReliabilityOpsScriptDto> = ApiResponse.ok(service.updateScriptStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/oncall")
  @RequiresPermission("reliabilityops:read:reliability")
  @Transactional(readOnly = true)
  fun oncallContacts(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "roleCode", required = false) roleCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReliabilityOpsOncallDto>> = ApiResponse.ok(service.oncallContacts(tenantResolver.pinOrDefault(principal, null), status, roleCode))

  @PostMapping("/oncall")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("reliabilityops:write:reliability")
  @Transactional
  fun createOncallContact(
    @RequestBody req: ReliabilityOpsOncallRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReliabilityOpsOncallDto> = ApiResponse.ok(service.createOncallContact(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/oncall/{id}/status")
  @RequiresPermission("reliabilityops:write:reliability")
  @Transactional
  fun updateOncallStatus(
    @PathVariable id: UUID,
    @RequestBody req: ReliabilityOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReliabilityOpsOncallDto> = ApiResponse.ok(service.updateOncallStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("reliabilityops:read:reliability")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
