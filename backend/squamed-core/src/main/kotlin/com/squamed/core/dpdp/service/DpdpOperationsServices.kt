package com.squamed.core.dpdp.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.abdm.repository.ConsentArtefactRepository
import com.squamed.core.abdm.repository.ConsentPushRepository
import com.squamed.core.consent.domain.Consent
import com.squamed.core.consent.repository.ConsentRepository
import com.squamed.core.dpdp.repository.DpdpConsentManagerSyncRepository
import com.squamed.core.dpdp.repository.DpdpNoticeAcknowledgementRepository
import com.squamed.core.dpdp.repository.DpdpNoticeRepository
import com.squamed.core.dpdp.repository.DpdpRequestRepository
import com.squamed.core.dpdp.repository.DpdpRetentionRuleRepository
import com.squamed.core.dpdp.repository.DpdpRetentionRunRepository
import com.squamed.core.portal.repository.PortalAccountRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.util.UUID

data class ConsentManagerSyncDto(
  val consentId: UUID? = null,
  val action: String? = null,
)

data class PortalNoticeAckDto(
  val channel: String? = null,
)

@Service
class DpdpConsentManagerService(
  private val consentRepository: ConsentRepository,
  private val syncRepository: DpdpConsentManagerSyncRepository,
  private val objectMapper: ObjectMapper,
  @Value("\${DPDP_CONSENT_MANAGER_MODE:sandbox}") private val mode: String = "sandbox",
  @Value("\${DPDP_CONSENT_MANAGER_URL:}") private val baseUrl: String = "",
  @Value("\${DPDP_CONSENT_MANAGER_API_KEY:}") private val apiKey: String = "",
) {
  private val http: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()

  @Transactional(readOnly = true)
  fun status(): Map<String, Any?> =
    mapOf(
      "mode" to if (isLive()) "LIVE" else "SANDBOX",
      "configuredMode" to mode.trim().uppercase().ifBlank { "SANDBOX" },
      "urlConfigured" to baseUrl.isNotBlank(),
      "apiKeyConfigured" to apiKey.isNotBlank(),
      "endpoint" to if (baseUrl.isNotBlank()) "${baseUrl.trimEnd('/')}/consents/sync" else null,
    )

  @Transactional
  fun syncConsent(
    hospitalId: UUID,
    dto: ConsentManagerSyncDto,
    actorId: UUID?,
  ): DpdpConsentManagerSync {
    val consentId = dto.consentId ?: throw IllegalArgumentException("CONSENT_ID_REQUIRED")
    val consent = consentRepository.findById(consentId).orElseThrow { IllegalArgumentException("CONSENT_NOT_FOUND") }
    if (consent.hospitalId != null && consent.hospitalId != hospitalId) throw IllegalArgumentException("CONSENT_NOT_FOUND")
    val action =
      (
        dto.action
          ?.trim()
          ?.uppercase()
          ?.ifEmpty { null } ?: when {
          consent.status == "revoked" -> "REVOKE"
          consent.status == "withdrawn" -> "WITHDRAW"
          else -> "REGISTER"
        }
      )
    if (action !in setOf("REGISTER", "UPDATE", "WITHDRAW", "REVOKE")) throw IllegalArgumentException("CONSENT_MANAGER_ACTION_INVALID")
    val effective =
      Consent.effectiveStatus(consent.status, consent.expiresAt, consent.withdrawnAt, Instant.now(), consent.revokedAt)
    val payload =
      mapOf(
        "consentId" to consent.id.toString(),
        "patientId" to consent.patientId.toString(),
        "purpose" to consent.purpose,
        "status" to effective,
        "consentType" to consent.consentType,
        "language" to consent.language,
        "scope" to consent.scope,
        "templateId" to consent.templateId?.toString(),
        "templateVersion" to consent.templateVersion,
        "signatureHash" to consent.signatureHash,
        "witnessName" to consent.witnessName,
        "expiresAt" to consent.expiresAt?.toString(),
        "action" to action,
        "hospitalId" to hospitalId.toString(),
      )
    val json = objectMapper.writeValueAsString(payload)
    val live = isLive()
    val record =
      DpdpConsentManagerSync(
        hospitalId = hospitalId,
        consentId = consentId,
        patientId = consent.patientId,
        action = action,
        mode = if (live) "LIVE" else "SANDBOX",
        syncedAt = Instant.now(),
      ).also { it.createdBy = actorId }
    if (!live) {
      record.status = "SANDBOX_ACCEPTED"
      record.externalRef = "CM-SBX-" +
        UUID
          .randomUUID()
          .toString()
          .take(8)
          .uppercase()
      record.detail = "Sandbox consent-manager sync accepted (${json.length} bytes)."
    } else {
      try {
        val request =
          HttpRequest
            .newBuilder(URI.create("${baseUrl.trimEnd('/')}/consents/sync"))
            .timeout(Duration.ofSeconds(20))
            .header("Content-Type", "application/json")
            .apply { if (apiKey.isNotBlank()) header("Authorization", "Bearer $apiKey") }
            .POST(HttpRequest.BodyPublishers.ofString(json))
            .build()
        val response = http.send(request, HttpResponse.BodyHandlers.ofString())
        record.httpStatus = response.statusCode()
        record.detail = response.body().take(600)
        if (response.statusCode() in 200..299) {
          record.status = "SYNCED"
          record.externalRef =
            runCatching { objectMapper.readTree(response.body()).path("externalRef").asText() }
              .getOrNull()
              ?.ifBlank { null }
              ?: "CM-" +
              UUID
                .randomUUID()
                .toString()
                .take(8)
                .uppercase()
        } else {
          record.status = "FAILED"
        }
      } catch (ex: Exception) {
        record.status = "FAILED"
        record.detail = "CONSENT_MANAGER_UNREACHABLE: ${ex.message}".take(600)
      }
    }
    return syncRepository.save(record)
  }

  @Transactional(readOnly = true)
  fun syncs(
    hospitalId: UUID,
    consentId: UUID?,
  ): List<DpdpConsentManagerSync> =
    if (consentId == null) {
      syncRepository.findByHospitalIdOrderBySyncedAtDesc(hospitalId)
    } else {
      syncRepository.findByHospitalIdAndConsentIdOrderBySyncedAtDesc(hospitalId, consentId)
    }

  private fun isLive(): Boolean = mode.trim().equals("live", ignoreCase = true) && baseUrl.isNotBlank()
}

