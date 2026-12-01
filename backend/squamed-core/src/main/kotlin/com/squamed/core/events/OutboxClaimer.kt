package com.squamed.core.events

import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

/**
 * 00.08: the outbox claim, in its own short transaction. The dispatcher must not hold a transaction
 * across the Kafka/Redis sends, so the claim cannot simply be `@Transactional` on `dispatch()`.
 */
@Component
class OutboxClaimer(
  private val outboxRepository: EventOutboxRepository,
) {
  /** True when this caller won the row; false when another replica already has it. */
  @Transactional
  fun claim(
    id: UUID,
    now: Instant,
  ): Boolean = outboxRepository.claim(id, now) == 1
}
