package com.squamed.core.abdm.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.abdm.domain.AbdmCareContextLink
import com.squamed.core.abdm.domain.AbdmConsentExchange
import com.squamed.core.abdm.domain.AbdmFacilityOnboarding
import com.squamed.core.abdm.repository.AbdmCareContextLinkRepository
import com.squamed.core.abdm.repository.AbdmConsentExchangeRepository
import com.squamed.core.abdm.repository.AbdmFacilityOnboardingRepository
import com.squamed.core.abdm.repository.AbhaLinkRepository
import com.squamed.core.encounter.repository.EncounterRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class AbdmOnboardingDto(
  val facilityName: String? = null,
  val hfrFacilityId: String? = null,
  val hipId: String? = null,
  val notes: String? = null,
)

data class CareContextLinkDto(
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
  val careContextId: String? = null,
  val display: String? = null,
  val linkType: String? = null,
)

@Service
class AbdmOnboardingService(
  private val onboardingRepository: AbdmFacilityOnboardingRepository,
  private val config: AbdmConfig,
  private val objectMapper: ObjectMapper,
) {
  private val http: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()

  @Transactional(readOnly = true)
  fun list(hospitalId: UUID): List<AbdmFacilityOnboarding> = onboardingRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)

  @Transactional(readOnly = true)
  fun status(hospitalId: UUID): Map<String, Any?> {
    val records = list(hospitalId)
    val latest = records.firstOrNull()
    return config.status() +
      mapOf(
        "onboardingRecords" to records.size,
        "onboardingReady" to records.any { it.status == "REGISTERED" || it.status == "VERIFIED" },
        "latestStatus" to latest?.status,
        "latestHfrFacilityId" to latest?.hfrFacilityId,
        "onboardingEndpoint" to if (config.baseUrl.isNotBlank()) "${config.baseUrl.trimEnd('/')}/onboarding/facility" else null,
      )
  }

  @Transactional
  fun create(
    hospitalId: UUID,
    dto: AbdmOnboardingDto,
    actorId: UUID?,
  ): AbdmFacilityOnboarding {
    val facilityName = dto.facilityName?.trim()?.ifEmpty { null } ?: throw IllegalArgumentException("ABDM_FACILITY_NAME_REQUIRED")
    return onboardingRepository.save(
      AbdmFacilityOnboarding(
        hospitalId = hospitalId,
        facilityName = facilityName,
        hfrFacilityId = dto.hfrFacilityId?.trim()?.ifEmpty { null },
        hipId = dto.hipId?.trim()?.ifEmpty { null } ?: config.hipId.ifBlank { null },
        status = "DRAFT",
        mode = if (config.isLive()) "LIVE" else "SANDBOX",
        notes = dto.notes?.trim()?.ifEmpty { null },
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional
  fun submit(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): AbdmFacilityOnboarding {
    val record = onboardingRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("ABDM_ONBOARDING_NOT_FOUND")
    if (record.status == "REGISTERED") throw IllegalStateException("ABDM_ONBOARDING_ALREADY_REGISTERED")
    val now = Instant.now()
    val payload =
      objectMapper.writeValueAsString(
        mapOf(
          "hospitalId" to hospitalId.toString(),
          "facilityName" to record.facilityName,
          "hipId" to (record.hipId ?: config.hipId),
          "hfrFacilityId" to record.hfrFacilityId,
        ),
      )
    record.submittedAt = now
    if (!config.isLive()) {
      record.mode = "SANDBOX"
      record.status = "REGISTERED"
      record.hfrFacilityId = record.hfrFacilityId?.ifBlank { null } ?: "HFR-SBX-" + hospitalId.toString().take(8).uppercase()
      record.hipId = record.hipId?.ifBlank { null } ?: (config.hipId.ifBlank { "HIP-SBX-" + hospitalId.toString().take(8).uppercase() })
      record.registrationNo = "ABDM-REG-" +
        UUID
          .randomUUID()
          .toString()
          .take(8)
          .uppercase()
      record.verifiedAt = now
      record.responseDetail = "Sandbox onboarding accepted: HFR facility ID and HIP ID generated locally (${payload.length} bytes)."
      record.updatedBy = actorId
      return onboardingRepository.save(record)
    }
    config.requireLiveReady()
    record.mode = "LIVE"
    try {
      val request =
        HttpRequest
          .newBuilder(URI.create("${config.baseUrl.trimEnd('/')}/onboarding/facility"))
          .timeout(Duration.ofSeconds(20))
          .header("Content-Type", "application/json")
          .header("X-Client-Id", config.clientId)
          .header("X-Client-Secret", config.clientSecret)
          .apply { if (config.hipId.isNotBlank()) header("X-HIP-Id", config.hipId) }
          .POST(HttpRequest.BodyPublishers.ofString(payload))
          .build()
      val response = http.send(request, HttpResponse.BodyHandlers.ofString())
      record.responseDetail = response.body().take(1500)
      if (response.statusCode() in 200..299) {
        val root = runCatching { objectMapper.readTree(response.body()) }.getOrNull()
        record.status = if (root?.path("verified")?.asBoolean(false) == true) "VERIFIED" else "SUBMITTED"
        record.hfrFacilityId = root?.path("hfrFacilityId")?.asText()?.ifBlank { null } ?: record.hfrFacilityId
        record.registrationNo = root?.path("registrationNo")?.asText()?.ifBlank { null }
        if (record.status == "VERIFIED") record.verifiedAt = Instant.now()
      } else {
        record.status = "FAILED"
      }
    } catch (ex: Exception) {
      record.status = "FAILED"
      record.responseDetail = "ABDM_ONBOARDING_UNREACHABLE: ${ex.message}".take(1500)
    }
    record.updatedBy = actorId
    return onboardingRepository.save(record)
  }
}

@Service
class AbdmCareContextService(
  private val careContextRepository: AbdmCareContextLinkRepository,
  private val abhaLinkRepository: AbhaLinkRepository,
  private val encounterRepository: EncounterRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val config: AbdmConfig,
  private val objectMapper: ObjectMapper,
) {
  private val http: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()

  @Transactional(readOnly = true)
  fun list(
    hospitalId: UUID,
    patientId: UUID?,
  ): List<AbdmCareContextLink> =
    if (patientId == null) {
      careContextRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    } else {
      careContextRepository.findByHospitalIdAndPatientIdOrderByCreatedAtDesc(hospitalId, patientId)
    }

  @Transactional
  fun link(
    hospitalId: UUID,
    dto: CareContextLinkDto,
    actorId: UUID?,
  ): AbdmCareContextLink {
    val patientId = dto.patientId ?: throw IllegalArgumentException("ABDM_PATIENT_REQUIRED")
    val patient = patientRecordRepository.findById(patientId).orElseThrow { IllegalArgumentException("PATIENT_NOT_FOUND") }
    if (patient.hospitalId != null && patient.hospitalId != hospitalId) throw IllegalArgumentException("TENANT_FORBIDDEN")
    val abha =
      abhaLinkRepository.findByHospitalIdAndPatientId(hospitalId, patientId)
        ?: throw IllegalArgumentException("ABHA_LINK_REQUIRED")
    if (abha.status != "LINKED") throw IllegalStateException("ABHA_LINK_NOT_ACTIVE")
    val encounter =
      dto.encounterId?.let { encounterId ->
        val e =
          encounterRepository.findByIdAndHospitalId(encounterId, hospitalId)
            ?: throw IllegalArgumentException("ENCOUNTER_NOT_FOUND")
        if (e.patientId != patientId) throw IllegalArgumentException("ENCOUNTER_PATIENT_MISMATCH")
        e
      }
    val linkType =
      dto.linkType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "OPD"
    if (linkType !in LINK_TYPES) throw IllegalArgumentException("ABDM_CARE_CONTEXT_TYPE_INVALID")
    val careContextId =
      dto.careContextId?.trim()?.ifEmpty { null }
        ?: "CC-" + hospitalId.toString().take(6).uppercase() + "-" + patientId.toString().take(6).uppercase() + "-" +
        UUID
          .randomUUID()
          .toString()
          .take(4)
          .uppercase()
    if (careContextRepository.findByHospitalIdAndCareContextId(hospitalId, careContextId) != null) {
      throw IllegalStateException("ABDM_CARE_CONTEXT_EXISTS")
    }
    val display =
      dto.display?.trim()?.ifEmpty { null }
        ?: "${linkType.replace('_', ' ')} visit " + LocalDate.now() + (encounter?.id?.let { " (encounter ${it.toString().take(8)})" } ?: "")
    val record =
      AbdmCareContextLink(
        hospitalId = hospitalId,
        patientId = patientId,
        abhaLinkId = abha.id,
        careContextId = careContextId,
        display = display.take(200),
        linkType = linkType,
        encounterId = encounter?.id,
        status = "PENDING",
        mode = if (config.isLive()) "LIVE" else "SANDBOX",
        lastSyncedAt = Instant.now(),
      ).also { it.createdBy = actorId }
    val payload =
      objectMapper.writeValueAsString(
        mapOf(
          "abhaNumber" to abha.abhaNumber,
          "abhaAddress" to abha.abhaAddress,
          "patientId" to patientId.toString(),
          "careContextId" to careContextId,
          "display" to record.display,
          "linkType" to linkType,
          "encounterId" to encounter?.id?.toString(),
        ),
      )
    if (!config.isLive()) {
      record.mode = "SANDBOX"
      record.status = "LINKED"
      record.linkedAt = Instant.now()
      record.detail = "Sandbox care-context linked (${payload.length} bytes)."
    } else {
      try {
        val request =
          HttpRequest
            .newBuilder(URI.create("${config.baseUrl.trimEnd('/')}/care-context/link"))
            .timeout(Duration.ofSeconds(20))
            .header("Content-Type", "application/json")
            .header("X-Client-Id", config.clientId)
            .header("X-Client-Secret", config.clientSecret)
            .apply { if (config.hipId.isNotBlank()) header("X-HIP-Id", config.hipId) }
            .POST(HttpRequest.BodyPublishers.ofString(payload))
            .build()
        val response = http.send(request, HttpResponse.BodyHandlers.ofString())
        record.detail = response.body().take(600)
        if (response.statusCode() in 200..299) {
          record.status = "LINKED"
          record.linkedAt = Instant.now()
          runCatching { objectMapper.readTree(response.body()).path("careContextId").asText() }.getOrNull()?.ifBlank { null }?.let {
            record.careContextId = it
          }
        } else {
          record.status = "FAILED"
        }
      } catch (ex: Exception) {
        record.status = "FAILED"
        record.detail = "ABDM_CARE_CONTEXT_UNREACHABLE: ${ex.message}".take(600)
      }
    }
    record.updatedBy = actorId
    return careContextRepository.save(record)
  }

  @Transactional
  fun unlink(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): AbdmCareContextLink {
    val record = careContextRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("ABDM_CARE_CONTEXT_NOT_FOUND")
    if (record.status == "UNLINKED") return record
    val payload = objectMapper.writeValueAsString(mapOf("careContextId" to record.careContextId, "patientId" to record.patientId.toString()))
    if (!config.isLive()) {
      record.mode = "SANDBOX"
      record.detail = "Sandbox care-context unlinked (${payload.length} bytes)."
    } else {
      try {
        val request =
          HttpRequest
            .newBuilder(URI.create("${config.baseUrl.trimEnd('/')}/care-context/unlink"))
            .timeout(Duration.ofSeconds(20))
            .header("Content-Type", "application/json")
            .header("X-Client-Id", config.clientId)
            .header("X-Client-Secret", config.clientSecret)
            .apply { if (config.hipId.isNotBlank()) header("X-HIP-Id", config.hipId) }
            .POST(HttpRequest.BodyPublishers.ofString(payload))
            .build()
        val response = http.send(request, HttpResponse.BodyHandlers.ofString())
        record.detail = response.body().take(600)
        if (response.statusCode() !in 200..299) throw IllegalStateException("ABDM_GATEWAY_ERROR: HTTP ${response.statusCode()}")
      } catch (ex: Exception) {
        record.detail = "ABDM_CARE_CONTEXT_UNREACHABLE: ${ex.message}".take(600)
        throw ex
      }
    }
    record.status = "UNLINKED"
    record.lastSyncedAt = Instant.now()
    record.updatedBy = actorId
    return careContextRepository.save(record)
  }

  companion object {
    private val LINK_TYPES = setOf("OPD", "IPD", "ED", "LAB", "DIAGNOSTIC", "DISCHARGE", "TELEMEDICINE", "WELLNESS")
  }
}

@Service
class AbdmExchangeService(
  private val exchangeRepository: AbdmConsentExchangeRepository,
  private val config: AbdmConfig,
  private val objectMapper: ObjectMapper,
) {
  private val http: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()

  @Transactional
  fun dispatch(
    hospitalId: UUID,
    artefactId: UUID?,
    direction: String,
    action: String,
    payload: Map<String, Any?>,
    targetPath: String,
    actorId: UUID?,
  ): AbdmConsentExchange {
    val json = objectMapper.writeValueAsString(payload)
    val target = if (config.baseUrl.isNotBlank()) "${config.baseUrl.trimEnd('/')}$targetPath" else null
    val record =
      AbdmConsentExchange(
        hospitalId = hospitalId,
        artefactId = artefactId,
        direction = direction,
        action = action,
        targetUrl = target,
        mode = if (config.isLive()) "LIVE" else "SANDBOX",
        requestPayload = json,
        occurredAt = Instant.now(),
      ).also { it.createdBy = actorId }
    if (!config.isLive()) {
      record.status = "SANDBOX_ACCEPTED"
      record.responseDetail = "Sandbox connector accepted $action (${json.length} bytes)."
      return exchangeRepository.save(record)
    }
    return performHttp(record, actorId)
  }

  @Transactional
  fun record(
    hospitalId: UUID,
    artefactId: UUID?,
    direction: String,
    action: String,
    payload: Map<String, Any?>,
    status: String,
    detail: String?,
    actorId: UUID?,
  ): AbdmConsentExchange {
    val record =
      AbdmConsentExchange(
        hospitalId = hospitalId,
        artefactId = artefactId,
        direction = direction,
        action = action,
        mode = if (config.isLive()) "LIVE" else "SANDBOX",
        status = status,
        requestPayload = objectMapper.writeValueAsString(payload),
        responseDetail = detail?.take(1500),
        occurredAt = Instant.now(),
      ).also { it.createdBy = actorId }
    return exchangeRepository.save(record)
  }

  @Transactional
  fun retry(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
  ): AbdmConsentExchange {
    val existing = exchangeRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("ABDM_EXCHANGE_NOT_FOUND")
    val record =
      AbdmConsentExchange(
        hospitalId = hospitalId,
        artefactId = existing.artefactId,
        direction = existing.direction,
        action = existing.action,
        targetUrl = existing.targetUrl,
        mode = if (config.isLive()) "LIVE" else "SANDBOX",
        requestPayload = existing.requestPayload,
        occurredAt = Instant.now(),
      ).also { it.createdBy = actorId }
    if (!config.isLive()) {
      record.status = "SANDBOX_ACCEPTED"
      record.responseDetail = "Sandbox connector retry accepted ${existing.action}."
      return exchangeRepository.save(record)
    }
    return performHttp(record, actorId)
  }

  @Transactional(readOnly = true)
  fun list(
    hospitalId: UUID,
    artefactId: UUID?,
  ): List<AbdmConsentExchange> =
    if (artefactId == null) {
      exchangeRepository.findByHospitalIdOrderByOccurredAtDesc(hospitalId)
    } else {
      exchangeRepository.findByHospitalIdAndArtefactIdOrderByOccurredAtDesc(hospitalId, artefactId)
    }

  private fun performHttp(
    record: AbdmConsentExchange,
    actorId: UUID?,
  ): AbdmConsentExchange {
    val target = record.targetUrl ?: "${config.baseUrl.trimEnd('/')}/consent/exchange"
    if (config.baseUrl.isBlank()) {
      record.status = "FAILED"
      record.responseDetail = "ABDM_LIVE_NOT_CONFIGURED"
      return exchangeRepository.save(record)
    }
    return try {
      val request =
        HttpRequest
          .newBuilder(URI.create(target))
          .timeout(Duration.ofSeconds(20))
          .header("Content-Type", "application/json")
          .header("X-Client-Id", config.clientId)
          .header("X-Client-Secret", config.clientSecret)
          .apply { if (config.hipId.isNotBlank()) header("X-HIP-Id", config.hipId) }
          .POST(HttpRequest.BodyPublishers.ofString(record.requestPayload ?: "{}"))
          .build()
      val response = http.send(request, HttpResponse.BodyHandlers.ofString())
      record.httpStatus = response.statusCode()
      record.responseDetail = response.body().take(1500)
      record.status = if (response.statusCode() in 200..299) "SUBMITTED" else "FAILED"
      record.updatedBy = actorId
      exchangeRepository.save(record)
    } catch (ex: Exception) {
      record.status = "FAILED"
      record.responseDetail = "ABDM_EXCHANGE_UNREACHABLE: ${ex.message}".take(1500)
      record.updatedBy = actorId
      exchangeRepository.save(record)
    }
  }
}
