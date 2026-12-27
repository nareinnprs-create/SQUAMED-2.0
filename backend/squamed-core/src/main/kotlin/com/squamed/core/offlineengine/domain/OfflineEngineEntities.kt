package com.squamed.core.offlineengine.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.AttributeOverride
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "offline_pack", schema = "offlineengine")
@AttributeOverride(name = "version", column = Column(name = "version_lock", nullable = false))
class OfflineEnginePack(
  hospitalId: UUID,
  @Column(name = "pack_code", nullable = false, length = 60)
  var packCode: String,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "department", length = 120)
  var department: String? = null,
  @Column(name = "scope", nullable = false, length = 20)
  var scope: String,
  @Column(name = "version", length = 40)
  var packVersion: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "offline_pack_item", schema = "offlineengine")
class OfflineEnginePackItem(
  hospitalId: UUID,
  @Column(name = "pack_id")
  var packId: UUID? = null,
  @Column(name = "resource_path", nullable = false, length = 240)
  var resourcePath: String,
  @Column(name = "cache_policy", nullable = false, length = 20)
  var cachePolicy: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "sync_queue_item", schema = "offlineengine")
class OfflineEngineSyncQueueItem(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "device_id", length = 120)
  var deviceId: String? = null,
  @Column(name = "entity_type", nullable = false, length = 80)
  var entityType: String,
  @Column(name = "entity_ref", nullable = false, length = 160)
  var entityRef: String,
  @Column(name = "payload_json", columnDefinition = "text")
  var payloadJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "queued_at", nullable = false)
  var queuedAt: Instant = Instant.now(),
  @Column(name = "synced_at")
  var syncedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "sync_conflict", schema = "offlineengine")
class OfflineEngineSyncConflict(
  hospitalId: UUID,
  @Column(name = "queue_id")
  var queueId: UUID? = null,
  @Column(name = "entity_ref", nullable = false, length = 160)
  var entityRef: String,
  @Column(name = "local_json", columnDefinition = "text")
  var localJson: String? = null,
  @Column(name = "server_json", columnDefinition = "text")
  var serverJson: String? = null,
  @Column(name = "resolution", length = 20)
  var resolution: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "resolved_by")
  var resolvedBy: UUID? = null,
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "paper_fallback", schema = "offlineengine")
class OfflineEnginePaperFallback(
  hospitalId: UUID,
  @Column(name = "department", nullable = false, length = 120)
  var department: String,
  @Column(name = "form_code", nullable = false, length = 60)
  var formCode: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "READY",
  @Column(name = "last_printed_at")
  var lastPrintedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "sync_health_check", schema = "offlineengine")
class OfflineEngineHealthCheck(
  hospitalId: UUID,
  @Column(name = "device_id", length = 120)
  var deviceId: String? = null,
  @Column(name = "result", nullable = false, length = 20)
  var result: String,
  @Column(name = "details", columnDefinition = "text")
  var details: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPLETED",
  @Column(name = "checked_at", nullable = false)
  var checkedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
