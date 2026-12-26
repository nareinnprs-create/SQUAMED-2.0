package com.squamed.core.localeplus.api

import com.squamed.core.localeplus.domain.LocalePlusA11yFix
import com.squamed.core.localeplus.domain.LocalePlusA11yRule
import com.squamed.core.localeplus.domain.LocalePlusLanguagePreference
import com.squamed.core.localeplus.domain.LocalePlusLocaleRegistry
import com.squamed.core.localeplus.domain.LocalePlusLowLiteracyAsset
import com.squamed.core.localeplus.domain.LocalePlusTranslationBundle
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class LocalePlusLocaleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val localeCode: String,
  val languageName: String,
  val nativeName: String,
  val rtl: Boolean,
  val coveragePct: BigDecimal,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: LocalePlusLocaleRegistry) =
      LocalePlusLocaleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        localeCode = entity.localeCode,
        languageName = entity.languageName,
        nativeName = entity.nativeName,
        rtl = entity.rtl,
        coveragePct = entity.coveragePct,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class LocalePlusLocaleRequest(
  val localeCode: String? = null,
  val languageName: String? = null,
  val nativeName: String? = null,
  val rtl: Boolean? = null,
  val coveragePct: BigDecimal? = null,
  val status: String? = null,
)

data class LocalePlusStatusRequest(
  val status: String? = null,
)

data class LocalePlusBundleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val localeCode: String,
  val namespace: String,
  val bundleJson: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: LocalePlusTranslationBundle) =
      LocalePlusBundleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        localeCode = entity.localeCode,
        namespace = entity.namespace,
        bundleJson = entity.bundleJson,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class LocalePlusBundleRequest(
  val localeCode: String? = null,
  val namespace: String? = null,
  val bundleJson: String? = null,
  val status: String? = null,
)

data class LocalePlusA11yRuleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ruleCode: String,
  val standard: String,
  val description: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: LocalePlusA11yRule) =
      LocalePlusA11yRuleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        ruleCode = entity.ruleCode,
        standard = entity.standard,
        description = entity.description,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class LocalePlusA11yRuleRequest(
  val ruleCode: String? = null,
  val standard: String? = null,
  val description: String? = null,
  val status: String? = null,
)

data class LocalePlusA11yFixDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val pageRef: String,
  val issue: String?,
  val fixSummary: String?,
  val status: String,
  val fixedBy: UUID?,
  val fixedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: LocalePlusA11yFix) =
      LocalePlusA11yFixDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        pageRef = entity.pageRef,
        issue = entity.issue,
        fixSummary = entity.fixSummary,
        status = entity.status,
        fixedBy = entity.fixedBy,
        fixedAt = entity.fixedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class LocalePlusA11yFixRequest(
  val pageRef: String? = null,
  val issue: String? = null,
  val fixSummary: String? = null,
  val status: String? = null,
)

data class LocalePlusA11yFixStatusRequest(
  val status: String? = null,
  val fixSummary: String? = null,
  val fixedBy: UUID? = null,
)

data class LocalePlusLowLiteracyDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val topic: String,
  val localeCode: String,
  val iconMode: Boolean,
  val audioRef: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: LocalePlusLowLiteracyAsset) =
      LocalePlusLowLiteracyDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        topic = entity.topic,
        localeCode = entity.localeCode,
        iconMode = entity.iconMode,
        audioRef = entity.audioRef,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class LocalePlusLowLiteracyRequest(
  val topic: String? = null,
  val localeCode: String? = null,
  val iconMode: Boolean? = null,
  val audioRef: String? = null,
  val status: String? = null,
)

data class LocalePlusLanguagePrefDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val localeCode: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: LocalePlusLanguagePreference) =
      LocalePlusLanguagePrefDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        localeCode = entity.localeCode,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class LocalePlusLanguagePrefRequest(
  val userId: UUID? = null,
  val localeCode: String? = null,
  val status: String? = null,
)
