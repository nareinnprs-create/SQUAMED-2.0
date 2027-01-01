package com.squamed.core.kiosk.service

import com.squamed.core.kiosk.repository.KioskOtpChallengeRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.util.Base64
import java.util.UUID

object KioskOtpCrypto {
  private val secureRandom = SecureRandom()

  fun sha256Hex(value: String): String =
    MessageDigest
      .getInstance("SHA-256")
      .digest(value.toByteArray(Charsets.UTF_8))
      .joinToString("") { "%02x".format(it) }

  fun randomToken(bytes: Int = 32): String {
    val buffer = ByteArray(bytes)
    secureRandom.nextBytes(buffer)
    return Base64.getUrlEncoder().withoutPadding().encodeToString(buffer)
  }

  fun secureEquals(
    a: String,
    b: String,
  ): Boolean = MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))
}

/**
 * Kiosk phone-OTP gate. When `squamed.kiosk.otp.required` is true every patient lookup/check-in
 * needs a short-lived verification token from POST /api/v1/kiosk/otp/verify; otherwise a supplied
 * token is still validated, and token-less legacy kiosk calls keep working.
 */
@Service
class KioskOtpGate(
  private val challengeRepository: KioskOtpChallengeRepository,
  @Value("\${squamed.kiosk.otp.required:false}") val required: Boolean = false,
  @Value("\${squamed.kiosk.otp.expose-demo-otp:true}") val exposeDemoOtp: Boolean = true,
) {
  fun requireVerified(
    patientId: UUID,
    hospitalId: UUID,
    verificationToken: String?,
  ) {
    val token = verificationToken?.trim()?.ifEmpty { null }
    if (token == null) {
      if (required) throw IllegalArgumentException("KIOSK_OTP_REQUIRED")
      return
    }
    val challenge =
      challengeRepository.findByVerificationTokenHashAndHospitalId(
        KioskOtpCrypto.sha256Hex(token),
        hospitalId,
      ) ?: throw IllegalArgumentException("KIOSK_OTP_TOKEN_INVALID")
    val expiresAt = challenge.verificationExpiresAt
    if (challenge.verifiedAt == null || expiresAt == null || !expiresAt.isAfter(Instant.now())) {
      throw IllegalArgumentException("KIOSK_OTP_TOKEN_EXPIRED")
    }
    if (challenge.patientId != patientId) throw IllegalArgumentException("KIOSK_OTP_TOKEN_INVALID")
  }
}
