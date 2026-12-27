package com.squamed.core.tableops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.tableops.api.TableOpsBulkJobDto
import com.squamed.core.tableops.api.TableOpsBulkJobRequest
import com.squamed.core.tableops.api.TableOpsBulkJobStatusRequest
import com.squamed.core.tableops.api.TableOpsExportJobDto
import com.squamed.core.tableops.api.TableOpsExportJobRequest
import com.squamed.core.tableops.api.TableOpsExportJobStatusRequest
import com.squamed.core.tableops.api.TableOpsPreferenceDto
import com.squamed.core.tableops.api.TableOpsPreferenceRequest
import com.squamed.core.tableops.api.TableOpsPreferenceStatusRequest
import com.squamed.core.tableops.api.TableOpsViewDto
import com.squamed.core.tableops.api.TableOpsViewRequest
import com.squamed.core.tableops.api.TableOpsViewStatusRequest
import com.squamed.core.tableops.domain.TableOpsBulkActionJob
import com.squamed.core.tableops.domain.TableOpsExportJob
import com.squamed.core.tableops.domain.TableOpsPreference
import com.squamed.core.tableops.domain.TableOpsView
import com.squamed.core.tableops.repository.TableOpsBulkActionJobRepository
import com.squamed.core.tableops.repository.TableOpsExportJobRepository
import com.squamed.core.tableops.repository.TableOpsPreferenceRepository
import com.squamed.core.tableops.repository.TableOpsViewRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class TableOpsService(
  private val viewRepository: TableOpsViewRepository,
  private val preferenceRepository: TableOpsPreferenceRepository,
  private val bulkJobRepository: TableOpsBulkActionJobRepository,
  private val exportJobRepository: TableOpsExportJobRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val VIEW_STATUSES = setOf("ACTIVE", "INACTIVE")
    val PREFERENCE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val JOB_STATUSES = setOf("QUEUED", "RUNNING", "COMPLETED", "FAILED")
    val EXPORT_FORMATS = setOf("CSV", "XLSX", "PDF")
    val DENSITIES = setOf("comfortable", "compact", "spacious")
  }

  // --- Saved views ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun views(
    hospitalId: UUID,
    tableCode: String?,
    status: String?,
  ): List<TableOpsViewDto> {
    val code = tableCode?.trim()?.ifEmpty { null }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in VIEW_STATUSES) { "TABLEOPS_VIEW_STATUS_INVALID" }
    return viewRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { code == null || it.tableCode == code }
      .filter { st == null || it.status == st }
      .map { TableOpsViewDto.from(it) }
  }

  @Transactional
  fun createView(
    hospitalId: UUID,
    req: TableOpsViewRequest,
  ): TableOpsViewDto {
    val tableCode = req.tableCode?.trim().orEmpty()
    require(tableCode.isNotEmpty() && tableCode.length <= 80) { "TABLEOPS_TABLE_CODE_INVALID" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "TABLEOPS_VIEW_NAME_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in VIEW_STATUSES) { "TABLEOPS_VIEW_STATUS_INVALID" }
    val saved =
      viewRepository.save(
        TableOpsView(
          hospitalId = hospitalId,
          userId = req.userId,
          tableCode = tableCode,
          name = name,
          filtersJson = req.filtersJson?.trim()?.ifEmpty { null },
          sortJson = req.sortJson?.trim()?.ifEmpty { null },
          columnsJson = req.columnsJson?.trim()?.ifEmpty { null },
          status = status,
        ),
      )
    return TableOpsViewDto.from(saved)
  }

  @Transactional
  fun updateViewStatus(
    id: UUID,
    hospitalId: UUID,
    req: TableOpsViewStatusRequest,
  ): TableOpsViewDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in VIEW_STATUSES) { "TABLEOPS_VIEW_STATUS_INVALID" }
    val view =
      viewRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("TABLEOPS_VIEW_NOT_FOUND")
    view.status = status
    return TableOpsViewDto.from(viewRepository.save(view))
  }

  // --- Table preferences ---------------------------------------------------
  @Transactional(readOnly = true)
  fun preferences(
    hospitalId: UUID,
    tableCode: String?,
    status: String?,
  ): List<TableOpsPreferenceDto> {
    val code = tableCode?.trim()?.ifEmpty { null }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PREFERENCE_STATUSES) { "TABLEOPS_PREFERENCE_STATUS_INVALID" }
    return preferenceRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { code == null || it.tableCode == code }
      .filter { st == null || it.status == st }
      .map { TableOpsPreferenceDto.from(it) }
  }

  @Transactional
  fun createPreference(
    hospitalId: UUID,
    req: TableOpsPreferenceRequest,
  ): TableOpsPreferenceDto {
    val tableCode = req.tableCode?.trim().orEmpty()
    require(tableCode.isNotEmpty() && tableCode.length <= 80) { "TABLEOPS_TABLE_CODE_INVALID" }
    val density =
      req.density
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "comfortable"
    require(density in DENSITIES) { "TABLEOPS_DENSITY_INVALID" }
    val pageSize = req.pageSize ?: 25
    require(pageSize in 1..500) { "TABLEOPS_PAGE_SIZE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in PREFERENCE_STATUSES) { "TABLEOPS_PREFERENCE_STATUS_INVALID" }
    val saved =
      preferenceRepository.save(
        TableOpsPreference(
          hospitalId = hospitalId,
          userId = req.userId,
          tableCode = tableCode,
          density = density,
          pageSize = pageSize,
          columnsJson = req.columnsJson?.trim()?.ifEmpty { null },
          status = status,
        ),
      )
    return TableOpsPreferenceDto.from(saved)
  }

  @Transactional
  fun updatePreferenceStatus(
    id: UUID,
    hospitalId: UUID,
    req: TableOpsPreferenceStatusRequest,
  ): TableOpsPreferenceDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in PREFERENCE_STATUSES) { "TABLEOPS_PREFERENCE_STATUS_INVALID" }
    val pref =
      preferenceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("TABLEOPS_PREFERENCE_NOT_FOUND")
    pref.status = status
    return TableOpsPreferenceDto.from(preferenceRepository.save(pref))
  }

  // --- Bulk action jobs ----------------------------------------------------
  @Transactional(readOnly = true)
  fun bulkJobs(
    hospitalId: UUID,
    tableCode: String?,
    status: String?,
  ): List<TableOpsBulkJobDto> {
    val code = tableCode?.trim()?.ifEmpty { null }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in JOB_STATUSES) { "TABLEOPS_BULK_STATUS_INVALID" }
    return bulkJobRepository
      .findByHospitalIdOrderByRequestedAtDesc(hospitalId)
      .filter { code == null || it.tableCode == code }
      .filter { st == null || it.status == st }
      .map { TableOpsBulkJobDto.from(it) }
  }

  @Transactional
  fun createBulkJob(
    hospitalId: UUID,
    req: TableOpsBulkJobRequest,
  ): TableOpsBulkJobDto {
    val tableCode = req.tableCode?.trim().orEmpty()
    require(tableCode.isNotEmpty() && tableCode.length <= 80) { "TABLEOPS_TABLE_CODE_INVALID" }
    val actionCode = req.actionCode?.trim().orEmpty()
    require(actionCode.isNotEmpty() && actionCode.length <= 80) { "TABLEOPS_ACTION_CODE_INVALID" }
    val saved =
      bulkJobRepository.save(
        TableOpsBulkActionJob(
          hospitalId = hospitalId,
          tableCode = tableCode,
          actionCode = actionCode,
          recordIdsJson = req.recordIdsJson?.trim()?.ifEmpty { null },
          status = "QUEUED",
          requestedBy = req.requestedBy,
          requestedAt = Instant.now(),
        ),
      )
    return TableOpsBulkJobDto.from(saved)
  }

  @Transactional
  fun updateBulkJobStatus(
    id: UUID,
    hospitalId: UUID,
    req: TableOpsBulkJobStatusRequest,
  ): TableOpsBulkJobDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in JOB_STATUSES) { "TABLEOPS_BULK_STATUS_INVALID" }
    val job =
      bulkJobRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("TABLEOPS_BULK_JOB_NOT_FOUND")
    val wasCompleted = job.status == "COMPLETED"
    job.status = status
    req.resultJson?.let { job.resultJson = it.trim().ifEmpty { null } }
    job.completedAt =
      when (status) {
        "COMPLETED" -> job.completedAt ?: Instant.now()
        "QUEUED", "RUNNING" -> null
        else -> job.completedAt
      }
    val saved = bulkJobRepository.save(job)
    if (status == "COMPLETED" && !wasCompleted) {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "tableops.bulk_completed",
          occurredAt = Instant.now(),
          source = "tableops",
          entityType = "bulk_action_job",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "bulkJobId" to saved.id,
              "tableCode" to saved.tableCode,
              "actionCode" to saved.actionCode,
              "status" to saved.status,
              "location" to "TABLE_OPS",
            ),
        ),
      )
    }
    return TableOpsBulkJobDto.from(saved)
  }

  // --- Export jobs ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun exportJobs(
    hospitalId: UUID,
    tableCode: String?,
    status: String?,
  ): List<TableOpsExportJobDto> {
    val code = tableCode?.trim()?.ifEmpty { null }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in JOB_STATUSES) { "TABLEOPS_EXPORT_STATUS_INVALID" }
    return exportJobRepository
      .findByHospitalIdOrderByRequestedAtDesc(hospitalId)
      .filter { code == null || it.tableCode == code }
      .filter { st == null || it.status == st }
      .map { TableOpsExportJobDto.from(it) }
  }

  @Transactional
  fun createExportJob(
    hospitalId: UUID,
    req: TableOpsExportJobRequest,
  ): TableOpsExportJobDto {
    val tableCode = req.tableCode?.trim().orEmpty()
    require(tableCode.isNotEmpty() && tableCode.length <= 80) { "TABLEOPS_TABLE_CODE_INVALID" }
    val format =
      req.format
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(format in EXPORT_FORMATS) { "TABLEOPS_EXPORT_FORMAT_INVALID" }
    val saved =
      exportJobRepository.save(
        TableOpsExportJob(
          hospitalId = hospitalId,
          tableCode = tableCode,
          format = format,
          filtersJson = req.filtersJson?.trim()?.ifEmpty { null },
          status = "QUEUED",
          requestedBy = req.requestedBy,
          requestedAt = Instant.now(),
        ),
      )
    return TableOpsExportJobDto.from(saved)
  }

  @Transactional
  fun updateExportJobStatus(
    id: UUID,
    hospitalId: UUID,
    req: TableOpsExportJobStatusRequest,
  ): TableOpsExportJobDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in JOB_STATUSES) { "TABLEOPS_EXPORT_STATUS_INVALID" }
    val job =
      exportJobRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("TABLEOPS_EXPORT_JOB_NOT_FOUND")
    val wasCompleted = job.status == "COMPLETED"
    job.status = status
    req.fileRef?.let { job.fileRef = it.trim().take(300).ifEmpty { null } }
    job.completedAt =
      when (status) {
        "COMPLETED" -> job.completedAt ?: Instant.now()
        "QUEUED", "RUNNING" -> null
        else -> job.completedAt
      }
    val saved = exportJobRepository.save(job)
    if (status == "COMPLETED" && !wasCompleted) {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "tableops.export_completed",
          occurredAt = Instant.now(),
          source = "tableops",
          entityType = "export_job",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "exportJobId" to saved.id,
              "tableCode" to saved.tableCode,
              "format" to saved.format,
              "fileRef" to saved.fileRef,
              "status" to saved.status,
              "location" to "TABLE_OPS",
            ),
        ),
      )
    }
    return TableOpsExportJobDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val views = viewRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val prefs = preferenceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val bulk = bulkJobRepository.findByHospitalIdOrderByRequestedAtDesc(hospitalId)
    val exports = exportJobRepository.findByHospitalIdOrderByRequestedAtDesc(hospitalId)
    return mapOf(
      "activeViews" to views.count { it.status == "ACTIVE" },
      "activePreferences" to prefs.count { it.status == "ACTIVE" },
      "queuedBulkJobs" to bulk.count { it.status == "QUEUED" || it.status == "RUNNING" },
      "completedBulkJobs" to bulk.count { it.status == "COMPLETED" },
      "queuedExportJobs" to exports.count { it.status == "QUEUED" || it.status == "RUNNING" },
      "completedExportJobs" to exports.count { it.status == "COMPLETED" },
    )
  }
}
