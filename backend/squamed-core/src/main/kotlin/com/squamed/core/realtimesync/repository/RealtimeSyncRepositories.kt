package com.squamed.core.realtimesync.repository

import com.squamed.core.realtimesync.domain.RealtimeSyncDlqEntry
import com.squamed.core.realtimesync.domain.RealtimeSyncReplayEvent
import com.squamed.core.realtimesync.domain.RealtimeSyncReplayRequest
import com.squamed.core.realtimesync.domain.RealtimeSyncWsPresence
import com.squamed.core.realtimesync.domain.RealtimeSyncWsSession
import com.squamed.core.realtimesync.domain.RealtimeSyncWsSubscription
import com.squamed.core.realtimesync.domain.RealtimeSyncWsToken
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface RealtimeSyncWsTokenRepository : JpaRepository<RealtimeSyncWsToken, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RealtimeSyncWsToken>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RealtimeSyncWsToken?
}

interface RealtimeSyncWsSubscriptionRepository : JpaRepository<RealtimeSyncWsSubscription, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RealtimeSyncWsSubscription>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RealtimeSyncWsSubscription?
}

interface RealtimeSyncWsSessionRepository : JpaRepository<RealtimeSyncWsSession, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RealtimeSyncWsSession>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RealtimeSyncWsSession?
}

interface RealtimeSyncWsPresenceRepository : JpaRepository<RealtimeSyncWsPresence, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RealtimeSyncWsPresence>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RealtimeSyncWsPresence?
}

interface RealtimeSyncReplayRequestRepository : JpaRepository<RealtimeSyncReplayRequest, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RealtimeSyncReplayRequest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RealtimeSyncReplayRequest?
}

interface RealtimeSyncReplayEventRepository : JpaRepository<RealtimeSyncReplayEvent, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RealtimeSyncReplayEvent>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RealtimeSyncReplayEvent?
}

interface RealtimeSyncDlqEntryRepository : JpaRepository<RealtimeSyncDlqEntry, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RealtimeSyncDlqEntry>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RealtimeSyncDlqEntry?
}
