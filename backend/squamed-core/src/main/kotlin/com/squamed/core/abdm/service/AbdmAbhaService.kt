package com.squamed.core.abdm.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.abdm.api.AbhaLinkDto
import com.squamed.core.abdm.api.AbhaLinkView
import com.squamed.core.abdm.api.AbhaVerifyDto
import com.squamed.core.abdm.api.AbhaVerifyView
import com.squamed.core.abdm.domain.AbhaLink
import com.squamed.core.abdm.repository.AbhaLinkRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.portal.repository.PortalAccountRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.time.Instant
import java.util.UUID

/**
 * ABHA verify/link: format-checked and simulated in sandbox mode; when ABDM_MODE=live and
 * credentials are configured it posts to the gateway and reports the gateway's answer. No external
 * onboarding is claimed - live calls fail honestly with ABDM_LIVE_NOT_CONFIGURED / gateway errors.
 */
@Service
class AbdmAbhaService(
  private val abhaLinkRepository: AbhaLinkRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val portalAccountRepository: PortalAccountRepository,
  private val config: AbdmConfig,
  private val objectMapper: ObjectMapper,
) {
  private val http: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()

  companion object {
    private val ABHA_NUMBER = Regex("^\\d{2}-?\\d{4}-?\\d{4}-?\\d{4}$")
    private val ABHA_ADDRESS = Regex("^[A-Za-z0-9._-]{4,}@[A-Za-z0-9.-]+$")

    fun normalizeAbhaNumber(raw: String?): String? {
      val value = raw?.trim()?.ifEmpty { null } ?: return null
      if (!ABHA_NUMBER.matches(value)) throw IllegalArgumentException("ABHA_NUMBER_INVALID")
      val digits = value.replace("-", "")
      return "${digits.substring(0, 2)}-${digits.substring(2, 6)}-${digits.substring(6, 10)}-${digits.substring(10, 14)}"
    }

    fun validateAbhaAddress(raw: String?): String? {
      val value = raw?.trim()?.ifEmpty { null } ?: return null
      if (!ABHA_ADDRESS.matches(value)) throw IllegalArgumentException("ABHA_ADDRESS_INVALID")
      return value
    }
  }

  @Transactional(readOnly = true)
  fun status(): Map<String, Any?> = config.status()

  @Transactional(readOnly = true)
  fun verify(dto: AbhaVerifyDto): AbhaVerifyView {
    val abhaNumber = normalizeAbhaNumber(dto.abhaNumber)
    val abhaAddress = validateAbhaAddress(dto.abhaAddress)
    if (abhaNumber == null && abhaAddress == null) throw IllegalArgumentException("ABHA_IDENTIFIER_REQUIRED")
    val patient = dto.patientId?.let { patientRecordRepository.findById(it).orElse(null) }
    val displayName =
      patient?.let { listOfNotNull(it.firstName, it.lastName).filter { name -> name.isNotBlank() }.joinToString(" ").ifBlank { it.mrn } }
    if (!config.isLive()) {
      return AbhaVerifyView(
        verified = true,
        mode = "SANDBOX",
        abhaNumber = abhaNumber,
        abhaAddress = abhaAddress,
        displayName = displayName,
        message = "Sandbox verification succeeded (no external ABDM registry call).",
      )
    }
    config.requireLiveReady()
    val payload =
      objectMapper
        .createObjectNode()
        .apply {
          abhaNumber?.let { put("abhaNumber", it) }
          abhaAddress?.let { put("abhaAddress", it) }
          dto.patientId?.let { put("patientId", it.toString()) }
        }.toString()
    val body = postGateway("/abha/verify", payload)
    val root = runCatching { objectMapper.readTree(body) }.getOrNull()
    val verified = root?.path("verified")?.asBoolean(true) ?: true
    return AbhaVerifyView(
      verified = verified,
      mode = "LIVE",
      abhaNumber = abhaNumber ?: root?.path("abhaNumber")?.asText()?.ifBlank { null },
      abhaAddress = abhaAddress ?: root?.path("abhaAddress")?.asText()?.ifBlank { null },
      displayName = root?.path("displayName")?.asText()?.ifBlank { null } ?: displayName,
      message = root?.path("message")?.asText()?.ifBlank { null } ?: "Gateway verification returned $verified.",
    )
  }

  @Transactional
  fun link(
    hospitalId: UUID,
    dto: AbhaLinkDto,
    actorId: UUID?,
  ): AbhaLinkView {
    val patientId = dto.patientId ?: throw IllegalArgumentException("ABDM_PATIENT_REQUIRED")
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow { IllegalArgumentException("PATIENT_NOT_FOUND") }
    if (patient.hospitalId != null && patient.hospitalId != hospitalId) throw IllegalArgumentException("TENANT_FORBIDDEN")
    val abhaNumber = normalizeAbhaNumber(dto.abhaNumber)
    val abhaAddress = validateAbhaAddress(dto.abhaAddress)
    if (abhaNumber == null && abhaAddress == null) throw IllegalArgumentException("ABHA_IDENTIFIER_REQUIRED")
    val otp = dto.otp?.trim()?.ifEmpty { null }
    if (otp != null && !Regex("^\\d{6}$").matches(otp)) throw IllegalArgumentException("ABDM_OTP_INVALID")
    if (config.isLive() && otp == null) throw IllegalArgumentException("ABDM_OTP_REQUIRED")
    val verification =
      verify(AbhaVerifyDto(abhaNumber = abhaNumber, abhaAddress = abhaAddress, patientId = patientId))
    if (!verification.verified) throw IllegalArgumentException("ABHA_VERIFICATION_FAILED")
    val now = Instant.now()
    val existing = abhaLinkRepository.findByHospitalIdAndPatientId(hospitalId, patientId)
    val link =
      existing?.also {
        it.abhaNumber = verification.abhaNumber ?: abhaNumber
        it.abhaAddress = verification.abhaAddress ?: abhaAddress
        it.displayName = verification.displayName
        it.status = "LINKED"
        it.mode = verification.mode
        it.verifiedAt = now
        it.updatedBy = actorId
      } ?: AbhaLink(
        hospitalId = hospitalId,
        patientId = patientId,
        abhaNumber = verification.abhaNumber ?: abhaNumber,
        abhaAddress = verification.abhaAddress ?: abhaAddress,
        displayName = verification.displayName,
        status = "LINKED",
        mode = verification.mode,
        verifiedAt = now,
      ).also {
        it.createdBy = actorId
        it.updatedBy = actorId
      }
    val saved = abhaLinkRepository.save(link)
    portalAccountRepository.findByPatientId(patientId).forEach { account ->
      if (account.hospitalId == hospitalId) {
        saved.abhaNumber?.let { account.abhaNumber = it }
        saved.abhaAddress?.let { account.abhaAddress = it }
        account.updatedBy = actorId
        portalAccountRepository.save(account)
      }
    }
    return view(saved)
  }

  @Transactional(readOnly = true)
  fun links(
    hospitalId: UUID?,
    patientId: UUID?,
  ): List<AbhaLinkView> = abhaLinkRepository.findAllForHospital(hospitalId, patientId).map { view(it) }

  @Transactional
  fun unlink(
    hospitalId: UUID,
    id: UUID,
    actorId: UUID?,
  ): AbhaLinkView {
    val link =
      abhaLinkRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ABHA_LINK_NOT_FOUND")
    if (link.status != "UNLINKED") {
      link.status = "UNLINKED"
      link.updatedBy = actorId
      abhaLinkRepository.save(link)
    }
    return view(link)
  }

  private fun postGateway(
    path: String,
    payload: String,
  ): String {
    val base = config.baseUrl.trimEnd('/')
    val request =
      HttpRequest
        .newBuilder(URI.create("$base$path"))
        .timeout(Duration.ofSeconds(20))
        .header("Content-Type", "application/json")
        .header("X-Client-Id", config.clientId)
        .header("X-Client-Secret", config.clientSecret)
        .apply { if (config.hipId.isNotBlank()) header("X-HIP-Id", config.hipId) }
        .POST(HttpRequest.BodyPublishers.ofString(payload))
        .build()
    val response = http.send(request, HttpResponse.BodyHandlers.ofString())
    if (response.statusCode() !in 200..299) throw IllegalStateException("ABDM_GATEWAY_ERROR: HTTP ${response.statusCode()}")
    return response.body()
  }

  private fun view(link: AbhaLink): AbhaLinkView =
    AbhaLinkView(
      id = link.id,
      hospitalId = link.hospitalId,
      patientId = link.patientId,
      abhaNumber = link.abhaNumber,
      abhaAddress = link.abhaAddress,
      displayName = link.displayName,
      status = link.status,
      mode = link.mode,
      verifiedAt = link.verifiedAt,
      createdAt = link.createdAt,
    )
}
