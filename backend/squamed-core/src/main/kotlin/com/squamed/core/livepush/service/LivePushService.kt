package com.squamed.core.livepush.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.livepush.api.LivePushAlertRuleDto
import com.squamed.core.livepush.api.LivePushAlertRuleRequest
import com.squamed.core.livepush.api.LivePushAlertRuleStatusRequest
import com.squamed.core.livepush.api.LivePushCursorDto
import com.squamed.core.livepush.api.LivePushCursorRequest
import com.squamed.core.livepush.api.LivePushCursorStatusRequest
import com.squamed.core.livepush.api.LivePushDeliveryDto
import com.squamed.core.livepush.api.LivePushDeliveryRequest
import com.squamed.core.livepush.api.LivePushDeliveryStatusRequest
import com.squamed.core.livepush.api.LivePushReconnectSessionDto
import com.squamed.core.livepush.api.LivePushReconnectSessionRequest
import com.squamed.core.livepush.api.LivePushReconnectStatusRequest
import com.squamed.core.livepush.api.LivePushSubscriptionDto
import com.squamed.core.livepush.api.LivePushSubscriptionRequest
import com.squamed.core.livepush.api.LivePushSubscriptionStatusRequest
import com.squamed.core.livepush.api.LivePushTopicDto
import com.squamed.core.livepush.api.LivePushTopicRequest
import com.squamed.core.livepush.api.LivePushTopicStatusRequest
import com.squamed.core.livepush.domain.LivePushAlertRule
import com.squamed.core.livepush.domain.LivePushCursor
import com.squamed.core.livepush.domain.LivePushDelivery
import com.squamed.core.livepush.domain.LivePushReconnectSession
import com.squamed.core.livepush.domain.LivePushSubscription
import com.squamed.core.livepush.domain.LivePushTopic
import com.squamed.core.livepush.repository.LivePushAlertRuleRepository
import com.squamed.core.livepush.repository.LivePushCursorRepository
import com.squamed.core.livepush.repository.LivePushDeliveryRepository
import com.squamed.core.livepush.repository.LivePushReconnectSessionRepository
import com.squamed.core.livepush.repository.LivePushSubscriptionRepository
import com.squamed.core.livepush.repository.LivePushTopicRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class LivePushService(
  private val topicRepository: LivePushTopicRepository,
  private val subscriptionRepository: LivePushSubscriptionRepository,
  private val deliveryRepository: LivePushDeliveryRepository,
  private val cursorRepository: LivePushCursorRepository,
  private val reconnectSessionRepository: LivePushReconnectSessionRepository,
  private val alertRuleRepository: LivePushAlertRuleRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val TOPIC_STATUSES = setOf("ACTIVE", "INACTIVE")
    val SUBSCRIPTION_STATUSES = setOf("ACTIVE", "PAUSED")
    val DELIVERY_STATUSES = setOf("QUEUED", "DELIVERED", "ACKNOWLEDGED", "FAILED")
    val CURSOR_STATUSES = setOf("ACTIVE", "EXPIRED")
    val RECONNECT_STATUSES = setOf("CONNECTED", "DISCONNECTED", "RECONNECTED")
    val ALERT_RULE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val ALERT_SEVERITIES = setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")
  }

  // --- Topics --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun topics(
    hospitalId: UUID,
    status: String?,
  ): List<LivePushTopicDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TOPIC_STATUSES) { "LIVEPUSH_TOPIC_STATUS_INVALID" }
    return topicRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { LivePushTopicDto.from(it) }
  }

  @Transactional
  fun createTopic(
    hospitalId: UUID,
    req: LivePushTopicRequest,
  ): LivePushTopicDto {
    val code = req.topicCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "LIVEPUSH_TOPIC_CODE_INVALID" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "LIVEPUSH_TOPIC_NAME_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in TOPIC_STATUSES) { "LIVEPUSH_TOPIC_STATUS_INVALID" }
    val saved =
      topicRepository.save(
        LivePushTopic(
          hospitalId = hospitalId,
          topicCode = code,
          name = name,
          description =
            req.description
              ?.trim()
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return LivePushTopicDto.from(saved)
  }

  @Transactional
  fun updateTopicStatus(
    id: UUID,
    hospitalId: UUID,
    req: LivePushTopicStatusRequest,
  ): LivePushTopicDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in TOPIC_STATUSES) { "LIVEPUSH_TOPIC_STATUS_INVALID" }
    val topic =
      topicRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("LIVEPUSH_TOPIC_NOT_FOUND")
    topic.status = status
    return LivePushTopicDto.from(topicRepository.save(topic))
  }

  // --- Subscriptions -------------------------------------------------------
  @Transactional(readOnly = true)
  fun subscriptions(
    hospitalId: UUID,
    status: String?,
    topicCode: String?,
  ): List<LivePushSubscriptionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in SUBSCRIPTION_STATUSES) { "LIVEPUSH_SUBSCRIPTION_STATUS_INVALID" }
    val topic = topicCode?.trim()?.ifEmpty { null }
    return subscriptionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { topic == null || it.topicCode == topic }
      .map { LivePushSubscriptionDto.from(it) }
  }

  @Transactional
  fun createSubscription(
    hospitalId: UUID,
    req: LivePushSubscriptionRequest,
  ): LivePushSubscriptionDto {
    val topicCode = req.topicCode?.trim().orEmpty()
    require(topicCode.isNotEmpty() && topicCode.length <= 80) { "LIVEPUSH_SUBSCRIPTION_TOPIC_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in SUBSCRIPTION_STATUSES) { "LIVEPUSH_SUBSCRIPTION_STATUS_INVALID" }
    val saved =
      subscriptionRepository.save(
        LivePushSubscription(
          hospitalId = hospitalId,
          userId = req.userId,
          topicCode = topicCode,
          filterJson =
            req.filterJson
              ?.trim()
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return LivePushSubscriptionDto.from(saved)
  }

  @Transactional
  fun updateSubscriptionStatus(
    id: UUID,
    hospitalId: UUID,
    req: LivePushSubscriptionStatusRequest,
  ): LivePushSubscriptionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in SUBSCRIPTION_STATUSES) { "LIVEPUSH_SUBSCRIPTION_STATUS_INVALID" }
    val subscription =
      subscriptionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("LIVEPUSH_SUBSCRIPTION_NOT_FOUND")
    subscription.status = status
    return LivePushSubscriptionDto.from(subscriptionRepository.save(subscription))
  }

  // --- Deliveries ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun deliveries(
    hospitalId: UUID,
    status: String?,
    topicCode: String?,
  ): List<LivePushDeliveryDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DELIVERY_STATUSES) { "LIVEPUSH_DELIVERY_STATUS_INVALID" }
    val topic = topicCode?.trim()?.ifEmpty { null }
    return deliveryRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { topic == null || it.topicCode == topic }
      .map { LivePushDeliveryDto.from(it) }
  }

  @Transactional
  fun createDelivery(
    hospitalId: UUID,
    req: LivePushDeliveryRequest,
  ): LivePushDeliveryDto {
    val topicCode = req.topicCode?.trim().orEmpty()
    require(topicCode.isNotEmpty() && topicCode.length <= 80) { "LIVEPUSH_DELIVERY_TOPIC_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "QUEUED"
    require(status in DELIVERY_STATUSES) { "LIVEPUSH_DELIVERY_STATUS_INVALID" }
    val now = Instant.now()
    val saved =
      deliveryRepository.save(
        LivePushDelivery(
          hospitalId = hospitalId,
          topicCode = topicCode,
          eventId =
            req.eventId
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          payload =
            req.payload
              ?.trim()
              ?.ifEmpty { null },
          status = status,
          deliveredAt = if (status == "DELIVERED" || status == "ACKNOWLEDGED") now else null,
          acknowledgedAt = if (status == "ACKNOWLEDGED") now else null,
        ),
      )
    if (status == "ACKNOWLEDGED") publishDeliveryAcknowledged(saved)
    return LivePushDeliveryDto.from(saved)
  }

  @Transactional
  fun updateDeliveryStatus(
    id: UUID,
    hospitalId: UUID,
    req: LivePushDeliveryStatusRequest,
  ): LivePushDeliveryDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in DELIVERY_STATUSES) { "LIVEPUSH_DELIVERY_STATUS_INVALID" }
    val delivery =
      deliveryRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("LIVEPUSH_DELIVERY_NOT_FOUND")
    val wasAcknowledged = delivery.status == "ACKNOWLEDGED"
    val now = Instant.now()
    delivery.status = status
    if (status == "DELIVERED") {
      delivery.deliveredAt = req.deliveredAt ?: delivery.deliveredAt ?: now
    }
    if (status == "ACKNOWLEDGED") {
      delivery.deliveredAt = req.deliveredAt ?: delivery.deliveredAt ?: now
      delivery.acknowledgedAt = req.acknowledgedAt ?: delivery.acknowledgedAt ?: now
    }
    if (req.deliveredAt != null && status != "DELIVERED" && status != "ACKNOWLEDGED") delivery.deliveredAt = req.deliveredAt
    if (req.acknowledgedAt != null && status != "ACKNOWLEDGED") delivery.acknowledgedAt = req.acknowledgedAt
    val saved = deliveryRepository.save(delivery)
    if (status == "ACKNOWLEDGED" && !wasAcknowledged) publishDeliveryAcknowledged(saved)
    return LivePushDeliveryDto.from(saved)
  }

  private fun publishDeliveryAcknowledged(delivery: LivePushDelivery) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "livepush.delivery_acknowledged",
        occurredAt = Instant.now(),
        source = "livepush",
        entityType = "push_delivery",
        entityId = delivery.id,
        hospitalId = delivery.hospitalId,
        payload =
          mapOf(
            "deliveryId" to delivery.id,
            "topicCode" to delivery.topicCode,
            "eventId" to delivery.eventId,
            "status" to delivery.status,
            "location" to "LIVE_PUSH",
          ),
      ),
    )
  }

  // --- Cursors -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun cursors(
    hospitalId: UUID,
    status: String?,
    topicCode: String?,
  ): List<LivePushCursorDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in CURSOR_STATUSES) { "LIVEPUSH_CURSOR_STATUS_INVALID" }
    val topic = topicCode?.trim()?.ifEmpty { null }
    return cursorRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { topic == null || it.topicCode == topic }
      .map { LivePushCursorDto.from(it) }
  }

  @Transactional
  fun createCursor(
    hospitalId: UUID,
    req: LivePushCursorRequest,
  ): LivePushCursorDto {
    val topicCode = req.topicCode?.trim().orEmpty()
    require(topicCode.isNotEmpty() && topicCode.length <= 80) { "LIVEPUSH_CURSOR_TOPIC_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in CURSOR_STATUSES) { "LIVEPUSH_CURSOR_STATUS_INVALID" }
    val saved =
      cursorRepository.save(
        LivePushCursor(
          hospitalId = hospitalId,
          userId = req.userId,
          topicCode = topicCode,
          cursorRef =
            req.cursorRef
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          lastEventAt = req.lastEventAt,
          status = status,
        ),
      )
    return LivePushCursorDto.from(saved)
  }

  @Transactional
  fun updateCursorStatus(
    id: UUID,
    hospitalId: UUID,
    req: LivePushCursorStatusRequest,
  ): LivePushCursorDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in CURSOR_STATUSES) { "LIVEPUSH_CURSOR_STATUS_INVALID" }
    val cursor =
      cursorRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("LIVEPUSH_CURSOR_NOT_FOUND")
    cursor.status = status
    req.cursorRef?.let { cursor.cursorRef = it.trim().take(160).ifEmpty { null } }
    req.lastEventAt?.let { cursor.lastEventAt = it }
    return LivePushCursorDto.from(cursorRepository.save(cursor))
  }

  // --- Reconnect sessions --------------------------------------------------
  @Transactional(readOnly = true)
  fun reconnectSessions(
    hospitalId: UUID,
    status: String?,
  ): List<LivePushReconnectSessionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RECONNECT_STATUSES) { "LIVEPUSH_RECONNECT_STATUS_INVALID" }
    return reconnectSessionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { LivePushReconnectSessionDto.from(it) }
  }

  @Transactional
  fun createReconnectSession(
    hospitalId: UUID,
    req: LivePushReconnectSessionRequest,
  ): LivePushReconnectSessionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "CONNECTED"
    require(status in RECONNECT_STATUSES) { "LIVEPUSH_RECONNECT_STATUS_INVALID" }
    val now = Instant.now()
    val saved =
      reconnectSessionRepository.save(
        LivePushReconnectSession(
          hospitalId = hospitalId,
          userId = req.userId,
          connectionRef =
            req.connectionRef
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          status = status,
          connectedAt = req.connectedAt ?: now,
          disconnectedAt = if (status == "DISCONNECTED") now else null,
        ),
      )
    if (status == "RECONNECTED") publishReconnected(saved)
    return LivePushReconnectSessionDto.from(saved)
  }

  @Transactional
  fun updateReconnectStatus(
    id: UUID,
    hospitalId: UUID,
    req: LivePushReconnectStatusRequest,
  ): LivePushReconnectSessionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RECONNECT_STATUSES) { "LIVEPUSH_RECONNECT_STATUS_INVALID" }
    val session =
      reconnectSessionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("LIVEPUSH_RECONNECT_NOT_FOUND")
    val wasReconnected = session.status == "RECONNECTED"
    val now = Instant.now()
    session.status = status
    when (status) {
      "CONNECTED" -> {
        session.disconnectedAt = null
      }

      "DISCONNECTED" -> {
        session.disconnectedAt = now
      }

      "RECONNECTED" -> {
        session.disconnectedAt = null
        session.connectedAt = now
      }
    }
    val saved = reconnectSessionRepository.save(session)
    if (status == "RECONNECTED" && !wasReconnected) publishReconnected(saved)
    return LivePushReconnectSessionDto.from(saved)
  }

  private fun publishReconnected(session: LivePushReconnectSession) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "livepush.reconnected",
        occurredAt = Instant.now(),
        source = "livepush",
        entityType = "reconnect_session",
        entityId = session.id,
        hospitalId = session.hospitalId,
        payload =
          mapOf(
            "sessionId" to session.id,
            "userId" to session.userId,
            "connectionRef" to session.connectionRef,
            "status" to session.status,
            "location" to "LIVE_PUSH",
          ),
      ),
    )
  }

  // --- Alert rules ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun alertRules(
    hospitalId: UUID,
    status: String?,
    topicCode: String?,
  ): List<LivePushAlertRuleDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ALERT_RULE_STATUSES) { "LIVEPUSH_ALERT_RULE_STATUS_INVALID" }
    val topic = topicCode?.trim()?.ifEmpty { null }
    return alertRuleRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { topic == null || it.topicCode == topic }
      .map { LivePushAlertRuleDto.from(it) }
  }

  @Transactional
  fun createAlertRule(
    hospitalId: UUID,
    req: LivePushAlertRuleRequest,
  ): LivePushAlertRuleDto {
    val ruleCode = req.ruleCode?.trim().orEmpty()
    require(ruleCode.isNotEmpty() && ruleCode.length <= 80) { "LIVEPUSH_ALERT_RULE_CODE_INVALID" }
    val topicCode = req.topicCode?.trim().orEmpty()
    require(topicCode.isNotEmpty() && topicCode.length <= 80) { "LIVEPUSH_ALERT_RULE_TOPIC_INVALID" }
    val severity =
      req.severity
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "MEDIUM"
    require(severity in ALERT_SEVERITIES) { "LIVEPUSH_ALERT_SEVERITY_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in ALERT_RULE_STATUSES) { "LIVEPUSH_ALERT_RULE_STATUS_INVALID" }
    val saved =
      alertRuleRepository.save(
        LivePushAlertRule(
          hospitalId = hospitalId,
          ruleCode = ruleCode,
          topicCode = topicCode,
          conditionSummary =
            req.conditionSummary
              ?.trim()
              ?.ifEmpty { null },
          severity = severity,
          status = status,
        ),
      )
    return LivePushAlertRuleDto.from(saved)
  }

  @Transactional
  fun updateAlertRuleStatus(
    id: UUID,
    hospitalId: UUID,
    req: LivePushAlertRuleStatusRequest,
  ): LivePushAlertRuleDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ALERT_RULE_STATUSES) { "LIVEPUSH_ALERT_RULE_STATUS_INVALID" }
    val rule =
      alertRuleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("LIVEPUSH_ALERT_RULE_NOT_FOUND")
    rule.status = status
    req.severity?.let {
      val severity = it.trim().uppercase()
      require(severity in ALERT_SEVERITIES) { "LIVEPUSH_ALERT_SEVERITY_INVALID" }
      rule.severity = severity
    }
    req.conditionSummary?.let { rule.conditionSummary = it.trim().ifEmpty { null } }
    return LivePushAlertRuleDto.from(alertRuleRepository.save(rule))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val topics = topicRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val subscriptions = subscriptionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val deliveries = deliveryRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val cursors = cursorRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val sessions = reconnectSessionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val rules = alertRuleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activeTopics" to topics.count { it.status == "ACTIVE" },
      "activeSubscriptions" to subscriptions.count { it.status == "ACTIVE" },
      "queuedDeliveries" to deliveries.count { it.status == "QUEUED" },
      "acknowledgedDeliveries" to deliveries.count { it.status == "ACKNOWLEDGED" },
      "activeCursors" to cursors.count { it.status == "ACTIVE" },
      "connectedSessions" to sessions.count { it.status == "CONNECTED" || it.status == "RECONNECTED" },
      "activeAlertRules" to rules.count { it.status == "ACTIVE" },
    )
  }
}
