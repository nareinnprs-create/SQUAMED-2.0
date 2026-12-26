package com.squamed.core.livepush.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "push_topic", schema = "livepush")
class LivePushTopic(
  hospitalId: UUID,
  @Column(name = "topic_code", nullable = false, length = 80)
  var topicCode: String,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "description", columnDefinition = "text")
  var description: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "push_subscription", schema = "livepush")
class LivePushSubscription(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "topic_code", nullable = false, length = 80)
  var topicCode: String,
  @Column(name = "filter_json", columnDefinition = "text")
  var filterJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "push_delivery", schema = "livepush")
class LivePushDelivery(
  hospitalId: UUID,
  @Column(name = "topic_code", nullable = false, length = 80)
  var topicCode: String,
  @Column(name = "event_id", length = 120)
  var eventId: String? = null,
  @Column(name = "payload", columnDefinition = "text")
  var payload: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "delivered_at")
  var deliveredAt: Instant? = null,
  @Column(name = "acknowledged_at")
  var acknowledgedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "push_cursor", schema = "livepush")
class LivePushCursor(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "topic_code", nullable = false, length = 80)
  var topicCode: String,
  @Column(name = "cursor_ref", length = 160)
  var cursorRef: String? = null,
  @Column(name = "last_event_at")
  var lastEventAt: Instant? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "reconnect_session", schema = "livepush")
class LivePushReconnectSession(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "connection_ref", length = 160)
  var connectionRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "CONNECTED",
  @Column(name = "connected_at", nullable = false)
  var connectedAt: Instant = Instant.now(),
  @Column(name = "disconnected_at")
  var disconnectedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "push_alert_rule", schema = "livepush")
class LivePushAlertRule(
  hospitalId: UUID,
  @Column(name = "rule_code", nullable = false, length = 80)
  var ruleCode: String,
  @Column(name = "topic_code", nullable = false, length = 80)
  var topicCode: String,
  @Column(name = "condition_summary", columnDefinition = "text")
  var conditionSummary: String? = null,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String = "MEDIUM",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)
