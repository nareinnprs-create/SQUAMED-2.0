package com.squamed.core.adapterhub.service

import com.squamed.core.adapterhub.api.AdapterConfigDto
import com.squamed.core.adapterhub.api.AdapterConfigRequest
import com.squamed.core.adapterhub.api.AdapterRunDto
import com.squamed.core.adapterhub.api.AdapterRunRequest
import com.squamed.core.adapterhub.api.AdapterStatusRequest
import com.squamed.core.adapterhub.api.ApiClientDto
import com.squamed.core.adapterhub.api.ApiClientRequest
import com.squamed.core.adapterhub.api.CertificationDto
import com.squamed.core.adapterhub.api.CertificationRequest
import com.squamed.core.adapterhub.api.CertificationStatusRequest
import com.squamed.core.adapterhub.api.DlqMessageDto
import com.squamed.core.adapterhub.api.DlqMessageRequest
import com.squamed.core.adapterhub.api.DlqStatusRequest
import com.squamed.core.adapterhub.api.ReplayJobDto
import com.squamed.core.adapterhub.api.ReplayJobRequest
import com.squamed.core.adapterhub.api.ReplayStatusRequest
import com.squamed.core.adapterhub.api.WebhookDeliveryDto
import com.squamed.core.adapterhub.api.WebhookDeliveryRequest
import com.squamed.core.adapterhub.api.WebhookSubscriptionDto
import com.squamed.core.adapterhub.api.WebhookSubscriptionRequest
import com.squamed.core.adapterhub.domain.AdapterApiClient
import com.squamed.core.adapterhub.domain.AdapterCertificationRecord
import com.squamed.core.adapterhub.domain.AdapterConfig
import com.squamed.core.adapterhub.domain.AdapterDlqMessage
import com.squamed.core.adapterhub.domain.AdapterReplayJob
import com.squamed.core.adapterhub.domain.AdapterRun
import com.squamed.core.adapterhub.domain.AdapterWebhookDelivery
import com.squamed.core.adapterhub.domain.AdapterWebhookSubscription
import com.squamed.core.adapterhub.repository.AdapterApiClientRepository
import com.squamed.core.adapterhub.repository.AdapterCertificationRecordRepository
import com.squamed.core.adapterhub.repository.AdapterConfigRepository
import com.squamed.core.adapterhub.repository.AdapterDlqMessageRepository
import com.squamed.core.adapterhub.repository.AdapterReplayJobRepository
import com.squamed.core.adapterhub.repository.AdapterRunRepository
import com.squamed.core.adapterhub.repository.AdapterWebhookDeliveryRepository
import com.squamed.core.adapterhub.repository.AdapterWebhookSubscriptionRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class AdapterHubService(
  private val adapterConfigRepository: AdapterConfigRepository,
  private val adapterRunRepository: AdapterRunRepository,
  private val dlqMessageRepository: AdapterDlqMessageRepository,
  private val replayJobRepository: AdapterReplayJobRepository,
  private val webhookSubscriptionRepository: AdapterWebhookSubscriptionRepository,
  private val webhookDeliveryRepository: AdapterWebhookDeliveryRepository,
  private val apiClientRepository: AdapterApiClientRepository,
  private val certificationRepository: AdapterCertificationRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val CATEGORIES =
      setOf("ABDM", "NHCX", "ESANJEEVANI", "IRP", "DLT", "WHATSAPP", "PAYMENT", "LIS", "PACS", "RIS", "ERP", "DEVICE", "BIOMETRIC")
    val ADAPTER_STATUSES = setOf("ACTIVE", "INACTIVE", "DEGRADED")
    val DIRECTIONS = setOf("INBOUND", "OUTBOUND")
    val RUN_STATUSES = setOf("SUCCESS", "FAILED", "RETRYING")
    val DLQ_STATUSES = setOf("OPEN", "RETRYING", "RESOLVED", "IGNORED")
    val REPLAY_STATUSES = setOf("QUEUED", "RUNNING", "COMPLETED", "FAILED")
    val WEBHOOK_STATUSES = setOf("ACTIVE", "PAUSED")
    val DELIVERY_STATUSES = setOf("PENDING", "DELIVERED", "FAILED")
    val CLIENT_STATUSES = setOf("ACTIVE", "REVOKED")
    val CERTIFICATION_STATUSES = setOf("PENDING", "CERTIFIED", "EXPIRED")
    private val ADAPTER_CODE_PATTERN = Regex("^ADAPTER_[A-Z0-9_]+$")
  }

  // --- Adapters ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun adapters(
    hospitalId: UUID,
    category: String?,
    status: String?,
  ): List<AdapterConfigDto> {
    val cat = normalized(category)
    if (cat != null) require(cat in CATEGORIES) { "ADAPTERHUB_CATEGORY_INVALID" }
    val st = normalized(status)
    if (st != null) require(st in ADAPTER_STATUSES) { "ADAPTERHUB_ADAPTER_STATUS_INVALID" }
    return adapterConfigRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { cat == null || it.category == cat }
      .filter { st == null || it.status == st }
      .map { AdapterConfigDto.from(it) }
  }

  @Transactional
  fun createAdapter(
    hospitalId: UUID,
    req: AdapterConfigRequest,
  ): AdapterConfigDto {
    val code = normalized(req.adapterCode).orEmpty()
    require(ADAPTER_CODE_PATTERN.matches(code) && code.length <= 40) { "ADAPTERHUB_ADAPTER_CODE_INVALID" }
    val name = req.adapterName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "ADAPTERHUB_ADAPTER_NAME_INVALID" }
    val category = normalized(req.category).orEmpty()
    require(category in CATEGORIES) { "ADAPTERHUB_CATEGORY_INVALID" }
    val mode = normalized(req.mode) ?: "SANDBOX"
    require(mode.length <= 20) { "ADAPTERHUB_MODE_INVALID" }
    val credentialStatus = normalized(req.credentialStatus) ?: "PENDING"
    require(credentialStatus.length <= 20) { "ADAPTERHUB_CREDENTIAL_STATUS_INVALID" }
    val status = normalized(req.status) ?: "ACTIVE"
    require(status in ADAPTER_STATUSES) { "ADAPTERHUB_ADAPTER_STATUS_INVALID" }
    val saved =
      adapterConfigRepository.save(
        AdapterConfig(
          hospitalId = hospitalId,
          adapterCode = code,
          adapterName = name,
          category = category,
          mode = mode,
          endpointUrl =
            req.endpointUrl
              ?.trim()
              ?.take(300)
              ?.ifEmpty { null },
          credentialStatus = credentialStatus,
          status = status,
        ),
      )
    return AdapterConfigDto.from(saved)
  }

  @Transactional
  fun updateAdapterStatus(
    id: UUID,
    hospitalId: UUID,
    req: AdapterStatusRequest,
  ): AdapterConfigDto {
    val status = normalized(req.status).orEmpty()
    require(status in ADAPTER_STATUSES) { "ADAPTERHUB_ADAPTER_STATUS_INVALID" }
    val adapter =
      adapterConfigRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ADAPTERHUB_ADAPTER_NOT_FOUND")
    adapter.status = status
    return AdapterConfigDto.from(adapterConfigRepository.save(adapter))
  }

  // --- Runs ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun runs(
    hospitalId: UUID,
    adapterId: UUID?,
    direction: String?,
    status: String?,
  ): List<AdapterRunDto> {
    val dir = normalized(direction)
    if (dir != null) require(dir in DIRECTIONS) { "ADAPTERHUB_DIRECTION_INVALID" }
    val st = normalized(status)
    if (st != null) require(st in RUN_STATUSES) { "ADAPTERHUB_RUN_STATUS_INVALID" }
    return adapterRunRepository
      .findByHospitalIdOrderByRanAtDesc(hospitalId)
      .filter { adapterId == null || it.adapterId == adapterId }
      .filter { dir == null || it.direction == dir }
      .filter { st == null || it.status == st }
      .map { AdapterRunDto.from(it) }
  }

  @Transactional
  fun createRun(
    hospitalId: UUID,
    req: AdapterRunRequest,
  ): AdapterRunDto {
    req.adapterId?.let { adapterId ->
      adapterConfigRepository.findByIdAndHospitalId(adapterId, hospitalId)
        ?: throw IllegalArgumentException("ADAPTERHUB_ADAPTER_NOT_FOUND")
    }
    val direction = normalized(req.direction).orEmpty()
    require(direction in DIRECTIONS) { "ADAPTERHUB_DIRECTION_INVALID" }
    val status = normalized(req.status) ?: "SUCCESS"
    require(status in RUN_STATUSES) { "ADAPTERHUB_RUN_STATUS_INVALID" }
    val attempt = req.attempt ?: 1
    require(attempt >= 1) { "ADAPTERHUB_ATTEMPT_INVALID" }
    req.latencyMs?.let { require(it >= 0) { "ADAPTERHUB_LATENCY_INVALID" } }
    val saved =
      adapterRunRepository.save(
        AdapterRun(
          hospitalId = hospitalId,
          adapterId = req.adapterId,
          direction = direction,
          requestRef =
            req.requestRef
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          status = status,
          attempt = attempt,
          latencyMs = req.latencyMs,
          errorMessage = req.errorMessage?.trim()?.ifEmpty { null },
          ranAt = req.ranAt ?: Instant.now(),
        ),
      )
    if (saved.status == "FAILED") {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "adapterhub.run_failed",
          occurredAt = Instant.now(),
          source = "adapterhub",
          entityType = "adapter_run",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "runId" to saved.id,
              "adapterId" to saved.adapterId,
              "direction" to saved.direction,
              "requestRef" to saved.requestRef,
              "status" to saved.status,
              "errorMessage" to saved.errorMessage,
              "location" to "ADAPTER_HUB",
            ),
        ),
      )
    }
    return AdapterRunDto.from(saved)
  }

  // --- DLQ -----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun dlqMessages(
    hospitalId: UUID,
    status: String?,
    adapterCode: String?,
  ): List<DlqMessageDto> {
    val st = normalized(status)
    if (st != null) require(st in DLQ_STATUSES) { "ADAPTERHUB_DLQ_STATUS_INVALID" }
    val code = normalized(adapterCode)
    return dlqMessageRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { code == null || it.adapterCode == code }
      .map { DlqMessageDto.from(it) }
  }

  @Transactional
  fun createDlqMessage(
    hospitalId: UUID,
    req: DlqMessageRequest,
  ): DlqMessageDto {
    val code = normalized(req.adapterCode).orEmpty()
    require(code.isNotEmpty() && code.length <= 40) { "ADAPTERHUB_ADAPTER_CODE_INVALID" }
    val status = normalized(req.status) ?: "OPEN"
    require(status in DLQ_STATUSES) { "ADAPTERHUB_DLQ_STATUS_INVALID" }
    val now = Instant.now()
    val saved =
      dlqMessageRepository.save(
        AdapterDlqMessage(
          hospitalId = hospitalId,
          adapterCode = code,
          payload = req.payload?.ifEmpty { null },
          errorReason = req.errorReason?.trim()?.ifEmpty { null },
          status = status,
          retryCount = 0,
          nextRetryAt = req.nextRetryAt,
          resolvedAt = if (status == "RESOLVED" || status == "IGNORED") now else null,
        ),
      )
    if (saved.status == "OPEN") publishDlqOpened(saved)
    return DlqMessageDto.from(saved)
  }

  @Transactional
  fun updateDlqStatus(
    id: UUID,
    hospitalId: UUID,
    req: DlqStatusRequest,
  ): DlqMessageDto {
    val status = normalized(req.status).orEmpty()
    require(status in DLQ_STATUSES) { "ADAPTERHUB_DLQ_STATUS_INVALID" }
    val message =
      dlqMessageRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ADAPTERHUB_DLQ_NOT_FOUND")
    val wasOpen = message.status == "OPEN"
    message.status = status
    req.errorReason?.let { message.errorReason = it.trim().ifEmpty { null } }
    when (status) {
      "RETRYING" -> {
        message.retryCount += 1
        message.nextRetryAt = req.nextRetryAt
        message.resolvedAt = null
      }

      "RESOLVED", "IGNORED" -> {
        message.resolvedAt = Instant.now()
      }

      "OPEN" -> {
        message.resolvedAt = null
      }
    }
    val saved = dlqMessageRepository.save(message)
    if (status == "OPEN" && !wasOpen) publishDlqOpened(saved)
    return DlqMessageDto.from(saved)
  }

  private fun publishDlqOpened(message: AdapterDlqMessage) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "adapterhub.dlq_opened",
        occurredAt = Instant.now(),
        source = "adapterhub",
        entityType = "dlq_message",
        entityId = message.id,
        hospitalId = message.hospitalId,
        payload =
          mapOf(
            "dlqMessageId" to message.id,
            "adapterCode" to message.adapterCode,
            "status" to message.status,
            "errorReason" to message.errorReason,
            "location" to "ADAPTER_HUB",
          ),
      ),
    )
  }

  // --- Replays -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun replays(
    hospitalId: UUID,
    status: String?,
    dlqMessageId: UUID?,
  ): List<ReplayJobDto> {
    val st = normalized(status)
    if (st != null) require(st in REPLAY_STATUSES) { "ADAPTERHUB_REPLAY_STATUS_INVALID" }
    return replayJobRepository
      .findByHospitalIdOrderByRequestedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { dlqMessageId == null || it.dlqMessageId == dlqMessageId }
      .map { ReplayJobDto.from(it) }
  }

  @Transactional
  fun createReplay(
    hospitalId: UUID,
    requestedBy: UUID?,
    req: ReplayJobRequest,
  ): ReplayJobDto {
    req.dlqMessageId?.let { dlqId ->
      dlqMessageRepository.findByIdAndHospitalId(dlqId, hospitalId)
        ?: throw IllegalArgumentException("ADAPTERHUB_DLQ_NOT_FOUND")
    }
    val saved =
      replayJobRepository.save(
        AdapterReplayJob(
          hospitalId = hospitalId,
          dlqMessageId = req.dlqMessageId,
          status = "QUEUED",
          requestedBy = requestedBy,
          requestedAt = Instant.now(),
          notes = req.notes?.trim()?.ifEmpty { null },
        ),
      )
    return ReplayJobDto.from(saved)
  }

  @Transactional
  fun updateReplayStatus(
    id: UUID,
    hospitalId: UUID,
    req: ReplayStatusRequest,
  ): ReplayJobDto {
    val status = normalized(req.status).orEmpty()
    require(status in REPLAY_STATUSES) { "ADAPTERHUB_REPLAY_STATUS_INVALID" }
    val job =
      replayJobRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ADAPTERHUB_REPLAY_NOT_FOUND")
    val wasCompleted = job.status == "COMPLETED"
    job.status = status
    req.notes?.let { job.notes = it.trim().ifEmpty { null } }
    when (status) {
      "COMPLETED", "FAILED" -> {
        job.completedAt = Instant.now()
      }

      "QUEUED", "RUNNING" -> {
        job.completedAt = null
      }
    }
    val saved = replayJobRepository.save(job)
    if (status == "COMPLETED" && !wasCompleted) {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "adapterhub.replay_completed",
          occurredAt = Instant.now(),
          source = "adapterhub",
          entityType = "replay_job",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "replayJobId" to saved.id,
              "dlqMessageId" to saved.dlqMessageId,
              "status" to saved.status,
              "notes" to saved.notes,
              "location" to "ADAPTER_HUB",
            ),
        ),
      )
    }
    return ReplayJobDto.from(saved)
  }

  // --- Webhooks ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun webhooks(
    hospitalId: UUID,
    status: String?,
    eventType: String?,
  ): List<WebhookSubscriptionDto> {
    val st = normalized(status)
    if (st != null) require(st in WEBHOOK_STATUSES) { "ADAPTERHUB_WEBHOOK_STATUS_INVALID" }
    val evt = trimmed(eventType)
    return webhookSubscriptionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { evt == null || it.eventType == evt }
      .map { WebhookSubscriptionDto.from(it) }
  }

  @Transactional
  fun createWebhook(
    hospitalId: UUID,
    req: WebhookSubscriptionRequest,
  ): WebhookSubscriptionDto {
    val eventType = req.eventType?.trim().orEmpty()
    require(eventType.isNotEmpty() && eventType.length <= 120) { "ADAPTERHUB_EVENT_TYPE_INVALID" }
    val callbackUrl = req.callbackUrl?.trim().orEmpty()
    require(callbackUrl.startsWith("https://") || callbackUrl.startsWith("http://")) { "ADAPTERHUB_CALLBACK_URL_INVALID" }
    require(callbackUrl.length <= 300) { "ADAPTERHUB_CALLBACK_URL_INVALID" }
    val status = normalized(req.status) ?: "ACTIVE"
    require(status in WEBHOOK_STATUSES) { "ADAPTERHUB_WEBHOOK_STATUS_INVALID" }
    val saved =
      webhookSubscriptionRepository.save(
        AdapterWebhookSubscription(
          hospitalId = hospitalId,
          eventType = eventType,
          callbackUrl = callbackUrl,
          secretRef =
            req.secretRef
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return WebhookSubscriptionDto.from(saved)
  }

  @Transactional
  fun updateWebhookStatus(
    id: UUID,
    hospitalId: UUID,
    req: AdapterStatusRequest,
  ): WebhookSubscriptionDto {
    val status = normalized(req.status).orEmpty()
    require(status in WEBHOOK_STATUSES) { "ADAPTERHUB_WEBHOOK_STATUS_INVALID" }
    val subscription =
      webhookSubscriptionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ADAPTERHUB_WEBHOOK_NOT_FOUND")
    subscription.status = status
    return WebhookSubscriptionDto.from(webhookSubscriptionRepository.save(subscription))
  }

  @Transactional(readOnly = true)
  fun webhookDeliveries(
    hospitalId: UUID,
    subscriptionId: UUID?,
    status: String?,
  ): List<WebhookDeliveryDto> {
    val st = normalized(status)
    if (st != null) require(st in DELIVERY_STATUSES) { "ADAPTERHUB_DELIVERY_STATUS_INVALID" }
    return webhookDeliveryRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { subscriptionId == null || it.subscriptionId == subscriptionId }
      .filter { st == null || it.status == st }
      .map { WebhookDeliveryDto.from(it) }
  }

  @Transactional
  fun createWebhookDelivery(
    hospitalId: UUID,
    req: WebhookDeliveryRequest,
  ): WebhookDeliveryDto {
    req.subscriptionId?.let { subId ->
      webhookSubscriptionRepository.findByIdAndHospitalId(subId, hospitalId)
        ?: throw IllegalArgumentException("ADAPTERHUB_WEBHOOK_NOT_FOUND")
    }
    val status = normalized(req.status) ?: "PENDING"
    require(status in DELIVERY_STATUSES) { "ADAPTERHUB_DELIVERY_STATUS_INVALID" }
    val attempts = req.attempts ?: 0
    require(attempts >= 0) { "ADAPTERHUB_ATTEMPTS_INVALID" }
    val now = Instant.now()
    val saved =
      webhookDeliveryRepository.save(
        AdapterWebhookDelivery(
          hospitalId = hospitalId,
          subscriptionId = req.subscriptionId,
          eventId =
            req.eventId
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          status = status,
          attempts = attempts,
          deliveredAt = if (status == "DELIVERED") req.deliveredAt ?: now else req.deliveredAt,
          lastError = req.lastError?.trim()?.ifEmpty { null },
        ),
      )
    return WebhookDeliveryDto.from(saved)
  }

  // --- API clients ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun apiClients(
    hospitalId: UUID,
    status: String?,
  ): List<ApiClientDto> {
    val st = normalized(status)
    if (st != null) require(st in CLIENT_STATUSES) { "ADAPTERHUB_CLIENT_STATUS_INVALID" }
    return apiClientRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ApiClientDto.from(it) }
  }

  @Transactional
  fun createApiClient(
    hospitalId: UUID,
    req: ApiClientRequest,
  ): ApiClientDto {
    val name = req.clientName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "ADAPTERHUB_CLIENT_NAME_INVALID" }
    val clientId = req.clientId?.trim().orEmpty()
    require(clientId.isNotEmpty() && clientId.length <= 120) { "ADAPTERHUB_CLIENT_ID_INVALID" }
    val status = normalized(req.status) ?: "ACTIVE"
    require(status in CLIENT_STATUSES) { "ADAPTERHUB_CLIENT_STATUS_INVALID" }
    val saved =
      apiClientRepository.save(
        AdapterApiClient(
          hospitalId = hospitalId,
          clientName = name,
          clientId = clientId,
          scopes =
            req.scopes
              ?.trim()
              ?.take(600)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return ApiClientDto.from(saved)
  }

  // --- Certifications ------------------------------------------------------
  @Transactional(readOnly = true)
  fun certifications(
    hospitalId: UUID,
    adapterCode: String?,
    status: String?,
  ): List<CertificationDto> {
    val st = normalized(status)
    if (st != null) require(st in CERTIFICATION_STATUSES) { "ADAPTERHUB_CERTIFICATION_STATUS_INVALID" }
    val code = normalized(adapterCode)
    return certificationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { code == null || it.adapterCode == code }
      .map { CertificationDto.from(it) }
  }

  @Transactional
  fun createCertification(
    hospitalId: UUID,
    req: CertificationRequest,
  ): CertificationDto {
    val code = normalized(req.adapterCode).orEmpty()
    require(code.isNotEmpty() && code.length <= 40) { "ADAPTERHUB_ADAPTER_CODE_INVALID" }
    val type = req.certificationType?.trim().orEmpty()
    require(type.isNotEmpty() && type.length <= 80) { "ADAPTERHUB_CERTIFICATION_TYPE_INVALID" }
    val status = normalized(req.status) ?: "PENDING"
    require(status in CERTIFICATION_STATUSES) { "ADAPTERHUB_CERTIFICATION_STATUS_INVALID" }
    val saved =
      certificationRepository.save(
        AdapterCertificationRecord(
          hospitalId = hospitalId,
          adapterCode = code,
          certificationType = type,
          certificateRef =
            req.certificateRef
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          validUntil = req.validUntil,
          status = status,
          verifiedAt = if (status == "CERTIFIED") Instant.now() else null,
        ),
      )
    return CertificationDto.from(saved)
  }

  @Transactional
  fun updateCertificationStatus(
    id: UUID,
    hospitalId: UUID,
    req: CertificationStatusRequest,
  ): CertificationDto {
    val status = normalized(req.status).orEmpty()
    require(status in CERTIFICATION_STATUSES) { "ADAPTERHUB_CERTIFICATION_STATUS_INVALID" }
    val record =
      certificationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("ADAPTERHUB_CERTIFICATION_NOT_FOUND")
    record.status = status
    req.certificateRef?.let { record.certificateRef = it.trim().take(160).ifEmpty { null } }
    req.validUntil?.let { record.validUntil = it }
    record.verifiedAt =
      when (status) {
        "CERTIFIED" -> record.verifiedAt ?: Instant.now()
        "PENDING" -> null
        else -> record.verifiedAt
      }
    return CertificationDto.from(certificationRepository.save(record))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val adapters = adapterConfigRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val runs = adapterRunRepository.findByHospitalIdOrderByRanAtDesc(hospitalId)
    val dlq = dlqMessageRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val replays = replayJobRepository.findByHospitalIdOrderByRequestedAtDesc(hospitalId)
    val webhooks = webhookSubscriptionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val deliveries = webhookDeliveryRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val clients = apiClientRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val certifications = certificationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activeAdapters" to adapters.count { it.status == "ACTIVE" },
      "degradedAdapters" to adapters.count { it.status == "DEGRADED" },
      "failedRuns" to runs.count { it.status == "FAILED" },
      "openDlq" to dlq.count { it.status == "OPEN" || it.status == "RETRYING" },
      "queuedReplays" to replays.count { it.status == "QUEUED" || it.status == "RUNNING" },
      "activeWebhooks" to webhooks.count { it.status == "ACTIVE" },
      "failedDeliveries" to deliveries.count { it.status == "FAILED" },
      "activeClients" to clients.count { it.status == "ACTIVE" },
      "certifiedAdapters" to certifications.count { it.status == "CERTIFIED" },
      "pendingCertifications" to certifications.count { it.status == "PENDING" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalized(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  private fun trimmed(value: String?): String? = value?.trim()?.ifEmpty { null }
}
