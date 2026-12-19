package com.squamed.core.qms.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.qms.service.AuditTemplateCreateDto
import com.squamed.core.qms.service.AuditTemplateItemDto
import com.squamed.core.qms.service.CapaActionCreateDto
import com.squamed.core.qms.service.CapaActionUpdateDto
import com.squamed.core.qms.service.CapaVerifyDto
import com.squamed.core.qms.service.ClinicalAuditCreateDto
import com.squamed.core.qms.service.ClinicalAuditUpdateDto
import com.squamed.core.qms.service.MockAuditCreateDto
import com.squamed.core.qms.service.MockAuditItemUpdateDto
import com.squamed.core.qms.service.MockAuditUpdateDto
import com.squamed.core.qms.service.QmsDepthPlusService
import com.squamed.core.qms.service.QmsReadinessService
import com.squamed.core.qms.service.RegulatoryPackGenerateDto
import com.squamed.core.qms.service.RegulatoryPackUpdateDto
import com.squamed.core.qms.service.SopCreateDto
import com.squamed.core.qms.service.TrainingCreateDto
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
class QmsDepthPlusController(
  private val readinessService: QmsReadinessService,
  private val depthService: QmsDepthPlusService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID =
    tenantResolver.pinOrDefault(principal, null) ?: throw IllegalArgumentException("HOSPITAL_REQUIRED")

  // --- E8 CAPA actions + verification ---------------------------------------
  @GetMapping("/capa/{id}/actions")
  @RequiresPermission("qms:read:qms")
  fun capaActions(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(depthService.capaActions(id, hospitalId(principal)))

  @PostMapping("/capa/{id}/actions")
  @RequiresPermission("qms:write:qms")
  fun createCapaAction(
    @PathVariable id: UUID,
    @RequestBody dto: CapaActionCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(depthService.createCapaAction(id, hospitalId(principal), dto, principal.userId))

  @PatchMapping("/capa-actions/{actionId}")
  @RequiresPermission("qms:write:qms")
  fun updateCapaAction(
    @PathVariable actionId: UUID,
    @RequestBody dto: CapaActionUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(depthService.updateCapaAction(actionId, hospitalId(principal), dto, principal.userId))

  @PostMapping("/capa/{id}/verify")
  @RequiresPermission("qms:write:qms")
  fun verifyCapa(
    @PathVariable id: UUID,
    @RequestBody dto: CapaVerifyDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(depthService.verifyCapa(id, hospitalId(principal), dto, principal.userId))

  // --- E8 incident trends ----------------------------------------------------
  @GetMapping("/incidents/trends")
  @RequiresPermission("qms:read:qms")
  fun incidentTrends(
    @RequestParam(name = "months", defaultValue = "6") months: Int,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(depthService.incidentTrends(hospitalId(principal), months))

  // --- E8 audit checklists ---------------------------------------------------
  @PostMapping("/audits/{id}/checklist/bulk")
  @RequiresPermission("qms:write:qms")
  fun addChecklistBulk(
    @PathVariable id: UUID,
    @RequestBody items: List<AuditChecklistCreateDto>,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(depthService.addChecklistItemsBulk(id, hospitalId(principal), items, principal.userId))

  @PostMapping("/audits/{id}/apply-template/{templateId}")
  @RequiresPermission("qms:write:qms")
  fun applyTemplate(
    @PathVariable id: UUID,
    @PathVariable templateId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(depthService.applyAuditTemplate(id, templateId, hospitalId(principal), principal.userId))

  // --- H2 NABH readiness -----------------------------------------------------
  @GetMapping("/nabh/indicators")
  @RequiresPermission("qms:read:qms")
  fun nabhIndicators(): ApiResponse<Any> = ApiResponse.ok(readinessService.nabhIndicators())

  @GetMapping("/nabh/audit-templates")
  @RequiresPermission("qms:read:qms")
  fun auditTemplates(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(readinessService.auditTemplates(hospitalId(principal)))

  @GetMapping("/nabh/audit-templates/{id}")
  @RequiresPermission("qms:read:qms")
  fun auditTemplateDetail(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(readinessService.auditTemplateDetail(id, hospitalId(principal)))

  @PostMapping("/nabh/audit-templates")
  @RequiresPermission("qms:write:qms")
  fun createAuditTemplate(
    @RequestBody dto: AuditTemplateCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(readinessService.createAuditTemplate(hospitalId(principal), dto, principal.userId))

  @PostMapping("/nabh/audit-templates/{id}/items")
  @RequiresPermission("qms:write:qms")
  fun addAuditTemplateItem(
    @PathVariable id: UUID,
    @RequestBody dto: AuditTemplateItemDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(readinessService.addAuditTemplateItem(id, hospitalId(principal), dto, principal.userId))

  @GetMapping("/nabh/mock-audits")
  @RequiresPermission("qms:read:qms")
  fun mockAudits(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(readinessService.mockAudits(hospitalId(principal)))

  @PostMapping("/nabh/mock-audits")
  @RequiresPermission("qms:write:qms")
  fun createMockAudit(
    @RequestBody dto: MockAuditCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(readinessService.createMockAudit(hospitalId(principal), dto, principal.userId))

  @GetMapping("/nabh/mock-audits/{id}")
  @RequiresPermission("qms:read:qms")
  fun mockAuditDetail(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(readinessService.mockAuditDetail(id, hospitalId(principal)))

  @PatchMapping("/nabh/mock-audits/{id}")
  @RequiresPermission("qms:write:qms")
  fun updateMockAudit(
    @PathVariable id: UUID,
    @RequestBody dto: MockAuditUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(readinessService.updateMockAudit(id, hospitalId(principal), dto, principal.userId))

  @PatchMapping("/nabh/mock-audits/{id}/items/{itemId}")
  @RequiresPermission("qms:write:qms")
  fun updateMockAuditItem(
    @PathVariable id: UUID,
    @PathVariable itemId: UUID,
    @RequestBody dto: MockAuditItemUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(readinessService.updateMockAuditItem(id, itemId, hospitalId(principal), dto, principal.userId))

  @PostMapping("/nabh/mock-audits/{id}/complete")
  @RequiresPermission("qms:write:qms")
  fun completeMockAudit(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: AuditCompleteDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(readinessService.completeMockAudit(id, hospitalId(principal), dto?.findings, principal.userId))

  @GetMapping("/nabh/sops")
  @RequiresPermission("qms:read:qms")
  fun sops(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(readinessService.sops(hospitalId(principal)))

  @PostMapping("/nabh/sops")
  @RequiresPermission("qms:write:qms")
  fun createSop(
    @RequestBody dto: SopCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(readinessService.createSop(hospitalId(principal), dto, principal.userId))

  @PostMapping("/nabh/sops/{id}/new-version")
  @RequiresPermission("qms:write:qms")
  fun newSopVersion(
    @PathVariable id: UUID,
    @RequestBody dto: SopCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(readinessService.newSopVersion(id, hospitalId(principal), dto, principal.userId))

  @PatchMapping("/nabh/sops/{id}/status")
  @RequiresPermission("qms:write:qms")
  fun updateSopStatus(
    @PathVariable id: UUID,
    @RequestBody dto: Map<String, String>,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(readinessService.updateSopStatus(id, hospitalId(principal), dto["status"], principal.userId))

  @GetMapping("/nabh/trainings")
  @RequiresPermission("qms:read:qms")
  fun trainings(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(readinessService.trainings(hospitalId(principal)))

  @PostMapping("/nabh/trainings")
  @RequiresPermission("qms:write:qms")
  fun createTraining(
    @RequestBody dto: TrainingCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(readinessService.createTraining(hospitalId(principal), dto, principal.userId))

  @GetMapping("/nabh/clinical-audits")
  @RequiresPermission("qms:read:qms")
  fun clinicalAudits(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(readinessService.clinicalAudits(hospitalId(principal)))

  @PostMapping("/nabh/clinical-audits")
  @RequiresPermission("qms:write:qms")
  fun createClinicalAudit(
    @RequestBody dto: ClinicalAuditCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(readinessService.createClinicalAudit(hospitalId(principal), dto, principal.userId))

  @PatchMapping("/nabh/clinical-audits/{id}")
  @RequiresPermission("qms:write:qms")
  fun updateClinicalAudit(
    @PathVariable id: UUID,
    @RequestBody dto: ClinicalAuditUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(readinessService.updateClinicalAudit(id, hospitalId(principal), dto, principal.userId))

  @GetMapping("/nabh/readiness")
  @RequiresPermission("qms:read:qms")
  fun readiness(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(readinessService.readiness(hospitalId(principal)))

  // --- E8 regulatory submission packs ---------------------------------------
  @GetMapping("/regulatory-packs")
  @RequiresPermission("qms:read:qms")
  fun regulatoryPacks(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(depthService.regulatoryPacks(hospitalId(principal)))

  @PostMapping("/regulatory-packs/generate")
  @RequiresPermission("qms:write:qms")
  fun generateRegulatoryPack(
    @RequestBody dto: RegulatoryPackGenerateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(depthService.generateRegulatoryPack(hospitalId(principal), dto, principal.userId))

  @GetMapping("/regulatory-packs/{id}")
  @RequiresPermission("qms:read:qms")
  fun regulatoryPack(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(depthService.regulatoryPack(id, hospitalId(principal)))

  @PatchMapping("/regulatory-packs/{id}")
  @RequiresPermission("qms:write:qms")
  fun updateRegulatoryPack(
    @PathVariable id: UUID,
    @RequestBody dto: RegulatoryPackUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(depthService.updateRegulatoryPack(id, hospitalId(principal), dto, principal.userId))
}
