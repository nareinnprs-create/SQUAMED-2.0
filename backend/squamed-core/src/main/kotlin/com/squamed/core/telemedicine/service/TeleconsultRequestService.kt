package com.squamed.core.telemedicine.service

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.sql.Timestamp
import java.time.Instant
import java.time.OffsetDateTime
import java.util.UUID

data class TeleconsultScheduleDto(
  val doctorUserId: UUID,
  val rmpEmployeeId: UUID,
  val scheduledAt: Instant? = null,
  val consultType: String = "FIRST_CONSULT",
  val mode: String? = null,
)

/** Staff side of portal teleconsult requests: triage the request and turn it into a real consult. */
@Service
class TeleconsultRequestService(
  private val jdbc: JdbcTemplate,
  private val telemedicineService: TelemedicineService,
) {
  @Transactional(readOnly = true)
  fun list(
    hospitalId: UUID,
    status: String?,
  ): List<Map<String, Any?>> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    return jdbc
      .queryForList(
        """
        select * from portal.teleconsult_request
        where hospital_id = ? and (cast(? as varchar) is null or status = ?)
        order by created_at desc limit 200
        """.trimIndent(),
        hospitalId,
        st,
        st,
      ).map { it.toView() }
  }

  @Transactional
  fun schedule(
    hospitalId: UUID,
    requestId: UUID,
    dto: TeleconsultScheduleDto,
    actorId: UUID?,
  ): Map<String, Any?> {
    val rows = jdbc.queryForList("select * from portal.teleconsult_request where id = ? and hospital_id = ?", requestId, hospitalId)
    val row = rows.firstOrNull() ?: throw IllegalArgumentException("TELECONSULT_REQUEST_NOT_FOUND")
    if (row["status"] != "REQUESTED") throw IllegalStateException("TELECONSULT_REQUEST_NOT_OPEN")
    val patientId = row["patient_id"] as UUID
    val preferred =
      row["preferred_at"].let {
        when (it) {
          is Timestamp -> it.toInstant()
          is OffsetDateTime -> it.toInstant()
          is Instant -> it
          else -> null
        }
      }
    val scheduledAt = dto.scheduledAt ?: preferred ?: Instant.now().plusSeconds(900)
    val mode = (dto.mode ?: (row["mode"] as? String) ?: "VIDEO").uppercase()
    val consult =
      telemedicineService.schedule(
        hospitalId = hospitalId,
        patientId = patientId,
        doctorUserId = dto.doctorUserId,
        rmpEmployeeId = dto.rmpEmployeeId,
        consultType = dto.consultType,
        mode = mode,
        scheduledAt = scheduledAt,
        meetingRef = "PORTAL-${requestId.toString().take(8).uppercase()}",
        actorId = actorId,
      )
    jdbc.update(
      """
      update portal.teleconsult_request
      set status = 'SCHEDULED', consult_id = ?, updated_at = now(), updated_by = ?, version = version + 1
      where id = ?
      """.trimIndent(),
      consult.id,
      actorId,
      requestId,
    )
    val updated = jdbc.queryForList("select * from portal.teleconsult_request where id = ?", requestId).first().toView()
    return mapOf("request" to updated, "consult" to consult)
  }

  @Transactional
  fun cancel(
    hospitalId: UUID,
    requestId: UUID,
    actorId: UUID?,
  ): Map<String, Any?> {
    val updated =
      jdbc.update(
        """
        update portal.teleconsult_request
        set status = 'CANCELLED', updated_at = now(), updated_by = ?, version = version + 1
        where id = ? and hospital_id = ? and status = 'REQUESTED'
        """.trimIndent(),
        actorId,
        requestId,
        hospitalId,
      )
    if (updated == 0) throw IllegalArgumentException("TELECONSULT_REQUEST_NOT_FOUND")
    return jdbc.queryForList("select * from portal.teleconsult_request where id = ?", requestId).first().toView()
  }

  private fun Map<String, Any?>.toView(): Map<String, Any?> =
    mapOf(
      "id" to this["id"],
      "patientId" to this["patient_id"],
      "preferredAt" to this["preferred_at"],
      "mode" to this["mode"],
      "reason" to this["reason"],
      "status" to this["status"],
      "consultId" to this["consult_id"],
      "notes" to this["notes"],
      "createdAt" to this["created_at"],
    )
}
