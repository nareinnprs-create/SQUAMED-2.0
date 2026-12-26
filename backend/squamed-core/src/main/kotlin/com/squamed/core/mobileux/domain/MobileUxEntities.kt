package com.squamed.core.mobileux.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "pwa_config", schema = "mobileux")
class MobileUxPwaConfig(
  hospitalId: UUID,
  @Column(name = "app_name", nullable = false, length = 160)
  var appName: String,
  @Column(name = "theme_color", length = 20)
  var themeColor: String? = null,
  @Column(name = "manifest_url", length = 300)
  var manifestUrl: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "push_token", schema = "mobileux")
class MobileUxPushToken(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "platform", nullable = false, length = 20)
  var platform: String,
  @Column(name = "token_ref", length = 240)
  var tokenRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "mobile_session", schema = "mobileux")
class MobileUxMobileSession(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "device_info", length = 240)
  var deviceInfo: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "started_at", nullable = false)
  var startedAt: Instant = Instant.now(),
  @Column(name = "ended_at")
  var endedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "offline_sync_batch", schema = "mobileux")
class MobileUxOfflineSyncBatch(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "device_id", length = 120)
  var deviceId: String? = null,
  @Column(name = "record_count", nullable = false)
  var recordCount: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "synced_at")
  var syncedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "offline_conflict", schema = "mobileux")
class MobileUxOfflineConflict(
  hospitalId: UUID,
  @Column(name = "batch_id")
  var batchId: UUID? = null,
  @Column(name = "entity_ref", nullable = false, length = 200)
  var entityRef: String,
  @Column(name = "resolution", length = 300)
  var resolution: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "resolved_by")
  var resolvedBy: UUID? = null,
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "locale_pack", schema = "mobileux")
class MobileUxLocalePack(
  hospitalId: UUID,
  @Column(name = "locale_code", nullable = false, length = 12)
  var localeCode: String,
  @Column(name = "language_name", nullable = false, length = 100)
  var languageName: String,
  @Column(name = "coverage_pct", nullable = false, precision = 5, scale = 2)
  var coveragePct: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "translation_entry", schema = "mobileux")
class MobileUxTranslationEntry(
  hospitalId: UUID,
  @Column(name = "locale_code", nullable = false, length = 12)
  var localeCode: String,
  @Column(name = "phrase_key", nullable = false, length = 200)
  var phraseKey: String,
  @Column(name = "translated_text", columnDefinition = "text")
  var translatedText: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "accessibility_audit", schema = "mobileux")
class MobileUxAccessibilityAudit(
  hospitalId: UUID,
  @Column(name = "standard", nullable = false, length = 20)
  var standard: String = "WCAG_2_2",
  @Column(name = "page_ref", length = 200)
  var pageRef: String? = null,
  @Column(name = "violations", nullable = false)
  var violations: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "audited_at")
  var auditedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "low_literacy_content", schema = "mobileux")
class MobileUxLowLiteracyContent(
  hospitalId: UUID,
  @Column(name = "topic", nullable = false, length = 200)
  var topic: String,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String,
  @Column(name = "icon_mode", nullable = false)
  var iconMode: Boolean = true,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "deep_link", schema = "mobileux")
class MobileUxDeepLink(
  hospitalId: UUID,
  @Column(name = "link_code", nullable = false, length = 80)
  var linkCode: String,
  @Column(name = "target_path", nullable = false, length = 300)
  var targetPath: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)
