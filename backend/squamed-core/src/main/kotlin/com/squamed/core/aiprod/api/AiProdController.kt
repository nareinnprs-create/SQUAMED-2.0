package com.squamed.core.aiprod.api

import com.squamed.core.aiprod.service.AiProdService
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
@RequestMapping("/api/v1/ai-production")
class AiProdController(
  private val service: AiProdService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/asr-sessions")
  @RequiresPermission("aiprod:read:ai")
  @Transactional(readOnly = true)
  fun asrSessions(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiProdAsrSessionDto>> = ApiResponse.ok(service.asrSessions(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/asr-sessions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun createAsrSession(
    @RequestBody req: AiProdAsrSessionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdAsrSessionDto> = ApiResponse.ok(service.createAsrSession(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/asr-sessions/{id}/status")
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun updateAsrSessionStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiProdStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdAsrSessionDto> = ApiResponse.ok(service.updateAsrSessionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/transcript-segments")
  @RequiresPermission("aiprod:read:ai")
  @Transactional(readOnly = true)
  fun transcriptSegments(
    @RequestParam(name = "asrSessionId", required = false) asrSessionId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiProdTranscriptSegmentDto>> =
    ApiResponse.ok(service.transcriptSegments(tenantResolver.pinOrDefault(principal, null), asrSessionId, status))

  @PostMapping("/transcript-segments")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun createTranscriptSegment(
    @RequestBody req: AiProdTranscriptSegmentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdTranscriptSegmentDto> = ApiResponse.ok(service.createTranscriptSegment(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/transcript-segments/{id}/status")
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun updateTranscriptSegmentStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiProdStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdTranscriptSegmentDto> = ApiResponse.ok(service.updateTranscriptSegmentStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/rag-queries")
  @RequiresPermission("aiprod:read:ai")
  @Transactional(readOnly = true)
  fun ragQueries(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiProdRagQueryDto>> = ApiResponse.ok(service.ragQueries(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/rag-queries")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun createRagQuery(
    @RequestBody req: AiProdRagQueryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdRagQueryDto> = ApiResponse.ok(service.createRagQuery(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/rag-queries/{id}/status")
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun updateRagQueryStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiProdStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdRagQueryDto> = ApiResponse.ok(service.updateRagQueryStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/rag-citations")
  @RequiresPermission("aiprod:read:ai")
  @Transactional(readOnly = true)
  fun ragCitations(
    @RequestParam(name = "ragQueryId", required = false) ragQueryId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiProdRagCitationDto>> = ApiResponse.ok(service.ragCitations(tenantResolver.pinOrDefault(principal, null), status, ragQueryId))

  @PostMapping("/rag-citations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun createRagCitation(
    @RequestBody req: AiProdRagCitationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdRagCitationDto> = ApiResponse.ok(service.createRagCitation(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/rag-citations/{id}/status")
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun updateRagCitationStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiProdStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdRagCitationDto> = ApiResponse.ok(service.updateRagCitationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/eval-datasets")
  @RequiresPermission("aiprod:read:ai")
  @Transactional(readOnly = true)
  fun evalDatasets(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiProdEvalDatasetDto>> = ApiResponse.ok(service.evalDatasets(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/eval-datasets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun createEvalDataset(
    @RequestBody req: AiProdEvalDatasetRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdEvalDatasetDto> = ApiResponse.ok(service.createEvalDataset(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/eval-datasets/{id}/status")
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun updateEvalDatasetStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiProdStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdEvalDatasetDto> = ApiResponse.ok(service.updateEvalDatasetStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/eval-cases")
  @RequiresPermission("aiprod:read:ai")
  @Transactional(readOnly = true)
  fun evalCases(
    @RequestParam(name = "datasetId", required = false) datasetId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiProdEvalCaseDto>> = ApiResponse.ok(service.evalCases(tenantResolver.pinOrDefault(principal, null), status, datasetId))

  @PostMapping("/eval-cases")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun createEvalCase(
    @RequestBody req: AiProdEvalCaseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdEvalCaseDto> = ApiResponse.ok(service.createEvalCase(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/eval-cases/{id}/status")
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun updateEvalCaseStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiProdStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdEvalCaseDto> = ApiResponse.ok(service.updateEvalCaseStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/eval-results")
  @RequiresPermission("aiprod:read:ai")
  @Transactional(readOnly = true)
  fun evalResults(
    @RequestParam(name = "modelCode", required = false) modelCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiProdEvalResultDto>> = ApiResponse.ok(service.evalResults(tenantResolver.pinOrDefault(principal, null), status, modelCode))

  @PostMapping("/eval-results")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun createEvalResult(
    @RequestBody req: AiProdEvalResultRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdEvalResultDto> = ApiResponse.ok(service.createEvalResult(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/drift-metrics")
  @RequiresPermission("aiprod:read:ai")
  @Transactional(readOnly = true)
  fun driftMetrics(
    @RequestParam(name = "modelCode", required = false) modelCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiProdDriftMetricDto>> = ApiResponse.ok(service.driftMetrics(tenantResolver.pinOrDefault(principal, null), status, modelCode))

  @PostMapping("/drift-metrics")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun createDriftMetric(
    @RequestBody req: AiProdDriftMetricRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdDriftMetricDto> = ApiResponse.ok(service.createDriftMetric(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/drift-metrics/{id}/status")
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun updateDriftMetricStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiProdStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdDriftMetricDto> = ApiResponse.ok(service.updateDriftMetricStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/shadow-runs")
  @RequiresPermission("aiprod:read:ai")
  @Transactional(readOnly = true)
  fun shadowRuns(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiProdShadowRunDto>> = ApiResponse.ok(service.shadowRuns(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/shadow-runs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun createShadowRun(
    @RequestBody req: AiProdShadowRunRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdShadowRunDto> = ApiResponse.ok(service.createShadowRun(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/shadow-runs/{id}/status")
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun updateShadowRunStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiProdStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdShadowRunDto> = ApiResponse.ok(service.updateShadowRunStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/feedback")
  @RequiresPermission("aiprod:read:ai")
  @Transactional(readOnly = true)
  fun feedback(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiProdFeedbackDto>> = ApiResponse.ok(service.feedback(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/feedback")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun createFeedback(
    @RequestBody req: AiProdFeedbackRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdFeedbackDto> = ApiResponse.ok(service.createFeedback(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/prompts")
  @RequiresPermission("aiprod:read:ai")
  @Transactional(readOnly = true)
  fun prompts(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiProdPromptDto>> = ApiResponse.ok(service.prompts(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/prompts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun createPrompt(
    @RequestBody req: AiProdPromptRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdPromptDto> = ApiResponse.ok(service.createPrompt(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/prompts/{id}/status")
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun updatePromptStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiProdStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdPromptDto> = ApiResponse.ok(service.updatePromptStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/deployment-targets")
  @RequiresPermission("aiprod:read:ai")
  @Transactional(readOnly = true)
  fun deploymentTargets(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiProdDeploymentTargetDto>> = ApiResponse.ok(service.deploymentTargets(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/deployment-targets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun createDeploymentTarget(
    @RequestBody req: AiProdDeploymentTargetRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdDeploymentTargetDto> = ApiResponse.ok(service.createDeploymentTarget(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/deployment-targets/{id}/status")
  @RequiresPermission("aiprod:approve:model")
  @Transactional
  fun updateDeploymentTargetStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiProdStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdDeploymentTargetDto> = ApiResponse.ok(service.updateDeploymentTargetStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/agent-runs")
  @RequiresPermission("aiprod:read:ai")
  @Transactional(readOnly = true)
  fun agentRuns(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiProdAgentRunDto>> = ApiResponse.ok(service.agentRuns(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/agent-runs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun createAgentRun(
    @RequestBody req: AiProdAgentRunRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdAgentRunDto> = ApiResponse.ok(service.createAgentRun(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/agent-runs/{id}/status")
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun updateAgentRunStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiProdStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdAgentRunDto> = ApiResponse.ok(service.updateAgentRunStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/rollbacks")
  @RequiresPermission("aiprod:read:ai")
  @Transactional(readOnly = true)
  fun rollbacks(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiProdRollbackDto>> = ApiResponse.ok(service.rollbacks(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/rollbacks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiprod:write:ai")
  @Transactional
  fun createRollback(
    @RequestBody req: AiProdRollbackRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdRollbackDto> = ApiResponse.ok(service.createRollback(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/rollbacks/{id}/status")
  @RequiresPermission("aiprod:approve:model")
  @Transactional
  fun updateRollbackStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiProdStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiProdRollbackDto> = ApiResponse.ok(service.updateRollbackStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("aiprod:read:ai")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
