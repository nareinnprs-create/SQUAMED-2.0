package com.squamed.core.notification.service

import com.squamed.core.notification.api.DeliveryReceiptDto
import com.squamed.core.notification.api.NotificationPreferenceUpsertDto
import com.squamed.core.notification.domain.NotificationRequest
import com.squamed.core.notification.repository.NotificationRequestRepository
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.sql.Timestamp
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

/** Preference centre: per patient/user, per category + channel opt-in with optional quiet hours. */
@Service
class NotificationPreferenceService(
  private val jdbc: JdbcTemplate,
) {
  private val channels = setOf("sms", "whatsapp", "email", "push", "in_app")

  @Transactional(readOnly = true)
  fun list(
    hospitalId: UUID?,
    patientId: UUID?,
    userId: UUID?,
  ): List<Map<String, Any?>> =
    jdbc
      .queryForList(
        """
        select * from notifications.preference
        where (cast(? as uuid) is null or hospital_id = ?)
          and (cast(? as uuid) is null or patient_id = ?)
          and (cast(? as uuid) is null or user_id = ?)
        order by category, channel
        """.trimIndent(),
        hospitalId,
        hospitalId,
        patientId,
        patientId,
        userId,
        userId,
      ).map { it.toView() }

  @Transactional
  fun upsert(
    hospitalId: UUID?,
    dto: NotificationPreferenceUpsertDto,
    actorId: UUID?,
  ): Map<String, Any?> {
    val channel = dto.channel.trim().lowercase()
    if (channel !in channels) throw IllegalArgumentException("NOTIFICATION_INVALID_CHANNEL: ${dto.channel}")
    val category =
      dto.category
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: "all"
    if (category.length > 60) throw IllegalArgumentException("NOTIFICATION_PREFERENCE_CATEGORY_INVALID")
    dto.quietStartHour?.let { if (it !in 0..23) throw IllegalArgumentException("NOTIFICATION_QUIET_HOUR_INVALID") }
    dto.quietEndHour?.let { if (it !in 0..23) throw IllegalArgumentException("NOTIFICATION_QUIET_HOUR_INVALID") }
    val existingId =
      jdbc
        .queryForList(
          """
          select id from notifications.preference
          where coalesce(hospital_id, '00000000-0000-0000-0000-000000000000'::uuid) = coalesce(cast(? as uuid), '00000000-0000-0000-0000-000000000000'::uuid)
            and coalesce(patient_id, '00000000-0000-0000-0000-000000000000'::uuid) = coalesce(cast(? as uuid), '00000000-0000-0000-0000-000000000000'::uuid)
            and coalesce(user_id, '00000000-0000-0000-0000-000000000000'::uuid) = coalesce(cast(? as uuid), '00000000-0000-0000-0000-000000000000'::uuid)
            and category = ?
            and channel = ?
          """.trimIndent(),
          hospitalId,
          dto.patientId,
          dto.userId,
          category,
          channel,
        ).firstOrNull()
        ?.get("id") as? UUID
    val id =
      if (existingId != null) {
        jdbc.update(
          """
          update notifications.preference
          set enabled = ?, quiet_start_hour = ?, quiet_end_hour = ?, updated_at = now(), updated_by = ?, version = version + 1
          where id = ?
          """.trimIndent(),
          dto.enabled,
          dto.quietStartHour,
          dto.quietEndHour,
          actorId,
          existingId,
        )
        existingId
      } else {
        jdbc.queryForObject(
          """
          insert into notifications.preference
            (hospital_id, patient_id, user_id, category, channel, enabled, quiet_start_hour, quiet_end_hour, created_by, updated_by)
          values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
          returning id
          """.trimIndent(),
          UUID::class.java,
          hospitalId,
          dto.patientId,
          dto.userId,
          category,
          channel,
          dto.enabled,
          dto.quietStartHour,
          dto.quietEndHour,
          actorId,
          actorId,
        )!!
      }
    return jdbc.queryForList("select * from notifications.preference where id = ?", id).first().toView()
  }

  /** False only when an explicit preference row disables the channel/category or quiet hours apply. */
  @Transactional(readOnly = true)
  fun allowed(
    hospitalId: UUID?,
    patientId: UUID?,
    userId: UUID?,
    channel: String,
    category: String?,
  ): Boolean {
    val ch = channel.lowercase()
    val cat = category?.trim()?.lowercase()?.ifEmpty { null } ?: "all"
    val rows =
      jdbc.queryForList(
        """
        select * from notifications.preference
        where (cast(? as uuid) is null or hospital_id is null or hospital_id = ?)
          and (cast(? as uuid) is null or patient_id is null or patient_id = ?)
          and (cast(? as uuid) is null or user_id is null or user_id = ?)
          and channel = ?
          and category in (?, 'all')
        order by case when category = ? then 0 else 1 end
        """.trimIndent(),
        hospitalId,
        hospitalId,
        patientId,
        patientId,
        userId,
        userId,
        ch,
        cat,
        cat,
      )
    val row = rows.firstOrNull() ?: return true
    if (row["enabled"] == false) return false
    val start = (row["quiet_start_hour"] as? Number)?.toInt()
    val end = (row["quiet_end_hour"] as? Number)?.toInt()
    if (start != null && end != null) {
      val hour = Instant.now().atZone(ZoneOffset.UTC).hour
      val quiet =
        if (start == end) {
          true
        } else if (start < end) {
          hour in start until end
        } else {
          hour >= start || hour < end
        }
      if (quiet && cat != "critical") return false
    }
    return true
  }

  private fun Map<String, Any?>.toView(): Map<String, Any?> =
    mapOf(
      "id" to this["id"],
      "hospitalId" to this["hospital_id"],
      "patientId" to this["patient_id"],
      "userId" to this["user_id"],
      "category" to this["category"],
      "channel" to this["channel"],
      "enabled" to this["enabled"],
      "quietStartHour" to this["quiet_start_hour"],
      "quietEndHour" to this["quiet_end_hour"],
      "updatedAt" to (this["updated_at"] as? Timestamp)?.toInstant(),
    )
}

