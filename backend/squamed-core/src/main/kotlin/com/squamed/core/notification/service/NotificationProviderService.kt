package com.squamed.core.notification.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.databind.node.JsonNodeFactory
import com.squamed.core.notification.api.ProviderConfigUpsertDto
import com.squamed.core.notification.api.ProviderConfigView
import com.squamed.core.notification.domain.NotificationProviderConfig
import com.squamed.core.notification.repository.NotificationProviderConfigRepository
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.mail.javamail.JavaMailSenderImpl
import org.springframework.mail.javamail.MimeMessageHelper
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.util.Base64
import java.util.Properties
import java.util.UUID

data class ProviderSendOutcome(
  val status: String,
  val provider: String,
  val providerRef: String?,
  val error: String?,
)

private data class ResolvedProvider(
  val mode: String,
  val provider: String,
  val config: Map<String, String>,
)

/**
 * Outbound channel provider abstraction: Twilio SMS, WhatsApp Cloud API, SMTP email and the legacy
 * generic HTTP endpoints. When credentials are absent (or provider=sandbox) the send is simulated
 * in sandbox mode and the ledger records provider=sandbox - never a silent skip.
 */
@Service
class NotificationProviderService(
  private val providerRepository: NotificationProviderConfigRepository,
  private val objectMapper: ObjectMapper,
  private val mailSender: JavaMailSender?,
  @Value("\${squamed.channels.sms.provider:}") private val envSmsProvider: String,
  @Value("\${squamed.channels.sms.url:}") private val smsUrl: String,
  @Value("\${squamed.channels.sms.api-key:}") private val smsApiKey: String,
  @Value("\${squamed.channels.sms.twilio.account-sid:}") private val twilioAccountSid: String,
  @Value("\${squamed.channels.sms.twilio.auth-token:}") private val twilioAuthToken: String,
  @Value("\${squamed.channels.sms.twilio.from-number:}") private val twilioFromNumber: String,
  @Value("\${squamed.channels.whatsapp.provider:}") private val envWhatsappProvider: String,
  @Value("\${squamed.channels.whatsapp.url:}") private val whatsappUrl: String,
  @Value("\${squamed.channels.whatsapp.token:}") private val whatsappToken: String,
  @Value("\${squamed.channels.whatsapp.cloud.access-token:}") private val whatsappCloudToken: String,
  @Value("\${squamed.channels.whatsapp.cloud.phone-number-id:}") private val whatsappPhoneNumberId: String,
  @Value("\${squamed.channels.whatsapp.cloud.api-version:}") private val whatsappApiVersion: String,
  @Value("\${squamed.channels.email.provider:}") private val envEmailProvider: String,
  @Value("\${spring.mail.host:}") private val mailHost: String,
  @Value("\${spring.mail.port:587}") private val mailPort: String,
  @Value("\${spring.mail.username:}") private val mailUsername: String,
  @Value("\${spring.mail.password:}") private val mailPassword: String,
  @Value("\${spring.mail.properties.mail.smtp.from:}") private val mailFrom: String,
  @Value("\${squamed.channels.push.url:}") private val pushUrl: String,
) {
  private val logger = LoggerFactory.getLogger(javaClass)
  private val http: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()

  companion object {
    const val MASK = "********"
    val CHANNELS: List<String> = listOf("sms", "whatsapp", "email", "push")

    fun supportedProviders(channel: String): List<String> =
      when (channel.lowercase()) {
        "sms" -> listOf("sandbox", "twilio", "generic_http")
        "whatsapp" -> listOf("sandbox", "whatsapp_cloud", "generic_http")
        "email" -> listOf("sandbox", "smtp")
        "push" -> listOf("sandbox", "generic_http")
        else -> emptyList()
      }

    fun isSecretKey(key: String): Boolean = Regex("(?i).*(token|secret|password|api_?key)$").matches(key)
  }

  @Transactional(readOnly = true)
  fun listProviders(hospitalId: UUID): List<ProviderConfigView> {
    val rows = providerRepository.findByHospitalIdOrderByChannelAsc(hospitalId).associateBy { it.channel }
    return CHANNELS.map { channel -> viewFor(hospitalId, channel, rows[channel]) }
  }

  @Transactional
  fun upsertProvider(
    hospitalId: UUID,
    channel: String,
    dto: ProviderConfigUpsertDto,
    actorId: UUID?,
  ): ProviderConfigView {
    val ch = channel.lowercase()
    if (ch !in CHANNELS) throw IllegalArgumentException("NOTIFICATION_INVALID_CHANNEL: $channel")
    val existing = providerRepository.findByHospitalIdAndChannel(hospitalId, ch)
    val provider = (
      dto.provider
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null } ?: existing?.provider ?: "sandbox"
    )
    if (provider !in supportedProviders(ch)) throw IllegalArgumentException("NOTIFICATION_PROVIDER_INVALID: $provider")
    val merged = linkedMapOf<String, String>()
    existing?.config?.fields()?.forEach { (key, value) -> if (!value.isNull) merged[key] = value.asText() }
    dto.config?.forEach { (rawKey, rawValue) ->
      val key = rawKey.trim()
      if (key.isEmpty()) return@forEach
      val value = rawValue?.trim().orEmpty()
      if (isSecretKey(key) && (value.isEmpty() || value == MASK)) return@forEach
      if (value.isEmpty()) merged.remove(key) else merged[key] = value
    }
    val failoverProvider =
      if (dto.failoverProvider != null) {
        dto.failoverProvider
          .trim()
          .lowercase()
          .ifEmpty { null }
      } else {
        existing?.failoverProvider
      }
    if (failoverProvider != null && failoverProvider !in supportedProviders(ch)) {
      throw IllegalArgumentException("NOTIFICATION_PROVIDER_INVALID: $failoverProvider")
    }
    val failoverMerged = linkedMapOf<String, String>()
    existing?.failoverConfig?.fields()?.forEach { (key, value) -> if (!value.isNull) failoverMerged[key] = value.asText() }
    dto.failoverConfig?.forEach { (rawKey, rawValue) ->
      val key = rawKey.trim()
      if (key.isEmpty()) return@forEach
      val value = rawValue?.trim().orEmpty()
      if (isSecretKey(key) && (value.isEmpty() || value == MASK)) return@forEach
      if (value.isEmpty()) failoverMerged.remove(key) else failoverMerged[key] = value
    }
    val failoverNode = objectMapper.valueToTree<JsonNode>(failoverMerged)
    val node = objectMapper.valueToTree<JsonNode>(merged)
    val entity =
      existing?.also {
        it.provider = provider
        dto.enabled?.let { enabled -> it.enabled = enabled }
        it.config = node
        it.failoverProvider = failoverProvider
        it.failoverConfig = failoverNode
        it.updatedBy = actorId
      } ?: NotificationProviderConfig(
        hospitalId = hospitalId,
        channel = ch,
        provider = provider,
        enabled = dto.enabled ?: true,
        config = node,
        failoverProvider = failoverProvider,
        failoverConfig = failoverNode,
      ).also {
        it.createdBy = actorId
        it.updatedBy = actorId
      }
    return viewFor(hospitalId, ch, providerRepository.save(entity))
  }

  fun send(
    hospitalId: UUID?,
    channel: String,
    to: String,
    subject: String,
    body: String,
  ): ProviderSendOutcome {
    val ch = channel.lowercase()
    val resolved = resolve(hospitalId, ch)
    if (resolved.mode == "DISABLED") {
      return ProviderSendOutcome("SKIPPED_PROVIDER_DISABLED", resolved.provider, null, "Provider disabled for $ch")
    }
    val primary = deliver(ch, resolved, to, subject, body)
    if (primary.status == "SENT") return primary
    // Failover: when the primary live provider fails, try each configured secondary in order
    // (comma-separated failoverProvider supports a short provider chain) before returning FAILED.
    val row = hospitalId?.let { providerRepository.findByHospitalIdAndChannel(it, ch) }
    val failoverProviders =
      row
        ?.failoverProvider
        ?.split(',')
        ?.map { it.trim().lowercase() }
        ?.filter { it.isNotEmpty() && it != resolved.provider && it in supportedProviders(ch) }
        ?.distinct()
        .orEmpty()
    if (failoverProviders.isNotEmpty()) {
      val effective = linkedMapOf<String, String>()
      effective.putAll(envConfig(ch))
      row?.failoverConfig?.fields()?.forEach { (key, value) -> if (!value.isNull && value.asText().isNotBlank()) effective[key] = value.asText() }
      val errors = mutableListOf("primary(${resolved.provider}): ${primary.error}")
      for (failoverProvider in failoverProviders) {
        val mode =
          when {
            failoverProvider == "sandbox" -> "SANDBOX"
            isLive(ch, failoverProvider, effective) -> "LIVE"
            else -> "SANDBOX"
          }
        val secondary = deliver(ch, ResolvedProvider(mode, failoverProvider, effective), to, subject, body)
        if (secondary.status == "SENT") {
          logger.info("Notification failover succeeded channel={} primary={} failover={}", ch, resolved.provider, failoverProvider)
          return secondary
        }
        errors += "failover($failoverProvider): ${secondary.error}"
      }
      return ProviderSendOutcome("FAILED", failoverProviders.last(), null, errors.joinToString("; ").take(1000))
    }
    return primary
  }

  private fun deliver(
    ch: String,
    resolved: ResolvedProvider,
    to: String,
    subject: String,
    body: String,
  ): ProviderSendOutcome {
    if (resolved.mode != "LIVE") {
      val ref = "sandbox:$ch:${UUID.randomUUID().toString().take(8)}"
      logger.info("Notification sandbox send channel={} provider={} to={} subject={}", ch, resolved.provider, maskAddress(to), subject)
      return ProviderSendOutcome("SENT", "sandbox", ref, null)
    }
    return try {
      when (ch) {
        "sms" -> {
          if (resolved.provider == "twilio") {
            val ref = sendTwilio(resolved.config, to, "$subject: $body".trim())
            ProviderSendOutcome("SENT", "twilio", ref, null)
          } else {
            val ref = sendGenericHttp(resolved.config, to, "$subject: $body".trim())
            ProviderSendOutcome("SENT", "generic_http", ref, null)
          }
        }

        "whatsapp" -> {
          if (resolved.provider == "whatsapp_cloud") {
            val ref = sendWhatsAppCloud(resolved.config, to, "$subject: $body".trim())
            ProviderSendOutcome("SENT", "whatsapp_cloud", ref, null)
          } else {
            val ref = sendGenericHttp(resolved.config, to, "$subject: $body".trim())
            ProviderSendOutcome("SENT", "generic_http", ref, null)
          }
        }

        "email" -> {
          sendSmtp(resolved.config, to, subject, body)
          ProviderSendOutcome("SENT", "smtp", "smtp", null)
        }

        "push" -> {
          val ref = sendGenericPush(resolved.config, to, subject, body)
          ProviderSendOutcome("SENT", "generic_http", ref, null)
        }

        else -> {
          ProviderSendOutcome("FAILED", resolved.provider, null, "NOTIFICATION_INVALID_CHANNEL: $ch")
        }
      }
    } catch (e: Exception) {
      ProviderSendOutcome("FAILED", resolved.provider, null, (e.message ?: "PROVIDER_ERROR").take(1000))
    }
  }

  private fun viewFor(
    hospitalId: UUID,
    channel: String,
    row: NotificationProviderConfig?,
  ): ProviderConfigView {
    val resolved = resolve(hospitalId, channel)
    val stored = linkedMapOf<String, String>()
    row?.config?.fields()?.forEach { (key, value) -> if (!value.isNull) stored[key] = value.asText() }
    val masked = linkedMapOf<String, String?>()
    val secrets = mutableListOf<String>()
    stored.forEach { (key, value) ->
      if (isSecretKey(key)) {
        if (value.isNotBlank()) {
          masked[key] = MASK
          secrets += key
        } else {
          masked[key] = ""
        }
      } else {
        masked[key] = value
      }
    }
    val failoverStored = linkedMapOf<String, String>()
    row?.failoverConfig?.fields()?.forEach { (key, value) -> if (!value.isNull) failoverStored[key] = value.asText() }
    val failoverMasked = linkedMapOf<String, String?>()
    val failoverSecrets = mutableListOf<String>()
    failoverStored.forEach { (key, value) ->
      if (isSecretKey(key)) {
        if (value.isNotBlank()) {
          failoverMasked[key] = MASK
          failoverSecrets += key
        } else {
          failoverMasked[key] = ""
        }
      } else {
        failoverMasked[key] = value
      }
    }
    val failoverProvider =
      row
        ?.failoverProvider
        ?.trim()
        ?.lowercase()
        ?.ifEmpty { null }
    val failoverMode =
      if (failoverProvider == null) {
        null
      } else {
        val effective = linkedMapOf<String, String>()
        effective.putAll(envConfig(channel))
        failoverStored.forEach { (key, value) -> if (value.isNotBlank()) effective[key] = value }
        when {
          failoverProvider == "sandbox" -> "SANDBOX"
          isLive(channel, failoverProvider, effective) -> "LIVE"
          else -> "SANDBOX"
        }
      }
    return ProviderConfigView(
      channel = channel,
      provider = resolved.provider,
      enabled = row?.enabled ?: true,
      mode = resolved.mode,
      liveReady = resolved.mode == "LIVE",
      config = masked,
      secretsConfigured = secrets,
      supportedProviders = supportedProviders(channel),
      failoverProvider = failoverProvider,
      failoverMode = failoverMode,
      failoverConfig = failoverMasked,
      failoverSecretsConfigured = failoverSecrets,
      updatedAt = row?.updatedAt,
    )
  }

  private fun resolve(
    hospitalId: UUID?,
    channel: String,
  ): ResolvedProvider {
    val row = hospitalId?.let { providerRepository.findByHospitalIdAndChannel(it, channel) }
    val env = envConfig(channel)
    val stored = linkedMapOf<String, String>()
    row?.config?.fields()?.forEach { (key, value) -> if (!value.isNull) stored[key] = value.asText() }
    val effective = linkedMapOf<String, String>()
    effective.putAll(env)
    stored.forEach { (key, value) -> if (value.isNotBlank()) effective[key] = value }
    val provider = (row?.provider ?: envDefaultProvider(channel)).lowercase()
    if (row != null && !row.enabled) return ResolvedProvider("DISABLED", provider, effective)
    if (provider == "sandbox") return ResolvedProvider("SANDBOX", provider, effective)
    return ResolvedProvider(if (isLive(channel, provider, effective)) "LIVE" else "SANDBOX", provider, effective)
  }

  private fun isLive(
    channel: String,
    provider: String,
    effective: Map<String, String>,
  ): Boolean =
    when (channel) {
      "sms" -> {
        when (provider) {
          "twilio" -> listOf("accountSid", "authToken", "fromNumber").all { !effective[it].isNullOrBlank() }
          "generic_http" -> !effective["url"].isNullOrBlank()
          else -> false
        }
      }

      "whatsapp" -> {
        when (provider) {
          "whatsapp_cloud" -> listOf("accessToken", "phoneNumberId").all { !effective[it].isNullOrBlank() }
          "generic_http" -> !effective["url"].isNullOrBlank()
          else -> false
        }
      }

      "email" -> {
        when (provider) {
          "smtp" -> !effective["host"].isNullOrBlank() || mailHost.isNotBlank() || mailSender != null
          else -> false
        }
      }

      "push" -> {
        provider == "generic_http" && !effective["url"].isNullOrBlank()
      }

      else -> {
        false
      }
    }

  private fun envDefaultProvider(channel: String): String =
    when (channel) {
      "sms" -> {
        envSmsProvider.ifBlank {
          when {
            twilioAccountSid.isNotBlank() && twilioAuthToken.isNotBlank() && twilioFromNumber.isNotBlank() -> "twilio"
            smsUrl.isNotBlank() -> "generic_http"
            else -> "sandbox"
          }
        }
      }

      "whatsapp" -> {
        envWhatsappProvider.ifBlank {
          when {
            whatsappCloudToken.isNotBlank() && whatsappPhoneNumberId.isNotBlank() -> "whatsapp_cloud"
            whatsappUrl.isNotBlank() -> "generic_http"
            else -> "sandbox"
          }
        }
      }

      "email" -> {
        envEmailProvider.ifBlank {
          if (mailHost.isNotBlank() || mailSender != null) "smtp" else "sandbox"
        }
      }

      "push" -> {
        if (pushUrl.isNotBlank()) "generic_http" else "sandbox"
      }

      else -> {
        "sandbox"
      }
    }

  private fun envConfig(channel: String): Map<String, String> =
    when (channel) {
      "sms" -> {
        mapOf(
          "accountSid" to twilioAccountSid,
          "authToken" to twilioAuthToken,
          "fromNumber" to twilioFromNumber,
          "url" to smsUrl,
          "apiKey" to smsApiKey,
        )
      }

      "whatsapp" -> {
        mapOf(
          "accessToken" to whatsappCloudToken,
          "phoneNumberId" to whatsappPhoneNumberId,
          "apiVersion" to whatsappApiVersion,
          "url" to whatsappUrl,
          "apiKey" to whatsappToken,
        )
      }

      "email" -> {
        mapOf(
          "host" to mailHost,
          "port" to mailPort,
          "username" to mailUsername,
          "password" to mailPassword,
          "from" to mailFrom,
        )
      }

      "push" -> {
        mapOf("url" to pushUrl)
      }

      else -> {
        emptyMap()
      }
    }

  private fun sendTwilio(
    config: Map<String, String>,
    to: String,
    message: String,
  ): String {
    val accountSid = config["accountSid"] ?: throw IllegalStateException("TWILIO_ACCOUNT_SID_MISSING")
    val authToken = config["authToken"] ?: throw IllegalStateException("TWILIO_AUTH_TOKEN_MISSING")
    val from = config["fromNumber"] ?: throw IllegalStateException("TWILIO_FROM_NUMBER_MISSING")
    val baseUrl = config["baseUrl"]?.trim()?.trimEnd('/')?.ifBlank { null } ?: "https://api.twilio.com"
    val url = "$baseUrl/2010-04-01/Accounts/$accountSid/Messages.json"
    val form =
      listOf("To" to to, "From" to from, "Body" to message)
        .joinToString("&") { (key, value) -> "${enc(key)}=${enc(value)}" }
    val basic = Base64.getEncoder().encodeToString("$accountSid:$authToken".toByteArray(StandardCharsets.UTF_8))
    val request =
      HttpRequest
        .newBuilder(URI.create(url))
        .timeout(Duration.ofSeconds(15))
        .header("Content-Type", "application/x-www-form-urlencoded")
        .header("Authorization", "Basic $basic")
        .POST(HttpRequest.BodyPublishers.ofString(form))
        .build()
    val response = http.send(request, HttpResponse.BodyHandlers.ofString())
    if (response.statusCode() !in 200..299) throw IllegalStateException("TWILIO_PROVIDER_ERROR: HTTP ${response.statusCode()}")
    val sid = runCatching { objectMapper.readTree(response.body()).path("sid").asText("") }.getOrDefault("")
    return (sid.ifBlank { response.body() }).take(255)
  }

  private fun sendWhatsAppCloud(
    config: Map<String, String>,
    to: String,
    message: String,
  ): String {
    val accessToken = config["accessToken"] ?: throw IllegalStateException("WHATSAPP_CLOUD_TOKEN_MISSING")
    val phoneNumberId = config["phoneNumberId"] ?: throw IllegalStateException("WHATSAPP_CLOUD_PHONE_ID_MISSING")
    val apiVersion = config["apiVersion"]?.trim()?.ifBlank { null } ?: "v19.0"
    val baseUrl = config["baseUrl"]?.trim()?.trimEnd('/')?.ifBlank { null } ?: "https://graph.facebook.com"
    val payload =
      objectMapper
        .createObjectNode()
        .apply {
          put("messaging_product", "whatsapp")
          put("recipient_type", "individual")
          put("to", to)
          put("type", "text")
          putObject("text").put("body", message)
        }.toString()
    val request =
      HttpRequest
        .newBuilder(URI.create("$baseUrl/$apiVersion/$phoneNumberId/messages"))
        .timeout(Duration.ofSeconds(15))
        .header("Content-Type", "application/json")
        .header("Authorization", "Bearer $accessToken")
        .POST(HttpRequest.BodyPublishers.ofString(payload))
        .build()
    val response = http.send(request, HttpResponse.BodyHandlers.ofString())
    if (response.statusCode() !in 200..299) throw IllegalStateException("WHATSAPP_CLOUD_ERROR: HTTP ${response.statusCode()}")
    val id =
      runCatching {
        objectMapper
          .readTree(response.body())
          .path("messages")
          .firstOrNull()
          ?.path("id")
          ?.asText("")
      }.getOrNull().orEmpty()
    return (id.ifBlank { response.body() }).take(255)
  }

  private fun sendGenericHttp(
    config: Map<String, String>,
    to: String,
    message: String,
  ): String {
    val url = config["url"]?.trim()?.ifBlank { null } ?: throw IllegalStateException("PROVIDER_URL_MISSING")
    val payload =
      objectMapper
        .createObjectNode()
        .apply {
          put("to", to)
          put("message", message)
        }.toString()
    val apiKey = config["apiKey"].orEmpty()
    val request =
      HttpRequest
        .newBuilder(URI.create(url))
        .timeout(Duration.ofSeconds(15))
        .header("Content-Type", "application/json")
        .apply { if (apiKey.isNotBlank()) header("Authorization", "Bearer $apiKey") }
        .POST(HttpRequest.BodyPublishers.ofString(payload))
        .build()
    val response = http.send(request, HttpResponse.BodyHandlers.ofString())
    if (response.statusCode() !in 200..299) throw IllegalStateException("SMS_PROVIDER_ERROR: HTTP ${response.statusCode()}")
    return response.body().take(255)
  }

  private fun sendGenericPush(
    config: Map<String, String>,
    to: String,
    title: String,
    body: String,
  ): String {
    val url = config["url"]?.trim()?.ifBlank { null } ?: throw IllegalStateException("PROVIDER_URL_MISSING")
    val payload =
      objectMapper
        .createObjectNode()
        .apply {
          put("to", to)
          put("title", title)
          put("body", body)
        }.toString()
    val apiKey = config["apiKey"].orEmpty()
    val request =
      HttpRequest
        .newBuilder(URI.create(url))
        .timeout(Duration.ofSeconds(15))
        .header("Content-Type", "application/json")
        .apply { if (apiKey.isNotBlank()) header("Authorization", "Bearer $apiKey") }
        .POST(HttpRequest.BodyPublishers.ofString(payload))
        .build()
    val response = http.send(request, HttpResponse.BodyHandlers.ofString())
    if (response.statusCode() !in 200..299) throw IllegalStateException("PUSH_PROVIDER_ERROR: HTTP ${response.statusCode()}")
    return response.body().take(255)
  }

  private fun sendSmtp(
    config: Map<String, String>,
    to: String,
    subject: String,
    body: String,
  ) {
    val host = config["host"]?.trim().orEmpty()
    if (host.isNotBlank()) {
      val port = config["port"]?.trim()?.toIntOrNull() ?: 587
      val username = config["username"].orEmpty()
      val password = config["password"].orEmpty()
      val from = config["from"]?.trim()?.ifBlank { null } ?: username.ifBlank { "no-reply@squamed.local" }
      val sender =
        JavaMailSenderImpl().apply {
          this.host = host
          this.port = port
          this.username = username.ifBlank { null }
          this.password = password.ifBlank { null }
          javaMailProperties =
            Properties().apply {
              put("mail.smtp.auth", username.isNotBlank().toString())
              put("mail.smtp.starttls.enable", "true")
            }
        }
      val mime = sender.createMimeMessage()
      MimeMessageHelper(mime, false, "UTF-8").apply {
        setFrom(from)
        setTo(to)
        setSubject(subject)
        setText(body, false)
      }
      sender.send(mime)
      return
    }
    val sender = mailSender ?: throw IllegalStateException("SMTP_NOT_CONFIGURED")
    val mime = sender.createMimeMessage()
    MimeMessageHelper(mime, false, "UTF-8").apply {
      setTo(to)
      setSubject(subject)
      setText(body, false)
    }
    sender.send(mime)
  }

  private fun enc(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8)

  private fun maskAddress(address: String): String =
    when {
      address.contains("@") -> address.substringBefore("@").take(2) + "***@" + address.substringAfter("@")
      address.length > 4 -> "***" + address.takeLast(4)
      else -> "***"
    }

  /** Exposed for tests: converts a stored JSON config node to a plain map. */
  fun configMap(node: JsonNode?): Map<String, String> {
    val out = linkedMapOf<String, String>()
    node?.fields()?.forEach { (key, value) -> if (!value.isNull) out[key] = value.asText() }
    return out
  }

  fun emptyConfig(): JsonNode = JsonNodeFactory.instance.objectNode()
}
