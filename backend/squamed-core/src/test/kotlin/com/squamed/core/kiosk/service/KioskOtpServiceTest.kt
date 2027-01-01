package com.squamed.core.kiosk.service

import com.squamed.core.kiosk.api.KioskOtpRequest
import com.squamed.core.kiosk.api.KioskOtpVerifyRequest
import com.squamed.core.kiosk.domain.KioskOtpChallenge
import com.squamed.core.kiosk.repository.KioskOtpChallengeRepository
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.receptionqueue.service.KioskService
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

class KioskOtpServiceTest {
  private val kioskService = mockk<KioskService>()
  private val repository = mockk<KioskOtpChallengeRepository>()
  private val hospitalId = UUID.randomUUID()
  private val patientId = UUID.randomUUID()
  private val phone = "9999999999"
  private val challenges = mutableMapOf<UUID, KioskOtpChallenge>()
  private val patient =
    PatientRecord(
      hospitalId = hospitalId,
      mrn = "MRN-1",
      firstName = "Asha",
      lastName = "Rao",
      dateOfBirth = LocalDate.of(1990, 1, 1),
      gender = "female",
      phone = phone,
    ).also { it.id = patientId }

  @BeforeEach
  fun setUp() {
    challenges.clear()
    every { kioskService.resolvePatientForOtp("mobile", phone, hospitalId) } returns patient
    every { repository.save(any()) } answers {
      val challenge = firstArg<KioskOtpChallenge>()
      if (challenge.id == null) challenge.id = UUID.randomUUID()
      challenges[challenge.id!!] = challenge
      challenge
    }
    every { repository.findByIdAndHospitalId(any(), any()) } answers {
      val id = firstArg<UUID>()
      val hid = secondArg<UUID>()
      challenges[id]?.takeIf { it.hospitalId == hid }
    }
    every { repository.findByVerificationTokenHashAndHospitalId(any(), any()) } answers {
      val hash = firstArg<String>()
      val hid = secondArg<UUID>()
      challenges.values.firstOrNull { it.hospitalId == hid && it.verificationTokenHash == hash }
    }
  }

  private fun service(
    required: Boolean = false,
    exposeDemoOtp: Boolean = true,
  ): Pair<KioskOtpService, KioskOtpGate> {
    val gate = KioskOtpGate(repository, required = required, exposeDemoOtp = exposeDemoOtp)
    return KioskOtpService(kioskService, repository, gate) to gate
  }

  @Test
  fun `request generates six digit otp stored hashed and exposes demo otp only when configured`() {
    val (otpService, _) = service(exposeDemoOtp = true)
    val response = otpService.request(KioskOtpRequest("mobile", phone), hospitalId)
    val otp = response.demoOtp
    assertNotNull(otp)
    assertTrue(Regex("^\\d{6}$").matches(otp!!))
    assertTrue(response.expiresAt.isAfter(Instant.now()))
    val stored = challenges.getValue(response.challengeId)
    assertEquals(patientId, stored.patientId)
    assertEquals(5, stored.maxAttempts)
    assertNotEquals(otp, stored.otpHash)
    assertEquals(KioskOtpCrypto.sha256Hex("${stored.otpSalt}:$otp"), stored.otpHash)

    val (hiddenService, _) = service(exposeDemoOtp = false)
    val hidden = hiddenService.request(KioskOtpRequest("mobile", phone), hospitalId)
    assertNull(hidden.demoOtp)
  }

