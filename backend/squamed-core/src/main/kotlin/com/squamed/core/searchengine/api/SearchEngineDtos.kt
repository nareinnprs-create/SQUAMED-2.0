package com.squamed.core.searchengine.api

import com.squamed.core.searchengine.domain.SearchEngineFreshnessCheck
import com.squamed.core.searchengine.domain.SearchEngineIndexEntry
import com.squamed.core.searchengine.domain.SearchEngineQueryLog
import com.squamed.core.searchengine.domain.SearchEngineSavedSearch
import com.squamed.core.searchengine.domain.SearchEngineSuggestion
import com.squamed.core.searchengine.domain.SearchEngineSynonym
import java.time.Instant
import java.util.UUID

data class SearchEngineIndexDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val entityType: String,
  val entityRef: String,
  val title: String,
  val subtitle: String?,
  val searchText: String?,
  val routePath: String?,
  val status: String,
  val indexedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SearchEngineIndexEntry) =
      SearchEngineIndexDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        entityType = entity.entityType,
        entityRef = entity.entityRef,
        title = entity.title,
        subtitle = entity.subtitle,
        searchText = entity.searchText,
        routePath = entity.routePath,
        status = entity.status,
        indexedAt = entity.indexedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SearchEngineIndexRequest(
  val entityType: String? = null,
  val entityRef: String? = null,
  val title: String? = null,
  val subtitle: String? = null,
  val searchText: String? = null,
  val routePath: String? = null,
  val status: String? = null,
)

data class SearchEngineStatusRequest(
  val status: String? = null,
)

data class SearchEngineQueryLogDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val queryText: String,
  val entityType: String?,
  val resultCount: Int,
  val status: String,
  val searchedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SearchEngineQueryLog) =
      SearchEngineQueryLogDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        queryText = entity.queryText,
        entityType = entity.entityType,
        resultCount = entity.resultCount,
        status = entity.status,
        searchedAt = entity.searchedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SearchEngineQueryRequest(
  val queryText: String? = null,
  val entityType: String? = null,
)

data class SearchEngineQueryResultDto(
  val queryText: String,
  val entityType: String?,
  val resultCount: Int,
  val results: List<SearchEngineIndexDto>,
)

data class SearchEngineSavedSearchDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val name: String,
  val queryText: String,
  val entityType: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SearchEngineSavedSearch) =
      SearchEngineSavedSearchDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        name = entity.name,
        queryText = entity.queryText,
        entityType = entity.entityType,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SearchEngineSavedSearchRequest(
  val name: String? = null,
  val queryText: String? = null,
  val entityType: String? = null,
)

data class SearchEngineSynonymDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val term: String,
  val synonym: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SearchEngineSynonym) =
      SearchEngineSynonymDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        term = entity.term,
        synonym = entity.synonym,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SearchEngineSynonymRequest(
  val term: String? = null,
  val synonym: String? = null,
)

data class SearchEngineFreshnessDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val entityType: String,
  val staleCount: Int,
  val status: String,
  val checkedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SearchEngineFreshnessCheck) =
      SearchEngineFreshnessDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        entityType = entity.entityType,
        staleCount = entity.staleCount,
        status = entity.status,
        checkedAt = entity.checkedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SearchEngineFreshnessRequest(
  val entityType: String? = null,
  val staleCount: Int? = null,
)

data class SearchEngineSuggestionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val prefix: String,
  val suggestion: String,
  val rank: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: SearchEngineSuggestion) =
      SearchEngineSuggestionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        prefix = entity.prefix,
        suggestion = entity.suggestion,
        rank = entity.rank,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class SearchEngineSuggestionRequest(
  val prefix: String? = null,
  val suggestion: String? = null,
  val rank: Int? = null,
)
