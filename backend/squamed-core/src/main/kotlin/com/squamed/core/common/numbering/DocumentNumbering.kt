package com.squamed.core.common.numbering

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

interface DocumentCounterRepository : JpaRepository<DocumentCounter, DocumentCounterId> {
  /**
   * Increment and return in one statement. `ON CONFLICT ... DO UPDATE` takes a row lock, so two callers
   * are serialised by the database rather than by application code - the same reasoning as the outbox
   * claim, and it works across replicas.
   */
  @Query(
    value =
      "INSERT INTO platform.document_counter (hospital_id, kind, value) VALUES (:hid, :kind, 1) " +
        "ON CONFLICT (hospital_id, kind) DO UPDATE SET value = platform.document_counter.value + 1 " +
        "RETURNING value",
    nativeQuery = true,
  )
  fun nextValue(
    @Param("hid") hid: UUID,
    @Param("kind") kind: String,
  ): Long
}

@Component
class DocumentNumbering(
  private val repository: DocumentCounterRepository,
) {
  /** Next number for this hospital and document kind. Never repeats, never leaks across tenants. */
  @Transactional
  fun next(
    hospitalId: UUID,
    kind: String,
  ): Long = repository.nextValue(hospitalId, kind)
}
