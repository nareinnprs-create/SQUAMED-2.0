package com.squamed.core.events

import com.fasterxml.jackson.databind.ObjectMapper
import io.micrometer.core.instrument.MeterRegistry
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.data.domain.PageRequest
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.time.Duration
import java.time.Instant

/**
 * Outbox dispatcher (chunk-00 item 8): drains PENDING rows into Kafka + the Redis pub/sub channel
 * `squamed.events` (consumed by RealtimeEventBridge). Retry = exponential backoff capped at 60s;
 * after max_attempts the row is FAILED (dead-letter, replayable via the admin API).
 */
@Component
class EventDispatcher(
  private val outboxRepository: EventOutboxRepository,
  private val kafkaTemplate: KafkaTemplate<String, String>,
  private val redis: StringRedisTemplate,
  private val objectMapper: ObjectMapper,
  private val cursorService: EventCursorService,
  private val meterRegistry: MeterRegistry,
  private val claimer: OutboxClaimer,
  @Value("\${squamed.events.kafka-enabled:true}") private val kafkaEnabled: Boolean,
) {
  private val logger = LoggerFactory.getLogger(EventDispatcher::class.java)

  init {
    // Outbox DLQ depth gauge (alerts.yml: DlqNonEmpty when non-empty for >15 min).
    meterRegistry.gauge("squamed.events.dlq.depth", outboxRepository) { it.countByStatus("FAILED").toDouble() }
  }

  @Scheduled(fixedDelay = 500)
  fun dispatch() {
    // Requeue DISPATCHING rows stuck past the lease (crash between claim and terminal write).
    val staleCutoff = Instant.now().minus(Duration.ofMinutes(5))
    outboxRepository.findByStatusAndUpdatedAtBefore("DISPATCHING", staleCutoff).forEach { row ->
      row.status = "PENDING"
      outboxRepository.save(row)
    }
    val batch =
      outboxRepository.findByStatusAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
        "PENDING",
        Instant.now(),
        PageRequest.of(0, 50),
      )
    for (candidate in batch) {
      // The claim is the conditional UPDATE, not the save: with more than one replica the loser must
      // step aside quietly, and an optimistic-lock exception would abort the rest of the batch.
      if (!claimer.claim(candidate.id!!, Instant.now())) continue
      val claimed = outboxRepository.findById(candidate.id!!).orElse(null) ?: continue
      send(claimed)
    }
  }

  private fun send(event: EventOutbox) {
    // Reassign after each save: repository.save() merges the detached entity and does not
    // propagate the new @Version to the original instance, so reusing it fails the next update.
    var row = event
    try {
      val json = objectMapper.writeValueAsString(row.toWire(objectMapper))
      // Realtime first. The browser leg must not depend on the Kafka broker: with Kafka down the
      // old order never reached Redis, so every live screen silently fell back to polling.
      redis.convertAndSend("squamed.events", json)
      if (kafkaEnabled) {
        kafkaTemplate.send("squamed.domain-events", row.eventType, json)
        EventCatalog.perTypeTopic(row.eventType)?.let { topic ->
          kafkaTemplate.send(topic, row.eventType, json)
        }
      }
      row.status = "SENT"
      row.dispatchedAt = Instant.now()
      row = outboxRepository.save(row)
      cursorService.advance("dispatcher", row.eventId, row.eventType, row.occurredAt)
      // Business metric (09-INFRASTRUCTURE.md §3): events/min per type.
      meterRegistry
        .counter("squamed.events.dispatched", "type", row.eventType)
        .increment()
    } catch (e: Exception) {
      row.attempts += 1
      row.lastError = e.message?.take(2000)
      if (row.attempts >= row.maxAttempts) {
        row.status = "FAILED"
        logger.error("Event {} moved to DLQ after {} attempts", row.eventId, row.attempts, e)
        meterRegistry
          .counter("squamed.events.dlq", "type", row.eventType)
          .increment()
      } else {
        // shortcut: no claim lease / SKIP LOCKED — single app instance in dev; add claim semantics before >1 replica.
        val backoffSeconds = minOf(60L, 1L shl row.attempts.coerceAtMost(6))
        row.status = "PENDING"
        row.nextAttemptAt = Instant.now().plusSeconds(backoffSeconds)
      }
      outboxRepository.save(row)
    }
  }
}
