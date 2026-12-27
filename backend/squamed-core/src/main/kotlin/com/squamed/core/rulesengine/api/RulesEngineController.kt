package com.squamed.core.rulesengine.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.rulesengine.service.RulesEngineService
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
@RequestMapping("/api/v1/rules-engine")
class RulesEngineController(
  private val service: RulesEngineService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/sets")
  @RequiresPermission("rulesengine:read:rule")
  @Transactional(readOnly = true)
  fun sets(
    @RequestParam(name = "domain", required = false) domain: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RuleSetDto>> = ApiResponse.ok(service.sets(tenantResolver.pinOrDefault(principal, null), domain, status))

  @PostMapping("/sets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rulesengine:write:rule")
  @Transactional
  fun createSet(
    @RequestBody req: RuleSetRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RuleSetDto> = ApiResponse.ok(service.createSet(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/sets/{id}/status")
  @RequiresPermission("rulesengine:write:rule")
  @Transactional
  fun updateSetStatus(
    @PathVariable id: UUID,
    @RequestBody req: RuleStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RuleSetDto> = ApiResponse.ok(service.updateSetStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/rules")
  @RequiresPermission("rulesengine:read:rule")
  @Transactional(readOnly = true)
  fun rules(
    @RequestParam(name = "setId", required = false) setId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RuleDefinitionDto>> = ApiResponse.ok(service.rules(tenantResolver.pinOrDefault(principal, null), setId, status))

  @PostMapping("/rules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rulesengine:write:rule")
  @Transactional
  fun createRule(
    @RequestBody req: RuleDefinitionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RuleDefinitionDto> = ApiResponse.ok(service.createRule(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/rules/{id}/status")
  @RequiresPermission("rulesengine:write:rule")
  @Transactional
  fun updateRuleStatus(
    @PathVariable id: UUID,
    @RequestBody req: RuleStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RuleDefinitionDto> = ApiResponse.ok(service.updateRuleStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/evaluations")
  @RequiresPermission("rulesengine:read:rule")
  @Transactional(readOnly = true)
  fun evaluations(
    @RequestParam(name = "setCode", required = false) setCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RuleEvaluationDto>> = ApiResponse.ok(service.evaluations(tenantResolver.pinOrDefault(principal, null), setCode, status))

  @PostMapping("/evaluations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rulesengine:write:rule")
  @Transactional
  fun createEvaluation(
    @RequestBody req: RuleEvaluationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RuleEvaluationDto> = ApiResponse.ok(service.createEvaluation(tenantResolver.pinOrDefault(principal, null), principal.userId, req))

  @GetMapping("/versions")
  @RequiresPermission("rulesengine:read:rule")
  @Transactional(readOnly = true)
  fun versions(
    @RequestParam(name = "ruleId", required = false) ruleId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RuleVersionDto>> = ApiResponse.ok(service.versions(tenantResolver.pinOrDefault(principal, null), ruleId, status))

  @PostMapping("/versions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rulesengine:publish:rule")
  @Transactional
  fun publishVersion(
    @RequestBody req: RuleVersionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RuleVersionDto> = ApiResponse.ok(service.publishVersion(tenantResolver.pinOrDefault(principal, null), principal.userId, req))

  @GetMapping("/test-cases")
  @RequiresPermission("rulesengine:read:rule")
  @Transactional(readOnly = true)
  fun testCases(
    @RequestParam(name = "setId", required = false) setId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RuleTestCaseDto>> = ApiResponse.ok(service.testCases(tenantResolver.pinOrDefault(principal, null), setId, status))

  @PostMapping("/test-cases")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rulesengine:write:rule")
  @Transactional
  fun createTestCase(
    @RequestBody req: RuleTestCaseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RuleTestCaseDto> = ApiResponse.ok(service.createTestCase(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/test-cases/{id}/status")
  @RequiresPermission("rulesengine:write:rule")
  @Transactional
  fun updateTestCaseStatus(
    @PathVariable id: UUID,
    @RequestBody req: RuleStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RuleTestCaseDto> = ApiResponse.ok(service.updateTestCaseStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/test-results")
  @RequiresPermission("rulesengine:read:rule")
  @Transactional(readOnly = true)
  fun testResults(
    @RequestParam(name = "caseId", required = false) caseId: UUID?,
    @RequestParam(name = "result", required = false) result: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RuleTestResultDto>> = ApiResponse.ok(service.testResults(tenantResolver.pinOrDefault(principal, null), caseId, result))

  @PostMapping("/test-results")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("rulesengine:write:rule")
  @Transactional
  fun createTestResult(
    @RequestBody req: RuleTestResultRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RuleTestResultDto> = ApiResponse.ok(service.createTestResult(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("rulesengine:read:rule")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
