package com.squamed.core.patientmobile.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import com.squamed.core.patientmobile.api.PatientMobileBiometricDto
import com.squamed.core.patientmobile.api.PatientMobileBiometricRequest
import com.squamed.core.patientmobile.api.PatientMobileConsentDto
import com.squamed.core.patientmobile.api.PatientMobileConsentRequest
import com.squamed.core.patientmobile.api.PatientMobileDeepLinkDto
import com.squamed.core.patientmobile.api.PatientMobileDeepLinkRequest
import com.squamed.core.patientmobile.api.PatientMobileLanguagePrefDto
import com.squamed.core.patientmobile.api.PatientMobileLanguagePrefRequest
import com.squamed.core.patientmobile.api.PatientMobileNotificationDto
import com.squamed.core.patientmobile.api.PatientMobileNotificationRequest
import com.squamed.core.patientmobile.api.PatientMobileOfflineRecordDto
import com.squamed.core.patientmobile.api.PatientMobileOfflineRecordRequest
import com.squamed.core.patientmobile.api.PatientMobilePushTokenDto
import com.squamed.core.patientmobile.api.PatientMobilePushTokenRequest
import com.squamed.core.patientmobile.api.PatientMobileSessionDto
import com.squamed.core.patientmobile.api.PatientMobileSessionRequest
import com.squamed.core.patientmobile.api.PatientMobileStatusRequest
import com.squamed.core.patientmobile.domain.PatientMobileBiometricLogin
import com.squamed.core.patientmobile.domain.PatientMobileConsentCapture
import com.squamed.core.patientmobile.domain.PatientMobileDeepLink
import com.squamed.core.patientmobile.domain.PatientMobileLanguagePref
import com.squamed.core.patientmobile.domain.PatientMobileNotification
import com.squamed.core.patientmobile.domain.PatientMobileOfflineRecord
import com.squamed.core.patientmobile.domain.PatientMobilePushToken
import com.squamed.core.patientmobile.domain.PatientMobileSession
import com.squamed.core.patientmobile.repository.PatientMobileBiometricLoginRepository
import com.squamed.core.patientmobile.repository.PatientMobileConsentCaptureRepository
import com.squamed.core.patientmobile.repository.PatientMobileDeepLinkRepository
import com.squamed.core.patientmobile.repository.PatientMobileLanguagePrefRepository
import com.squamed.core.patientmobile.repository.PatientMobileNotificationRepository
import com.squamed.core.patientmobile.repository.PatientMobileOfflineRecordRepository
import com.squamed.core.patientmobile.repository.PatientMobilePushTokenRepository
import com.squamed.core.patientmobile.repository.PatientMobileSessionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class PatientMobileService(
  private val sessionRepository: PatientMobileSessionRepository,
  private val pushTokenRepository: PatientMobilePushTokenRepository,
  private val biometricRepository: PatientMobileBiometricLoginRepository,
  private val deepLinkRepository: PatientMobileDeepLinkRepository,
  private val consentRepository: PatientMobileConsentCaptureRepository,
  private val offlineRecordRepository: PatientMobileOfflineRecordRepository,
  private val notificationRepository: PatientMobileNotificationRepository,
  private val languagePrefRepository: PatientMobileLanguagePrefRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val PLATFORMS = setOf("ANDROID", "IOS", "WEB")
    val SESSION_STATUSES = setOf("ACTIVE", "ENDED")
    val PUSH_STATUSES = setOf("ACTIVE", "REVOKED")
    val BIOMETRIC_METHODS = setOf("FINGERPRINT", "FACE")
    val BIOMETRIC_STATUSES = setOf("ENROLLED", "REVOKED")
    val DEEP_LINK_STATUSES = setOf("ACTIVE", "INACTIVE")
    val CONSENT_STATUSES = setOf("CAPTURED", "VERIFIED")
    val OFFLINE_STATUSES = setOf("QUEUED", "SYNCED", "FAILED")
    val NOTIFICATION_STATUSES = setOf("QUEUED", "SENT", "FAILED")
    val LANGUAGE_STATUSES = setOf("ACTIVE", "INACTIVE")
    private val LANGUAGE_PATTERN = Regex("^[A-Za-z]{2,3}([-_][A-Za-z0-9]{2,4})?$")
  }

  // --- Sessions ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun sessions(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PatientMobileSessionDto> {
    val st = normalizeStatus(status)
    if (st != null) require(st in SESSION_STATUSES) { "PATIENTMOBILE_SESSION_STATUS_INVALID" }
    return sessionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PatientMobileSessionDto.from(it) }
  }

  @Transactional
  fun createSession(
    hospitalId: UUID,
    req: PatientMobileSessionRequest,
  ): PatientMobileSessionDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val platform = requireEnum(req.platform, PLATFORMS, "PATIENTMOBILE_PLATFORM_INVALID")
    val status = normalizeStatus(req.status) ?: "ACTIVE"
    require(status in SESSION_STATUSES) { "PATIENTMOBILE_SESSION_STATUS_INVALID" }
    val now = Instant.now()
    val saved =
      sessionRepository.save(
        PatientMobileSession(
          hospitalId = hospitalId,
          patientId = req.patientId,
          deviceId = clean(req.deviceId, 120),
          platform = platform,
          status = status,
          startedAt = now,
          endedAt = if (status == "ENDED") now else null,
        ),
      )
    return PatientMobileSessionDto.from(saved)
  }

  @Transactional
  fun updateSessionStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatientMobileStatusRequest,
  ): PatientMobileSessionDto {
    val status = requireStatus(req.status, SESSION_STATUSES, "PATIENTMOBILE_SESSION_STATUS_INVALID")
    val session =
      sessionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTMOBILE_SESSION_NOT_FOUND")
    session.status = status
    session.endedAt = if (status == "ENDED") session.endedAt ?: Instant.now() else null
    return PatientMobileSessionDto.from(sessionRepository.save(session))
  }

  // --- Push tokens ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun pushTokens(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PatientMobilePushTokenDto> {
    val st = normalizeStatus(status)
    if (st != null) require(st in PUSH_STATUSES) { "PATIENTMOBILE_PUSH_STATUS_INVALID" }
    return pushTokenRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PatientMobilePushTokenDto.from(it) }
  }

  @Transactional
  fun createPushToken(
    hospitalId: UUID,
    req: PatientMobilePushTokenRequest,
  ): PatientMobilePushTokenDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val platform = requireEnum(req.platform, PLATFORMS, "PATIENTMOBILE_PLATFORM_INVALID")
    val status = normalizeStatus(req.status) ?: "ACTIVE"
    require(status in PUSH_STATUSES) { "PATIENTMOBILE_PUSH_STATUS_INVALID" }
    val saved =
      pushTokenRepository.save(
        PatientMobilePushToken(
          hospitalId = hospitalId,
          patientId = req.patientId,
          platform = platform,
          tokenRef = clean(req.tokenRef, 240),
          status = status,
        ),
      )
    return PatientMobilePushTokenDto.from(saved)
  }

  @Transactional
  fun updatePushTokenStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatientMobileStatusRequest,
  ): PatientMobilePushTokenDto {
    val status = requireStatus(req.status, PUSH_STATUSES, "PATIENTMOBILE_PUSH_STATUS_INVALID")
    val token =
      pushTokenRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTMOBILE_PUSH_TOKEN_NOT_FOUND")
    token.status = status
    return PatientMobilePushTokenDto.from(pushTokenRepository.save(token))
  }

  // --- Biometric login -----------------------------------------------------
  @Transactional(readOnly = true)
  fun biometricLogins(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PatientMobileBiometricDto> {
    val st = normalizeStatus(status)
    if (st != null) require(st in BIOMETRIC_STATUSES) { "PATIENTMOBILE_BIOMETRIC_STATUS_INVALID" }
    return biometricRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PatientMobileBiometricDto.from(it) }
  }

  @Transactional
  fun createBiometric(
    hospitalId: UUID,
    req: PatientMobileBiometricRequest,
  ): PatientMobileBiometricDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val method = requireEnum(req.method, BIOMETRIC_METHODS, "PATIENTMOBILE_BIOMETRIC_METHOD_INVALID")
    val status = normalizeStatus(req.status) ?: "ENROLLED"
    require(status in BIOMETRIC_STATUSES) { "PATIENTMOBILE_BIOMETRIC_STATUS_INVALID" }
    val saved =
      biometricRepository.save(
        PatientMobileBiometricLogin(
          hospitalId = hospitalId,
          patientId = req.patientId,
          method = method,
          deviceId = clean(req.deviceId, 120),
          status = status,
          enrolledAt = Instant.now(),
        ),
      )
    if (status == "ENROLLED") publishBiometricEnrolled(saved)
    return PatientMobileBiometricDto.from(saved)
  }

  @Transactional
  fun updateBiometricStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatientMobileStatusRequest,
  ): PatientMobileBiometricDto {
    val status = requireStatus(req.status, BIOMETRIC_STATUSES, "PATIENTMOBILE_BIOMETRIC_STATUS_INVALID")
    val biometric =
      biometricRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTMOBILE_BIOMETRIC_NOT_FOUND")
    val wasEnrolled = biometric.status == "ENROLLED"
    biometric.status = status
    if (status == "ENROLLED") biometric.enrolledAt = biometric.enrolledAt ?: Instant.now()
    val saved = biometricRepository.save(biometric)
    if (status == "ENROLLED" && !wasEnrolled) publishBiometricEnrolled(saved)
    return PatientMobileBiometricDto.from(saved)
  }

  private fun publishBiometricEnrolled(biometric: PatientMobileBiometricLogin) {
    publishEvent(
      eventType = "patientmobile.biometric_enrolled",
      entityType = "biometric_login",
      entityId = biometric.id,
      hospitalId = biometric.hospitalId,
      payload =
        mapOf(
          "biometricLoginId" to biometric.id,
          "patientId" to biometric.patientId,
          "method" to biometric.method,
          "deviceId" to biometric.deviceId,
          "status" to biometric.status,
        ),
    )
  }

  // --- Deep links ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun deepLinks(
    hospitalId: UUID,
    status: String?,
  ): List<PatientMobileDeepLinkDto> {
    val st = normalizeStatus(status)
    if (st != null) require(st in DEEP_LINK_STATUSES) { "PATIENTMOBILE_DEEP_LINK_STATUS_INVALID" }
    return deepLinkRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { PatientMobileDeepLinkDto.from(it) }
  }

  @Transactional
  fun createDeepLink(
    hospitalId: UUID,
    req: PatientMobileDeepLinkRequest,
  ): PatientMobileDeepLinkDto {
    val linkCode = req.linkCode?.trim().orEmpty()
    require(linkCode.isNotEmpty() && linkCode.length <= 80) { "PATIENTMOBILE_DEEP_LINK_CODE_INVALID" }
    val targetPath = req.targetPath?.trim().orEmpty()
    require(targetPath.isNotEmpty() && targetPath.length <= 240) { "PATIENTMOBILE_DEEP_LINK_TARGET_INVALID" }
    val status = normalizeStatus(req.status) ?: "ACTIVE"
    require(status in DEEP_LINK_STATUSES) { "PATIENTMOBILE_DEEP_LINK_STATUS_INVALID" }
    val saved =
      deepLinkRepository.save(
        PatientMobileDeepLink(
          hospitalId = hospitalId,
          linkCode = linkCode,
          targetPath = targetPath,
          status = status,
        ),
      )
    return PatientMobileDeepLinkDto.from(saved)
  }

  @Transactional
  fun updateDeepLinkStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatientMobileStatusRequest,
  ): PatientMobileDeepLinkDto {
    val status = requireStatus(req.status, DEEP_LINK_STATUSES, "PATIENTMOBILE_DEEP_LINK_STATUS_INVALID")
    val link =
      deepLinkRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTMOBILE_DEEP_LINK_NOT_FOUND")
    link.status = status
    return PatientMobileDeepLinkDto.from(deepLinkRepository.save(link))
  }

  // --- Consent capture -----------------------------------------------------
  @Transactional(readOnly = true)
  fun consentCaptures(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PatientMobileConsentDto> {
    val st = normalizeStatus(status)
    if (st != null) require(st in CONSENT_STATUSES) { "PATIENTMOBILE_CONSENT_STATUS_INVALID" }
    return consentRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PatientMobileConsentDto.from(it) }
  }

  @Transactional
  fun createConsentCapture(
    hospitalId: UUID,
    req: PatientMobileConsentRequest,
  ): PatientMobileConsentDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val consentType = req.consentType?.trim().orEmpty()
    require(consentType.isNotEmpty() && consentType.length <= 80) { "PATIENTMOBILE_CONSENT_TYPE_INVALID" }
    val language = requireLanguage(req.languageCode)
    val status = normalizeStatus(req.status) ?: "CAPTURED"
    require(status in CONSENT_STATUSES) { "PATIENTMOBILE_CONSENT_STATUS_INVALID" }
    val saved =
      consentRepository.save(
        PatientMobileConsentCapture(
          hospitalId = hospitalId,
          patientId = req.patientId,
          consentType = consentType,
          languageCode = language,
          status = status,
          capturedAt = Instant.now(),
        ),
      )
    return PatientMobileConsentDto.from(saved)
  }

  @Transactional
  fun updateConsentStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatientMobileStatusRequest,
  ): PatientMobileConsentDto {
    val status = requireStatus(req.status, CONSENT_STATUSES, "PATIENTMOBILE_CONSENT_STATUS_INVALID")
    val consent =
      consentRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTMOBILE_CONSENT_NOT_FOUND")
    consent.status = status
    return PatientMobileConsentDto.from(consentRepository.save(consent))
  }

  // --- Offline records -----------------------------------------------------
  @Transactional(readOnly = true)
  fun offlineRecords(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PatientMobileOfflineRecordDto> {
    val st = normalizeStatus(status)
    if (st != null) require(st in OFFLINE_STATUSES) { "PATIENTMOBILE_OFFLINE_STATUS_INVALID" }
    return offlineRecordRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PatientMobileOfflineRecordDto.from(it) }
  }

  @Transactional
  fun createOfflineRecord(
    hospitalId: UUID,
    req: PatientMobileOfflineRecordRequest,
  ): PatientMobileOfflineRecordDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val recordType = req.recordType?.trim().orEmpty()
    require(recordType.isNotEmpty() && recordType.length <= 80) { "PATIENTMOBILE_OFFLINE_RECORD_TYPE_INVALID" }
    val status = normalizeStatus(req.status) ?: "QUEUED"
    require(status in OFFLINE_STATUSES) { "PATIENTMOBILE_OFFLINE_STATUS_INVALID" }
    val now = Instant.now()
    val saved =
      offlineRecordRepository.save(
        PatientMobileOfflineRecord(
          hospitalId = hospitalId,
          patientId = req.patientId,
          recordType = recordType,
          payload = textOrNull(req.payload),
          status = status,
          syncedAt = if (status == "SYNCED") now else null,
        ),
      )
    if (status == "SYNCED") publishOfflineSynced(saved)
    return PatientMobileOfflineRecordDto.from(saved)
  }

  @Transactional
  fun updateOfflineRecordStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatientMobileStatusRequest,
  ): PatientMobileOfflineRecordDto {
    val status = requireStatus(req.status, OFFLINE_STATUSES, "PATIENTMOBILE_OFFLINE_STATUS_INVALID")
    val record =
      offlineRecordRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTMOBILE_OFFLINE_RECORD_NOT_FOUND")
    val wasSynced = record.status == "SYNCED"
    record.status = status
    record.syncedAt = if (status == "SYNCED") record.syncedAt ?: Instant.now() else null
    val saved = offlineRecordRepository.save(record)
    if (status == "SYNCED" && !wasSynced) publishOfflineSynced(saved)
    return PatientMobileOfflineRecordDto.from(saved)
  }

  private fun publishOfflineSynced(record: PatientMobileOfflineRecord) {
    publishEvent(
      eventType = "patientmobile.offline_synced",
      entityType = "mobile_offline_record",
      entityId = record.id,
      hospitalId = record.hospitalId,
      payload =
        mapOf(
          "offlineRecordId" to record.id,
          "patientId" to record.patientId,
          "recordType" to record.recordType,
          "status" to record.status,
        ),
    )
  }

  // --- Notifications -------------------------------------------------------
  @Transactional(readOnly = true)
  fun notifications(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PatientMobileNotificationDto> {
    val st = normalizeStatus(status)
    if (st != null) require(st in NOTIFICATION_STATUSES) { "PATIENTMOBILE_NOTIFICATION_STATUS_INVALID" }
    return notificationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PatientMobileNotificationDto.from(it) }
  }

  @Transactional
  fun createNotification(
    hospitalId: UUID,
    req: PatientMobileNotificationRequest,
  ): PatientMobileNotificationDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val title = req.title?.trim().orEmpty()
    require(title.isNotEmpty() && title.length <= 200) { "PATIENTMOBILE_NOTIFICATION_TITLE_INVALID" }
    val status = normalizeStatus(req.status) ?: "QUEUED"
    require(status in NOTIFICATION_STATUSES) { "PATIENTMOBILE_NOTIFICATION_STATUS_INVALID" }
    val saved =
      notificationRepository.save(
        PatientMobileNotification(
          hospitalId = hospitalId,
          patientId = req.patientId,
          title = title,
          body = textOrNull(req.body),
          status = status,
          sentAt = if (status == "SENT") Instant.now() else null,
        ),
      )
    if (status == "SENT") publishNotificationSent(saved)
    return PatientMobileNotificationDto.from(saved)
  }

  @Transactional
  fun updateNotificationStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatientMobileStatusRequest,
  ): PatientMobileNotificationDto {
    val status = requireStatus(req.status, NOTIFICATION_STATUSES, "PATIENTMOBILE_NOTIFICATION_STATUS_INVALID")
    val notification =
      notificationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTMOBILE_NOTIFICATION_NOT_FOUND")
    val wasSent = notification.status == "SENT"
    notification.status = status
    notification.sentAt = if (status == "SENT") notification.sentAt ?: Instant.now() else null
    val saved = notificationRepository.save(notification)
    if (status == "SENT" && !wasSent) publishNotificationSent(saved)
    return PatientMobileNotificationDto.from(saved)
  }

  private fun publishNotificationSent(notification: PatientMobileNotification) {
    publishEvent(
      eventType = "patientmobile.notification_sent",
      entityType = "mobile_notification",
      entityId = notification.id,
      hospitalId = notification.hospitalId,
      payload =
        mapOf(
          "notificationId" to notification.id,
          "patientId" to notification.patientId,
          "title" to notification.title,
          "status" to notification.status,
        ),
    )
  }

  // --- Language preferences ------------------------------------------------
  @Transactional(readOnly = true)
  fun languagePrefs(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<PatientMobileLanguagePrefDto> {
    val st = normalizeStatus(status)
    if (st != null) require(st in LANGUAGE_STATUSES) { "PATIENTMOBILE_LANGUAGE_STATUS_INVALID" }
    return languagePrefRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { PatientMobileLanguagePrefDto.from(it) }
  }

  @Transactional
  fun createLanguagePref(
    hospitalId: UUID,
    req: PatientMobileLanguagePrefRequest,
  ): PatientMobileLanguagePrefDto {
    req.patientId?.let { findPatient(hospitalId, it) }
    val locale = requireLanguage(req.localeCode)
    val status = normalizeStatus(req.status) ?: "ACTIVE"
    require(status in LANGUAGE_STATUSES) { "PATIENTMOBILE_LANGUAGE_STATUS_INVALID" }
    val saved =
      languagePrefRepository.save(
        PatientMobileLanguagePref(
          hospitalId = hospitalId,
          patientId = req.patientId,
          localeCode = locale,
          status = status,
        ),
      )
    return PatientMobileLanguagePrefDto.from(saved)
  }

  @Transactional
  fun updateLanguagePrefStatus(
    id: UUID,
    hospitalId: UUID,
    req: PatientMobileStatusRequest,
  ): PatientMobileLanguagePrefDto {
    val status = requireStatus(req.status, LANGUAGE_STATUSES, "PATIENTMOBILE_LANGUAGE_STATUS_INVALID")
    val pref =
      languagePrefRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("PATIENTMOBILE_LANGUAGE_PREF_NOT_FOUND")
    pref.status = status
    return PatientMobileLanguagePrefDto.from(languagePrefRepository.save(pref))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> =
    mapOf(
      "activeSessions" to sessionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).count { it.status == "ACTIVE" },
      "activePushTokens" to pushTokenRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).count { it.status == "ACTIVE" },
      "enrolledBiometrics" to biometricRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).count { it.status == "ENROLLED" },
      "activeDeepLinks" to deepLinkRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).count { it.status == "ACTIVE" },
      "capturedConsents" to consentRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).count { it.status == "CAPTURED" },
      "queuedOfflineRecords" to offlineRecordRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).count { it.status == "QUEUED" },
      "queuedNotifications" to notificationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).count { it.status == "QUEUED" },
      "activeLanguagePrefs" to languagePrefRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).count { it.status == "ACTIVE" },
    )

  // --- Helpers -------------------------------------------------------------
  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("PATIENTMOBILE_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "PATIENTMOBILE_PATIENT_NOT_FOUND" }
    return patient
  }

  private fun normalizeStatus(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  private fun requireStatus(
    value: String?,
    allowed: Set<String>,
    code: String,
  ): String {
    val status = normalizeStatus(value).orEmpty()
    require(status in allowed) { code }
    return status
  }

  private fun requireEnum(
    value: String?,
    allowed: Set<String>,
    code: String,
  ): String {
    val normalized = normalizeStatus(value).orEmpty()
    require(normalized in allowed) { code }
    return normalized
  }

  private fun requireLanguage(value: String?): String {
    val language = value?.trim()?.lowercase()?.ifEmpty { null } ?: "en"
    require(LANGUAGE_PATTERN.matches(language)) { "PATIENTMOBILE_LANGUAGE_INVALID" }
    return language
  }

  private fun clean(
    value: String?,
    max: Int,
  ): String? = value?.trim()?.take(max)?.ifEmpty { null }

  private fun textOrNull(value: String?): String? = value?.trim()?.ifEmpty { null }

  private fun publishEvent(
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
        source = "patientmobile",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload + ("location" to "PATIENT_MOBILE"),
      ),
    )
  }
}
