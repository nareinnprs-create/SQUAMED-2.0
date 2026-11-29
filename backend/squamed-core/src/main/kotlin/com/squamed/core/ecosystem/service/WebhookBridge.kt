package com.squamed.core.ecosystem.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.EventCursorService
import org.slf4j.LoggerFactory
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.stereotype.Component

/**
 * 08.01: its own consumer group, so the webhook bridge sees every domain event independently of the
 * notification bridge. Delivery failures are recorded by the service, never swallowed here.
 */
@Component
class WebhookBridge(
  private val objectMapper: ObjectMapper,
  private val webhookService: WebhookService,
  private val cursorService: EventCursorService,
) {
  private val logger = LoggerFactory.getLogger(WebhookBridge::class.java)

  @KafkaListener(
    topics = ["squamed.domain-events"],
    groupId = "\${spring.kafka.consumer.group-id}-webhook",
  )
  fun onEvent(message: String) {
    try {
      val event = objectMapper.readValue(message, DomainEvent::class.java)
      webhookService.fanOut(event)
      cursorService.advance("webhook-bridge", event.eventId, event.eventType, event.occurredAt)
    } catch (e: Exception) {
      logger.error("Webhook bridge failed for message", e)
    }
  }
}
