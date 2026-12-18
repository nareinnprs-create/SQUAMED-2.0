package com.squamed.core.ecosystem.service

import com.squamed.core.ecosystem.domain.ApiCredential
import com.squamed.core.ecosystem.domain.AppRegistration
import com.squamed.core.ecosystem.domain.DeveloperAccount
import com.squamed.core.ecosystem.repository.ApiCredentialRepository
import com.squamed.core.ecosystem.repository.AppRegistrationRepository
import com.squamed.core.ecosystem.repository.DeveloperAccountRepository
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.UUID

data class DeveloperView(
  val id: UUID?,
  val name: String,
  val email: String,
  val organization: String?,
  val status: String,
)

data class AppView(
  val id: UUID?,
  val developerId: UUID,
  val hospitalId: UUID?,
  val name: String,
  val description: String?,
  val scopes: List<String>,
  val status: String,
)

data class CredentialView(
  val id: UUID?,
  val appId: UUID,
  val keyPrefix: String,
  val scopes: List<String>,
  val status: String,
  val expiresAt: Instant?,
  val lastUsedAt: Instant?,
)

data class IssuedCredential(
  val credential: CredentialView,
  // Shown once: only the hash is stored, so a lost secret means issuing a new credential.
  val secret: String,
)

data class AppAnalytics(
  val appId: UUID,
  val day: String,
  val requests: Long,
  val errors: Long,
  val rateLimitPerMinute: Int,
)

