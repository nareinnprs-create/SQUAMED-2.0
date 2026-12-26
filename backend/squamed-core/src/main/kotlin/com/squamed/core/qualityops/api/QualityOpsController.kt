package com.squamed.core.qualityops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.qualityops.service.QualityOpsService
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
@RequestMapping("/api/v1/quality-ops")
class QualityOpsController(
  private val service: QualityOpsService,
  private val tenantResolver: TenantResolver,
) {
  // -- quality indicators --

  @GetMapping("/indicators")
  @RequiresPermission("qualityops:read:indicator")
  @Transactional(readOnly = true)
  fun listIndicators(
    @RequestParam(name = "category", required = false) category: String?,
    @RequestParam(name = "active", required = false) active: Boolean?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<IndicatorView>> = ApiResponse.ok(service.listIndicators(category, active, principal.hospitalId))

  @PostMapping("/indicators")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("qualityops:write:indicator")
  @Transactional
  fun createIndicator(
    @RequestBody dto: IndicatorCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IndicatorView> =
    ApiResponse.ok(service.createIndicator(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/indicators/{id}/status")
  @RequiresPermission("qualityops:write:indicator")
  @Transactional
  fun updateIndicatorStatus(
    @PathVariable id: UUID,
    @RequestBody dto: IndicatorStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IndicatorView> = ApiResponse.ok(service.updateIndicatorStatus(id, dto, principal.userId, principal.hospitalId))

  // -- indicator values --

  @GetMapping("/values")
  @RequiresPermission("qualityops:read:indicator")
  @Transactional(readOnly = true)
  fun listValues(
    @RequestParam(name = "indicatorId", required = false) indicatorId: UUID?,
    @RequestParam(name = "period", required = false) period: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<IndicatorValueView>> = ApiResponse.ok(service.listValues(indicatorId, period, status, principal.hospitalId))

  @PostMapping("/values")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("qualityops:write:indicator")
  @Transactional
  fun createValue(
    @RequestBody dto: IndicatorValueCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IndicatorValueView> =
    ApiResponse.ok(service.createValue(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/values/{id}/status")
  @RequiresPermission("qualityops:write:indicator")
  @Transactional
  fun updateValueStatus(
    @PathVariable id: UUID,
    @RequestBody dto: IndicatorValueStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IndicatorValueView> = ApiResponse.ok(service.updateValueStatus(id, dto, principal.userId, principal.hospitalId))

  // -- clinical audits --

  @GetMapping("/audits")
  @RequiresPermission("qualityops:read:indicator")
  @Transactional(readOnly = true)
  fun listAudits(
    @RequestParam(name = "auditType", required = false) auditType: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "department", required = false) department: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinicalAuditView>> = ApiResponse.ok(service.listAudits(auditType, status, department, principal.hospitalId))

  @PostMapping("/audits")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("qualityops:manage:audit")
  @Transactional
  fun createAudit(
    @RequestBody dto: ClinicalAuditCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinicalAuditView> =
    ApiResponse.ok(service.createAudit(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/audits/{id}/status")
  @RequiresPermission("qualityops:manage:audit")
  @Transactional
  fun updateAuditStatus(
    @PathVariable id: UUID,
    @RequestBody dto: ClinicalAuditStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinicalAuditView> = ApiResponse.ok(service.updateAuditStatus(id, dto, principal.userId, principal.hospitalId))

  // -- CAPA actions --

  @GetMapping("/capa")
  @RequiresPermission("qualityops:read:indicator")
  @Transactional(readOnly = true)
  fun listCapa(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "sourceType", required = false) sourceType: String?,
    @RequestParam(name = "owner", required = false) owner: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CapaView>> = ApiResponse.ok(service.listCapa(status, sourceType, owner, principal.hospitalId))

  @PostMapping("/capa")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("qualityops:manage:audit")
  @Transactional
  fun createCapa(
    @RequestBody dto: CapaCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CapaView> = ApiResponse.ok(service.createCapa(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/capa/{id}/status")
  @RequiresPermission("qualityops:manage:audit")
  @Transactional
  fun updateCapaStatus(
    @PathVariable id: UUID,
    @RequestBody dto: CapaStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CapaView> = ApiResponse.ok(service.updateCapaStatus(id, dto, principal.userId, principal.hospitalId))

  // -- mock surveys --

  @GetMapping("/mock-surveys")
  @RequiresPermission("qualityops:read:indicator")
  @Transactional(readOnly = true)
  fun listSurveys(
    @RequestParam(name = "standard", required = false) standard: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<MockSurveyView>> = ApiResponse.ok(service.listSurveys(standard, status, principal.hospitalId))

  @PostMapping("/mock-surveys")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("qualityops:manage:audit")
  @Transactional
  fun createSurvey(
    @RequestBody dto: MockSurveyCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MockSurveyView> = ApiResponse.ok(service.createSurvey(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/mock-surveys/{id}/status")
  @RequiresPermission("qualityops:manage:audit")
  @Transactional
  fun updateSurveyStatus(
    @PathVariable id: UUID,
    @RequestBody dto: MockSurveyStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<MockSurveyView> = ApiResponse.ok(service.updateSurveyStatus(id, dto, principal.userId, principal.hospitalId))

  // -- patient safety events --

  @GetMapping("/safety-events")
  @RequiresPermission("qualityops:read:indicator")
  @Transactional(readOnly = true)
  fun listSafetyEvents(
    @RequestParam(name = "eventType", required = false) eventType: String?,
    @RequestParam(name = "severity", required = false) severity: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SafetyEventView>> = ApiResponse.ok(service.listSafetyEvents(eventType, severity, status, principal.hospitalId))

  @PostMapping("/safety-events")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("qualityops:write:indicator")
  @Transactional
  fun createSafetyEvent(
    @RequestBody dto: SafetyEventCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SafetyEventView> =
    ApiResponse.ok(service.createSafetyEvent(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/safety-events/{id}/status")
  @RequiresPermission("qualityops:manage:audit")
  @Transactional
  fun updateSafetyEventStatus(
    @PathVariable id: UUID,
    @RequestBody dto: SafetyEventStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SafetyEventView> = ApiResponse.ok(service.updateSafetyEventStatus(id, dto, principal.userId, principal.hospitalId))

  // -- summary --

  @GetMapping("/summary")
  @RequiresPermission("qualityops:read:indicator")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<QualityOpsSummaryView> = ApiResponse.ok(service.summary(principal.hospitalId))
}
