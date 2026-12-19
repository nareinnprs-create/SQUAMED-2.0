package com.squamed.core.identity.service

import com.squamed.core.identity.repository.UserAccountRepository
import com.squamed.core.identity.security.JwtService
import com.squamed.core.identity.security.TotpService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class MfaService(
  private val userRepository: UserAccountRepository,
  private val totpService: TotpService,
  private val jwtService: JwtService,
  private val recoveryCodeService: RecoveryCodeService,
) {
  data class MfaSetupResponse(
    val otpAuthUrl: String,
    val secret: String,
  )

  data class MfaEnrollmentResult(
    val otpAuthUrl: String,
    val secret: String,
  )

  data class MfaConfirmResult(
    val enabled: Boolean,
    val recoveryCodes: List<String>,
  )

  @Transactional
  fun beginMfaSetup(userId: UUID): MfaSetupResponse {
    val user = userRepository.findById(userId).orElseThrow { IllegalStateException("USER_NOT_FOUND") }
    val secret = user.mfaSecret ?: totpService.generateSecret()
    if (user.mfaSecret == null) {
      user.mfaSecret = secret
      userRepository.save(user)
    }
    val otpAuthUrl = "otpauth://totp/SQUAMED:${user.email}?secret=${totpService.toBase32(secret)}&issuer=SQUAMED&period=30&digits=6"
    return MfaSetupResponse(otpAuthUrl = otpAuthUrl, secret = secret)
  }

  @Transactional
  fun enableMfa(
    userId: UUID,
    verificationCode: String,
  ) {
    val user = userRepository.findById(userId).orElseThrow { IllegalStateException("USER_NOT_FOUND") }
    val secret = user.mfaSecret ?: throw IllegalStateException("MFA_SETUP_NOT_STARTED")
    if (!totpService.validateCode(secret, verificationCode)) {
      throw IllegalArgumentException("INVALID_MFA_CODE")
    }
    user.mfaEnabled = true
    userRepository.save(user)
  }

  @Transactional
  fun beginEnrollment(mfaToken: String): MfaEnrollmentResult {
    val userId = jwtService.parseMfaToken(mfaToken) ?: throw IllegalArgumentException("MFA_TOKEN_INVALID")
    val setup = beginMfaSetup(userId)
    return MfaEnrollmentResult(setup.otpAuthUrl, setup.secret)
  }

  @Transactional
  fun confirmEnrollment(
    mfaToken: String,
    verificationCode: String,
  ): MfaConfirmResult {
    val userId = jwtService.parseMfaToken(mfaToken) ?: throw IllegalArgumentException("MFA_TOKEN_INVALID")
    enableMfa(userId, verificationCode)
    val codes = recoveryCodeService.regenerate(userId)
    return MfaConfirmResult(enabled = true, recoveryCodes = codes)
  }
}
