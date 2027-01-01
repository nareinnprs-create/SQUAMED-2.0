package com.squamed.core.kiosk.service

import com.squamed.core.kiosk.api.KioskOtpRequest
import com.squamed.core.kiosk.api.KioskOtpRequestResponse
import com.squamed.core.kiosk.api.KioskOtpVerifyRequest
import com.squamed.core.kiosk.api.KioskOtpVerifyResponse
import com.squamed.core.kiosk.domain.KioskOtpChallenge
import com.squamed.core.kiosk.repository.KioskOtpChallengeRepository
import com.squamed.core.receptionqueue.service.KioskService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.SecureRandom
import java.time.Instant
import java.util.UUID

/** Lightweight sandbox phone-OTP contract for kiosk patient lookup/check-in (no live SMS/PSP). */
@Service
class KioskOtpService(
  private val kioskService: KioskService,
  private val challengeRepository: KioskOtpChallengeRepository,
  private val gate: KioskOtpGate,
) {
  private val secureRandom = SecureRandom()

  @Transactional
  fun request(
    dto: KioskOtpRequest,
    hospitalId: UUID,
  ): KioskOtpRequestResponse {
    if (dto.identifierType.isBlank() || dto.identifier.isBlank()) {
      throw IllegalArgumentException("KIOSK_OTP_IDENTIFIER_REQUIRED")
    }
    val patient = kioskService.resolvePatientForOtp(dto.identifierType, dto.identifier, hospitalId)
    val patientId = patient.id ?: throw IllegalStateException("PATIENT_ID_MISSING")
    val otp = String.format("%06d", secureRandom.nextInt(1_000_000))
    val salt = KioskOtpCrypto.randomToken(16)
    val now = Instant.now()
    val challenge =
      KioskOtpChallenge(
        hospitalId = hospitalId,
        patientId = patientId,
        identifierType = dto.identifierType.trim().lowercase(),
        otpHash = KioskOtpCrypto.sha256Hex("$salt:$otp"),
        otpSalt = salt,
        expiresAt = now.plusSeconds(OTP_TTL_SECONDS),
        maxAttempts = MAX_ATTEMPTS,
      )
    val saved = challengeRepository.save(challenge)
    return KioskOtpRequestResponse(
      challengeId = saved.id ?: throw IllegalStateException("KIOSK_OTP_CHALLENGE_ID_MISSING"),
      expiresAt = saved.expiresAt,
      demoOtp = if (gate.exposeDemoOtp) otp else null,
    )
  }

  /** Wrong-OTP attempt counters must persist even though the call fails, hence noRollbackFor. */
  @Transactional(noRollbackFor = [IllegalArgumentException::class])
  fun verify(
    dto: KioskOtpVerifyRequest,
    hospitalId: UUID,
  ): KioskOtpVerifyResponse {
    val challenge =
      challengeRepository.findByIdAndHospitalId(dto.challengeId, hospitalId)
        ?: throw IllegalArgumentException("KIOSK_OTP_NOT_FOUND")
    val now = Instant.now()
    if (challenge.consumedAt != null || challenge.verifiedAt != null) {
      throw IllegalArgumentException("KIOSK_OTP_ALREADY_USED")
    }
    if (!challenge.expiresAt.isAfter(now)) throw IllegalArgumentException("KIOSK_OTP_EXPIRED")
    if (challenge.attempts >= challenge.maxAttempts) {
      throw IllegalArgumentException("KIOSK_OTP_ATTEMPTS_EXCEEDED")
    }
    val candidateHash = KioskOtpCrypto.sha256Hex("${challenge.otpSalt}:${dto.otp.trim()}")
    if (!KioskOtpCrypto.secureEquals(candidateHash, challenge.otpHash)) {
      challenge.attempts += 1
      challengeRepository.save(challenge)
      if (challenge.attempts >= challenge.maxAttempts) {
        throw IllegalArgumentException("KIOSK_OTP_ATTEMPTS_EXCEEDED")
      }
      throw IllegalArgumentException("KIOSK_OTP_INVALID")
    }
    val token = KioskOtpCrypto.randomToken()
    val tokenExpiresAt = now.plusSeconds(TOKEN_TTL_SECONDS)
    challenge.verifiedAt = now
    challenge.consumedAt = now
    challenge.verificationTokenHash = KioskOtpCrypto.sha256Hex(token)
    challenge.verificationExpiresAt = tokenExpiresAt
    challengeRepository.save(challenge)
    return KioskOtpVerifyResponse(
      verificationToken = token,
      expiresAt = tokenExpiresAt,
      patientId = challenge.patientId,
    )
  }

  companion object {
    const val OTP_TTL_SECONDS = 300L
    const val TOKEN_TTL_SECONDS = 600L
    const val MAX_ATTEMPTS = 5
  }
}
