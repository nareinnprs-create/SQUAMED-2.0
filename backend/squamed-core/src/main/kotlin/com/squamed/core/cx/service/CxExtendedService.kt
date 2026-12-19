package com.squamed.core.cx.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.notification.api.NotificationDispatchDto
import com.squamed.core.notification.service.NotificationDispatchService
import com.squamed.core.notification.service.NotificationProviderService
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.sql.Timestamp
import java.time.Instant
import java.time.OffsetDateTime
import java.util.UUID

data class IvrFlowDto(
  val name: String? = null,
  val description: String? = null,
  val greeting: String? = null,
  val menu: JsonNode? = null,
  val afterHoursMessage: String? = null,
  val enabled: Boolean? = null,
)

data class OmnichannelMessageDto(
  val patientId: UUID? = null,
  val channel: String,
  val direction: String = "INBOUND",
  val threadKey: String? = null,
  val fromAddress: String? = null,
  val toAddress: String? = null,
  val subject: String? = null,
  val body: String,
  val agentId: UUID? = null,
)

data class OmnichannelReplyDto(
  val body: String,
)

data class CallLogDto(
  val patientId: UUID? = null,
  val direction: String = "INBOUND",
  val subject: String? = null,
  val callerNumber: String? = null,
  val queueName: String? = null,
  val waitSeconds: Int? = null,
  val talkSeconds: Int? = null,
  val disposition: String? = null,
  val followUpAt: Instant? = null,
  val recordingRef: String? = null,
  val agentId: UUID? = null,
)

data class CampaignCreateDto(
  val name: String,
  val goal: String = "NO_SHOW_REDUCTION",
  val channel: String = "sms",
  val templateCode: String = "appointment_reminder",
  val daysAhead: Int = 3,
)

data class IntlCaseWorkflowDto(
  val status: String? = null,
  val coordinatorId: UUID? = null,
  val visaSupportNeeded: Boolean? = null,
  val visaStatus: String? = null,
  val visaNotes: String? = null,
  val translatorLanguage: String? = null,
  val translatorAssigned: String? = null,
  val translatorContact: String? = null,
  val airportPickupRequired: Boolean? = null,
  val airportPickupAt: Instant? = null,
  val airportPickupDetails: String? = null,
  val packageEstimateNeeded: Boolean? = null,
  val packageEstimateInr: java.math.BigDecimal? = null,
  val packageNotes: String? = null,
  val recordsRequested: String? = null,
  val recordsStatus: String? = null,
  val notes: String? = null,
)

