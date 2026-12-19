package com.squamed.core.integrationhub.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.integrationhub.config.IntegrationCatalog
import com.squamed.core.integrationhub.config.IntegrationSpec
import com.squamed.core.integrationhub.domain.IhIntegration
import com.squamed.core.integrationhub.domain.IhProbeLog
import com.squamed.core.integrationhub.repository.IhIntegrationRepository
import com.squamed.core.integrationhub.repository.IhProbeLogRepository
import org.springframework.core.env.Environment
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.UUID

data class IntegrationView(
  val id: UUID?,
  val hospitalId: UUID?,
  val code: String,
  val name: String,
  val category: String,
  val provider: String,
  val mode: String,
  val effectiveMode: String,
  val enabled: Boolean,
  val baseUrl: String?,
  val healthPath: String?,
  val config: Map<String, Any?>,
  val ready: Boolean,
  val missingConfig: List<String>,
  val status: String,
  val lastProbeAt: Instant?,
  val lastProbeOk: Boolean?,
  val lastProbeLatencyMs: Int?,
  val lastError: String?,
  val notes: String?,
  val envVars: List<String>,
  val requiredConfig: List<String>,
  val docs: String,
)

data class IntegrationUpsertRequest(
  val hospitalId: UUID? = null,
  val code: String,
  val mode: String = "SANDBOX",
  val enabled: Boolean = true,
  val baseUrl: String? = null,
  val healthPath: String? = null,
  val config: Map<String, Any?> = emptyMap(),
  val secretRef: String? = null,
  val notes: String? = null,
)

data class ProbeResultView(
  val code: String,
  val mode: String,
  val status: String,
  val httpStatus: Int?,
  val latencyMs: Int,
  val detail: String,
  val probedAt: Instant,
  val ok: Boolean,
)

data class IntegrationHealthView(
  val hospitalId: UUID?,
  val checkedAt: Instant,
  val verdict: String,
  val counts: Map<String, Int>,
  val items: List<IntegrationView>,
)

