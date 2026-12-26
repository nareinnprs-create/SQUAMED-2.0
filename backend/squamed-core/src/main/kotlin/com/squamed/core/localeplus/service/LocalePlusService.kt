package com.squamed.core.localeplus.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.localeplus.api.LocalePlusA11yFixDto
import com.squamed.core.localeplus.api.LocalePlusA11yFixRequest
import com.squamed.core.localeplus.api.LocalePlusA11yFixStatusRequest
import com.squamed.core.localeplus.api.LocalePlusA11yRuleDto
import com.squamed.core.localeplus.api.LocalePlusA11yRuleRequest
import com.squamed.core.localeplus.api.LocalePlusBundleDto
import com.squamed.core.localeplus.api.LocalePlusBundleRequest
import com.squamed.core.localeplus.api.LocalePlusLanguagePrefDto
import com.squamed.core.localeplus.api.LocalePlusLanguagePrefRequest
import com.squamed.core.localeplus.api.LocalePlusLocaleDto
import com.squamed.core.localeplus.api.LocalePlusLocaleRequest
import com.squamed.core.localeplus.api.LocalePlusLowLiteracyDto
import com.squamed.core.localeplus.api.LocalePlusLowLiteracyRequest
import com.squamed.core.localeplus.api.LocalePlusStatusRequest
import com.squamed.core.localeplus.domain.LocalePlusA11yFix
import com.squamed.core.localeplus.domain.LocalePlusA11yRule
import com.squamed.core.localeplus.domain.LocalePlusLanguagePreference
import com.squamed.core.localeplus.domain.LocalePlusLocaleRegistry
import com.squamed.core.localeplus.domain.LocalePlusLowLiteracyAsset
import com.squamed.core.localeplus.domain.LocalePlusTranslationBundle
import com.squamed.core.localeplus.repository.LocalePlusA11yFixRepository
import com.squamed.core.localeplus.repository.LocalePlusA11yRuleRepository
import com.squamed.core.localeplus.repository.LocalePlusLanguagePreferenceRepository
import com.squamed.core.localeplus.repository.LocalePlusLocaleRegistryRepository
import com.squamed.core.localeplus.repository.LocalePlusLowLiteracyAssetRepository
import com.squamed.core.localeplus.repository.LocalePlusTranslationBundleRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class LocalePlusService(
  private val localeRegistryRepository: LocalePlusLocaleRegistryRepository,
  private val translationBundleRepository: LocalePlusTranslationBundleRepository,
  private val a11yRuleRepository: LocalePlusA11yRuleRepository,
  private val a11yFixRepository: LocalePlusA11yFixRepository,
  private val lowLiteracyAssetRepository: LocalePlusLowLiteracyAssetRepository,
  private val languagePreferenceRepository: LocalePlusLanguagePreferenceRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val LOCALE_STATUSES = setOf("DRAFT", "ACTIVE")
    val BUNDLE_STATUSES = setOf("DRAFT", "PUBLISHED")
    val RULE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val FIX_STATUSES = setOf("PENDING", "FIXED", "VERIFIED")
    val LOW_LITERACY_STATUSES = setOf("DRAFT", "PUBLISHED")
    val LANGUAGE_PREF_STATUSES = setOf("ACTIVE", "INACTIVE")
    private val LOCALE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")
  }

  // --- Locales -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun locales(
    hospitalId: UUID,
    status: String?,
    localeCode: String?,
  ): List<LocalePlusLocaleDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in LOCALE_STATUSES) { "LOCALEPLUS_LOCALE_STATUS_INVALID" }
    val code = localeCode?.trim()?.lowercase()?.ifEmpty { null }
    return localeRegistryRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { code == null || it.localeCode == code }
      .map { LocalePlusLocaleDto.from(it) }
  }

  @Transactional
  fun createLocale(
    hospitalId: UUID,
    req: LocalePlusLocaleRequest,
  ): LocalePlusLocaleDto {
    val code = normalizeLocale(req.localeCode)
    require(localeRegistryRepository.findByHospitalIdAndLocaleCode(hospitalId, code) == null) {
      "LOCALEPLUS_LOCALE_DUPLICATE"
    }
    val languageName = req.languageName?.trim().orEmpty()
    require(languageName.isNotEmpty() && languageName.length <= 100) { "LOCALEPLUS_LOCALE_LANGUAGE_NAME_INVALID" }
    val nativeName = req.nativeName?.trim().orEmpty()
    require(nativeName.isNotEmpty() && nativeName.length <= 100) { "LOCALEPLUS_LOCALE_NATIVE_NAME_INVALID" }
    val coverage = req.coveragePct ?: BigDecimal.ZERO
    require(coverage >= BigDecimal.ZERO && coverage <= BigDecimal("100")) { "LOCALEPLUS_LOCALE_COVERAGE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "DRAFT"
    require(status in LOCALE_STATUSES) { "LOCALEPLUS_LOCALE_STATUS_INVALID" }
    val saved =
      localeRegistryRepository.save(
        LocalePlusLocaleRegistry(
          hospitalId = hospitalId,
          localeCode = code,
          languageName = languageName,
          nativeName = nativeName,
          rtl = req.rtl ?: false,
          coveragePct = coverage,
          status = status,
        ),
      )
    if (status == "ACTIVE") publishLocaleActivated(saved)
    return LocalePlusLocaleDto.from(saved)
  }

  @Transactional
  fun updateLocaleStatus(
    id: UUID,
    hospitalId: UUID,
    req: LocalePlusStatusRequest,
  ): LocalePlusLocaleDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in LOCALE_STATUSES) { "LOCALEPLUS_LOCALE_STATUS_INVALID" }
    val locale =
      localeRegistryRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("LOCALEPLUS_LOCALE_NOT_FOUND")
    val wasActive = locale.status == "ACTIVE"
    locale.status = status
    val saved = localeRegistryRepository.save(locale)
    if (status == "ACTIVE" && !wasActive) publishLocaleActivated(saved)
    return LocalePlusLocaleDto.from(saved)
  }

  private fun publishLocaleActivated(locale: LocalePlusLocaleRegistry) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "localeplus.locale_activated",
        occurredAt = Instant.now(),
        source = "localeplus",
        entityType = "locale_registry",
        entityId = locale.id,
        hospitalId = locale.hospitalId,
        payload =
          mapOf(
            "localeId" to locale.id,
            "localeCode" to locale.localeCode,
            "languageName" to locale.languageName,
            "rtl" to locale.rtl,
            "coveragePct" to locale.coveragePct,
            "status" to locale.status,
            "location" to "LOCALES_PLUS",
          ),
      ),
    )
  }

  // --- Translation bundles -------------------------------------------------
  @Transactional(readOnly = true)
  fun bundles(
    hospitalId: UUID,
    status: String?,
    localeCode: String?,
    namespace: String?,
  ): List<LocalePlusBundleDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in BUNDLE_STATUSES) { "LOCALEPLUS_BUNDLE_STATUS_INVALID" }
    val code = localeCode?.trim()?.lowercase()?.ifEmpty { null }
    val ns = namespace?.trim()?.ifEmpty { null }
    return translationBundleRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { code == null || it.localeCode == code }
      .filter { ns == null || it.namespace == ns }
      .map { LocalePlusBundleDto.from(it) }
  }

  @Transactional
  fun createBundle(
    hospitalId: UUID,
    req: LocalePlusBundleRequest,
  ): LocalePlusBundleDto {
    val code = normalizeLocale(req.localeCode)
    val namespace = req.namespace?.trim().orEmpty()
    require(namespace.isNotEmpty() && namespace.length <= 120) { "LOCALEPLUS_BUNDLE_NAMESPACE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "DRAFT"
    require(status in BUNDLE_STATUSES) { "LOCALEPLUS_BUNDLE_STATUS_INVALID" }
    val saved =
      translationBundleRepository.save(
        LocalePlusTranslationBundle(
          hospitalId = hospitalId,
          localeCode = code,
          namespace = namespace,
          bundleJson = req.bundleJson?.trim()?.ifEmpty { null },
          status = status,
        ),
      )
    if (status == "PUBLISHED") publishBundlePublished(saved)
    return LocalePlusBundleDto.from(saved)
  }

  @Transactional
  fun updateBundleStatus(
    id: UUID,
    hospitalId: UUID,
    req: LocalePlusStatusRequest,
  ): LocalePlusBundleDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in BUNDLE_STATUSES) { "LOCALEPLUS_BUNDLE_STATUS_INVALID" }
    val bundle =
      translationBundleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("LOCALEPLUS_BUNDLE_NOT_FOUND")
    val wasPublished = bundle.status == "PUBLISHED"
    bundle.status = status
    val saved = translationBundleRepository.save(bundle)
    if (status == "PUBLISHED" && !wasPublished) publishBundlePublished(saved)
    return LocalePlusBundleDto.from(saved)
  }

  private fun publishBundlePublished(bundle: LocalePlusTranslationBundle) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "localeplus.bundle_published",
        occurredAt = Instant.now(),
        source = "localeplus",
        entityType = "translation_bundle",
        entityId = bundle.id,
        hospitalId = bundle.hospitalId,
        payload =
          mapOf(
            "bundleId" to bundle.id,
            "localeCode" to bundle.localeCode,
            "namespace" to bundle.namespace,
            "status" to bundle.status,
            "location" to "LOCALES_PLUS",
          ),
      ),
    )
  }

  // --- Accessibility rules ------------------------------------------------
  @Transactional(readOnly = true)
  fun a11yRules(
    hospitalId: UUID,
    status: String?,
    standard: String?,
  ): List<LocalePlusA11yRuleDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RULE_STATUSES) { "LOCALEPLUS_RULE_STATUS_INVALID" }
    val std = standard?.trim()?.uppercase()?.ifEmpty { null }
    return a11yRuleRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { std == null || it.standard == std }
      .map { LocalePlusA11yRuleDto.from(it) }
  }

  @Transactional
  fun createA11yRule(
    hospitalId: UUID,
    req: LocalePlusA11yRuleRequest,
  ): LocalePlusA11yRuleDto {
    val ruleCode = req.ruleCode?.trim().orEmpty()
    require(ruleCode.isNotEmpty() && ruleCode.length <= 60) { "LOCALEPLUS_RULE_CODE_INVALID" }
    val standard =
      req.standard
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "WCAG_2_2"
    require(standard.length <= 30) { "LOCALEPLUS_RULE_STANDARD_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in RULE_STATUSES) { "LOCALEPLUS_RULE_STATUS_INVALID" }
    val saved =
      a11yRuleRepository.save(
        LocalePlusA11yRule(
          hospitalId = hospitalId,
          ruleCode = ruleCode,
          standard = standard,
          description = req.description?.trim()?.ifEmpty { null },
          status = status,
        ),
      )
    return LocalePlusA11yRuleDto.from(saved)
  }

  @Transactional
  fun updateA11yRuleStatus(
    id: UUID,
    hospitalId: UUID,
    req: LocalePlusStatusRequest,
  ): LocalePlusA11yRuleDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RULE_STATUSES) { "LOCALEPLUS_RULE_STATUS_INVALID" }
    val rule =
      a11yRuleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("LOCALEPLUS_RULE_NOT_FOUND")
    rule.status = status
    return LocalePlusA11yRuleDto.from(a11yRuleRepository.save(rule))
  }

  // --- Accessibility fixes ------------------------------------------------
  @Transactional(readOnly = true)
  fun a11yFixes(
    hospitalId: UUID,
    status: String?,
    pageRef: String?,
  ): List<LocalePlusA11yFixDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in FIX_STATUSES) { "LOCALEPLUS_FIX_STATUS_INVALID" }
    val page = pageRef?.trim()?.ifEmpty { null }
    return a11yFixRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { page == null || it.pageRef == page }
      .map { LocalePlusA11yFixDto.from(it) }
  }

  @Transactional
  fun createA11yFix(
    hospitalId: UUID,
    req: LocalePlusA11yFixRequest,
  ): LocalePlusA11yFixDto {
    val pageRef = req.pageRef?.trim().orEmpty()
    require(pageRef.isNotEmpty() && pageRef.length <= 200) { "LOCALEPLUS_FIX_PAGE_REF_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PENDING"
    require(status in FIX_STATUSES) { "LOCALEPLUS_FIX_STATUS_INVALID" }
    val now = Instant.now()
    val done = status == "FIXED" || status == "VERIFIED"
    val saved =
      a11yFixRepository.save(
        LocalePlusA11yFix(
          hospitalId = hospitalId,
          pageRef = pageRef,
          issue = req.issue?.trim()?.ifEmpty { null },
          fixSummary = req.fixSummary?.trim()?.ifEmpty { null },
          status = status,
          fixedAt = if (done) now else null,
        ),
      )
    return LocalePlusA11yFixDto.from(saved)
  }

  @Transactional
  fun updateA11yFixStatus(
    id: UUID,
    hospitalId: UUID,
    req: LocalePlusA11yFixStatusRequest,
  ): LocalePlusA11yFixDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in FIX_STATUSES) { "LOCALEPLUS_FIX_STATUS_INVALID" }
    val fix =
      a11yFixRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("LOCALEPLUS_FIX_NOT_FOUND")
    fix.status = status
    req.fixSummary?.let { fix.fixSummary = it.trim().ifEmpty { null } }
    when (status) {
      "PENDING" -> {
        fix.fixedAt = null
        fix.fixedBy = null
      }

      "FIXED", "VERIFIED" -> {
        if (fix.fixedAt == null) fix.fixedAt = Instant.now()
        req.fixedBy?.let { fix.fixedBy = it }
      }
    }
    return LocalePlusA11yFixDto.from(a11yFixRepository.save(fix))
  }

  // --- Low-literacy assets ------------------------------------------------
  @Transactional(readOnly = true)
  fun lowLiteracyAssets(
    hospitalId: UUID,
    status: String?,
    localeCode: String?,
    topic: String?,
  ): List<LocalePlusLowLiteracyDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in LOW_LITERACY_STATUSES) { "LOCALEPLUS_LOW_LITERACY_STATUS_INVALID" }
    val code = localeCode?.trim()?.lowercase()?.ifEmpty { null }
    val tp = topic?.trim()?.lowercase()?.ifEmpty { null }
    return lowLiteracyAssetRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { code == null || it.localeCode == code }
      .filter { tp == null || it.topic.lowercase().contains(tp) }
      .map { LocalePlusLowLiteracyDto.from(it) }
  }

  @Transactional
  fun createLowLiteracyAsset(
    hospitalId: UUID,
    req: LocalePlusLowLiteracyRequest,
  ): LocalePlusLowLiteracyDto {
    val topic = req.topic?.trim().orEmpty()
    require(topic.isNotEmpty() && topic.length <= 160) { "LOCALEPLUS_LOW_LITERACY_TOPIC_INVALID" }
    val code = normalizeLocale(req.localeCode)
    val audioRef =
      req.audioRef
        ?.trim()
        ?.take(240)
        ?.ifEmpty { null }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "DRAFT"
    require(status in LOW_LITERACY_STATUSES) { "LOCALEPLUS_LOW_LITERACY_STATUS_INVALID" }
    val saved =
      lowLiteracyAssetRepository.save(
        LocalePlusLowLiteracyAsset(
          hospitalId = hospitalId,
          topic = topic,
          localeCode = code,
          iconMode = req.iconMode ?: true,
          audioRef = audioRef,
          status = status,
        ),
      )
    return LocalePlusLowLiteracyDto.from(saved)
  }

  @Transactional
  fun updateLowLiteracyStatus(
    id: UUID,
    hospitalId: UUID,
    req: LocalePlusStatusRequest,
  ): LocalePlusLowLiteracyDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in LOW_LITERACY_STATUSES) { "LOCALEPLUS_LOW_LITERACY_STATUS_INVALID" }
    val asset =
      lowLiteracyAssetRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("LOCALEPLUS_LOW_LITERACY_NOT_FOUND")
    asset.status = status
    return LocalePlusLowLiteracyDto.from(lowLiteracyAssetRepository.save(asset))
  }

  // --- Language preferences -----------------------------------------------
  @Transactional(readOnly = true)
  fun languagePrefs(
    hospitalId: UUID,
    status: String?,
    userId: UUID?,
    localeCode: String?,
  ): List<LocalePlusLanguagePrefDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in LANGUAGE_PREF_STATUSES) { "LOCALEPLUS_LANGUAGE_PREF_STATUS_INVALID" }
    val code = localeCode?.trim()?.lowercase()?.ifEmpty { null }
    return languagePreferenceRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { userId == null || it.userId == userId }
      .filter { code == null || it.localeCode == code }
      .map { LocalePlusLanguagePrefDto.from(it) }
  }

  @Transactional
  fun createLanguagePref(
    hospitalId: UUID,
    req: LocalePlusLanguagePrefRequest,
  ): LocalePlusLanguagePrefDto {
    val code = normalizeLocale(req.localeCode)
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in LANGUAGE_PREF_STATUSES) { "LOCALEPLUS_LANGUAGE_PREF_STATUS_INVALID" }
    val saved =
      languagePreferenceRepository.save(
        LocalePlusLanguagePreference(
          hospitalId = hospitalId,
          userId = req.userId,
          localeCode = code,
          status = status,
        ),
      )
    return LocalePlusLanguagePrefDto.from(saved)
  }

  @Transactional
  fun updateLanguagePrefStatus(
    id: UUID,
    hospitalId: UUID,
    req: LocalePlusStatusRequest,
  ): LocalePlusLanguagePrefDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in LANGUAGE_PREF_STATUSES) { "LOCALEPLUS_LANGUAGE_PREF_STATUS_INVALID" }
    val pref =
      languagePreferenceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("LOCALEPLUS_LANGUAGE_PREF_NOT_FOUND")
    pref.status = status
    return LocalePlusLanguagePrefDto.from(languagePreferenceRepository.save(pref))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val locales = localeRegistryRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val bundles = translationBundleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val rules = a11yRuleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val fixes = a11yFixRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val assets = lowLiteracyAssetRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val prefs = languagePreferenceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "totalLocales" to locales.size,
      "activeLocales" to locales.count { it.status == "ACTIVE" },
      "draftLocales" to locales.count { it.status == "DRAFT" },
      "publishedBundles" to bundles.count { it.status == "PUBLISHED" },
      "activeRules" to rules.count { it.status == "ACTIVE" },
      "pendingFixes" to fixes.count { it.status == "PENDING" },
      "publishedLowLiteracy" to assets.count { it.status == "PUBLISHED" },
      "activeLanguagePrefs" to prefs.count { it.status == "ACTIVE" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalizeLocale(raw: String?): String {
    val code = raw?.trim()?.lowercase().orEmpty()
    require(LOCALE_PATTERN.matches(code)) { "LOCALEPLUS_LOCALE_CODE_INVALID" }
    return code
  }
}
