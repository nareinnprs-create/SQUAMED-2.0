package com.squamed.core.dataplatform.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.dataplatform.service.DataPlatformService
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/data-platform")
class DataPlatformController(
  private val service: DataPlatformService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/warehouse/datasets")
  @RequiresPermission("data-platform:read:warehouse")
  fun datasets(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WarehouseDatasetView>> = ApiResponse.ok(service.datasets(tenantResolver.pin(principal, null)))

  @PostMapping("/warehouse/datasets")
  @RequiresPermission("data-platform:manage:warehouse")
  fun upsertDataset(
    @RequestBody req: WarehouseDatasetRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WarehouseDatasetView> = ApiResponse.ok(service.upsertDataset(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @GetMapping("/warehouse/sync-runs")
  @RequiresPermission("data-platform:read:warehouse")
  fun syncRuns(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SyncRunView>> = ApiResponse.ok(service.syncRuns(tenantResolver.pin(principal, null)))

  @PostMapping("/warehouse/datasets/{id}/sync")
  @RequiresPermission("data-platform:manage:warehouse")
  fun triggerSync(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SyncRunView> =
    ApiResponse.ok(
      service.triggerSync(
        id,
        principal.hospitalId,
        tenantResolver.pin(principal, null),
        principal.userId,
      ),
    )

  @GetMapping("/quality/checks")
  @RequiresPermission("data-platform:read:quality")
  fun qualityChecks(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<QualityCheckView>> = ApiResponse.ok(service.qualityChecks(tenantResolver.pin(principal, null)))

  @PostMapping("/quality/checks")
  @RequiresPermission("data-platform:manage:quality")
  fun upsertQualityCheck(
    @RequestBody req: QualityCheckRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<QualityCheckView> = ApiResponse.ok(service.upsertQualityCheck(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @GetMapping("/quality/results")
  @RequiresPermission("data-platform:read:quality")
  fun qualityResults(
    @RequestParam(name = "checkId", required = false) checkId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<QualityResultView>> = ApiResponse.ok(service.qualityResults(tenantResolver.pin(principal, null), checkId))

  @PostMapping("/quality/checks/{id}/run")
  @RequiresPermission("data-platform:manage:quality")
  fun runQualityCheck(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<QualityResultView> =
    ApiResponse.ok(
      service.runQualityCheck(
        id,
        principal.hospitalId,
        tenantResolver.pin(principal, null),
        principal.userId,
      ),
    )

  @PostMapping("/quality/run-all")
  @RequiresPermission("data-platform:manage:quality")
  fun runAllQualityChecks(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<QualityRunSummaryView> =
    ApiResponse.ok(
      service.runAllQualityChecks(
        principal.hospitalId,
        tenantResolver.pin(principal, null),
        principal.userId,
      ),
    )

  @GetMapping("/retention/archival-rules")
  @RequiresPermission("data-platform:read:retention")
  fun archivalRules(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ArchivalRuleView>> = ApiResponse.ok(service.archivalRules(tenantResolver.pin(principal, null)))

  @PostMapping("/retention/archival-rules")
  @RequiresPermission("data-platform:manage:retention")
  fun upsertArchivalRule(
    @RequestBody req: ArchivalRuleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ArchivalRuleView> = ApiResponse.ok(service.upsertArchivalRule(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @PostMapping("/retention/archival-rules/{id}/run")
  @RequiresPermission("data-platform:manage:retention")
  fun runArchivalRule(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ArchivalRunView> =
    ApiResponse.ok(
      service.runArchivalRule(
        id,
        principal.hospitalId,
        tenantResolver.pin(principal, null),
        principal.userId,
      ),
    )

  @GetMapping("/retention/archival-runs")
  @RequiresPermission("data-platform:read:retention")
  fun archivalRuns(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<Map<String, Any?>>> = ApiResponse.ok(service.archivalRuns(tenantResolver.pin(principal, null)))

  @PostMapping("/jobs/run")
  @RequiresPermission("data-platform:manage:retention")
  fun runJobs(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<JobRunSummaryView> = ApiResponse.ok(service.runScheduledJobs(principal.userId))

  @GetMapping("/search/indices")
  @RequiresPermission("data-platform:read:search")
  fun searchIndexes(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SearchIndexConfigView>> = ApiResponse.ok(service.searchIndexes(tenantResolver.pin(principal, null)))

  @PostMapping("/search/indices")
  @RequiresPermission("data-platform:manage:search")
  fun upsertSearchIndex(
    @RequestBody req: SearchIndexConfigRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SearchIndexConfigView> = ApiResponse.ok(service.upsertSearchIndex(req, tenantResolver.pin(principal, req.hospitalId), principal.userId))

  @PostMapping("/search/indices/{id}/reindex")
  @RequiresPermission("data-platform:manage:search")
  fun markSearchIndexReindexed(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SearchIndexConfigView> = ApiResponse.ok(service.markSearchIndexReindexed(id, principal.hospitalId, principal.userId))

  @GetMapping("/search/query")
  @RequiresPermission("data-platform:query:search")
  fun querySearch(
    @RequestParam(name = "q") q: String,
    @RequestParam(name = "index", required = false) index: String?,
    @RequestParam(name = "from", defaultValue = "0") from: Int,
    @RequestParam(name = "size", defaultValue = "20") size: Int,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DataSearchResponseView> =
    ApiResponse.ok(
      service.querySearch(
        q,
        index,
        from,
        size,
        tenantResolver.pin(principal, null),
      ),
    )

  @GetMapping("/search/counts")
  @RequiresPermission("data-platform:query:search")
  fun searchCounts(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Long>> = ApiResponse.ok(service.searchCounts(tenantResolver.pin(principal, null)))
}
