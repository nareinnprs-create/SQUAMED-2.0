package com.squamed.core.consentengine.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.consentengine.service.ConsentEngineService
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
@RequestMapping("/api/v1/consent-engine")
class ConsentEngineController(
  private val service: ConsentEngineService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/purpose-policies")
  @RequiresPermission("consentengine:read:consent")
  @Transactional(readOnly = true)
  fun purposePolicies(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentEnginePurposePolicyDto>> = ApiResponse.ok(service.purposePolicies(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/purpose-policies")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("consentengine:write:consent")
  @Transactional
  fun createPurposePolicy(
    @RequestBody req: ConsentEnginePurposePolicyRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentEnginePurposePolicyDto> = ApiResponse.ok(service.createPurposePolicy(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/purpose-policies/{id}/status")
  @RequiresPermission("consentengine:write:consent")
  @Transactional
  fun updatePurposePolicyStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConsentEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentEnginePurposePolicyDto> = ApiResponse.ok(service.updatePurposePolicyStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/access-decisions")
  @RequiresPermission("consentengine:read:consent")
  @Transactional(readOnly = true)
  fun accessDecisions(
    @RequestParam(name = "decision", required = false) decision: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentEngineAccessDecisionDto>> =
    ApiResponse.ok(service.accessDecisions(tenantResolver.pinOrDefault(principal, null), decision, patientId))

  @PostMapping("/access-decisions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("consentengine:write:consent")
  @Transactional
  fun createAccessDecision(
    @RequestBody req: ConsentEngineAccessDecisionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentEngineAccessDecisionDto> = ApiResponse.ok(service.createAccessDecision(tenantResolver.pinOrDefault(principal, null), req))

  @PostMapping("/evaluate")
  @RequiresPermission("consentengine:write:consent")
  @Transactional
  fun evaluate(
    @RequestBody req: ConsentEngineEvaluateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentEngineEvaluateResultDto> = ApiResponse.ok(service.evaluate(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/decisions")
  @RequiresPermission("consentengine:read:consent")
  @Transactional(readOnly = true)
  fun decisions(
    @RequestParam(name = "decision", required = false) decision: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentEngineAccessDecisionDto>> =
    ApiResponse.ok(service.accessDecisions(tenantResolver.pinOrDefault(principal, null), decision, patientId))

  @GetMapping("/redaction-rules")
  @RequiresPermission("consentengine:read:consent")
  @Transactional(readOnly = true)
  fun redactionRules(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "purposeCode", required = false) purposeCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentEngineRedactionRuleDto>> =
    ApiResponse.ok(service.redactionRules(tenantResolver.pinOrDefault(principal, null), status, purposeCode))

  @PostMapping("/redaction-rules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("consentengine:write:consent")
  @Transactional
  fun createRedactionRule(
    @RequestBody req: ConsentEngineRedactionRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentEngineRedactionRuleDto> = ApiResponse.ok(service.createRedactionRule(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/redaction-rules/{id}/status")
  @RequiresPermission("consentengine:write:consent")
  @Transactional
  fun updateRedactionRuleStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConsentEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentEngineRedactionRuleDto> = ApiResponse.ok(service.updateRedactionRuleStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/evidence-checks")
  @RequiresPermission("consentengine:read:consent")
  @Transactional(readOnly = true)
  fun evidenceChecks(
    @RequestParam(name = "result", required = false) result: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentEngineEvidenceCheckDto>> = ApiResponse.ok(service.evidenceChecks(tenantResolver.pinOrDefault(principal, null), result))

  @PostMapping("/evidence-checks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("consentengine:write:consent")
  @Transactional
  fun createEvidenceCheck(
    @RequestBody req: ConsentEngineEvidenceCheckRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentEngineEvidenceCheckDto> = ApiResponse.ok(service.createEvidenceCheck(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/breaches")
  @RequiresPermission("consentengine:read:consent")
  @Transactional(readOnly = true)
  fun breaches(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentEngineBreachDto>> = ApiResponse.ok(service.breaches(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/breaches")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("consentengine:manage:breach")
  @Transactional
  fun createBreach(
    @RequestBody req: ConsentEngineBreachRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentEngineBreachDto> = ApiResponse.ok(service.createBreach(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/breaches/{id}/status")
  @RequiresPermission("consentengine:manage:breach")
  @Transactional
  fun updateBreachStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConsentEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentEngineBreachDto> = ApiResponse.ok(service.updateBreachStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/breach-actions")
  @RequiresPermission("consentengine:read:consent")
  @Transactional(readOnly = true)
  fun breachActions(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "breachId", required = false) breachId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsentEngineBreachActionDto>> = ApiResponse.ok(service.breachActions(tenantResolver.pinOrDefault(principal, null), status, breachId))

  @PostMapping("/breach-actions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("consentengine:manage:breach")
  @Transactional
  fun createBreachAction(
    @RequestBody req: ConsentEngineBreachActionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentEngineBreachActionDto> = ApiResponse.ok(service.createBreachAction(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/breach-actions/{id}/status")
  @RequiresPermission("consentengine:manage:breach")
  @Transactional
  fun updateBreachActionStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConsentEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsentEngineBreachActionDto> = ApiResponse.ok(service.updateBreachActionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("consentengine:read:consent")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
