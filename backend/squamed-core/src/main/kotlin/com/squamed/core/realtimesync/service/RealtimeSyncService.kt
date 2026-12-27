package com.squamed.core.realtimesync.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.realtimesync.api.CreateReplayRequest
import com.squamed.core.realtimesync.api.DlqEntryDto
import com.squamed.core.realtimesync.api.DlqEntryRequest
import com.squamed.core.realtimesync.api.DlqStatusRequest
import com.squamed.core.realtimesync.api.ReplayDto
import com.squamed.core.realtimesync.api.ReplayEventDto
import com.squamed.core.realtimesync.api.ReplayEventRequest
import com.squamed.core.realtimesync.api.ReplayStatusRequest
import com.squamed.core.realtimesync.api.WsPresenceDto
import com.squamed.core.realtimesync.api.WsPresenceRequest
import com.squamed.core.realtimesync.api.WsPresenceStatusRequest
import com.squamed.core.realtimesync.api.WsSessionDto
import com.squamed.core.realtimesync.api.WsSessionRequest
import com.squamed.core.realtimesync.api.WsSessionStatusRequest
import com.squamed.core.realtimesync.api.WsSubscriptionDto
import com.squamed.core.realtimesync.api.WsSubscriptionRequest
import com.squamed.core.realtimesync.api.WsSubscriptionStatusRequest
import com.squamed.core.realtimesync.api.WsTokenDto
import com.squamed.core.realtimesync.api.WsTokenRequest
import com.squamed.core.realtimesync.api.WsTokenStatusRequest
import com.squamed.core.realtimesync.domain.RealtimeSyncDlqEntry
import com.squamed.core.realtimesync.domain.RealtimeSyncReplayEvent
import com.squamed.core.realtimesync.domain.RealtimeSyncReplayRequest
import com.squamed.core.realtimesync.domain.RealtimeSyncWsPresence
import com.squamed.core.realtimesync.domain.RealtimeSyncWsSession
import com.squamed.core.realtimesync.domain.RealtimeSyncWsSubscription
import com.squamed.core.realtimesync.domain.RealtimeSyncWsToken
import com.squamed.core.realtimesync.repository.RealtimeSyncDlqEntryRepository
import com.squamed.core.realtimesync.repository.RealtimeSyncReplayEventRepository
import com.squamed.core.realtimesync.repository.RealtimeSyncReplayRequestRepository
import com.squamed.core.realtimesync.repository.RealtimeSyncWsPresenceRepository
import com.squamed.core.realtimesync.repository.RealtimeSyncWsSessionRepository
import com.squamed.core.realtimesync.repository.RealtimeSyncWsSubscriptionRepository
import com.squamed.core.realtimesync.repository.RealtimeSyncWsTokenRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class RealtimeSyncService(
  private val wsTokenRepository: RealtimeSyncWsTokenRepository,
  private val wsSubscriptionRepository: RealtimeSyncWsSubscriptionRepository,
  private val wsSessionRepository: RealtimeSyncWsSessionRepository,
  private val wsPresenceRepository: RealtimeSyncWsPresenceRepository,
  private val replayRequestRepository: RealtimeSyncReplayRequestRepository,
  private val replayEventRepository: RealtimeSyncReplayEventRepository,
  private val dlqEntryRepository: RealtimeSyncDlqEntryRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val TOKEN_STATUSES = setOf("ACTIVE", "EXPIRED", "REVOKED")
    val SUBSCRIPTION_STATUSES = setOf("ACTIVE", "PAUSED")
    val SESSION_STATUSES = setOf("CONNECTED", "DISCONNECTED")
    val PRESENCE_STATUSES = setOf("ONLINE", "AWAY", "OFFLINE")
    val REPLAY_STATUSES = setOf("QUEUED", "RUNNING", "COMPLETED", "FAILED")
    val EVENT_STATUSES = setOf("DELIVERED", "FAILED")
    val DLQ_STATUSES = setOf("OPEN", "RETRIED", "RESOLVED")
  }

  // --- WS tokens -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun wsTokens(
    hospitalId: UUID,
    status: String?,
    userId: UUID?,
  ): List<WsTokenDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TOKEN_STATUSES) { "REALTIMESYNC_TOKEN_STATUS_INVALID" }
    return wsTokenRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { userId == null || it.userId == userId }
      .filter { st == null || it.status == st }
      .map { WsTokenDto.from(it) }
  }

  @Transactional
  fun createWsToken(
    hospitalId: UUID,
    req: WsTokenRequest,
  ): WsTokenDto {
    val tokenRef = req.tokenRef?.trim().orEmpty()
    require(tokenRef.isNotEmpty() && tokenRef.length <= 120) { "REALTIMESYNC_TOKEN_REF_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in TOKEN_STATUSES) { "REALTIMESYNC_TOKEN_STATUS_INVALID" }
    val saved =
      wsTokenRepository.save(
        RealtimeSyncWsToken(
          hospitalId = hospitalId,
          userId = req.userId,
          tokenRef = tokenRef,
          expiresAt = req.expiresAt ?: Instant.now().plusSeconds(900),
          status = status,
        ),
      )
    return WsTokenDto.from(saved)
  }

  @Transactional
  fun updateWsTokenStatus(
    id: UUID,
    hospitalId: UUID,
    req: WsTokenStatusRequest,
  ): WsTokenDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in TOKEN_STATUSES) { "REALTIMESYNC_TOKEN_STATUS_INVALID" }
    val token =
      wsTokenRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("REALTIMESYNC_TOKEN_NOT_FOUND")
    token.status = status
    return WsTokenDto.from(wsTokenRepository.save(token))
  }

  // --- Subscriptions -------------------------------------------------------
  @Transactional(readOnly = true)
  fun subscriptions(
    hospitalId: UUID,
    status: String?,
    topic: String?,
  ): List<WsSubscriptionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in SUBSCRIPTION_STATUSES) { "REALTIMESYNC_SUBSCRIPTION_STATUS_INVALID" }
    val tp = topic?.trim()?.ifEmpty { null }
    return wsSubscriptionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { tp == null || it.topic == tp }
      .map { WsSubscriptionDto.from(it) }
  }

  @Transactional
  fun createSubscription(
    hospitalId: UUID,
    req: WsSubscriptionRequest,
  ): WsSubscriptionDto {
    val topic = req.topic?.trim().orEmpty()
    require(topic.isNotEmpty() && topic.length <= 160) { "REALTIMESYNC_SUBSCRIPTION_TOPIC_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in SUBSCRIPTION_STATUSES) { "REALTIMESYNC_SUBSCRIPTION_STATUS_INVALID" }
    val saved =
      wsSubscriptionRepository.save(
        RealtimeSyncWsSubscription(
          hospitalId = hospitalId,
          userId = req.userId,
          topic = topic,
          filterJson = req.filterJson?.trim()?.ifEmpty { null },
          status = status,
        ),
      )
    return WsSubscriptionDto.from(saved)
  }

  @Transactional
  fun updateSubscriptionStatus(
    id: UUID,
    hospitalId: UUID,
    req: WsSubscriptionStatusRequest,
  ): WsSubscriptionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in SUBSCRIPTION_STATUSES) { "REALTIMESYNC_SUBSCRIPTION_STATUS_INVALID" }
    val subscription =
      wsSubscriptionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("REALTIMESYNC_SUBSCRIPTION_NOT_FOUND")
    subscription.status = status
    return WsSubscriptionDto.from(wsSubscriptionRepository.save(subscription))
  }

  // --- Sessions ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun sessions(
    hospitalId: UUID,
    status: String?,
  ): List<WsSessionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in SESSION_STATUSES) { "REALTIMESYNC_SESSION_STATUS_INVALID" }
    return wsSessionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { WsSessionDto.from(it) }
  }

  @Transactional
  fun createSession(
    hospitalId: UUID,
    req: WsSessionRequest,
  ): WsSessionDto {
    val connectionRef = req.connectionRef?.trim().orEmpty()
    require(connectionRef.isNotEmpty() && connectionRef.length <= 120) { "REALTIMESYNC_SESSION_CONNECTION_REF_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "CONNECTED"
    require(status in SESSION_STATUSES) { "REALTIMESYNC_SESSION_STATUS_INVALID" }
    val now = Instant.now()
    val saved =
      wsSessionRepository.save(
        RealtimeSyncWsSession(
          hospitalId = hospitalId,
          userId = req.userId,
          connectionRef = connectionRef,
          status = status,
          connectedAt = now,
          disconnectedAt = if (status == "DISCONNECTED") now else null,
        ),
      )
    return WsSessionDto.from(saved)
  }

  @Transactional
  fun updateSessionStatus(
    id: UUID,
    hospitalId: UUID,
    req: WsSessionStatusRequest,
  ): WsSessionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in SESSION_STATUSES) { "REALTIMESYNC_SESSION_STATUS_INVALID" }
    val session =
      wsSessionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("REALTIMESYNC_SESSION_NOT_FOUND")
    session.status = status
    if (status == "DISCONNECTED") {
      session.disconnectedAt = session.disconnectedAt ?: Instant.now()
    } else {
      session.disconnectedAt = null
      session.connectedAt = Instant.now()
    }
    return WsSessionDto.from(wsSessionRepository.save(session))
  }

  // --- Presence ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun presence(
    hospitalId: UUID,
    status: String?,
    userId: UUID?,
  ): List<WsPresenceDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PRESENCE_STATUSES) { "REALTIMESYNC_PRESENCE_STATUS_INVALID" }
    return wsPresenceRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { userId == null || it.userId == userId }
      .filter { st == null || it.status == st }
      .map { WsPresenceDto.from(it) }
  }

  @Transactional
  fun createPresence(
    hospitalId: UUID,
    req: WsPresenceRequest,
  ): WsPresenceDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ONLINE"
    require(status in PRESENCE_STATUSES) { "REALTIMESYNC_PRESENCE_STATUS_INVALID" }
    val saved =
      wsPresenceRepository.save(
        RealtimeSyncWsPresence(
          hospitalId = hospitalId,
          userId = req.userId,
          status = status,
          lastSeenAt = Instant.now(),
        ),
      )
    return WsPresenceDto.from(saved)
  }

  @Transactional
  fun updatePresenceStatus(
    id: UUID,
    hospitalId: UUID,
    req: WsPresenceStatusRequest,
  ): WsPresenceDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in PRESENCE_STATUSES) { "REALTIMESYNC_PRESENCE_STATUS_INVALID" }
    val presence =
      wsPresenceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("REALTIMESYNC_PRESENCE_NOT_FOUND")
    presence.status = status
    presence.lastSeenAt = Instant.now()
    return WsPresenceDto.from(wsPresenceRepository.save(presence))
  }

  // --- Replays -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun replays(
    hospitalId: UUID,
    status: String?,
    topic: String?,
  ): List<ReplayDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in REPLAY_STATUSES) { "REALTIMESYNC_REPLAY_STATUS_INVALID" }
    val tp = topic?.trim()?.ifEmpty { null }
    return replayRequestRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { tp == null || it.topic == tp }
      .map { ReplayDto.from(it) }
  }

  @Transactional
  fun createReplay(
    hospitalId: UUID,
    req: CreateReplayRequest,
  ): ReplayDto {
    val topic = req.topic?.trim().orEmpty()
    require(topic.isNotEmpty() && topic.length <= 160) { "REALTIMESYNC_REPLAY_TOPIC_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "QUEUED"
    require(status in REPLAY_STATUSES) { "REALTIMESYNC_REPLAY_STATUS_INVALID" }
    val now = Instant.now()
    val saved =
      replayRequestRepository.save(
        RealtimeSyncReplayRequest(
          hospitalId = hospitalId,
          userId = req.userId,
          topic = topic,
          fromCursor =
            req.fromCursor
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          status = status,
          requestedAt = now,
          completedAt = if (status == "COMPLETED") now else null,
        ),
      )
    if (status == "COMPLETED") publishReplayCompleted(saved)
    return ReplayDto.from(saved)
  }

  @Transactional
  fun updateReplayStatus(
    id: UUID,
    hospitalId: UUID,
    req: ReplayStatusRequest,
  ): ReplayDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in REPLAY_STATUSES) { "REALTIMESYNC_REPLAY_STATUS_INVALID" }
    val replay =
      replayRequestRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("REALTIMESYNC_REPLAY_NOT_FOUND")
    val wasCompleted = replay.status == "COMPLETED"
    replay.status = status
    replay.completedAt =
      when (status) {
        "COMPLETED" -> replay.completedAt ?: Instant.now()
        else -> null
      }
    val saved = replayRequestRepository.save(replay)
    if (status == "COMPLETED" && !wasCompleted) publishReplayCompleted(saved)
    return ReplayDto.from(saved)
  }

  private fun publishReplayCompleted(replay: RealtimeSyncReplayRequest) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "realtimesync.replay_completed",
        occurredAt = Instant.now(),
        source = "realtimesync",
        entityType = "replay_request",
        entityId = replay.id,
        hospitalId = replay.hospitalId,
        payload =
          mapOf(
            "replayId" to replay.id,
            "topic" to replay.topic,
            "fromCursor" to replay.fromCursor,
            "status" to replay.status,
            "location" to "REALTIME_SYNC",
          ),
      ),
    )
  }

  // --- Replay events -------------------------------------------------------
  @Transactional(readOnly = true)
  fun replayEvents(
    hospitalId: UUID,
    replayId: UUID?,
    status: String?,
  ): List<ReplayEventDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in EVENT_STATUSES) { "REALTIMESYNC_EVENT_STATUS_INVALID" }
    return replayEventRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { replayId == null || it.replayId == replayId }
      .filter { st == null || it.status == st }
      .map { ReplayEventDto.from(it) }
  }

  @Transactional
  fun createReplayEvent(
    hospitalId: UUID,
    req: ReplayEventRequest,
  ): ReplayEventDto {
    val eventType = req.eventType?.trim().orEmpty()
    require(eventType.isNotEmpty() && eventType.length <= 160) { "REALTIMESYNC_EVENT_TYPE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "DELIVERED"
    require(status in EVENT_STATUSES) { "REALTIMESYNC_EVENT_STATUS_INVALID" }
    req.replayId?.let { replayId ->
      replayRequestRepository.findByIdAndHospitalId(replayId, hospitalId)
        ?: throw IllegalArgumentException("REALTIMESYNC_REPLAY_NOT_FOUND")
    }
    val saved =
      replayEventRepository.save(
        RealtimeSyncReplayEvent(
          hospitalId = hospitalId,
          replayId = req.replayId,
          eventType = eventType,
          payload = req.payload?.trim()?.ifEmpty { null },
          status = status,
          deliveredAt = Instant.now(),
        ),
      )
    return ReplayEventDto.from(saved)
  }

  // --- DLQ -----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun dlq(
    hospitalId: UUID,
    status: String?,
    topic: String?,
  ): List<DlqEntryDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DLQ_STATUSES) { "REALTIMESYNC_DLQ_STATUS_INVALID" }
    val tp = topic?.trim()?.ifEmpty { null }
    return dlqEntryRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { tp == null || it.topic == tp }
      .map { DlqEntryDto.from(it) }
  }

  @Transactional
  fun createDlqEntry(
    hospitalId: UUID,
    req: DlqEntryRequest,
  ): DlqEntryDto {
    val topic = req.topic?.trim().orEmpty()
    require(topic.isNotEmpty() && topic.length <= 160) { "REALTIMESYNC_DLQ_TOPIC_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "OPEN"
    require(status in DLQ_STATUSES) { "REALTIMESYNC_DLQ_STATUS_INVALID" }
    val saved =
      dlqEntryRepository.save(
        RealtimeSyncDlqEntry(
          hospitalId = hospitalId,
          topic = topic,
          payload = req.payload?.trim()?.ifEmpty { null },
          error = req.error?.trim()?.ifEmpty { null },
          status = status,
        ),
      )
    if (status == "OPEN") publishDlqOpened(saved)
    return DlqEntryDto.from(saved)
  }

  @Transactional
  fun updateDlqStatus(
    id: UUID,
    hospitalId: UUID,
    req: DlqStatusRequest,
  ): DlqEntryDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in DLQ_STATUSES) { "REALTIMESYNC_DLQ_STATUS_INVALID" }
    val entry =
      dlqEntryRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("REALTIMESYNC_DLQ_NOT_FOUND")
    val wasOpen = entry.status == "OPEN"
    entry.status = status
    if (status == "RETRIED") entry.retriedAt = req.retriedAt ?: Instant.now()
    if (req.retriedAt != null && status != "RETRIED") entry.retriedAt = req.retriedAt
    val saved = dlqEntryRepository.save(entry)
    if (status == "OPEN" && !wasOpen) publishDlqOpened(saved)
    return DlqEntryDto.from(saved)
  }

  private fun publishDlqOpened(entry: RealtimeSyncDlqEntry) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "realtimesync.dlq_opened",
        occurredAt = Instant.now(),
        source = "realtimesync",
        entityType = "dlq_entry",
        entityId = entry.id,
        hospitalId = entry.hospitalId,
        payload =
          mapOf(
            "dlqEntryId" to entry.id,
            "topic" to entry.topic,
            "error" to entry.error,
            "status" to entry.status,
            "location" to "REALTIME_SYNC",
          ),
      ),
    )
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val tokens = wsTokenRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val subscriptions = wsSubscriptionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val sessions = wsSessionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val presence = wsPresenceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val replays = replayRequestRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val events = replayEventRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val dlq = dlqEntryRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activeTokens" to tokens.count { it.status == "ACTIVE" },
      "activeSubscriptions" to subscriptions.count { it.status == "ACTIVE" },
      "connectedSessions" to sessions.count { it.status == "CONNECTED" },
      "onlinePresence" to presence.count { it.status == "ONLINE" },
      "queuedReplays" to replays.count { it.status == "QUEUED" || it.status == "RUNNING" },
      "deliveredEvents" to events.count { it.status == "DELIVERED" },
      "openDlq" to dlq.count { it.status == "OPEN" },
    )
  }
}
