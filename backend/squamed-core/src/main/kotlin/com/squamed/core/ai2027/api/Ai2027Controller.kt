package com.squamed.core.ai2027.api

import com.squamed.core.ai2027.service.Ai2027Service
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
@RequestMapping("/api/v1/ai-2027")
class Ai2027Controller(
  private val service: Ai2027Service,
  private val tenantResolver: TenantResolver,
) {
  // --- Ambient sessions -----------------------------------------------------
  @GetMapping("/ambient-sessions")
  @RequiresPermission("ai2027:read:ai")
  @Transactional(readOnly = true)
  fun ambientSessions(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Ai2027AmbientSessionDto>> = ApiResponse.ok(service.ambientSessions(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/ambient-sessions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("ai2027:write:ai")
  @Transactional
  fun createAmbientSession(
    @RequestBody req: Ai2027AmbientSessionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Ai2027AmbientSessionDto> = ApiResponse.ok(service.createAmbientSession(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/ambient-sessions/{id}/status")
  @RequiresPermission("ai2027:approve:ai")
  @Transactional
  fun updateAmbientStatus(
    @PathVariable id: UUID,
    @RequestBody req: Ai2027AmbientStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Ai2027AmbientSessionDto> = ApiResponse.ok(service.updateAmbientStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Copilot queries ------------------------------------------------------
  @GetMapping("/copilot-queries")
  @RequiresPermission("ai2027:read:ai")
  @Transactional(readOnly = true)
  fun copilotQueries(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Ai2027CopilotQueryDto>> = ApiResponse.ok(service.copilotQueries(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/copilot-queries")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("ai2027:write:ai")
  @Transactional
  fun createCopilotQuery(
    @RequestBody req: Ai2027CopilotQueryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Ai2027CopilotQueryDto> = ApiResponse.ok(service.createCopilotQuery(tenantResolver.pinOrDefault(principal, null), principal.userId, req))

  // --- Handover summaries ---------------------------------------------------
  @GetMapping("/handover-summaries")
  @RequiresPermission("ai2027:read:ai")
  @Transactional(readOnly = true)
  fun handoverSummaries(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Ai2027HandoverSummaryDto>> = ApiResponse.ok(service.handoverSummaries(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/handover-summaries")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("ai2027:write:ai")
  @Transactional
  fun createHandoverSummary(
    @RequestBody req: Ai2027HandoverSummaryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Ai2027HandoverSummaryDto> = ApiResponse.ok(service.createHandoverSummary(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/handover-summaries/{id}/status")
  @RequiresPermission("ai2027:approve:ai")
  @Transactional
  fun updateHandoverStatus(
    @PathVariable id: UUID,
    @RequestBody req: Ai2027HandoverStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Ai2027HandoverSummaryDto> =
    ApiResponse.ok(service.updateHandoverStatus(id, tenantResolver.pinOrDefault(principal, null), principal.userId, req))

  // --- Triage predictions ---------------------------------------------------
  @GetMapping("/triage-predictions")
  @RequiresPermission("ai2027:read:ai")
  @Transactional(readOnly = true)
  fun triagePredictions(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Ai2027TriagePredictionDto>> = ApiResponse.ok(service.triagePredictions(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/triage-predictions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("ai2027:write:ai")
  @Transactional
  fun createTriagePrediction(
    @RequestBody req: Ai2027TriagePredictionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Ai2027TriagePredictionDto> = ApiResponse.ok(service.createTriagePrediction(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/triage-predictions/{id}/status")
  @RequiresPermission("ai2027:approve:ai")
  @Transactional
  fun updateTriageStatus(
    @PathVariable id: UUID,
    @RequestBody req: Ai2027TriageStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Ai2027TriagePredictionDto> =
    ApiResponse.ok(service.updateTriageStatus(id, tenantResolver.pinOrDefault(principal, null), principal.userId, req))

  // --- Sepsis scores --------------------------------------------------------
  @GetMapping("/sepsis-scores")
  @RequiresPermission("ai2027:read:ai")
  @Transactional(readOnly = true)
  fun sepsisScores(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Ai2027SepsisScoreDto>> = ApiResponse.ok(service.sepsisScores(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/sepsis-scores")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("ai2027:write:ai")
  @Transactional
  fun createSepsisScore(
    @RequestBody req: Ai2027SepsisScoreRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Ai2027SepsisScoreDto> = ApiResponse.ok(service.createSepsisScore(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/sepsis-scores/{id}/status")
  @RequiresPermission("ai2027:approve:ai")
  @Transactional
  fun updateSepsisStatus(
    @PathVariable id: UUID,
    @RequestBody req: Ai2027SepsisStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Ai2027SepsisScoreDto> = ApiResponse.ok(service.updateSepsisStatus(id, tenantResolver.pinOrDefault(principal, null), principal.userId, req))

  // --- Clinical letter drafts -----------------------------------------------
  @GetMapping("/letter-drafts")
  @RequiresPermission("ai2027:read:ai")
  @Transactional(readOnly = true)
  fun letterDrafts(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Ai2027ClinicalLetterDraftDto>> = ApiResponse.ok(service.letterDrafts(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/letter-drafts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("ai2027:write:ai")
  @Transactional
  fun createLetterDraft(
    @RequestBody req: Ai2027ClinicalLetterDraftRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Ai2027ClinicalLetterDraftDto> = ApiResponse.ok(service.createLetterDraft(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/letter-drafts/{id}/status")
  @RequiresPermission("ai2027:approve:ai")
  @Transactional
  fun updateLetterStatus(
    @PathVariable id: UUID,
    @RequestBody req: Ai2027ClinicalLetterStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Ai2027ClinicalLetterDraftDto> =
    ApiResponse.ok(service.updateLetterStatus(id, tenantResolver.pinOrDefault(principal, null), principal.userId, req))

  // --- Patient engagement runs ----------------------------------------------
  @GetMapping("/engagement-runs")
  @RequiresPermission("ai2027:read:ai")
  @Transactional(readOnly = true)
  fun engagementRuns(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Ai2027PatientEngagementRunDto>> = ApiResponse.ok(service.engagementRuns(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/engagement-runs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("ai2027:write:ai")
  @Transactional
  fun createEngagementRun(
    @RequestBody req: Ai2027PatientEngagementRunRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Ai2027PatientEngagementRunDto> = ApiResponse.ok(service.createEngagementRun(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/engagement-runs/{id}/status")
  @RequiresPermission("ai2027:write:ai")
  @Transactional
  fun updateEngagementStatus(
    @PathVariable id: UUID,
    @RequestBody req: Ai2027PatientEngagementStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Ai2027PatientEngagementRunDto> = ApiResponse.ok(service.updateEngagementStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Trial matches --------------------------------------------------------
  @GetMapping("/trial-matches")
  @RequiresPermission("ai2027:read:ai")
  @Transactional(readOnly = true)
  fun trialMatches(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Ai2027TrialMatchDto>> = ApiResponse.ok(service.trialMatches(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/trial-matches")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("ai2027:write:ai")
  @Transactional
  fun createTrialMatch(
    @RequestBody req: Ai2027TrialMatchRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Ai2027TrialMatchDto> = ApiResponse.ok(service.createTrialMatch(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/trial-matches/{id}/status")
  @RequiresPermission("ai2027:approve:ai")
  @Transactional
  fun updateTrialStatus(
    @PathVariable id: UUID,
    @RequestBody req: Ai2027TrialStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Ai2027TrialMatchDto> = ApiResponse.ok(service.updateTrialStatus(id, tenantResolver.pinOrDefault(principal, null), principal.userId, req))

  // --- Imaging AI routes ----------------------------------------------------
  @GetMapping("/imaging-routes")
  @RequiresPermission("ai2027:read:ai")
  @Transactional(readOnly = true)
  fun imagingRoutes(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Ai2027ImagingAiRouteDto>> = ApiResponse.ok(service.imagingRoutes(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/imaging-routes")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("ai2027:write:ai")
  @Transactional
  fun createImagingRoute(
    @RequestBody req: Ai2027ImagingRouteRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Ai2027ImagingAiRouteDto> = ApiResponse.ok(service.createImagingRoute(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/imaging-routes/{id}/status")
  @RequiresPermission("ai2027:write:ai")
  @Transactional
  fun updateImagingStatus(
    @PathVariable id: UUID,
    @RequestBody req: Ai2027ImagingStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Ai2027ImagingAiRouteDto> = ApiResponse.ok(service.updateImagingStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary --------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("ai2027:read:ai")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
