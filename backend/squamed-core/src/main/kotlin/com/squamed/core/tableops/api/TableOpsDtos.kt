package com.squamed.core.tableops.api

import com.squamed.core.tableops.domain.TableOpsBulkActionJob
import com.squamed.core.tableops.domain.TableOpsExportJob
import com.squamed.core.tableops.domain.TableOpsPreference
import com.squamed.core.tableops.domain.TableOpsView
import java.time.Instant
import java.util.UUID

data class TableOpsViewDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val tableCode: String,
  val name: String,
  val filtersJson: String?,
  val sortJson: String?,
  val columnsJson: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: TableOpsView) =
      TableOpsViewDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        tableCode = entity.tableCode,
        name = entity.name,
        filtersJson = entity.filtersJson,
        sortJson = entity.sortJson,
        columnsJson = entity.columnsJson,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class TableOpsViewRequest(
  val userId: UUID? = null,
  val tableCode: String? = null,
  val name: String? = null,
  val filtersJson: String? = null,
  val sortJson: String? = null,
  val columnsJson: String? = null,
  val status: String? = null,
)

data class TableOpsViewStatusRequest(
  val status: String? = null,
)

data class TableOpsPreferenceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val tableCode: String,
  val density: String,
  val pageSize: Int,
  val columnsJson: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: TableOpsPreference) =
      TableOpsPreferenceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        tableCode = entity.tableCode,
        density = entity.density,
        pageSize = entity.pageSize,
        columnsJson = entity.columnsJson,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class TableOpsPreferenceRequest(
  val userId: UUID? = null,
  val tableCode: String? = null,
  val density: String? = null,
  val pageSize: Int? = null,
  val columnsJson: String? = null,
  val status: String? = null,
)

data class TableOpsPreferenceStatusRequest(
  val status: String? = null,
)

data class TableOpsBulkJobDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val tableCode: String,
  val actionCode: String,
  val recordIdsJson: String?,
  val status: String,
  val requestedBy: UUID?,
  val requestedAt: Instant?,
  val completedAt: Instant?,
  val resultJson: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: TableOpsBulkActionJob) =
      TableOpsBulkJobDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        tableCode = entity.tableCode,
        actionCode = entity.actionCode,
        recordIdsJson = entity.recordIdsJson,
        status = entity.status,
        requestedBy = entity.requestedBy,
        requestedAt = entity.requestedAt,
        completedAt = entity.completedAt,
        resultJson = entity.resultJson,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class TableOpsBulkJobRequest(
  val tableCode: String? = null,
  val actionCode: String? = null,
  val recordIdsJson: String? = null,
  val requestedBy: UUID? = null,
)

data class TableOpsBulkJobStatusRequest(
  val status: String? = null,
  val resultJson: String? = null,
)

data class TableOpsExportJobDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val tableCode: String,
  val format: String,
  val filtersJson: String?,
  val status: String,
  val requestedBy: UUID?,
  val requestedAt: Instant?,
  val completedAt: Instant?,
  val fileRef: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: TableOpsExportJob) =
      TableOpsExportJobDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        tableCode = entity.tableCode,
        format = entity.format,
        filtersJson = entity.filtersJson,
        status = entity.status,
        requestedBy = entity.requestedBy,
        requestedAt = entity.requestedAt,
        completedAt = entity.completedAt,
        fileRef = entity.fileRef,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class TableOpsExportJobRequest(
  val tableCode: String? = null,
  val format: String? = null,
  val filtersJson: String? = null,
  val requestedBy: UUID? = null,
)

data class TableOpsExportJobStatusRequest(
  val status: String? = null,
  val fileRef: String? = null,
)
