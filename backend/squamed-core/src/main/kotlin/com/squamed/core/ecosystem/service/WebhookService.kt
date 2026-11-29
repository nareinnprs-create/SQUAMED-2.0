package com.squamed.core.ecosystem.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.ecosystem.domain.WebhookDelivery
import com.squamed.core.ecosystem.domain.WebhookEndpoint
import com.squamed.core.ecosystem.repository.AppRegistrationRepository
import com.squamed.core.ecosystem.repository.WebhookDeliveryRepository
import com.squamed.core.ecosystem.repository.WebhookEndpointRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.EventCatalog
import jakarta.annotation.PostConstruct
import jakarta.annotation.PreDestroy
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class WebhookView(
  val id: UUID?,
  val appId: UUID,
  val url: String,
  val eventTypes: List<String>,
  val status: String,
)

data class WebhookRegistration(
  val endpoint: WebhookView,
  // Shown once: the receiver needs it to verify the signature.
  val signingSecret: String,
)

data class DeliveryView(
  val id: UUID?,
  val eventId: UUID,
  val eventType: String,
  val status: String,
  val attempts: Int,
  val lastError: String?,
)

/**
 * 08.01: outbound webhooks. Every delivery is signed with HMAC-SHA256 over the exact body, recorded
 * per attempt, and retried a bounded number of times - an endpoint that is down does not lose the
 * event silently, and one that keeps failing stops being retried forever.
 */