  @Test
  fun `verify returns short lived token and otp is single use`() {
    val (otpService, gate) = service()
    val requested = otpService.request(KioskOtpRequest("mobile", phone), hospitalId)
    val verified = otpService.verify(KioskOtpVerifyRequest(requested.challengeId, requested.demoOtp!!), hospitalId)
    assertEquals(patientId, verified.patientId)
    assertTrue(verified.verificationToken.isNotBlank())
    assertTrue(verified.expiresAt.isAfter(Instant.now()))
    val stored = challenges.getValue(requested.challengeId)
    assertNotNull(stored.verifiedAt)
    assertNotNull(stored.consumedAt)
    assertEquals(KioskOtpCrypto.sha256Hex(verified.verificationToken), stored.verificationTokenHash)

    gate.requireVerified(patientId, hospitalId, verified.verificationToken)
    val wrongPatient =
      assertThrows<IllegalArgumentException> {
        gate.requireVerified(UUID.randomUUID(), hospitalId, verified.verificationToken)
      }
    assertEquals("KIOSK_OTP_TOKEN_INVALID", wrongPatient.message)

    val reused =
      assertThrows<IllegalArgumentException> {
        otpService.verify(KioskOtpVerifyRequest(requested.challengeId, requested.demoOtp!!), hospitalId)
      }
    assertEquals("KIOSK_OTP_ALREADY_USED", reused.message)
  }

  @Test
  fun `expired otp is rejected`() {
    val (otpService, _) = service()
    val requested = otpService.request(KioskOtpRequest("mobile", phone), hospitalId)
    challenges.getValue(requested.challengeId).expiresAt = Instant.now().minusSeconds(1)
    val error =
      assertThrows<IllegalArgumentException> {
        otpService.verify(KioskOtpVerifyRequest(requested.challengeId, requested.demoOtp!!), hospitalId)
      }
    assertEquals("KIOSK_OTP_EXPIRED", error.message)
  }

  @Test
  fun `wrong otp attempts are counted and locked at five`() {
    val (otpService, _) = service()
    val requested = otpService.request(KioskOtpRequest("mobile", phone), hospitalId)
    val wrong = if (requested.demoOtp == "000000") "111111" else "000000"
    repeat(4) {
      val error =
        assertThrows<IllegalArgumentException> {
          otpService.verify(KioskOtpVerifyRequest(requested.challengeId, wrong), hospitalId)
        }
      assertEquals("KIOSK_OTP_INVALID", error.message)
    }
    assertEquals(4, challenges.getValue(requested.challengeId).attempts)
    val locked =
      assertThrows<IllegalArgumentException> {
        otpService.verify(KioskOtpVerifyRequest(requested.challengeId, wrong), hospitalId)
      }
    assertEquals("KIOSK_OTP_ATTEMPTS_EXCEEDED", locked.message)
    assertEquals(5, challenges.getValue(requested.challengeId).attempts)
    val afterLock =
      assertThrows<IllegalArgumentException> {
        otpService.verify(KioskOtpVerifyRequest(requested.challengeId, requested.demoOtp!!), hospitalId)
      }
    assertEquals("KIOSK_OTP_ATTEMPTS_EXCEEDED", afterLock.message)
  }

  @Test
  fun `gate requires token when enabled and rejects expired tokens`() {
    val (otpService, requiredGate) = service(required = true)
    val missing =
      assertThrows<IllegalArgumentException> {
        requiredGate.requireVerified(patientId, hospitalId, null)
      }
    assertEquals("KIOSK_OTP_REQUIRED", missing.message)

    val requested = otpService.request(KioskOtpRequest("mobile", phone), hospitalId)
    val verified = otpService.verify(KioskOtpVerifyRequest(requested.challengeId, requested.demoOtp!!), hospitalId)
    requiredGate.requireVerified(patientId, hospitalId, verified.verificationToken)
    challenges.getValue(requested.challengeId).verificationExpiresAt = Instant.now().minusSeconds(1)
    val expired =
      assertThrows<IllegalArgumentException> {
        requiredGate.requireVerified(patientId, hospitalId, verified.verificationToken)
      }
    assertEquals("KIOSK_OTP_TOKEN_EXPIRED", expired.message)

    val (_, optionalGate) = service(required = false)
    optionalGate.requireVerified(patientId, hospitalId, null)
  }
}