/** Provider delivery receipts (webhook callback): updates the dispatch row and keeps an audit trail. */
@Service
class NotificationReceiptService(
  private val jdbc: JdbcTemplate,
  private val requestRepository: NotificationRequestRepository,
) {
  private val statuses = setOf("DELIVERED", "READ", "FAILED", "UNDELIVERED", "SENT")

  @Transactional
  fun record(
    hospitalId: UUID?,
    dto: DeliveryReceiptDto,
  ): Map<String, Any?> {
    val status = dto.status.trim().uppercase()
    if (status !in statuses) throw IllegalArgumentException("NOTIFICATION_RECEIPT_STATUS_INVALID")
    val request: NotificationRequest? =
      when {
        dto.requestId != null && hospitalId != null -> {
          requestRepository.findByIdAndHospitalId(dto.requestId, hospitalId)
        }

        dto.requestId != null -> {
          requestRepository.findById(dto.requestId).orElse(null)
        }

        dto.providerRef != null -> {
          val rows =
            jdbc.queryForList(
              "select id from notifications.notification_request where provider_ref = ? and (cast(? as uuid) is null or hospital_id = ?) limit 1",
              dto.providerRef.trim(),
              hospitalId,
              hospitalId,
            )
          (rows.firstOrNull()?.get("id") as? UUID)?.let { requestRepository.findById(it).orElse(null) }
        }

        else -> {
          null
        }
      }
    val found = request ?: throw IllegalArgumentException("NOTIFICATION_NOT_FOUND")
    val id = found.id ?: throw IllegalStateException("NOTIFICATION_ID_MISSING")
    if (hospitalId != null && found.hospitalId != null && found.hospitalId != hospitalId) {
      throw IllegalArgumentException("NOTIFICATION_NOT_FOUND")
    }
    val deliveredAt = if (status == "DELIVERED" || status == "READ") Instant.now() else null
    jdbc.update(
      """
      update notifications.notification_request
      set receipt_status = ?, delivered_at = coalesce(delivered_at, cast(? as timestamptz)), updated_at = now()
      where id = ?
      """.trimIndent(),
      status,
      deliveredAt?.let { Timestamp.from(it) },
      id,
    )
    jdbc.update(
      """
      insert into notifications.delivery_receipt (hospital_id, request_id, provider, provider_ref, status, detail)
      values (?, ?, ?, ?, ?, ?)
      """.trimIndent(),
      found.hospitalId ?: hospitalId,
      id,
      dto.provider?.trim()?.take(40) ?: found.provider,
      dto.providerRef?.trim()?.take(255) ?: found.providerRef,
      status,
      dto.detail?.trim()?.take(1000),
    )
    return mapOf(
      "requestId" to id,
      "status" to found.status,
      "receiptStatus" to status,
      "deliveredAt" to deliveredAt,
    )
  }

  @Transactional(readOnly = true)
  fun list(
    requestId: UUID,
    hospitalId: UUID?,
  ): List<Map<String, Any?>> =
    jdbc
      .queryForList(
        """
        select d.* from notifications.delivery_receipt d
        join notifications.notification_request r on r.id = d.request_id
        where d.request_id = ? and (cast(? as uuid) is null or r.hospital_id = ?)
        order by d.received_at desc
        """.trimIndent(),
        requestId,
        hospitalId,
        hospitalId,
      ).map { row ->
        mapOf(
          "id" to row["id"],
          "requestId" to row["request_id"],
          "provider" to row["provider"],
          "providerRef" to row["provider_ref"],
          "status" to row["status"],
          "detail" to row["detail"],
          "receivedAt" to (row["received_at"] as? Timestamp)?.toInstant(),
        )
      }
}
