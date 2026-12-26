package com.squamed.core.dataplus.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.dataplus.service.DataPlusService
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
@RequestMapping("/api/v1/data-plus")
class DataPlusController(
  private val service: DataPlusService,
  private val tenantResolver: TenantResolver,
) {
  // --- Lineage -------------------------------------------------------------
  @GetMapping("/lineage")
  @RequiresPermission("dataplus:read:data")
  @Transactional(readOnly = true)
  fun lineage(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DataPlusLineageDto>> = ApiResponse.ok(service.lineage(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/lineage")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dataplus:write:data")
  @Transactional
  fun createLineage(
    @RequestBody req: DataPlusLineageRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DataPlusLineageDto> = ApiResponse.ok(service.createLineage(tenantResolver.pinOrDefault(principal, null), req))

  // --- DQ rules ------------------------------------------------------------
  @GetMapping("/dq-rules")
  @RequiresPermission("dataplus:read:data")
  @Transactional(readOnly = true)
  fun dqRules(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DataPlusDqRuleDto>> = ApiResponse.ok(service.dqRules(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/dq-rules")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dataplus:write:data")
  @Transactional
  fun createDqRule(
    @RequestBody req: DataPlusDqRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DataPlusDqRuleDto> = ApiResponse.ok(service.createDqRule(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/dq-rules/{id}/status")
  @RequiresPermission("dataplus:write:data")
  @Transactional
  fun updateDqRuleStatus(
    @PathVariable id: UUID,
    @RequestBody req: DataPlusDqRuleStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DataPlusDqRuleDto> = ApiResponse.ok(service.updateDqRuleStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- DQ runs -------------------------------------------------------------
  @GetMapping("/dq-runs")
  @RequiresPermission("dataplus:read:data")
  @Transactional(readOnly = true)
  fun dqRuns(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "dataset", required = false) dataset: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DataPlusDqRunDto>> = ApiResponse.ok(service.dqRuns(tenantResolver.pinOrDefault(principal, null), status, dataset))

  @PostMapping("/dq-runs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dataplus:write:data")
  @Transactional
  fun createDqRun(
    @RequestBody req: DataPlusDqRunRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DataPlusDqRunDto> = ApiResponse.ok(service.createDqRun(tenantResolver.pinOrDefault(principal, null), req))

  // --- Population metrics --------------------------------------------------
  @GetMapping("/population-metrics")
  @RequiresPermission("dataplus:read:data")
  @Transactional(readOnly = true)
  fun populationMetrics(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "period", required = false) period: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DataPlusPopulationMetricDto>> = ApiResponse.ok(service.populationMetrics(tenantResolver.pinOrDefault(principal, null), status, period))

  @PostMapping("/population-metrics")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dataplus:write:data")
  @Transactional
  fun createPopulationMetric(
    @RequestBody req: DataPlusPopulationMetricRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DataPlusPopulationMetricDto> = ApiResponse.ok(service.createPopulationMetric(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/population-metrics/{id}/status")
  @RequiresPermission("dataplus:write:data")
  @Transactional
  fun updatePopulationMetricStatus(
    @PathVariable id: UUID,
    @RequestBody req: DataPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DataPlusPopulationMetricDto> = ApiResponse.ok(service.updatePopulationMetricStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Research extracts ---------------------------------------------------
  @GetMapping("/research-extracts")
  @RequiresPermission("dataplus:read:data")
  @Transactional(readOnly = true)
  fun researchExtracts(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DataPlusResearchExtractDto>> = ApiResponse.ok(service.researchExtracts(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/research-extracts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dataplus:write:data")
  @Transactional
  fun createResearchExtract(
    @RequestBody req: DataPlusResearchExtractRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DataPlusResearchExtractDto> = ApiResponse.ok(service.createResearchExtract(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/research-extracts/{id}/status")
  @RequiresPermission("dataplus:manage:research")
  @Transactional
  fun updateResearchExtractStatus(
    @PathVariable id: UUID,
    @RequestBody req: DataPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DataPlusResearchExtractDto> =
    ApiResponse.ok(service.updateResearchExtractStatus(id, tenantResolver.pinOrDefault(principal, null), principal.userId, req))

  // --- Registry exports ----------------------------------------------------
  @GetMapping("/registry-exports")
  @RequiresPermission("dataplus:read:data")
  @Transactional(readOnly = true)
  fun registryExports(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DataPlusRegistryExportDto>> = ApiResponse.ok(service.registryExports(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/registry-exports")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dataplus:write:data")
  @Transactional
  fun createRegistryExport(
    @RequestBody req: DataPlusRegistryExportRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DataPlusRegistryExportDto> = ApiResponse.ok(service.createRegistryExport(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/registry-exports/{id}/status")
  @RequiresPermission("dataplus:write:data")
  @Transactional
  fun updateRegistryExportStatus(
    @PathVariable id: UUID,
    @RequestBody req: DataPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DataPlusRegistryExportDto> = ApiResponse.ok(service.updateRegistryExportStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- EMPI candidates -----------------------------------------------------
  @GetMapping("/empi-candidates")
  @RequiresPermission("dataplus:read:data")
  @Transactional(readOnly = true)
  fun empiCandidates(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DataPlusEmpiCandidateDto>> = ApiResponse.ok(service.empiCandidates(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/empi-candidates")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dataplus:write:data")
  @Transactional
  fun createEmpiCandidate(
    @RequestBody req: DataPlusEmpiCandidateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DataPlusEmpiCandidateDto> = ApiResponse.ok(service.createEmpiCandidate(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/empi-candidates/{id}/status")
  @RequiresPermission("dataplus:write:data")
  @Transactional
  fun updateEmpiCandidateStatus(
    @PathVariable id: UUID,
    @RequestBody req: DataPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DataPlusEmpiCandidateDto> =
    ApiResponse.ok(service.updateEmpiCandidateStatus(id, tenantResolver.pinOrDefault(principal, null), principal.userId, req))

  // --- Tenant checks -------------------------------------------------------
  @GetMapping("/tenant-checks")
  @RequiresPermission("dataplus:read:data")
  @Transactional(readOnly = true)
  fun tenantChecks(
    @RequestParam(name = "result", required = false) result: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DataPlusTenantCheckDto>> = ApiResponse.ok(service.tenantChecks(tenantResolver.pinOrDefault(principal, null), result))

  @PostMapping("/tenant-checks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dataplus:write:data")
  @Transactional
  fun createTenantCheck(
    @RequestBody req: DataPlusTenantCheckRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DataPlusTenantCheckDto> = ApiResponse.ok(service.createTenantCheck(tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("dataplus:read:data")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
