package com.squamed.core.offlineengine.repository

import com.squamed.core.offlineengine.domain.OfflineEngineHealthCheck
import com.squamed.core.offlineengine.domain.OfflineEnginePack
import com.squamed.core.offlineengine.domain.OfflineEnginePackItem
import com.squamed.core.offlineengine.domain.OfflineEnginePaperFallback
import com.squamed.core.offlineengine.domain.OfflineEngineSyncConflict
import com.squamed.core.offlineengine.domain.OfflineEngineSyncQueueItem
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface OfflineEnginePackRepository : JpaRepository<OfflineEnginePack, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OfflineEnginePack>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OfflineEnginePack?

  fun existsByHospitalIdAndPackCode(
    hospitalId: UUID,
    packCode: String,
  ): Boolean
}

interface OfflineEnginePackItemRepository : JpaRepository<OfflineEnginePackItem, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OfflineEnginePackItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OfflineEnginePackItem?
}

interface OfflineEngineSyncQueueRepository : JpaRepository<OfflineEngineSyncQueueItem, UUID> {
  fun findByHospitalIdOrderByQueuedAtDesc(hospitalId: UUID): List<OfflineEngineSyncQueueItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OfflineEngineSyncQueueItem?
}

interface OfflineEngineSyncConflictRepository : JpaRepository<OfflineEngineSyncConflict, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OfflineEngineSyncConflict>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OfflineEngineSyncConflict?
}

interface OfflineEnginePaperFallbackRepository : JpaRepository<OfflineEnginePaperFallback, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<OfflineEnginePaperFallback>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OfflineEnginePaperFallback?
}

interface OfflineEngineHealthCheckRepository : JpaRepository<OfflineEngineHealthCheck, UUID> {
  fun findByHospitalIdOrderByCheckedAtDesc(hospitalId: UUID): List<OfflineEngineHealthCheck>
}
