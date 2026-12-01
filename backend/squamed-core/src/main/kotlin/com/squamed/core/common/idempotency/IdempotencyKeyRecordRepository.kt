package com.squamed.core.common.idempotency

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant
import java.util.UUID

interface IdempotencyKeyRecordRepository : JpaRepository<IdempotencyKeyRecord, UUID> {
  fun findByIdempotencyKeyAndMethodAndEndpoint(
    idempotencyKey: String,
    method: String,
    endpoint: String,
  ): IdempotencyKeyRecord?

  // 01-ENGINEERING-STANDARDS section 3: keys are stored with their response for 24 h.
  fun deleteByCreatedAtBefore(cutoff: Instant): Long

  /**
   * 00.02: take over a reservation whose holder died. The `updated_at` guard is what makes this safe
   * between replicas: only one of them can move a row from the timestamp it read.
   */
  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query(
    "update IdempotencyKeyRecord r set r.updatedAt = :now " +
      "where r.id = :id and r.responseStatus is null and r.updatedAt = :seenUpdatedAt",
  )
  fun takeOver(
    @Param("id") id: UUID,
    @Param("seenUpdatedAt") seenUpdatedAt: Instant?,
    @Param("now") now: Instant,
  ): Int
}
