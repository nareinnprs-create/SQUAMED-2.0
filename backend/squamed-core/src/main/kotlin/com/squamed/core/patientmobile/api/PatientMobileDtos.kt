package com.squamed.core.patientmobile.api

import com.squamed.core.patientmobile.domain.PatientMobileBiometricLogin
import com.squamed.core.patientmobile.domain.PatientMobileConsentCapture
import com.squamed.core.patientmobile.domain.PatientMobileDeepLink
import com.squamed.core.patientmobile.domain.PatientMobileLanguagePref
import com.squamed.core.patientmobile.domain.PatientMobileNotification
import com.squamed.core.patientmobile.domain.PatientMobileOfflineRecord
import com.squamed.core.patientmobile.domain.PatientMobilePushToken
import com.squamed.core.patientmobile.domain.PatientMobileSession
import java.time.Instant
import java.util.UUID

data class PatientMobileStatusRequest(
  val status: String? = null,
)

data class PatientMobileSessionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val deviceId: String?,
  val platform: String,
  val status: String,
  val startedAt: Instant?,
  val endedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatientMobileSession) =
      PatientMobileSessionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        deviceId = entity.deviceId,
        platform = entity.platform,
        status = entity.status,
        startedAt = entity.startedAt,
        endedAt = entity.endedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatientMobileSessionRequest(
  val patientId: UUID? = null,
  val deviceId: String? = null,
  val platform: String? = null,
  val status: String? = null,
)

data class PatientMobilePushTokenDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val platform: String,
  val tokenRef: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatientMobilePushToken) =
      PatientMobilePushTokenDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        platform = entity.platform,
        tokenRef = entity.tokenRef,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatientMobilePushTokenRequest(
  val patientId: UUID? = null,
  val platform: String? = null,
  val tokenRef: String? = null,
  val status: String? = null,
)

data class PatientMobileBiometricDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val method: String,
  val deviceId: String?,
  val status: String,
  val enrolledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatientMobileBiometricLogin) =
      PatientMobileBiometricDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        method = entity.method,
        deviceId = entity.deviceId,
        status = entity.status,
        enrolledAt = entity.enrolledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatientMobileBiometricRequest(
  val patientId: UUID? = null,
  val method: String? = null,
  val deviceId: String? = null,
  val status: String? = null,
)

data class PatientMobileDeepLinkDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val linkCode: String,
  val targetPath: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatientMobileDeepLink) =
      PatientMobileDeepLinkDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        linkCode = entity.linkCode,
        targetPath = entity.targetPath,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatientMobileDeepLinkRequest(
  val linkCode: String? = null,
  val targetPath: String? = null,
  val status: String? = null,
)

data class PatientMobileConsentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val consentType: String,
  val languageCode: String,
  val status: String,
  val capturedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatientMobileConsentCapture) =
      PatientMobileConsentDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        consentType = entity.consentType,
        languageCode = entity.languageCode,
        status = entity.status,
        capturedAt = entity.capturedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatientMobileConsentRequest(
  val patientId: UUID? = null,
  val consentType: String? = null,
  val languageCode: String? = null,
  val status: String? = null,
)

data class PatientMobileOfflineRecordDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val recordType: String,
  val payload: String?,
  val status: String,
  val syncedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatientMobileOfflineRecord) =
      PatientMobileOfflineRecordDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        recordType = entity.recordType,
        payload = entity.payload,
        status = entity.status,
        syncedAt = entity.syncedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatientMobileOfflineRecordRequest(
  val patientId: UUID? = null,
  val recordType: String? = null,
  val payload: String? = null,
  val status: String? = null,
)

data class PatientMobileNotificationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val title: String,
  val body: String?,
  val status: String,
  val sentAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatientMobileNotification) =
      PatientMobileNotificationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        title = entity.title,
        body = entity.body,
        status = entity.status,
        sentAt = entity.sentAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatientMobileNotificationRequest(
  val patientId: UUID? = null,
  val title: String? = null,
  val body: String? = null,
  val status: String? = null,
)

data class PatientMobileLanguagePrefDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val localeCode: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PatientMobileLanguagePref) =
      PatientMobileLanguagePrefDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        localeCode = entity.localeCode,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PatientMobileLanguagePrefRequest(
  val patientId: UUID? = null,
  val localeCode: String? = null,
  val status: String? = null,
)
