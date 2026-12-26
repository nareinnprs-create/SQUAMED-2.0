package com.squamed.core.localeplus.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "locale_registry", schema = "localeplus")
class LocalePlusLocaleRegistry(
  hospitalId: UUID,
  @Column(name = "locale_code", nullable = false, length = 12)
  var localeCode: String,
  @Column(name = "language_name", nullable = false, length = 100)
  var languageName: String,
  @Column(name = "native_name", nullable = false, length = 100)
  var nativeName: String,
  @Column(name = "rtl", nullable = false)
  var rtl: Boolean = false,
  @Column(name = "coverage_pct", nullable = false, precision = 5, scale = 2)
  var coveragePct: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "translation_bundle", schema = "localeplus")
class LocalePlusTranslationBundle(
  hospitalId: UUID,
  @Column(name = "locale_code", nullable = false, length = 12)
  var localeCode: String,
  @Column(name = "namespace", nullable = false, length = 120)
  var namespace: String,
  @Column(name = "bundle_json", columnDefinition = "text")
  var bundleJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "a11y_rule", schema = "localeplus")
class LocalePlusA11yRule(
  hospitalId: UUID,
  @Column(name = "rule_code", nullable = false, length = 60)
  var ruleCode: String,
  @Column(name = "standard", nullable = false, length = 30)
  var standard: String = "WCAG_2_2",
  @Column(name = "description", columnDefinition = "text")
  var description: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "a11y_fix", schema = "localeplus")
class LocalePlusA11yFix(
  hospitalId: UUID,
  @Column(name = "page_ref", nullable = false, length = 200)
  var pageRef: String,
  @Column(name = "issue", columnDefinition = "text")
  var issue: String? = null,
  @Column(name = "fix_summary", columnDefinition = "text")
  var fixSummary: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "fixed_by")
  var fixedBy: UUID? = null,
  @Column(name = "fixed_at")
  var fixedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "low_literacy_asset", schema = "localeplus")
class LocalePlusLowLiteracyAsset(
  hospitalId: UUID,
  @Column(name = "topic", nullable = false, length = 160)
  var topic: String,
  @Column(name = "locale_code", nullable = false, length = 12)
  var localeCode: String,
  @Column(name = "icon_mode", nullable = false)
  var iconMode: Boolean = true,
  @Column(name = "audio_ref", length = 240)
  var audioRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "language_preference", schema = "localeplus")
class LocalePlusLanguagePreference(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "locale_code", nullable = false, length = 12)
  var localeCode: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)