@Service
class DeveloperService(
  private val developerRepository: DeveloperAccountRepository,
  private val appRepository: AppRegistrationRepository,
  private val credentialRepository: ApiCredentialRepository,
  private val hospitalRepository: HospitalRepository,
  private val redis: StringRedisTemplate,
  @Value("\${squamed.developer.rate-limit-per-minute:600}") private val rateLimitPerMinute: Int,
) {
  companion object {
    private val SCOPE_PATTERN = Regex("^[a-z][a-z0-9-]*:(read|write|manage|export|verify|cosign|chat|merge):[a-z][a-z0-9-]*$")
    private val RANDOM = SecureRandom()
    private val DAY = DateTimeFormatter.ofPattern("yyyyMMdd")
    private val encoder = BCryptPasswordEncoder()
  }

  fun developers(): List<DeveloperView> = developerRepository.findAllByOrderByCreatedAtDesc().map(::view)

  @Transactional
  fun registerDeveloper(
    name: String,
    email: String,
    organization: String?,
    actorId: UUID?,
  ): DeveloperView {
    require(name.isNotBlank() && email.contains('@')) { "DEVELOPER_DETAILS_INVALID" }
    require(developerRepository.findByEmailIgnoreCase(email) == null) { "DEVELOPER_EMAIL_EXISTS" }
    val developer =
      developerRepository.save(
        DeveloperAccount(name = name, email = email, organization = organization).also { it.createdBy = actorId },
      )
    return view(developer)
  }

  fun apps(developerId: UUID?): List<AppView> =
    (developerId?.let { appRepository.findByDeveloperIdOrderByCreatedAtDesc(it) } ?: appRepository.findAllByOrderByCreatedAtDesc())
      .map(::view)

  @Transactional
  fun registerApp(
    developerId: UUID,
    hospitalId: UUID?,
    name: String,
    description: String?,
    scopes: List<String>,
    redirectUris: List<String>?,
    actorId: UUID?,
  ): AppView {
    val developer = developerRepository.findById(developerId).orElseThrow { IllegalArgumentException("DEVELOPER_NOT_FOUND") }
    require(developer.status == "ACTIVE") { "DEVELOPER_SUSPENDED" }
    require(name.isNotBlank()) { "DEVELOPER_APP_NAME_REQUIRED" }
    require(scopes.isNotEmpty()) { "DEVELOPER_APP_SCOPES_REQUIRED" }
    val invalid = scopes.filterNot { SCOPE_PATTERN.matches(it) }
    require(invalid.isEmpty()) { "DEVELOPER_SCOPE_INVALID: ${invalid.joinToString(",")}" }
    // 08.02: an agent's eval gate is keyed by the app's hospital, so an unbound app can never activate.
    val boundHospitalId = hospitalId ?: throw IllegalArgumentException("DEVELOPER_APP_HOSPITAL_REQUIRED")
    if (!hospitalRepository.existsById(boundHospitalId)) throw IllegalArgumentException("HOSPITAL_NOT_FOUND")
    val app =
      appRepository.save(
        AppRegistration(
          developerId = developerId,
          hospitalId = boundHospitalId,
          name = name,
          description = description,
          scopes = scopes.joinToString(","),
          redirectUris = redirectUris?.joinToString(","),
        ).also { it.createdBy = actorId },
      )
    return view(app)
  }

  @Transactional
  fun issueCredential(
    appId: UUID,
    expiresAt: Instant?,
    actorId: UUID?,
    // 08.01: an authorization_code token carries the scopes the human approved, not the app's whole set.
    scopes: String? = null,
  ): IssuedCredential {
    val app = appRepository.findById(appId).orElseThrow { IllegalArgumentException("DEVELOPER_APP_NOT_FOUND") }
    require(app.status == "ACTIVE") { "DEVELOPER_APP_SUSPENDED" }
    val prefix = "sq_" + randomToken(8)
    val secret = randomToken(32)
    val credential =
      credentialRepository.save(
        ApiCredential(
          appId = app.id!!,
          keyPrefix = prefix,
          secretHash = encoder.encode(secret),
          scopes = scopes ?: app.scopes,
          expiresAt = expiresAt,
        ).also { it.createdBy = actorId },
      )
    return IssuedCredential(view(credential), "$prefix.$secret")
  }

  @Transactional
  fun revokeCredential(
    credentialId: UUID,
    actorId: UUID?,
  ): CredentialView {
    val credential = credentialRepository.findById(credentialId).orElseThrow { IllegalArgumentException("DEVELOPER_CREDENTIAL_NOT_FOUND") }
    if (credential.status != "REVOKED") {
      credential.status = "REVOKED"
      credential.revokedAt = Instant.now()
      credential.updatedBy = actorId
      credentialRepository.save(credential)
    }
    return view(credential)
  }

  fun credentials(appId: UUID): List<CredentialView> = credentialRepository.findByAppIdOrderByCreatedAtDesc(appId).map(::view)

  /**
   * Resolves `X-Api-Key: <prefix>.<secret>`. Returns null for anything that does not authenticate,
   * so the filter can fall through to JWT rather than answer with a distinguishable error.
   */
  @Transactional
  fun authenticate(apiKey: String): AuthenticatedApp? {
    val dot = apiKey.indexOf('.')
    if (dot <= 0) return null
    val prefix = apiKey.substring(0, dot)
    val secret = apiKey.substring(dot + 1)
    val credential = credentialRepository.findByKeyPrefix(prefix) ?: return null
    if (credential.status != "ACTIVE") return null
    if (credential.expiresAt?.isBefore(Instant.now()) == true) return null
    if (!encoder.matches(secret, credential.secretHash)) return null
    val app = appRepository.findById(credential.appId).orElse(null) ?: return null
    if (app.status != "ACTIVE") return null
    val developer = developerRepository.findById(app.developerId).orElse(null) ?: return null
    if (developer.status != "ACTIVE") return null
    credential.lastUsedAt = Instant.now()
    credentialRepository.save(credential)
    return AuthenticatedApp(app, credential, scopesOf(credential.scopes))
  }

  /** Sliding one-minute counter per credential; returns false when the budget is exhausted. */
  fun allowRequest(credentialId: UUID): Boolean {
    val key = "squamed:dev:rate:$credentialId:${Instant.now().epochSecond / 60}"
    val used = redis.opsForValue().increment(key) ?: return true
    if (used == 1L) redis.expire(key, Duration.ofSeconds(70))
    return used <= rateLimitPerMinute
  }

  fun recordRequest(
    appId: UUID,
    status: Int,
  ) {
    val key = "squamed:dev:analytics:$appId:${LocalDate.now(ZoneOffset.UTC).format(DAY)}"
    redis.opsForHash<String, String>().increment(key, "requests", 1)
    if (status >= 400) redis.opsForHash<String, String>().increment(key, "errors", 1)
    redis.expire(key, Duration.ofDays(35))
  }

  fun analytics(appId: UUID): AppAnalytics {
    val day = LocalDate.now(ZoneOffset.UTC).format(DAY)
    val key = "squamed:dev:analytics:$appId:$day"
    val values = redis.opsForHash<String, String>().entries(key)
    return AppAnalytics(
      appId = appId,
      day = day,
      requests = values["requests"]?.toLongOrNull() ?: 0,
      errors = values["errors"]?.toLongOrNull() ?: 0,
      rateLimitPerMinute = rateLimitPerMinute,
    )
  }

  private fun randomToken(bytes: Int): String {
    val buffer = ByteArray(bytes)
    RANDOM.nextBytes(buffer)
    return Base64.getUrlEncoder().withoutPadding().encodeToString(buffer)
  }

  private fun scopesOf(raw: String): List<String> = raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }

  private fun view(developer: DeveloperAccount): DeveloperView =
    DeveloperView(developer.id, developer.name, developer.email, developer.organization, developer.status)

  private fun view(app: AppRegistration): AppView =
    AppView(
      id = app.id,
      developerId = app.developerId,
      hospitalId = app.hospitalId,
      name = app.name,
      description = app.description,
      scopes = scopesOf(app.scopes),
      status = app.status,
    )

  private fun view(credential: ApiCredential): CredentialView =
    CredentialView(
      id = credential.id,
      appId = credential.appId,
      keyPrefix = credential.keyPrefix,
      scopes = scopesOf(credential.scopes),
      status = credential.status,
      expiresAt = credential.expiresAt,
      lastUsedAt = credential.lastUsedAt,
    )
}

data class AuthenticatedApp(
  val app: AppRegistration,
  val credential: ApiCredential,
  val scopes: List<String>,
)
