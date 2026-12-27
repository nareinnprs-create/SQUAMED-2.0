package com.squamed.core.searchengine.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.searchengine.api.SearchEngineFreshnessDto
import com.squamed.core.searchengine.api.SearchEngineFreshnessRequest
import com.squamed.core.searchengine.api.SearchEngineIndexDto
import com.squamed.core.searchengine.api.SearchEngineIndexRequest
import com.squamed.core.searchengine.api.SearchEngineQueryLogDto
import com.squamed.core.searchengine.api.SearchEngineQueryRequest
import com.squamed.core.searchengine.api.SearchEngineQueryResultDto
import com.squamed.core.searchengine.api.SearchEngineSavedSearchDto
import com.squamed.core.searchengine.api.SearchEngineSavedSearchRequest
import com.squamed.core.searchengine.api.SearchEngineStatusRequest
import com.squamed.core.searchengine.api.SearchEngineSuggestionDto
import com.squamed.core.searchengine.api.SearchEngineSuggestionRequest
import com.squamed.core.searchengine.api.SearchEngineSynonymDto
import com.squamed.core.searchengine.api.SearchEngineSynonymRequest
import com.squamed.core.searchengine.domain.SearchEngineFreshnessCheck
import com.squamed.core.searchengine.domain.SearchEngineIndexEntry
import com.squamed.core.searchengine.domain.SearchEngineQueryLog
import com.squamed.core.searchengine.domain.SearchEngineSavedSearch
import com.squamed.core.searchengine.domain.SearchEngineSuggestion
import com.squamed.core.searchengine.domain.SearchEngineSynonym
import com.squamed.core.searchengine.repository.SearchEngineFreshnessCheckRepository
import com.squamed.core.searchengine.repository.SearchEngineIndexRepository
import com.squamed.core.searchengine.repository.SearchEngineQueryLogRepository
import com.squamed.core.searchengine.repository.SearchEngineSavedSearchRepository
import com.squamed.core.searchengine.repository.SearchEngineSuggestionRepository
import com.squamed.core.searchengine.repository.SearchEngineSynonymRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class SearchEngineService(
  private val indexRepository: SearchEngineIndexRepository,
  private val queryLogRepository: SearchEngineQueryLogRepository,
  private val savedSearchRepository: SearchEngineSavedSearchRepository,
  private val synonymRepository: SearchEngineSynonymRepository,
  private val freshnessRepository: SearchEngineFreshnessCheckRepository,
  private val suggestionRepository: SearchEngineSuggestionRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val ENTITY_TYPES = setOf("PATIENT", "DOCTOR", "ITEM", "ORDER", "CLAIM", "DRUG", "BED")
    val INDEX_STATUSES = setOf("ACTIVE", "INACTIVE")
    val SAVED_STATUSES = setOf("ACTIVE", "INACTIVE")
    val SYNONYM_STATUSES = setOf("ACTIVE", "INACTIVE")
    val SUGGESTION_STATUSES = setOf("ACTIVE", "INACTIVE")
    val FRESHNESS_STATUSES = setOf("FRESH", "STALE")
  }

  // --- Index ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun indexEntries(
    hospitalId: UUID,
    entityType: String?,
    status: String?,
  ): List<SearchEngineIndexDto> {
    val type = normalizeEntityType(entityType)
    val st = normalizeStatus(status, INDEX_STATUSES, "SEARCHENGINE_INDEX_STATUS_INVALID")
    return indexRepository
      .findByHospitalIdOrderByIndexedAtDesc(hospitalId)
      .filter { type == null || it.entityType == type }
      .filter { st == null || it.status == st }
      .map { SearchEngineIndexDto.from(it) }
  }

  @Transactional
  fun createIndexEntry(
    hospitalId: UUID,
    req: SearchEngineIndexRequest,
  ): SearchEngineIndexDto {
    val entityType = normalizeEntityType(req.entityType) ?: throw IllegalArgumentException("SEARCHENGINE_ENTITY_TYPE_REQUIRED")
    val entityRef = req.entityRef?.trim().orEmpty()
    require(entityRef.isNotEmpty() && entityRef.length <= 160) { "SEARCHENGINE_ENTITY_REF_INVALID" }
    val title = req.title?.trim().orEmpty()
    require(title.isNotEmpty() && title.length <= 240) { "SEARCHENGINE_TITLE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in INDEX_STATUSES) { "SEARCHENGINE_INDEX_STATUS_INVALID" }
    val saved =
      indexRepository.save(
        SearchEngineIndexEntry(
          hospitalId = hospitalId,
          entityType = entityType,
          entityRef = entityRef,
          title = title,
          subtitle =
            req.subtitle
              ?.trim()
              ?.take(300)
              ?.ifEmpty { null },
          searchText = req.searchText?.trim()?.ifEmpty { null },
          routePath =
            req.routePath
              ?.trim()
              ?.take(300)
              ?.ifEmpty { null },
          status = status,
          indexedAt = Instant.now(),
        ),
      )
    return SearchEngineIndexDto.from(saved)
  }

  @Transactional
  fun updateIndexStatus(
    id: UUID,
    hospitalId: UUID,
    req: SearchEngineStatusRequest,
  ): SearchEngineIndexDto {
    val status =
      normalizeStatus(req.status, INDEX_STATUSES, "SEARCHENGINE_INDEX_STATUS_INVALID")
        ?: throw IllegalArgumentException("SEARCHENGINE_INDEX_STATUS_INVALID")
    val entry =
      indexRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SEARCHENGINE_INDEX_NOT_FOUND")
    entry.status = status
    entry.indexedAt = Instant.now()
    return SearchEngineIndexDto.from(indexRepository.save(entry))
  }

  // --- Query ---------------------------------------------------------------
  @Transactional
  fun query(
    hospitalId: UUID,
    userId: UUID?,
    q: String?,
    entityType: String?,
  ): SearchEngineQueryResultDto {
    val queryText = q?.trim().orEmpty()
    require(queryText.isNotEmpty() && queryText.length <= 240) { "SEARCHENGINE_QUERY_REQUIRED" }
    val type = normalizeEntityType(entityType)
    val tokens = expandTokens(hospitalId, queryText)
    val results =
      indexRepository
        .findByHospitalIdOrderByIndexedAtDesc(hospitalId)
        .filter { it.status == "ACTIVE" }
        .filter { type == null || it.entityType == type }
        .filter { entry -> matches(entry, tokens) }
        .map { SearchEngineIndexDto.from(it) }
    val now = Instant.now()
    queryLogRepository.save(
      SearchEngineQueryLog(
        hospitalId = hospitalId,
        userId = userId,
        queryText = queryText,
        entityType = type,
        resultCount = results.size,
        status = "SEARCHED",
        searchedAt = now,
      ),
    )
    if (results.isEmpty()) {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "searchengine.no_result",
          occurredAt = now,
          source = "searchengine",
          entityType = "search_query_log",
          entityId = null,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "queryText" to queryText,
              "entityType" to type,
              "resultCount" to 0,
              "location" to "SEARCH_ENGINE",
            ),
        ),
      )
    }
    return SearchEngineQueryResultDto(
      queryText = queryText,
      entityType = type,
      resultCount = results.size,
      results = results,
    )
  }

  @Transactional(readOnly = true)
  fun queryLogs(
    hospitalId: UUID,
    entityType: String?,
  ): List<SearchEngineQueryLogDto> {
    val type = normalizeEntityType(entityType)
    return queryLogRepository
      .findByHospitalIdOrderBySearchedAtDesc(hospitalId)
      .filter { type == null || it.entityType == type }
      .map { SearchEngineQueryLogDto.from(it) }
  }

  @Transactional
  fun createQueryLog(
    hospitalId: UUID,
    userId: UUID?,
    req: SearchEngineQueryRequest,
  ): SearchEngineQueryLogDto {
    val queryText = req.queryText?.trim().orEmpty()
    require(queryText.isNotEmpty() && queryText.length <= 240) { "SEARCHENGINE_QUERY_REQUIRED" }
    val type = normalizeEntityType(req.entityType)
    val saved =
      queryLogRepository.save(
        SearchEngineQueryLog(
          hospitalId = hospitalId,
          userId = userId,
          queryText = queryText,
          entityType = type,
          resultCount = 0,
          status = "SEARCHED",
          searchedAt = Instant.now(),
        ),
      )
    return SearchEngineQueryLogDto.from(saved)
  }

  private fun expandTokens(
    hospitalId: UUID,
    queryText: String,
  ): List<String> {
    val base = queryText.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
    val synonyms =
      synonymRepository
        .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
        .filter { it.status == "ACTIVE" }
    val expanded = base.toMutableList()
    for (token in base) {
      for (s in synonyms) {
        val term = s.term.lowercase()
        val syn = s.synonym.lowercase()
        if (term == token) expanded.add(syn)
        if (syn == token) expanded.add(term)
      }
    }
    return expanded.distinct()
  }

  private fun matches(
    entry: SearchEngineIndexEntry,
    tokens: List<String>,
  ): Boolean {
    val haystack =
      listOfNotNull(entry.title, entry.subtitle, entry.searchText)
        .joinToString(" ")
        .lowercase()
    return tokens.any { it.isNotBlank() && haystack.contains(it) }
  }

  // --- Saved searches ------------------------------------------------------
  @Transactional(readOnly = true)
  fun savedSearches(
    hospitalId: UUID,
    status: String?,
  ): List<SearchEngineSavedSearchDto> {
    val st = normalizeStatus(status, SAVED_STATUSES, "SEARCHENGINE_SAVED_SEARCH_STATUS_INVALID")
    return savedSearchRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SearchEngineSavedSearchDto.from(it) }
  }

  @Transactional
  fun createSavedSearch(
    hospitalId: UUID,
    userId: UUID?,
    req: SearchEngineSavedSearchRequest,
  ): SearchEngineSavedSearchDto {
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "SEARCHENGINE_SAVED_SEARCH_NAME_INVALID" }
    val queryText = req.queryText?.trim().orEmpty()
    require(queryText.isNotEmpty() && queryText.length <= 240) { "SEARCHENGINE_QUERY_REQUIRED" }
    val type = normalizeEntityType(req.entityType)
    val saved =
      savedSearchRepository.save(
        SearchEngineSavedSearch(
          hospitalId = hospitalId,
          userId = userId,
          name = name,
          queryText = queryText,
          entityType = type,
          status = "ACTIVE",
        ),
      )
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "searchengine.saved_search_created",
        occurredAt = Instant.now(),
        source = "searchengine",
        entityType = "saved_search",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "savedSearchId" to saved.id,
            "name" to saved.name,
            "queryText" to saved.queryText,
            "entityType" to saved.entityType,
            "status" to saved.status,
            "location" to "SEARCH_ENGINE",
          ),
      ),
    )
    return SearchEngineSavedSearchDto.from(saved)
  }

  @Transactional
  fun updateSavedSearchStatus(
    id: UUID,
    hospitalId: UUID,
    req: SearchEngineStatusRequest,
  ): SearchEngineSavedSearchDto {
    val status =
      normalizeStatus(req.status, SAVED_STATUSES, "SEARCHENGINE_SAVED_SEARCH_STATUS_INVALID")
        ?: throw IllegalArgumentException("SEARCHENGINE_SAVED_SEARCH_STATUS_INVALID")
    val saved =
      savedSearchRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SEARCHENGINE_SAVED_SEARCH_NOT_FOUND")
    saved.status = status
    return SearchEngineSavedSearchDto.from(savedSearchRepository.save(saved))
  }

  // --- Synonyms ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun synonyms(
    hospitalId: UUID,
    status: String?,
  ): List<SearchEngineSynonymDto> {
    val st = normalizeStatus(status, SYNONYM_STATUSES, "SEARCHENGINE_SYNONYM_STATUS_INVALID")
    return synonymRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SearchEngineSynonymDto.from(it) }
  }

  @Transactional
  fun createSynonym(
    hospitalId: UUID,
    req: SearchEngineSynonymRequest,
  ): SearchEngineSynonymDto {
    val term = req.term?.trim().orEmpty()
    require(term.isNotEmpty() && term.length <= 120) { "SEARCHENGINE_SYNONYM_TERM_INVALID" }
    val synonym = req.synonym?.trim().orEmpty()
    require(synonym.isNotEmpty() && synonym.length <= 120) { "SEARCHENGINE_SYNONYM_VALUE_INVALID" }
    val saved =
      synonymRepository.save(
        SearchEngineSynonym(
          hospitalId = hospitalId,
          term = term,
          synonym = synonym,
          status = "ACTIVE",
        ),
      )
    return SearchEngineSynonymDto.from(saved)
  }

  @Transactional
  fun updateSynonymStatus(
    id: UUID,
    hospitalId: UUID,
    req: SearchEngineStatusRequest,
  ): SearchEngineSynonymDto {
    val status =
      normalizeStatus(req.status, SYNONYM_STATUSES, "SEARCHENGINE_SYNONYM_STATUS_INVALID")
        ?: throw IllegalArgumentException("SEARCHENGINE_SYNONYM_STATUS_INVALID")
    val synonym =
      synonymRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SEARCHENGINE_SYNONYM_NOT_FOUND")
    synonym.status = status
    return SearchEngineSynonymDto.from(synonymRepository.save(synonym))
  }

  // --- Freshness -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun freshness(
    hospitalId: UUID,
    entityType: String?,
  ): List<SearchEngineFreshnessDto> {
    val type = normalizeEntityType(entityType)
    return freshnessRepository
      .findByHospitalIdOrderByCheckedAtDesc(hospitalId)
      .filter { type == null || it.entityType == type }
      .map { SearchEngineFreshnessDto.from(it) }
  }

  @Transactional
  fun createFreshnessCheck(
    hospitalId: UUID,
    req: SearchEngineFreshnessRequest,
  ): SearchEngineFreshnessDto {
    val entityType = normalizeEntityType(req.entityType) ?: throw IllegalArgumentException("SEARCHENGINE_ENTITY_TYPE_REQUIRED")
    val staleCount = req.staleCount ?: 0
    require(staleCount >= 0) { "SEARCHENGINE_STALE_COUNT_INVALID" }
    val saved =
      freshnessRepository.save(
        SearchEngineFreshnessCheck(
          hospitalId = hospitalId,
          entityType = entityType,
          staleCount = staleCount,
          status = if (staleCount > 0) "STALE" else "FRESH",
          checkedAt = Instant.now(),
        ),
      )
    return SearchEngineFreshnessDto.from(saved)
  }

  // --- Suggestions ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun suggestions(
    hospitalId: UUID,
    status: String?,
  ): List<SearchEngineSuggestionDto> {
    val st = normalizeStatus(status, SUGGESTION_STATUSES, "SEARCHENGINE_SUGGESTION_STATUS_INVALID")
    return suggestionRepository
      .findByHospitalIdOrderByRankAsc(hospitalId)
      .filter { st == null || it.status == st }
      .map { SearchEngineSuggestionDto.from(it) }
  }

  @Transactional
  fun createSuggestion(
    hospitalId: UUID,
    req: SearchEngineSuggestionRequest,
  ): SearchEngineSuggestionDto {
    val prefix = req.prefix?.trim().orEmpty()
    require(prefix.isNotEmpty() && prefix.length <= 120) { "SEARCHENGINE_SUGGESTION_PREFIX_INVALID" }
    val suggestion = req.suggestion?.trim().orEmpty()
    require(suggestion.isNotEmpty() && suggestion.length <= 240) { "SEARCHENGINE_SUGGESTION_VALUE_INVALID" }
    val rank = req.rank ?: 0
    require(rank >= 0) { "SEARCHENGINE_SUGGESTION_RANK_INVALID" }
    val saved =
      suggestionRepository.save(
        SearchEngineSuggestion(
          hospitalId = hospitalId,
          prefix = prefix,
          suggestion = suggestion,
          rank = rank,
          status = "ACTIVE",
        ),
      )
    return SearchEngineSuggestionDto.from(saved)
  }

  @Transactional
  fun updateSuggestionStatus(
    id: UUID,
    hospitalId: UUID,
    req: SearchEngineStatusRequest,
  ): SearchEngineSuggestionDto {
    val status =
      normalizeStatus(req.status, SUGGESTION_STATUSES, "SEARCHENGINE_SUGGESTION_STATUS_INVALID")
        ?: throw IllegalArgumentException("SEARCHENGINE_SUGGESTION_STATUS_INVALID")
    val suggestion =
      suggestionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("SEARCHENGINE_SUGGESTION_NOT_FOUND")
    suggestion.status = status
    return SearchEngineSuggestionDto.from(suggestionRepository.save(suggestion))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val index = indexRepository.findByHospitalIdOrderByIndexedAtDesc(hospitalId)
    val logs = queryLogRepository.findByHospitalIdOrderBySearchedAtDesc(hospitalId)
    val saved = savedSearchRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val synonyms = synonymRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val freshness = freshnessRepository.findByHospitalIdOrderByCheckedAtDesc(hospitalId)
    val suggestions = suggestionRepository.findByHospitalIdOrderByRankAsc(hospitalId)
    return mapOf(
      "activeIndexEntries" to index.count { it.status == "ACTIVE" },
      "totalIndexEntries" to index.size,
      "totalQueries" to logs.size,
      "noResultQueries" to logs.count { it.resultCount == 0 },
      "activeSavedSearches" to saved.count { it.status == "ACTIVE" },
      "activeSynonyms" to synonyms.count { it.status == "ACTIVE" },
      "staleChecks" to freshness.count { it.status == "STALE" },
      "activeSuggestions" to suggestions.count { it.status == "ACTIVE" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalizeEntityType(value: String?): String? {
    val type = value?.trim()?.uppercase()?.ifEmpty { null } ?: return null
    require(type in ENTITY_TYPES) { "SEARCHENGINE_ENTITY_TYPE_INVALID" }
    return type
  }

  private fun normalizeStatus(
    value: String?,
    allowed: Set<String>,
    code: String,
  ): String? {
    val status = value?.trim()?.uppercase()?.ifEmpty { null } ?: return null
    require(status in allowed) { code }
    return status
  }
}
