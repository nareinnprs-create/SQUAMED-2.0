package com.squamed.core.ai.api

import com.squamed.core.ai.service.AiEvidenceService
import com.squamed.core.ai.service.AiWorkflowService
import com.squamed.core.ai.service.ClaimScrubView
import com.squamed.core.ai.service.DischargeSummaryDraftView
import com.squamed.core.ai.service.EdTriageSuggestionView
import com.squamed.core.ai.service.ForecastInsightView
import com.squamed.core.ai.service.ModelEvaluationInput
import com.squamed.core.ai.service.PickerOption
import com.squamed.core.ai.service.PriorAuthCheckView
import com.squamed.core.ai.service.ValidationRunInput
import com.squamed.core.ai.service.WorkflowTaskLinkInput
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

data class EdTriageRequest(
  val registrationId: UUID,
  val locale: String? = null,
)

data class DischargeSummaryRequest(
  val admissionId: UUID,
  val language: String? = null,
)

data class ClaimScrubRequest(
  val claimId: UUID? = null,
  val invoiceId: UUID? = null,
)

data class PriorAuthCheckRequest(
  val preauthId: UUID,
  val providedDocumentTypes: List<String>? = null,
)

data class WorkflowForecastRequest(
  val forecastType: String,
  val horizonHours: Int = 24,
)

data class OutputReviewRequest(
  val status: String,
  val notes: String? = null,
  val editedOutputText: String? = null,
)

data class OutputWorklistRequest(
  val worklist: String,
  val status: String? = null,
)