@Service
class WebhookService(
  private val endpointRepository: WebhookEndpointRepository,
  private val deliveryRepository: WebhookDeliveryRepository,
  private val appRepository: AppRegistrationRepository,
  private val objectMapper: ObjectMapper,
) {
  companion object {
    private const val MAX_ATTEMPTS = 3
    private const val RETRY_BATCH = 20
    private val RANDOM = SecureRandom()
    private val CLIENT: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build()
  }

  // Own thread, not the shared Spring scheduler: a retry blocks on a third-party HTTP call, and
  // the default scheduler pool is one thread - it would starve the audit-chain batcher (250 ms).
  private val retryExecutor: ScheduledExecutorService =
    Executors.newSingleThreadScheduledExecutor { runnable ->
      Thread(runnable, "webhook-retry").apply { isDaemon = true }
    }

  @PostConstruct
  fun startRetryLoop() {
    retryExecutor.scheduleWithFixedDelay({ runCatching { retryFailed() } }, 60, 60, TimeUnit.SECONDS)
  }

  @PreDestroy
  fun stopRetryLoop() {
    retryExecutor.shutdownNow()
  }

  fun endpoints(appId: UUID): List<WebhookView> = endpointRepository.findByAppIdOrderByCreatedAtDesc(appId).map(::view)

  @Transactional
  fun register(
    appId: UUID,
    url: String,
    eventTypes: List<String>,
    actorId: UUID?,
  ): WebhookRegistration {
    val app = appRepository.findById(appId).orElseThrow { IllegalArgumentException("DEVELOPER_APP_NOT_FOUND") }
    require(app.status == "ACTIVE") { "DEVELOPER_APP_SUSPENDED" }
    val uri = runCatching { URI(url) }.getOrNull()
    require(uri != null && (uri.scheme == "http" || uri.scheme == "https") && !uri.host.isNullOrBlank()) { "WEBHOOK_URL_INVALID" }
    require(eventTypes.isNotEmpty()) { "WEBHOOK_EVENTS_REQUIRED" }
    val known = EventCatalog.all().map { it.wireName }.toSet()
    val unknown = eventTypes.filterNot { it in known }
    require(unknown.isEmpty()) { "WEBHOOK_EVENT_NOT_IN_CATALOG: ${unknown.joinToString(",")}" }
    val secret = "whsec_" + randomToken(24)
    val endpoint =
      endpointRepository.save(
        WebhookEndpoint(
          appId = appId,
          url = url,
          signingSecret = secret,
          eventTypes = eventTypes.joinToString(","),
        ).also { it.createdBy = actorId },
      )
    return WebhookRegistration(view(endpoint), secret)
  }

  fun deliveries(endpointId: UUID): List<DeliveryView> = deliveryRepository.findByEndpointIdOrderByCreatedAtDesc(endpointId).map(::view)

  /** Called by the event bridge for every domain event. */
  fun fanOut(event: DomainEvent) {
    val endpoints = endpointRepository.findByStatus("ACTIVE").filter { event.eventType in typesOf(it) }
    endpoints.forEach { endpoint ->
      if (deliveryRepository.findByEndpointIdAndEventId(endpoint.id!!, event.eventId) != null) return@forEach
      val delivery =
        deliveryRepository.save(
          WebhookDelivery(endpointId = endpoint.id!!, eventId = event.eventId, eventType = event.eventType),
        )
      attempt(endpoint, delivery, event)
    }
  }

  /** Retry pass for failed deliveries; bounded so a dead endpoint cannot be hammered forever. */
  fun retryFailed() {
    val failed = deliveryRepository.findByStatusAndAttemptsLessThanOrderByCreatedAtAsc("FAILED", MAX_ATTEMPTS).take(RETRY_BATCH)
    failed.forEach { delivery ->
      val endpoint = endpointRepository.findById(delivery.endpointId).orElse(null) ?: return@forEach
      val event =
        DomainEvent(
          eventId = delivery.eventId,
          eventType = delivery.eventType,
          occurredAt = Instant.now(),
          source = "webhook-retry",
          entityType = "WebhookDelivery",
          entityId = delivery.id,
        )
      attempt(endpoint, delivery, event)
    }
  }

  private fun attempt(
    endpoint: WebhookEndpoint,
    delivery: WebhookDelivery,
    event: DomainEvent,
  ) {
    val body =
      objectMapper.writeValueAsString(
        mapOf(
          "eventId" to event.eventId,
          "eventType" to event.eventType,
          "occurredAt" to event.occurredAt,
          "hospitalId" to event.hospitalId,
          "entityType" to event.entityType,
          "entityId" to event.entityId,
          "payload" to event.payload,
        ),
      )
    delivery.attempts += 1
    try {
      val request =
        HttpRequest
          .newBuilder(URI(endpoint.url))
          .timeout(Duration.ofSeconds(5))
          .header("Content-Type", "application/json")
          .header("X-Squamed-Event", event.eventType)
          .header("X-Squamed-Signature", "sha256=" + sign(endpoint.signingSecret, body))
          .POST(HttpRequest.BodyPublishers.ofString(body))
          .build()
      val response = CLIENT.send(request, HttpResponse.BodyHandlers.discarding())
      if (response.statusCode() in 200..299) {
        delivery.status = "SENT"
        delivery.lastError = null
      } else {
        delivery.status = "FAILED"
        delivery.lastError = "HTTP ${response.statusCode()}".take(400)
      }
    } catch (e: Exception) {
      delivery.status = "FAILED"
      delivery.lastError = (e.message ?: e.javaClass.simpleName).take(400)
    }
    deliveryRepository.save(delivery)
  }

  private fun sign(
    secret: String,
    body: String,
  ): String {
    val mac = Mac.getInstance("HmacSHA256")
    mac.init(SecretKeySpec(secret.toByteArray(), "HmacSHA256"))
    return Base64.getEncoder().encodeToString(mac.doFinal(body.toByteArray()))
  }

  private fun randomToken(bytes: Int): String {
    val buffer = ByteArray(bytes)
    RANDOM.nextBytes(buffer)
    return Base64.getUrlEncoder().withoutPadding().encodeToString(buffer)
  }

  private fun typesOf(endpoint: WebhookEndpoint): List<String> =
    endpoint.eventTypes
      .split(',')
      .map { it.trim() }
      .filter { it.isNotEmpty() }

  private fun view(endpoint: WebhookEndpoint): WebhookView = WebhookView(endpoint.id, endpoint.appId, endpoint.url, typesOf(endpoint), endpoint.status)

  private fun view(delivery: WebhookDelivery): DeliveryView =
    DeliveryView(delivery.id, delivery.eventId, delivery.eventType, delivery.status, delivery.attempts, delivery.lastError)
}
