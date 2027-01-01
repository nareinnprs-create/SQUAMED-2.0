package com.squamed.core.contenti18n.service

import com.squamed.core.contenti18n.api.ContentI18nBundleEntryDto
import com.squamed.core.contenti18n.api.ContentI18nExportDto
import com.squamed.core.contenti18n.api.ContentI18nExportRequest
import com.squamed.core.contenti18n.api.ContentI18nExportStatusRequest
import com.squamed.core.contenti18n.api.ContentI18nGlossaryDto
import com.squamed.core.contenti18n.api.ContentI18nGlossaryRequest
import com.squamed.core.contenti18n.api.ContentI18nGlossaryStatusRequest
import com.squamed.core.contenti18n.api.ContentI18nLocalePackDto
import com.squamed.core.contenti18n.api.ContentI18nLocalePackRequest
import com.squamed.core.contenti18n.api.ContentI18nLocalePackStatusRequest
import com.squamed.core.contenti18n.api.ContentI18nPhraseDto
import com.squamed.core.contenti18n.api.ContentI18nPhraseRequest
import com.squamed.core.contenti18n.api.ContentI18nPhraseStatusRequest
import com.squamed.core.contenti18n.api.ContentI18nReviewDto
import com.squamed.core.contenti18n.api.ContentI18nReviewRequest
import com.squamed.core.contenti18n.api.ContentI18nReviewStatusRequest
import com.squamed.core.contenti18n.api.ContentI18nTranslationDto
import com.squamed.core.contenti18n.api.ContentI18nTranslationRequest
import com.squamed.core.contenti18n.api.ContentI18nTranslationStatusRequest
import com.squamed.core.contenti18n.domain.ContentI18nExport
import com.squamed.core.contenti18n.domain.ContentI18nGlossary
import com.squamed.core.contenti18n.domain.ContentI18nLocalePack
import com.squamed.core.contenti18n.domain.ContentI18nPhrase
import com.squamed.core.contenti18n.domain.ContentI18nReview
import com.squamed.core.contenti18n.domain.ContentI18nTranslation
import com.squamed.core.contenti18n.repository.ContentI18nExportRepository
import com.squamed.core.contenti18n.repository.ContentI18nGlossaryRepository
import com.squamed.core.contenti18n.repository.ContentI18nLocalePackRepository
import com.squamed.core.contenti18n.repository.ContentI18nPhraseRepository
import com.squamed.core.contenti18n.repository.ContentI18nReviewRepository
import com.squamed.core.contenti18n.repository.ContentI18nTranslationRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.context.request.RequestContextHolder
import org.springframework.web.context.request.ServletRequestAttributes
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class ContentI18nService(
  private val phraseRepository: ContentI18nPhraseRepository,
  private val translationRepository: ContentI18nTranslationRepository,
  private val localePackRepository: ContentI18nLocalePackRepository,
  private val reviewRepository: ContentI18nReviewRepository,
  private val glossaryRepository: ContentI18nGlossaryRepository,
  private val exportRepository: ContentI18nExportRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val CATEGORIES = setOf("CONSENT", "PRINT", "CLINICAL", "PATIENT_EDUCATION", "NAV")
    val PHRASE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val TRANSLATION_STATUSES = setOf("DRAFT", "PUBLISHED")
    val LOCALE_PACK_STATUSES = setOf("DRAFT", "ACTIVE")
    val REVIEW_STATUSES = setOf("PENDING", "APPROVED", "REJECTED")
    val GLOSSARY_STATUSES = setOf("ACTIVE", "INACTIVE")
    val EXPORT_STATUSES = setOf("QUEUED", "COMPLETED", "FAILED")
    private val LOCALE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")
    private val PHRASE_KEY_PATTERN = Regex("^[A-Za-z0-9._-]{2,160}$")

    /** Resolve locale from explicit value, `locale` query param, or Accept-Language; defaults to en. */
    fun requestLocale(explicit: String? = null): String {
      val direct = explicit?.trim()?.takeIf { it.isNotEmpty() }
      if (direct != null) return normalizeLocaleTag(direct)
      val request = (RequestContextHolder.getRequestAttributes() as? ServletRequestAttributes)?.request
      val param = request?.getParameter("locale")?.trim()?.takeIf { it.isNotEmpty() }
      if (param != null) return normalizeLocaleTag(param)
      return normalizeLocaleTag(request?.getHeader("Accept-Language"))
    }

    fun normalizeLocaleTag(raw: String?): String {
      val primary =
        raw
          ?.split(",")
          ?.map { it.substringBefore(";").trim() }
          ?.firstOrNull { it.isNotEmpty() && !it.startsWith("*") }
          ?.substringBefore("-")
          ?.substringBefore("_")
          ?.lowercase()
      return if (primary != null && Regex("^[a-z]{2,3}$").matches(primary)) primary else "en"
    }
  }

  /**
   * Resolve a translated label for print/statutory/consent outputs. Looks up by phrase key, then by
   * English source text, and falls back to the English source when no published translation exists.
   */
  @Transactional(readOnly = true)
  fun translate(
    hospitalId: UUID?,
    localeCode: String?,
    phraseKey: String,
    sourceText: String = phraseKey,
  ): String {
    val fallback = sourceText.ifBlank { phraseKey }
    val locale = normalizeLocale(localeCode, required = false) ?: "en"
    if (hospitalId == null) return fallback
    val phrase =
      phraseRepository.findByHospitalIdAndPhraseKey(hospitalId, phraseKey)
        ?: phraseRepository.findFirstByHospitalIdAndSourceText(hospitalId, fallback)
        ?: return fallback
    if (phrase.status != "ACTIVE") return phrase.sourceText.ifBlank { fallback }
    val baseLocale = locale.substringBefore('-').substringBefore('_')
    if (baseLocale == "en") return phrase.sourceText.ifBlank { fallback }
    val translation =
      translationRepository.findByHospitalIdAndPhraseIdAndLocaleCode(hospitalId, phrase.id!!, locale)
        ?: if (baseLocale != locale) {
          translationRepository.findByHospitalIdAndPhraseIdAndLocaleCode(hospitalId, phrase.id!!, baseLocale)
        } else {
          null
        }
    return if (translation?.status == "PUBLISHED" && translation.translatedText.isNotBlank()) {
      translation.translatedText
    } else {
      phrase.sourceText.ifBlank { fallback }
    }
  }

  // --- Phrases -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun phrases(
    hospitalId: UUID,
    category: String?,
    status: String?,
  ): List<ContentI18nPhraseDto> {
    val cat = normalizeCategory(category, required = false)
    val st = normalizeStatus(status, PHRASE_STATUSES)
    return phraseRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { cat == null || it.category == cat }
      .filter { st == null || it.status == st }
      .map { ContentI18nPhraseDto.from(it) }
  }

  @Transactional
  fun createPhrase(
    hospitalId: UUID,
    req: ContentI18nPhraseRequest,
  ): ContentI18nPhraseDto {
    val key = req.phraseKey?.trim().orEmpty()
    require(PHRASE_KEY_PATTERN.matches(key)) { "CONTENTI18N_PHRASE_KEY_INVALID" }
    val category = normalizeCategory(req.category, required = true)!!
    val sourceText = req.sourceText?.trim().orEmpty()
    require(sourceText.isNotEmpty()) { "CONTENTI18N_SOURCE_TEXT_REQUIRED" }
    val status = normalizeStatus(req.status, PHRASE_STATUSES) ?: "ACTIVE"
    require(phraseRepository.findByHospitalIdAndPhraseKey(hospitalId, key) == null) { "CONTENTI18N_PHRASE_DUPLICATE" }
    val saved =
      phraseRepository.save(
        ContentI18nPhrase(
          hospitalId = hospitalId,
          phraseKey = key,
          category = category,
          sourceText = sourceText,
          status = status,
        ),
      )
    return ContentI18nPhraseDto.from(saved)
  }

  @Transactional
  fun updatePhraseStatus(
    id: UUID,
    hospitalId: UUID,
    req: ContentI18nPhraseStatusRequest,
  ): ContentI18nPhraseDto {
    val status = normalizeStatus(req.status, PHRASE_STATUSES) ?: throw IllegalArgumentException("CONTENTI18N_PHRASE_STATUS_INVALID")
    val phrase =
      phraseRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONTENTI18N_PHRASE_NOT_FOUND")
    phrase.status = status
    return ContentI18nPhraseDto.from(phraseRepository.save(phrase))
  }

  // --- Translations --------------------------------------------------------
  @Transactional(readOnly = true)
  fun translations(
    hospitalId: UUID,
    localeCode: String?,
    status: String?,
    phraseId: UUID?,
  ): List<ContentI18nTranslationDto> {
    val locale = normalizeLocale(localeCode, required = false)
    val st = normalizeStatus(status, TRANSLATION_STATUSES)
    return translationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { locale == null || it.localeCode == locale }
      .filter { st == null || it.status == st }
      .filter { phraseId == null || it.phraseId == phraseId }
      .map { ContentI18nTranslationDto.from(it) }
  }

  @Transactional
  fun createTranslation(
    hospitalId: UUID,
    req: ContentI18nTranslationRequest,
  ): ContentI18nTranslationDto {
    req.phraseId?.let { require(phraseRepository.findByIdAndHospitalId(it, hospitalId) != null) { "CONTENTI18N_PHRASE_NOT_FOUND" } }
    val locale = normalizeLocale(req.localeCode, required = true)!!
    val translatedText = req.translatedText?.trim().orEmpty()
    require(translatedText.isNotEmpty()) { "CONTENTI18N_TRANSLATED_TEXT_REQUIRED" }
    val status = normalizeStatus(req.status, TRANSLATION_STATUSES) ?: "PUBLISHED"
    if (req.phraseId != null) {
      require(
        translationRepository.findByHospitalIdAndPhraseIdAndLocaleCode(hospitalId, req.phraseId, locale) == null,
      ) { "CONTENTI18N_TRANSLATION_DUPLICATE" }
    }
    val saved =
      translationRepository.save(
        ContentI18nTranslation(
          hospitalId = hospitalId,
          phraseId = req.phraseId,
          localeCode = locale,
          translatedText = translatedText,
          status = status,
          translatedBy = req.translatedBy,
        ),
      )
    if (status == "PUBLISHED") publishTranslationPublished(saved)
    return ContentI18nTranslationDto.from(saved)
  }

  @Transactional
  fun updateTranslationStatus(
    id: UUID,
    hospitalId: UUID,
    req: ContentI18nTranslationStatusRequest,
  ): ContentI18nTranslationDto {
    val status = normalizeStatus(req.status, TRANSLATION_STATUSES) ?: throw IllegalArgumentException("CONTENTI18N_TRANSLATION_STATUS_INVALID")
    val translation =
      translationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONTENTI18N_TRANSLATION_NOT_FOUND")
    val wasPublished = translation.status == "PUBLISHED"
    translation.status = status
    req.translatedBy?.let { translation.translatedBy = it }
    val saved = translationRepository.save(translation)
    if (status == "PUBLISHED" && !wasPublished) publishTranslationPublished(saved)
    return ContentI18nTranslationDto.from(saved)
  }

  private fun publishTranslationPublished(translation: ContentI18nTranslation) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "contenti18n.translation_published",
        occurredAt = Instant.now(),
        source = "contenti18n",
        entityType = "content_translation",
        entityId = translation.id,
        hospitalId = translation.hospitalId,
        payload =
          mapOf(
            "translationId" to translation.id,
            "phraseId" to translation.phraseId,
            "localeCode" to translation.localeCode,
            "status" to translation.status,
            "location" to "CONTENT_I18N",
          ),
      ),
    )
  }

  // --- Locale packs --------------------------------------------------------
  @Transactional(readOnly = true)
  fun localePacks(
    hospitalId: UUID,
    localeCode: String?,
    category: String?,
    status: String?,
  ): List<ContentI18nLocalePackDto> {
    val locale = normalizeLocale(localeCode, required = false)
    val cat = normalizeCategory(category, required = false)
    val st = normalizeStatus(status, LOCALE_PACK_STATUSES)
    return localePackRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { locale == null || it.localeCode == locale }
      .filter { cat == null || it.category == cat }
      .filter { st == null || it.status == st }
      .map { ContentI18nLocalePackDto.from(it) }
  }

  @Transactional
  fun createLocalePack(
    hospitalId: UUID,
    req: ContentI18nLocalePackRequest,
  ): ContentI18nLocalePackDto {
    val locale = normalizeLocale(req.localeCode, required = true)!!
    val category = normalizeCategory(req.category, required = true)!!
    val coverage = req.coveragePct ?: BigDecimal.ZERO
    require(coverage >= BigDecimal.ZERO && coverage <= BigDecimal("100")) { "CONTENTI18N_COVERAGE_INVALID" }
    val status = normalizeStatus(req.status, LOCALE_PACK_STATUSES) ?: "DRAFT"
    require(
      localePackRepository.findByHospitalIdAndLocaleCodeAndCategory(hospitalId, locale, category) == null,
    ) { "CONTENTI18N_LOCALE_PACK_DUPLICATE" }
    val saved =
      localePackRepository.save(
        ContentI18nLocalePack(
          hospitalId = hospitalId,
          localeCode = locale,
          category = category,
          coveragePct = coverage,
          status = status,
        ),
      )
    return ContentI18nLocalePackDto.from(saved)
  }

  @Transactional
  fun updateLocalePackStatus(
    id: UUID,
    hospitalId: UUID,
    req: ContentI18nLocalePackStatusRequest,
  ): ContentI18nLocalePackDto {
    val status = normalizeStatus(req.status, LOCALE_PACK_STATUSES) ?: throw IllegalArgumentException("CONTENTI18N_LOCALE_PACK_STATUS_INVALID")
    val pack =
      localePackRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONTENTI18N_LOCALE_PACK_NOT_FOUND")
    req.coveragePct?.let {
      require(it >= BigDecimal.ZERO && it <= BigDecimal("100")) { "CONTENTI18N_COVERAGE_INVALID" }
      pack.coveragePct = it
    }
    pack.status = status
    return ContentI18nLocalePackDto.from(localePackRepository.save(pack))
  }

  // --- Reviews -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun reviews(
    hospitalId: UUID,
    localeCode: String?,
    status: String?,
    phraseId: UUID?,
  ): List<ContentI18nReviewDto> {
    val locale = normalizeLocale(localeCode, required = false)
    val st = normalizeStatus(status, REVIEW_STATUSES)
    return reviewRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { locale == null || it.localeCode == locale }
      .filter { st == null || it.status == st }
      .filter { phraseId == null || it.phraseId == phraseId }
      .map { ContentI18nReviewDto.from(it) }
  }

  @Transactional
  fun createReview(
    hospitalId: UUID,
    req: ContentI18nReviewRequest,
  ): ContentI18nReviewDto {
    req.phraseId?.let { require(phraseRepository.findByIdAndHospitalId(it, hospitalId) != null) { "CONTENTI18N_PHRASE_NOT_FOUND" } }
    val locale = normalizeLocale(req.localeCode, required = true)!!
    val status = normalizeStatus(req.status, REVIEW_STATUSES) ?: "PENDING"
    val saved =
      reviewRepository.save(
        ContentI18nReview(
          hospitalId = hospitalId,
          phraseId = req.phraseId,
          localeCode = locale,
          reviewerName =
            req.reviewerName
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          status = status,
          reviewedAt = if (status == "PENDING") null else Instant.now(),
        ),
      )
    return ContentI18nReviewDto.from(saved)
  }

  @Transactional
  fun updateReviewStatus(
    id: UUID,
    hospitalId: UUID,
    req: ContentI18nReviewStatusRequest,
  ): ContentI18nReviewDto {
    val status = normalizeStatus(req.status, REVIEW_STATUSES) ?: throw IllegalArgumentException("CONTENTI18N_REVIEW_STATUS_INVALID")
    val review =
      reviewRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONTENTI18N_REVIEW_NOT_FOUND")
    review.status = status
    req.reviewerName?.let { review.reviewerName = it.trim().take(160).ifEmpty { null } }
    review.reviewedAt = if (status == "PENDING") null else Instant.now()
    return ContentI18nReviewDto.from(reviewRepository.save(review))
  }

  // --- Glossary ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun glossary(
    hospitalId: UUID,
    localeCode: String?,
    status: String?,
  ): List<ContentI18nGlossaryDto> {
    val locale = normalizeLocale(localeCode, required = false)
    val st = normalizeStatus(status, GLOSSARY_STATUSES)
    return glossaryRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { locale == null || it.localeCode == locale }
      .filter { st == null || it.status == st }
      .map { ContentI18nGlossaryDto.from(it) }
  }

  @Transactional
  fun createGlossary(
    hospitalId: UUID,
    req: ContentI18nGlossaryRequest,
  ): ContentI18nGlossaryDto {
    val term = req.term?.trim().orEmpty()
    require(term.isNotEmpty() && term.length <= 160) { "CONTENTI18N_TERM_INVALID" }
    val locale = normalizeLocale(req.localeCode, required = false) ?: "en"
    val status = normalizeStatus(req.status, GLOSSARY_STATUSES) ?: "ACTIVE"
    val saved =
      glossaryRepository.save(
        ContentI18nGlossary(
          hospitalId = hospitalId,
          term = term,
          definition = req.definition?.trim()?.ifEmpty { null },
          localeCode = locale,
          status = status,
        ),
      )
    return ContentI18nGlossaryDto.from(saved)
  }

  @Transactional
  fun updateGlossaryStatus(
    id: UUID,
    hospitalId: UUID,
    req: ContentI18nGlossaryStatusRequest,
  ): ContentI18nGlossaryDto {
    val status = normalizeStatus(req.status, GLOSSARY_STATUSES) ?: throw IllegalArgumentException("CONTENTI18N_GLOSSARY_STATUS_INVALID")
    val entry =
      glossaryRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONTENTI18N_GLOSSARY_NOT_FOUND")
    entry.status = status
    return ContentI18nGlossaryDto.from(glossaryRepository.save(entry))
  }

  // --- Exports -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun exports(
    hospitalId: UUID,
    localeCode: String?,
    status: String?,
  ): List<ContentI18nExportDto> {
    val locale = normalizeLocale(localeCode, required = false)
    val st = normalizeStatus(status, EXPORT_STATUSES)
    return exportRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { locale == null || it.localeCode == locale }
      .filter { st == null || it.status == st }
      .map { ContentI18nExportDto.from(it) }
  }

  @Transactional
  fun createExport(
    hospitalId: UUID,
    req: ContentI18nExportRequest,
  ): ContentI18nExportDto {
    val locale = normalizeLocale(req.localeCode, required = true)!!
    val format =
      req.format
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "JSON"
    require(format.length <= 20) { "CONTENTI18N_EXPORT_FORMAT_INVALID" }
    val status = normalizeStatus(req.status, EXPORT_STATUSES) ?: "QUEUED"
    val saved =
      exportRepository.save(
        ContentI18nExport(
          hospitalId = hospitalId,
          localeCode = locale,
          format = format,
          status = status,
          exportedAt = if (status == "COMPLETED") Instant.now() else null,
        ),
      )
    if (status == "COMPLETED") publishExportCompleted(saved)
    return ContentI18nExportDto.from(saved)
  }

  @Transactional
  fun updateExportStatus(
    id: UUID,
    hospitalId: UUID,
    req: ContentI18nExportStatusRequest,
  ): ContentI18nExportDto {
    val status = normalizeStatus(req.status, EXPORT_STATUSES) ?: throw IllegalArgumentException("CONTENTI18N_EXPORT_STATUS_INVALID")
    val export =
      exportRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONTENTI18N_EXPORT_NOT_FOUND")
    val wasCompleted = export.status == "COMPLETED"
    req.fileRef?.let { export.fileRef = it.trim().take(240).ifEmpty { null } }
    export.status = status
    when (status) {
      "COMPLETED" -> export.exportedAt = req.exportedAt ?: export.exportedAt ?: Instant.now()
      else -> req.exportedAt?.let { export.exportedAt = it }
    }
    val saved = exportRepository.save(export)
    if (status == "COMPLETED" && !wasCompleted) publishExportCompleted(saved)
    return ContentI18nExportDto.from(saved)
  }

  private fun publishExportCompleted(export: ContentI18nExport) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "contenti18n.export_completed",
        occurredAt = Instant.now(),
        source = "contenti18n",
        entityType = "content_export",
        entityId = export.id,
        hospitalId = export.hospitalId,
        payload =
          mapOf(
            "exportId" to export.id,
            "localeCode" to export.localeCode,
            "format" to export.format,
            "fileRef" to export.fileRef,
            "status" to export.status,
            "location" to "CONTENT_I18N",
          ),
      ),
    )
  }

  // --- Bundle --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun bundle(
    hospitalId: UUID,
    localeCode: String,
  ): List<ContentI18nBundleEntryDto> {
    val locale = normalizeLocale(localeCode, required = true)!!
    val published =
      translationRepository
        .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
        .filter { it.localeCode == locale && it.status == "PUBLISHED" && it.phraseId != null }
        .associateBy { it.phraseId }
    return phraseRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { it.status == "ACTIVE" }
      .sortedBy { it.phraseKey }
      .map { phrase ->
        val translation = published[phrase.id]
        ContentI18nBundleEntryDto(
          phraseKey = phrase.phraseKey,
          category = phrase.category,
          localeCode = locale,
          sourceText = phrase.sourceText,
          translatedText = translation?.translatedText ?: phrase.sourceText,
          translated = translation != null,
        )
      }
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val phrases = phraseRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val translations = translationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val packs = localePackRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val reviews = reviewRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val glossary = glossaryRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val exports = exportRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "totalPhrases" to phrases.size,
      "activePhrases" to phrases.count { it.status == "ACTIVE" },
      "totalTranslations" to translations.size,
      "publishedTranslations" to translations.count { it.status == "PUBLISHED" },
      "totalLocalePacks" to packs.size,
      "activeLocalePacks" to packs.count { it.status == "ACTIVE" },
      "pendingReviews" to reviews.count { it.status == "PENDING" },
      "approvedReviews" to reviews.count { it.status == "APPROVED" },
      "activeGlossaryTerms" to glossary.count { it.status == "ACTIVE" },
      "totalExports" to exports.size,
      "completedExports" to exports.count { it.status == "COMPLETED" },
      "localesCovered" to translations.map { it.localeCode }.distinct().size,
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalizeCategory(
    raw: String?,
    required: Boolean,
  ): String? {
    val category = raw?.trim()?.uppercase()?.ifEmpty { null }
    if (category == null) {
      if (required) throw IllegalArgumentException("CONTENTI18N_CATEGORY_REQUIRED")
      return null
    }
    require(category in CATEGORIES) { "CONTENTI18N_CATEGORY_INVALID" }
    return category
  }

  private fun normalizeLocale(
    raw: String?,
    required: Boolean,
  ): String? {
    val locale = raw?.trim()?.lowercase()?.ifEmpty { null }
    if (locale == null) {
      if (required) throw IllegalArgumentException("CONTENTI18N_LOCALE_REQUIRED")
      return null
    }
    require(LOCALE_PATTERN.matches(locale)) { "CONTENTI18N_LOCALE_INVALID" }
    return locale
  }

  private fun normalizeStatus(
    raw: String?,
    allowed: Set<String>,
  ): String? {
    val status = raw?.trim()?.uppercase()?.ifEmpty { null } ?: return null
    require(status in allowed) { "CONTENTI18N_STATUS_INVALID" }
    return status
  }
}
