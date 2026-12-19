package com.squamed.core.platformops.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.platformops.api.KmsStatusView
import org.springframework.core.env.Environment
import org.springframework.stereotype.Service
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

data class KmsRotationOutcome(
  val provider: String,
  val kmsKeyId: String?,
  val externalRef: String,
  val mechanism: String,
  val detail: String,
)

/**
 * KMS integration hook. With SQUAMED_KMS_ENDPOINT + SQUAMED_KMS_API_KEY + SQUAMED_KMS_KEY_ID set
 * (and provider != LOCAL_KMS/SANDBOX) a rotation is requested from the external KMS endpoint.
 * Otherwise the hook runs in sandbox mode and records the rotation locally.
 */
@Service
class KmsHookService(
  private val environment: Environment,
  private val objectMapper: ObjectMapper,
) {
  private val http: HttpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build()

  private fun env(key: String): String? = environment.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }

  fun provider(): String = env("SQUAMED_KMS_PROVIDER")?.uppercase() ?: "LOCAL_KMS"

  fun status(): KmsStatusView {
    val endpoint = env("SQUAMED_KMS_ENDPOINT")
    val apiKey = env("SQUAMED_KMS_API_KEY")
    val keyId = env("SQUAMED_KMS_KEY_ID")
    val provider = provider()
    val sandbox = provider in setOf("LOCAL_KMS", "SANDBOX")
    val ready = sandbox || (!endpoint.isNullOrBlank() && !apiKey.isNullOrBlank() && !keyId.isNullOrBlank())
    val mode =
      if (sandbox) {
        "SANDBOX"
      } else if (ready) {
        "LIVE"
      } else {
        "SANDBOX"
      }
    val detail =
      when {
        sandbox -> {
          "Local/sandbox KMS hook active; rotation records are stored in platform_ops.ops_kms_rotation"
        }

        ready -> {
          "External KMS endpoint configured for provider $provider"
        }

        else -> {
          val missing =
            listOfNotNull(
              if (endpoint.isNullOrBlank()) "SQUAMED_KMS_ENDPOINT" else null,
              if (apiKey.isNullOrBlank()) "SQUAMED_KMS_API_KEY" else null,
              if (keyId.isNullOrBlank()) "SQUAMED_KMS_KEY_ID" else null,
            )
          "External KMS requested but missing: ${missing.joinToString(", ")}"
        }
      }
    return KmsStatusView(
      provider = provider,
      endpointConfigured = !endpoint.isNullOrBlank(),
      apiKeyConfigured = !apiKey.isNullOrBlank(),
      keyIdConfigured = !keyId.isNullOrBlank(),
      mode = mode,
      ready = ready,
      detail = detail,
    )
  }

  fun rotate(
    keyAlias: String,
    requestedProvider: String?,
    requestedKeyId: String?,
  ): KmsRotationOutcome {
    val provider = requestedProvider?.trim()?.uppercase()?.takeIf { it.isNotEmpty() && it != "LOCAL_KMS" } ?: provider()
    val status = status()
    if (status.mode != "LIVE") {
      return KmsRotationOutcome(
        provider = provider,
        kmsKeyId = requestedKeyId ?: env("SQUAMED_KMS_KEY_ID"),
        externalRef = "sandbox-kms:${keyAlias.take(40)}:${System.currentTimeMillis()}",
        mechanism = "SANDBOX",
        detail = "Sandbox KMS rotation recorded; configure external KMS endpoint to perform a real rotation",
      )
    }
    val endpoint = env("SQUAMED_KMS_ENDPOINT") ?: throw IllegalStateException("KMS_ENDPOINT_MISSING")
    val apiKey = env("SQUAMED_KMS_API_KEY") ?: throw IllegalStateException("KMS_API_KEY_MISSING")
    val body =
      objectMapper.writeValueAsString(
        mapOf(
          "operation" to "rotate",
          "keyAlias" to keyAlias,
          "keyId" to (requestedKeyId ?: env("SQUAMED_KMS_KEY_ID")),
        ),
      )
    val request =
      HttpRequest
        .newBuilder(URI(endpoint))
        .timeout(Duration.ofSeconds(8))
        .header("Content-Type", "application/json")
        .header("Authorization", "Bearer $apiKey")
        .POST(HttpRequest.BodyPublishers.ofString(body))
        .build()
    val response = http.send(request, HttpResponse.BodyHandlers.ofString())
    if (response.statusCode() !in 200..299) throw IllegalStateException("KMS_ROTATE_FAILED: HTTP ${response.statusCode()}")
    val externalRef =
      runCatching {
        objectMapper
          .readTree(response.body())
          .path("externalRef")
          .asText("")
          .takeIf { it.isNotBlank() }
      }.getOrNull() ?: "kms:${keyAlias.take(40)}:${System.currentTimeMillis()}"
    return KmsRotationOutcome(
      provider = provider,
      kmsKeyId = requestedKeyId ?: env("SQUAMED_KMS_KEY_ID"),
      externalRef = externalRef,
      mechanism = "KMS_API",
      detail = "External KMS rotation accepted (HTTP ${response.statusCode()})",
    )
  }
}
