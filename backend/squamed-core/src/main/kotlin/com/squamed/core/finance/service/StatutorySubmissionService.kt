package com.squamed.core.finance.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.billing.service.EInvoiceService
import com.squamed.core.finance.api.StatutorySubmitRequest
import com.squamed.core.finance.domain.StatutorySubmission
import com.squamed.core.finance.repository.StatutorySubmissionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.MessageDigest
import java.time.Duration
import java.time.Instant
import java.util.Base64
import java.util.UUID

data class StatutorySubmissionView(
  val id: UUID?,
  val hospitalId: UUID,
  val submissionType: String,
  val referenceType: String?,
  val referenceId: UUID?,
  val period: String?,
  val mode: String,
  val status: String,
  val portalReference: String?,
  val requestPayload: JsonNode?,
  val responsePayload: JsonNode?,
  val errorMessage: String?,
  val submittedBy: UUID?,
  val submittedAt: Instant,
) {
  companion object {
    fun from(entity: StatutorySubmission) =
      StatutorySubmissionView(
        entity.id,
        entity.hospitalId,
        entity.submissionType,
        entity.referenceType,
        entity.referenceId,
        entity.period,
        entity.mode,
        entity.status,
        entity.portalReference,
        entity.requestPayload,
        entity.responsePayload,
        entity.errorMessage,
        entity.submittedBy,
        entity.submittedAt,
      )
  }
}

