package com.squamed.core.notification.service

import com.squamed.core.consent.service.ConsentService
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.hospitalconfig.service.ConfigDocumentService
import com.squamed.core.notification.api.NotificationDispatchDto
import com.squamed.core.notification.api.NotificationRequestView
import com.squamed.core.notification.api.ProviderTestDto
import com.squamed.core.notification.domain.Notification
import com.squamed.core.notification.domain.NotificationRequest
import com.squamed.core.notification.repository.NotificationRepository
import com.squamed.core.notification.repository.NotificationRequestRepository
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.slf4j.LoggerFactory
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

/**
 * Outbound dispatch (chunk-00 item 12): template render -> per-channel consent check -> DND hours
 * gate -> provider adapter, with every attempt recorded in `notifications.notification_request`.
 * Unconfigured providers run in sandbox mode (provider=sandbox), and failed sends retry with
 * exponential backoff.
 */
@Service
class NotificationDispatchService(
  private val requestRepository: NotificationRequestRepository,
  private val notificationRepository: NotificationRepository,
  private val consentService: ConsentService,
  private val configDocumentService: ConfigDocumentService,
  private val providerService: NotificationProviderService,
  private val templateService: NotificationTemplateService,
  private val patientRecordRepository: PatientRecordRepository,
  private val hospitalRepository: HospitalRepository,
  private val preferenceService: NotificationPreferenceService,
  private val jdbc: JdbcTemplate,
) {
  private val logger = LoggerFactory.getLogger(javaClass)

  companion object {
    private const val SENT = "SENT"
    private const val FAILED = "FAILED"
    private const val BLOCKED_NO_CONSENT = "BLOCKED_NO_CONSENT"
    private const val BLOCKED_PREFERENCE = "BLOCKED_PREFERENCE"
    private const val DEFERRED_DND = "DEFERRED_DND"
    private const val SKIPPED_PROVIDER_DISABLED = "SKIPPED_PROVIDER_DISABLED"
  }

  @Transactional
  fun dispatch(
    dto: NotificationDispatchDto,
    actorId: UUID?,
  ): NotificationRequestView {
    val channel = dto.channel?.lowercase() ?: throw IllegalArgumentException("NOTIFICATION_CHANNEL_REQUIRED")
    if (channel !in NotificationRequest.OUTBOUND_CHANNELS) {
      throw IllegalArgumentException("NOTIFICATION_INVALID_CHANNEL: $channel")
    }
    val patient = dto.patientId?.let { patientRecordRepository.findById(it).orElse(null) }
    val hospitalId = dto.hospitalId ?: patient?.hospitalId

    var title = dto.title
    var body = dto.body
    val templateCode =
      dto.templateCode
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null }
    if (templateCode != null) {
      val variables = linkedMapOf<String, String>()
      dto.variables?.forEach { (key, value) -> variables[key] = value }
      patient?.let { p ->
        variables.putIfAbsent("patientName", patientName(p))
        variables.putIfAbsent("mrn", p.mrn)
      }
      hospitalId?.let { hid ->
        hospitalRepository.findById(hid).orElse(null)?.let { hospital -> variables.putIfAbsent("hospitalName", hospital.name) }
      }
      val rendered = templateService.render(hospitalId, templateCode, variables)
      if (title.isNullOrBlank()) title = rendered.title
      if (body.isNullOrBlank()) body = rendered.body
    }
    val finalTitle = title?.takeIf { it.isNotBlank() } ?: throw IllegalArgumentException("NOTIFICATION_TITLE_REQUIRED")
    val category = dto.type?.trim()?.ifEmpty { null } ?: templateCode ?: "all"
    if (!preferenceService.allowed(hospitalId, dto.patientId, dto.recipientId, channel, category)) {
      return record(
        dto = dto,
        hospitalId = hospitalId,
        actorId = actorId,
        channel = channel,
        title = finalTitle,
        body = body,
        status = BLOCKED_PREFERENCE,
        errorMessage = "recipient preference disabled for $channel/$category",
        templateCode = templateCode,
      )
    }

    if (channel == "in_app") {
      val recipientId = dto.recipientId ?: throw IllegalArgumentException("NOTIFICATION_RECIPIENT_REQUIRED")
      notificationRepository.save(
        Notification(
          hospitalId = hospitalId,
          recipientId = recipientId,
          channel = "in_app",
          type = dto.type ?: templateCode ?: "general",
          title = finalTitle,
          body = body,
          payload = dto.payload,
          deliveredAt = Instant.now(),
        ),
      )
      return record(
        dto = dto,
        hospitalId = hospitalId,
        actorId = actorId,
        channel = channel,
        title = finalTitle,
        body = body,
        status = SENT,
        providerRef = "in_app",
        provider = "in_app",
        patientId = dto.patientId,
        recipientId = recipientId,
        templateCode = templateCode,
      )
    }

    // Outbound patient channels: the consent gate is the named chunk item 12 requirement.
    val patientId = dto.patientId ?: throw IllegalArgumentException("NOTIFICATION_PATIENT_REQUIRED")
    val allowed = consentService.channelAllowed(patientId, channel, hospitalId)
    if (!allowed) {
      return record(
        dto = dto,
        hospitalId = hospitalId,
        actorId = actorId,
        channel = channel,
        title = finalTitle,
        body = body,
        status = BLOCKED_NO_CONSENT,
        templateCode = templateCode,
      )
    }
    if (inDndWindow(hospitalId, Instant.now())) {
      return record(
        dto = dto,
        hospitalId = hospitalId,
        actorId = actorId,
        channel = channel,
        title = finalTitle,
        body = body,
        status = DEFERRED_DND,
        templateCode = templateCode,
      )
    }

    if (channel == "push" && dto.recipientAddress.isNullOrBlank()) {
      val endpoints = pushEndpoints(hospitalId, patientId, dto.recipientId)
      if (endpoints.isEmpty()) throw IllegalArgumentException("NOTIFICATION_RECIPIENT_ADDRESS_REQUIRED")
      val now = Instant.now()
      val errors = mutableListOf<String>()
      var attempts = 0
      var outcome: ProviderSendOutcome? = null
      for (endpoint in endpoints) {
        attempts += 1
        val attempt = providerService.send(hospitalId, channel, endpoint, finalTitle, body ?: "")
        if (attempt.status == "SENT" || attempt.status == "SKIPPED_PROVIDER_DISABLED") {
          outcome = attempt
          break
        }
        errors += "${attempt.provider}: ${attempt.error}"
      }
      val finalOutcome = outcome ?: ProviderSendOutcome("FAILED", "push", null, errors.joinToString("; ").take(1000))
      val status = if (finalOutcome.status == "SKIPPED_PROVIDER_DISABLED") SKIPPED_PROVIDER_DISABLED else finalOutcome.status
      return record(
        dto = dto.copy(recipientAddress = endpoints.first().take(255)),
        hospitalId = hospitalId,
        actorId = actorId,
        channel = channel,
        title = finalTitle,
        body = body,
        status = status,
        providerRef = finalOutcome.providerRef,
        provider = finalOutcome.provider,
        errorMessage = finalOutcome.error,
        templateCode = templateCode,
        attemptCount = attempts,
        lastAttemptAt = now,
        nextAttemptAt = if (status == FAILED) now.plusSeconds(backoffSeconds(attempts)) else null,
      )
    }
    val address =
      dto.recipientAddress?.trim()?.ifEmpty { null }
        ?: patient?.let { resolveAddress(it, channel) }
        ?: throw IllegalArgumentException("NOTIFICATION_RECIPIENT_ADDRESS_REQUIRED")
    val outcome = providerService.send(hospitalId, channel, address, finalTitle, body ?: "")
    val status = if (outcome.status == "SKIPPED_PROVIDER_DISABLED") SKIPPED_PROVIDER_DISABLED else outcome.status
    return record(
      dto = dto.copy(recipientAddress = address),
      hospitalId = hospitalId,
      actorId = actorId,
      channel = channel,
      title = finalTitle,
      body = body,
      status = status,
      providerRef = outcome.providerRef,
      provider = outcome.provider,
      errorMessage = outcome.error,
      templateCode = templateCode,
      attemptCount = 1,
      lastAttemptAt = Instant.now(),
      nextAttemptAt = if (status == FAILED) Instant.now().plusSeconds(backoffSeconds(1)) else null,
    )
  }

  @Transactional
  fun testProvider(
    hospitalId: UUID,
    channel: String,
    dto: ProviderTestDto,
    actorId: UUID?,
  ): NotificationRequestView {
    val ch = channel.lowercase()
    if (ch !in NotificationProviderService.CHANNELS) throw IllegalArgumentException("NOTIFICATION_INVALID_CHANNEL: $channel")
    val to = dto.to?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("NOTIFICATION_RECIPIENT_ADDRESS_REQUIRED")
    val subject = dto.subject?.trim()?.ifEmpty { null } ?: "SQUAMED provider test"
    val body = dto.body?.trim()?.ifEmpty { null } ?: "This is a test notification from SQUAMED."
    val outcome = providerService.send(hospitalId, ch, to, subject, body)
    val status = if (outcome.status == "SKIPPED_PROVIDER_DISABLED") SKIPPED_PROVIDER_DISABLED else outcome.status
    val now = Instant.now()
    val saved =
      requestRepository.save(
        NotificationRequest(
          hospitalId = hospitalId,
          recipientAddress = to,
          channel = ch,
          type = "provider_test",
          title = subject,
          body = body,
          status = status,
          providerRef = outcome.providerRef,
          errorMessage = outcome.error,
          requestedBy = actorId,
          provider = outcome.provider,
          attemptCount = 1,
          lastAttemptAt = now,
          nextAttemptAt = if (status == FAILED) now.plusSeconds(backoffSeconds(1)) else null,
        ).also { it.createdBy = actorId },
      )
    return NotificationRequestView.from(saved)
  }

  @Transactional(readOnly = true)
  fun listRequests(
    patientId: UUID?,
    hospitalId: UUID?,
  ): List<NotificationRequestView> = requestRepository.findRequests(patientId, hospitalId).map { NotificationRequestView.from(it) }

  @Transactional
  fun retry(
    hospitalId: UUID?,
    id: UUID,
    actorId: UUID?,
  ): NotificationRequestView {
    val request =
      (if (hospitalId != null) requestRepository.findByIdAndHospitalId(id, hospitalId) else requestRepository.findById(id).orElse(null))
        ?: throw IllegalArgumentException("NOTIFICATION_NOT_FOUND")
    if (request.status == SENT) throw IllegalStateException("NOTIFICATION_ALREADY_SENT")
    val now = Instant.now()
    request.attemptCount += 1
    request.lastAttemptAt = now
    request.updatedBy = actorId
    if (request.channel == "in_app") {
      request.status = SENT
      request.provider = "in_app"
      request.providerRef = "in_app"
      request.errorMessage = null
      request.nextAttemptAt = null
      return NotificationRequestView.from(requestRepository.save(request))
    }
    val patientId = request.patientId
    val hid = request.hospitalId ?: hospitalId
    if (patientId != null && !consentService.channelAllowed(patientId, request.channel, hid)) {
      request.status = BLOCKED_NO_CONSENT
      request.errorMessage = "consent not granted"
      request.nextAttemptAt = null
      return NotificationRequestView.from(requestRepository.save(request))
    }
    val category = request.type.ifBlank { request.templateCode ?: "all" }
    if (!preferenceService.allowed(hid, patientId, request.recipientId, request.channel, category)) {
      request.status = BLOCKED_PREFERENCE
      request.errorMessage = "recipient preference disabled for ${request.channel}/$category"
      request.nextAttemptAt = null
      return NotificationRequestView.from(requestRepository.save(request))
    }
    val address =
      request.recipientAddress?.trim()?.ifEmpty { null }
        ?: patientId?.let { patientRecordRepository.findById(it).orElse(null) }?.let { resolveAddress(it, request.channel) }
    if (address == null) {
      request.status = FAILED
      request.errorMessage = "NOTIFICATION_RECIPIENT_ADDRESS_REQUIRED"
      request.nextAttemptAt = if (request.attemptCount < request.maxAttempts) now.plusSeconds(backoffSeconds(request.attemptCount)) else null
      return NotificationRequestView.from(requestRepository.save(request))
    }
    val outcome = providerService.send(hid, request.channel, address, request.title, request.body ?: "")
    request.recipientAddress = address
    request.provider = outcome.provider
    request.providerRef = outcome.providerRef
    request.errorMessage = outcome.error
    request.status = if (outcome.status == "SKIPPED_PROVIDER_DISABLED") SKIPPED_PROVIDER_DISABLED else outcome.status
    request.nextAttemptAt =
      if (request.status == FAILED && request.attemptCount < request.maxAttempts) {
        now.plusSeconds(backoffSeconds(request.attemptCount))
      } else {
        null
      }
    return NotificationRequestView.from(requestRepository.save(request))
  }

  /** Called by the scheduled retry job: retries due FAILED rows until maxAttempts. */
  @Transactional
  fun retryDue(): Int {
    val due =
      requestRepository
        .findByStatusAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(FAILED, Instant.now())
        .filter { it.attemptCount < it.maxAttempts }
        .take(50)
    var attempted = 0
    for (row in due) {
      val id = row.id ?: continue
      try {
        retry(row.hospitalId, id, null)
        attempted++
      } catch (e: Exception) {
        logger.warn("Notification retry failed for request {}: {}", id, e.message)
      }
    }
    return attempted
  }

  /** DND hours from the hospital's `dnd-hours` config doc; disabled/absent = never defer. */
  private fun inDndWindow(
    hospitalId: UUID?,
    now: Instant,
  ): Boolean {
    if (hospitalId == null) return false
    val config = configDocumentService.latest(hospitalId, "dnd-hours")?.content ?: return false
    if (!config.path("enabled").asBoolean(false)) return false
    val start = config.path("startHour").asInt(-1)
    val end = config.path("endHour").asInt(-1)
    if (start < 0 || end < 0) return false
    val bypass = config.path("emergencyBypass").asBoolean(false)
    if (bypass) return false
    val hour = now.atZone(java.time.ZoneOffset.UTC).hour
    return if (start == end) {
      true
    } else if (start < end) {
      hour in start until end
    } else {
      hour >= start || hour < end // window wraps midnight
    }
  }

  private fun pushEndpoints(
    hospitalId: UUID?,
    patientId: UUID?,
    recipientId: UUID?,
  ): List<String> =
    jdbc
      .queryForList(
        """
        select s.endpoint
        from portal.push_subscription s
        left join portal.patient_account a on a.user_id = s.user_id
        where s.active = true
          and (
            (cast(? as uuid) is not null and s.user_id = ?)
            or (
              cast(? as uuid) is not null
              and a.patient_id = ?
              and (cast(? as uuid) is null or a.hospital_id = ?)
            )
          )
        order by coalesce(s.last_seen_at, s.created_at) desc
        limit 10
        """.trimIndent(),
        recipientId,
        recipientId,
        patientId,
        patientId,
        hospitalId,
        hospitalId,
      ).mapNotNull { it["endpoint"]?.toString()?.takeIf { endpoint -> endpoint.isNotBlank() } }

  private fun resolveAddress(
    patient: PatientRecord,
    channel: String,
  ): String? =
    when (channel) {
      "email" -> patient.email?.trim()?.ifEmpty { null }
      "sms", "whatsapp" -> patient.phone?.trim()?.ifEmpty { null } ?: patient.alternatePhone?.trim()?.ifEmpty { null }
      else -> null
    }

  private fun patientName(patient: PatientRecord): String =
    listOfNotNull(patient.firstName, patient.lastName).filter { it.isNotBlank() }.joinToString(" ").ifBlank { patient.mrn }

  private fun backoffSeconds(attempt: Int): Long {
    val exponent = (attempt - 1).coerceIn(0, 7)
    return minOf(3600L, 30L * (1L shl exponent))
  }

  private fun record(
    dto: NotificationDispatchDto,
    hospitalId: UUID?,
    actorId: UUID?,
    channel: String,
    title: String,
    body: String?,
    status: String,
    providerRef: String? = null,
    provider: String? = null,
    patientId: UUID? = null,
    recipientId: UUID? = null,
    errorMessage: String? = null,
    templateCode: String? = null,
    attemptCount: Int = 0,
    lastAttemptAt: Instant? = null,
    nextAttemptAt: Instant? = null,
  ): NotificationRequestView =
    NotificationRequestView.from(
      requestRepository.save(
        NotificationRequest(
          hospitalId = hospitalId,
          patientId = patientId ?: dto.patientId,
          recipientId = recipientId ?: dto.recipientId,
          recipientAddress = dto.recipientAddress,
          channel = channel,
          type = dto.type ?: templateCode ?: "general",
          title = title,
          body = body,
          status = status,
          providerRef = providerRef,
          errorMessage = errorMessage,
          requestedBy = actorId,
          templateCode = templateCode,
          provider = provider,
          attemptCount = attemptCount,
          lastAttemptAt = lastAttemptAt,
          nextAttemptAt = nextAttemptAt,
          payload = dto.payload,
        ).also { it.createdBy = actorId },
      ),
    )
}
