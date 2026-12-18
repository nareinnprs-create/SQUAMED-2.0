package com.squamed.core.qms.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.qms.service.QmsAuditService
import com.squamed.core.qms.service.QmsIncidentService
import com.squamed.core.qms.service.QmsIndicatorDashboardService
import com.squamed.core.qms.service.QmsMeetingService
import org.springframework.security.core.annotation.AuthenticationPrincipal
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
@RequestMapping("/api/v1/qms")
class QmsDepthController(
  private val incidentService: QmsIncidentService,
  private val auditService: QmsAuditService,
  private val meetingService: QmsMeetingService,
  private val indicatorDashboardService: QmsIndicatorDashboardService,
  private val tenantResolver: TenantResolver,
) {
  // --- Incidents + CAPA linkage -------------------------------------------------
  @PostMapping("/incidents")
  @RequiresPermission("qms:write:qms")
  fun reportIncident(
    @RequestBody dto: IncidentCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(incidentService.create(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/incidents")
  @RequiresPermission("qms:read:qms")
  fun incidents(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "severity", required = false) severity: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(incidentService.list(tenantResolver.pinOrDefault(principal, null), status, severity))

  @GetMapping("/incidents/{id}")
  @RequiresPermission("qms:read:qms")
  fun incident(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(incidentService.get(id, tenantResolver.pinOrDefault(principal, null)))

  @PatchMapping("/incidents/{id}")
  @RequiresPermission("qms:write:qms")
  fun updateIncident(
    @PathVariable id: UUID,
    @RequestBody dto: IncidentUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(incidentService.update(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/incidents/{id}/close")
  @RequiresPermission("qms:write:qms")
  fun closeIncident(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: IncidentCloseDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(incidentService.close(id, tenantResolver.pinOrDefault(principal, null), dto ?: IncidentCloseDto(), principal.userId))

  @PostMapping("/incidents/{id}/capa")
  @RequiresPermission("qms:write:qms")
  fun createCapaForIncident(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: IncidentCapaDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(incidentService.createCapa(id, tenantResolver.pinOrDefault(principal, null), dto ?: IncidentCapaDto(), principal.userId))

  // --- Audit checklist + closure ------------------------------------------------
  @GetMapping("/audits/{id}")
  @RequiresPermission("qms:read:qms")
  fun auditDetail(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(auditService.detail(id, tenantResolver.pinOrDefault(principal, null)))

  @PatchMapping("/audits/{id}")
  @RequiresPermission("qms:write:qms")
  fun updateAudit(
    @PathVariable id: UUID,
    @RequestBody dto: AuditUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(auditService.update(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/audits/{id}/checklist")
  @RequiresPermission("qms:write:qms")
  fun addChecklistItem(
    @PathVariable id: UUID,
    @RequestBody dto: AuditChecklistCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(auditService.addChecklistItem(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PatchMapping("/audits/{id}/checklist/{itemId}")
  @RequiresPermission("qms:write:qms")
  fun updateChecklistItem(
    @PathVariable id: UUID,
    @PathVariable itemId: UUID,
    @RequestBody dto: AuditChecklistUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(auditService.updateChecklistItem(id, itemId, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  // --- Committee meetings -------------------------------------------------------
  @PostMapping("/meetings")
  @RequiresPermission("qms:write:qms")
  fun createMeeting(
    @RequestBody dto: MeetingCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(meetingService.create(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/meetings")
  @RequiresPermission("qms:read:qms")
  fun meetings(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(meetingService.list(tenantResolver.pinOrDefault(principal, null)))

  @PatchMapping("/meetings/{id}")
  @RequiresPermission("qms:write:qms")
  fun updateMeeting(
    @PathVariable id: UUID,
    @RequestBody dto: MeetingUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(meetingService.update(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  // --- NABH / quality indicator dashboard --------------------------------------
  @GetMapping("/indicators/dashboard")
  @RequiresPermission("qms:read:qms")
  fun indicatorDashboard(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(indicatorDashboardService.dashboard(tenantResolver.pinOrDefault(principal, null)))
}
