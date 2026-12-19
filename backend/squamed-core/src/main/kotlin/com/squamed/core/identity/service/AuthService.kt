package com.squamed.core.identity.service

import com.squamed.core.identity.domain.SessionRecord
import com.squamed.core.identity.domain.UserAccount
import com.squamed.core.identity.domain.UserProfile
import com.squamed.core.identity.domain.UserRole
import com.squamed.core.identity.domain.UserStatus
import com.squamed.core.identity.repository.RoleRepository
import com.squamed.core.identity.repository.SessionRepository
import com.squamed.core.identity.repository.UserAccountRepository
import com.squamed.core.identity.repository.UserProfileRepository
import com.squamed.core.identity.repository.UserRoleRepository
import com.squamed.core.identity.security.JwtService
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.identity.security.TokenBlacklistService
import com.squamed.core.identity.security.TotpService
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.beans.factory.annotation.Value
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.MessageDigest
import java.time.Duration
import java.time.Instant
import java.util.UUID

private val logger = KotlinLogging.logger {}

// Cross-tenant roles: only the platform administrator may assign them.
private val PRIVILEGED_ROLES = setOf("SYSTEM_ADMIN", "GROUP_ADMIN", "GROUP_AUDITOR")

@Service
class AuthService(
  private val userRepository: UserAccountRepository,
  private val profileRepository: UserProfileRepository,
  private val roleRepository: RoleRepository,
  private val userRoleRepository: UserRoleRepository,
  private val sessionRepository: SessionRepository,
  private val passwordEncoder: PasswordEncoder,
  private val jwtService: JwtService,
  private val tokenBlacklistService: TokenBlacklistService,
  private val totpService: TotpService,
  private val deviceRegistryService: DeviceRegistryService,
  private val recoveryCodeService: RecoveryCodeService,
  private val securityPolicyService: IdentitySecurityPolicyService,
  @Value("\${squamed.security.jwt.refresh-token-ttl-days}") private val refreshTtlDays: Long,
) {
  data class RegisterRequest(
    val email: String,
    val password: String,
    val firstName: String,
    val lastName: String,
    val phone: String? = null,
    val roles: List<String> = emptyList(),
    val hospitalId: UUID? = null,
  )

  data class LoginResult(
    val status: LoginStatus,
    val userId: UUID? = null,
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val sessionId: UUID? = null,
    val mfaRequired: Boolean = false,
    val mfaToken: String? = null,
    val user: UserSummary? = null,
    val message: String? = null,
  )

  enum class LoginStatus {
    SUCCESS,
    MFA_REQUIRED,
    MFA_ENROLLMENT_REQUIRED,
    INVALID_CREDENTIALS,
    ACCOUNT_LOCKED,
    ACCOUNT_DISABLED,
    EMAIL_NOT_VERIFIED,
  }

  data class UserSummary(
    val userId: UUID,
    val email: String,
    val displayName: String,
    val roles: List<String>,
    val permissions: List<String>,
    val themePreference: String,
    val languagePreference: String = "en",
  )

  @Transactional
  fun register(
    request: RegisterRequest,
    caller: SquamedPrincipal,
  ): UserAccount {
    if (userRepository.findByEmailIgnoreCase(request.email).isPresent) {
      throw IllegalStateException("EMAIL_ALREADY_EXISTS")
    }
    // A tenant-scoped caller can only create seats inside its own hospital, and never a privileged
    // cross-tenant role (a hospital admin must not be able to mint a platform administrator).
    val callerHospital = caller.hospitalId
    val hospitalId = callerHospital ?: request.hospitalId
    if (callerHospital != null) {
      val privileged = request.roles.any { roleName -> roleName.uppercase() in PRIVILEGED_ROLES }
      if (privileged) {
        throw AccessDeniedException("SYSTEM_ROLE_NOT_ASSIGNABLE")
      }
    }
    val user =
      UserAccount(
        email = request.email.trim().lowercase(),
        phone = request.phone?.trim(),
        passwordHash = passwordEncoder.encode(request.password),
        status = UserStatus.ACTIVE,
      )
    userRepository.save(user)

    val profile =
      UserProfile(
        userId = user.id ?: throw IllegalStateException("USER_ID_MISSING"),
        firstName = request.firstName.trim(),
        lastName = request.lastName.trim(),
      )
    profileRepository.save(profile)

    if (request.roles.isNotEmpty()) {
      request.roles.forEach { roleName ->
        roleRepository.findByName(roleName).ifPresent { role ->
          userRoleRepository.save(
            UserRole(
              userId = user.id ?: throw IllegalStateException("USER_ID_MISSING"),
              role = role,
              hospitalId = hospitalId,
            ),
          )
        }
      }
    }
    logger.info { "Registered user ${user.id} (${user.email})" }
    return user
  }

  @Transactional
  fun login(
    username: String,
    password: String,
    ipAddress: String?,
    userAgent: String?,
    hospitalId: UUID?,
  ): LoginResult {
    require(username.isNotBlank()) { "USERNAME_REQUIRED" }
    require(password.isNotBlank()) { "PASSWORD_REQUIRED" }
    val user =
      userRepository
        .findByEmailIgnoreCase(username.trim())
        .orElse(userRepository.findByPhone(username.trim()).orElse(null))
        ?: return LoginResult(LoginStatus.INVALID_CREDENTIALS)

    if (user.isLocked()) {
      return LoginResult(LoginStatus.ACCOUNT_LOCKED)
    }

    if (!passwordEncoder.matches(password, user.passwordHash)) {
      // Login bookkeeping is last-write-wins: bulk updates instead of a versioned
      // entity save, which 500s when two logins on the same account race.
      val userId = user.id ?: throw IllegalStateException("USER_ID_MISSING")
      userRepository.recordFailedLogin(userId)
      if (userRepository.failedLoginAttempts(userId) >= 5) {
        userRepository.lockAccount(userId, Instant.now().plus(Duration.ofMinutes(15)))
      }
      return LoginResult(LoginStatus.INVALID_CREDENTIALS)
    }

    userRepository.recordSuccessfulLogin(
      user.id ?: throw IllegalStateException("USER_ID_MISSING"),
      Instant.now(),
    )

    val userId = user.id ?: throw IllegalStateException("USER_ID_MISSING")
    val effectiveHospital = resolveHospital(user, hospitalId)
    if (user.mfaEnabled) {
      val mfaToken = jwtService.generateMfaToken(userId)
      return LoginResult(LoginStatus.MFA_REQUIRED, mfaRequired = true, mfaToken = mfaToken, userId = userId)
    }
    val roles = userRoleRepository.findByUserId(userId).mapNotNull { it.role.name }
    if (securityPolicyService.mfaRequiredFor(effectiveHospital, roles)) {
      val mfaToken = jwtService.generateMfaToken(userId)
      return LoginResult(
        LoginStatus.MFA_ENROLLMENT_REQUIRED,
        mfaRequired = true,
        mfaToken = mfaToken,
        userId = userId,
        message = "MFA_ENROLLMENT_REQUIRED",
      )
    }

    return completeLogin(user, ipAddress, userAgent, effectiveHospital)
  }

  @Transactional
  fun verifyMfa(
    mfaToken: String,
    code: String,
    ipAddress: String?,
    userAgent: String?,
    hospitalId: UUID?,
  ): LoginResult {
    val userId = jwtService.parseMfaToken(mfaToken) ?: return LoginResult(LoginStatus.INVALID_CREDENTIALS)
    val user = userRepository.findById(userId).orElse(null) ?: return LoginResult(LoginStatus.INVALID_CREDENTIALS)
    val secret = user.mfaSecret ?: return LoginResult(LoginStatus.INVALID_CREDENTIALS)
    val trimmed = code.trim()
    val valid =
      if (Regex("^\\d{6}$").matches(trimmed)) {
        totpService.validateCode(secret, trimmed)
      } else {
        recoveryCodeService.consume(userId, trimmed)
      }
    if (!valid) {
      return LoginResult(LoginStatus.INVALID_CREDENTIALS)
    }
    return completeLogin(user, ipAddress, userAgent, resolveHospital(user, hospitalId))
  }

  @Transactional
  fun completeMfaEnrollment(
    mfaToken: String,
    ipAddress: String?,
    userAgent: String?,
    hospitalId: UUID?,
  ): LoginResult {
    val userId = jwtService.parseMfaToken(mfaToken) ?: return LoginResult(LoginStatus.INVALID_CREDENTIALS)
    val user = userRepository.findById(userId).orElse(null) ?: return LoginResult(LoginStatus.INVALID_CREDENTIALS)
    if (!user.mfaEnabled) return LoginResult(LoginStatus.INVALID_CREDENTIALS)
    return completeLogin(user, ipAddress, userAgent, resolveHospital(user, hospitalId))
  }

  /** SSO/LDAP/SCIM provisioning: find or create the external identity and mint a session. */
  @Transactional
  fun loginExternal(
    email: String,
    displayName: String?,
    provider: String,
    externalId: String?,
    defaultRole: String?,
    ipAddress: String?,
    userAgent: String?,
    hospitalId: UUID?,
  ): LoginResult {
    val normalizedEmail = email.trim().lowercase()
    require(normalizedEmail.contains("@")) { "SSO_EMAIL_INVALID" }
    var user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null)
    if (user == null) {
      val parts = (displayName?.trim().orEmpty().ifEmpty { normalizedEmail.substringBefore("@") }).split(" ", limit = 2)
      user =
        UserAccount(
          email = normalizedEmail,
          passwordHash = passwordEncoder.encode(UUID.randomUUID().toString()),
          status = UserStatus.ACTIVE,
          authProvider = provider.uppercase(),
          externalId = externalId,
        ).also { it.createdBy = null }
      userRepository.save(user)
      val userId = user.id ?: throw IllegalStateException("USER_ID_MISSING")
      profileRepository.save(
        UserProfile(
          userId = userId,
          firstName = parts.first().take(100),
          lastName = (parts.getOrNull(1) ?: "User").take(100),
          displayName = displayName?.take(200),
        ),
      )
      defaultRole?.trim()?.takeIf { it.isNotEmpty() }?.let { roleName ->
        roleRepository.findByName(roleName).ifPresent { role ->
          userRoleRepository.save(UserRole(userId = userId, role = role, hospitalId = hospitalId))
        }
      }
    } else {
      user.authProvider = provider.uppercase()
      if (externalId != null) user.externalId = externalId
      if (user.status == UserStatus.PENDING) user.status = UserStatus.ACTIVE
      userRepository.save(user)
    }
    val effectiveHospital = resolveHospital(user, hospitalId)
    val userId = user.id ?: throw IllegalStateException("USER_ID_MISSING")
    if (user.mfaEnabled) {
      return LoginResult(
        LoginStatus.MFA_REQUIRED,
        mfaRequired = true,
        mfaToken = jwtService.generateMfaToken(userId),
        userId = userId,
      )
    }
    val roles = userRoleRepository.findByUserId(userId).mapNotNull { it.role.name }
    if (securityPolicyService.mfaRequiredFor(effectiveHospital, roles)) {
      return LoginResult(
        LoginStatus.MFA_ENROLLMENT_REQUIRED,
        mfaRequired = true,
        mfaToken = jwtService.generateMfaToken(userId),
        userId = userId,
        message = "MFA_ENROLLMENT_REQUIRED",
      )
    }
    return completeLogin(user, ipAddress, userAgent, effectiveHospital)
  }

  @Transactional
  fun refresh(
    refreshToken: String,
    ipAddress: String?,
    userAgent: String?,
  ): LoginResult {
    val claims = jwtService.parseRefreshToken(refreshToken) ?: return LoginResult(LoginStatus.INVALID_CREDENTIALS)
    val session =
      sessionRepository.findById(claims.sessionId).orElse(null)
        ?: return LoginResult(LoginStatus.INVALID_CREDENTIALS)
    if (session.isRevoked() || session.isExpired()) {
      return LoginResult(LoginStatus.INVALID_CREDENTIALS)
    }
    if (session.refreshTokenHash != hash(refreshToken)) {
      return LoginResult(LoginStatus.INVALID_CREDENTIALS)
    }
    val user =
      userRepository.findById(claims.userId).orElse(null)
        ?: return LoginResult(LoginStatus.INVALID_CREDENTIALS)
    return completeLogin(user, ipAddress, userAgent, session.hospitalId)
  }

  @Transactional
  fun logout(
    accessToken: String?,
    sessionIdValue: UUID?,
  ) {
    if (sessionIdValue != null) {
      val session = sessionRepository.findById(sessionIdValue).orElse(null)
      session?.let {
        it.revokedAt = Instant.now()
        sessionRepository.save(it)
      }
      tokenBlacklistService.revokeSession(
        sessionIdValue,
        session?.refreshTokenHash ?: "none",
        Duration.ofDays(refreshTtlDays),
      )
    }
    accessToken?.let { rawToken ->
      val claims = jwtService.parseAccessToken(rawToken)
      if (claims != null) {
        tokenBlacklistService.blacklistAccessToken(claims.sessionId.toString(), claims.userId, Duration.ofMinutes(15))
      }
    }
  }

  /**
   * ADR-13 stage 1: the tenant is derived server-side from user_role assignments, never trusted
   * from the client. A claimed hospital is honored only for multi-hospital users who are assigned
   * to it. Unassigned users (platform admin) keep null = unrestricted.
   */
  private fun resolveHospital(
    user: UserAccount,
    claimed: UUID?,
  ): UUID? {
    val assigned =
      userRoleRepository
        .findByUserId(user.id ?: throw IllegalStateException("USER_ID_MISSING"))
        .mapNotNull { it.hospitalId }
        .distinct()
    return when {
      assigned.size == 1 -> assigned[0]
      assigned.size > 1 -> if (claimed != null && claimed in assigned) claimed else null
      else -> null
    }
  }

  private fun completeLogin(
    user: UserAccount,
    ipAddress: String?,
    userAgent: String?,
    hospitalId: UUID?,
  ): LoginResult {
    if (user.status == UserStatus.DISABLED) return LoginResult(LoginStatus.ACCOUNT_DISABLED)
    if (user.status != UserStatus.ACTIVE && user.status != UserStatus.PENDING) {
      return LoginResult(LoginStatus.ACCOUNT_DISABLED)
    }
    val userId = user.id ?: throw IllegalStateException("USER_ID_MISSING")
    val maxSessions = securityPolicyService.effectivePolicy(hospitalId).maxActiveSessions
    val activeSessions = sessionRepository.findByUserIdAndRevokedAtIsNull(userId)
    val overflow = activeSessions.size - (maxSessions - 1)
    if (overflow > 0) {
      activeSessions.sortedBy { it.createdAt ?: Instant.EPOCH }.take(overflow).forEach { old ->
        old.revokedAt = Instant.now()
        sessionRepository.save(old)
        tokenBlacklistService.revokeSession(
          old.id ?: throw IllegalStateException("SESSION_ID_MISSING"),
          old.refreshTokenHash,
          Duration.ofDays(refreshTtlDays),
        )
      }
    }
    val session =
      SessionRecord(
        userId = userId,
        tokenHash = UUID.randomUUID().toString(),
        refreshTokenHash = UUID.randomUUID().toString(),
        ipAddress = ipAddress,
        userAgent = userAgent?.take(512),
        deviceId = deviceRegistryService.registerOrTouch(userId, deviceRegistryService.fingerprint(userAgent), userAgent?.take(255), hospitalId).id,
        hospitalId = hospitalId,
        expiresAt = Instant.now().plus(Duration.ofDays(refreshTtlDays)),
      )
    sessionRepository.save(session)

    val sessionId = session.id ?: throw IllegalStateException("SESSION_ID_MISSING")
    val accessToken = jwtService.generateAccessToken(userId, hospitalId, sessionId)
    val newRefreshToken = jwtService.generateRefreshToken(userId, sessionId)
    session.refreshTokenHash = hash(newRefreshToken)
    sessionRepository.save(session)

    val summary = buildUserSummary(user)

    return LoginResult(
      status = LoginStatus.SUCCESS,
      userId = user.id,
      accessToken = accessToken,
      refreshToken = newRefreshToken,
      sessionId = session.id,
      user = summary,
    )
  }

  @Transactional(readOnly = true)
  fun me(userId: UUID): UserSummary {
    val user = userRepository.findById(userId).orElseThrow { IllegalStateException("USER_NOT_FOUND") }
    return buildUserSummary(user)
  }

  private fun buildUserSummary(user: UserAccount): UserSummary {
    val userId = user.id ?: throw IllegalStateException("USER_ID_MISSING")
    val roles = userRoleRepository.findByUserId(userId)
    val roleNames = roles.mapNotNull { it.role.name }
    val permissions =
      roles
        .flatMap { it.role.permissions }
        .map { it.code }
        .distinct()
    val profile = profileRepository.findByUserId(userId).orElse(null)
    return UserSummary(
      userId = userId,
      email = user.email,
      displayName = profile?.effectiveDisplayName ?: user.email,
      roles = roleNames,
      permissions = permissions,
      themePreference = profile?.themePreference ?: "clinical",
      languagePreference = profile?.languagePreference ?: "en",
    )
  }

  private fun hash(raw: String): String = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray()).joinToString("") { "%02x".format(it) }
}
