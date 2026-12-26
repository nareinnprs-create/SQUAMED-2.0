package com.squamed.core.livepush.api

import com.squamed.core.livepush.domain.LivePushAlertRule
import com.squamed.core.livepush.domain.LivePushCursor
import com.squamed.core.livepush.domain.LivePushDelivery
import com.squamed.core.livepush.domain.LivePushReconnectSession
import com.squamed.core.livepush.domain.LivePushSubscription
import com.squamed.core.livepush.domain.LivePushTopic
import java.time.Instant
import java.util.UUID

data class LivePushTopicDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val topicCode: String,
  val name: String,
  val description: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: LivePushTopic) =
      LivePushTopicDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        topicCode = entity.topicCode,
        name = entity.name,
        description = entity.description,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class LivePushTopicRequest(
  val topicCode: String? = null,
  val name: String? = null,
  val description: String? = null,
  val status: String? = null,
)

data class LivePushTopicStatusRequest(
  val status: String? = null,
)

data class LivePushSubscriptionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val topicCode: String,
  val filterJson: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: LivePushSubscription) =
      LivePushSubscriptionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        topicCode = entity.topicCode,
        filterJson = entity.filterJson,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class LivePushSubscriptionRequest(
  val userId: UUID? = null,
  val topicCode: String? = null,
  val filterJson: String? = null,
  val status: String? = null,
)

data class LivePushSubscriptionStatusRequest(
  val status: String? = null,
)

data class LivePushDeliveryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val topicCode: String,
  val eventId: String?,
  val payload: String?,
  val status: String,
  val deliveredAt: Instant?,
  val acknowledgedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: LivePushDelivery) =
      LivePushDeliveryDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        topicCode = entity.topicCode,
        eventId = entity.eventId,
        payload = entity.payload,
        status = entity.status,
        deliveredAt = entity.deliveredAt,
        acknowledgedAt = entity.acknowledgedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class LivePushDeliveryRequest(
  val topicCode: String? = null,
  val eventId: String? = null,
  val payload: String? = null,
  val status: String? = null,
)

data class LivePushDeliveryStatusRequest(
  val status: String? = null,
  val deliveredAt: Instant? = null,
  val acknowledgedAt: Instant? = null,
)

data class LivePushCursorDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val topicCode: String,
  val cursorRef: String?,
  val lastEventAt: Instant?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: LivePushCursor) =
      LivePushCursorDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        topicCode = entity.topicCode,
        cursorRef = entity.cursorRef,
        lastEventAt = entity.lastEventAt,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class LivePushCursorRequest(
  val userId: UUID? = null,
  val topicCode: String? = null,
  val cursorRef: String? = null,
  val lastEventAt: Instant? = null,
  val status: String? = null,
)

data class LivePushCursorStatusRequest(
  val status: String? = null,
  val cursorRef: String? = null,
  val lastEventAt: Instant? = null,
)

data class LivePushReconnectSessionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val connectionRef: String?,
  val status: String,
  val connectedAt: Instant?,
  val disconnectedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: LivePushReconnectSession) =
      LivePushReconnectSessionDto(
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

data class LivePushReconnectSessionRequest(
  val userId: UUID? = null,
  val connectionRef: String? = null,
  val connectedAt: Instant? = null,
  val status: String? = null,
)

data class LivePushReconnectStatusRequest(
  val status: String? = null,
)

data class LivePushAlertRuleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ruleCode: String,
  val topicCode: String,
  val conditionSummary: String?,
  val severity: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: LivePushAlertRule) =
      LivePushAlertRuleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        ruleCode = entity.ruleCode,
        topicCode = entity.topicCode,
        conditionSummary = entity.conditionSummary,
        severity = entity.severity,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class LivePushAlertRuleRequest(
  val ruleCode: String? = null,
  val topicCode: String? = null,
  val conditionSummary: String? = null,
  val severity: String? = null,
  val status: String? = null,
)

data class LivePushAlertRuleStatusRequest(
  val status: String? = null,
  val severity: String? = null,
  val conditionSummary: String? = null,
)
