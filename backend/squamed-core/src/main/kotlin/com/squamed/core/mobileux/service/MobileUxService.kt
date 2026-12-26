package com.squamed.core.mobileux.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.mobileux.api.MobileUxAccessibilityAuditDto
import com.squamed.core.mobileux.api.MobileUxAccessibilityAuditRequest
import com.squamed.core.mobileux.api.MobileUxConflictDto
import com.squamed.core.mobileux.api.MobileUxConflictRequest
import com.squamed.core.mobileux.api.MobileUxDeepLinkDto
import com.squamed.core.mobileux.api.MobileUxDeepLinkRequest
import com.squamed.core.mobileux.api.MobileUxLocalePackDto
import com.squamed.core.mobileux.api.MobileUxLocalePackRequest
import com.squamed.core.mobileux.api.MobileUxLowLiteracyDto
import com.squamed.core.mobileux.api.MobileUxLowLiteracyRequest
import com.squamed.core.mobileux.api.MobileUxMobileSessionDto
import com.squamed.core.mobileux.api.MobileUxMobileSessionRequest
import com.squamed.core.mobileux.api.MobileUxPushTokenDto
import com.squamed.core.mobileux.api.MobileUxPushTokenRequest
import com.squamed.core.mobileux.api.MobileUxPwaConfigDto
import com.squamed.core.mobileux.api.MobileUxPwaConfigRequest
import com.squamed.core.mobileux.api.MobileUxStatusRequest
import com.squamed.core.mobileux.api.MobileUxSyncBatchDto
import com.squamed.core.mobileux.api.MobileUxSyncBatchRequest
import com.squamed.core.mobileux.api.MobileUxTranslationDto
import com.squamed.core.mobileux.api.MobileUxTranslationRequest
import com.squamed.core.mobileux.domain.MobileUxAccessibilityAudit
import com.squamed.core.mobileux.domain.MobileUxDeepLink
import com.squamed.core.mobileux.domain.MobileUxLocalePack
import com.squamed.core.mobileux.domain.MobileUxLowLiteracyContent
import com.squamed.core.mobileux.domain.MobileUxMobileSession
import com.squamed.core.mobileux.domain.MobileUxOfflineConflict
import com.squamed.core.mobileux.domain.MobileUxOfflineSyncBatch
import com.squamed.core.mobileux.domain.MobileUxPushToken
import com.squamed.core.mobileux.domain.MobileUxPwaConfig
import com.squamed.core.mobileux.domain.MobileUxTranslationEntry
import com.squamed.core.mobileux.repository.MobileUxAccessibilityAuditRepository
import com.squamed.core.mobileux.repository.MobileUxDeepLinkRepository
import com.squamed.core.mobileux.repository.MobileUxLocalePackRepository
import com.squamed.core.mobileux.repository.MobileUxLowLiteracyContentRepository
import com.squamed.core.mobileux.repository.MobileUxMobileSessionRepository
import com.squamed.core.mobileux.repository.MobileUxOfflineConflictRepository
import com.squamed.core.mobileux.repository.MobileUxOfflineSyncBatchRepository
import com.squamed.core.mobileux.repository.MobileUxPushTokenRepository
import com.squamed.core.mobileux.repository.MobileUxPwaConfigRepository
import com.squamed.core.mobileux.repository.MobileUxTranslationEntryRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class MobileUxService(
  private val pwaConfigRepository: MobileUxPwaConfigRepository,
  private val pushTokenRepository: MobileUxPushTokenRepository,
  private val mobileSessionRepository: MobileUxMobileSessionRepository,
  private val syncBatchRepository: MobileUxOfflineSyncBatchRepository,
  private val conflictRepository: MobileUxOfflineConflictRepository,
  private val localePackRepository: MobileUxLocalePackRepository,
  private val translationRepository: MobileUxTranslationEntryRepository,
  private val accessibilityAuditRepository: MobileUxAccessibilityAuditRepository,
  private val lowLiteracyRepository: MobileUxLowLiteracyContentRepository,
  private val deepLinkRepository: MobileUxDeepLinkRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val PWA_STATUSES = setOf("ACTIVE", "INACTIVE")
    val PUSH_STATUSES = setOf("ACTIVE", "REVOKED")
    val SESSION_STATUSES = setOf("ACTIVE", "ENDED")
    val SYNC_STATUSES = setOf("QUEUED", "COMPLETED", "FAILED")
    val CONFLICT_STATUSES = setOf("OPEN", "RESOLVED")
    val LOCALE_STATUSES = setOf("DRAFT", "ACTIVE")
    val TRANSLATION_STATUSES = setOf("ACTIVE", "INACTIVE")
    val AUDIT_STATUSES = setOf("PENDING", "PASS", "FAIL")
    val LOW_LITERACY_STATUSES = setOf("DRAFT", "PUBLISHED")
    val DEEP_LINK_STATUSES = setOf("ACTIVE", "INACTIVE")
    val PUSH_PLATFORMS = setOf("ANDROID", "IOS", "WEB")
    val AUDIT_STANDARDS = setOf("WCAG_2_2")
    private val CODE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")
  }

  // --- PWA configs ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun pwaConfigs(
    hospitalId: UUID,
    status: String?,
  ): List<MobileUxPwaConfigDto> {
    val st = normalize(status)
    if (st != null) require(st in PWA_STATUSES) { "MOBILEUX_PWA_STATUS_INVALID" }
    return pwaConfigRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { MobileUxPwaConfigDto.from(it) }
  }

  @Transactional
  fun createPwaConfig(
    hospitalId: UUID,
    req: MobileUxPwaConfigRequest,
  ): MobileUxPwaConfigDto {
    val appName = req.appName?.trim().orEmpty()
    require(appName.isNotEmpty() && appName.length <= 160) { "MOBILEUX_PWA_APP_NAME_INVALID" }
    val status = normalize(req.status) ?: "ACTIVE"
    require(status in PWA_STATUSES) { "MOBILEUX_PWA_STATUS_INVALID" }
    val saved =
      pwaConfigRepository.save(
        MobileUxPwaConfig(
          hospitalId = hospitalId,
          appName = appName,
          themeColor =
            req.themeColor
              ?.trim()
              ?.take(20)
              ?.ifEmpty { null },
          manifestUrl =
            req.manifestUrl
              ?.trim()
              ?.take(300)
              ?.ifEmpty { null },
          status = status,
        ),
      )
    return MobileUxPwaConfigDto.from(saved)
  }

  @Transactional
  fun updatePwaConfigStatus(
    id: UUID,
    hospitalId: UUID,
    req: MobileUxStatusRequest,
  ): MobileUxPwaConfigDto {
    val status = normalize(req.status).orEmpty()
    require(status in PWA_STATUSES) { "MOBILEUX_PWA_STATUS_INVALID" }
    val config =
      pwaConfigRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MOBILEUX_PWA_NOT_FOUND")
    config.status = status
    return MobileUxPwaConfigDto.from(pwaConfigRepository.save(config))
  }

  // --- Push tokens ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun pushTokens(
    hospitalId: UUID,
    status: String?,
  ): List<MobileUxPushTokenDto> {
    val st = normalize(status)
    if (st != null) require(st in PUSH_STATUSES) { "MOBILEUX_PUSH_STATUS_INVALID" }
    return pushTokenRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { MobileUxPushTokenDto.from(it) }
  }

  @Transactional
  fun createPushToken(
    hospitalId: UUID,
    req: MobileUxPushTokenRequest,
  ): MobileUxPushTokenDto {
    val platform = normalize(req.platform).orEmpty()
    require(platform in PUSH_PLATFORMS) { "MOBILEUX_PUSH_PLATFORM_INVALID" }
    val saved =
      pushTokenRepository.save(
        MobileUxPushToken(
          hospitalId = hospitalId,
          userId = req.userId,
          platform = platform,
          tokenRef =
            req.tokenRef
              ?.trim()
              ?.take(240)
              ?.ifEmpty { null },
          status = "ACTIVE",
        ),
      )
    return MobileUxPushTokenDto.from(saved)
  }

  @Transactional
  fun updatePushTokenStatus(
    id: UUID,
    hospitalId: UUID,
    req: MobileUxStatusRequest,
  ): MobileUxPushTokenDto {
    val status = normalize(req.status).orEmpty()
    require(status in PUSH_STATUSES) { "MOBILEUX_PUSH_STATUS_INVALID" }
    val token =
      pushTokenRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MOBILEUX_PUSH_NOT_FOUND")
    token.status = status
    return MobileUxPushTokenDto.from(pushTokenRepository.save(token))
  }

  // --- Mobile sessions -----------------------------------------------------
  @Transactional(readOnly = true)
  fun mobileSessions(
    hospitalId: UUID,
    status: String?,
  ): List<MobileUxMobileSessionDto> {
    val st = normalize(status)
    if (st != null) require(st in SESSION_STATUSES) { "MOBILEUX_SESSION_STATUS_INVALID" }
    return mobileSessionRepository
      .findByHospitalIdOrderByStartedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { MobileUxMobileSessionDto.from(it) }
  }

  @Transactional
  fun createMobileSession(
    hospitalId: UUID,
    req: MobileUxMobileSessionRequest,
  ): MobileUxMobileSessionDto {
    val saved =
      mobileSessionRepository.save(
        MobileUxMobileSession(
          hospitalId = hospitalId,
          userId = req.userId,
          deviceInfo =
            req.deviceInfo
              ?.trim()
              ?.take(240)
              ?.ifEmpty { null },
          status = "ACTIVE",
          startedAt = Instant.now(),
        ),
      )
    return MobileUxMobileSessionDto.from(saved)
  }

  @Transactional
  fun updateMobileSessionStatus(
    id: UUID,
    hospitalId: UUID,
    req: MobileUxStatusRequest,
  ): MobileUxMobileSessionDto {
    val status = normalize(req.status).orEmpty()
    require(status in SESSION_STATUSES) { "MOBILEUX_SESSION_STATUS_INVALID" }
    val session =
      mobileSessionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MOBILEUX_SESSION_NOT_FOUND")
    session.status = status
    session.endedAt = if (status == "ENDED") session.endedAt ?: Instant.now() else null
    return MobileUxMobileSessionDto.from(mobileSessionRepository.save(session))
  }

  // --- Offline sync batches ------------------------------------------------
  @Transactional(readOnly = true)
  fun syncBatches(
    hospitalId: UUID,
    status: String?,
  ): List<MobileUxSyncBatchDto> {
    val st = normalize(status)
    if (st != null) require(st in SYNC_STATUSES) { "MOBILEUX_SYNC_STATUS_INVALID" }
    return syncBatchRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { MobileUxSyncBatchDto.from(it) }
  }

  @Transactional
  fun createSyncBatch(
    hospitalId: UUID,
    req: MobileUxSyncBatchRequest,
  ): MobileUxSyncBatchDto {
    val recordCount = req.recordCount ?: 0
    require(recordCount >= 0) { "MOBILEUX_SYNC_RECORD_COUNT_INVALID" }
    val saved =
      syncBatchRepository.save(
        MobileUxOfflineSyncBatch(
          hospitalId = hospitalId,
          userId = req.userId,
          deviceId =
            req.deviceId
              ?.trim()
              ?.take(120)
              ?.ifEmpty { null },
          recordCount = recordCount,
          status = "QUEUED",
        ),
      )
    return MobileUxSyncBatchDto.from(saved)
  }

  @Transactional
  fun updateSyncBatchStatus(
    id: UUID,
    hospitalId: UUID,
    req: MobileUxStatusRequest,
  ): MobileUxSyncBatchDto {
    val status = normalize(req.status).orEmpty()
    require(status in SYNC_STATUSES) { "MOBILEUX_SYNC_STATUS_INVALID" }
    val batch =
      syncBatchRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MOBILEUX_SYNC_NOT_FOUND")
    val wasFailed = batch.status == "FAILED"
    batch.status = status
    batch.syncedAt =
      when (status) {
        "COMPLETED", "FAILED" -> batch.syncedAt ?: Instant.now()
        else -> null
      }
    val saved = syncBatchRepository.save(batch)
    if (status == "FAILED" && !wasFailed) {
      publish(
        eventType = "mobileux.sync_failed",
        entityType = "offline_sync_batch",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "batchId" to saved.id,
            "deviceId" to saved.deviceId,
            "recordCount" to saved.recordCount,
            "status" to saved.status,
            "location" to "MOBILE_UX",
          ),
      )
    }
    return MobileUxSyncBatchDto.from(saved)
  }

  // --- Offline conflicts ---------------------------------------------------
  @Transactional(readOnly = true)
  fun conflicts(
    hospitalId: UUID,
    status: String?,
  ): List<MobileUxConflictDto> {
    val st = normalize(status)
    if (st != null) require(st in CONFLICT_STATUSES) { "MOBILEUX_CONFLICT_STATUS_INVALID" }
    return conflictRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { MobileUxConflictDto.from(it) }
  }

  @Transactional
  fun createConflict(
    hospitalId: UUID,
    req: MobileUxConflictRequest,
  ): MobileUxConflictDto {
    val entityRef = req.entityRef?.trim().orEmpty()
    require(entityRef.isNotEmpty() && entityRef.length <= 200) { "MOBILEUX_CONFLICT_ENTITY_REF_INVALID" }
    req.batchId?.let { batchId ->
      syncBatchRepository.findByIdAndHospitalId(batchId, hospitalId)
        ?: throw IllegalArgumentException("MOBILEUX_SYNC_NOT_FOUND")
    }
    val saved =
      conflictRepository.save(
        MobileUxOfflineConflict(
          hospitalId = hospitalId,
          batchId = req.batchId,
          entityRef = entityRef,
          status = "OPEN",
        ),
      )
    return MobileUxConflictDto.from(saved)
  }

  @Transactional
  fun updateConflictStatus(
    id: UUID,
    hospitalId: UUID,
    req: MobileUxStatusRequest,
  ): MobileUxConflictDto {
    val status = normalize(req.status).orEmpty()
    require(status in CONFLICT_STATUSES) { "MOBILEUX_CONFLICT_STATUS_INVALID" }
    val conflict =
      conflictRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MOBILEUX_CONFLICT_NOT_FOUND")
    conflict.status = status
    req.resolution?.let { conflict.resolution = it.trim().take(300).ifEmpty { null } }
    if (status == "RESOLVED") {
      conflict.resolvedBy = req.resolvedBy ?: conflict.resolvedBy
      conflict.resolvedAt = conflict.resolvedAt ?: Instant.now()
    } else {
      conflict.resolvedBy = null
      conflict.resolvedAt = null
    }
    return MobileUxConflictDto.from(conflictRepository.save(conflict))
  }

  // --- Locale packs --------------------------------------------------------
  @Transactional(readOnly = true)
  fun localePacks(
    hospitalId: UUID,
    status: String?,
  ): List<MobileUxLocalePackDto> {
    val st = normalize(status)
    if (st != null) require(st in LOCALE_STATUSES) { "MOBILEUX_LOCALE_STATUS_INVALID" }
    return localePackRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { MobileUxLocalePackDto.from(it) }
  }

  @Transactional
  fun createLocalePack(
    hospitalId: UUID,
    req: MobileUxLocalePackRequest,
  ): MobileUxLocalePackDto {
    val localeCode = normalizeLocale(req.localeCode, "MOBILEUX_LOCALE_CODE_INVALID")
    val languageName = req.languageName?.trim().orEmpty()
    require(languageName.isNotEmpty() && languageName.length <= 100) { "MOBILEUX_LOCALE_LANGUAGE_NAME_INVALID" }
    val coverage = req.coveragePct ?: BigDecimal.ZERO
    require(coverage >= BigDecimal.ZERO && coverage <= BigDecimal(100)) { "MOBILEUX_LOCALE_COVERAGE_INVALID" }
    val saved =
      localePackRepository.save(
        MobileUxLocalePack(
          hospitalId = hospitalId,
          localeCode = localeCode,
          languageName = languageName,
          coveragePct = coverage,
          status = "DRAFT",
        ),
      )
    return MobileUxLocalePackDto.from(saved)
  }

  @Transactional
  fun updateLocalePackStatus(
    id: UUID,
    hospitalId: UUID,
    req: MobileUxStatusRequest,
  ): MobileUxLocalePackDto {
    val status = normalize(req.status).orEmpty()
    require(status in LOCALE_STATUSES) { "MOBILEUX_LOCALE_STATUS_INVALID" }
    val pack =
      localePackRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MOBILEUX_LOCALE_NOT_FOUND")
    req.coveragePct?.let {
      require(it >= BigDecimal.ZERO && it <= BigDecimal(100)) { "MOBILEUX_LOCALE_COVERAGE_INVALID" }
      pack.coveragePct = it
    }
    val wasActive = pack.status == "ACTIVE"
    pack.status = status
    val saved = localePackRepository.save(pack)
    if (status == "ACTIVE" && !wasActive) {
      publish(
        eventType = "mobileux.locale_activated",
        entityType = "locale_pack",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "localePackId" to saved.id,
            "localeCode" to saved.localeCode,
            "languageName" to saved.languageName,
            "coveragePct" to saved.coveragePct,
            "status" to saved.status,
            "location" to "MOBILE_UX",
          ),
      )
    }
    return MobileUxLocalePackDto.from(saved)
  }

  // --- Translations --------------------------------------------------------
  @Transactional(readOnly = true)
  fun translations(
    hospitalId: UUID,
    status: String?,
    localeCode: String?,
  ): List<MobileUxTranslationDto> {
    val st = normalize(status)
    if (st != null) require(st in TRANSLATION_STATUSES) { "MOBILEUX_TRANSLATION_STATUS_INVALID" }
    val locale = localeCode?.trim()?.lowercase()?.ifEmpty { null }
    return translationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { locale == null || it.localeCode == locale }
      .map { MobileUxTranslationDto.from(it) }
  }

  @Transactional
  fun createTranslation(
    hospitalId: UUID,
    req: MobileUxTranslationRequest,
  ): MobileUxTranslationDto {
    val localeCode = normalizeLocale(req.localeCode, "MOBILEUX_TRANSLATION_LOCALE_INVALID")
    val phraseKey = req.phraseKey?.trim().orEmpty()
    require(phraseKey.isNotEmpty() && phraseKey.length <= 200) { "MOBILEUX_TRANSLATION_PHRASE_KEY_INVALID" }
    val saved =
      translationRepository.save(
        MobileUxTranslationEntry(
          hospitalId = hospitalId,
          localeCode = localeCode,
          phraseKey = phraseKey,
          translatedText = req.translatedText?.trim()?.ifEmpty { null },
          status = "ACTIVE",
        ),
      )
    return MobileUxTranslationDto.from(saved)
  }

  @Transactional
  fun updateTranslationStatus(
    id: UUID,
    hospitalId: UUID,
    req: MobileUxStatusRequest,
  ): MobileUxTranslationDto {
    val status = normalize(req.status).orEmpty()
    require(status in TRANSLATION_STATUSES) { "MOBILEUX_TRANSLATION_STATUS_INVALID" }
    val entry =
      translationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MOBILEUX_TRANSLATION_NOT_FOUND")
    entry.status = status
    return MobileUxTranslationDto.from(translationRepository.save(entry))
  }

  // --- Accessibility audits ------------------------------------------------
  @Transactional(readOnly = true)
  fun accessibilityAudits(
    hospitalId: UUID,
    status: String?,
  ): List<MobileUxAccessibilityAuditDto> {
    val st = normalize(status)
    if (st != null) require(st in AUDIT_STATUSES) { "MOBILEUX_AUDIT_STATUS_INVALID" }
    return accessibilityAuditRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { MobileUxAccessibilityAuditDto.from(it) }
  }

  @Transactional
  fun createAccessibilityAudit(
    hospitalId: UUID,
    req: MobileUxAccessibilityAuditRequest,
  ): MobileUxAccessibilityAuditDto {
    val standard = normalize(req.standard) ?: "WCAG_2_2"
    require(standard in AUDIT_STANDARDS) { "MOBILEUX_AUDIT_STANDARD_INVALID" }
    val violations = req.violations ?: 0
    require(violations >= 0) { "MOBILEUX_AUDIT_VIOLATIONS_INVALID" }
    val saved =
      accessibilityAuditRepository.save(
        MobileUxAccessibilityAudit(
          hospitalId = hospitalId,
          standard = standard,
          pageRef =
            req.pageRef
              ?.trim()
              ?.take(200)
              ?.ifEmpty { null },
          violations = violations,
          status = "PENDING",
        ),
      )
    return MobileUxAccessibilityAuditDto.from(saved)
  }

  @Transactional
  fun updateAccessibilityAuditStatus(
    id: UUID,
    hospitalId: UUID,
    req: MobileUxStatusRequest,
  ): MobileUxAccessibilityAuditDto {
    val status = normalize(req.status).orEmpty()
    require(status in AUDIT_STATUSES) { "MOBILEUX_AUDIT_STATUS_INVALID" }
    val audit =
      accessibilityAuditRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MOBILEUX_AUDIT_NOT_FOUND")
    req.violations?.let {
      require(it >= 0) { "MOBILEUX_AUDIT_VIOLATIONS_INVALID" }
      audit.violations = it
    }
    val wasFail = audit.status == "FAIL"
    audit.status = status
    audit.auditedAt =
      when (status) {
        "PASS", "FAIL" -> req.auditedAt ?: audit.auditedAt ?: Instant.now()
        else -> null
      }
    val saved = accessibilityAuditRepository.save(audit)
    if (status == "FAIL" && !wasFail) {
      publish(
        eventType = "mobileux.a11y_failed",
        entityType = "accessibility_audit",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "auditId" to saved.id,
            "standard" to saved.standard,
            "pageRef" to saved.pageRef,
            "violations" to saved.violations,
            "status" to saved.status,
            "location" to "MOBILE_UX",
          ),
      )
    }
    return MobileUxAccessibilityAuditDto.from(saved)
  }

  // --- Low-literacy content ------------------------------------------------
  @Transactional(readOnly = true)
  fun lowLiteracy(
    hospitalId: UUID,
    status: String?,
  ): List<MobileUxLowLiteracyDto> {
    val st = normalize(status)
    if (st != null) require(st in LOW_LITERACY_STATUSES) { "MOBILEUX_LOW_LITERACY_STATUS_INVALID" }
    return lowLiteracyRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { MobileUxLowLiteracyDto.from(it) }
  }

  @Transactional
  fun createLowLiteracy(
    hospitalId: UUID,
    req: MobileUxLowLiteracyRequest,
  ): MobileUxLowLiteracyDto {
    val topic = req.topic?.trim().orEmpty()
    require(topic.isNotEmpty() && topic.length <= 200) { "MOBILEUX_LOW_LITERACY_TOPIC_INVALID" }
    val languageCode = normalizeLocale(req.languageCode, "MOBILEUX_LOW_LITERACY_LANGUAGE_INVALID")
    val saved =
      lowLiteracyRepository.save(
        MobileUxLowLiteracyContent(
          hospitalId = hospitalId,
          topic = topic,
          languageCode = languageCode,
          iconMode = req.iconMode ?: true,
          status = "DRAFT",
        ),
      )
    return MobileUxLowLiteracyDto.from(saved)
  }

  @Transactional
  fun updateLowLiteracyStatus(
    id: UUID,
    hospitalId: UUID,
    req: MobileUxStatusRequest,
  ): MobileUxLowLiteracyDto {
    val status = normalize(req.status).orEmpty()
    require(status in LOW_LITERACY_STATUSES) { "MOBILEUX_LOW_LITERACY_STATUS_INVALID" }
    val content =
      lowLiteracyRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MOBILEUX_LOW_LITERACY_NOT_FOUND")
    content.status = status
    return MobileUxLowLiteracyDto.from(lowLiteracyRepository.save(content))
  }

  // --- Deep links ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun deepLinks(
    hospitalId: UUID,
    status: String?,
  ): List<MobileUxDeepLinkDto> {
    val st = normalize(status)
    if (st != null) require(st in DEEP_LINK_STATUSES) { "MOBILEUX_DEEP_LINK_STATUS_INVALID" }
    return deepLinkRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { MobileUxDeepLinkDto.from(it) }
  }

  @Transactional
  fun createDeepLink(
    hospitalId: UUID,
    req: MobileUxDeepLinkRequest,
  ): MobileUxDeepLinkDto {
    val linkCode = req.linkCode?.trim().orEmpty()
    require(linkCode.isNotEmpty() && linkCode.length <= 80) { "MOBILEUX_DEEP_LINK_CODE_INVALID" }
    val targetPath = req.targetPath?.trim().orEmpty()
    require(targetPath.isNotEmpty() && targetPath.length <= 300) { "MOBILEUX_DEEP_LINK_TARGET_INVALID" }
    val saved =
      deepLinkRepository.save(
        MobileUxDeepLink(
          hospitalId = hospitalId,
          linkCode = linkCode,
          targetPath = targetPath,
          status = "ACTIVE",
        ),
      )
    return MobileUxDeepLinkDto.from(saved)
  }

  @Transactional
  fun updateDeepLinkStatus(
    id: UUID,
    hospitalId: UUID,
    req: MobileUxStatusRequest,
  ): MobileUxDeepLinkDto {
    val status = normalize(req.status).orEmpty()
    require(status in DEEP_LINK_STATUSES) { "MOBILEUX_DEEP_LINK_STATUS_INVALID" }
    val link =
      deepLinkRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("MOBILEUX_DEEP_LINK_NOT_FOUND")
    link.status = status
    return MobileUxDeepLinkDto.from(deepLinkRepository.save(link))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val pwa = pwaConfigRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val push = pushTokenRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val sessions = mobileSessionRepository.findByHospitalIdOrderByStartedAtDesc(hospitalId)
    val batches = syncBatchRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val conflicts = conflictRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val locales = localePackRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val translations = translationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val audits = accessibilityAuditRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val lowLiteracy = lowLiteracyRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val deepLinks = deepLinkRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activePwaConfigs" to pwa.count { it.status == "ACTIVE" },
      "activePushTokens" to push.count { it.status == "ACTIVE" },
      "activeSessions" to sessions.count { it.status == "ACTIVE" },
      "queuedSyncBatches" to batches.count { it.status == "QUEUED" },
      "failedSyncBatches" to batches.count { it.status == "FAILED" },
      "openConflicts" to conflicts.count { it.status == "OPEN" },
      "activeLocalePacks" to locales.count { it.status == "ACTIVE" },
      "activeTranslations" to translations.count { it.status == "ACTIVE" },
      "failedAudits" to audits.count { it.status == "FAIL" },
      "publishedLowLiteracy" to lowLiteracy.count { it.status == "PUBLISHED" },
      "activeDeepLinks" to deepLinks.count { it.status == "ACTIVE" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun normalize(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  private fun normalizeLocale(
    value: String?,
    code: String,
  ): String {
    val locale = value?.trim()?.lowercase().orEmpty()
    require(CODE_PATTERN.matches(locale)) { code }
    return locale
  }

  private fun publish(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID,
    payload: Map<String, Any?>,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "mobileux",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload,
      ),
    )
  }
}
