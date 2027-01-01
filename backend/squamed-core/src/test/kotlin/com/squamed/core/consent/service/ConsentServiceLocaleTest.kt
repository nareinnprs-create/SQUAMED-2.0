package com.squamed.core.consent.service

import com.squamed.core.consent.domain.Consent
import com.squamed.core.consent.repository.ConsentChannelOptInRepository
import com.squamed.core.consent.repository.ConsentHistoryRepository
import com.squamed.core.consent.repository.ConsentRepository
import com.squamed.core.consent.repository.ConsentTemplateRepository
import com.squamed.core.contenti18n.service.ContentI18nService
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.hospitalconfig.domain.Hospital
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.util.Optional
import java.util.UUID

class ConsentServiceLocaleTest {
  private val hospitalId = UUID.randomUUID()
  private val consentId = UUID.randomUUID()
  private val patientId = UUID.randomUUID()
  private val consentRepository = mockk<ConsentRepository>()
  private val historyRepository = mockk<ConsentHistoryRepository>()
  private val templateRepository = mockk<ConsentTemplateRepository>(relaxed = true)
  private val patientRecordRepository = mockk<PatientRecordRepository>()
  private val hospitalRepository = mockk<HospitalRepository>()
  private val contentI18nService = mockk<ContentI18nService>()
  private val service =
    ConsentService(
      consentRepository,
      mockk<ConsentChannelOptInRepository>(relaxed = true),
      mockk<DomainEventPublisher>(relaxed = true),
      templateRepository,
      historyRepository,
      patientRecordRepository,
      hospitalRepository,
      contentI18nService,
    )

  private val translations =
    mapOf(
      "consent.record_title" to "सहमति रिकॉर्ड",
      "consent.witness_name" to "गवाह का नाम",
      "consent.patient_signature" to "मरीज़ / प्रतिनिधि हस्ताक्षर",
    )

  private fun stubConsent() {
    val consent =
      Consent(
        hospitalId = hospitalId,
        patientId = patientId,
        purpose = "treatment",
        status = "granted",
        scope = "Procedure consent",
        signatureData = "signed",
        signedByName = "Asha Rao",
        signedAt = Instant.parse("2026-12-19T10:00:00Z"),
        language = "hi",
      ).also { it.id = consentId }
    every { consentRepository.findById(consentId) } returns Optional.of(consent)
    every { consentRepository.save(any()) } answers { firstArg<Consent>() }
    every { patientRecordRepository.findById(patientId) } returns Optional.empty()
    every { historyRepository.findByConsentIdOrderByVersionNoAsc(consentId) } returns emptyList()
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
  fun `signed consent copy uses translated labels and title fallback`() {
    stubConsent()
    val html = service.signedCopyHtml(consentId, hospitalId, "hi")

    assertTrue(html.contains("<html lang=\"hi\">"))
    assertTrue(html.contains("सहमति रिकॉर्ड"))
    assertTrue(html.contains("गवाह का नाम"))
    assertTrue(html.contains("मरीज़ / प्रतिनिधि हस्ताक्षर"))
    assertFalse(html.contains("Consent record"))
  }

  @Test
  fun `signed consent copy falls back to English by default`() {
    stubConsent()
    val html = service.signedCopyHtml(consentId, hospitalId)

    assertTrue(html.contains("<html lang=\"en\">"))
    assertTrue(html.contains("Consent record"))
    assertTrue(html.contains("Witness name"))
  }
}
