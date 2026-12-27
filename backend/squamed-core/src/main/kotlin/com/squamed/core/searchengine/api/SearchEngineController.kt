package com.squamed.core.searchengine.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.searchengine.service.SearchEngineService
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
@RequestMapping("/api/v1/search-engine")
class SearchEngineController(
  private val service: SearchEngineService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/index")
  @RequiresPermission("searchengine:read:search")
  @Transactional(readOnly = true)
  fun indexEntries(
    @RequestParam(name = "entityType", required = false) entityType: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SearchEngineIndexDto>> = ApiResponse.ok(service.indexEntries(tenantResolver.pinOrDefault(principal, null), entityType, status))

  @PostMapping("/index")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("searchengine:manage:index")
  @Transactional
  fun createIndexEntry(
    @RequestBody req: SearchEngineIndexRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SearchEngineIndexDto> = ApiResponse.ok(service.createIndexEntry(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/index/{id}/status")
  @RequiresPermission("searchengine:manage:index")
  @Transactional
  fun updateIndexStatus(
    @PathVariable id: UUID,
    @RequestBody req: SearchEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SearchEngineIndexDto> = ApiResponse.ok(service.updateIndexStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/query")
  @RequiresPermission("searchengine:read:search")
  @Transactional
  fun query(
    @RequestParam(name = "q", required = false) q: String?,
    @RequestParam(name = "entityType", required = false) entityType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SearchEngineQueryResultDto> = ApiResponse.ok(service.query(tenantResolver.pinOrDefault(principal, null), principal.userId, q, entityType))

  @GetMapping("/queries")
  @RequiresPermission("searchengine:read:search")
  @Transactional(readOnly = true)
  fun queryLogs(
    @RequestParam(name = "entityType", required = false) entityType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SearchEngineQueryLogDto>> = ApiResponse.ok(service.queryLogs(tenantResolver.pinOrDefault(principal, null), entityType))

  @PostMapping("/queries")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("searchengine:write:search")
  @Transactional
  fun createQueryLog(
    @RequestBody req: SearchEngineQueryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SearchEngineQueryLogDto> = ApiResponse.ok(service.createQueryLog(tenantResolver.pinOrDefault(principal, null), principal.userId, req))

  @GetMapping("/saved-searches")
  @RequiresPermission("searchengine:read:search")
  @Transactional(readOnly = true)
  fun savedSearches(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SearchEngineSavedSearchDto>> = ApiResponse.ok(service.savedSearches(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/saved-searches")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("searchengine:write:search")
  @Transactional
  fun createSavedSearch(
    @RequestBody req: SearchEngineSavedSearchRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SearchEngineSavedSearchDto> = ApiResponse.ok(service.createSavedSearch(tenantResolver.pinOrDefault(principal, null), principal.userId, req))

  @PatchMapping("/saved-searches/{id}/status")
  @RequiresPermission("searchengine:write:search")
  @Transactional
  fun updateSavedSearchStatus(
    @PathVariable id: UUID,
    @RequestBody req: SearchEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SearchEngineSavedSearchDto> = ApiResponse.ok(service.updateSavedSearchStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/synonyms")
  @RequiresPermission("searchengine:read:search")
  @Transactional(readOnly = true)
  fun synonyms(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SearchEngineSynonymDto>> = ApiResponse.ok(service.synonyms(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/synonyms")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("searchengine:write:search")
  @Transactional
  fun createSynonym(
    @RequestBody req: SearchEngineSynonymRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SearchEngineSynonymDto> = ApiResponse.ok(service.createSynonym(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/synonyms/{id}/status")
  @RequiresPermission("searchengine:write:search")
  @Transactional
  fun updateSynonymStatus(
    @PathVariable id: UUID,
    @RequestBody req: SearchEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SearchEngineSynonymDto> = ApiResponse.ok(service.updateSynonymStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/freshness")
  @RequiresPermission("searchengine:read:search")
  @Transactional(readOnly = true)
  fun freshness(
    @RequestParam(name = "entityType", required = false) entityType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SearchEngineFreshnessDto>> = ApiResponse.ok(service.freshness(tenantResolver.pinOrDefault(principal, null), entityType))

  @PostMapping("/freshness")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("searchengine:manage:index")
  @Transactional
  fun createFreshnessCheck(
    @RequestBody req: SearchEngineFreshnessRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SearchEngineFreshnessDto> = ApiResponse.ok(service.createFreshnessCheck(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/suggestions")
  @RequiresPermission("searchengine:read:search")
  @Transactional(readOnly = true)
  fun suggestions(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SearchEngineSuggestionDto>> = ApiResponse.ok(service.suggestions(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/suggestions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("searchengine:write:search")
  @Transactional
  fun createSuggestion(
    @RequestBody req: SearchEngineSuggestionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SearchEngineSuggestionDto> = ApiResponse.ok(service.createSuggestion(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/suggestions/{id}/status")
  @RequiresPermission("searchengine:write:search")
  @Transactional
  fun updateSuggestionStatus(
    @PathVariable id: UUID,
    @RequestBody req: SearchEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SearchEngineSuggestionDto> = ApiResponse.ok(service.updateSuggestionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("searchengine:read:search")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
