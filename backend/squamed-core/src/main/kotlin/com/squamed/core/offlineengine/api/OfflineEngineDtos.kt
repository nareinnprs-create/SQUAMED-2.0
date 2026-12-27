package com.squamed.core.offlineengine.api

import com.squamed.core.offlineengine.domain.OfflineEngineHealthCheck
import com.squamed.core.offlineengine.domain.OfflineEnginePack
import com.squamed.core.offlineengine.domain.OfflineEnginePackItem
import com.squamed.core.offlineengine.domain.OfflineEnginePaperFallback
import com.squamed.core.offlineengine.domain.OfflineEngineSyncConflict
import com.squamed.core.offlineengine.domain.OfflineEngineSyncQueueItem
import java.time.Instant
import java.util.UUID

data class OfflineEnginePackDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val packCode: String,
  val name: String,
  val department: String?,
  val scope: String,
  val version: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OfflineEnginePack) =
      OfflineEnginePackDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        packCode = entity.packCode,
        name = entity.name,
        department = entity.department,
        scope = entity.scope,
        version = entity.packVersion,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OfflineEnginePackRequest(
  val packCode: String? = null,
  val name: String? = null,
  val department: String? = null,
  val scope: String? = null,
  val version: String? = null,
  val status: String? = null,
)

data class OfflineEngineStatusRequest(
  val status: String? = null,
)

data class OfflineEnginePackItemDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val packId: UUID?,
  val resourcePath: String,
  val cachePolicy: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OfflineEnginePackItem) =
      OfflineEnginePackItemDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        packId = entity.packId,
        resourcePath = entity.resourcePath,
        cachePolicy = entity.cachePolicy,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OfflineEnginePackItemRequest(
  val packId: UUID? = null,
  val resourcePath: String? = null,
  val cachePolicy: String? = null,
  val status: String? = null,
)

data class OfflineEngineSyncQueueDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val deviceId: String?,
  val entityType: String,
  val entityRef: String,
  val payloadJson: String?,
  val status: String,
  val queuedAt: Instant?,
  val syncedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OfflineEngineSyncQueueItem) =
      OfflineEngineSyncQueueDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        deviceId = entity.deviceId,
        entityType = entity.entityType,
        entityRef = entity.entityRef,
        payloadJson = entity.payloadJson,
        status = entity.status,
        queuedAt = entity.queuedAt,
        syncedAt = entity.syncedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OfflineEngineSyncQueueRequest(
  val userId: UUID? = null,
  val deviceId: String? = null,
  val entityType: String? = null,
  val entityRef: String? = null,
  val payloadJson: String? = null,
  val queuedAt: Instant? = null,
)

data class OfflineEngineSyncQueueStatusRequest(
  val status: String? = null,
  val syncedAt: Instant? = null,
)

data class OfflineEngineConflictDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val queueId: UUID?,
  val entityRef: String,
  val localJson: String?,
  val serverJson: String?,
  val resolution: String?,
  val status: String,
  val resolvedBy: UUID?,
  val resolvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OfflineEngineSyncConflict) =
      OfflineEngineConflictDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        queueId = entity.queueId,
        entityRef = entity.entityRef,
        localJson = entity.localJson,
        serverJson = entity.serverJson,
        resolution = entity.resolution,
        status = entity.status,
        resolvedBy = entity.resolvedBy,
        resolvedAt = entity.resolvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OfflineEngineConflictRequest(
  val queueId: UUID? = null,
  val entityRef: String? = null,
  val localJson: String? = null,
  val serverJson: String? = null,
  val resolution: String? = null,
)

data class OfflineEngineConflictStatusRequest(
  val status: String? = null,
  val resolution: String? = null,
)

data class OfflineEnginePaperFallbackDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val department: String,
  val formCode: String,
  val status: String,
  val lastPrintedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OfflineEnginePaperFallback) =
      OfflineEnginePaperFallbackDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        department = entity.department,
        formCode = entity.formCode,
        status = entity.status,
        lastPrintedAt = entity.lastPrintedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OfflineEnginePaperFallbackRequest(
  val department: String? = null,
  val formCode: String? = null,
  val status: String? = null,
  val lastPrintedAt: Instant? = null,
)

data class OfflineEnginePaperFallbackStatusRequest(
  val status: String? = null,
  val lastPrintedAt: Instant? = null,
)

data class OfflineEngineHealthCheckDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val deviceId: String?,
  val result: String,
  val details: String?,
  val status: String,
  val checkedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: OfflineEngineHealthCheck) =
      OfflineEngineHealthCheckDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        deviceId = entity.deviceId,
        result = entity.result,
        details = entity.details,
        status = entity.status,
        checkedAt = entity.checkedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class OfflineEngineHealthCheckRequest(
  val deviceId: String? = null,
  val result: String? = null,
  val details: String? = null,
  val checkedAt: Instant? = null,
)