@Service
class DpdpRetentionService(
  private val retentionRuleRepository: DpdpRetentionRuleRepository,
  private val retentionRunRepository: DpdpRetentionRunRepository,
  private val consentRepository: ConsentRepository,
  private val acknowledgementRepository: DpdpNoticeAcknowledgementRepository,
  private val requestRepository: DpdpRequestRepository,
  private val consentArtefactRepository: ConsentArtefactRepository,
  private val pushRepository: ConsentPushRepository,
) {
  @Transactional(readOnly = true)
  fun rules(hospitalId: UUID): List<DpdpRetentionRule> = retentionRuleRepository.findByHospitalIdOrderByRecordTypeAsc(hospitalId)

  @Transactional(readOnly = true)
  fun runs(hospitalId: UUID): List<DpdpRetentionRun> = retentionRunRepository.findByHospitalIdOrderByRunAtDesc(hospitalId)

  @Transactional
  fun runForHospital(
    hospitalId: UUID,
    actorId: UUID?,
  ): List<DpdpRetentionRun> {
    val active = retentionRuleRepository.findByHospitalIdOrderByRecordTypeAsc(hospitalId).filter { it.active }
    if (active.isEmpty()) return emptyList()
    return active.map { executeRule(it, "MANUAL", actorId) }
  }

  @Scheduled(cron = "\${DPDP_RETENTION_CRON:0 30 2 * * *}")
  @Transactional
  fun runScheduled() {
    val active = retentionRuleRepository.findAll().filter { it.active }
    active.forEach { rule ->
      runCatching { executeRule(rule, "SCHEDULED", null) }
    }
  }

  @Transactional
  fun executeRule(
    rule: DpdpRetentionRule,
    triggeredBy: String,
    actorId: UUID?,
  ): DpdpRetentionRun {
    val hospitalId = rule.hospitalId
    val cutoff =
      LocalDate
        .now()
        .minusMonths(rule.retentionMonths.toLong())
        .atStartOfDay(ZoneOffset.UTC)
        .toInstant()
    val disposition =
      rule.disposition
        .trim()
        .uppercase()
        .ifEmpty { "ANONYMIZE" }
    var candidates = 0
    var processed = 0
    var status = "COMPLETED"
    val detail: String
    when (rule.recordType.trim().uppercase()) {
      "CONSENT" -> {
        val expired =
          consentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).filter { c ->
            val effective = Consent.effectiveStatus(c.status, c.expiresAt, c.withdrawnAt, Instant.now(), c.revokedAt)
            val endedAt =
              when (effective) {
                "expired" -> c.expiresAt
                "withdrawn" -> c.withdrawnAt
                "revoked" -> c.revokedAt ?: c.withdrawnAt
                else -> null
              }
            endedAt != null && endedAt.isBefore(cutoff)
          }
        candidates = expired.size
        if (disposition == "DELETE") {
          expired.forEach {
            consentRepository.delete(it)
            processed++
          }
          detail = "Deleted $processed consent record(s) past retention."
        } else {
          expired.forEach { c ->
            c.signatureData = null
            c.signedByName = null
            c.witnessName = null
            c.witnessRelation = null
            c.witnessPhotoData = null
            c.witnessPhotoHash = null
            c.witnessIdNumber = null
            c.signatureHash = null
            c.signatureMethod = "RETENTION_ANONYMIZED"
            c.updatedBy = actorId
            consentRepository.save(c)
            processed++
          }
          detail = "Anonymised signature/witness fields on $processed consent record(s) past retention."
        }
      }

      "NOTICE_ACKNOWLEDGEMENT" -> {
        val old = acknowledgementRepository.findByHospitalIdOrderByAcknowledgedAtDesc(hospitalId).filter { it.acknowledgedAt.isBefore(cutoff) }
        candidates = old.size
        old.forEach {
          acknowledgementRepository.delete(it)
          processed++
        }
        detail = "Deleted $processed notice acknowledgement(s) past retention."
      }

      "DPDP_REQUEST" -> {
        val old =
          requestRepository.findAllForHospital(hospitalId).filter {
            it.status != "RECEIVED" && it.fulfilledAt != null && it.fulfilledAt!!.isBefore(cutoff)
          }
        candidates = old.size
        old.forEach {
          requestRepository.delete(it)
          processed++
        }
        detail = "Deleted $processed fulfilled data-principal request(s) past retention."
      }

      "ABDM_CONSENT_ARTEFACT" -> {
        val old =
          consentArtefactRepository.findAllForHospital(hospitalId).filter {
            it.status in setOf("DENIED", "REVOKED", "EXPIRED") &&
              (it.decidedAt ?: it.createdAt)?.isBefore(cutoff) == true
          }
        candidates = old.size
        if (disposition == "DELETE") {
          old.forEach {
            consentArtefactRepository.delete(it)
            processed++
          }
          detail = "Deleted $processed closed ABDM consent artefact(s) past retention."
        } else {
          old.forEach {
            it.requester = "REDACTED"
            it.decisionNote = null
            it.updatedBy = actorId
            consentArtefactRepository.save(it)
            processed++
          }
          detail = "Redacted $processed closed ABDM consent artefact(s) past retention."
        }
      }

      "ABDM_PUSH_LOG" -> {
        val old = pushRepository.findAllForHospital(hospitalId).filter { (it.createdAt ?: Instant.EPOCH).isBefore(cutoff) }
        candidates = old.size
        old.forEach {
          pushRepository.delete(it)
          processed++
        }
        detail = "Deleted $processed ABDM push log entry/entries past retention."
      }

      else -> {
        status = "SKIPPED_UNSUPPORTED"
        detail = "Unsupported record type ${rule.recordType}; supported: CONSENT, NOTICE_ACKNOWLEDGEMENT, DPDP_REQUEST, ABDM_CONSENT_ARTEFACT, ABDM_PUSH_LOG."
      }
    }
    return retentionRunRepository.save(
      DpdpRetentionRun(
        hospitalId = hospitalId,
        ruleId = rule.id,
        recordType = rule.recordType,
        disposition = disposition,
        cutoffDate = cutoff,
        candidates = candidates,
        processed = processed,
        status = status,
        detail = detail,
        triggeredBy = triggeredBy,
        runAt = Instant.now(),
      ).also { it.createdBy = actorId },
    )
  }
}

