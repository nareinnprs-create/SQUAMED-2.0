package com.squamed.core.ai.api

import com.squamed.core.ai.service.AiExpansionService
import com.squamed.core.ai.service.AiProductionService
import com.squamed.core.ai.service.ClinicalValidationInput
import com.squamed.core.ai.service.ConsentCheckView
import com.squamed.core.ai.service.CostBudgetInput
import com.squamed.core.ai.service.HitlApprovalInput
import com.squamed.core.ai.service.KillSwitchView
import com.squamed.core.ai.service.ModelCardInput
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

data class RedactRequest(
  val text: String,
)

data class KillSwitchRequest(
  val engaged: Boolean,
  val reason: String? = null,
)

data class ApprovalDecisionRequest(
  val reason: String? = null,
)

data class ValidationUpdateRequest(
  val status: String,
  val reviewerNotes: String? = null,
  val cdscoRegistrationNo: String? = null,
)

data class CodingAssistRequest(
  val encounterId: UUID? = null,
  val clinicalText: String? = null,
)

data class BedForecastRequest(
  val horizonHours: Int = 24,
)

@RestController
@RequestMapping("/api/v1/ai")
@com.squamed.core.entitlement.api.RequiresFeature("ai")
class AiProductionController(
  private val productionService: AiProductionService,
  private val expansionService: AiExpansionService,
  private val tenantResolver: TenantResolver,
) {
  // --- M30: model registry --------------------------------------------------
  @GetMapping("/registry/models")
  @RequiresPermission("ai:read:registry")
  fun models(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(productionService.models(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/registry/models")
  @RequiresPermission("ai:manage:registry")
  fun createModel(
    @RequestBody input: ModelCardInput,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> =
    ApiResponse.ok(
      productionService.upsertModel(
        tenantResolver.pinOrDefault(principal, null),
        input,
        principal.userId,
      ),
    )

  @PutMapping("/registry/models/{id}")
  @RequiresPermission("ai:manage:registry")
  fun updateModel(
    @PathVariable id: UUID,
    @RequestBody input: ModelCardInput,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> =
    ApiResponse.ok(
      productionService.updateModel(
        id,
        tenantResolver.pinOrDefault(principal, null),
        input,
        principal.userId,
      ),
    )

  // --- M30: human-in-the-loop approvals -------------------------------------
  @GetMapping("/approvals")
  @RequiresPermission("ai:read:agent")
  fun approvals(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(productionService.approvals(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/approvals")
  @RequiresPermission("ai:chat:agent")
  fun createApproval(
    @RequestBody input: HitlApprovalInput,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(productionService.createApproval(tenantResolver.pinOrDefault(principal, null), input, principal.userId))

  @PostMapping("/approvals/{id}/approve")
  @RequiresPermission("ai:approve:agent")
  fun approve(
    @PathVariable id: UUID,
    @RequestBody(required = false) req: ApprovalDecisionRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> =
    ApiResponse.ok(
      productionService.decideApproval(
        id,
        tenantResolver.pinOrDefault(principal, null),
        "APPROVE",
        req?.reason,
        principal.userId,
      ),
    )

  @PostMapping("/approvals/{id}/reject")
  @RequiresPermission("ai:approve:agent")
  fun reject(
    @PathVariable id: UUID,
    @RequestBody req: ApprovalDecisionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> =
    ApiResponse.ok(
      productionService.decideApproval(
        id,
        tenantResolver.pinOrDefault(principal, null),
        "REJECT",
        req.reason,
        principal.userId,
      ),
    )

  // --- M30: PHI redaction + consent check -----------------------------------
  @PostMapping("/governance/redact")
  @RequiresPermission("ai:chat:agent")
  fun redact(
    @RequestBody req: RedactRequest,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(productionService.redact(req.text))

  @GetMapping("/governance/consent-check")
  @RequiresPermission("ai:read:agent")
  fun consentCheck(
    @RequestParam patientId: UUID,
    @RequestParam(name = "purpose", defaultValue = "treatment") purpose: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentCheckView> = ApiResponse.ok(productionService.consentCheck(tenantResolver.pinOrDefault(principal, null), patientId, purpose))

  // --- M30: kill switch + cost budgets --------------------------------------
  @GetMapping("/governance/kill-switch")
  @RequiresPermission("ai:read:registry")
  fun killSwitch(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<KillSwitchView> = ApiResponse.ok(productionService.killSwitch(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/governance/kill-switch")
  @RequiresPermission("ai:manage:registry")
  fun setKillSwitch(
    @RequestBody req: KillSwitchRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<KillSwitchView> =
    ApiResponse.ok(
      productionService.setKillSwitch(
        tenantResolver.pinOrDefault(principal, null),
        req.engaged,
        req.reason,
        principal.userId,
      ),
    )

  @GetMapping("/governance/cost-budgets")
  @RequiresPermission("ai:read:registry")
  fun costBudgets(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(productionService.budgets(tenantResolver.pinOrDefault(principal, null)))

  @PutMapping("/governance/cost-budgets")
  @RequiresPermission("ai:manage:registry")
  fun updateCostBudget(
    @RequestBody input: CostBudgetInput,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(productionService.updateBudget(tenantResolver.pinOrDefault(principal, null), input, principal.userId))

  // --- M30: CDSCO / clinical validation -------------------------------------
  @GetMapping("/governance/clinical-validations")
  @RequiresPermission("ai:read:registry")
  fun validations(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(productionService.validations(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/governance/clinical-validations")
  @RequiresPermission("ai:manage:registry")
  fun createValidation(
    @RequestBody input: ClinicalValidationInput,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(productionService.createValidation(tenantResolver.pinOrDefault(principal, null), input, principal.userId))

  @PatchMapping("/governance/clinical-validations/{id}")
  @RequiresPermission("ai:manage:registry")
  fun updateValidation(
    @PathVariable id: UUID,
    @RequestBody req: ValidationUpdateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> =
    ApiResponse.ok(
      productionService.updateValidation(
        id,
        tenantResolver.pinOrDefault(principal, null),
        req.status,
        req.reviewerNotes,
        req.cdscoRegistrationNo,
        principal.userId,
      ),
    )

  // --- E2: coding assist ----------------------------------------------------
  @PostMapping("/clinical/coding-assist")
  @RequiresPermission("ai:manage:agent")
  fun codingAssist(
    @RequestBody req: CodingAssistRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> =
    ApiResponse.ok(
      expansionService.codingAssist(
        tenantResolver.pinOrDefault(principal, null),
        req.encounterId,
        req.clinicalText,
        principal.userId,
      ),
    )

  @GetMapping("/clinical/coding-suggestions")
  @RequiresPermission("ai:read:agent")
  fun codingSuggestions(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(expansionService.codingSuggestions(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/clinical/coding-suggestions/{id}/accept")
  @RequiresPermission("ai:manage:agent")
  fun acceptCoding(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(expansionService.reviewCodingSuggestion(id, tenantResolver.pinOrDefault(principal, null), "ACCEPT", principal.userId))

  @PostMapping("/clinical/coding-suggestions/{id}/reject")
  @RequiresPermission("ai:manage:agent")
  fun rejectCoding(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(expansionService.reviewCodingSuggestion(id, tenantResolver.pinOrDefault(principal, null), "REJECT", principal.userId))

  // --- E2: denial prediction ------------------------------------------------
  @PostMapping("/revenue/denial-predictions/scan")
  @RequiresPermission("ai:manage:agent")
  fun scanDenials(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(expansionService.scanDenialPredictions(tenantResolver.pinOrDefault(principal, null), principal.userId))

  @GetMapping("/revenue/denial-predictions")
  @RequiresPermission("ai:read:agent")
  fun denials(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(expansionService.denialPredictions(tenantResolver.pinOrDefault(principal, null)))

  // --- E2: no-show prediction -----------------------------------------------
  @PostMapping("/operations/no-show-predictions/scan")
  @RequiresPermission("ai:manage:agent")
  fun scanNoShows(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(expansionService.scanNoShowPredictions(tenantResolver.pinOrDefault(principal, null), principal.userId))

  @GetMapping("/operations/no-show-predictions")
  @RequiresPermission("ai:read:agent")
  fun noShows(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(expansionService.noShowPredictions(tenantResolver.pinOrDefault(principal, null)))

  // --- E2: bed occupancy + inventory forecasts ------------------------------
  @PostMapping("/operations/bed-forecast")
  @RequiresPermission("ai:manage:agent")
  fun forecastBeds(
    @RequestBody(required = false) req: BedForecastRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> =
    ApiResponse.ok(
      expansionService.forecastBeds(
        tenantResolver.pinOrDefault(principal, null),
        req?.horizonHours ?: 24,
        principal.userId,
      ),
    )

  @GetMapping("/operations/bed-forecast/latest")
  @RequiresPermission("ai:read:agent")
  fun latestBedForecast(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any?> = ApiResponse.ok(expansionService.latestBedForecast(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/operations/inventory-forecast")
  @RequiresPermission("ai:manage:agent")
  fun forecastInventory(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(expansionService.forecastInventory(tenantResolver.pinOrDefault(principal, null), principal.userId))

  @GetMapping("/operations/inventory-forecast")
  @RequiresPermission("ai:read:agent")
  fun inventoryForecast(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(expansionService.inventoryForecasts(tenantResolver.pinOrDefault(principal, null)))

  // --- E2: revenue leakage --------------------------------------------------
  @PostMapping("/revenue/leakage/scan")
  @RequiresPermission("ai:manage:agent")
  fun scanLeakage(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(expansionService.scanRevenueLeakage(tenantResolver.pinOrDefault(principal, null), principal.userId))

  @GetMapping("/revenue/leakage")
  @RequiresPermission("ai:read:agent")
  fun leakage(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(expansionService.leakageFindings(tenantResolver.pinOrDefault(principal, null), status))

  @PatchMapping("/revenue/leakage/{id}")
  @RequiresPermission("ai:manage:agent")
  fun updateLeakage(
    @PathVariable id: UUID,
    @RequestBody body: Map<String, Any?>,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> =
    ApiResponse.ok(
      expansionService.updateLeakageFinding(
        id,
        tenantResolver.pinOrDefault(principal, null),
        body["status"]?.toString() ?: throw IllegalArgumentException("AI_LEAKAGE_STATUS_REQUIRED"),
        principal.userId,
      ),
    )
}
