package com.squamed.core.realtimesync.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "ws_token", schema = "realtimesync")
class RealtimeSyncWsToken(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "token_ref", nullable = false, length = 120)
  var tokenRef: String,
  @Column(name = "expires_at", nullable = false)
  var expiresAt: Instant,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ws_subscription", schema = "realtimesync")
class RealtimeSyncWsSubscription(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "topic", nullable = false, length = 160)
  var topic: String,
  @Column(name = "filter_json", columnDefinition = "text")
  var filterJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ws_session", schema = "realtimesync")
class RealtimeSyncWsSession(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "connection_ref", nullable = false, length = 120)
  var connectionRef: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "CONNECTED",
  @Column(name = "connected_at", nullable = false)
  var connectedAt: Instant = Instant.now(),
  @Column(name = "disconnected_at")
  var disconnectedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ws_presence", schema = "realtimesync")
class RealtimeSyncWsPresence(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ONLINE",
  @Column(name = "last_seen_at", nullable = false)
  var lastSeenAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "replay_request", schema = "realtimesync")
class RealtimeSyncReplayRequest(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "topic", nullable = false, length = 160)
  var topic: String,
  @Column(name = "from_cursor", length = 200)
  var fromCursor: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "requested_at", nullable = false)
  var requestedAt: Instant = Instant.now(),
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "replay_event", schema = "realtimesync")
class RealtimeSyncReplayEvent(
  hospitalId: UUID,
  @Column(name = "replay_id")
  var replayId: UUID? = null,
  @Column(name = "event_type", nullable = false, length = 160)
  var eventType: String,
  @Column(name = "payload", columnDefinition = "text")
  var payload: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DELIVERED",
  @Column(name = "delivered_at", nullable = false)
  var deliveredAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "dlq_entry", schema = "realtimesync")
class RealtimeSyncDlqEntry(
  hospitalId: UUID,
  @Column(name = "topic", nullable = false, length = 160)
  var topic: String,
  @Column(name = "payload", columnDefinition = "text")
  var payload: String? = null,
  @Column(name = "error", columnDefinition = "text")
  var error: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "retried_at")
  var retriedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
