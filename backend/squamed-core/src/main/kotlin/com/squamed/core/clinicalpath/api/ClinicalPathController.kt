package com.squamed.core.clinicalpath.api

import com.squamed.core.clinicalpath.service.ClinPathService
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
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
@RequestMapping("/api/v1/clinical-path")
class ClinPathController(
  private val service: ClinPathService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/pathways")
  @RequiresPermission("clinicalpath:read:case")
  @Transactional(readOnly = true)
  fun pathways(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinPathPathwayDto>> = ApiResponse.ok(service.pathways(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/pathways")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalpath:write:case")
  @Transactional
  fun createPathway(
    @RequestBody req: ClinPathPathwayRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinPathPathwayDto> = ApiResponse.ok(service.createPathway(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/pathways/{id}/status")
  @RequiresPermission("clinicalpath:approve:pathway")
  @Transactional
  fun updatePathwayStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinPathStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinPathPathwayDto> = ApiResponse.ok(service.updatePathwayStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/pathway-steps")
  @RequiresPermission("clinicalpath:read:case")
  @Transactional(readOnly = true)
  fun pathwaySteps(
    @RequestParam(name = "pathwayId", required = false) pathwayId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinPathStepDto>> = ApiResponse.ok(service.pathwaySteps(tenantResolver.pinOrDefault(principal, null), pathwayId, status))

  @PostMapping("/pathway-steps")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalpath:write:case")
  @Transactional
  fun createPathwayStep(
    @RequestBody req: ClinPathStepRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinPathStepDto> = ApiResponse.ok(service.createPathwayStep(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/pathway-steps/{id}/status")
  @RequiresPermission("clinicalpath:write:case")
  @Transactional
  fun updatePathwayStepStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinPathStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinPathStepDto> = ApiResponse.ok(service.updatePathwayStepStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/order-sets")
  @RequiresPermission("clinicalpath:read:case")
  @Transactional(readOnly = true)
  fun orderSets(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinPathOrderSetDto>> = ApiResponse.ok(service.orderSets(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/order-sets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalpath:write:case")
  @Transactional
  fun createOrderSet(
    @RequestBody req: ClinPathOrderSetRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinPathOrderSetDto> = ApiResponse.ok(service.createOrderSet(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/order-sets/{id}/status")
  @RequiresPermission("clinicalpath:write:case")
  @Transactional
  fun updateOrderSetStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinPathStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinPathOrderSetDto> = ApiResponse.ok(service.updateOrderSetStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/order-set-lines")
  @RequiresPermission("clinicalpath:read:case")
  @Transactional(readOnly = true)
  fun orderSetLines(
    @RequestParam(name = "orderSetTemplateId", required = false) orderSetTemplateId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinPathOrderSetLineDto>> =
    ApiResponse.ok(service.orderSetLines(tenantResolver.pinOrDefault(principal, null), orderSetTemplateId, status))

  @PostMapping("/order-set-lines")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalpath:write:case")
  @Transactional
  fun createOrderSetLine(
    @RequestBody req: ClinPathOrderSetLineRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinPathOrderSetLineDto> = ApiResponse.ok(service.createOrderSetLine(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/order-set-lines/{id}/status")
  @RequiresPermission("clinicalpath:write:case")
  @Transactional
  fun updateOrderSetLineStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinPathStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinPathOrderSetLineDto> = ApiResponse.ok(service.updateOrderSetLineStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/cds-rules")
  @RequiresPermission("clinicalpath:read:case")
  @Transactional(readOnly = true)
  fun cdsRules(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinPathCdsRuleDto>> = ApiResponse.ok(service.cdsRules(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/cds-rules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalpath:write:case")
  @Transactional
  fun createCdsRule(
    @RequestBody req: ClinPathCdsRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinPathCdsRuleDto> = ApiResponse.ok(service.createCdsRule(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/cds-rules/{id}/status")
  @RequiresPermission("clinicalpath:write:case")
  @Transactional
  fun updateCdsRuleStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinPathStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinPathCdsRuleDto> = ApiResponse.ok(service.updateCdsRuleStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/cds-overrides")
  @RequiresPermission("clinicalpath:read:case")
  @Transactional(readOnly = true)
  fun cdsOverrides(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "cdsRuleId", required = false) cdsRuleId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinPathCdsOverrideDto>> =
    ApiResponse.ok(service.cdsOverrides(tenantResolver.pinOrDefault(principal, null), patientId, cdsRuleId, status))

  @PostMapping("/cds-overrides")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalpath:write:case")
  @Transactional
  fun createCdsOverride(
    @RequestBody req: ClinPathCdsOverrideRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinPathCdsOverrideDto> = ApiResponse.ok(service.createCdsOverride(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PatchMapping("/cds-overrides/{id}/status")
  @RequiresPermission("clinicalpath:write:case")
  @Transactional
  fun updateCdsOverrideStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinPathStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinPathCdsOverrideDto> = ApiResponse.ok(service.updateCdsOverrideStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/safety-cases")
  @RequiresPermission("clinicalpath:read:case")
  @Transactional(readOnly = true)
  fun safetyCases(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinPathSafetyCaseDto>> = ApiResponse.ok(service.safetyCases(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/safety-cases")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalpath:write:case")
  @Transactional
  fun createSafetyCase(
    @RequestBody req: ClinPathSafetyCaseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinPathSafetyCaseDto> = ApiResponse.ok(service.createSafetyCase(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/safety-cases/{id}/status")
  @RequiresPermission("clinicalpath:write:case")
  @Transactional
  fun updateSafetyCaseStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinPathStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinPathSafetyCaseDto> =
    ApiResponse.ok(service.updateSafetyCaseStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/hazards")
  @RequiresPermission("clinicalpath:read:case")
  @Transactional(readOnly = true)
  fun hazards(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinPathHazardDto>> = ApiResponse.ok(service.hazards(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/hazards")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalpath:write:case")
  @Transactional
  fun createHazard(
    @RequestBody req: ClinPathHazardRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinPathHazardDto> = ApiResponse.ok(service.createHazard(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/hazards/{id}/status")
  @RequiresPermission("clinicalpath:write:case")
  @Transactional
  fun updateHazardStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinPathStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinPathHazardDto> = ApiResponse.ok(service.updateHazardStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/pms")
  @RequiresPermission("clinicalpath:read:case")
  @Transactional(readOnly = true)
  fun pmsRecords(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinPathPmsDto>> = ApiResponse.ok(service.pmsRecords(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/pms")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalpath:write:case")
  @Transactional
  fun createPms(
    @RequestBody req: ClinPathPmsRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinPathPmsDto> = ApiResponse.ok(service.createPms(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/pms/{id}/status")
  @RequiresPermission("clinicalpath:write:case")
  @Transactional
  fun updatePmsStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinPathStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinPathPmsDto> = ApiResponse.ok(service.updatePmsStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/note-templates")
  @RequiresPermission("clinicalpath:read:case")
  @Transactional(readOnly = true)
  fun noteTemplates(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinPathNoteTemplateDto>> = ApiResponse.ok(service.noteTemplates(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/note-templates")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalpath:write:case")
  @Transactional
  fun createNoteTemplate(
    @RequestBody req: ClinPathNoteTemplateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinPathNoteTemplateDto> = ApiResponse.ok(service.createNoteTemplate(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/note-templates/{id}/status")
  @RequiresPermission("clinicalpath:write:case")
  @Transactional
  fun updateNoteTemplateStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinPathStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinPathNoteTemplateDto> = ApiResponse.ok(service.updateNoteTemplateStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("clinicalpath:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
