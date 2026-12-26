package com.squamed.core.realtimeops.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "live_board", schema = "realtimeops")
class RealtimeOpsLiveBoard(
  hospitalId: UUID,
  @Column(name = "board_code", nullable = false, length = 80)
  var boardCode: String,
  @Column(name = "board_name", nullable = false, length = 200)
  var boardName: String,
  @Column(name = "board_type", nullable = false, length = 20)
  var boardType: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "board_column", schema = "realtimeops")
class RealtimeOpsBoardColumn(
  hospitalId: UUID,
  @Column(name = "board_id")
  var boardId: UUID? = null,
  @Column(name = "column_key", nullable = false, length = 80)
  var columnKey: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "position", nullable = false)
  var position: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "board_item", schema = "realtimeops")
class RealtimeOpsBoardItem(
  hospitalId: UUID,
  @Column(name = "board_id")
  var boardId: UUID? = null,
  @Column(name = "column_key", nullable = false, length = 80)
  var columnKey: String,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "reference_ref", length = 120)
  var referenceRef: String? = null,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "subtitle", length = 300)
  var subtitle: String? = null,
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "MEDIUM",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "realtime_alert", schema = "realtimeops")
class RealtimeOpsAlert(
  hospitalId: UUID,
  @Column(name = "board_code", length = 80)
  var boardCode: String? = null,
  @Column(name = "alert_type", nullable = false, length = 80)
  var alertType: String,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String,
  @Column(name = "message", columnDefinition = "text")
  var message: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "acknowledged_by")
  var acknowledgedBy: UUID? = null,
  @Column(name = "acknowledged_at")
  var acknowledgedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "alert_escalation", schema = "realtimeops")
class RealtimeOpsAlertEscalation(
  hospitalId: UUID,
  @Column(name = "alert_id")
  var alertId: UUID? = null,
  @Column(name = "escalate_to_role", length = 80)
  var escalateToRole: String? = null,
  @Column(name = "escalate_to_user")
  var escalateToUser: UUID? = null,
  @Column(name = "level", nullable = false)
  var level: Int = 1,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "escalated_at", nullable = false)
  var escalatedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "presence_session", schema = "realtimeops")
class RealtimeOpsPresenceSession(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "module_code", length = 80)
  var moduleCode: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ONLINE",
  @Column(name = "last_seen_at", nullable = false)
  var lastSeenAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "subscription", schema = "realtimeops")
class RealtimeOpsSubscription(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "topic", nullable = false, length = 160)
  var topic: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "realtime_event_log", schema = "realtimeops")
class RealtimeOpsEventLog(
  hospitalId: UUID,
  @Column(name = "topic", nullable = false, length = 160)
  var topic: String,
  @Column(name = "payload", columnDefinition = "text")
  var payload: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PUBLISHED",
  @Column(name = "published_at", nullable = false)
  var publishedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
