package com.squamed.core.dataplatform.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "dp_warehouse_dataset", schema = "data_platform")
class DpWarehouseDataset(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "source_tables")
  var sourceTables: String? = null,
  @Column(name = "target_schema", nullable = false, length = 80)
  var targetSchema: String = "analytics",
  @Column(name = "refresh_cron", nullable = false, length = 80)
  var refreshCron: String = "0 0 * * * *",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "last_refreshed_at")
  var lastRefreshedAt: Instant? = null,
  @Column(name = "row_count", nullable = false)
  var rowCount: Long = 0,
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "dp_sync_run", schema = "data_platform")
class DpSyncRun(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "dataset_id", nullable = false)
  var datasetId: UUID,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RUNNING",
  @Column(name = "started_at", nullable = false)
  var startedAt: Instant = Instant.now(),
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
  @Column(name = "rows_loaded", nullable = false)
  var rowsLoaded: Long = 0,
  @Column(name = "error_message")
  var errorMessage: String? = null,
  @Column(name = "triggered_by")
  var triggeredBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "dp_quality_check", schema = "data_platform")
class DpQualityCheck(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "code", nullable = false, length = 80)
  var code: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "dataset_name", nullable = false, length = 160)
  var datasetName: String,
  @Column(name = "check_type", nullable = false, length = 30)
  var checkType: String,
  @Column(name = "table_name", nullable = false, length = 120)
  var tableName: String,
  @Column(name = "column_name", length = 120)
  var columnName: String? = null,
  @Column(name = "threshold", precision = 14, scale = 4)
  var threshold: BigDecimal? = null,
  @Column(name = "enabled", nullable = false)
  var enabled: Boolean = true,
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "dp_quality_result", schema = "data_platform")
class DpQualityResult(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "check_id", nullable = false)
  var checkId: UUID,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PASS",
  @Column(name = "observed_value", precision = 18, scale = 4)
  var observedValue: BigDecimal? = null,
  @Column(name = "detail")
  var detail: String? = null,
  @Column(name = "run_at", nullable = false)
  var runAt: Instant = Instant.now(),
) : BaseEntity()

@Entity
@Table(name = "dp_archival_rule", schema = "data_platform")
class DpArchivalRule(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "entity_type", nullable = false, length = 80)
  var entityType: String,
  @Column(name = "table_name", nullable = false, length = 120)
  var tableName: String,
  @Column(name = "archive_after_days", nullable = false)
  var archiveAfterDays: Int = 365,
  @Column(name = "archive_target", nullable = false, length = 80)
  var archiveTarget: String = "COLD_STORAGE",
  @Column(name = "enabled", nullable = false)
  var enabled: Boolean = true,
  @Column(name = "last_run_at")
  var lastRunAt: Instant? = null,
  @Column(name = "archived_count", nullable = false)
  var archivedCount: Long = 0,
  @Column(name = "notes")
  var notes: String? = null,
  @Column(name = "archive_mode", nullable = false, length = 20)
  var archiveMode: String = "DRY_RUN",
  @Column(name = "deleted_count", nullable = false)
  var deletedCount: Long = 0,
) : BaseEntity()

@Entity
@Table(name = "dp_search_index_config", schema = "data_platform")
class DpSearchIndexConfig(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "index_name", nullable = false, length = 120)
  var indexName: String,
  @Column(name = "display_name", nullable = false, length = 160)
  var displayName: String,
  @Column(name = "searchable_fields", nullable = false)
  var searchableFields: String,
  @Column(name = "tenant_field", nullable = false, length = 80)
  var tenantField: String = "hospitalId",
  @Column(name = "enabled", nullable = false)
  var enabled: Boolean = true,
  @Column(name = "refresh_interval", nullable = false, length = 20)
  var refreshInterval: String = "1s",
  @Column(name = "last_reindexed_at")
  var lastReindexedAt: Instant? = null,
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()
