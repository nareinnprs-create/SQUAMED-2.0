package com.squamed.core.contenti18n.api

import com.squamed.core.contenti18n.domain.ContentI18nExport
import com.squamed.core.contenti18n.domain.ContentI18nGlossary
import com.squamed.core.contenti18n.domain.ContentI18nLocalePack
import com.squamed.core.contenti18n.domain.ContentI18nPhrase
import com.squamed.core.contenti18n.domain.ContentI18nReview
import com.squamed.core.contenti18n.domain.ContentI18nTranslation
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class ContentI18nPhraseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val phraseKey: String,
  val category: String,
  val sourceText: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ContentI18nPhrase) =
      ContentI18nPhraseDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        phraseKey = entity.phraseKey,
        category = entity.category,
        sourceText = entity.sourceText,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ContentI18nPhraseRequest(
  val phraseKey: String? = null,
  val category: String? = null,
  val sourceText: String? = null,
  val status: String? = null,
)

data class ContentI18nPhraseStatusRequest(
  val status: String? = null,
)

data class ContentI18nTranslationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val phraseId: UUID?,
  val localeCode: String,
  val translatedText: String,
  val status: String,
  val translatedBy: UUID?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ContentI18nTranslation) =
      ContentI18nTranslationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        phraseId = entity.phraseId,
        localeCode = entity.localeCode,
        translatedText = entity.translatedText,
        status = entity.status,
        translatedBy = entity.translatedBy,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ContentI18nTranslationRequest(
  val phraseId: UUID? = null,
  val localeCode: String? = null,
  val translatedText: String? = null,
  val status: String? = null,
  val translatedBy: UUID? = null,
)

data class ContentI18nTranslationStatusRequest(
  val status: String? = null,
  val translatedBy: UUID? = null,
)

data class ContentI18nLocalePackDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val localeCode: String,
  val category: String,
  val coveragePct: BigDecimal,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ContentI18nLocalePack) =
      ContentI18nLocalePackDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        localeCode = entity.localeCode,
        category = entity.category,
        coveragePct = entity.coveragePct,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ContentI18nLocalePackRequest(
  val localeCode: String? = null,
  val category: String? = null,
  val coveragePct: BigDecimal? = null,
  val status: String? = null,
)

data class ContentI18nLocalePackStatusRequest(
  val status: String? = null,
  val coveragePct: BigDecimal? = null,
)

data class ContentI18nReviewDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val phraseId: UUID?,
  val localeCode: String,
  val reviewerName: String?,
  val status: String,
  val reviewedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ContentI18nReview) =
      ContentI18nReviewDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        phraseId = entity.phraseId,
        localeCode = entity.localeCode,
        reviewerName = entity.reviewerName,
        status = entity.status,
        reviewedAt = entity.reviewedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ContentI18nReviewRequest(
  val phraseId: UUID? = null,
  val localeCode: String? = null,
  val reviewerName: String? = null,
  val status: String? = null,
)

data class ContentI18nReviewStatusRequest(
  val status: String? = null,
  val reviewerName: String? = null,
)

data class ContentI18nGlossaryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val term: String,
  val definition: String?,
  val localeCode: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ContentI18nGlossary) =
      ContentI18nGlossaryDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        term = entity.term,
        definition = entity.definition,
        localeCode = entity.localeCode,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ContentI18nGlossaryRequest(
  val term: String? = null,
  val definition: String? = null,
  val localeCode: String? = null,
  val status: String? = null,
)

data class ContentI18nGlossaryStatusRequest(
  val status: String? = null,
)

data class ContentI18nExportDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val localeCode: String,
  val format: String,
  val status: String,
  val fileRef: String?,
  val exportedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ContentI18nExport) =
      ContentI18nExportDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        localeCode = entity.localeCode,
        format = entity.format,
        status = entity.status,
        fileRef = entity.fileRef,
        exportedAt = entity.exportedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ContentI18nExportRequest(
  val localeCode: String? = null,
  val format: String? = null,
  val status: String? = null,
)

data class ContentI18nExportStatusRequest(
  val status: String? = null,
  val fileRef: String? = null,
  val exportedAt: Instant? = null,
)

data class ContentI18nBundleEntryDto(
  val phraseKey: String,
  val category: String,
  val localeCode: String,
  val sourceText: String,
  val translatedText: String,
  val translated: Boolean,
)
