package com.squamed.core.searchengine.repository

import com.squamed.core.searchengine.domain.SearchEngineFreshnessCheck
import com.squamed.core.searchengine.domain.SearchEngineIndexEntry
import com.squamed.core.searchengine.domain.SearchEngineQueryLog
import com.squamed.core.searchengine.domain.SearchEngineSavedSearch
import com.squamed.core.searchengine.domain.SearchEngineSuggestion
import com.squamed.core.searchengine.domain.SearchEngineSynonym
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface SearchEngineIndexRepository : JpaRepository<SearchEngineIndexEntry, UUID> {
  fun findByHospitalIdOrderByIndexedAtDesc(hospitalId: UUID): List<SearchEngineIndexEntry>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SearchEngineIndexEntry?
}

interface SearchEngineQueryLogRepository : JpaRepository<SearchEngineQueryLog, UUID> {
  fun findByHospitalIdOrderBySearchedAtDesc(hospitalId: UUID): List<SearchEngineQueryLog>
}

interface SearchEngineSavedSearchRepository : JpaRepository<SearchEngineSavedSearch, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SearchEngineSavedSearch>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SearchEngineSavedSearch?
}

interface SearchEngineSynonymRepository : JpaRepository<SearchEngineSynonym, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SearchEngineSynonym>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SearchEngineSynonym?
}

interface SearchEngineFreshnessCheckRepository : JpaRepository<SearchEngineFreshnessCheck, UUID> {
  fun findByHospitalIdOrderByCheckedAtDesc(hospitalId: UUID): List<SearchEngineFreshnessCheck>
}

interface SearchEngineSuggestionRepository : JpaRepository<SearchEngineSuggestion, UUID> {
  fun findByHospitalIdOrderByRankAsc(hospitalId: UUID): List<SearchEngineSuggestion>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SearchEngineSuggestion?
}
