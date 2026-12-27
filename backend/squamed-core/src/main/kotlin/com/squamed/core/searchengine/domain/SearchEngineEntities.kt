package com.squamed.core.searchengine.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "search_index", schema = "searchengine")
class SearchEngineIndexEntry(
  hospitalId: UUID,
  @Column(name = "entity_type", nullable = false, length = 20)
  var entityType: String,
  @Column(name = "entity_ref", nullable = false, length = 160)
  var entityRef: String,
  @Column(name = "title", nullable = false, length = 240)
  var title: String,
  @Column(name = "subtitle", length = 300)
  var subtitle: String? = null,
  @Column(name = "search_text", columnDefinition = "text")
  var searchText: String? = null,
  @Column(name = "route_path", length = 300)
  var routePath: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "indexed_at", nullable = false)
  var indexedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "search_query_log", schema = "searchengine")
class SearchEngineQueryLog(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "query_text", nullable = false, length = 240)
  var queryText: String,
  @Column(name = "entity_type", length = 20)
  var entityType: String? = null,
  @Column(name = "result_count", nullable = false)
  var resultCount: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SEARCHED",
  @Column(name = "searched_at", nullable = false)
  var searchedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "saved_search", schema = "searchengine")
class SearchEngineSavedSearch(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "query_text", nullable = false, length = 240)
  var queryText: String,
  @Column(name = "entity_type", length = 20)
  var entityType: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "search_synonym", schema = "searchengine")
class SearchEngineSynonym(
  hospitalId: UUID,
  @Column(name = "term", nullable = false, length = 120)
  var term: String,
  @Column(name = "synonym", nullable = false, length = 120)
  var synonym: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "search_freshness_check", schema = "searchengine")
class SearchEngineFreshnessCheck(
  hospitalId: UUID,
  @Column(name = "entity_type", nullable = false, length = 20)
  var entityType: String,
  @Column(name = "stale_count", nullable = false)
  var staleCount: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "FRESH",
  @Column(name = "checked_at", nullable = false)
  var checkedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "search_suggestion", schema = "searchengine")
class SearchEngineSuggestion(
  hospitalId: UUID,
  @Column(name = "prefix", nullable = false, length = 120)
  var prefix: String,
  @Column(name = "suggestion", nullable = false, length = 240)
  var suggestion: String,
  @Column(name = "rank", nullable = false)
  var rank: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)
