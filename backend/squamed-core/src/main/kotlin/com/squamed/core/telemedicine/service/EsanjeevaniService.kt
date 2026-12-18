package com.squamed.core.telemedicine.service

import com.squamed.core.telemedicine.domain.EsanjeevaniReferral
import com.squamed.core.telemedicine.repository.EsanjeevaniReferralRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

data class EsanjeevaniCreateDto(
  val patientId: UUID? = null,
  val consultId: UUID? = null,
  val specialty: String? = null,
  val reason: String? = null,
)

data class EsanjeevaniSendDto(
  // Optional override of the configured eSanjeevani endpoint (sandbox, echo receiver or state instance).
  val endpointUrl: String? = null,
)

data class EsanjeevaniStatusDto(
  val status: String? = null,
  val externalRef: String? = null,
)

data class EsanjeevaniReferralView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val consultId: UUID?,
  val specialty: String,
  val reason: String,
  val status: String,
  val externalRef: String?,
  val referredBy: UUID?,
  val createdAt: Instant?,
  // H3.5: the last outbound attempt, so a refused send is visible.
  val endpointUrl: String? = null,
  val lastAttemptAt: Instant? = null,
  val lastAttemptStatus: Int? = null,
  val lastAttemptDetail: String? = null,
  val mode: String = "SANDBOX",
) {
  companion object {
    fun from(e: EsanjeevaniReferral) =
      EsanjeevaniReferralView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.consultId,
        e.specialty,
        e.reason,
        e.status,
        e.externalRef,
        e.referredBy,
        e.createdAt,
        e.endpointUrl,
        e.lastAttemptAt,
        e.lastAttemptStatus,
        e.lastAttemptDetail,
        e.mode,
      )
  }
}

/**
 * H3.5: eSanjeevani referrals - created, sent, accepted, completed, or cancelled, never silent.
 * Sandbox mode (default) simulates the send when no endpoint is configured and still calls a
 * configured endpoint (for example the interop echo receiver). ESANJEEVANI_MODE=live requires
 * ESANJEEVANI_URL; credentials are forwarded as X-Client-Id / X-Client-Secret when set.
 */