@Service
class IntegrationHubService(
  private val integrationRepository: IhIntegrationRepository,
  private val probeLogRepository: IhProbeLogRepository,
  private val environment: Environment,
  private val jdbcTemplate: JdbcTemplate,
  private val objectMapper: ObjectMapper,
) {
  private val http: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()
  private val secretKeys = setOf("clientsecret", "apikey", "password", "token", "authtoken", "accesstoken", "secret")
  private val mask = "********"

  private fun envValue(
    prefix: String,
    key: String,
  ): String? =
    environment.getProperty("SQUAMED_${prefix}_$key")?.trim()?.takeIf { it.isNotEmpty() }
      ?: environment.getProperty("squamed.integration.${prefix.lowercase()}.${key.lowercase().replace('_', '-')}")?.trim()?.takeIf { it.isNotEmpty() }

  private fun visible(
    hospitalId: UUID?,
    rowHospitalId: UUID?,
  ): Boolean = hospitalId == null || rowHospitalId == null || rowHospitalId == hospitalId

  private fun findRow(
    code: String,
    hospitalId: UUID?,
  ): IhIntegration? {
    val rows = integrationRepository.findAllByOrderByCreatedAtAsc().filter { it.code.equals(code, true) }
    return rows.firstOrNull { it.hospitalId != null && it.hospitalId == hospitalId } ?: rows.firstOrNull { it.hospitalId == null }
  }

  private fun channelDbConfig(
    hospitalId: UUID?,
    channel: String,
  ): Map<String, String> {
    if (hospitalId == null) return emptyMap()
    return try {
      val rows =
        jdbcTemplate.queryForList(
          "SELECT provider, enabled, config::text AS config FROM notifications.provider_config WHERE hospital_id = ? AND channel = ?",
          hospitalId,
          channel.lowercase(),
        )
      val row = rows.firstOrNull() ?: return emptyMap()
      val result = linkedMapOf<String, String>()
      result["provider"] = (row["provider"] as? String) ?: "sandbox"
      result["enabled"] = (row["enabled"] as? Boolean)?.toString() ?: "true"
      val configText = row["config"] as? String
      if (!configText.isNullOrBlank()) {
        val node = objectMapper.readTree(configText)
        node.fields().forEach { (key, value) -> if (!value.isNull && value.asText().isNotBlank()) result[key] = value.asText() }
      }
      result
    } catch (_: Exception) {
      emptyMap()
    }
  }

  private fun resolvedConfig(
    row: IhIntegration?,
    spec: IntegrationSpec,
    hospitalId: UUID?,
  ): Map<String, String> {
    val result = linkedMapOf<String, String>()
    row?.config?.fields()?.forEach { (key, value) -> if (!value.isNull && value.asText().isNotBlank()) result[key] = value.asText() }
    val p = spec.envPrefix
    val channelDb = if (spec.transport == "CHANNEL") channelDbConfig(hospitalId, spec.code) else emptyMap()
    if (spec.transport == "CHANNEL") {
      channelDb.forEach { (key, value) -> result.putIfAbsent(key, value) }
      channelDb["provider"]?.let { result["provider"] = it }
    }

    fun put(
      key: String,
      value: String?,
    ) {
      if (!value.isNullOrBlank()) result[key] = value
    }
    put("baseUrl", envValue(p, "BASE_URL") ?: envValue(p, "URL") ?: envValue(p, "DICOMWEB_URL") ?: row?.baseUrl)
    if (spec.code == "LIS") {
      val host = envValue("LIS", "HOST")
      val port = envValue("LIS", "PORT")
      if (!host.isNullOrBlank()) put("baseUrl", "$host:${port ?: "2575"}")
    }
    put("clientId", envValue(p, "CLIENT_ID"))
    put("clientSecret", envValue(p, "CLIENT_SECRET"))
    put("apiKey", envValue(p, "API_KEY") ?: envValue(p, "TOKEN") ?: envValue(p, "CLOUD_ACCESS_TOKEN"))
    put("username", envValue(p, "USERNAME"))
    put("password", envValue(p, "PASSWORD"))
    put("provider", envValue(p, "PROVIDER") ?: channelDb["provider"])
    if (spec.code == "SMS") {
      val sid = environment.getProperty("TWILIO_ACCOUNT_SID")?.trim().orEmpty()
      val token = environment.getProperty("TWILIO_AUTH_TOKEN")?.trim().orEmpty()
      if (sid.isNotEmpty() && token.isNotEmpty()) {
        result["provider"] = result["provider"] ?: "twilio"
        result["apiKey"] = result["apiKey"] ?: token
        result["accountSid"] = sid
        result["fromNumber"] = environment.getProperty("TWILIO_FROM_NUMBER")?.trim().orEmpty()
      }
    }
    if (spec.code == "WHATSAPP") {
      val cloudToken = environment.getProperty("WHATSAPP_CLOUD_ACCESS_TOKEN")?.trim().orEmpty()
      if (cloudToken.isNotEmpty()) {
        result["provider"] = result["provider"] ?: "whatsapp_cloud"
        result["apiKey"] = result["apiKey"] ?: cloudToken
      }
    }
    if (spec.code == "EMAIL") {
      put("host", envValue(p, "HOST") ?: environment.getProperty("SPRING_MAIL_HOST")?.trim())
      put("port", environment.getProperty("SPRING_MAIL_PORT")?.trim())
      put("username", envValue(p, "USERNAME") ?: environment.getProperty("SPRING_MAIL_USERNAME")?.trim())
      put("password", envValue(p, "PASSWORD") ?: environment.getProperty("SPRING_MAIL_PASSWORD")?.trim())
      if (result["provider"].isNullOrBlank() && !result["host"].isNullOrBlank()) result["provider"] = "smtp"
    }
    put("healthPath", envValue(p, "HEALTH_PATH") ?: row?.healthPath ?: spec.healthPath)
    if (spec.code == "IRP") {
      put("baseUrl", envValue("IRP", "BASE_URL") ?: environment.getProperty("SQUAMED_IRP_URL")?.trim())
      put("username", envValue("IRP", "USERNAME") ?: environment.getProperty("SQUAMED_IRP_USERNAME")?.trim())
      put("password", envValue("IRP", "PASSWORD") ?: environment.getProperty("SQUAMED_IRP_PASSWORD")?.trim())
    }
    if (spec.code == "UPI") {
      put("vpa", envValue("UPI", "VPA"))
      put("merchantId", envValue("UPI", "MERCHANT_ID"))
    }
    if (spec.code == "ABDM") {
      put("hipId", envValue("ABDM", "HIP_ID"))
      put("defaultHiuUrl", envValue("ABDM", "DEFAULT_HIU_URL"))
    }
    if (spec.code == "ESANJEEVANI") {
      put("baseUrl", envValue("ESANJEEVANI", "URL") ?: envValue("ESANJEEVANI", "BASE_URL"))
    }
    return result
  }

  private fun missingRequired(
    spec: IntegrationSpec,
    config: Map<String, String>,
  ): List<String> {
    val missing = mutableListOf<String>()
    spec.requiredConfig.forEach { key ->
      val value =
        when (key.lowercase()) {
          "baseurl" -> config["baseUrl"]
          "clientid" -> config["clientId"]
          "clientsecret" -> config["clientSecret"]
          "apikey" -> config["apiKey"]
          "username" -> config["username"]
          "password" -> config["password"]
          "provider" -> config["provider"]?.takeIf { it.lowercase() != "sandbox" }
          "host" -> config["host"]
          else -> config[key]
        }
      if (value.isNullOrBlank()) missing += key
    }
    if (spec.code == "SMS" && config["provider"] == "twilio" && config["accountSid"].isNullOrBlank()) missing += "accountSid"
    if (spec.code == "WHATSAPP" && config["provider"] == "whatsapp_cloud" && config["apiKey"].isNullOrBlank()) missing += "cloudAccessToken"
    return missing
  }

  private fun configuredMode(
    row: IhIntegration?,
    spec: IntegrationSpec,
  ): String = envValue(spec.envPrefix, "MODE")?.uppercase() ?: row?.mode?.uppercase() ?: "SANDBOX"

  private fun effectiveMode(
    row: IhIntegration?,
    spec: IntegrationSpec,
    config: Map<String, String>,
  ): String {
    if (row != null && !row.enabled) return "DISABLED"
    val requested = configuredMode(row, spec)
    if (requested == "DISABLED") return "DISABLED"
    if (requested != "LIVE") return "SANDBOX"
    return if (missingRequired(spec, config).isEmpty()) "LIVE" else "SANDBOX"
  }

  private fun masked(config: Map<String, String>): Map<String, Any?> =
    config.entries.associate { (key, value) ->
      key to if (key.lowercase() in secretKeys && value.isNotEmpty()) mask else value
    }

  @Transactional(readOnly = true)
  fun list(hospitalId: UUID?): List<IntegrationView> =
    IntegrationCatalog.specs.map { spec ->
      val row = findRow(spec.code, hospitalId)
      view(spec, row, hospitalId)
    }

  @Transactional(readOnly = true)
  fun get(
    code: String,
    hospitalId: UUID?,
  ): IntegrationView {
    val spec = IntegrationCatalog.find(code) ?: throw IllegalArgumentException("INTEGRATION_CODE_UNKNOWN")
    return view(spec, findRow(spec.code, hospitalId), hospitalId)
  }

  @Transactional
  fun upsert(
    req: IntegrationUpsertRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): IntegrationView {
    val spec = IntegrationCatalog.find(req.code) ?: throw IllegalArgumentException("INTEGRATION_CODE_UNKNOWN")
    val mode =
      req.mode
        .trim()
        .uppercase()
        .ifBlank { "SANDBOX" }
    require(mode in setOf("SANDBOX", "LIVE", "DISABLED")) { "INTEGRATION_MODE_INVALID" }
    val existing =
      integrationRepository.findAllByOrderByCreatedAtAsc().firstOrNull {
        it.code.equals(spec.code, true) && it.hospitalId == hospitalId
      }
    val merged = linkedMapOf<String, Any?>()
    existing?.config?.fields()?.forEach { (key, value) -> merged[key] = nodeToValue(value) }
    req.config.forEach { (rawKey, rawValue) ->
      val key = rawKey.trim()
      if (key.isEmpty()) return@forEach
      val text = rawValue?.toString()?.trim().orEmpty()
      if (key.lowercase() in secretKeys && (text.isEmpty() || text == mask)) return@forEach
      if (rawValue == null || text.isEmpty()) merged.remove(key) else merged[key] = rawValue
    }
    val row =
      existing ?: IhIntegration(
        hospitalId = hospitalId,
        code = spec.code,
        name = spec.name,
        category = spec.category,
        provider = spec.provider,
      ).also { it.createdBy = actorId }
    row.name = spec.name
    row.category = spec.category
    row.provider = req.config["provider"]?.toString()?.takeIf { it.isNotBlank() } ?: spec.provider
    row.mode = mode
    row.enabled = req.enabled && mode != "DISABLED"
    row.baseUrl = req.baseUrl?.trim()?.takeIf { it.isNotEmpty() }
    row.healthPath = req.healthPath?.trim()?.takeIf { it.isNotEmpty() } ?: spec.healthPath
    row.config = objectMapper.valueToTree<JsonNode>(merged)
    row.secretRef = req.secretRef?.trim()?.takeIf { it.isNotEmpty() }
    row.notes = req.notes
    row.updatedBy = actorId
    val saved = integrationRepository.save(row)
    return view(spec, saved, hospitalId)
  }

  @Transactional
  fun probe(
    code: String,
    hospitalId: UUID?,
    actorId: UUID?,
  ): ProbeResultView {
    val spec = IntegrationCatalog.find(code) ?: throw IllegalArgumentException("INTEGRATION_CODE_UNKNOWN")
    val row = findRow(spec.code, hospitalId)
    val config = resolvedConfig(row, spec, hospitalId)
    val mode = effectiveMode(row, spec, config)
    val started = System.nanoTime()
    val result =
      when (mode) {
        "DISABLED" -> {
          ProbeOutcome("DISABLED", null, "Integration disabled", true)
        }

        "SANDBOX" -> {
          val missing = missingRequired(spec, config)
          val detail =
            if (configuredMode(row, spec) == "LIVE") {
              "Live requested but missing ${missing.joinToString(", ")}; using sandbox fallback"
            } else {
              "Sandbox fallback active; no external call made"
            }
          ProbeOutcome("SANDBOX_OK", null, detail, true)
        }

        else -> {
          liveProbe(spec, config)
        }
      }
    val latency = ((System.nanoTime() - started) / 1_000_000).toInt()
    val now = Instant.now()
    val ok = result.ok
    if (row != null) {
      row.lastProbeAt = now
      row.lastProbeOk = ok
      row.lastProbeLatencyMs = latency
      row.lastError = if (ok) null else result.detail.take(1000)
      row.updatedBy = actorId
      integrationRepository.save(row)
    }
    probeLogRepository.save(
      IhProbeLog(
        hospitalId = hospitalId,
        integrationCode = spec.code,
        mode = mode,
        status = result.status,
        httpStatus = result.httpStatus,
        latencyMs = latency,
        detail = result.detail.take(1000),
        probedAt = now,
        probedBy = actorId,
      ).also { it.createdBy = actorId },
    )
    return ProbeResultView(
      code = spec.code,
      mode = mode,
      status = result.status,
      httpStatus = result.httpStatus,
      latencyMs = latency,
      detail = result.detail,
      probedAt = now,
      ok = ok,
    )
  }

  @Transactional
  fun probeAll(
    hospitalId: UUID?,
    actorId: UUID?,
  ): List<ProbeResultView> = IntegrationCatalog.codes().map { probe(it, hospitalId, actorId) }

  @Transactional(readOnly = true)
  fun health(hospitalId: UUID?): IntegrationHealthView {
    val items = list(hospitalId)
    val counts = items.groupingBy { it.status }.eachCount()
    val verdict =
      when {
        counts["DEGRADED"] != null && (counts["DEGRADED"] ?: 0) > 0 -> "DEGRADED"
        (counts["SANDBOX"] ?: 0) > 0 -> "READY_WITH_SANDBOX"
        else -> "READY"
      }
    return IntegrationHealthView(
      hospitalId = hospitalId,
      checkedAt = Instant.now(),
      verdict = verdict,
      counts = counts,
      items = items,
    )
  }

  @Transactional(readOnly = true)
  fun probeHistory(
    hospitalId: UUID?,
    code: String?,
  ): List<Map<String, Any?>> =
    probeLogRepository
      .findAllByOrderByProbedAtDesc()
      .filter { visible(hospitalId, it.hospitalId) }
      .filter { code.isNullOrBlank() || it.integrationCode.equals(code.trim(), true) }
      .take(100)
      .map {
        mapOf(
          "id" to it.id,
          "hospitalId" to it.hospitalId,
          "integrationCode" to it.integrationCode,
          "mode" to it.mode,
          "status" to it.status,
          "httpStatus" to it.httpStatus,
          "latencyMs" to it.latencyMs,
          "detail" to it.detail,
          "probedAt" to it.probedAt,
          "probedBy" to it.probedBy,
        )
      }

  @Transactional(readOnly = true)
  fun catalog(): List<Map<String, Any?>> =
    IntegrationCatalog.specs.map { spec ->
      linkedMapOf(
        "code" to spec.code,
        "name" to spec.name,
        "category" to spec.category,
        "provider" to spec.provider,
        "transport" to spec.transport,
        "envPrefix" to spec.envPrefix,
        "envVars" to spec.envVars,
        "requiredConfig" to spec.requiredConfig,
        "healthPath" to spec.healthPath,
        "samplePayload" to spec.samplePayload,
        "docs" to spec.docs,
      )
    }

  private data class ProbeOutcome(
    val status: String,
    val httpStatus: Int?,
    val detail: String,
    val ok: Boolean,
  )

  private fun liveProbe(
    spec: IntegrationSpec,
    config: Map<String, String>,
  ): ProbeOutcome =
    try {
      when (spec.transport) {
        "TCP" -> {
          val (host, port) = parseHostPort(config["baseUrl"] ?: "")
          Socket().use { socket ->
            socket.connect(InetSocketAddress(host, port), 3000)
          }
          ProbeOutcome("HEALTHY", null, "TCP $host:$port reachable", true)
        }

        "CHANNEL" -> {
          probeChannel(spec, config)
        }

        else -> {
          probeHttp(spec, config)
        }
      }
    } catch (e: Exception) {
      ProbeOutcome("UNREACHABLE", null, e.message ?: "Probe failed", false)
    }

  private fun probeChannel(
    spec: IntegrationSpec,
    config: Map<String, String>,
  ): ProbeOutcome {
    val provider = config["provider"]?.lowercase().orEmpty()
    if (spec.code == "EMAIL" && (provider == "smtp" || !config["host"].isNullOrBlank())) {
      val host = config["host"].orEmpty()
      val port = config["port"]?.toIntOrNull() ?: 587
      Socket().use { socket -> socket.connect(InetSocketAddress(host, port), 3000) }
      return ProbeOutcome("HEALTHY", null, "SMTP $host:$port reachable", true)
    }
    val baseUrl = config["baseUrl"]
    if (baseUrl.isNullOrBlank()) {
      return ProbeOutcome("READY", null, "Provider $provider configured; no safe probe endpoint", true)
    }
    return probeHttp(spec, config)
  }

  private fun probeHttp(
    spec: IntegrationSpec,
    config: Map<String, String>,
  ): ProbeOutcome {
    val base = config["baseUrl"]?.trimEnd('/') ?: throw IllegalStateException("INTEGRATION_BASE_URL_MISSING")
    val path = config["healthPath"]?.trim().orEmpty()
    val url =
      when {
        path.isEmpty() -> base
        path.startsWith("http") -> path
        path.startsWith("/") -> base + path
        else -> "$base/$path"
      }
    val builder =
      HttpRequest
        .newBuilder(URI(url))
        .timeout(Duration.ofSeconds(5))
        .header("Accept", "application/json")
        .GET()
    val apiKey = config["apiKey"]
    val username = config["username"]
    val password = config["password"]
    if (!apiKey.isNullOrBlank()) {
      builder.header("Authorization", "Bearer $apiKey")
      builder.header("x-api-key", apiKey)
    } else if (!username.isNullOrBlank() && !password.isNullOrBlank()) {
      val basic = Base64.getEncoder().encodeToString("$username:$password".toByteArray())
      builder.header("Authorization", "Basic $basic")
    }
    val response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString())
    val status = response.statusCode()
    val ok = status in 200..399
    return ProbeOutcome(
      status = if (ok) "HEALTHY" else "DEGRADED",
      httpStatus = status,
      detail = "${spec.code} probe $url -> HTTP $status",
      ok = ok,
    )
  }

  private fun parseHostPort(value: String): Pair<String, Int> {
    val trimmed =
      value
        .removePrefix("mllp://")
        .removePrefix("tcp://")
        .removePrefix("http://")
        .removePrefix("https://")
        .substringBefore('/')
    val idx = trimmed.lastIndexOf(':')
    val host = if (idx > 0) trimmed.substring(0, idx) else trimmed
    val port = if (idx > 0) trimmed.substring(idx + 1).toIntOrNull() ?: 2575 else 2575
    require(host.isNotBlank()) { "INTEGRATION_HOST_MISSING" }
    return host to port
  }

  private fun view(
    spec: IntegrationSpec,
    row: IhIntegration?,
    hospitalId: UUID?,
  ): IntegrationView {
    val config = resolvedConfig(row, spec, hospitalId)
    val mode = effectiveMode(row, spec, config)
    val missing = missingRequired(spec, config)
    val requested = configuredMode(row, spec)
    val status =
      when {
        mode == "DISABLED" -> "DISABLED"
        mode == "SANDBOX" -> "SANDBOX"
        row?.lastProbeOk == false -> "DEGRADED"
        else -> "READY"
      }
    val ready = mode != "DISABLED" && (mode == "SANDBOX" || missing.isEmpty())
    return IntegrationView(
      id = row?.id,
      hospitalId = row?.hospitalId,
      code = spec.code,
      name = spec.name,
      category = spec.category,
      provider = config["provider"]?.takeIf { it.isNotBlank() } ?: spec.provider,
      mode = requested,
      effectiveMode = mode,
      enabled = row?.enabled ?: true,
      baseUrl = config["baseUrl"],
      healthPath = config["healthPath"],
      config = masked(config),
      ready = ready,
      missingConfig = if (requested == "LIVE") missing else emptyList(),
      status = status,
      lastProbeAt = row?.lastProbeAt,
      lastProbeOk = row?.lastProbeOk,
      lastProbeLatencyMs = row?.lastProbeLatencyMs,
      lastError = row?.lastError,
      notes = row?.notes,
      envVars = spec.envVars,
      requiredConfig = spec.requiredConfig,
      docs = spec.docs,
    )
  }

  private fun nodeToValue(node: JsonNode): Any? =
    when {
      node.isObject -> node.fields().asSequence().associate { it.key to nodeToValue(it.value) }
      node.isArray -> node.map { nodeToValue(it) }
      node.isNumber -> node.numberValue()
      node.isBoolean -> node.booleanValue()
      node.isNull -> null
      else -> node.asText()
    }
}
