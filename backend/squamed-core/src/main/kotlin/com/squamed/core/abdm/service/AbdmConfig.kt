package com.squamed.core.abdm.service

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

/**
 * ABDM gateway configuration. Defaults to sandbox simulation; setting ABDM_MODE=live with
 * ABDM_BASE_URL, ABDM_CLIENT_ID and ABDM_CLIENT_SECRET switches the client to the live gateway.
 */
@Component
class AbdmConfig(
  @Value("\${squamed.abdm.mode:sandbox}") val mode: String,
  @Value("\${squamed.abdm.base-url:}") val baseUrl: String,
  @Value("\${squamed.abdm.client-id:}") val clientId: String,
  @Value("\${squamed.abdm.client-secret:}") val clientSecret: String,
  @Value("\${squamed.abdm.hip-id:}") val hipId: String,
  @Value("\${squamed.abdm.default-hiu-url:}") val defaultHiuUrl: String,
) {
  fun configuredMode(): String = mode.trim().lowercase().ifBlank { "sandbox" }

  fun liveReady(): Boolean = baseUrl.isNotBlank() && clientId.isNotBlank() && clientSecret.isNotBlank()

  fun isLive(): Boolean = configuredMode() == "live" && liveReady()

  fun isLiveRequested(): Boolean = configuredMode() == "live"

  fun requireLiveReady() {
    if (!liveReady()) throw IllegalStateException("ABDM_LIVE_NOT_CONFIGURED")
  }

  fun status(): Map<String, Any?> =
    mapOf(
      "mode" to if (isLive()) "LIVE" else "SANDBOX",
      "configuredMode" to configuredMode().uppercase(),
      "liveReady" to liveReady(),
      "baseUrlConfigured" to baseUrl.isNotBlank(),
      "clientCredentialsConfigured" to (clientId.isNotBlank() && clientSecret.isNotBlank()),
      "hipIdConfigured" to hipId.isNotBlank(),
      "hipId" to hipId.ifBlank { null },
      "defaultHiuUrl" to defaultHiuUrl.ifBlank { null },
      "echoReceiverUrl" to "/api/v1/interop/echo",
    )
}
