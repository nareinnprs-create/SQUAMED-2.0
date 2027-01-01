package com.squamed.core.contenti18n.service

import com.squamed.core.contenti18n.domain.ContentI18nPhrase
import com.squamed.core.contenti18n.domain.ContentI18nTranslation
import com.squamed.core.contenti18n.repository.ContentI18nExportRepository
import com.squamed.core.contenti18n.repository.ContentI18nGlossaryRepository
import com.squamed.core.contenti18n.repository.ContentI18nLocalePackRepository
import com.squamed.core.contenti18n.repository.ContentI18nPhraseRepository
import com.squamed.core.contenti18n.repository.ContentI18nReviewRepository
import com.squamed.core.contenti18n.repository.ContentI18nTranslationRepository
import com.squamed.core.events.DomainEventPublisher
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.UUID

class ContentI18nServiceTest {
  private val hospitalId = UUID.randomUUID()
  private val phraseId = UUID.randomUUID()
  private val phraseRepository = mockk<ContentI18nPhraseRepository>(relaxed = true)
  private val translationRepository = mockk<ContentI18nTranslationRepository>(relaxed = true)
  private val service =
    ContentI18nService(
      phraseRepository,
      translationRepository,
      mockk<ContentI18nLocalePackRepository>(relaxed = true),
      mockk<ContentI18nReviewRepository>(relaxed = true),
      mockk<ContentI18nGlossaryRepository>(relaxed = true),
      mockk<ContentI18nExportRepository>(relaxed = true),
      mockk<DomainEventPublisher>(relaxed = true),
    )

  private fun phrase(
    key: String,
    source: String,
    status: String = "ACTIVE",
  ) = ContentI18nPhrase(hospitalId, key, "PRINT", source, status).also { it.id = phraseId }

  private fun translation(
    locale: String,
    text: String,
    status: String = "PUBLISHED",
  ) = ContentI18nTranslation(hospitalId, phraseId, locale, text, status).also { it.id = UUID.randomUUID() }

  @Test
  fun `returns published translation for locale`() {
    val phrase = phrase("print.receipt.title", "Payment Receipt")
    every { phraseRepository.findByHospitalIdAndPhraseKey(hospitalId, "print.receipt.title") } returns phrase
    every { translationRepository.findByHospitalIdAndPhraseIdAndLocaleCode(hospitalId, phraseId, "hi") } returns
      translation("hi", "भुगतान रसीद")

    assertEquals("भुगतान रसीद", service.translate(hospitalId, "hi", "print.receipt.title", "Payment Receipt"))
  }

  @Test
  fun `falls back to English source when translation is missing or draft`() {
    val phrase = phrase("print.receipt.title", "Payment Receipt")
    every { phraseRepository.findByHospitalIdAndPhraseKey(hospitalId, "print.receipt.title") } returns phrase
    every { translationRepository.findByHospitalIdAndPhraseIdAndLocaleCode(hospitalId, phraseId, "hi") } returns
      translation("hi", "ड्राफ्ट", status = "DRAFT")

    assertEquals("Payment Receipt", service.translate(hospitalId, "hi", "print.receipt.title", "Payment Receipt"))
    assertEquals("Payment Receipt", service.translate(hospitalId, "en", "print.receipt.title", "Payment Receipt"))
  }

  @Test
  fun `falls back to English source when phrase is missing`() {
    every { phraseRepository.findByHospitalIdAndPhraseKey(hospitalId, "print.missing") } returns null
    every { phraseRepository.findFirstByHospitalIdAndSourceText(hospitalId, "Missing label") } returns null

    assertEquals("Missing label", service.translate(hospitalId, "ta", "print.missing", "Missing label"))
    assertEquals("Missing label", service.translate(null, "hi", "print.missing", "Missing label"))
  }

  @Test
  fun `resolves region locale through base language and source-text fallback`() {
    val phrase = phrase("print.invoice.title", "Invoice")
    every { phraseRepository.findByHospitalIdAndPhraseKey(hospitalId, "print.invoice.title") } returns null
    every { phraseRepository.findFirstByHospitalIdAndSourceText(hospitalId, "Invoice") } returns phrase
    every { translationRepository.findByHospitalIdAndPhraseIdAndLocaleCode(hospitalId, phraseId, "ta-in") } returns null
    every { translationRepository.findByHospitalIdAndPhraseIdAndLocaleCode(hospitalId, phraseId, "ta") } returns
      translation("ta", "விலைப்பட்டியல்")

    assertEquals("விலைப்பட்டியல்", service.translate(hospitalId, "ta-IN", "print.invoice.title", "Invoice"))
  }

  @Test
  fun `request locale normalizes explicit values and accept language headers`() {
    assertEquals("hi", ContentI18nService.normalizeLocaleTag("hi-IN,en;q=0.8"))
    assertEquals("ta", ContentI18nService.normalizeLocaleTag("TA"))
    assertEquals("en", ContentI18nService.normalizeLocaleTag("*"))
    assertEquals("en", ContentI18nService.normalizeLocaleTag(null))
    assertEquals("mr", ContentI18nService.requestLocale("mr"))
  }
}
