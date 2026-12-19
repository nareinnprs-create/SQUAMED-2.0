package com.squamed.core.dataplatform.service

import com.squamed.core.dataplatform.api.ArchivalRuleRequest
import com.squamed.core.dataplatform.api.ArchivalRuleView
import com.squamed.core.dataplatform.api.ArchivalRunView
import com.squamed.core.dataplatform.api.DataSearchResponseView
import com.squamed.core.dataplatform.api.QualityCheckRequest
import com.squamed.core.dataplatform.api.QualityCheckView
import com.squamed.core.dataplatform.api.QualityResultView
import com.squamed.core.dataplatform.api.QualityRunSummaryView
import com.squamed.core.dataplatform.api.SearchIndexConfigRequest
import com.squamed.core.dataplatform.api.SearchIndexConfigView
import com.squamed.core.dataplatform.api.SyncRunView
import com.squamed.core.dataplatform.api.WarehouseDatasetRequest
import com.squamed.core.dataplatform.api.WarehouseDatasetView
import com.squamed.core.dataplatform.domain.DpArchivalRule
import com.squamed.core.dataplatform.domain.DpQualityCheck
import com.squamed.core.dataplatform.domain.DpQualityResult
import com.squamed.core.dataplatform.domain.DpSearchIndexConfig
import com.squamed.core.dataplatform.domain.DpSyncRun
import com.squamed.core.dataplatform.domain.DpWarehouseDataset
import com.squamed.core.dataplatform.repository.DpArchivalRuleRepository
import com.squamed.core.dataplatform.repository.DpQualityCheckRepository
import com.squamed.core.dataplatform.repository.DpQualityResultRepository
import com.squamed.core.dataplatform.repository.DpSearchIndexConfigRepository
import com.squamed.core.dataplatform.repository.DpSyncRunRepository
import com.squamed.core.dataplatform.repository.DpWarehouseDatasetRepository
import com.squamed.core.search.SearchService
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.sql.Timestamp
import java.time.Duration
import java.time.Instant
import java.util.UUID

private data class AllowedTable(
  val name: String,
  val timestampColumn: String,
)

