package com.squamed.core.clinicalsafety.api

import com.squamed.core.clinicalsafety.service.ClinicalSafetyService
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.encounter.api.OrderView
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
@RequestMapping("/api/v1/clinical-safety")
class ClinicalSafetyController(
  private val clinicalSafetyService: ClinicalSafetyService,
  private val tenantResolver: TenantResolver,
) {
  // -- M1 structured context ------------------------------------------------

  @GetMapping("/patients/{patientId}/context-summary")
  @RequiresPermission("clinicalsafety:read:clinicalsafety")
  @Transactional(readOnly = true)
  fun contextSummary(
    @PathVariable patientId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinicalContextSummaryView> = ApiResponse.ok(clinicalSafetyService.contextSummary(patientId, principal.hospitalId))

  @GetMapping("/patients/{patientId}/problems")
  @RequiresPermission("clinicalsafety:read:clinicalsafety")
  @Transactional(readOnly = true)
  fun listProblems(
    @PathVariable patientId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProblemView>> = ApiResponse.ok(clinicalSafetyService.contextSummary(patientId, principal.hospitalId).problems)

  @PostMapping("/patients/{patientId}/problems")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalsafety:write:clinicalsafety")
  @Transactional
  fun createProblem(
    @PathVariable patientId: UUID,
    @RequestBody dto: ProblemCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProblemView> =
    ApiResponse.ok(
      clinicalSafetyService.createProblem(
        patientId,
        dto,
        tenantResolver.pinOrDefault(principal, null),
        principal.userId,
      ),
    )

  @PatchMapping("/problems/{id}/status")
  @RequiresPermission("clinicalsafety:write:clinicalsafety")
  @Transactional
  fun updateProblemStatus(
    @PathVariable id: UUID,
    @RequestBody dto: ProblemStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProblemView> = ApiResponse.ok(clinicalSafetyService.updateProblemStatus(id, dto, principal.hospitalId, principal.userId))

  @GetMapping("/patients/{patientId}/history")
  @RequiresPermission("clinicalsafety:read:clinicalsafety")
  @Transactional(readOnly = true)
  fun listHistory(
    @PathVariable patientId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HistoryEntryView>> = ApiResponse.ok(clinicalSafetyService.contextSummary(patientId, principal.hospitalId).histories)

  @PostMapping("/patients/{patientId}/history")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalsafety:write:clinicalsafety")
  @Transactional
  fun createHistory(
    @PathVariable patientId: UUID,
    @RequestBody dto: HistoryEntryCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HistoryEntryView> =
    ApiResponse.ok(
      clinicalSafetyService.createHistory(
        patientId,
        dto,
        tenantResolver.pinOrDefault(principal, null),
        principal.userId,
      ),
    )

  // -- M2 order sets + pathways + smart order search ------------------------

  @GetMapping("/order-sets")
  @RequiresPermission("clinicalsafety:read:clinicalsafety")
  @Transactional(readOnly = true)
  fun listOrderSets(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OrderSetView>> = ApiResponse.ok(clinicalSafetyService.listOrderSets(principal.hospitalId))

  @GetMapping("/order-sets/{id}")
  @RequiresPermission("clinicalsafety:read:clinicalsafety")
  @Transactional(readOnly = true)
  fun getOrderSet(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OrderSetView> = ApiResponse.ok(clinicalSafetyService.getOrderSet(id, principal.hospitalId))

  @PostMapping("/order-sets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalsafety:write:clinicalsafety")
  @Transactional
  fun createOrderSet(
    @RequestBody dto: OrderSetCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OrderSetView> = ApiResponse.ok(clinicalSafetyService.createOrderSet(dto, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/order-sets/{id}/apply")
  @RequiresPermission("clinicalsafety:write:clinicalsafety")
  @Transactional
  fun applyOrderSet(
    @PathVariable id: UUID,
    @RequestBody dto: ApplyTemplateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OrderView>> = ApiResponse.ok(clinicalSafetyService.applyOrderSet(id, dto, principal, principal.hospitalId))

  @GetMapping("/pathways")
  @RequiresPermission("clinicalsafety:read:clinicalsafety")
  @Transactional(readOnly = true)
  fun listPathways(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PathwayView>> = ApiResponse.ok(clinicalSafetyService.listPathways(principal.hospitalId))

  @PostMapping("/pathways")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalsafety:write:clinicalsafety")
  @Transactional
  fun createPathway(
    @RequestBody dto: PathwayCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PathwayView> = ApiResponse.ok(clinicalSafetyService.createPathway(dto, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/pathways/{id}/apply")
  @RequiresPermission("clinicalsafety:write:clinicalsafety")
  @Transactional
  fun applyPathway(
    @PathVariable id: UUID,
    @RequestBody dto: ApplyTemplateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OrderView>> = ApiResponse.ok(clinicalSafetyService.applyPathway(id, dto, principal, principal.hospitalId))

  @GetMapping("/cpoe/smart-search")
  @RequiresPermission("clinicalsafety:read:clinicalsafety")
  @Transactional(readOnly = true)
  fun smartOrderSearch(
    @RequestParam(name = "query") query: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SmartOrderSuggestionView>> = ApiResponse.ok(clinicalSafetyService.smartOrderSearch(query, principal.hospitalId))

  // -- G5 clinical audit / peer review --------------------------------------

  @PostMapping("/audits")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalsafety:write:clinicalsafety")
  @Transactional
  fun createAudit(
    @RequestBody dto: ClinicalAuditCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinicalAuditView> = ApiResponse.ok(clinicalSafetyService.createAudit(dto, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @GetMapping("/audits")
  @RequiresPermission("clinicalsafety:read:clinicalsafety")
  @Transactional(readOnly = true)
  fun listAudits(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "reviewType", required = false) reviewType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinicalAuditView>> = ApiResponse.ok(clinicalSafetyService.listAudits(principal.hospitalId, status, reviewType))

  @PatchMapping("/audits/{id}/complete")
  @RequiresPermission("clinicalsafety:write:clinicalsafety")
  @Transactional
  fun completeAudit(
    @PathVariable id: UUID,
    @RequestBody dto: ClinicalAuditCompleteDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinicalAuditView> = ApiResponse.ok(clinicalSafetyService.completeAudit(id, dto, principal.hospitalId, principal.userId))

  // -- G5 critical result escalation + acknowledgement ----------------------

  @GetMapping("/critical-results")
  @RequiresPermission("clinicalsafety:read:clinicalsafety")
  @Transactional(readOnly = true)
  fun listCriticalResults(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CriticalResultWorkflowView>> = ApiResponse.ok(clinicalSafetyService.listCriticalResults(principal.hospitalId, status))

  @GetMapping("/critical-results/{id}/escalations")
  @RequiresPermission("clinicalsafety:read:clinicalsafety")
  @Transactional(readOnly = true)
  fun listCriticalResultEscalations(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CriticalResultEscalationView>> = ApiResponse.ok(clinicalSafetyService.listCriticalResultEscalations(id, principal.hospitalId))

  @PostMapping("/critical-results/{id}/escalate")
  @RequiresPermission("clinicalsafety:write:clinicalsafety")
  @Transactional
  fun escalateCriticalResult(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: CriticalResultActionDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CriticalResultWorkflowView> =
    ApiResponse.ok(clinicalSafetyService.escalateCriticalResult(id, dto ?: CriticalResultActionDto(), principal, principal.hospitalId))

  @PostMapping("/critical-results/{id}/acknowledge")
  @RequiresPermission("clinicalsafety:write:clinicalsafety")
  @Transactional
  fun acknowledgeCriticalResult(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: CriticalResultActionDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CriticalResultWorkflowView> =
    ApiResponse.ok(clinicalSafetyService.acknowledgeCriticalResult(id, dto ?: CriticalResultActionDto(), principal, principal.hospitalId))
}