@Service
class CxExtendedService(
  private val jdbc: JdbcTemplate,
  private val objectMapper: ObjectMapper,
  private val cxService: CxService,
  private val providerService: NotificationProviderService,
  private val dispatchService: NotificationDispatchService,
  private val patientRecordRepository: PatientRecordRepository,
) {
  companion object {
    private val CHANNELS = setOf("WHATSAPP", "CHAT", "EMAIL", "SMS")
    private val DIRECTIONS = setOf("INBOUND", "OUTBOUND")
    private val CAMPAIGN_GOALS = setOf("NO_SHOW_REDUCTION", "REMINDER", "FOLLOW_UP", "FEEDBACK")
  }

  // --- IVR flows ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun ivrFlows(hospitalId: UUID): List<Map<String, Any?>> =
    jdbc
      .queryForList("select * from cx.ivr_flow where hospital_id = ? order by created_at desc", hospitalId)
      .map { it.toIvrView() }

  @Transactional
  fun createIvrFlow(
    hospitalId: UUID,
    dto: IvrFlowDto,
    actorId: UUID?,
  ): Map<String, Any?> {
    val name = dto.name?.trim().orEmpty()
    val greeting = dto.greeting?.trim().orEmpty()
    if (name.isEmpty()) throw IllegalArgumentException("CX_IVR_NAME_REQUIRED")
    if (greeting.isEmpty()) throw IllegalArgumentException("CX_IVR_GREETING_REQUIRED")
    val menu = dto.menu ?: objectMapper.createArrayNode()
    if (!menu.isArray) throw IllegalArgumentException("CX_IVR_MENU_INVALID")
    val id =
      jdbc.queryForObject(
        """
        insert into cx.ivr_flow (hospital_id, name, description, greeting, menu, after_hours_message, enabled, created_by, updated_by)
        values (?, ?, ?, ?, ?::jsonb, ?, ?, ?, ?)
        returning id
        """.trimIndent(),
        UUID::class.java,
        hospitalId,
        name.take(160),
        dto.description
          ?.trim()
          ?.take(400)
          ?.ifEmpty { null },
        greeting.take(600),
        objectMapper.writeValueAsString(menu),
        dto.afterHoursMessage
          ?.trim()
          ?.take(600)
          ?.ifEmpty { null },
        dto.enabled ?: true,
        actorId,
        actorId,
      )!!
    return ivrFlow(id, hospitalId)
  }

  @Transactional
  fun updateIvrFlow(
    id: UUID,
    hospitalId: UUID,
    dto: IvrFlowDto,
    actorId: UUID?,
  ): Map<String, Any?> {
    val rows = jdbc.queryForList("select * from cx.ivr_flow where id = ? and hospital_id = ?", id, hospitalId)
    val row = rows.firstOrNull() ?: throw IllegalArgumentException("CX_IVR_FLOW_NOT_FOUND")
    val name = dto.name?.trim()?.ifEmpty { null } ?: row["name"] as String
    val greeting = dto.greeting?.trim()?.ifEmpty { null } ?: row["greeting"] as String
    val description =
      if (dto.description != null) {
        dto.description
          .trim()
          .take(400)
          .ifEmpty { null }
      } else {
        row["description"] as String?
      }
    val afterHours =
      if (dto.afterHoursMessage != null) {
        dto.afterHoursMessage
          .trim()
          .take(600)
          .ifEmpty { null }
      } else {
        row["after_hours_message"] as String?
      }
    val menu =
      if (dto.menu != null) {
        if (!dto.menu.isArray) throw IllegalArgumentException("CX_IVR_MENU_INVALID")
        dto.menu
      } else {
        jsonValue(row["menu"]) ?: objectMapper.createArrayNode()
      }
    val enabled = dto.enabled ?: (row["enabled"] as Boolean)
    jdbc.update(
      """
      update cx.ivr_flow
      set name = ?, description = ?, greeting = ?, menu = ?::jsonb, after_hours_message = ?, enabled = ?,
          updated_at = now(), updated_by = ?, version = version + 1
      where id = ? and hospital_id = ?
      """.trimIndent(),
      name.take(160),
      description,
      greeting.take(600),
      objectMapper.writeValueAsString(menu),
      afterHours,
      enabled,
      actorId,
      id,
      hospitalId,
    )
    return ivrFlow(id, hospitalId)
  }

  private fun ivrFlow(
    id: UUID,
    hospitalId: UUID,
  ): Map<String, Any?> =
    jdbc
      .queryForList("select * from cx.ivr_flow where id = ? and hospital_id = ?", id, hospitalId)
      .firstOrNull()
      ?.toIvrView() ?: throw IllegalArgumentException("CX_IVR_FLOW_NOT_FOUND")

  private fun Map<String, Any?>.toIvrView(): Map<String, Any?> =
    mapOf(
      "id" to this["id"],
      "name" to this["name"],
      "description" to this["description"],
      "greeting" to this["greeting"],
      "menu" to (jsonValue(this["menu"]) ?: objectMapper.createArrayNode()),
      "afterHoursMessage" to this["after_hours_message"],
      "enabled" to this["enabled"],
      "updatedAt" to this["updated_at"].asInstant(),
      "createdAt" to this["created_at"].asInstant(),
    )

  // --- Omnichannel inbox ----------------------------------------------------
  @Transactional(readOnly = true)
  fun messages(
    hospitalId: UUID,
    channel: String?,
    status: String?,
    threadKey: String?,
  ): List<Map<String, Any?>> {
    val ch = channel?.trim()?.uppercase()?.ifEmpty { null }
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    val thread = threadKey?.trim()?.ifEmpty { null }
    return jdbc
      .queryForList(
        """
        select * from cx.omnichannel_message
        where hospital_id = ?
          and (cast(? as varchar) is null or channel = ?)
          and (cast(? as varchar) is null or status = ?)
          and (cast(? as varchar) is null or thread_key = ?)
        order by created_at desc limit 200
        """.trimIndent(),
        hospitalId,
        ch,
        ch,
        st,
        st,
        thread,
        thread,
      ).map { it.toMessageView() }
  }

  @Transactional
  fun recordMessage(
    hospitalId: UUID,
    dto: OmnichannelMessageDto,
    actorId: UUID?,
  ): Map<String, Any?> {
    val channel = dto.channel.trim().uppercase()
    if (channel !in CHANNELS) throw IllegalArgumentException("CX_CHANNEL_INVALID")
    val direction = dto.direction.trim().uppercase()
    if (direction !in DIRECTIONS) throw IllegalArgumentException("CX_DIRECTION_INVALID")
    if (dto.body.isBlank()) throw IllegalArgumentException("CX_MESSAGE_BODY_REQUIRED")
    val thread =
      dto.threadKey
        ?.trim()
        ?.take(120)
        ?.ifEmpty { null }
        ?: dto.patientId?.toString()
        ?: dto.fromAddress?.trim()?.ifEmpty { null }
        ?: dto.toAddress?.trim()?.ifEmpty { null }
        ?: "general"
    val status = if (direction == "INBOUND") "RECEIVED" else "SENT"
    val id =
      jdbc.queryForObject(
        """
        insert into cx.omnichannel_message
          (hospital_id, patient_id, channel, direction, thread_key, from_address, to_address, subject, body, status, agent_id, created_by, updated_by)
        values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        returning id
        """.trimIndent(),
        UUID::class.java,
        hospitalId,
        dto.patientId,
        channel,
        direction,
        thread,
        dto.fromAddress?.trim()?.take(200),
        dto.toAddress?.trim()?.take(200),
        dto.subject?.trim()?.take(300),
        dto.body.trim(),
        status,
        dto.agentId ?: actorId,
        actorId,
        actorId,
      )!!
    return messageRow(id, hospitalId)
  }

  @Transactional
  fun replyToMessage(
    hospitalId: UUID,
    messageId: UUID,
    dto: OmnichannelReplyDto,
    actorId: UUID?,
  ): Map<String, Any?> {
    if (dto.body.isBlank()) throw IllegalArgumentException("CX_MESSAGE_BODY_REQUIRED")
    val rows = jdbc.queryForList("select * from cx.omnichannel_message where id = ? and hospital_id = ?", messageId, hospitalId)
    val original = rows.firstOrNull() ?: throw IllegalArgumentException("CX_MESSAGE_NOT_FOUND")
    val channel = (original["channel"] as String).uppercase()
    val replyTo =
      if (original["direction"] == "INBOUND") {
        original["from_address"] as String?
      } else {
        original["to_address"] as String?
      }
    var status = "SENT"
    var provider: String? = "chat"
    var providerRef: String? = null
    var error: String? = null
    if (channel in setOf("SMS", "WHATSAPP", "EMAIL") && !replyTo.isNullOrBlank()) {
      try {
        val outcome =
          providerService.send(
            hospitalId,
            channel.lowercase(),
            replyTo,
            original["subject"] as? String ?: "SQUAMED",
            dto.body.trim(),
          )
        status = outcome.status
        provider = outcome.provider
        providerRef = outcome.providerRef
        error = outcome.error
      } catch (e: Exception) {
        status = "FAILED"
        provider = channel.lowercase()
        error = (e.message ?: "PROVIDER_ERROR").take(1000)
      }
    }
    val id =
      jdbc.queryForObject(
        """
        insert into cx.omnichannel_message
          (hospital_id, patient_id, channel, direction, thread_key, from_address, to_address, subject, body, status, provider, provider_ref, error_message, agent_id, created_by, updated_by)
        values (?, ?, ?, 'OUTBOUND', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        returning id
        """.trimIndent(),
        UUID::class.java,
        hospitalId,
        original["patient_id"],
        channel,
        original["thread_key"],
        original["to_address"],
        replyTo,
        original["subject"],
        dto.body.trim(),
        status,
        provider,
        providerRef,
        error,
        actorId,
        actorId,
        actorId,
      )!!
    return messageRow(id, hospitalId)
  }

  private fun messageRow(
    id: UUID,
    hospitalId: UUID,
  ): Map<String, Any?> =
    jdbc
      .queryForList("select * from cx.omnichannel_message where id = ? and hospital_id = ?", id, hospitalId)
      .first()
      .toMessageView()

  private fun Map<String, Any?>.toMessageView(): Map<String, Any?> =
    mapOf(
      "id" to this["id"],
      "patientId" to this["patient_id"],
      "channel" to this["channel"],
      "direction" to this["direction"],
      "threadKey" to this["thread_key"],
      "fromAddress" to this["from_address"],
      "toAddress" to this["to_address"],
      "subject" to this["subject"],
      "body" to this["body"],
      "status" to this["status"],
      "provider" to this["provider"],
      "providerRef" to this["provider_ref"],
      "errorMessage" to this["error_message"],
      "agentId" to this["agent_id"],
      "createdAt" to this["created_at"].asInstant(),
    )

  // --- Call logging / CRM ---------------------------------------------------
  @Transactional
  fun logCall(
    hospitalId: UUID,
    dto: CallLogDto,
    actorId: UUID?,
  ): Map<String, Any?> {
    val call =
      cxService.logCall(
        hospitalId = hospitalId,
        patientId = dto.patientId,
        direction = dto.direction,
        subject = dto.subject,
        callerNumber = dto.callerNumber,
        queueName = dto.queueName,
        waitSeconds = dto.waitSeconds,
        talkSeconds = dto.talkSeconds,
        disposition = dto.disposition,
        followUpAt = dto.followUpAt,
        recordingRef = dto.recordingRef,
        agentId = dto.agentId ?: actorId,
        actorId = actorId,
      )
    return interactionView(call.id!!, hospitalId)
  }

  @Transactional(readOnly = true)
  fun calls(hospitalId: UUID): List<Map<String, Any?>> =
    jdbc
      .queryForList(
        "select * from cx.contact_interaction where hospital_id = ? and channel = 'PHONE' order by created_at desc limit 200",
        hospitalId,
      ).map { it.toInteractionView() }

  @Transactional(readOnly = true)
  fun crmSummary(
    hospitalId: UUID,
    patientId: UUID,
  ): Map<String, Any?> {
    val patient = patientRecordRepository.findById(patientId).orElseThrow { IllegalArgumentException("PATIENT_NOT_FOUND") }
    if (patient.hospitalId != null && patient.hospitalId != hospitalId) throw IllegalArgumentException("PATIENT_NOT_FOUND")
    val interactions =
      jdbc
        .queryForList(
          "select * from cx.contact_interaction where hospital_id = ? and patient_id = ? order by created_at desc limit 50",
          hospitalId,
          patientId,
        ).map { it.toInteractionView() }
    val feedback =
      jdbc
        .queryForList(
          "select id, score, category, comment, status, created_at from cx.feedback where hospital_id = ? and patient_id = ? order by created_at desc limit 20",
          hospitalId,
          patientId,
        ).map {
          mapOf(
            "id" to it["id"],
            "score" to it["score"],
            "category" to it["category"],
            "comment" to it["comment"],
            "status" to it["status"],
            "createdAt" to it["created_at"].asInstant(),
          )
        }
    val appointments =
      jdbc
        .queryForList(
          "select id, scheduled_start, status, appointment_type from scheduling.appointment where hospital_id = ? and patient_id = ? order by scheduled_start desc limit 20",
          hospitalId,
          patientId,
        ).map {
          mapOf(
            "id" to it["id"],
            "scheduledStart" to it["scheduled_start"].asInstant(),
            "status" to it["status"],
            "appointmentType" to it["appointment_type"],
          )
        }
    val loyalty =
      jdbc
        .queryForList("select points, tier from portal.loyalty_account where hospital_id = ? and patient_id = ?", hospitalId, patientId)
        .firstOrNull()
        ?.let { mapOf("points" to it["points"], "tier" to it["tier"]) }
        ?: mapOf("points" to 0, "tier" to "BRONZE")
    return mapOf(
      "patient" to
        mapOf(
          "id" to patient.id,
          "mrn" to patient.mrn,
          "name" to listOfNotNull(patient.firstName, patient.lastName).joinToString(" "),
          "phone" to patient.phone,
          "email" to patient.email,
          "gender" to patient.gender,
          "dateOfBirth" to patient.dateOfBirth,
        ),
      "interactions" to interactions,
      "feedback" to feedback,
      "appointments" to appointments,
      "loyalty" to loyalty,
    )
  }

  private fun interactionView(
    id: UUID,
    hospitalId: UUID,
  ): Map<String, Any?> =
    jdbc
      .queryForList("select * from cx.contact_interaction where id = ? and hospital_id = ?", id, hospitalId)
      .first()
      .toInteractionView()

  private fun Map<String, Any?>.toInteractionView(): Map<String, Any?> =
    mapOf(
      "id" to this["id"],
      "patientId" to this["patient_id"],
      "channel" to this["channel"],
      "direction" to this["direction"],
      "subject" to this["subject"],
      "agentId" to this["agent_id"],
      "status" to this["status"],
      "resolution" to this["resolution"],
      "aiSuggestedReply" to this["ai_suggested_reply"],
      "callerNumber" to this["caller_number"],
      "queueName" to this["queue_name"],
      "waitSeconds" to this["wait_seconds"],
      "talkSeconds" to this["talk_seconds"],
      "disposition" to this["disposition"],
      "followUpAt" to this["follow_up_at"].asInstant(),
      "recordingRef" to this["recording_ref"],
      "closedAt" to this["closed_at"].asInstant(),
      "createdAt" to this["created_at"].asInstant(),
    )

  // --- Reminder / no-show reduction campaigns -------------------------------
  @Transactional(readOnly = true)
  fun campaigns(hospitalId: UUID): List<Map<String, Any?>> =
    jdbc
      .queryForList("select * from cx.campaign where hospital_id = ? order by created_at desc", hospitalId)
      .map { it.toCampaignView() }

  @Transactional
  fun createCampaign(
    hospitalId: UUID,
    dto: CampaignCreateDto,
    actorId: UUID?,
  ): Map<String, Any?> {
    val name = dto.name.trim()
    if (name.isEmpty()) throw IllegalArgumentException("CX_CAMPAIGN_NAME_REQUIRED")
    val goal = dto.goal.trim().uppercase()
    if (goal !in CAMPAIGN_GOALS) throw IllegalArgumentException("CX_CAMPAIGN_GOAL_INVALID")
    val channel = dto.channel.trim().lowercase()
    if (channel !in setOf("sms", "whatsapp", "email")) throw IllegalArgumentException("CX_CAMPAIGN_CHANNEL_INVALID")
    if (dto.daysAhead !in 1..14) throw IllegalArgumentException("CX_CAMPAIGN_DAYS_INVALID")
    val template =
      dto.templateCode
        .trim()
        .lowercase()
        .ifEmpty { "appointment_reminder" }
    val id =
      jdbc.queryForObject(
        """
        insert into cx.campaign (hospital_id, name, goal, channel, template_code, days_ahead, created_by, updated_by)
        values (?, ?, ?, ?, ?, ?, ?, ?)
        returning id
        """.trimIndent(),
        UUID::class.java,
        hospitalId,
        name.take(160),
        goal,
        channel,
        template.take(60),
        dto.daysAhead,
        actorId,
        actorId,
      )!!
    return campaign(id, hospitalId)
  }

  @Transactional
  fun launchCampaign(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): Map<String, Any?> {
    val rows = jdbc.queryForList("select * from cx.campaign where id = ? and hospital_id = ?", id, hospitalId)
    val campaign = rows.firstOrNull() ?: throw IllegalArgumentException("CX_CAMPAIGN_NOT_FOUND")
    val channel = campaign["channel"] as String
    val templateCode = campaign["template_code"] as String
    val daysAhead = (campaign["days_ahead"] as Number).toInt()
    val appointments =
      jdbc.queryForList(
        """
        select id, patient_id, scheduled_start from scheduling.appointment
        where hospital_id = ?
          and scheduled_start between now() and (now() + (?::int * interval '1 day'))
          and status not in ('cancelled', 'completed', 'no-show')
        order by scheduled_start asc
        limit 50
        """.trimIndent(),
        hospitalId,
        daysAhead,
      )
    var sent = 0
    var failed = 0
    for (appointment in appointments) {
      val appointmentId = appointment["id"] as UUID
      val patientId = appointment["patient_id"] as UUID
      val whenText = appointment["scheduled_start"].asInstant()?.toString() ?: ""
      try {
        val result =
          dispatchService.dispatch(
            NotificationDispatchDto(
              hospitalId = hospitalId,
              patientId = patientId,
              channel = channel,
              type = "campaign_reminder",
              templateCode = templateCode,
              variables =
                mapOf(
                  "appointmentTime" to whenText,
                  "appointmentId" to appointmentId.toString(),
                ),
            ),
            actorId,
          )
        if (result.status == "SENT") sent += 1 else failed += 1
      } catch (e: Exception) {
        failed += 1
      }
    }
    jdbc.update(
      """
      update cx.campaign
      set status = 'ACTIVE', sent_count = sent_count + ?, failed_count = failed_count + ?, last_run_at = now(),
          updated_at = now(), updated_by = ?, version = version + 1
      where id = ? and hospital_id = ?
      """.trimIndent(),
      sent,
      failed,
      actorId,
      id,
      hospitalId,
    )
    return mapOf(
      "campaign" to campaign(id, hospitalId),
      "attempted" to appointments.size,
      "sent" to sent,
      "failed" to failed,
    )
  }

  private fun campaign(
    id: UUID,
    hospitalId: UUID,
  ): Map<String, Any?> =
    jdbc
      .queryForList("select * from cx.campaign where id = ? and hospital_id = ?", id, hospitalId)
      .first()
      .toCampaignView()

  private fun Map<String, Any?>.toCampaignView(): Map<String, Any?> =
    mapOf(
      "id" to this["id"],
      "name" to this["name"],
      "goal" to this["goal"],
      "channel" to this["channel"],
      "templateCode" to this["template_code"],
      "daysAhead" to this["days_ahead"],
      "status" to this["status"],
      "sentCount" to this["sent_count"],
      "failedCount" to this["failed_count"],
      "lastRunAt" to this["last_run_at"].asInstant(),
      "createdAt" to this["created_at"].asInstant(),
    )

  // --- International desk workflow -----------------------------------------
  @Transactional
  fun updateIntlCaseWorkflow(
    hospitalId: UUID,
    id: UUID,
    dto: IntlCaseWorkflowDto,
    actorId: UUID?,
  ): Map<String, Any?> {
    val row =
      jdbc
        .queryForList("select * from cx.intl_case where id = ? and hospital_id = ?", id, hospitalId)
        .firstOrNull() ?: throw IllegalArgumentException("CX_INTL_NOT_FOUND")
    val status =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: (row["status"] as String)
    if (status !in setOf("OPEN", "IN_PROGRESS", "CLOSED")) throw IllegalArgumentException("CX_INTL_STATUS_INVALID")
    val visaStatus =
      dto.visaStatus
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: (row["visa_status"] as String)
    if (visaStatus !in setOf("NOT_REQUIRED", "REQUESTED", "IN_PROGRESS", "APPROVED", "REJECTED")) {
      throw IllegalArgumentException("CX_INTL_VISA_STATUS_INVALID")
    }
    val recordsStatus =
      dto.recordsStatus
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: (row["records_status"] as String)
    if (recordsStatus !in setOf("NOT_REQUESTED", "REQUESTED", "IN_PROGRESS", "SHARED")) {
      throw IllegalArgumentException("CX_INTL_RECORDS_STATUS_INVALID")
    }
    val now = Instant.now()
    val closedAt = if (status == "CLOSED") (row["closed_at"] as? Timestamp) ?: Timestamp.from(now) else row["closed_at"]
    val pickupAt =
      dto.airportPickupAt?.let { Timestamp.from(it) } ?: (row["airport_pickup_at"] as? Timestamp)
    val packageEstimate = dto.packageEstimateInr ?: (row["package_estimate_inr"] as? java.math.BigDecimal)
    val recordsSharedAt =
      if (recordsStatus == "SHARED" && row["records_shared_at"] == null) {
        Timestamp.from(now)
      } else {
        row["records_shared_at"] as? Timestamp
      }
    jdbc.update(
      """
      update cx.intl_case
      set status = ?, coordinator_id = ?, visa_support_needed = ?, visa_status = ?, visa_notes = ?,
          translator_language = ?, translator_assigned = ?, translator_contact = ?,
          airport_pickup_required = ?, airport_pickup_at = ?, airport_pickup_details = ?,
          package_estimate_needed = ?, package_estimate_inr = ?, package_notes = ?,
          records_requested = ?, records_status = ?, records_shared_at = ?, notes = ?, closed_at = ?,
          updated_at = now(), updated_by = ?, version = version + 1
      where id = ? and hospital_id = ?
      """.trimIndent(),
      status,
      dto.coordinatorId ?: row["coordinator_id"],
      dto.visaSupportNeeded ?: (row["visa_support_needed"] as Boolean),
      visaStatus,
      dto.visaNotes
        ?.trim()
        ?.take(600)
        ?.ifEmpty { null } ?: (row["visa_notes"] as? String),
      dto.translatorLanguage
        ?.trim()
        ?.take(60)
        ?.ifEmpty { null } ?: (row["translator_language"] as? String),
      dto.translatorAssigned
        ?.trim()
        ?.take(160)
        ?.ifEmpty { null } ?: (row["translator_assigned"] as? String),
      dto.translatorContact
        ?.trim()
        ?.take(120)
        ?.ifEmpty { null } ?: (row["translator_contact"] as? String),
      dto.airportPickupRequired ?: (row["airport_pickup_required"] as Boolean),
      pickupAt,
      dto.airportPickupDetails
        ?.trim()
        ?.take(400)
        ?.ifEmpty { null } ?: (row["airport_pickup_details"] as? String),
      dto.packageEstimateNeeded ?: (row["package_estimate_needed"] as Boolean),
      packageEstimate,
      dto.packageNotes
        ?.trim()
        ?.take(600)
        ?.ifEmpty { null } ?: (row["package_notes"] as? String),
      dto.recordsRequested
        ?.trim()
        ?.take(2000)
        ?.ifEmpty { null } ?: (row["records_requested"] as? String),
      recordsStatus,
      recordsSharedAt,
      dto.notes
        ?.trim()
        ?.take(600)
        ?.ifEmpty { null } ?: (row["notes"] as? String),
      closedAt,
      actorId,
      id,
      hospitalId,
    )
    return intlCaseView(id, hospitalId)
  }

  @Transactional(readOnly = true)
  fun intlCases(hospitalId: UUID): List<Map<String, Any?>> =
    jdbc
      .queryForList("select * from cx.intl_case where hospital_id = ? order by created_at desc limit 200", hospitalId)
      .map { it.toIntlCaseView() }

  private fun intlCaseView(
    id: UUID,
    hospitalId: UUID,
  ): Map<String, Any?> =
    jdbc
      .queryForList("select * from cx.intl_case where id = ? and hospital_id = ?", id, hospitalId)
      .first()
      .toIntlCaseView()

  private fun Map<String, Any?>.toIntlCaseView(): Map<String, Any?> =
    mapOf(
      "id" to this["id"],
      "hospitalId" to this["hospital_id"],
      "patientId" to this["patient_id"],
      "country" to this["country"],
      "language" to this["language"],
      "interpreterNeeded" to this["interpreter_needed"],
      "coordinatorId" to this["coordinator_id"],
      "status" to this["status"],
      "notes" to this["notes"],
      "visaSupportNeeded" to this["visa_support_needed"],
      "visaStatus" to this["visa_status"],
      "visaNotes" to this["visa_notes"],
      "translatorLanguage" to this["translator_language"],
      "translatorAssigned" to this["translator_assigned"],
      "translatorContact" to this["translator_contact"],
      "airportPickupRequired" to this["airport_pickup_required"],
      "airportPickupAt" to this["airport_pickup_at"].asInstant(),
      "airportPickupDetails" to this["airport_pickup_details"],
      "packageEstimateNeeded" to this["package_estimate_needed"],
      "packageEstimateInr" to this["package_estimate_inr"],
      "packageNotes" to this["package_notes"],
      "recordsRequested" to this["records_requested"],
      "recordsStatus" to this["records_status"],
      "recordsSharedAt" to this["records_shared_at"].asInstant(),
      "closedAt" to this["closed_at"].asInstant(),
      "createdAt" to this["created_at"].asInstant(),
      "updatedAt" to this["updated_at"].asInstant(),
    )

  // --- Helpers --------------------------------------------------------------
  private fun jsonValue(raw: Any?): JsonNode? =
    when (raw) {
      null -> {
        null
      }

      is String -> {
        runCatching { objectMapper.readTree(raw) }.getOrNull()
      }

      is JsonNode -> {
        raw
      }

      else -> {
        val text =
          runCatching { raw.javaClass.getMethod("getValue").invoke(raw) as? String }.getOrNull()
        if (text != null) {
          runCatching { objectMapper.readTree(text) }.getOrNull()
        } else {
          objectMapper.valueToTree<JsonNode>(raw)
        }
      }
    }

  private fun Any?.asInstant(): Instant? =
    when (this) {
      is Timestamp -> toInstant()
      is OffsetDateTime -> toInstant()
      is Instant -> this
      else -> null
    }
}
