package com.squamed.core.telemedicine.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.telemedicine.domain.EsanjeevaniReferral
import com.squamed.core.telemedicine.repository.EsanjeevaniReferralRepository
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

class EsanjeevaniSandboxTest {
  private val repository = mockk<EsanjeevaniReferralRepository>(relaxed = true)

  @Test
  fun `sandbox send simulates acceptance when no endpoint is configured`() {
    val hospitalId = UUID.randomUUID()
    val referral =
      EsanjeevaniReferral(
        hospitalId = hospitalId,
        patientId = UUID.randomUUID(),
        specialty = "Cardiology",
        reason = "Chest pain review",
      )
    referral.id = UUID.randomUUID()
    every { repository.findByIdAndHospitalId(referral.id!!, hospitalId) } returns referral
    every { repository.save(any()) } answers { firstArg() }
    val service = EsanjeevaniService(repository, "sandbox", "", "", "", ObjectMapper())
    val result = service.send(hospitalId, referral.id!!, null, null)
    assertEquals("SENT", result.status)
    assertEquals("SANDBOX", result.mode)
    assertEquals("sandbox://esanjeevani", result.endpointUrl)
    assertEquals(200, result.lastAttemptStatus)
    assertTrue(result.externalRef?.startsWith("ESNJ-SBX-") == true)
    assertTrue(result.lastAttemptDetail?.contains("SANDBOX") == true)
  }

  @Test
  fun `live mode without a configured url fails honestly`() {
    val hospitalId = UUID.randomUUID()
    val referral =
      EsanjeevaniReferral(
        hospitalId = hospitalId,
        patientId = UUID.randomUUID(),
        specialty = "Cardiology",
        reason = "Chest pain review",
      )
    referral.id = UUID.randomUUID()
    every { repository.findByIdAndHospitalId(referral.id!!, hospitalId) } returns referral
    val service = EsanjeevaniService(repository, "live", "", "", "", ObjectMapper())
    val error =
      org.junit.jupiter.api
        .assertThrows<IllegalStateException> { service.send(hospitalId, referral.id!!, null, null) }
    assertEquals("ESANJEEVANI_LIVE_NOT_CONFIGURED", error.message)
  }
}
