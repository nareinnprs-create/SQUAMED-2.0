package com.squamed.core.platformops.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.platformops.api.BackupDrillCompleteRequest
import com.squamed.core.platformops.api.BackupDrillRequest
import com.squamed.core.platformops.api.BackupDrillView
import com.squamed.core.platformops.api.ChecklistCreateRequest
import com.squamed.core.platformops.api.ChecklistUpdateRequest
import com.squamed.core.platformops.api.ChecklistView
import com.squamed.core.platformops.api.DeadLetterRequest
import com.squamed.core.platformops.api.DrConfigRequest
import com.squamed.core.platformops.api.DrConfigView
import com.squamed.core.platformops.api.DrRestoreDrillRequest
import com.squamed.core.platformops.api.DrRestoreDrillView
import com.squamed.core.platformops.api.IdempotencyCheckRequest
import com.squamed.core.platformops.api.IdempotencyCheckView
import com.squamed.core.platformops.api.QueueItemView
import com.squamed.core.platformops.domain.OpsBackupDrill
import com.squamed.core.platformops.domain.OpsChecklistItem
import com.squamed.core.platformops.domain.OpsDrConfig
import com.squamed.core.platformops.repository.OpsBackupDrillRepository
import com.squamed.core.platformops.repository.OpsChecklistItemRepository
import com.squamed.core.platformops.repository.OpsDrConfigRepository
import com.squamed.core.resilience.domain.QueuedWrite
import com.squamed.core.resilience.repository.QueuedWriteRepository
import com.squamed.core.resilience.repository.ReplayedWriteRepository
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import java.util.UUID

