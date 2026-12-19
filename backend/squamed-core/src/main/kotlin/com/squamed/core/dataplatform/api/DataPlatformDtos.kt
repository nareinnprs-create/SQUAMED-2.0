package com.squamed.core.dataplatform.api

import com.squamed.core.search.SearchHitView
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class WarehouseDatasetRequest(
  val hospitalId: UUID? = null,
  val name: String,
  val sourceTables: String? = null,
  val targetSchema: String = "analytics",
  val refreshCron: String = "0 0 * * * *",
  val status: String = "ACTIVE",
  val notes: String? = null,
)

data class WarehouseDatasetView(
  val id: UUID?,
  val hospitalId: UUID?,
  val name: String,
  val sourceTables: String?,
  val targetSchema: String,
  val refreshCron: String,
  val status: String,
  val lastRefreshedAt: Instant?,
  val rowCount: Long,
  val notes: String?,
)

data class SyncRunRequest(
  val hospitalId: UUID? = null,
)

data class SyncRunView(
  val id: UUID?,
  val hospitalId: UUID?,
  val datasetId: UUID,
  val status: String,
  val startedAt: Instant,
  val completedAt: Instant?,
  val rowsLoaded: Long,
  val errorMessage: String?,
  val triggeredBy: UUID?,
)

data class QualityCheckRequest(
  val hospitalId: UUID? = null,
  val code: String,
  val name: String,
  val datasetName: String,
  val checkType: String,
  val tableName: String,
  val columnName: String? = null,
  val threshold: BigDecimal? = null,
  val enabled: Boolean = true,
  val notes: String? = null,
)

data class QualityCheckView(
  val id: UUID?,
  val hospitalId: UUID?,
  val code: String,
  val name: String,
  val datasetName: String,
  val checkType: String,
  val tableName: String,
  val columnName: String?,
  val threshold: BigDecimal?,
  val enabled: Boolean,
  val notes: String?,
)

data class QualityResultView(
  val id: UUID?,
  val hospitalId: UUID?,
  val checkId: UUID,
  val status: String,
  val observedValue: BigDecimal?,
  val detail: String?,
  val runAt: Instant,
)

data class QualityRunSummaryView(
  val runAt: Instant,
  val checksRun: Int,
  val passed: Int,
  val failed: Int,
  val results: List<QualityResultView>,
)

data class ArchivalRuleRequest(
  val hospitalId: UUID? = null,
  val entityType: String,
  val tableName: String,
  val archiveAfterDays: Int = 365,
  val archiveTarget: String = "COLD_STORAGE",
  val archiveMode: String = "DRY_RUN",
  val enabled: Boolean = true,
  val notes: String? = null,
)

data class ArchivalRuleView(
  val id: UUID?,
  val hospitalId: UUID?,
  val entityType: String,
  val tableName: String,
  val archiveAfterDays: Int,
  val archiveTarget: String,
  val enabled: Boolean,
  val lastRunAt: Instant?,
  val archivedCount: Long,
  val notes: String?,
  val archiveMode: String = "DRY_RUN",
  val deletedCount: Long = 0,
)

data class ArchivalRunView(
  val ruleId: UUID?,
  val entityType: String,
  val tableName: String,
  val candidates: Long,
  val archivedCount: Long,
  val runAt: Instant,
  val dryRun: Boolean,
  val detail: String,
  val deletedCount: Long = 0,
  val mode: String = "DRY_RUN",
)

data class JobRunSummaryView(
  val runAt: Instant,
  val datasetsSynced: Int,
  val syncFailures: Int,
  val archivalRulesRun: Int,
  val archivalFailures: Int,
  val rowsLoaded: Long,
  val rowsArchived: Long,
  val rowsDeleted: Long,
)

data class SearchIndexConfigRequest(
  val hospitalId: UUID? = null,
  val indexName: String,
  val displayName: String,
  val searchableFields: String,
  val tenantField: String = "hospitalId",
  val enabled: Boolean = true,
  val refreshInterval: String = "1s",
  val notes: String? = null,
)

data class SearchIndexConfigView(
  val id: UUID?,
  val hospitalId: UUID?,
  val indexName: String,
  val displayName: String,
  val searchableFields: List<String>,
  val tenantField: String,
  val enabled: Boolean,
  val refreshInterval: String,
  val lastReindexedAt: Instant?,
  val notes: String?,
)

data class DataSearchResponseView(
  val index: String?,
  val total: Long,
  val hits: List<SearchHitView>,
)
