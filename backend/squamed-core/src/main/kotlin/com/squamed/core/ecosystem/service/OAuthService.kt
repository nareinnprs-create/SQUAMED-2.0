package com.squamed.core.ecosystem.service

import com.squamed.core.ecosystem.domain.AppRegistration
import com.squamed.core.ecosystem.domain.OAuthClient
import com.squamed.core.ecosystem.domain.OAuthCode
import com.squamed.core.ecosystem.repository.AppRegistrationRepository
import com.squamed.core.ecosystem.repository.OAuthClientRepository
import com.squamed.core.ecosystem.repository.OAuthCodeRepository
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
  private val codeRepository: OAuthCodeRepository,
  private val appRepository: AppRegistrationRepository,
  private val developerService: DeveloperService,
) {
  companion object {
    private const val TOKEN_TTL_SECONDS = 3600L
    private const val CODE_TTL_SECONDS = 300L
    private const val GRANT = "client_credentials"
    private const val CODE_GRANT = "authorization_code"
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
    val client = authenticate(clientId, clientSecret)
    // A short-lived credential, not a second kind of auth: the API-key filter already enforces scopes.
    val issued = developerService.issueCredential(client.appId, Instant.now().plusSeconds(TOKEN_TTL_SECONDS), null)
    return TokenResponse(issued.secret, "Bearer", TOKEN_TTL_SECONDS)
  }

  /** What the consent screen shows before a human approves: which app is asking, and for what. */
  data class AuthorizePreview(
    val appName: String,
    val clientId: String,
    val scopes: List<String>,
  )

  data class AuthorizedCode(
    val code: String,
    val redirectTo: String,
    val state: String?,
  )

  fun preview(
    clientId: String,
    scopes: List<String>,
  ): AuthorizePreview {
    val client = clientRepository.findByClientId(clientId) ?: throw IllegalArgumentException("OAUTH_CLIENT_INVALID")
    require(client.status == "ACTIVE") { "OAUTH_CLIENT_INACTIVE" }
    val app = appRepository.findById(client.appId).orElseThrow { IllegalArgumentException("DEVELOPER_APP_NOT_FOUND") }
    return AuthorizePreview(app.name, client.clientId, requestedScopes(app, scopes))
  }

  /**
   * 08.01: authorization_code. The human has approved in the portal, so the code is issued bound to
   * that person, the client, the exact redirect URI and the scopes they saw.
   */
  @Transactional
  fun authorize(
    clientId: String,
    redirectUri: String,
    scopes: List<String>,
    state: String?,
    userId: UUID,
  ): AuthorizedCode {
    val client = clientRepository.findByClientId(clientId) ?: throw IllegalArgumentException("OAUTH_CLIENT_INVALID")
    require(client.status == "ACTIVE") { "OAUTH_CLIENT_INACTIVE" }
    val registered =
      client.redirectUris
        ?.split(',')
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() } ?: emptyList()
    // Exact match only: a prefix or wildcard check is how redirect URIs get hijacked.
    require(redirectUri in registered) { "OAUTH_REDIRECT_URI_NOT_REGISTERED" }
    val app = appRepository.findById(client.appId).orElseThrow { IllegalArgumentException("DEVELOPER_APP_NOT_FOUND") }
    val approved = requestedScopes(app, scopes)

    val code = randomToken(32)
    codeRepository.save(
      OAuthCode(
        clientId = client.id!!,
        appId = app.id!!,
        userId = userId,
        codeHash = sha256(code),
        redirectUri = redirectUri,
        scopes = approved.joinToString(","),
        expiresAt = Instant.now().plusSeconds(CODE_TTL_SECONDS),
      ).also { it.createdBy = userId },
    )
    val separator = if (redirectUri.contains('?')) '&' else '?'
    val query = "code=$code" + (state?.let { "&state=$it" } ?: "")
    return AuthorizedCode(code, "$redirectUri$separator$query", state)
  }

  @Transactional
  fun exchangeCode(
    clientId: String,
    clientSecret: String,
    code: String,
    redirectUri: String,
  ): TokenResponse {
    val client = authenticate(clientId, clientSecret)
    val stored = codeRepository.findByCodeHash(sha256(code)) ?: throw IllegalArgumentException("OAUTH_CODE_INVALID")
    require(stored.usedAt == null) { "OAUTH_CODE_USED" }
    require(stored.expiresAt.isAfter(Instant.now())) { "OAUTH_CODE_EXPIRED" }
    require(stored.clientId == client.id) { "OAUTH_CODE_INVALID" }
    // The exchange must present the same redirect URI the human approved.
    require(stored.redirectUri == redirectUri) { "OAUTH_REDIRECT_URI_MISMATCH" }
    stored.usedAt = Instant.now()
    codeRepository.save(stored)
    val issued =
      developerService.issueCredential(
        stored.appId,
        Instant.now().plusSeconds(TOKEN_TTL_SECONDS),
        stored.userId,
        stored.scopes,
      )
    return TokenResponse(issued.secret, "Bearer", TOKEN_TTL_SECONDS)
  }

  private fun authenticate(
    clientId: String,
    clientSecret: String,
  ): OAuthClient {
    val client = clientRepository.findByClientId(clientId) ?: throw IllegalArgumentException("OAUTH_CLIENT_INVALID")
    require(client.status == "ACTIVE") { "OAUTH_CLIENT_INACTIVE" }
    require(encoder.matches(clientSecret, client.clientSecretHash)) { "OAUTH_CLIENT_INVALID" }
    return client
  }

  /** The requested scopes, checked against what the app was registered for; the app's own set if none asked. */
  private fun requestedScopes(
    app: AppRegistration,
    requested: List<String>,
  ): List<String> {
    val registered =
      app.scopes
        .split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
    if (requested.isEmpty()) return registered
    val unknown = requested.filterNot { it in registered }
    require(unknown.isEmpty()) { "OAUTH_SCOPE_NOT_GRANTED: ${unknown.joinToString(",")}" }
    return requested.distinct()
  }

  private fun sha256(value: String): String =
    java.security.MessageDigest
      .getInstance("SHA-256")
      .digest(value.toByteArray())
      .joinToString("") { "%02x".format(it) }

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
