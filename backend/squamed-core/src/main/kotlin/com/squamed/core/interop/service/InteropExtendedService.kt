package com.squamed.core.interop.service

import com.squamed.core.events.EventOpsService
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID

data class TerminologyConceptView(
  val system: String,
  val code: String,
  val display: String,
  val description: String?,
)

data class HieExchangeView(
  val id: UUID,
  val hospitalId: UUID,
  val patientId: UUID,
  val direction: String,
  val exchangeType: String,
  val peer: String,
  val resourceType: String?,
  val resourceId: UUID?,
  val status: String,
  val externalRef: String?,
  val attempts: Int,
  val lastError: String?,
  val payloadSummary: String?,
  val sentAt: Instant?,
  val acknowledgedAt: Instant?,
  val createdAt: Instant?,
)

data class HieExchangeCreateDto(
  val patientId: UUID,
  val direction: String = "OUTBOUND",
  val exchangeType: String,
  val peer: String,
  val resourceType: String? = null,
  val resourceId: UUID? = null,
  val payloadSummary: String? = null,
)

@Service
class TerminologyService(
  private val jdbc: JdbcTemplate,
) {
  @Transactional(readOnly = true)
  fun systems(): List<Map<String, Any?>> =
    jdbc.queryForList(
      "select system, count(*)::int as concepts from interop.terminology_concept where active = true group by system order by system",
    )

  @Transactional(readOnly = true)
  fun search(
    query: String?,
    system: String?,
    limit: Int,
  ): List<TerminologyConceptView> {
    val q = query?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
    val sys = system?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
    val rows =
      jdbc.queryForList(
        """
        select system, code, display, description
        from interop.terminology_concept
        where active = true
          and (cast(? as varchar) is null or upper(system) = ?)
          and (cast(? as varchar) is null or lower(display) like ? or lower(code) like ? or lower(coalesce(description, '')) like ?)
        order by system, code
        limit ?
        """.trimIndent(),
        sys,
        sys,
        q,
        "%$q%",
        "%$q%",
        "%$q%",
        limit.coerceIn(1, 100),
      )
    return rows.map { it.toConcept() }
  }

  @Transactional(readOnly = true)
  fun lookup(
    system: String,
    code: String,
  ): TerminologyConceptView {
    val rows =
      jdbc.queryForList(
        "select system, code, display, description from interop.terminology_concept where upper(system) = ? and code = ? and active = true",
        system.trim().uppercase(),
        code.trim(),
      )
    return rows.firstOrNull()?.toConcept() ?: throw IllegalArgumentException("TERMINOLOGY_CODE_NOT_FOUND")
  }

  private fun Map<String, Any?>.toConcept(): TerminologyConceptView =
    TerminologyConceptView(
      system = this["system"] as String,
      code = this["code"] as String,
      display = this["display"] as String,
      description = this["description"] as String?,
    )
}

