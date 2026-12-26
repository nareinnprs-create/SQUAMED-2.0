package com.squamed.core.mobileux.api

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
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class MobileUxPwaConfigDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val appName: String,
  val themeColor: String?,
  val manifestUrl: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: MobileUxPwaConfig) =
      MobileUxPwaConfigDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        appName = entity.appName,
        themeColor = entity.themeColor,
        manifestUrl = entity.manifestUrl,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class MobileUxPwaConfigRequest(
  val appName: String? = null,
  val themeColor: String? = null,
  val manifestUrl: String? = null,
  val status: String? = null,
)

data class MobileUxPushTokenDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val platform: String,
  val tokenRef: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: MobileUxPushToken) =
      MobileUxPushTokenDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        platform = entity.platform,
        tokenRef = entity.tokenRef,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class MobileUxPushTokenRequest(
  val userId: UUID? = null,
  val platform: String? = null,
  val tokenRef: String? = null,
)

data class MobileUxMobileSessionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val deviceInfo: String?,
  val status: String,
  val startedAt: Instant?,
  val endedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: MobileUxMobileSession) =
      MobileUxMobileSessionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        deviceInfo = entity.deviceInfo,
        status = entity.status,
        startedAt = entity.startedAt,
        endedAt = entity.endedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class MobileUxMobileSessionRequest(
  val userId: UUID? = null,
  val deviceInfo: String? = null,
)

data class MobileUxSyncBatchDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val deviceId: String?,
  val recordCount: Int,
  val status: String,
  val syncedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: MobileUxOfflineSyncBatch) =
      MobileUxSyncBatchDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        deviceId = entity.deviceId,
        recordCount = entity.recordCount,
        status = entity.status,
        syncedAt = entity.syncedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class MobileUxSyncBatchRequest(
  val userId: UUID? = null,
  val deviceId: String? = null,
  val recordCount: Int? = null,
)

data class MobileUxConflictDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val batchId: UUID?,
  val entityRef: String,
  val resolution: String?,
  val status: String,
  val resolvedBy: UUID?,
  val resolvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: MobileUxOfflineConflict) =
      MobileUxConflictDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        batchId = entity.batchId,
        entityRef = entity.entityRef,
        resolution = entity.resolution,
        status = entity.status,
        resolvedBy = entity.resolvedBy,
        resolvedAt = entity.resolvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class MobileUxConflictRequest(
  val batchId: UUID? = null,
  val entityRef: String? = null,
)

data class MobileUxLocalePackDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val localeCode: String,
  val languageName: String,
  val coveragePct: BigDecimal,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: MobileUxLocalePack) =
      MobileUxLocalePackDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        localeCode = entity.localeCode,
        languageName = entity.languageName,
        coveragePct = entity.coveragePct,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class MobileUxLocalePackRequest(
  val localeCode: String? = null,
  val languageName: String? = null,
  val coveragePct: BigDecimal? = null,
)

data class MobileUxTranslationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val localeCode: String,
  val phraseKey: String,
  val translatedText: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: MobileUxTranslationEntry) =
      MobileUxTranslationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        localeCode = entity.localeCode,
        phraseKey = entity.phraseKey,
        translatedText = entity.translatedText,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class MobileUxTranslationRequest(
  val localeCode: String? = null,
  val phraseKey: String? = null,
  val translatedText: String? = null,
)

data class MobileUxAccessibilityAuditDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val standard: String,
  val pageRef: String?,
  val violations: Int,
  val status: String,
  val auditedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: MobileUxAccessibilityAudit) =
      MobileUxAccessibilityAuditDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        standard = entity.standard,
        pageRef = entity.pageRef,
        violations = entity.violations,
        status = entity.status,
        auditedAt = entity.auditedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class MobileUxAccessibilityAuditRequest(
  val standard: String? = null,
  val pageRef: String? = null,
  val violations: Int? = null,
)

data class MobileUxLowLiteracyDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val topic: String,
  val languageCode: String,
  val iconMode: Boolean,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: MobileUxLowLiteracyContent) =
      MobileUxLowLiteracyDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        topic = entity.topic,
        languageCode = entity.languageCode,
        iconMode = entity.iconMode,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class MobileUxLowLiteracyRequest(
  val topic: String? = null,
  val languageCode: String? = null,
  val iconMode: Boolean? = null,
)

data class MobileUxDeepLinkDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val linkCode: String,
  val targetPath: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: MobileUxDeepLink) =
      MobileUxDeepLinkDto(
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

data class MobileUxDeepLinkRequest(
  val linkCode: String? = null,
  val targetPath: String? = null,
)

data class MobileUxStatusRequest(
  val status: String? = null,
  val resolution: String? = null,
  val resolvedBy: UUID? = null,
  val violations: Int? = null,
  val auditedAt: Instant? = null,
  val coveragePct: BigDecimal? = null,
)
