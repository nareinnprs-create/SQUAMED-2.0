package com.squamed.core.contenti18n.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "content_phrase", schema = "contenti18n")
class ContentI18nPhrase(
  hospitalId: UUID,
  @Column(name = "phrase_key", nullable = false, length = 160)
  var phraseKey: String,
  @Column(name = "category", nullable = false, length = 30)
  var category: String,
  @Column(name = "source_text", nullable = false, columnDefinition = "text")
  var sourceText: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "content_translation", schema = "contenti18n")
class ContentI18nTranslation(
  hospitalId: UUID,
  @Column(name = "phrase_id")
  var phraseId: UUID? = null,
  @Column(name = "locale_code", nullable = false, length = 12)
  var localeCode: String,
  @Column(name = "translated_text", nullable = false, columnDefinition = "text")
  var translatedText: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PUBLISHED",
  @Column(name = "translated_by")
  var translatedBy: UUID? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "content_locale_pack", schema = "contenti18n")
class ContentI18nLocalePack(
  hospitalId: UUID,
  @Column(name = "locale_code", nullable = false, length = 12)
  var localeCode: String,
  @Column(name = "category", nullable = false, length = 30)
  var category: String,
  @Column(name = "coverage_pct", nullable = false, precision = 5, scale = 2)
  var coveragePct: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "content_review", schema = "contenti18n")
class ContentI18nReview(
  hospitalId: UUID,
  @Column(name = "phrase_id")
  var phraseId: UUID? = null,
  @Column(name = "locale_code", nullable = false, length = 12)
  var localeCode: String,
  @Column(name = "reviewer_name", length = 160)
  var reviewerName: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "reviewed_at")
  var reviewedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "content_glossary", schema = "contenti18n")
class ContentI18nGlossary(
  hospitalId: UUID,
  @Column(name = "term", nullable = false, length = 160)
  var term: String,
  @Column(name = "definition", columnDefinition = "text")
  var definition: String? = null,
  @Column(name = "locale_code", nullable = false, length = 12)
  var localeCode: String = "en",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "content_export", schema = "contenti18n")
class ContentI18nExport(
  hospitalId: UUID,
  @Column(name = "locale_code", nullable = false, length = 12)
  var localeCode: String,
  @Column(name = "format", nullable = false, length = 20)
  var format: String = "JSON",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "file_ref", length = 240)
  var fileRef: String? = null,
  @Column(name = "exported_at")
  var exportedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
