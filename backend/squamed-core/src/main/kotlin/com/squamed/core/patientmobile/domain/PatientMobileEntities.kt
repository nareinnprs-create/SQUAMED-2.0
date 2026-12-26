package com.squamed.core.patientmobile.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "mobile_app_session", schema = "patientmobile")
class PatientMobileSession(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "device_id", length = 120)
  var deviceId: String? = null,
  @Column(name = "platform", nullable = false, length = 20)
  var platform: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "started_at", nullable = false)
  var startedAt: Instant = Instant.now(),
  @Column(name = "ended_at")
  var endedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "patient_push_token", schema = "patientmobile")
class PatientMobilePushToken(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "platform", nullable = false, length = 20)
  var platform: String,
  @Column(name = "token_ref", length = 240)
  var tokenRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "biometric_login", schema = "patientmobile")
class PatientMobileBiometricLogin(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "method", nullable = false, length = 20)
  var method: String,
  @Column(name = "device_id", length = 120)
  var deviceId: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ENROLLED",
  @Column(name = "enrolled_at", nullable = false)
  var enrolledAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "mobile_deep_link", schema = "patientmobile")
class PatientMobileDeepLink(
  hospitalId: UUID,
  @Column(name = "link_code", nullable = false, length = 80)
  var linkCode: String,
  @Column(name = "target_path", nullable = false, length = 240)
  var targetPath: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "mobile_consent_capture", schema = "patientmobile")
class PatientMobileConsentCapture(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "consent_type", nullable = false, length = 80)
  var consentType: String,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "CAPTURED",
  @Column(name = "captured_at", nullable = false)
  var capturedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "mobile_offline_record", schema = "patientmobile")
class PatientMobileOfflineRecord(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "record_type", nullable = false, length = 80)
  var recordType: String,
  @Column(name = "payload", columnDefinition = "text")
  var payload: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "synced_at")
  var syncedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "mobile_notification", schema = "patientmobile")
class PatientMobileNotification(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "body", columnDefinition = "text")
  var body: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "sent_at")
  var sentAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "mobile_language_pref", schema = "patientmobile")
class PatientMobileLanguagePref(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "locale_code", nullable = false, length = 12)
  var localeCode: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)
