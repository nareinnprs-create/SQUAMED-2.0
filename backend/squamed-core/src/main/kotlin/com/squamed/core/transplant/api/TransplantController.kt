package com.squamed.core.transplant.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.transplant.service.TransplantService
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
@RequestMapping("/api/v1/transplant")
class TransplantController(
  private val transplantService: TransplantService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/cases")
  @RequiresPermission("transplant:read:case")
  @Transactional(readOnly = true)
  fun listCases(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "organType", required = false) organType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TransplantCaseView>> = ApiResponse.ok(transplantService.listCases(status, organType, principal.hospitalId))

  @PostMapping("/cases")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("transplant:write:case")
  @Transactional
  fun createCase(
    @RequestBody dto: TransplantCaseCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TransplantCaseView> =
    ApiResponse.ok(transplantService.createCase(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/cases/{id}")
  @RequiresPermission("transplant:read:case")
  @Transactional(readOnly = true)
  fun getCase(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TransplantCaseDetailView> = ApiResponse.ok(transplantService.getCase(id, principal.hospitalId))

  @PatchMapping("/cases/{id}/status")
  @RequiresPermission("transplant:write:case")
  @Transactional
  fun updateStatus(
    @PathVariable id: UUID,
    @RequestBody dto: TransplantCaseStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TransplantCaseView> = ApiResponse.ok(transplantService.updateStatus(id, dto, principal.userId, principal.hospitalId))

  @PatchMapping("/cases/{id}/notto")
  @RequiresPermission("transplant:manage:registry")
  @Transactional
  fun updateNotto(
    @PathVariable id: UUID,
    @RequestBody dto: TransplantCaseNottoDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TransplantCaseView> = ApiResponse.ok(transplantService.updateNotto(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/workup")
  @RequiresPermission("transplant:read:case")
  @Transactional(readOnly = true)
  fun listWorkup(
    @RequestParam(name = "caseId", required = false) caseId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DonorWorkupView>> = ApiResponse.ok(transplantService.listWorkup(caseId, principal.hospitalId))

  @PatchMapping("/workup/{id}")
  @RequiresPermission("transplant:write:case")
  @Transactional
  fun updateWorkup(
    @PathVariable id: UUID,
    @RequestBody dto: DonorWorkupUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DonorWorkupView> = ApiResponse.ok(transplantService.updateWorkup(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/plans")
  @RequiresPermission("transplant:read:case")
  @Transactional(readOnly = true)
  fun listPlans(
    @RequestParam(name = "caseId", required = false) caseId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ImmunosuppressionPlanView>> = ApiResponse.ok(transplantService.listPlans(caseId, principal.hospitalId))

  @PostMapping("/plans")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("transplant:write:case")
  @Transactional
  fun createPlan(
    @RequestBody dto: ImmunosuppressionPlanCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImmunosuppressionPlanView> = ApiResponse.ok(transplantService.createPlan(dto, principal.userId, principal.hospitalId))

  @PatchMapping("/plans/{id}/status")
  @RequiresPermission("transplant:write:case")
  @Transactional
  fun updatePlanStatus(
    @PathVariable id: UUID,
    @RequestBody dto: ImmunosuppressionPlanStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImmunosuppressionPlanView> = ApiResponse.ok(transplantService.updatePlanStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/followups")
  @RequiresPermission("transplant:read:case")
  @Transactional(readOnly = true)
  fun listFollowups(
    @RequestParam(name = "caseId", required = false) caseId: UUID?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FollowupVisitView>> = ApiResponse.ok(transplantService.listFollowups(caseId, patientId, principal.hospitalId))

  @PostMapping("/followups")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("transplant:write:case")
  @Transactional
  fun createFollowup(
    @RequestBody dto: FollowupVisitCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FollowupVisitView> = ApiResponse.ok(transplantService.createFollowup(dto, principal.userId, principal.hospitalId))

  @GetMapping("/summary")
  @RequiresPermission("transplant:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TransplantSummaryView> = ApiResponse.ok(transplantService.summary(principal.hospitalId))
}