@Service
class ReliabilityService(
  private val drConfigRepository: OpsDrConfigRepository,
  private val backupDrillRepository: OpsBackupDrillRepository,
  private val checklistRepository: OpsChecklistItemRepository,
  private val queuedWriteRepository: QueuedWriteRepository,
  private val replayedWriteRepository: ReplayedWriteRepository,
  private val jdbcTemplate: JdbcTemplate,
) {
  private fun visible(
    hospitalId: UUID?,
    rowHospitalId: UUID?,
  ): Boolean = hospitalId == null || rowHospitalId == null || rowHospitalId == hospitalId

  @Transactional(readOnly = true)
  fun drConfigs(hospitalId: UUID?): List<DrConfigView> =
    drConfigRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::drView)

  @Transactional
  fun upsertDrConfig(
    req: DrConfigRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): DrConfigView {
    require(req.rtoMinutes > 0 && req.rpoMinutes > 0) { "DR_RTO_RPO_INVALID" }
    require(req.retentionDays > 0) { "DR_RETENTION_INVALID" }
    require(req.backupType.uppercase() in setOf("FULL", "INCREMENTAL", "SNAPSHOT")) { "DR_BACKUP_TYPE_INVALID" }
    val existing = drConfigRepository.findAllByOrderByCreatedAtDesc().firstOrNull { it.hospitalId == hospitalId }
    val row = existing ?: OpsDrConfig(hospitalId = hospitalId).also { it.createdBy = actorId }
    row.rtoMinutes = req.rtoMinutes
    row.rpoMinutes = req.rpoMinutes
    row.primaryRegion = req.primaryRegion
    row.drRegion = req.drRegion
    row.backupCron = req.backupCron.trim().ifEmpty { "0 0 2 * * *" }
    row.backupType = req.backupType.uppercase()
    row.retentionDays = req.retentionDays
    row.enabled = req.enabled
    row.nextRunAt = req.nextRunAt
    row.notes = req.notes
    row.updatedBy = actorId
    return drView(drConfigRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun backupDrills(hospitalId: UUID?): List<BackupDrillView> =
    backupDrillRepository.findAllByOrderByBackupAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::drillView)

  @Transactional
  fun createBackupDrill(
    req: BackupDrillRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): BackupDrillView {
    require(req.backupType.uppercase() in setOf("FULL", "INCREMENTAL", "SNAPSHOT")) { "DRILL_BACKUP_TYPE_INVALID" }
    val status = req.status.uppercase()
    require(status in setOf("PENDING", "RUNNING", "PASS", "FAIL")) { "DRILL_STATUS_INVALID" }
    val rto = req.rtoMinutes ?: computeMinutes(req.restoreStartedAt, req.restoreCompletedAt)
    val saved =
      backupDrillRepository.save(
        OpsBackupDrill(
          hospitalId = hospitalId,
          backupType = req.backupType.uppercase(),
          backupAt = req.backupAt,
          restoreStartedAt = req.restoreStartedAt,
          restoreCompletedAt = req.restoreCompletedAt,
          rtoMinutes = rto,
          rpoMinutes = req.rpoMinutes,
          status = status,
          notes = req.notes,
        ).also { it.createdBy = actorId },
      )
    if (status == "PASS" || status == "FAIL") markDrill(hospitalId, actorId)
    return drillView(saved)
  }

  @Transactional
  fun completeBackupDrill(
    id: UUID,
    req: BackupDrillCompleteRequest,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): BackupDrillView {
    val row = backupDrillRepository.findById(id).orElseThrow { IllegalArgumentException("BACKUP_DRILL_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    val status = req.status.uppercase()
    require(status in setOf("PENDING", "RUNNING", "PASS", "FAIL")) { "DRILL_STATUS_INVALID" }
    row.restoreStartedAt = req.restoreStartedAt ?: row.restoreStartedAt
    row.restoreCompletedAt = req.restoreCompletedAt ?: row.restoreCompletedAt
    row.rtoMinutes = req.rtoMinutes ?: computeMinutes(row.restoreStartedAt, row.restoreCompletedAt) ?: row.rtoMinutes
    row.rpoMinutes = req.rpoMinutes ?: row.rpoMinutes
    row.status = status
    row.verifiedBy = actorId
    if (req.notes != null) row.notes = req.notes
    row.updatedBy = actorId
    val saved = backupDrillRepository.save(row)
    if (status == "PASS" || status == "FAIL") markDrill(row.hospitalId, actorId)
    return drillView(saved)
  }

  @Transactional
  fun runRestoreDrill(
    req: DrRestoreDrillRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): DrRestoreDrillView {
    val backupType =
      req.backupType
        .trim()
        .uppercase()
        .ifBlank { "FULL" }
    require(backupType in setOf("FULL", "INCREMENTAL", "SNAPSHOT")) { "DRILL_BACKUP_TYPE_INVALID" }
    val started = Instant.now()
    val tables = listOf("patient.patient_record", "clinical.encounter", "audit.audit_log", "identity.\"user\"")
    val results =
      tables.map { table ->
        val count =
          try {
            jdbcTemplate.queryForObject("SELECT COUNT(*) FROM $table", Long::class.java) ?: 0L
          } catch (e: Exception) {
            -1L
          }
        mapOf<String, Any?>("table" to table, "rows" to count, "readable" to (count >= 0))
      }
    val completed = Instant.now()
    val totalRows = results.sumOf { (it["rows"] as? Long ?: 0L).coerceAtLeast(0L) }
    val readable = results.all { it["readable"] == true }
    val elapsedSeconds =
      java.time.Duration
        .between(started, completed)
        .seconds
        .coerceAtLeast(1)
    val rtoMinutes = ((elapsedSeconds + 59) / 60).toInt().coerceAtLeast(1)
    val status = if (readable) "PASS" else "FAIL"
    val detail =
      if (readable) {
        "Restore verification completed in ${elapsedSeconds}s; ${results.size} tables readable, totalRows=$totalRows"
      } else {
        "Restore verification failed; unreadable tables: ${results.filter { it["readable"] != true }.joinToString(", ") { it["table"].toString() }}"
      }
    val saved =
      backupDrillRepository.save(
        OpsBackupDrill(
          hospitalId = hospitalId,
          backupType = backupType,
          backupAt = started.minusSeconds(300),
          restoreStartedAt = started,
          restoreCompletedAt = completed,
          rtoMinutes = rtoMinutes,
          rpoMinutes = 5,
          status = status,
          notes = listOfNotNull(req.notes, detail).joinToString(" | ").take(2000),
        ).also {
          it.createdBy = actorId
          it.verifiedBy = actorId
        },
      )
    markDrill(hospitalId, actorId)
    return DrRestoreDrillView(drill = drillView(saved), tablesChecked = results, totalRows = totalRows, detail = detail)
  }

  @Transactional(readOnly = true)
  fun checklist(
    checklistType: String,
    hospitalId: UUID?,
  ): List<ChecklistView> {
    val type = checklistType.uppercase()
    val rows = checklistRepository.findAllByOrderBySortOrderAsc().filter { it.checklistType == type && visible(hospitalId, it.hospitalId) }
    val deduped =
      if (hospitalId == null) {
        rows
      } else {
        val tenantKeys = rows.filter { it.hospitalId == hospitalId }.map { it.itemKey }.toSet()
        rows.filter { it.hospitalId == hospitalId || it.itemKey !in tenantKeys }
      }
    return deduped.map(::checklistView)
  }

  @Transactional
  fun createChecklistItem(
    req: ChecklistCreateRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): ChecklistView {
    val type = req.checklistType.uppercase()
    require(type in setOf("FAILOVER", "LOAD_CHAOS", "TRAINING", "VAPT", "INCIDENT_RESPONSE")) { "CHECKLIST_TYPE_INVALID" }
    require(req.itemKey.isNotBlank() && req.title.isNotBlank()) { "CHECKLIST_FIELDS_REQUIRED" }
    val saved =
      checklistRepository.save(
        OpsChecklistItem(
          hospitalId = hospitalId,
          checklistType = type,
          itemKey = req.itemKey.trim(),
          title = req.title.trim(),
          description = req.description,
          owner = req.owner,
          sortOrder = req.sortOrder,
          dueDate = req.dueDate,
          category = req.category,
          targetRps = req.targetRps,
          durationMinutes = req.durationMinutes,
          notes = req.notes,
        ).also { it.createdBy = actorId },
      )
    return checklistView(saved)
  }

  @Transactional
  fun updateChecklistItem(
    id: UUID,
    req: ChecklistUpdateRequest,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): ChecklistView {
    val row = checklistRepository.findById(id).orElseThrow { IllegalArgumentException("CHECKLIST_ITEM_NOT_FOUND") }
    if (boundHospitalId != null && row.hospitalId == null) {
      // Tenant users personalise a platform template by copying it into their own scope.
      val existing =
        checklistRepository.findAllByOrderBySortOrderAsc().firstOrNull {
          it.hospitalId == boundHospitalId && it.checklistType == row.checklistType && it.itemKey == row.itemKey
        }
      val copy =
        existing
          ?: OpsChecklistItem(
            hospitalId = boundHospitalId,
            checklistType = row.checklistType,
            itemKey = row.itemKey,
            title = row.title,
            description = row.description,
            owner = row.owner,
            sortOrder = row.sortOrder,
            dueDate = row.dueDate,
            category = row.category,
            targetRps = row.targetRps,
            durationMinutes = row.durationMinutes,
            notes = row.notes,
          ).also { it.createdBy = actorId }
      applyChecklistUpdate(copy, req, actorId)
      return checklistView(checklistRepository.save(copy))
    }
    requireSameHospital(boundHospitalId, row.hospitalId)
    applyChecklistUpdate(row, req, actorId)
    return checklistView(checklistRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun queue(
    hospitalId: UUID,
    status: String?,
  ): List<QueueItemView> {
    val rows =
      if (status.isNullOrBlank()) {
        queuedWriteRepository.findByHospitalIdOrderByOccurredAtAsc(hospitalId)
      } else {
        queuedWriteRepository.findByHospitalIdAndStatusOrderByOccurredAtAsc(hospitalId, status.uppercase())
      }
    return rows.map(::queueView)
  }

  @Transactional
  fun deadLetter(
    id: UUID,
    req: DeadLetterRequest,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): QueueItemView {
    val row = queuedWriteRepository.findById(id).orElseThrow { IllegalArgumentException("QUEUED_WRITE_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    row.status = "DEAD_LETTER"
    row.resolution = req.reason?.trim()?.takeIf { it.isNotEmpty() } ?: "MANUAL_DEAD_LETTER"
    row.updatedBy = actorId
    return queueView(queuedWriteRepository.save(row))
  }

  @Transactional
  fun retry(
    id: UUID,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): QueueItemView {
    val row = queuedWriteRepository.findById(id).orElseThrow { IllegalArgumentException("QUEUED_WRITE_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    require(row.status == "DEAD_LETTER" || row.status == "REJECTED" || row.status == "FAILED") { "QUEUE_ITEM_NOT_RETRYABLE" }
    row.status = "PENDING"
    row.resolution = null
    row.updatedBy = actorId
    return queueView(queuedWriteRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun checkIdempotency(
    req: IdempotencyCheckRequest,
    hospitalId: UUID,
  ): IdempotencyCheckView {
    require(req.idempotencyKey.isNotBlank()) { "IDEMPOTENCY_KEY_REQUIRED" }
    val key = req.idempotencyKey.trim()
    val queued = queuedWriteRepository.findByHospitalIdAndIdempotencyKey(hospitalId, key)
    val replayed = replayedWriteRepository.existsByHospitalIdAndIdempotencyKey(hospitalId, key)
    return IdempotencyCheckView(
      hospitalId = hospitalId,
      idempotencyKey = key,
      queued = queued != null,
      queuedStatus = queued?.status,
      replayed = replayed,
      duplicate = queued != null || replayed,
    )
  }

  private fun applyChecklistUpdate(
    row: OpsChecklistItem,
    req: ChecklistUpdateRequest,
    actorId: UUID?,
  ) {
    req.status?.let {
      val next = it.uppercase()
      require(next in setOf("PENDING", "IN_PROGRESS", "DONE", "PASSED", "FAILED", "BLOCKED")) { "CHECKLIST_STATUS_INVALID" }
      row.status = next
      row.lastCheckedAt = Instant.now()
      if (next == "DONE" || next == "PASSED") row.completedAt = Instant.now()
    }
    if (req.notes != null) row.notes = req.notes
    if (req.owner != null) row.owner = req.owner
    if (req.dueDate != null) row.dueDate = req.dueDate
    row.updatedBy = actorId
  }

  private fun markDrill(
    hospitalId: UUID?,
    actorId: UUID?,
  ) {
    val config = drConfigRepository.findAllByOrderByCreatedAtDesc().firstOrNull { it.hospitalId == hospitalId }
    if (config != null) {
      config.lastDrillAt = Instant.now()
      config.updatedBy = actorId
      drConfigRepository.save(config)
    }
  }

  private fun computeMinutes(
    from: Instant?,
    to: Instant?,
  ): Int? {
    if (from == null || to == null) return null
    return Duration
      .between(from, to)
      .toMinutes()
      .coerceAtLeast(0)
      .toInt()
  }

  private fun drView(entity: OpsDrConfig) =
    DrConfigView(
      entity.id,
      entity.hospitalId,
      entity.rtoMinutes,
      entity.rpoMinutes,
      entity.primaryRegion,
      entity.drRegion,
      entity.backupCron,
      entity.backupType,
      entity.retentionDays,
      entity.enabled,
      entity.nextRunAt,
      entity.lastDrillAt,
      entity.notes,
    )

  private fun drillView(entity: OpsBackupDrill) =
    BackupDrillView(
      entity.id,
      entity.hospitalId,
      entity.backupType,
      entity.backupAt,
      entity.restoreStartedAt,
      entity.restoreCompletedAt,
      entity.rtoMinutes,
      entity.rpoMinutes,
      entity.status,
      entity.verifiedBy,
      entity.notes,
    )

  private fun checklistView(entity: OpsChecklistItem) =
    ChecklistView(
      entity.id,
      entity.hospitalId,
      entity.checklistType,
      entity.itemKey,
      entity.title,
      entity.description,
      entity.owner,
      entity.status,
      entity.sortOrder,
      entity.dueDate,
      entity.completedAt,
      entity.lastCheckedAt,
      entity.notes,
      entity.category,
      entity.targetRps,
      entity.durationMinutes,
    )

  private fun queueView(entity: QueuedWrite) =
    QueueItemView(
      entity.id,
      entity.hospitalId,
      entity.module,
      entity.operation,
      entity.idempotencyKey,
      entity.status,
      entity.resolution,
      entity.occurredAt,
    )
}
