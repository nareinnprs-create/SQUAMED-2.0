package com.squamed.core.realtimeops.repository

import com.squamed.core.realtimeops.domain.RealtimeOpsAlert
import com.squamed.core.realtimeops.domain.RealtimeOpsAlertEscalation
import com.squamed.core.realtimeops.domain.RealtimeOpsBoardColumn
import com.squamed.core.realtimeops.domain.RealtimeOpsBoardItem
import com.squamed.core.realtimeops.domain.RealtimeOpsEventLog
import com.squamed.core.realtimeops.domain.RealtimeOpsLiveBoard
import com.squamed.core.realtimeops.domain.RealtimeOpsPresenceSession
import com.squamed.core.realtimeops.domain.RealtimeOpsSubscription
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface RealtimeOpsLiveBoardRepository : JpaRepository<RealtimeOpsLiveBoard, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RealtimeOpsLiveBoard>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RealtimeOpsLiveBoard?
}

interface RealtimeOpsBoardColumnRepository : JpaRepository<RealtimeOpsBoardColumn, UUID> {
  fun findByHospitalIdOrderByPositionAsc(hospitalId: UUID): List<RealtimeOpsBoardColumn>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RealtimeOpsBoardColumn?
}

interface RealtimeOpsBoardItemRepository : JpaRepository<RealtimeOpsBoardItem, UUID> {
  fun findByHospitalIdOrderByUpdatedAtDesc(hospitalId: UUID): List<RealtimeOpsBoardItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RealtimeOpsBoardItem?
}

interface RealtimeOpsAlertRepository : JpaRepository<RealtimeOpsAlert, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RealtimeOpsAlert>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RealtimeOpsAlert?
}

interface RealtimeOpsAlertEscalationRepository : JpaRepository<RealtimeOpsAlertEscalation, UUID> {
  fun findByHospitalIdOrderByEscalatedAtDesc(hospitalId: UUID): List<RealtimeOpsAlertEscalation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RealtimeOpsAlertEscalation?
}

interface RealtimeOpsPresenceSessionRepository : JpaRepository<RealtimeOpsPresenceSession, UUID> {
  fun findByHospitalIdOrderByLastSeenAtDesc(hospitalId: UUID): List<RealtimeOpsPresenceSession>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RealtimeOpsPresenceSession?
}

interface RealtimeOpsSubscriptionRepository : JpaRepository<RealtimeOpsSubscription, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RealtimeOpsSubscription>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RealtimeOpsSubscription?
}

interface RealtimeOpsEventLogRepository : JpaRepository<RealtimeOpsEventLog, UUID> {
  fun findByHospitalIdOrderByPublishedAtDesc(hospitalId: UUID): List<RealtimeOpsEventLog>
}
