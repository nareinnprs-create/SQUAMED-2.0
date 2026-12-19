package com.squamed.core.abdm.service

import com.squamed.core.abdm.domain.ConsentPush
import com.squamed.core.abdm.repository.ConsentArtefactRepository
import com.squamed.core.abdm.repository.ConsentPushRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.time.Instant
import java.util.UUID

data class ConsentCallbackDto(
  val requestId: String,
  val status: String,
  val consentArtefactId: String? = null,
  val expiresAt: Instant? = null,
  val note: String? = null,
)

data class ConsentPushView(
  val id: UUID?,
  val consentId: UUID,
  val targetUrl: String,
  val httpStatus: Int?,
  val ok: Boolean,
  val detail: String?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(e: ConsentPush) = ConsentPushView(e.id, e.consentId, e.targetUrl, e.httpStatus, e.ok, e.detail, e.createdAt)
  }
}

/**
 * H3.3 gateway-facing half: the HIP receives the gateway's consent callback and, once granted, pushes
 * the care-context bundle to the HIU that asked for it. Both directions record what happened, so a
 * refused push is visible rather than assumed. Without a configured HIU URL a sandbox push is
 * simulated and recorded; the ABDM registration itself is external.
 */
@Service
class AbdmGatewayService(
  private val consentRepository: ConsentArtefactRepository,
  private val pushRepository: ConsentPushRepository,
  private val abdmService: AbdmService,
  private val config: AbdmConfig,
  private val objectMapper: com.fasterxml.jackson.databind.ObjectMapper,
  private val exchangeService: AbdmExchangeService,
) {
  private val http: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()

  /** The gateway's answer to a consent request. Idempotent: the same callback twice is harmless. */
  @Transactional
  fun callback(
    hospitalId: UUID,
    dto: ConsentCallbackDto,
    actorId: UUID?,
  ): Map<String, Any?> {
    val artefact =
      consentRepository.findByRequestId(dto.requestId)
        ?: throw IllegalArgumentException("ABDM_CONSENT_NOT_FOUND")
    if (artefact.hospitalId != hospitalId) throw IllegalArgumentException("TENANT_FORBIDDEN")
    val status = dto.status.uppercase()
    if (status !in setOf("GRANTED", "DENIED", "REVOKED", "EXPIRED")) throw IllegalArgumentException("ABDM_CALLBACK_STATUS_INVALID")
    if (artefact.status == status) {
      return mapOf("requestId" to artefact.requestId, "status" to artefact.status, "applied" to false)
    }
    artefact.status = status
    artefact.decidedAt = Instant.now()
    artefact.expiresAt = dto.expiresAt ?: artefact.expiresAt
    artefact.decisionNote = dto.note ?: artefact.decisionNote
    artefact.consentArtefactId = dto.consentArtefactId?.trim()?.ifEmpty { null } ?: artefact.consentArtefactId
    artefact.updatedBy = actorId
    consentRepository.save(artefact)
    exchangeService.record(
      hospitalId = hospitalId,
      artefactId = artefact.id,
      direction = "INBOUND",
      action = "CONSENT_CALLBACK",
      payload = mapOf("requestId" to artefact.requestId, "status" to artefact.status, "consentArtefactId" to artefact.consentArtefactId),
      status = "RECEIVED",
      detail = dto.note,
      actorId = actorId,
    )
    return mapOf(
      "requestId" to artefact.requestId,
      "status" to artefact.status,
      "consentArtefactId" to (dto.consentArtefactId ?: artefact.consentArtefactId),
      "applied" to true,
    )
  }

  /** Push the consented bundle to the HIU that asked. The outcome is recorded either way. */
  @Transactional
  fun push(
    hospitalId: UUID,
    consentId: UUID,
    actorId: UUID?,
  ): ConsentPushView {
    val artefact =
      consentRepository.findByIdAndHospitalId(consentId, hospitalId)
        ?: throw IllegalArgumentException("ABDM_CONSENT_NOT_FOUND")
    if (artefact.status != "GRANTED") throw IllegalStateException("ABDM_CONSENT_NOT_GRANTED")
    val target = (artefact.requesterUrl?.takeIf { it.isNotBlank() } ?: config.defaultHiuUrl).trimEnd('/')
    val bundle = abdmService.careContext(hospitalId, consentId)
    val payload = objectMapper.writeValueAsString(bundle)
    val record =
      ConsentPush(
        hospitalId = hospitalId,
        consentId = consentId,
        targetUrl = target.ifBlank { "sandbox://hiu" },
      ).also { it.createdBy = actorId }
    if (target.isBlank()) {
      if (config.isLive()) throw IllegalStateException("ABDM_HIU_URL_NOT_CONFIGURED")
      record.httpStatus = 200
      record.ok = true
      record.detail = "SANDBOX: bundle accepted (${payload.length} bytes)"
      return ConsentPushView.from(pushRepository.save(record))
    }
    try {
      val request =
        HttpRequest
          .newBuilder(URI.create("$target/data-transfer"))
          .timeout(Duration.ofSeconds(20))
          .header("Content-Type", "application/fhir+json")
          .POST(HttpRequest.BodyPublishers.ofString(payload))
          .build()
      val response = http.send(request, HttpResponse.BodyHandlers.ofString())
      record.httpStatus = response.statusCode()
      record.ok = response.statusCode() in 200..299
      record.detail = if (record.ok) "bundle accepted (${payload.length} bytes)" else "HTTP ${response.statusCode()}"
    } catch (ex: Exception) {
      record.detail = "TARGET_UNREACHABLE: ${ex.message}".take(500)
    }
    val saved = pushRepository.save(record)
    exchangeService.record(
      hospitalId = hospitalId,
      artefactId = consentId,
      direction = "OUTBOUND",
      action = "DATA_TRANSFER",
      payload = mapOf("consentId" to consentId.toString(), "targetUrl" to record.targetUrl),
      status = if (saved.ok) "SUBMITTED" else "FAILED",
      detail = saved.detail,
      actorId = actorId,
    )
    return ConsentPushView.from(saved)
  }

  @Transactional(readOnly = true)
  fun pushes(hospitalId: UUID?): List<ConsentPushView> = pushRepository.findAllForHospital(hospitalId).map(ConsentPushView::from)
}