@Service
class DpdpPortalService(
  private val portalAccountRepository: PortalAccountRepository,
  private val dpdpService: DpdpService,
  private val workflowService: DpdpWorkflowService,
  private val requestRepository: DpdpRequestRepository,
  private val noticeRepository: DpdpNoticeRepository,
  private val acknowledgementRepository: DpdpNoticeAcknowledgementRepository,
  private val consentRepository: ConsentRepository,
) {
  private fun account(userId: UUID) = portalAccountRepository.findByUserId(userId) ?: throw IllegalArgumentException("PORTAL_ACCOUNT_NOT_FOUND")

  @Transactional(readOnly = true)
  fun rights(userId: UUID): Map<String, Any?> {
    val account = account(userId)
    val now = Instant.now()
    return mapOf(
      "patientId" to account.patientId,
      "hospitalId" to account.hospitalId,
      "rightsCatalogue" to
        listOf(
          mapOf("requestType" to "ACCESS", "label" to "Right to access information about personal data", "dueDays" to 30),
          mapOf("requestType" to "CORRECTION", "label" to "Right to correction and erasure", "dueDays" to 30),
          mapOf("requestType" to "ERASURE", "label" to "Right to erasure (clinical records retained as required by law)", "dueDays" to 30),
          mapOf("requestType" to "WITHDRAWAL", "label" to "Right to withdraw consent", "dueDays" to 30),
          mapOf("requestType" to "GRIEVANCE", "label" to "Right to grievance redressal", "dueDays" to 30),
        ),
      "requests" to
        requestRepository
          .findAllForHospital(account.hospitalId)
          .filter { it.patientId == account.patientId }
          .map { DpdpRequestView.from(it) },
      "activeNotices" to
        noticeRepository
          .findByHospitalIdOrderByCodeAscNoticeVersionDesc(account.hospitalId)
          .filter { it.status == "ACTIVE" },
      "acknowledgements" to acknowledgementRepository.findByHospitalIdAndPatientIdOrderByAcknowledgedAtDesc(account.hospitalId, account.patientId),
      "consents" to
        consentRepository.findByPatient(account.patientId, account.hospitalId).map { c ->
          mapOf(
            "id" to c.id,
            "purpose" to c.purpose,
            "status" to Consent.effectiveStatus(c.status, c.expiresAt, c.withdrawnAt, now, c.revokedAt),
            "consentType" to c.consentType,
            "language" to c.language,
            "expiresAt" to c.expiresAt,
          )
        },
    )
  }

  @Transactional
  fun raiseRequest(
    userId: UUID,
    dto: DpdpRequestCreateDto,
  ): DpdpRequestView {
    val account = account(userId)
    return dpdpService.raise(account.hospitalId, dto.copy(patientId = account.patientId, channel = "PORTAL"), userId)
  }

  @Transactional
  fun acknowledgeNotice(
    userId: UUID,
    noticeId: UUID,
    dto: PortalNoticeAckDto,
  ): DpdpNoticeAcknowledgement {
    val account = account(userId)
    return workflowService.acknowledgeNotice(
      account.hospitalId,
      noticeId,
      NoticeAcknowledgeDto(patientId = account.patientId, channel = dto.channel?.trim()?.ifEmpty { null } ?: "portal"),
      userId,
    )
  }

  @Transactional(readOnly = true)
  fun requestDetail(
    userId: UUID,
    requestId: UUID,
  ): Map<String, Any?> {
    val account = account(userId)
    val request =
      requestRepository.findByIdAndHospitalId(requestId, account.hospitalId)
        ?: throw IllegalArgumentException("DPDP_REQUEST_NOT_FOUND")
    if (request.patientId != account.patientId) throw IllegalArgumentException("DPDP_REQUEST_NOT_FOUND")
    if (request.status != "FULFILLED") throw IllegalStateException("DPDP_REQUEST_NOT_FULFILLED")
    return mapOf(
      "request" to DpdpRequestView.from(request),
      "data" to request.responsePayload,
    )
  }
}
