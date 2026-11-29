package com.squamed.core.ecosystem.service

import com.squamed.core.ecosystem.domain.OAuthClient
import com.squamed.core.ecosystem.repository.AppRegistrationRepository
import com.squamed.core.ecosystem.repository.OAuthClientRepository
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.net.URI
import java.security.SecureRandom
import java.time.Instant
import java.util.Base64
import java.util.UUID

data class OAuthClientView(
  val id: UUID?,
  val appId: UUID,
  val clientId: String,
  val redirectUris: List<String>,
  val grantTypes: List<String>,
  val status: String,
)

data class OAuthClientRegistration(
  val client: OAuthClientView,
  // Shown once: only the hash is stored.
  val clientSecret: String,
)

data class TokenResponse(
  val accessToken: String,
  val tokenType: String,
  val expiresIn: Long,
)

/**
 * 08.01: OAuth client credentials. The token a client receives **is** an `api_credential` row with an
 * expiry, so it travels the same authentication path as an API key — one gate, not two.
 *
 * Only `client_credentials` is implemented. `authorization_code` needs a consent screen for a human to
 * approve the grant, which belongs with the portal; issuing a code with nobody to approve it would be
 * theatre.
 */
@Service
class OAuthService(
  private val clientRepository: OAuthClientRepository,
  private val appRepository: AppRegistrationRepository,
  private val developerService: DeveloperService,
) {
  companion object {
    private const val TOKEN_TTL_SECONDS = 3600L
    private const val GRANT = "client_credentials"
    private val RANDOM = SecureRandom()
    private val encoder = BCryptPasswordEncoder()
  }

  fun clients(appId: UUID): List<OAuthClientView> = clientRepository.findByAppIdOrderByCreatedAtDesc(appId).map(::view)

  @Transactional
  fun register(
    appId: UUID,
    redirectUris: List<String>,
    actorId: UUID?,
  ): OAuthClientRegistration {
    val app = appRepository.findById(appId).orElseThrow { IllegalArgumentException("DEVELOPER_APP_NOT_FOUND") }
    require(app.status == "ACTIVE") { "DEVELOPER_APP_SUSPENDED" }
    redirectUris.forEach { uri ->
      val parsed = runCatching { URI(uri) }.getOrNull()
      require(parsed != null && (parsed.scheme == "http" || parsed.scheme == "https") && !parsed.host.isNullOrBlank()) {
        "OAUTH_REDIRECT_URI_INVALID: $uri"
      }
    }
    val clientId = "soc_" + randomToken(12)
    val secret = randomToken(32)
    val client =
      clientRepository.save(
        OAuthClient(
          appId = appId,
          clientId = clientId,
          clientSecretHash = encoder.encode(secret),
          redirectUris = redirectUris.joinToString(","),
          grantTypes = GRANT,
        ).also { it.createdBy = actorId },
      )
    return OAuthClientRegistration(view(client), secret)
  }

  @Transactional
  fun token(
    clientId: String,
    clientSecret: String,
    grantType: String,
  ): TokenResponse {
    require(grantType == GRANT) { "OAUTH_GRANT_UNSUPPORTED: $grantType" }
    val client = clientRepository.findByClientId(clientId) ?: throw IllegalArgumentException("OAUTH_CLIENT_INVALID")
    require(client.status == "ACTIVE") { "OAUTH_CLIENT_INACTIVE" }
    require(encoder.matches(clientSecret, client.clientSecretHash)) { "OAUTH_CLIENT_INVALID" }
    // A short-lived credential, not a second kind of auth: the API-key filter already enforces scopes.
    val issued = developerService.issueCredential(client.appId, Instant.now().plusSeconds(TOKEN_TTL_SECONDS), null)
    return TokenResponse(issued.secret, "Bearer", TOKEN_TTL_SECONDS)
  }

  private fun randomToken(bytes: Int): String {
    val buffer = ByteArray(bytes)
    RANDOM.nextBytes(buffer)
    return Base64.getUrlEncoder().withoutPadding().encodeToString(buffer)
  }

  private fun view(client: OAuthClient): OAuthClientView =
    OAuthClientView(
      id = client.id,
      appId = client.appId,
      clientId = client.clientId,
      redirectUris =
        client.redirectUris
          ?.split(',')
          ?.map { it.trim() }
          ?.filter { it.isNotEmpty() } ?: emptyList(),
      grantTypes =
        client.grantTypes
          .split(',')
          .map { it.trim() }
          .filter { it.isNotEmpty() },
      status = client.status,
    )
}
