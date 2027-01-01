package com.squamed.core.contenti18n.repository

import com.squamed.core.contenti18n.domain.ContentI18nExport
import com.squamed.core.contenti18n.domain.ContentI18nGlossary
import com.squamed.core.contenti18n.domain.ContentI18nLocalePack
import com.squamed.core.contenti18n.domain.ContentI18nPhrase
import com.squamed.core.contenti18n.domain.ContentI18nReview
import com.squamed.core.contenti18n.domain.ContentI18nTranslation
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ContentI18nPhraseRepository : JpaRepository<ContentI18nPhrase, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ContentI18nPhrase>

  fun findByHospitalIdAndPhraseKey(
    hospitalId: UUID,
    phraseKey: String,
  ): ContentI18nPhrase?

  fun findFirstByHospitalIdAndSourceText(
    hospitalId: UUID,
    sourceText: String,
  ): ContentI18nPhrase?

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ContentI18nPhrase?
}

interface ContentI18nTranslationRepository : JpaRepository<ContentI18nTranslation, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ContentI18nTranslation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ContentI18nTranslation?

  fun findByHospitalIdAndPhraseIdAndLocaleCode(
    hospitalId: UUID,
    phraseId: UUID,
    localeCode: String,
  ): ContentI18nTranslation?
}

interface ContentI18nLocalePackRepository : JpaRepository<ContentI18nLocalePack, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ContentI18nLocalePack>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ContentI18nLocalePack?

  fun findByHospitalIdAndLocaleCodeAndCategory(
    hospitalId: UUID,
    localeCode: String,
    category: String,
  ): ContentI18nLocalePack?
}

interface ContentI18nReviewRepository : JpaRepository<ContentI18nReview, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ContentI18nReview>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ContentI18nReview?
}

interface ContentI18nGlossaryRepository : JpaRepository<ContentI18nGlossary, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ContentI18nGlossary>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ContentI18nGlossary?
}

interface ContentI18nExportRepository : JpaRepository<ContentI18nExport, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ContentI18nExport>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ContentI18nExport?
}
