package com.squamed.core.offlineengine.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.offlineengine.api.OfflineEngineConflictDto
import com.squamed.core.offlineengine.api.OfflineEngineConflictRequest
import com.squamed.core.offlineengine.api.OfflineEngineConflictStatusRequest
import com.squamed.core.offlineengine.api.OfflineEngineHealthCheckDto
import com.squamed.core.offlineengine.api.OfflineEngineHealthCheckRequest
import com.squamed.core.offlineengine.api.OfflineEnginePackDto
import com.squamed.core.offlineengine.api.OfflineEnginePackItemDto
import com.squamed.core.offlineengine.api.OfflineEnginePackItemRequest
import com.squamed.core.offlineengine.api.OfflineEnginePackRequest
import com.squamed.core.offlineengine.api.OfflineEnginePaperFallbackDto
import com.squamed.core.offlineengine.api.OfflineEnginePaperFallbackRequest
import com.squamed.core.offlineengine.api.OfflineEnginePaperFallbackStatusRequest
import com.squamed.core.offlineengine.api.OfflineEngineStatusRequest
import com.squamed.core.offlineengine.api.OfflineEngineSyncQueueDto
import com.squamed.core.offlineengine.api.OfflineEngineSyncQueueRequest
import com.squamed.core.offlineengine.api.OfflineEngineSyncQueueStatusRequest
import com.squamed.core.offlineengine.domain.OfflineEngineHealthCheck
import com.squamed.core.offlineengine.domain.OfflineEnginePack
import com.squamed.core.offlineengine.domain.OfflineEnginePackItem
import com.squamed.core.offlineengine.domain.OfflineEnginePaperFallback
import com.squamed.core.offlineengine.domain.OfflineEngineSyncConflict
import com.squamed.core.offlineengine.domain.OfflineEngineSyncQueueItem
import com.squamed.core.offlineengine.repository.OfflineEngineHealthCheckRepository
import com.squamed.core.offlineengine.repository.OfflineEnginePackItemRepository
import com.squamed.core.offlineengine.repository.OfflineEnginePackRepository
import com.squamed.core.offlineengine.repository.OfflineEnginePaperFallbackRepository
import com.squamed.core.offlineengine.repository.OfflineEngineSyncConflictRepository
import com.squamed.core.offlineengine.repository.OfflineEngineSyncQueueRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class OfflineEngineService(
  private val packRepository: OfflineEnginePackRepository,
  private val packItemRepository: OfflineEnginePackItemRepository,
  private val syncQueueRepository: OfflineEngineSyncQueueRepository,
  private val conflictRepository: OfflineEngineSyncConflictRepository,
  private val paperFallbackRepository: OfflineEnginePaperFallbackRepository,
  private val healthCheckRepository: OfflineEngineHealthCheckRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val PACK_SCOPES = setOf("WARD", "OPD", "ED", "PHARMACY", "LAB")
    val PACK_STATUSES = setOf("ACTIVE", "INACTIVE")
    val PACK_ITEM_STATUSES = setOf("ACTIVE", "INACTIVE")
    val CACHE_POLICIES = setOf("READ", "WRITE_QUEUE")
    val QUEUE_STATUSES = setOf("QUEUED", "SYNCED", "FAILED")
    val CONFLICT_STATUSES = setOf("OPEN", "RESOLVED")
    val CONFLICT_RESOLUTIONS = setOf("KEEP_LOCAL", "KEEP_SERVER", "MERGED")
    val PAPER_STATUSES = setOf("READY", "OUTDATED")
    val HEALTH_RESULTS = setOf("PASS", "FAIL")
  }

  // --- Packs ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun packs(
    hospitalId: UUID,
    status: String?,
    scope: String?,
  ): List<OfflineEnginePackDto> {
    val st = normalize(status)
    if (st != null) require(st in PACK_STATUSES) { "OFFLINEENGINE_PACK_STATUS_INVALID" }
    val sc = normalize(scope)
    if (sc != null) require(sc in PACK_SCOPES) { "OFFLINEENGINE_PACK_SCOPE_INVALID" }
    return packRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { sc == null || it.scope == sc }
      .map { OfflineEnginePackDto.from(it) }
  }

  @Transactional
  fun createPack(
    hospitalId: UUID,
    req: OfflineEnginePackRequest,
  ): OfflineEnginePackDto {
    val packCode = req.packCode?.trim().orEmpty()
    require(packCode.isNotEmpty() && packCode.length <= 60) { "OFFLINEENGINE_PACK_CODE_INVALID" }
    require(!packRepository.existsByHospitalIdAndPackCode(hospitalId, packCode)) { "OFFLINEENGINE_PACK_CODE_DUPLICATE" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "OFFLINEENGINE_PACK_NAME_INVALID" }
    val scope = normalize(req.scope).orEmpty()
    require(scope in PACK_SCOPES) { "OFFLINEENGINE_PACK_SCOPE_INVALID" }
    val status = normalize(req.status) ?: "ACTIVE"
    require(status in PACK_STATUSES) { "OFFLINEENGINE_PACK_STATUS_INVALID" }
    val saved =
      packRepository.save(
        OfflineEnginePack(
          hospitalId = hospitalId,
          packCode = packCode,
          name = name,
          department =
            req.department
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          scope = scope,
          packVersion =
            req.version
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return OfflineEnginePackDto.from(saved)
  }

  @Transactional
  fun updatePackStatus(
    id: UUID,
    hospitalId: UUID,
    req: OfflineEngineStatusRequest,
  ): OfflineEnginePackDto {
    val status = normalize(req.status).orEmpty()
    require(status in PACK_STATUSES) { "OFFLINEENGINE_PACK_STATUS_INVALID" }
    val pack =
      packRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OFFLINEENGINE_PACK_NOT_FOUND")
    pack.status = status
    return OfflineEnginePackDto.from(packRepository.save(pack))
  }

  // --- Pack items ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun packItems(
    hospitalId: UUID,
    packId: UUID?,
    status: String?,
    cachePolicy: String?,
  ): List<OfflineEnginePackItemDto> {
    val st = normalize(status)
    if (st != null) require(st in PACK_ITEM_STATUSES) { "OFFLINEENGINE_PACK_ITEM_STATUS_INVALID" }
    val policy = normalize(cachePolicy)
    if (policy != null) require(policy in CACHE_POLICIES) { "OFFLINEENGINE_CACHE_POLICY_INVALID" }
    return packItemRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { packId == null || it.packId == packId }
      .filter { st == null || it.status == st }
      .filter { policy == null || it.cachePolicy == policy }
      .map { OfflineEnginePackItemDto.from(it) }
  }

  @Transactional
  fun createPackItem(
    hospitalId: UUID,
    req: OfflineEnginePackItemRequest,
  ): OfflineEnginePackItemDto {
    val resourcePath = req.resourcePath?.trim().orEmpty()
    require(resourcePath.isNotEmpty() && resourcePath.length <= 240) { "OFFLINEENGINE_RESOURCE_PATH_INVALID" }
    val cachePolicy = normalize(req.cachePolicy).orEmpty()
    require(cachePolicy in CACHE_POLICIES) { "OFFLINEENGINE_CACHE_POLICY_INVALID" }
    req.packId?.let {
      require(packRepository.findByIdAndHospitalId(it, hospitalId) != null) { "OFFLINEENGINE_PACK_NOT_FOUND" }
    }
    val status = normalize(req.status) ?: "ACTIVE"
    require(status in PACK_ITEM_STATUSES) { "OFFLINEENGINE_PACK_ITEM_STATUS_INVALID" }
    val saved =
      packItemRepository.save(
        OfflineEnginePackItem(
          hospitalId = hospitalId,
          packId = req.packId,
          resourcePath = resourcePath,
          cachePolicy = cachePolicy,
          status = status,
        ),
      )
    return OfflineEnginePackItemDto.from(saved)
  }

  @Transactional
  fun updatePackItemStatus(
    id: UUID,
    hospitalId: UUID,
    req: OfflineEngineStatusRequest,
  ): OfflineEnginePackItemDto {
    val status = normalize(req.status).orEmpty()
    require(status in PACK_ITEM_STATUSES) { "OFFLINEENGINE_PACK_ITEM_STATUS_INVALID" }
    val item =
      packItemRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OFFLINEENGINE_PACK_ITEM_NOT_FOUND")
    item.status = status
    return OfflineEnginePackItemDto.from(packItemRepository.save(item))
  }

  // --- Sync queue ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun syncQueue(
    hospitalId: UUID,
    status: String?,
    deviceId: String?,
    entityType: String?,
  ): List<OfflineEngineSyncQueueDto> {
    val st = normalize(status)
    if (st != null) require(st in QUEUE_STATUSES) { "OFFLINEENGINE_QUEUE_STATUS_INVALID" }
    val device = deviceId?.trim()?.ifEmpty { null }
    val type = entityType?.trim()?.uppercase()?.ifEmpty { null }
    return syncQueueRepository
      .findByHospitalIdOrderByQueuedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { device == null || it.deviceId == device }
      .filter { type == null || it.entityType == type }
      .map { OfflineEngineSyncQueueDto.from(it) }
  }

  @Transactional
  fun createSyncQueueItem(
    hospitalId: UUID,
    req: OfflineEngineSyncQueueRequest,
  ): OfflineEngineSyncQueueDto {
    val entityType =
      req.entityType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(entityType.isNotEmpty() && entityType.length <= 80) { "OFFLINEENGINE_ENTITY_TYPE_INVALID" }
    val entityRef = req.entityRef?.trim().orEmpty()
    require(entityRef.isNotEmpty() && entityRef.length <= 160) { "OFFLINEENGINE_ENTITY_REF_INVALID" }
    val saved =
      syncQueueRepository.save(
        OfflineEngineSyncQueueItem(
          hospitalId = hospitalId,
          userId = req.userId,
          deviceId =
            req.deviceId
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          entityType = entityType,
          entityRef = entityRef,
          payloadJson = req.payloadJson?.takeIf { it.isNotBlank() },
          status = "QUEUED",
          queuedAt = req.queuedAt ?: Instant.now(),
        ),
      )
    return OfflineEngineSyncQueueDto.from(saved)
  }

  @Transactional
  fun updateSyncQueueStatus(
    id: UUID,
    hospitalId: UUID,
    req: OfflineEngineSyncQueueStatusRequest,
  ): OfflineEngineSyncQueueDto {
    val status = normalize(req.status).orEmpty()
    require(status in QUEUE_STATUSES) { "OFFLINEENGINE_QUEUE_STATUS_INVALID" }
    val item =
      syncQueueRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OFFLINEENGINE_QUEUE_ITEM_NOT_FOUND")
    item.status = status
    when (status) {
      "SYNCED" -> item.syncedAt = req.syncedAt ?: Instant.now()
      "QUEUED" -> item.syncedAt = null
    }
    val saved = syncQueueRepository.save(item)
    if (status == "FAILED") publishSyncFailed(saved)
    return OfflineEngineSyncQueueDto.from(saved)
  }

  private fun publishSyncFailed(item: OfflineEngineSyncQueueItem) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "offlineengine.sync_failed",
        occurredAt = Instant.now(),
        source = "offlineengine",
        entityType = "sync_queue_item",
        entityId = item.id,
        hospitalId = item.hospitalId,
        payload =
          mapOf(
            "queueId" to item.id,
            "deviceId" to item.deviceId,
            "entityType" to item.entityType,
            "entityRef" to item.entityRef,
            "status" to item.status,
          ),
      ),
    )
  }

  // --- Conflicts -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun conflicts(
    hospitalId: UUID,
    status: String?,
    resolution: String?,
  ): List<OfflineEngineConflictDto> {
    val st = normalize(status)
    if (st != null) require(st in CONFLICT_STATUSES) { "OFFLINEENGINE_CONFLICT_STATUS_INVALID" }
    val res = normalize(resolution)
    if (res != null) require(res in CONFLICT_RESOLUTIONS) { "OFFLINEENGINE_CONFLICT_RESOLUTION_INVALID" }
    return conflictRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { res == null || it.resolution == res }
      .map { OfflineEngineConflictDto.from(it) }
  }

  @Transactional
  fun createConflict(
    hospitalId: UUID,
    req: OfflineEngineConflictRequest,
  ): OfflineEngineConflictDto {
    val entityRef = req.entityRef?.trim().orEmpty()
    require(entityRef.isNotEmpty() && entityRef.length <= 160) { "OFFLINEENGINE_CONFLICT_ENTITY_REF_INVALID" }
    req.queueId?.let {
      require(syncQueueRepository.findByIdAndHospitalId(it, hospitalId) != null) { "OFFLINEENGINE_QUEUE_ITEM_NOT_FOUND" }
    }
    val resolution = normalize(req.resolution)
    if (resolution != null) require(resolution in CONFLICT_RESOLUTIONS) { "OFFLINEENGINE_CONFLICT_RESOLUTION_INVALID" }
    val saved =
      conflictRepository.save(
        OfflineEngineSyncConflict(
          hospitalId = hospitalId,
          queueId = req.queueId,
          entityRef = entityRef,
          localJson = req.localJson?.takeIf { it.isNotBlank() },
          serverJson = req.serverJson?.takeIf { it.isNotBlank() },
          resolution = resolution,
          status = "OPEN",
        ),
      )
    return OfflineEngineConflictDto.from(saved)
  }

  @Transactional
  fun updateConflictStatus(
    id: UUID,
    hospitalId: UUID,
    req: OfflineEngineConflictStatusRequest,
    actorUserId: UUID?,
  ): OfflineEngineConflictDto {
    val status = normalize(req.status).orEmpty()
    require(status in CONFLICT_STATUSES) { "OFFLINEENGINE_CONFLICT_STATUS_INVALID" }
    val conflict =
      conflictRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OFFLINEENGINE_CONFLICT_NOT_FOUND")
    val resolution = normalize(req.resolution) ?: conflict.resolution
    if (resolution != null) require(resolution in CONFLICT_RESOLUTIONS) { "OFFLINEENGINE_CONFLICT_RESOLUTION_INVALID" }
    if (status == "RESOLVED") {
      require(resolution != null) { "OFFLINEENGINE_CONFLICT_RESOLUTION_REQUIRED" }
      conflict.resolution = resolution
      conflict.resolvedBy = actorUserId ?: conflict.resolvedBy
      conflict.resolvedAt = Instant.now()
    } else {
      conflict.resolution = resolution
      conflict.resolvedBy = null
      conflict.resolvedAt = null
    }
    conflict.status = status
    val saved = conflictRepository.save(conflict)
    if (status == "RESOLVED") publishConflictResolved(saved)
    return OfflineEngineConflictDto.from(saved)
  }

  private fun publishConflictResolved(conflict: OfflineEngineSyncConflict) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "offlineengine.conflict_resolved",
        occurredAt = Instant.now(),
        source = "offlineengine",
        entityType = "sync_conflict",
        entityId = conflict.id,
        hospitalId = conflict.hospitalId,
        payload =
          mapOf(
            "conflictId" to conflict.id,
            "queueId" to conflict.queueId,
            "entityRef" to conflict.entityRef,
            "resolution" to conflict.resolution,
            "resolvedBy" to conflict.resolvedBy,
            "status" to conflict.status,
          ),
      ),
    )
  }

  // --- Paper fallbacks -----------------------------------------------------
  @Transactional(readOnly = true)
  fun paperFallbacks(
    hospitalId: UUID,
    status: String?,
    department: String?,
  ): List<OfflineEnginePaperFallbackDto> {
    val st = normalize(status)
    if (st != null) require(st in PAPER_STATUSES) { "OFFLINEENGINE_PAPER_STATUS_INVALID" }
    val dept = department?.trim()?.uppercase()?.ifEmpty { null }
    return paperFallbackRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { dept == null || it.department.uppercase() == dept }
      .map { OfflineEnginePaperFallbackDto.from(it) }
  }

  @Transactional
  fun createPaperFallback(
    hospitalId: UUID,
    req: OfflineEnginePaperFallbackRequest,
  ): OfflineEnginePaperFallbackDto {
    val department = req.department?.trim().orEmpty()
    require(department.isNotEmpty() && department.length <= 120) { "OFFLINEENGINE_DEPARTMENT_INVALID" }
    val formCode =
      req.formCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(formCode.isNotEmpty() && formCode.length <= 60) { "OFFLINEENGINE_FORM_CODE_INVALID" }
    val status = normalize(req.status) ?: "READY"
    require(status in PAPER_STATUSES) { "OFFLINEENGINE_PAPER_STATUS_INVALID" }
    val saved =
      paperFallbackRepository.save(
        OfflineEnginePaperFallback(
          hospitalId = hospitalId,
          department = department,
          formCode = formCode,
          status = status,
          lastPrintedAt = req.lastPrintedAt,
        ),
      )
    return OfflineEnginePaperFallbackDto.from(saved)
  }

  @Transactional
  fun updatePaperFallbackStatus(
    id: UUID,
    hospitalId: UUID,
    req: OfflineEnginePaperFallbackStatusRequest,
  ): OfflineEnginePaperFallbackDto {
    val status = normalize(req.status).orEmpty()
    require(status in PAPER_STATUSES) { "OFFLINEENGINE_PAPER_STATUS_INVALID" }
    val fallback =
      paperFallbackRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("OFFLINEENGINE_PAPER_FALLBACK_NOT_FOUND")
    fallback.status = status
    req.lastPrintedAt?.let { fallback.lastPrintedAt = it }
    if (status == "READY" && req.lastPrintedAt == null && fallback.lastPrintedAt == null) {
      fallback.lastPrintedAt = Instant.now()
    }
    return OfflineEnginePaperFallbackDto.from(paperFallbackRepository.save(fallback))
  }

  // --- Health checks -------------------------------------------------------
  @Transactional(readOnly = true)
  fun healthChecks(
    hospitalId: UUID,
    result: String?,
    deviceId: String?,
  ): List<OfflineEngineHealthCheckDto> {
    val res = normalize(result)
    if (res != null) require(res in HEALTH_RESULTS) { "OFFLINEENGINE_HEALTH_RESULT_INVALID" }
    val device = deviceId?.trim()?.ifEmpty { null }
    return healthCheckRepository
      .findByHospitalIdOrderByCheckedAtDesc(hospitalId)
      .filter { res == null || it.result == res }
      .filter { device == null || it.deviceId == device }
      .map { OfflineEngineHealthCheckDto.from(it) }
  }

  @Transactional
  fun createHealthCheck(
    hospitalId: UUID,
    req: OfflineEngineHealthCheckRequest,
  ): OfflineEngineHealthCheckDto {
    val result = normalize(req.result).orEmpty()
    require(result in HEALTH_RESULTS) { "OFFLINEENGINE_HEALTH_RESULT_INVALID" }
    val saved =
      healthCheckRepository.save(
        OfflineEngineHealthCheck(
          hospitalId = hospitalId,
          deviceId =
            req.deviceId
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          result = result,
          details = req.details?.takeIf { it.isNotBlank() },
          status = "COMPLETED",
          checkedAt = req.checkedAt ?: Instant.now(),
        ),
      )
    if (result == "FAIL") publishHealthFailed(saved)
    return OfflineEngineHealthCheckDto.from(saved)
  }

  private fun publishHealthFailed(check: OfflineEngineHealthCheck) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "offlineengine.health_failed",
        occurredAt = Instant.now(),
        source = "offlineengine",
        entityType = "sync_health_check",
        entityId = check.id,
        hospitalId = check.hospitalId,
        payload =
          mapOf(
            "healthCheckId" to check.id,
            "deviceId" to check.deviceId,
            "result" to check.result,
            "details" to check.details,
          ),
      ),
    )
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val packs = packRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val items = packItemRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val queue = syncQueueRepository.findByHospitalIdOrderByQueuedAtDesc(hospitalId)
    val conflicts = conflictRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val paper = paperFallbackRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val health = healthCheckRepository.findByHospitalIdOrderByCheckedAtDesc(hospitalId)
    return mapOf(
      "activePacks" to packs.count { it.status == "ACTIVE" },
      "activePackItems" to items.count { it.status == "ACTIVE" },
      "queuedSyncItems" to queue.count { it.status == "QUEUED" },
      "failedSyncItems" to queue.count { it.status == "FAILED" },
      "openConflicts" to conflicts.count { it.status == "OPEN" },
      "readyPaperFallbacks" to paper.count { it.status == "READY" },
      "failedHealthChecks" to health.count { it.result == "FAIL" },
    )
  }

  private fun normalize(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }
}