@RestController
@RequestMapping("/api/v1/ai")
@com.squamed.core.entitlement.api.RequiresFeature("ai")
class AiWorkflowController(
  private val workflowService: AiWorkflowService,
  private val evidenceService: AiEvidenceService,
  private val tenantResolver: TenantResolver,
) {
  // --- Indian clinical / revenue workflows -----------------------------------
  @PostMapping("/workflows/ed-triage")
  @RequiresPermission("ai:run:workflow")
  fun edTriage(
    @RequestBody req: EdTriageRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EdTriageSuggestionView> =
    ApiResponse.ok(
      workflowService.edTriageSuggestion(
        tenantResolver.pinOrDefault(principal, null),
        req.registrationId,
        req.locale,
        principal.userId,
      ),
    )

  @PostMapping("/workflows/discharge-summary")
  @RequiresPermission("ai:run:workflow")
  fun dischargeSummary(
    @RequestBody req: DischargeSummaryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DischargeSummaryDraftView> =
    ApiResponse.ok(
      workflowService.dischargeSummary(
        tenantResolver.pinOrDefault(principal, null),
        req.admissionId,
        req.language,
        principal.userId,
      ),
    )

  @PostMapping("/workflows/claim-scrub")
  @RequiresPermission("ai:run:workflow")
  fun claimScrub(
    @RequestBody req: ClaimScrubRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClaimScrubView> =
    ApiResponse.ok(
      workflowService.claimScrub(
        tenantResolver.pinOrDefault(principal, null),
        req.claimId,
        req.invoiceId,
        principal.userId,
      ),
    )

  @PostMapping("/workflows/prior-auth-check")
  @RequiresPermission("ai:run:workflow")
  fun priorAuthCheck(
    @RequestBody req: PriorAuthCheckRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PriorAuthCheckView> =
    ApiResponse.ok(
      workflowService.priorAuthDocumentCheck(
        tenantResolver.pinOrDefault(principal, null),
        req.preauthId,
        req.providedDocumentTypes,
        principal.userId,
      ),
    )

  @PostMapping("/workflows/forecasts")
  @RequiresPermission("ai:run:workflow")
  fun forecast(
    @RequestBody req: WorkflowForecastRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ForecastInsightView> =
    ApiResponse.ok(
      workflowService.forecast(
        tenantResolver.pinOrDefault(principal, null),
        req.forecastType,
        req.horizonHours,
        principal.userId,
      ),
    )

  @GetMapping("/workflows/forecasts")
  @RequiresPermission("ai:read:output")
  fun forecastHistory(
    @RequestParam(name = "type", required = false) type: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ForecastInsightView>> = ApiResponse.ok(workflowService.forecastHistory(tenantResolver.pinOrDefault(principal, null), type))

  @GetMapping("/workflows/forecasts/{type}/latest")
  @RequiresPermission("ai:read:output")
  fun latestForecast(
    @PathVariable type: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ForecastInsightView?> = ApiResponse.ok(workflowService.latestForecast(tenantResolver.pinOrDefault(principal, null), type))

  // --- searchable pickers (no raw UUID inputs in the AI screens) ------------
  @GetMapping("/workflows/pickers/patients")
  @RequiresPermission("ai:read:output")
  fun pickerPatients(
    @RequestParam(name = "query", required = false) query: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PickerOption>> = ApiResponse.ok(workflowService.pickerPatients(tenantResolver.pinOrDefault(principal, null), query))

  @GetMapping("/workflows/pickers/ed-registrations")
  @RequiresPermission("ai:read:output")
  fun pickerEdRegistrations(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PickerOption>> = ApiResponse.ok(workflowService.pickerEdRegistrations(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/workflows/pickers/encounters")
  @RequiresPermission("ai:read:output")
  fun pickerEncounters(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PickerOption>> = ApiResponse.ok(workflowService.pickerEncounters(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/workflows/pickers/admissions")
  @RequiresPermission("ai:read:output")
  fun pickerAdmissions(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PickerOption>> = ApiResponse.ok(workflowService.pickerAdmissions(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/workflows/pickers/claims")
  @RequiresPermission("ai:read:output")
  fun pickerClaims(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PickerOption>> = ApiResponse.ok(workflowService.pickerClaims(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/workflows/pickers/preauths")
  @RequiresPermission("ai:read:output")
  fun pickerPreauths(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PickerOption>> = ApiResponse.ok(workflowService.pickerPreauths(tenantResolver.pinOrDefault(principal, null)))

  // --- auditable AI outputs, review, task/worklist links --------------------
  @GetMapping("/outputs")
  @RequiresPermission("ai:read:output")
  fun outputs(
    @RequestParam(name = "type", required = false) type: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "worklist", required = false) worklist: String?,
    @RequestParam(name = "limit", required = false, defaultValue = "100") limit: Int,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<com.squamed.core.ai.service.AiOutputView>> =
    ApiResponse.ok(workflowService.outputs(tenantResolver.pinOrDefault(principal, null), type, status, worklist, limit))

  @GetMapping("/outputs/export")
  @RequiresPermission("ai:read:output")
  fun exportOutputs(
    @RequestParam(name = "type", required = false) type: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> =
    ResponseEntity
      .ok()
      .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
      .header("Content-Disposition", "attachment; filename=\"ai-outputs.csv\"")
      .body(workflowService.exportCsv(tenantResolver.pinOrDefault(principal, null), type))

  @GetMapping("/outputs/{id}")
  @RequiresPermission("ai:read:output")
  fun output(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.ai.service.AiOutputView> = ApiResponse.ok(workflowService.output(id, tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/outputs/{id}/print", produces = [MediaType.TEXT_HTML_VALUE])
  @RequiresPermission("ai:read:output")
  fun printOutput(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> =
    ResponseEntity
      .ok()
      .contentType(MediaType.parseMediaType("text/html;charset=UTF-8"))
      .body(workflowService.printHtml(id, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/outputs/{id}/review")
  @RequiresPermission("ai:review:output")
  fun reviewOutput(
    @PathVariable id: UUID,
    @RequestBody req: OutputReviewRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.ai.service.AiOutputView> =
    ApiResponse.ok(
      workflowService.reviewOutput(
        id,
        tenantResolver.pinOrDefault(principal, null),
        req.status,
        req.notes,
        req.editedOutputText,
        principal.userId,
      ),
    )

  @PostMapping("/outputs/{id}/link-task")
  @RequiresPermission("ai:review:output")
  fun linkTask(
    @PathVariable id: UUID,
    @RequestBody(required = false) req: WorkflowTaskLinkInput?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> =
    ApiResponse.ok(
      workflowService.linkTask(
        id,
        tenantResolver.pinOrDefault(principal, null),
        req ?: WorkflowTaskLinkInput(),
        principal.userId,
      ),
    )

  @PostMapping("/outputs/{id}/worklist")
  @RequiresPermission("ai:review:output")
  fun assignWorklist(
    @PathVariable id: UUID,
    @RequestBody req: OutputWorklistRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.ai.service.AiOutputView> =
    ApiResponse.ok(
      workflowService.assignWorklist(
        id,
        tenantResolver.pinOrDefault(principal, null),
        req.worklist,
        req.status,
        principal.userId,
      ),
    )

  @GetMapping("/worklists/{name}")
  @RequiresPermission("ai:read:output")
  fun worklist(
    @PathVariable name: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<com.squamed.core.ai.service.AiOutputView>> = ApiResponse.ok(workflowService.worklist(tenantResolver.pinOrDefault(principal, null), name))

  // --- clinical validation / CDSCO evidence ---------------------------------
  @PostMapping("/governance/model-evaluations")
  @RequiresPermission("ai:manage:evidence")
  fun recordEvaluation(
    @RequestBody input: ModelEvaluationInput,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.ai.domain.AiModelEvaluation> =
    ApiResponse.ok(evidenceService.recordEvaluation(tenantResolver.pinOrDefault(principal, null), input, principal.userId))

  @GetMapping("/governance/model-evaluations")
  @RequiresPermission("ai:read:output")
  fun evaluations(
    @RequestParam(name = "modelKey", required = false) modelKey: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<com.squamed.core.ai.domain.AiModelEvaluation>> =
    ApiResponse.ok(evidenceService.evaluations(tenantResolver.pinOrDefault(principal, null), modelKey))

  @PostMapping("/governance/validation-runs")
  @RequiresPermission("ai:manage:evidence")
  fun recordValidationRun(
    @RequestBody input: ValidationRunInput,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.ai.domain.AiValidationRun> =
    ApiResponse.ok(evidenceService.recordValidationRun(tenantResolver.pinOrDefault(principal, null), input, principal.userId))

  @GetMapping("/governance/validation-runs")
  @RequiresPermission("ai:read:output")
  fun validationRuns(
    @RequestParam(name = "modelKey", required = false) modelKey: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<com.squamed.core.ai.domain.AiValidationRun>> =
    ApiResponse.ok(evidenceService.validationRuns(tenantResolver.pinOrDefault(principal, null), modelKey))

  @GetMapping("/governance/evidence")
  @RequiresPermission("ai:read:output")
  fun evidence(
    @RequestParam(name = "modelKey", required = false) modelKey: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(evidenceService.evidence(tenantResolver.pinOrDefault(principal, null), modelKey))

  @GetMapping("/governance/evidence/export")
  @RequiresPermission("ai:read:output")
  fun exportEvidence(
    @RequestParam(name = "modelKey", required = false) modelKey: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ResponseEntity<String> =
    ResponseEntity
      .ok()
      .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
      .header("Content-Disposition", "attachment; filename=\"ai-validation-evidence.csv\"")
      .body(evidenceService.exportEvidenceCsv(tenantResolver.pinOrDefault(principal, null), modelKey))
}