@Service
class HieExchangeService(
  private val jdbc: JdbcTemplate,
) {
  private val directions = setOf("OUTBOUND", "INBOUND")
  private val types = setOf("ADT", "DISCHARGE_SUMMARY", "LAB_RESULT", "RADIOLOGY_REPORT", "PRESCRIPTION", "REFERRAL", "CONSENT", "OTHER")

  @Transactional(readOnly = true)
  fun list(
    hospitalId: UUID,
    patientId: UUID?,
  ): List<HieExchangeView> {
    val rows =
      jdbc.queryForList(
        """
        select * from interop.hie_exchange
        where hospital_id = ?
          and (cast(? as uuid) is null or patient_id = ?)
        order by created_at desc
        limit 200
        """.trimIndent(),
        hospitalId,
        patientId,
        patientId,
      )
    return rows.map { it.toView() }
  }

  @Transactional
  fun create(
    hospitalId: UUID,
    dto: HieExchangeCreateDto,
    actorId: UUID?,
  ): HieExchangeView {
    val direction = dto.direction.trim().uppercase()
    if (direction !in directions) throw IllegalArgumentException("HIE_DIRECTION_INVALID")
    val exchangeType = dto.exchangeType.trim().uppercase()
    if (exchangeType !in types) throw IllegalArgumentException("HIE_EXCHANGE_TYPE_INVALID")
    if (dto.peer.isBlank()) throw IllegalArgumentException("HIE_PEER_REQUIRED")
    val id =
      jdbc.queryForObject(
        """
        insert into interop.hie_exchange
          (hospital_id, patient_id, direction, exchange_type, peer, resource_type, resource_id, status, payload_summary, created_by, updated_by)
        values (?, ?, ?, ?, ?, ?, ?, 'QUEUED', ?, ?, ?)
        returning id
        """.trimIndent(),
        UUID::class.java,
        hospitalId,
        dto.patientId,
        direction,
        exchangeType,
        dto.peer.trim().take(200),
        dto.resourceType?.trim()?.take(50),
        dto.resourceId,
        dto.payloadSummary?.trim()?.take(1000),
        actorId,
        actorId,
      )!!
    return find(id, hospitalId)
  }

  @Transactional
  fun dispatch(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): HieExchangeView {
    val current = find(id, hospitalId)
    if (current.direction != "OUTBOUND") throw IllegalStateException("HIE_EXCHANGE_NOT_OUTBOUND")
    if (current.status == "ACKNOWLEDGED") throw IllegalStateException("HIE_EXCHANGE_ALREADY_ACKNOWLEDGED")
    val now = Timestamp.from(Instant.now())
    val ref = "HIE-${id.toString().take(8).uppercase()}-${current.attempts + 1}"
    jdbc.update(
      """
      update interop.hie_exchange
      set status = 'SENT', attempts = attempts + 1, external_ref = ?, sent_at = ?, last_error = null,
          updated_at = now(), updated_by = ?, version = version + 1
      where id = ? and hospital_id = ?
      """.trimIndent(),
      ref,
      now,
      actorId,
      id,
      hospitalId,
    )
    return find(id, hospitalId)
  }

  @Transactional
  fun acknowledge(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): HieExchangeView {
    val current = find(id, hospitalId)
    if (current.status == "ACKNOWLEDGED") return current
    if (current.status == "QUEUED") throw IllegalStateException("HIE_EXCHANGE_NOT_SENT")
    jdbc.update(
      """
      update interop.hie_exchange
      set status = 'ACKNOWLEDGED', acknowledged_at = now(), updated_at = now(),
          updated_by = ?, version = version + 1
      where id = ? and hospital_id = ?
      """.trimIndent(),
      actorId,
      id,
      hospitalId,
    )
    return find(id, hospitalId)
  }

  private fun find(
    id: UUID,
    hospitalId: UUID,
  ): HieExchangeView {
    val rows = jdbc.queryForList("select * from interop.hie_exchange where id = ? and hospital_id = ?", id, hospitalId)
    return rows.firstOrNull()?.toView() ?: throw IllegalArgumentException("HIE_EXCHANGE_NOT_FOUND")
  }

  private fun Map<String, Any?>.toView(): HieExchangeView =
    HieExchangeView(
      id = this["id"] as UUID,
      hospitalId = this["hospital_id"] as UUID,
      patientId = this["patient_id"] as UUID,
      direction = this["direction"] as String,
      exchangeType = this["exchange_type"] as String,
      peer = this["peer"] as String,
      resourceType = this["resource_type"] as String?,
      resourceId = this["resource_id"] as UUID?,
      status = this["status"] as String,
      externalRef = this["external_ref"] as String?,
      attempts = (this["attempts"] as Number).toInt(),
      lastError = this["last_error"] as String?,
      payloadSummary = this["payload_summary"] as String?,
      sentAt = (this["sent_at"] as? Timestamp)?.toInstant(),
      acknowledgedAt = (this["acknowledged_at"] as? Timestamp)?.toInstant(),
      createdAt = (this["created_at"] as? Timestamp)?.toInstant(),
    )
}

/** Event fabric reliability view exposed inside the integrations workspace (outbox retry + DLQ). */
@Service
class InteropReliabilityService(
  private val eventOpsService: EventOpsService,
) {
  fun outbox(
    status: String?,
    limit: Int,
  ): List<Map<String, Any?>> = eventOpsService.outbox(status, limit)

  fun replayOutbox(eventId: UUID?): Map<String, Any?> = eventOpsService.replayOutbox(eventId)

  fun dlq(
    integration: String?,
    status: String?,
    limit: Int,
  ): List<Map<String, Any?>> = eventOpsService.integrationErrors(integration, status, limit)

  fun replayDlq(id: UUID): Map<String, Any?> = eventOpsService.replayIntegrationError(id)
}
