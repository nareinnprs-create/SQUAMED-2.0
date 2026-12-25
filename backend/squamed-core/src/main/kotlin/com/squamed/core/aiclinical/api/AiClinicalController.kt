package com.squamed.core.aiclinical.api

import com.squamed.core.aiclinical.service.AiClinicalService
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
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
@RequestMapping("/api/v1/ai-clinical")
class AiClinicalController(
  private val service: AiClinicalService,
  private val tenantResolver: TenantResolver,
) {
  @PostMapping("/drafts/generate")
  @RequiresPermission("aiclinical:write:draft")
  @Transactional
  fun generateDraft(
    @RequestBody dto: DraftGenerateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DraftView> =
    ApiResponse.ok(
      service.generateDraft(
        dto,
        tenantResolver.pinOrDefault(principal, dto.hospitalId),
        principal.userId,
      ),
    )

  @GetMapping("/drafts")
  @RequiresPermission("aiclinical:read:draft")
  @Transactional(readOnly = true)
  fun listDrafts(
    @RequestParam(name = "draftType", required = false) draftType: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DraftView>> = ApiResponse.ok(service.listDrafts(draftType, status, patientId, principal.hospitalId))

  @GetMapping("/drafts/{id}")
  @RequiresPermission("aiclinical:read:draft")
  @Transactional(readOnly = true)
  fun getDraft(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DraftView> = ApiResponse.ok(service.getDraft(id, principal.hospitalId))

  @PatchMapping("/drafts/{id}/edit")
  @RequiresPermission("aiclinical:write:draft")
  @Transactional
  fun editDraft(
    @PathVariable id: UUID,
    @RequestBody dto: DraftEditRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DraftView> = ApiResponse.ok(service.editDraft(id, dto, principal.userId, principal.hospitalId))

  @PostMapping("/drafts/{id}/approve")
  @RequiresPermission("aiclinical:approve:draft")
  @Transactional
  fun approveDraft(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: DraftApproveRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DraftView> = ApiResponse.ok(service.approveDraft(id, dto ?: DraftApproveRequest(), principal.userId, principal.hospitalId))

  @PostMapping("/drafts/{id}/reject")
  @RequiresPermission("aiclinical:approve:draft")
  @Transactional
  fun rejectDraft(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: DraftRejectRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DraftView> = ApiResponse.ok(service.rejectDraft(id, dto ?: DraftRejectRequest(), principal.userId, principal.hospitalId))

  @GetMapping("/evaluations")
  @RequiresPermission("aiclinical:read:draft")
  @Transactional(readOnly = true)
  fun listEvaluations(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EvaluationView>> = ApiResponse.ok(service.listEvaluations(principal.hospitalId))

  @PostMapping("/evaluations")
  @RequiresPermission("aiclinical:write:draft")
  @Transactional
  fun createEvaluation(
    @RequestBody dto: EvaluationCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EvaluationView> = ApiResponse.ok(service.createEvaluation(dto, tenantResolver.pinOrDefault(principal, dto.hospitalId)))

  @GetMapping("/audit")
  @RequiresPermission("aiclinical:read:draft")
  @Transactional(readOnly = true)
  fun listAuditEvents(
    @RequestParam(name = "draftId", required = false) draftId: UUID?,
    @RequestParam(name = "eventType", required = false) eventType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AuditEventView>> = ApiResponse.ok(service.listAuditEvents(draftId, eventType, principal.hospitalId))

  @GetMapping("/summary")
  @RequiresPermission("aiclinical:read:draft")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiClinicalSummaryView> = ApiResponse.ok(service.summary(principal.hospitalId))
}
