package com.squamed.core.telemedicine.service

import com.squamed.core.telemedicine.domain.EsanjeevaniReferral
import com.squamed.core.telemedicine.repository.EsanjeevaniReferralRepository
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
  // Optional override of the configured eSanjeevani endpoint (sandbox or a state instance).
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
      )
  }
}

/** H3.5: eSanjeevani referrals - created, sent, accepted, completed, or cancelled, never silent. */
@Service
class EsanjeevaniService(
  private val repository: EsanjeevaniReferralRepository,
  @org.springframework.beans.factory.annotation.Value("\${squamed.esanjeevani.url:}") private val defaultUrl: String,
  private val objectMapper: com.fasterxml.jackson.databind.ObjectMapper,
) {
  private val http: java.net.http.HttpClient =
    java.net.http.HttpClient
      .newBuilder()
      .connectTimeout(java.time.Duration.ofSeconds(10))
      .build()

  /** H3.5: post the referral to eSanjeevani and record what the target answered. */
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
    val target = (endpointUrl?.takeIf { it.isNotBlank() } ?: defaultUrl).trimEnd('/')
    if (target.isBlank()) throw IllegalStateException("ESANJEEVANI_URL_NOT_CONFIGURED")
    val payload =
      objectMapper.writeValueAsString(
        mapOf(
          "referralId" to referral.id,
          "patientId" to referral.patientId,
          "specialty" to referral.specialty,
          "reason" to referral.reason,
        ),
      )
    referral.endpointUrl = target
    referral.lastAttemptAt = Instant.now()
    try {
      val request =
        java.net.http.HttpRequest
          .newBuilder(java.net.URI.create("$target/referral"))
          .timeout(java.time.Duration.ofSeconds(20))
          .header("Content-Type", "application/json")
          .POST(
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
        referral.externalRef = response.body().take(120).ifBlank { referral.externalRef }
        referral.lastAttemptDetail = "accepted (${payload.length} bytes)"
      } else {
        referral.lastAttemptDetail = "HTTP ${response.statusCode()}".take(500)
      }
    } catch (ex: Exception) {
      referral.lastAttemptDetail = "TARGET_UNREACHABLE: ${ex.message}".take(500)
    }
    referral.updatedBy = actorId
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

  companion object {
    private val STATUSES = setOf("CREATED", "SENT", "ACCEPTED", "COMPLETED", "CANCELLED")
  }
}
