package com.squamed.core.dataplatform.repository

import com.squamed.core.dataplatform.domain.DpArchivalRule
import com.squamed.core.dataplatform.domain.DpQualityCheck
import com.squamed.core.dataplatform.domain.DpQualityResult
import com.squamed.core.dataplatform.domain.DpSearchIndexConfig
import com.squamed.core.dataplatform.domain.DpSyncRun
import com.squamed.core.dataplatform.domain.DpWarehouseDataset
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface DpWarehouseDatasetRepository : JpaRepository<DpWarehouseDataset, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<DpWarehouseDataset>
}

interface DpSyncRunRepository : JpaRepository<DpSyncRun, UUID> {
  fun findAllByOrderByStartedAtDesc(): List<DpSyncRun>
}

interface DpQualityCheckRepository : JpaRepository<DpQualityCheck, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<DpQualityCheck>
}

interface DpQualityResultRepository : JpaRepository<DpQualityResult, UUID> {
  fun findAllByOrderByRunAtDesc(): List<DpQualityResult>
}

interface DpArchivalRuleRepository : JpaRepository<DpArchivalRule, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<DpArchivalRule>
}

interface DpSearchIndexConfigRepository : JpaRepository<DpSearchIndexConfig, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<DpSearchIndexConfig>
}
