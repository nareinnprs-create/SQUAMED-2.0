package com.squamed.core.platformops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.platformops.service.AlertEvaluationService
import com.squamed.core.platformops.service.AssuranceService
import com.squamed.core.platformops.service.IncidentService
import com.squamed.core.platformops.service.ReliabilityService
import com.squamed.core.platformops.service.SecurityService
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/platform-ops/observability")
class ObservabilityEvaluationController(
  private val alertEvaluationService: AlertEvaluationService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/alert-evaluations")
  @RequiresPermission("platform-ops:read:observability")
  fun evaluations(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AlertEvalView>> = ApiResponse.ok(alertEvaluationService.evaluations(tenantResolver.pin(principal, null)))

  @PostMapping("/alert-rules/evaluate")
  @RequiresPermission("platform-ops:manage:observability")
  fun evaluate(
    @RequestBody(required = false) req: AlertEvaluateRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AlertEvalView>> =
    ApiResponse.ok(
      alertEvaluationService.evaluate(
        req ?: AlertEvaluateRequest(),
        tenantResolver.pin(principal, null),
        principal.userId,
      ),
    )
}

@RestController
@RequestMapping("/api/v1/platform-ops/security")
class AssuranceController(
  private val assuranceService: AssuranceService,
  private val incidentService: IncidentService,
  private val securityService: SecurityService,
  private val reliabilityService: ReliabilityService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/vapt/findings")
  @RequiresPermission("platform-ops:read:assurance")
  fun vaptFindings(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VaptFindingView>> = ApiResponse.ok(assuranceService.vaptFindings(tenantResolver.pin(principal, null)))

  @PostMapping("/vapt/findings")
  @RequiresPermission("platform-ops:manage:assurance")
  fun createVaptFinding(
    @RequestBody req: VaptFindingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VaptFindingView> = ApiResponse.ok(assuranceService.createVaptFinding(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @PatchMapping("/vapt/findings/{id}")
  @RequiresPermission("platform-ops:manage:assurance")
  fun updateVaptFinding(
    @PathVariable id: UUID,
    @RequestBody req: VaptFindingUpdateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VaptFindingView> = ApiResponse.ok(assuranceService.updateVaptFinding(id, req, principal.hospitalId, principal.userId))

  @GetMapping("/vapt/checklist")
  @RequiresPermission("platform-ops:read:assurance")
  fun vaptChecklist(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ChecklistView>> = ApiResponse.ok(reliabilityService.checklist("VAPT", tenantResolver.pin(principal, null)))

  @GetMapping("/vapt/findings.csv", produces = [MediaType.TEXT_PLAIN_VALUE])
  @RequiresPermission("platform-ops:read:assurance")
  fun exportVaptCsv(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> {
    val rows = assuranceService.vaptFindings(tenantResolver.pin(principal, null))

    fun esc(value: Any?): String = "\"" + (value?.toString() ?: "").replace("\"", "\"\"") + "\""
    val header = listOf("id", "scanType", "title", "severity", "status", "cvss", "component", "owner", "dueDate", "remediation")
    val body =
      buildString {
        appendLine(header.joinToString(",") { esc(it) })
        rows.forEach { row ->
          appendLine(
            listOf(row.id, row.scanType, row.title, row.severity, row.status, row.cvss, row.component, row.owner, row.dueDate, row.remediation)
              .joinToString(",") { esc(it) },
          )
        }
      }
    return ResponseEntity
      .ok()
      .header("Content-Disposition", "attachment; filename=vapt-findings.csv")
      .contentType(MediaType.parseMediaType("text/csv"))
      .body(body)
  }

  @GetMapping("/incidents")
  @RequiresPermission("platform-ops:read:assurance")
  fun incidents(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<IncidentView>> = ApiResponse.ok(incidentService.list(tenantResolver.pin(principal, null)))

  @PostMapping("/incidents")
  @RequiresPermission("platform-ops:manage:incident")
  fun createIncident(
    @RequestBody req: IncidentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IncidentView> = ApiResponse.ok(incidentService.create(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @PatchMapping("/incidents/{id}")
  @RequiresPermission("platform-ops:manage:incident")
  fun updateIncident(
    @PathVariable id: UUID,
    @RequestBody req: IncidentUpdateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IncidentView> = ApiResponse.ok(incidentService.update(id, req, principal.hospitalId, principal.userId))

  @PostMapping("/incidents/{id}/events")
  @RequiresPermission("platform-ops:manage:incident")
  fun addIncidentEvent(
    @PathVariable id: UUID,
    @RequestBody req: IncidentEventRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IncidentEventView> = ApiResponse.ok(incidentService.addEvent(id, req, principal.hospitalId, principal.userId))

  @GetMapping("/incidents/checklist")
  @RequiresPermission("platform-ops:read:assurance")
  fun incidentChecklist(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ChecklistView>> = ApiResponse.ok(reliabilityService.checklist("INCIDENT_RESPONSE", tenantResolver.pin(principal, null)))

  @GetMapping("/encryption-status")
  @RequiresPermission("platform-ops:read:assurance")
  fun encryptionStatus(): ApiResponse<EncryptionStatusView> = ApiResponse.ok(assuranceService.encryptionStatus())

  @GetMapping("/assurance-summary")
  @RequiresPermission("platform-ops:read:assurance")
  fun assuranceSummary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AssuranceSummaryView> = ApiResponse.ok(assuranceService.summary(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/kms-status")
  @RequiresPermission("platform-ops:read:security")
  fun kmsStatus(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> {
    val status = assuranceService.encryptionStatus().kms
    val rotations = securityService.kmsRotations(tenantResolver.pin(principal, null))
    val due =
      rotations.filter {
        it.status == "ACTIVE" && (
          it.nextRotationAt == null ||
            it.nextRotationAt!!.isBefore(
              java.time.Instant
                .now()
                .plusSeconds(7 * 24 * 3600),
            )
        )
      }
    return ApiResponse.ok(
      mapOf(
        "kms" to status,
        "activeKeys" to rotations.count { it.status == "ACTIVE" },
        "dueWithin7Days" to due.size,
        "due" to due,
      ),
    )
  }

  @PostMapping("/kms-rotations/rotate")
  @RequiresPermission("platform-ops:manage:security")
  fun rotateKmsKey(
    @RequestBody req: KmsRotateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<KmsRotationView> = ApiResponse.ok(securityService.rotateKmsKey(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @GetMapping("/tenant-isolation-suite")
  @RequiresPermission("platform-ops:read:security")
  fun tenantIsolationSuite(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TenantIsolationCheckView> =
    ApiResponse.ok(
      securityService.tenantIsolationCheck(
        tenantResolver.pinOrDefault(principal, null),
        principal.hospitalId,
      ),
    )
}

@RestController
@RequestMapping("/api/v1/platform-ops/reliability")
class ReliabilityDrillController(
  private val reliabilityService: ReliabilityService,
  private val tenantResolver: TenantResolver,
) {
  @PostMapping("/backup-drills/restore-drill")
  @RequiresPermission("platform-ops:manage:reliability")
  fun runRestoreDrill(
    @RequestBody(required = false) req: DrRestoreDrillRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DrRestoreDrillView> =
    ApiResponse.ok(
      reliabilityService.runRestoreDrill(
        req ?: DrRestoreDrillRequest(),
        tenantResolver.pinOrDefault(principal, req?.hospitalId),
        principal.userId,
      ),
    )
}
