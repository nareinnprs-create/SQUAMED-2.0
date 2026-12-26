package com.squamed.core.aigovernance.api

import com.squamed.core.aigovernance.service.AiGovernanceOpsService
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
@RequestMapping("/api/v1/ai-governance")
class AiGovernanceController(
  private val service: AiGovernanceOpsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/models")
  @RequiresPermission("aigovernance:read:model")
  @Transactional(readOnly = true)
  fun listModels(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "modelType", required = false) modelType: String?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ModelView>> = ApiResponse.ok(service.listModels(status, modelType, tenantResolver.pin(principal, hospitalId)))

  @PostMapping("/models")
  @RequiresPermission("aigovernance:write:model")
  @Transactional
  fun createModel(
    @RequestBody dto: ModelCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ModelView> = ApiResponse.ok(service.createModel(dto, tenantResolver.pinOrDefault(principal, dto.hospitalId), principal.userId))

  @PatchMapping("/models/{id}/status")
  @RequiresPermission("aigovernance:write:model")
  @Transactional
  fun updateModelStatus(
    @PathVariable id: UUID,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @RequestBody dto: ModelStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ModelView> = ApiResponse.ok(service.updateModelStatus(id, dto, tenantResolver.pin(principal, hospitalId), principal.userId))

  @GetMapping("/evaluations")
  @RequiresPermission("aigovernance:read:model")
  @Transactional(readOnly = true)
  fun listEvaluations(
    @RequestParam(name = "modelId", required = false) modelId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EvalView>> = ApiResponse.ok(service.listEvaluations(modelId, status, tenantResolver.pin(principal, hospitalId)))

  @PostMapping("/evaluations")
  @RequiresPermission("aigovernance:write:model")
  @Transactional
  fun createEvaluation(
    @RequestBody dto: EvalCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EvalView> = ApiResponse.ok(service.createEvaluation(dto, tenantResolver.pinOrDefault(principal, dto.hospitalId), principal.userId))

  @PatchMapping("/evaluations/{id}/status")
  @RequiresPermission("aigovernance:write:model")
  @Transactional
  fun updateEvaluationStatus(
    @PathVariable id: UUID,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @RequestBody dto: EvalStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EvalView> = ApiResponse.ok(service.updateEvaluationStatus(id, dto, tenantResolver.pin(principal, hospitalId), principal.userId))

  @GetMapping("/bias-checks")
  @RequiresPermission("aigovernance:read:model")
  @Transactional(readOnly = true)
  fun listBiasChecks(
    @RequestParam(name = "modelId", required = false) modelId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BiasCheckView>> = ApiResponse.ok(service.listBiasChecks(modelId, status, tenantResolver.pin(principal, hospitalId)))

  @PostMapping("/bias-checks")
  @RequiresPermission("aigovernance:write:model")
  @Transactional
  fun createBiasCheck(
    @RequestBody dto: BiasCheckCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BiasCheckView> = ApiResponse.ok(service.createBiasCheck(dto, tenantResolver.pinOrDefault(principal, dto.hospitalId), principal.userId))

  @PatchMapping("/bias-checks/{id}/status")
  @RequiresPermission("aigovernance:write:model")
  @Transactional
  fun updateBiasCheckStatus(
    @PathVariable id: UUID,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @RequestBody dto: BiasCheckStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BiasCheckView> = ApiResponse.ok(service.updateBiasCheckStatus(id, dto, tenantResolver.pin(principal, hospitalId), principal.userId))

  @GetMapping("/incidents")
  @RequiresPermission("aigovernance:read:model")
  @Transactional(readOnly = true)
  fun listIncidents(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "severity", required = false) severity: String?,
    @RequestParam(name = "modelId", required = false) modelId: UUID?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<IncidentView>> = ApiResponse.ok(service.listIncidents(status, severity, modelId, tenantResolver.pin(principal, hospitalId)))

  @PostMapping("/incidents")
  @RequiresPermission("aigovernance:manage:governance")
  @Transactional
  fun createIncident(
    @RequestBody dto: IncidentCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IncidentView> = ApiResponse.ok(service.createIncident(dto, tenantResolver.pinOrDefault(principal, dto.hospitalId), principal.userId))

  @PatchMapping("/incidents/{id}/status")
  @RequiresPermission("aigovernance:manage:governance")
  @Transactional
  fun updateIncidentStatus(
    @PathVariable id: UUID,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @RequestBody dto: IncidentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IncidentView> = ApiResponse.ok(service.updateIncidentStatus(id, dto, tenantResolver.pin(principal, hospitalId), principal.userId))

  @GetMapping("/consent-policies")
  @RequiresPermission("aigovernance:read:model")
  @Transactional(readOnly = true)
  fun listConsentPolicies(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentPolicyView>> = ApiResponse.ok(service.listConsentPolicies(status, tenantResolver.pin(principal, hospitalId)))

  @PostMapping("/consent-policies")
  @RequiresPermission("aigovernance:manage:governance")
  @Transactional
  fun createConsentPolicy(
    @RequestBody dto: ConsentPolicyCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentPolicyView> = ApiResponse.ok(service.createConsentPolicy(dto, tenantResolver.pinOrDefault(principal, dto.hospitalId), principal.userId))

  @PatchMapping("/consent-policies/{id}/status")
  @RequiresPermission("aigovernance:manage:governance")
  @Transactional
  fun updateConsentPolicyStatus(
    @PathVariable id: UUID,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @RequestBody dto: ConsentPolicyStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentPolicyView> = ApiResponse.ok(service.updateConsentPolicyStatus(id, dto, tenantResolver.pin(principal, hospitalId), principal.userId))

  @GetMapping("/kill-switches")
  @RequiresPermission("aigovernance:read:model")
  @Transactional(readOnly = true)
  fun listKillSwitches(
    @RequestParam(name = "active", required = false) active: Boolean?,
    @RequestParam(name = "scope", required = false) scope: String?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<KillSwitchView>> = ApiResponse.ok(service.listKillSwitches(active, scope, tenantResolver.pin(principal, hospitalId)))

  @PostMapping("/kill-switches")
  @RequiresPermission("aigovernance:manage:governance")
  @Transactional
  fun createKillSwitch(
    @RequestBody dto: KillSwitchCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<KillSwitchView> = ApiResponse.ok(service.createKillSwitch(dto, tenantResolver.pinOrDefault(principal, dto.hospitalId), principal.userId))

  @PatchMapping("/kill-switches/{id}/status")
  @RequiresPermission("aigovernance:manage:governance")
  @Transactional
  fun updateKillSwitchStatus(
    @PathVariable id: UUID,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @RequestBody dto: KillSwitchStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<KillSwitchView> = ApiResponse.ok(service.updateKillSwitchStatus(id, dto, tenantResolver.pin(principal, hospitalId), principal.userId))

  @GetMapping("/cost-caps")
  @RequiresPermission("aigovernance:read:model")
  @Transactional(readOnly = true)
  fun listCostCaps(
    @RequestParam(name = "periodMonth", required = false) periodMonth: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CostCapView>> = ApiResponse.ok(service.listCostCaps(periodMonth, status, tenantResolver.pin(principal, hospitalId)))

  @PostMapping("/cost-caps")
  @RequiresPermission("aigovernance:manage:governance")
  @Transactional
  fun createCostCap(
    @RequestBody dto: CostCapCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CostCapView> = ApiResponse.ok(service.createOrUpdateCostCap(dto, tenantResolver.pinOrDefault(principal, dto.hospitalId), principal.userId))

  @PatchMapping("/cost-caps/{id}/status")
  @RequiresPermission("aigovernance:manage:governance")
  @Transactional
  fun updateCostCapStatus(
    @PathVariable id: UUID,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @RequestBody dto: CostCapStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CostCapView> = ApiResponse.ok(service.updateCostCapStatus(id, dto, tenantResolver.pin(principal, hospitalId), principal.userId))

  @GetMapping("/summary")
  @RequiresPermission("aigovernance:read:model")
  @Transactional(readOnly = true)
  fun summary(
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiGovernanceSummaryView> = ApiResponse.ok(service.summary(tenantResolver.pin(principal, hospitalId)))
}
