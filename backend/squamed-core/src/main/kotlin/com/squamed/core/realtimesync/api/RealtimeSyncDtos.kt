package com.squamed.core.realtimesync.api

import com.squamed.core.realtimesync.domain.RealtimeSyncDlqEntry
import com.squamed.core.realtimesync.domain.RealtimeSyncReplayEvent
import com.squamed.core.realtimesync.domain.RealtimeSyncReplayRequest
import com.squamed.core.realtimesync.domain.RealtimeSyncWsPresence
import com.squamed.core.realtimesync.domain.RealtimeSyncWsSession
import com.squamed.core.realtimesync.domain.RealtimeSyncWsSubscription
import com.squamed.core.realtimesync.domain.RealtimeSyncWsToken
import java.time.Instant
import java.util.UUID

data class WsTokenDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val tokenRef: String,
  val expiresAt: Instant,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RealtimeSyncWsToken) =
      WsTokenDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        tokenRef = entity.tokenRef,
        expiresAt = entity.expiresAt,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class WsTokenRequest(
  val userId: UUID? = null,
  val tokenRef: String? = null,
  val expiresAt: Instant? = null,
  val status: String? = null,
)

data class WsTokenStatusRequest(
  val status: String? = null,
)

data class WsSubscriptionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val topic: String,
  val filterJson: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RealtimeSyncWsSubscription) =
      WsSubscriptionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        topic = entity.topic,
        filterJson = entity.filterJson,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class WsSubscriptionRequest(
  val userId: UUID? = null,
  val topic: String? = null,
  val filterJson: String? = null,
  val status: String? = null,
)

data class WsSubscriptionStatusRequest(
  val status: String? = null,
)

data class WsSessionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val connectionRef: String,
  val status: String,
  val connectedAt: Instant?,
  val disconnectedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RealtimeSyncWsSession) =
      WsSessionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        connectionRef = entity.connectionRef,
        status = entity.status,
        connectedAt = entity.connectedAt,
        disconnectedAt = entity.disconnectedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class WsSessionRequest(
  val userId: UUID? = null,
  val connectionRef: String? = null,
  val status: String? = null,
)

data class WsSessionStatusRequest(
  val status: String? = null,
)

data class WsPresenceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val status: String,
  val lastSeenAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RealtimeSyncWsPresence) =
      WsPresenceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        status = entity.status,
        lastSeenAt = entity.lastSeenAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class WsPresenceRequest(
  val userId: UUID? = null,
  val status: String? = null,
)

data class WsPresenceStatusRequest(
  val status: String? = null,
)

data class ReplayDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val topic: String,
  val fromCursor: String?,
  val status: String,
  val requestedAt: Instant?,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RealtimeSyncReplayRequest) =
      ReplayDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        topic = entity.topic,
        fromCursor = entity.fromCursor,
        status = entity.status,
        requestedAt = entity.requestedAt,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class CreateReplayRequest(
  val userId: UUID? = null,
  val topic: String? = null,
  val fromCursor: String? = null,
  val status: String? = null,
)

data class ReplayStatusRequest(
  val status: String? = null,
)

data class ReplayEventDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val replayId: UUID?,
  val eventType: String,
  val payload: String?,
  val status: String,
  val deliveredAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RealtimeSyncReplayEvent) =
      ReplayEventDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        replayId = entity.replayId,
        eventType = entity.eventType,
        payload = entity.payload,
        status = entity.status,
        deliveredAt = entity.deliveredAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ReplayEventRequest(
  val replayId: UUID? = null,
  val eventType: String? = null,
  val payload: String? = null,
  val status: String? = null,
)

data class DlqEntryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val topic: String,
  val payload: String?,
  val error: String?,
  val status: String,
  val retriedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RealtimeSyncDlqEntry) =
      DlqEntryDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        topic = entity.topic,
        payload = entity.payload,
        error = entity.error,
        status = entity.status,
        retriedAt = entity.retriedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DlqEntryRequest(
  val topic: String? = null,
  val payload: String? = null,
  val error: String? = null,
  val status: String? = null,
)

data class DlqStatusRequest(
  val status: String? = null,
  val retriedAt: Instant? = null,
)