@Service
class EsanjeevaniService(
  private val repository: EsanjeevaniReferralRepository,
  @Value("\${squamed.esanjeevani.mode:sandbox}") private val mode: String,
  @Value("\${squamed.esanjeevani.url:}") private val defaultUrl: String,
  @Value("\${squamed.esanjeevani.client-id:}") private val clientId: String,
  @Value("\${squamed.esanjeevani.client-secret:}") private val clientSecret: String,
  private val objectMapper: com.fasterxml.jackson.databind.ObjectMapper,
) {
  private val http: java.net.http.HttpClient =
    java.net.http.HttpClient
      .newBuilder()
      .connectTimeout(java.time.Duration.ofSeconds(10))
      .build()

  private fun liveRequested(): Boolean = mode.trim().lowercase() == "live"

  @Transactional(readOnly = true)
  fun status(): Map<String, Any?> =
    mapOf(
      "mode" to if (liveRequested()) "LIVE" else "SANDBOX",
      "configuredMode" to mode.trim().uppercase().ifBlank { "SANDBOX" },
      "urlConfigured" to defaultUrl.isNotBlank(),
      "credentialsConfigured" to (clientId.isNotBlank() && clientSecret.isNotBlank()),
      "defaultUrl" to defaultUrl.ifBlank { null },
      "sandbox" to !liveRequested(),
    )

  /** H3.5: post the referral to eSanjeevani (or simulate in sandbox) and record what happened. */
  @Transactional
  fun send(
    hospitalId: UUID,
    id: UUID,
    endpointUrl: String?,
    actorId: UUID?,
  ): EsanjeevaniReferralView {
    val referral =
      repository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ESANJEEVANI_REFERRAL_NOT_FOUND")
    if (referral.status == "COMPLETED" || referral.status == "CANCELLED") throw IllegalStateException("ESANJEEVANI_REFERRAL_CLOSED")
    val live = liveRequested()
    if (live && defaultUrl.isBlank() && endpointUrl.isNullOrBlank()) {
      throw IllegalStateException("ESANJEEVANI_LIVE_NOT_CONFIGURED")
    }
    val target = (endpointUrl?.trim()?.ifEmpty { null } ?: defaultUrl.trim()).trimEnd('/')
    val payload =
      objectMapper.writeValueAsString(
        mapOf(
          "referralId" to referral.id,
          "patientId" to referral.patientId,
          "specialty" to referral.specialty,
          "reason" to referral.reason,
        ),
      )
    referral.mode = if (live) "LIVE" else "SANDBOX"
    referral.lastAttemptAt = Instant.now()
    referral.updatedBy = actorId
    if (target.isBlank()) {
      referral.endpointUrl = "sandbox://esanjeevani"
      referral.lastAttemptStatus = 200
      referral.status = "SENT"
      referral.externalRef = "ESNJ-SBX-" + (referral.id?.toString() ?: UUID.randomUUID().toString()).take(8).uppercase()
      referral.lastAttemptDetail = "SANDBOX: referral accepted (${payload.length} bytes)"
      return EsanjeevaniReferralView.from(repository.save(referral))
    }
    referral.endpointUrl = target
    try {
      val request =
        java.net.http.HttpRequest
          .newBuilder(java.net.URI.create("$target/referral"))
          .timeout(java.time.Duration.ofSeconds(20))
          .header("Content-Type", "application/json")
          .apply {
            if (clientId.isNotBlank()) header("X-Client-Id", clientId)
            if (clientSecret.isNotBlank()) header("X-Client-Secret", clientSecret)
          }.POST(
            java.net.http.HttpRequest.BodyPublishers
              .ofString(payload),
          ).build()
      val response =
        http.send(
          request,
          java.net.http.HttpResponse.BodyHandlers
            .ofString(),
        )
      referral.lastAttemptStatus = response.statusCode()
      if (response.statusCode() in 200..299) {
        referral.status = "SENT"
        referral.externalRef = externalRefFrom(response.body()) ?: referral.externalRef
        referral.lastAttemptDetail = "accepted (${payload.length} bytes)"
      } else {
        referral.lastAttemptDetail = "HTTP ${response.statusCode()}".take(500)
      }
    } catch (ex: Exception) {
      referral.lastAttemptDetail = "TARGET_UNREACHABLE: ${ex.message}".take(500)
    }
    return EsanjeevaniReferralView.from(repository.save(referral))
  }

  @Transactional
  fun create(
    hospitalId: UUID,
    dto: EsanjeevaniCreateDto,
    actorId: UUID?,
  ): EsanjeevaniReferralView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("ESANJEEVANI_PATIENT_REQUIRED")
    val specialty = dto.specialty?.trim()
    if (specialty.isNullOrEmpty()) throw IllegalArgumentException("ESANJEEVANI_SPECIALTY_REQUIRED")
    val reason = dto.reason?.trim()
    if (reason.isNullOrEmpty()) throw IllegalArgumentException("ESANJEEVANI_REASON_REQUIRED")
    val saved =
      repository.save(
        EsanjeevaniReferral(
          hospitalId = hospitalId,
          patientId = patientId,
          consultId = dto.consultId,
          specialty = specialty,
          reason = reason,
          referredBy = actorId,
          mode = if (liveRequested()) "LIVE" else "SANDBOX",
        ).also { it.createdBy = actorId },
      )
    return EsanjeevaniReferralView.from(saved)
  }

  @Transactional(readOnly = true)
  fun list(hospitalId: UUID?): List<EsanjeevaniReferralView> = repository.findAllForHospital(hospitalId).map(EsanjeevaniReferralView::from)

  @Transactional
  fun updateStatus(
    hospitalId: UUID,
    id: UUID,
    dto: EsanjeevaniStatusDto,
    actorId: UUID?,
  ): EsanjeevaniReferralView {
    val referral =
      repository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ESANJEEVANI_REFERRAL_NOT_FOUND")
    val status = (dto.status ?: "").uppercase()
    if (status !in STATUSES) throw IllegalArgumentException("ESANJEEVANI_STATUS_INVALID")
    if (referral.status == "COMPLETED" || referral.status == "CANCELLED") {
      throw IllegalStateException("ESANJEEVANI_REFERRAL_CLOSED")
    }
    referral.status = status
    dto.externalRef?.let { referral.externalRef = it.trim().ifEmpty { null } }
    referral.updatedBy = actorId
    return EsanjeevaniReferralView.from(repository.save(referral))
  }

  private fun externalRefFrom(body: String): String? {
    val parsed =
      runCatching {
        val root = objectMapper.readTree(body)
        listOf("referralId", "externalRef", "id")
          .mapNotNull { field -> root.path(field).asText("").ifBlank { null } }
          .firstOrNull()
      }.getOrNull()
    return (parsed ?: body.take(120).ifBlank { null })?.take(120)
  }

  companion object {
    private val STATUSES = setOf("CREATED", "SENT", "ACCEPTED", "COMPLETED", "CANCELLED")
  }
}