@Service
class StatutorySubmissionService(
  private val submissionRepository: StatutorySubmissionRepository,
  private val eInvoiceService: EInvoiceService,
  private val objectMapper: ObjectMapper,
) {
  private val types = setOf("GST", "TDS", "EWAY", "IRP")

  private fun config(
    type: String,
    key: String,
  ): String? {
    val typeKey = type.uppercase()
    val keyUpper = key.uppercase().replace('-', '_')
    return System.getProperty("squamed.portal.${type.lowercase()}.$key")?.takeIf { it.isNotBlank() }
      ?: System.getenv("SQUAMED_${typeKey}_PORTAL_$keyUpper")?.takeIf { it.isNotBlank() }
      ?: if (type == "IRP") System.getenv("SQUAMED_IRP_$keyUpper")?.takeIf { it.isNotBlank() } else null
  }

  fun portalStatus(): Map<String, Any?> =
    mapOf(
      "sandboxFallback" to true,
      "portals" to
        types.map { type ->
          val url = config(type, "url")
          mapOf(
            "type" to type,
            "configured" to !url.isNullOrBlank(),
            "urlConfigured" to !url.isNullOrBlank(),
            "tokenConfigured" to !config(type, "token").isNullOrBlank(),
            "usernameConfigured" to !config(type, "username").isNullOrBlank(),
            "defaultMode" to if (!url.isNullOrBlank()) "live" else "sandbox",
            "sandboxFallback" to true,
          )
        },
      "note" to
        "Set SQUAMED_<TYPE>_PORTAL_URL (GST/TDS/EWAY) or SQUAMED_IRP_URL and optional _TOKEN/_USERNAME/_PASSWORD to submit live; otherwise submissions are recorded as sandbox acknowledgements.",
    )

  private fun fieldText(
    node: JsonNode?,
    vararg fields: String,
  ): String? {
    if (node == null) return null
    for (field in fields) {
      val direct = node.get(field)
      if (direct != null && !direct.isNull) return direct.asText()
    }
    node.fields().forEach { (_, value) ->
      if (value.isObject) {
        val nested = fieldText(value, *fields)
        if (nested != null) return nested
      }
    }
    return null
  }

  @Transactional
  fun submit(
    hospitalId: UUID,
    request: StatutorySubmitRequest,
    actorId: UUID?,
  ): StatutorySubmissionView {
    val type = request.submissionType.trim().uppercase()
    if (type !in types) throw IllegalArgumentException("STATUTORY_TYPE_INVALID")
    val suppliedPayload = request.payload
    val payloadMap: Map<String, Any?> =
      when {
        suppliedPayload != null -> {
          suppliedPayload
        }

        type == "IRP" && request.referenceId != null -> {
          val invoiceId = request.referenceId!!
          mapOf("invoiceId" to invoiceId, "eInvoice" to eInvoiceService.generate(hospitalId, invoiceId))
        }

        else -> {
          mapOf(
            "type" to type,
            "period" to request.period,
            "referenceType" to request.referenceType,
            "referenceId" to request.referenceId,
          )
        }
      }
    val requestJson = objectMapper.valueToTree<JsonNode>(payloadMap)
    val url = config(type, "url")
    val requested =
      request.mode
        ?.trim()
        ?.lowercase()
        ?.ifBlank { null }
    if (requested != null && requested !in setOf("sandbox", "live", "stub")) throw IllegalArgumentException("STATUTORY_MODE_UNSUPPORTED")
    val useLive = (requested == "live" || (requested == null && url != null)) && url != null
    val now = Instant.now()
    val saved =
      if (useLive) {
        sendLive(hospitalId, type, request, requestJson, url!!, actorId, now)
      } else {
        val digest =
          MessageDigest
            .getInstance("SHA-256")
            .digest("$type|${request.period ?: ""}|${request.referenceId}|$now".toByteArray())
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
            .uppercase()
        val ref = "SBX-$type-${digest.take(10)}"
        val response =
          objectMapper.valueToTree<JsonNode>(
            mapOf(
              "status" to "SANDBOX_ACKNOWLEDGED",
              "portalReference" to ref,
              "message" to
                if (requested == "live") {
                  "Live portal URL is not configured for $type; recorded sandbox acknowledgement."
                } else {
                  "Sandbox fallback acknowledgement; no live statutory portal submission was made."
                },
            ),
          )
        submissionRepository.save(
          StatutorySubmission(
            hospitalId = hospitalId,
            submissionType = type,
            referenceType = request.referenceType,
            referenceId = request.referenceId,
            period = request.period,
            mode = "SANDBOX",
            status = "SANDBOX_ACKNOWLEDGED",
            portalReference = ref,
            requestPayload = requestJson,
            responsePayload = response,
            submittedBy = actorId,
            submittedAt = now,
          ).also { it.createdBy = actorId },
        )
      }
    return StatutorySubmissionView.from(saved)
  }

  private fun sendLive(
    hospitalId: UUID,
    type: String,
    request: StatutorySubmitRequest,
    requestJson: JsonNode,
    url: String,
    actorId: UUID?,
    now: Instant,
  ): StatutorySubmission {
    val builder =
      HttpRequest
        .newBuilder()
        .uri(URI.create(url))
        .timeout(Duration.ofSeconds(20))
        .header("Content-Type", "application/json")
        .header("Accept", "application/json")
        .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(requestJson)))
    val token = config(type, "token")
    val username = config(type, "username")
    val password = config(type, "password")
    if (!token.isNullOrBlank()) {
      builder.header("Authorization", "Bearer $token")
    } else if (!username.isNullOrBlank() && !password.isNullOrBlank()) {
      builder.header("Authorization", "Basic " + Base64.getEncoder().encodeToString("$username:$password".toByteArray()))
    }
    val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()
    return try {
      val response = client.send(builder.build(), HttpResponse.BodyHandlers.ofString())
      val responseJson = runCatching { objectMapper.readTree(response.body()) }.getOrNull()
      val ok = response.statusCode() in 200..299
      val reference = fieldText(responseJson, "portalReference", "ackNo", "reference", "irn", "id")
      val status =
        if (!ok) {
          "FAILED"
        } else if (!reference.isNullOrBlank()) {
          "ACKNOWLEDGED"
        } else {
          "SUBMITTED"
        }
      submissionRepository.save(
        StatutorySubmission(
          hospitalId = hospitalId,
          submissionType = type,
          referenceType = request.referenceType,
          referenceId = request.referenceId,
          period = request.period,
          mode = "LIVE",
          status = status,
          portalReference = reference?.take(120),
          requestPayload = requestJson,
          responsePayload = responseJson,
          errorMessage = if (ok) null else "HTTP ${response.statusCode()}: ${response.body().take(300)}".take(400),
          submittedBy = actorId,
          submittedAt = now,
        ).also { it.createdBy = actorId },
      )
    } catch (e: Exception) {
      submissionRepository.save(
        StatutorySubmission(
          hospitalId = hospitalId,
          submissionType = type,
          referenceType = request.referenceType,
          referenceId = request.referenceId,
          period = request.period,
          mode = "LIVE",
          status = "FAILED",
          requestPayload = requestJson,
          errorMessage = "Portal submission failed: ${e.message ?: e.javaClass.simpleName}".take(400),
          submittedBy = actorId,
          submittedAt = now,
        ).also { it.createdBy = actorId },
      )
    }
  }

  @Transactional(readOnly = true)
  fun list(
    hospitalId: UUID,
    type: String?,
    status: String?,
  ): List<StatutorySubmissionView> {
    val normalizedType = type?.trim()?.uppercase()?.ifBlank { null }
    val normalizedStatus = status?.trim()?.uppercase()?.ifBlank { null }
    val rows =
      if (normalizedType != null) {
        submissionRepository.findByHospitalIdAndSubmissionTypeOrderBySubmittedAtDesc(hospitalId, normalizedType)
      } else {
        submissionRepository.findByHospitalIdOrderBySubmittedAtDesc(hospitalId)
      }
    return rows.filter { normalizedStatus == null || it.status == normalizedStatus }.map { StatutorySubmissionView.from(it) }
  }
}