@Service
class DataPlatformService(
  private val datasetRepository: DpWarehouseDatasetRepository,
  private val syncRunRepository: DpSyncRunRepository,
  private val qualityCheckRepository: DpQualityCheckRepository,
  private val qualityResultRepository: DpQualityResultRepository,
  private val archivalRuleRepository: DpArchivalRuleRepository,
  private val searchIndexRepository: DpSearchIndexConfigRepository,
  private val searchService: SearchService,
  private val jdbcTemplate: JdbcTemplate,
) {
  private val allowedTables =
    mapOf(
      "patient.patient_record" to AllowedTable("patient.patient_record", "created_at"),
      "clinical.encounter" to AllowedTable("clinical.encounter", "created_at"),
      "audit.audit_log" to AllowedTable("audit.audit_log", "occurred_at"),
    )

  private fun visible(
    hospitalId: UUID?,
    rowHospitalId: UUID?,
  ): Boolean = hospitalId == null || rowHospitalId == null || rowHospitalId == hospitalId

  private fun requireConfigAccess(
    boundHospitalId: UUID?,
    rowHospitalId: UUID?,
  ) {
    if (boundHospitalId != null && rowHospitalId != null && rowHospitalId != boundHospitalId) {
      throw AccessDeniedException("TENANT_FORBIDDEN")
    }
  }

  private fun allowedTable(name: String): AllowedTable = allowedTables[name.trim().lowercase()] ?: throw IllegalArgumentException("TABLE_NOT_ALLOWED: $name")

  private fun requireColumn(
    table: AllowedTable,
    column: String?,
  ): String {
    val col = column?.trim() ?: throw IllegalArgumentException("COLUMN_REQUIRED")
    require(Regex("^[a-zA-Z_][a-zA-Z0-9_]*$").matches(col)) { "COLUMN_INVALID" }
    val parts = table.name.split(".")
    val exists =
      jdbcTemplate.queryForObject(
        "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = ? AND table_name = ? AND column_name = ?",
        Long::class.java,
        parts[0],
        parts[1],
        col,
      ) ?: 0L
    require(exists > 0) { "COLUMN_NOT_FOUND: $col" }
    return col
  }

  @Transactional(readOnly = true)
  fun datasets(hospitalId: UUID?): List<WarehouseDatasetView> =
    datasetRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::datasetView)

  @Transactional
  fun upsertDataset(
    req: WarehouseDatasetRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): WarehouseDatasetView {
    require(req.name.isNotBlank()) { "WAREHOUSE_DATASET_NAME_REQUIRED" }
    val status = req.status.uppercase()
    require(status in setOf("ACTIVE", "PAUSED")) { "WAREHOUSE_DATASET_STATUS_INVALID" }
    val existing =
      datasetRepository.findAllByOrderByCreatedAtDesc().firstOrNull {
        it.hospitalId == hospitalId && it.name.equals(req.name.trim(), true)
      }
    val row = existing ?: DpWarehouseDataset(hospitalId = hospitalId, name = req.name.trim()).also { it.createdBy = actorId }
    row.name = req.name.trim()
    row.sourceTables = req.sourceTables
    row.targetSchema = req.targetSchema.trim().ifEmpty { "analytics" }
    row.refreshCron = req.refreshCron.trim().ifEmpty { "0 0 * * * *" }
    row.status = status
    row.notes = req.notes
    row.updatedBy = actorId
    return datasetView(datasetRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun syncRuns(hospitalId: UUID?): List<SyncRunView> =
    syncRunRepository.findAllByOrderByStartedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::syncRunView)

  @Transactional
  fun triggerSync(
    datasetId: UUID,
    boundHospitalId: UUID?,
    hospitalId: UUID?,
    actorId: UUID?,
  ): SyncRunView {
    val dataset = datasetRepository.findById(datasetId).orElseThrow { IllegalArgumentException("WAREHOUSE_DATASET_NOT_FOUND") }
    requireConfigAccess(boundHospitalId, dataset.hospitalId)
    val scopeHospitalId = dataset.hospitalId ?: hospitalId
    val startedAt = Instant.now()
    return try {
      val tables =
        dataset.sourceTables
          ?.split(',')
          ?.map { it.trim() }
          ?.filter { it.isNotEmpty() } ?: emptyList()
      val rows =
        tables.sumOf { tableName ->
          val table = allowedTable(tableName)
          if (scopeHospitalId == null) {
            count("SELECT COUNT(*) FROM ${table.name}", emptyArray<Any>())
          } else {
            count("SELECT COUNT(*) FROM ${table.name} WHERE hospital_id = ?", arrayOf(scopeHospitalId))
          }
        }
      val run =
        syncRunRepository.save(
          DpSyncRun(
            hospitalId = scopeHospitalId,
            datasetId = dataset.id!!,
            status = "SUCCESS",
            startedAt = startedAt,
            completedAt = Instant.now(),
            rowsLoaded = rows,
            triggeredBy = actorId,
          ).also { it.createdBy = actorId },
        )
      dataset.rowCount = rows
      dataset.lastRefreshedAt = run.completedAt
      dataset.updatedBy = actorId
      datasetRepository.save(dataset)
      syncRunView(run)
    } catch (e: Exception) {
      val failed =
        syncRunRepository.save(
          DpSyncRun(
            hospitalId = scopeHospitalId,
            datasetId = dataset.id!!,
            status = "FAILED",
            startedAt = startedAt,
            completedAt = Instant.now(),
            errorMessage = e.message ?: "SYNC_FAILED",
            triggeredBy = actorId,
          ).also { it.createdBy = actorId },
        )
      syncRunView(failed)
    }
  }

  @Transactional(readOnly = true)
  fun qualityChecks(hospitalId: UUID?): List<QualityCheckView> =
    qualityCheckRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::checkView)

  @Transactional
  fun upsertQualityCheck(
    req: QualityCheckRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): QualityCheckView {
    require(req.code.isNotBlank() && req.name.isNotBlank() && req.datasetName.isNotBlank()) { "QUALITY_CHECK_FIELDS_REQUIRED" }
    val checkType = req.checkType.uppercase()
    require(checkType in setOf("NOT_NULL", "UNIQUE", "ROW_COUNT", "FRESHNESS", "ORPHAN")) { "QUALITY_CHECK_TYPE_INVALID" }
    val table = allowedTable(req.tableName)
    if (checkType == "NOT_NULL" || checkType == "UNIQUE") requireColumn(table, req.columnName)
    if (req.columnName != null) requireColumn(table, req.columnName)
    val existing =
      qualityCheckRepository.findAllByOrderByCreatedAtDesc().firstOrNull {
        it.hospitalId == hospitalId && it.code.equals(req.code.trim(), true)
      }
    val row =
      existing ?: DpQualityCheck(
        hospitalId = hospitalId,
        code = req.code.trim(),
        name = req.name.trim(),
        datasetName = req.datasetName.trim(),
        checkType = checkType,
        tableName = table.name,
      ).also { it.createdBy = actorId }
    row.code = req.code.trim()
    row.name = req.name.trim()
    row.datasetName = req.datasetName.trim()
    row.checkType = checkType
    row.tableName = table.name
    row.columnName = req.columnName?.trim()?.takeIf { it.isNotEmpty() }
    row.threshold = req.threshold
    row.enabled = req.enabled
    row.notes = req.notes
    row.updatedBy = actorId
    return checkView(qualityCheckRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun qualityResults(
    hospitalId: UUID?,
    checkId: UUID?,
  ): List<QualityResultView> =
    qualityResultRepository
      .findAllByOrderByRunAtDesc()
      .filter { visible(hospitalId, it.hospitalId) }
      .filter { checkId == null || it.checkId == checkId }
      .map(::resultView)

  @Transactional
  fun runQualityCheck(
    id: UUID,
    boundHospitalId: UUID?,
    hospitalId: UUID?,
    actorId: UUID?,
  ): QualityResultView {
    val check = qualityCheckRepository.findById(id).orElseThrow { IllegalArgumentException("QUALITY_CHECK_NOT_FOUND") }
    requireConfigAccess(boundHospitalId, check.hospitalId)
    val scopeHospitalId = check.hospitalId ?: hospitalId
    return executeCheck(check, scopeHospitalId, actorId)
  }

  @Transactional
  fun runAllQualityChecks(
    boundHospitalId: UUID?,
    hospitalId: UUID?,
    actorId: UUID?,
  ): QualityRunSummaryView {
    val checks =
      qualityCheckRepository
        .findAllByOrderByCreatedAtDesc()
        .filter { it.enabled && visible(hospitalId, it.hospitalId) }
        .filter { boundHospitalId == null || it.hospitalId == null || it.hospitalId == boundHospitalId }
    val results = checks.map { executeCheck(it, it.hospitalId ?: hospitalId, actorId) }
    return QualityRunSummaryView(
      runAt = Instant.now(),
      checksRun = results.size,
      passed = results.count { it.status == "PASS" },
      failed = results.count { it.status == "FAIL" },
      results = results,
    )
  }

  private fun executeCheck(
    check: DpQualityCheck,
    scopeHospitalId: UUID?,
    actorId: UUID?,
  ): QualityResultView {
    val table = allowedTable(check.tableName)
    val scopeSql = if (scopeHospitalId == null) "" else " WHERE hospital_id = ?"
    val scopeArgs: Array<out Any> = if (scopeHospitalId == null) emptyArray<Any>() else arrayOf<Any>(scopeHospitalId)
    var status = "PASS"
    var observed: BigDecimal? = null
    var detail = ""
    try {
      when (check.checkType) {
        "ROW_COUNT" -> {
          val rows = count("SELECT COUNT(*) FROM ${table.name}$scopeSql", scopeArgs)
          observed = BigDecimal.valueOf(rows)
          val threshold = check.threshold ?: BigDecimal.ONE
          status = if (BigDecimal.valueOf(rows) >= threshold) "PASS" else "FAIL"
          detail = "rows=$rows, threshold>=${threshold.toPlainString()}"
        }

        "NOT_NULL" -> {
          val col = requireColumn(table, check.columnName)
          val nulls =
            count(
              "SELECT COUNT(*) FROM ${table.name}${if (scopeSql.isEmpty()) " WHERE" else " AND"} $col IS NULL",
              scopeArgs,
            )
          observed = BigDecimal.valueOf(nulls)
          val threshold = check.threshold ?: BigDecimal.ZERO
          status = if (BigDecimal.valueOf(nulls) <= threshold) "PASS" else "FAIL"
          detail = "nulls=$nulls in $col, threshold<=${threshold.toPlainString()}"
        }

        "UNIQUE" -> {
          val col = requireColumn(table, check.columnName)
          val duplicates =
            count(
              "SELECT COUNT(*) FROM (SELECT $col FROM ${table.name}$scopeSql GROUP BY $col HAVING COUNT(*) > 1) dup",
              scopeArgs,
            )
          observed = BigDecimal.valueOf(duplicates)
          val threshold = check.threshold ?: BigDecimal.ZERO
          status = if (BigDecimal.valueOf(duplicates) <= threshold) "PASS" else "FAIL"
          detail = "duplicateGroups=$duplicates on $col, threshold<=${threshold.toPlainString()}"
        }

        "FRESHNESS" -> {
          val maxAt = maxTimestamp(table, scopeSql, scopeArgs)
          if (maxAt == null) {
            status = "FAIL"
            detail = "no rows found to assess freshness"
          } else {
            val hours = Duration.between(maxAt, Instant.now()).toMinutes().coerceAtLeast(0) / 60.0
            val hoursValue = BigDecimal.valueOf(hours).setScale(2, RoundingMode.HALF_UP)
            observed = hoursValue
            val threshold = check.threshold ?: BigDecimal("24")
            status = if (hoursValue <= threshold) "PASS" else "FAIL"
            detail = "ageHours=${hoursValue.toPlainString()}, threshold<=${threshold.toPlainString()}"
          }
        }

        "ORPHAN" -> {
          val nullHospital = count("SELECT COUNT(*) FROM ${table.name} WHERE hospital_id IS NULL", emptyArray<Any>())
          observed = BigDecimal.valueOf(nullHospital)
          val threshold = check.threshold ?: BigDecimal.ZERO
          status = if (BigDecimal.valueOf(nullHospital) <= threshold) "PASS" else "FAIL"
          detail = "rowsWithoutHospital=$nullHospital, threshold<=${threshold.toPlainString()}"
        }

        else -> {
          throw IllegalArgumentException("QUALITY_CHECK_TYPE_INVALID")
        }
      }
    } catch (e: Exception) {
      status = "FAIL"
      detail = e.message ?: "CHECK_FAILED"
    }
    val saved =
      qualityResultRepository.save(
        DpQualityResult(
          hospitalId = scopeHospitalId,
          checkId = check.id!!,
          status = status,
          observedValue = observed,
          detail = detail,
          runAt = Instant.now(),
        ).also { it.createdBy = actorId },
      )
    return resultView(saved)
  }

  @Transactional(readOnly = true)
  fun archivalRules(hospitalId: UUID?): List<ArchivalRuleView> =
    archivalRuleRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::archivalView)

  @Transactional
  fun upsertArchivalRule(
    req: ArchivalRuleRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): ArchivalRuleView {
    require(req.entityType.isNotBlank()) { "ARCHIVAL_ENTITY_REQUIRED" }
    require(req.archiveAfterDays > 0) { "ARCHIVAL_DAYS_INVALID" }
    val table = allowedTable(req.tableName)
    val existing =
      archivalRuleRepository.findAllByOrderByCreatedAtDesc().firstOrNull {
        it.hospitalId == hospitalId && it.entityType.equals(req.entityType.trim(), true)
      }
    val row =
      existing ?: DpArchivalRule(
        hospitalId = hospitalId,
        entityType = req.entityType.trim(),
        tableName = table.name,
      ).also { it.createdBy = actorId }
    row.entityType = req.entityType.trim()
    row.tableName = table.name
    row.archiveAfterDays = req.archiveAfterDays
    row.archiveTarget =
      req.archiveTarget
        .trim()
        .uppercase()
        .ifEmpty { "COLD_STORAGE" }
    row.enabled = req.enabled
    row.notes = req.notes
    row.updatedBy = actorId
    return archivalView(archivalRuleRepository.save(row))
  }

  @Transactional
  fun runArchivalRule(
    id: UUID,
    boundHospitalId: UUID?,
    hospitalId: UUID?,
    actorId: UUID?,
  ): ArchivalRunView {
    val rule = archivalRuleRepository.findById(id).orElseThrow { IllegalArgumentException("ARCHIVAL_RULE_NOT_FOUND") }
    requireConfigAccess(boundHospitalId, rule.hospitalId)
    val table = allowedTable(rule.tableName)
    val scopeHospitalId = rule.hospitalId ?: hospitalId
    val cutoff = Instant.now().minus(Duration.ofDays(rule.archiveAfterDays.toLong()))
    val candidates =
      if (scopeHospitalId == null) {
        count("SELECT COUNT(*) FROM ${table.name} WHERE ${table.timestampColumn} < ?", arrayOf(Timestamp.from(cutoff)))
      } else {
        count(
          "SELECT COUNT(*) FROM ${table.name} WHERE hospital_id = ? AND ${table.timestampColumn} < ?",
          arrayOf(scopeHospitalId, Timestamp.from(cutoff)),
        )
      }
    rule.lastRunAt = Instant.now()
    rule.archivedCount = candidates
    rule.updatedBy = actorId
    archivalRuleRepository.save(rule)
    return ArchivalRunView(
      ruleId = rule.id,
      entityType = rule.entityType,
      tableName = rule.tableName,
      candidates = candidates,
      archivedCount = candidates,
      runAt = rule.lastRunAt!!,
      dryRun = true,
      detail = "Eligible rows older than ${rule.archiveAfterDays} day(s) recorded for archival to ${rule.archiveTarget} (metadata dry-run; no rows deleted)",
    )
  }

  @Transactional(readOnly = true)
  fun searchIndexes(hospitalId: UUID?): List<SearchIndexConfigView> =
    searchIndexRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::searchConfigView)

  @Transactional
  fun upsertSearchIndex(
    req: SearchIndexConfigRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): SearchIndexConfigView {
    require(req.indexName.isNotBlank() && req.displayName.isNotBlank() && req.searchableFields.isNotBlank()) { "SEARCH_INDEX_FIELDS_REQUIRED" }
    val fields =
      req.searchableFields
        .split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    require(fields.isNotEmpty()) { "SEARCH_INDEX_FIELDS_REQUIRED" }
    val existing =
      searchIndexRepository.findAllByOrderByCreatedAtDesc().firstOrNull {
        it.hospitalId == hospitalId && it.indexName.equals(req.indexName.trim(), true)
      }
    val row =
      existing ?: DpSearchIndexConfig(
        hospitalId = hospitalId,
        indexName = req.indexName.trim(),
        displayName = req.displayName.trim(),
        searchableFields = fields.joinToString(","),
      ).also { it.createdBy = actorId }
    row.indexName = req.indexName.trim()
    row.displayName = req.displayName.trim()
    row.searchableFields = fields.joinToString(",")
    row.tenantField = req.tenantField.trim().ifEmpty { "hospitalId" }
    row.enabled = req.enabled
    row.refreshInterval = req.refreshInterval.trim().ifEmpty { "1s" }
    row.notes = req.notes
    row.updatedBy = actorId
    return searchConfigView(searchIndexRepository.save(row))
  }

  @Transactional
  fun markSearchIndexReindexed(
    id: UUID,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): SearchIndexConfigView {
    val row = searchIndexRepository.findById(id).orElseThrow { IllegalArgumentException("SEARCH_INDEX_NOT_FOUND") }
    requireConfigAccess(boundHospitalId, row.hospitalId)
    row.lastReindexedAt = Instant.now()
    row.updatedBy = actorId
    return searchConfigView(searchIndexRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun querySearch(
    q: String,
    indexName: String?,
    from: Int,
    size: Int,
    hospitalId: UUID?,
  ): DataSearchResponseView {
    require(q.isNotBlank()) { "SEARCH_QUERY_REQUIRED" }
    val safeSize = if (size in 1..100) size else 20
    val safeFrom = if (from >= 0) from else 0
    val type =
      if (indexName.isNullOrBlank()) {
        null
      } else {
        val config =
          searchIndexRepository.findAllByOrderByCreatedAtDesc().firstOrNull {
            it.indexName.equals(indexName.trim(), true) && visible(hospitalId, it.hospitalId)
          } ?: throw IllegalArgumentException("SEARCH_INDEX_NOT_FOUND")
        require(config.enabled) { "SEARCH_INDEX_DISABLED" }
        when {
          config.indexName.contains("patient", true) -> "patient"
          config.indexName.contains("encounter", true) -> "encounter"
          else -> config.indexName
        }
      }
    val hits = searchService.search(q.trim(), type, safeFrom, safeSize, hospitalId)
    return DataSearchResponseView(index = indexName, total = hits.size.toLong(), hits = hits)
  }

  @Transactional(readOnly = true)
  fun searchCounts(hospitalId: UUID?): Map<String, Long> = searchService.indexCounts(hospitalId)

  private fun maxTimestamp(
    table: AllowedTable,
    scopeSql: String,
    scopeArgs: Array<out Any>,
  ): Instant? {
    val sql = "SELECT MAX(${table.timestampColumn}) FROM ${table.name}$scopeSql"
    val ts =
      if (scopeArgs.isEmpty()) {
        jdbcTemplate.queryForObject(sql, Timestamp::class.java)
      } else {
        jdbcTemplate.queryForObject(sql, Timestamp::class.java, *scopeArgs)
      }
    return ts?.toInstant()
  }

  private fun count(
    sql: String,
    args: Array<out Any>,
  ): Long = jdbcTemplate.queryForObject(sql, Long::class.java, *args) ?: 0L

  private fun datasetView(entity: DpWarehouseDataset) =
    WarehouseDatasetView(
      entity.id,
      entity.hospitalId,
      entity.name,
      entity.sourceTables,
      entity.targetSchema,
      entity.refreshCron,
      entity.status,
      entity.lastRefreshedAt,
      entity.rowCount,
      entity.notes,
    )

  private fun syncRunView(entity: DpSyncRun) =
    SyncRunView(
      entity.id,
      entity.hospitalId,
      entity.datasetId,
      entity.status,
      entity.startedAt,
      entity.completedAt,
      entity.rowsLoaded,
      entity.errorMessage,
      entity.triggeredBy,
    )

  private fun checkView(entity: DpQualityCheck) =
    QualityCheckView(
      entity.id,
      entity.hospitalId,
      entity.code,
      entity.name,
      entity.datasetName,
      entity.checkType,
      entity.tableName,
      entity.columnName,
      entity.threshold,
      entity.enabled,
      entity.notes,
    )

  private fun resultView(entity: DpQualityResult) =
    QualityResultView(
      entity.id,
      entity.hospitalId,
      entity.checkId,
      entity.status,
      entity.observedValue,
      entity.detail,
      entity.runAt,
    )

  private fun archivalView(entity: DpArchivalRule) =
    ArchivalRuleView(
      entity.id,
      entity.hospitalId,
      entity.entityType,
      entity.tableName,
      entity.archiveAfterDays,
      entity.archiveTarget,
      entity.enabled,
      entity.lastRunAt,
      entity.archivedCount,
      entity.notes,
    )

  private fun searchConfigView(entity: DpSearchIndexConfig) =
    SearchIndexConfigView(
      entity.id,
      entity.hospitalId,
      entity.indexName,
      entity.displayName,
      entity.searchableFields
        .split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() },
      entity.tenantField,
      entity.enabled,
      entity.refreshInterval,
      entity.lastReindexedAt,
      entity.notes,
    )
}
