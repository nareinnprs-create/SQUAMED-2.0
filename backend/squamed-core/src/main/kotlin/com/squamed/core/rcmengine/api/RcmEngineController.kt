package com.squamed.core.rcmengine.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.rcmengine.service.RcmEngineService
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
@RequestMapping("/api/v1/rcm-engine")
class RcmEngineController(
  private val service: RcmEngineService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/payer-rule-sets")
  @RequiresPermission("rcmengine:read:rcm")
  @Transactional(readOnly = true)
  fun payerRuleSets(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "payerCode", required = false) payerCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RcmEnginePayerRuleSetDto>> = ApiResponse.ok(service.payerRuleSets(tenantResolver.pinOrDefault(principal, null), status, payerCode))

  @PostMapping("/payer-rule-sets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rcmengine:manage:payer")
  @Transactional
  fun createPayerRuleSet(
    @RequestBody req: RcmEnginePayerRuleSetRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmEnginePayerRuleSetDto> = ApiResponse.ok(service.createPayerRuleSet(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/payer-rule-sets/{id}/status")
  @RequiresPermission("rcmengine:manage:payer")
  @Transactional
  fun updatePayerRuleSetStatus(
    @PathVariable id: UUID,
    @RequestBody req: RcmEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmEnginePayerRuleSetDto> = ApiResponse.ok(service.updatePayerRuleSetStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/payer-rules")
  @RequiresPermission("rcmengine:read:rcm")
  @Transactional(readOnly = true)
  fun payerRules(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "setId", required = false) setId: UUID?,
    @RequestParam(name = "action", required = false) action: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RcmEnginePayerRuleDto>> = ApiResponse.ok(service.payerRules(tenantResolver.pinOrDefault(principal, null), status, setId, action))

  @PostMapping("/payer-rules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rcmengine:manage:payer")
  @Transactional
  fun createPayerRule(
    @RequestBody req: RcmEnginePayerRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmEnginePayerRuleDto> = ApiResponse.ok(service.createPayerRule(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/payer-rules/{id}/status")
  @RequiresPermission("rcmengine:manage:payer")
  @Transactional
  fun updatePayerRuleStatus(
    @PathVariable id: UUID,
    @RequestBody req: RcmEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmEnginePayerRuleDto> = ApiResponse.ok(service.updatePayerRuleStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/scrub-runs")
  @RequiresPermission("rcmengine:read:rcm")
  @Transactional(readOnly = true)
  fun scrubRuns(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "claimRef", required = false) claimRef: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RcmEngineScrubRunDto>> = ApiResponse.ok(service.scrubRuns(tenantResolver.pinOrDefault(principal, null), status, claimRef))

  @PostMapping("/scrub-runs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rcmengine:write:rcm")
  @Transactional
  fun createScrubRun(
    @RequestBody req: RcmEngineScrubRunRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmEngineScrubRunDto> = ApiResponse.ok(service.createScrubRun(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/denial-predictions")
  @RequiresPermission("rcmengine:read:rcm")
  @Transactional(readOnly = true)
  fun denialPredictions(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "riskLevel", required = false) riskLevel: String?,
    @RequestParam(name = "claimRef", required = false) claimRef: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RcmEngineDenialPredictionDto>> =
    ApiResponse.ok(service.denialPredictions(tenantResolver.pinOrDefault(principal, null), status, riskLevel, claimRef))

  @PostMapping("/denial-predictions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rcmengine:write:rcm")
  @Transactional
  fun createDenialPrediction(
    @RequestBody req: RcmEngineDenialPredictionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmEngineDenialPredictionDto> = ApiResponse.ok(service.createDenialPrediction(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/denial-predictions/{id}/status")
  @RequiresPermission("rcmengine:write:rcm")
  @Transactional
  fun updateDenialPredictionStatus(
    @PathVariable id: UUID,
    @RequestBody req: RcmEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmEngineDenialPredictionDto> = ApiResponse.ok(service.updateDenialPredictionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/settlements")
  @RequiresPermission("rcmengine:read:rcm")
  @Transactional(readOnly = true)
  fun settlements(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "claimRef", required = false) claimRef: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RcmEngineSettlementDto>> = ApiResponse.ok(service.settlements(tenantResolver.pinOrDefault(principal, null), status, claimRef))

  @PostMapping("/settlements")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rcmengine:write:rcm")
  @Transactional
  fun createSettlement(
    @RequestBody req: RcmEngineSettlementRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmEngineSettlementDto> = ApiResponse.ok(service.createSettlement(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/settlements/{id}/status")
  @RequiresPermission("rcmengine:write:rcm")
  @Transactional
  fun updateSettlementStatus(
    @PathVariable id: UUID,
    @RequestBody req: RcmEngineSettlementStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmEngineSettlementDto> = ApiResponse.ok(service.updateSettlementStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/reconciliation")
  @RequiresPermission("rcmengine:read:rcm")
  @Transactional(readOnly = true)
  fun reconciliation(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "claimRef", required = false) claimRef: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RcmEngineReconItemDto>> = ApiResponse.ok(service.reconciliation(tenantResolver.pinOrDefault(principal, null), status, claimRef))

  @PostMapping("/reconciliation")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rcmengine:write:rcm")
  @Transactional
  fun createReconItem(
    @RequestBody req: RcmEngineReconItemRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmEngineReconItemDto> = ApiResponse.ok(service.createReconItem(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/reconciliation/{id}/status")
  @RequiresPermission("rcmengine:write:rcm")
  @Transactional
  fun updateReconStatus(
    @PathVariable id: UUID,
    @RequestBody req: RcmEngineReconStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RcmEngineReconItemDto> = ApiResponse.ok(service.updateReconStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("rcmengine:read:rcm")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
