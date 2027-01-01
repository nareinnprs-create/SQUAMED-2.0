package com.squamed.core.statutory.service

import com.squamed.core.contenti18n.service.ContentI18nService
import com.squamed.core.hospitalconfig.domain.Hospital
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.insurance.repository.ClaimRepository
import com.squamed.core.laboratory.repository.CriticalResultRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.pharmacy.repository.DispensationRepository
import com.squamed.core.pharmacy.repository.PharmacyStockRepository
import com.squamed.core.statutory.domain.BirthRegister
import com.squamed.core.statutory.repository.BirthRegisterRepository
import com.squamed.core.statutory.repository.BmwLogRepository
import com.squamed.core.statutory.repository.DeathRegisterRepository
import com.squamed.core.statutory.repository.IdspNotificationRepository
import com.squamed.core.statutory.repository.MlcCaseRepository
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.util.Optional
import java.util.UUID

class StatutoryServiceLocaleTest {
  private val hospitalId = UUID.randomUUID()
  private val birthId = UUID.randomUUID()
  private val motherId = UUID.randomUUID()
  private val birthRepository = mockk<BirthRegisterRepository>()
  private val hospitalRepository = mockk<HospitalRepository>()
  private val patientRecordRepository = mockk<PatientRecordRepository>()
  private val contentI18nService = mockk<ContentI18nService>()
  private val service =
    StatutoryService(
      mockk<MlcCaseRepository>(relaxed = true),
      birthRepository,
      mockk<DeathRegisterRepository>(relaxed = true),
      mockk<BmwLogRepository>(relaxed = true),
      mockk<IdspNotificationRepository>(relaxed = true),
      mockk<DispensationRepository>(relaxed = true),
      mockk<PharmacyStockRepository>(relaxed = true),
      mockk<CriticalResultRepository>(relaxed = true),
      mockk<ClaimRepository>(relaxed = true),
      patientRecordRepository,
      hospitalRepository,
      contentI18nService,
    )

  private val translations =
    mapOf(
      "statutory.birth_certificate.title" to "जन्म रजिस्टर प्रमाणपत्र",
      "statutory.birth_certificate.heading" to "जन्म रजिस्टर उद्धरण",
      "statutory.field.registration_number" to "पंजीकरण संख्या",
    )

  private fun stubBirth() {
    val birth =
      BirthRegister(
        hospitalId = hospitalId,
        motherPatientId = motherId,
        registrationNumber = "BR-001",
        babySex = "F",
        birthAt = Instant.parse("2026-12-19T10:00:00Z"),
        weightGrams = 3200,
        informant = "Father",
      )
    every { birthRepository.findByIdAndHospitalId(birthId, hospitalId) } returns birth
    every { patientRecordRepository.findById(motherId) } returns Optional.empty()
    every { hospitalRepository.findById(hospitalId) } returns
      Optional.of(Hospital(name = "Demo Hospital", code = "DEMO", country = "India"))
    every { contentI18nService.translate(hospitalId, any(), any(), any()) } answers {
      val locale = secondArg<String>()
      val key = thirdArg<String>()
      val source = invocation.args[3] as String
      if (locale == "hi") translations[key] ?: source else source
    }
  }

  @Test
  fun `birth certificate renders translated heading and labels when locale is passed`() {
    stubBirth()
    val html = service.birthCertificateHtml(birthId, hospitalId, "hi")

    assertTrue(html.contains("<html lang=\"hi\">"))
    assertTrue(html.contains("जन्म रजिस्टर उद्धरण"))
    assertTrue(html.contains("पंजीकरण संख्या"))
    assertFalse(html.contains("Birth Register Extract"))
  }

  @Test
  fun `birth certificate falls back to English by default`() {
    stubBirth()
    val html = service.birthCertificateHtml(birthId, hospitalId)

    assertTrue(html.contains("<html lang=\"en\">"))
    assertTrue(html.contains("Birth Register Extract"))
    assertTrue(html.contains("Registration number"))
  }
}
