package com.squamed.core.clincontent.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "clinical_guideline", schema = "clincontent")
class ClinContentGuideline(
  hospitalId: UUID,
  @Column(name = "guideline_code", nullable = false, length = 80)
  var guidelineCode: String,
  @Column(name = "title", nullable = false, length = 240)
  var title: String,
  @Column(name = "source_authority", length = 160)
  var sourceAuthority: String? = null,
  @Column(name = "specialty", length = 120)
  var specialty: String? = null,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "summary", columnDefinition = "text")
  var summary: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "order_pack", schema = "clincontent")
class ClinContentOrderPack(
  hospitalId: UUID,
  @Column(name = "pack_code", nullable = false, length = 80)
  var packCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "specialty", length = 120)
  var specialty: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "order_pack_item", schema = "clincontent")
class ClinContentOrderPackItem(
  hospitalId: UUID,
  @Column(name = "pack_id")
  var packId: UUID? = null,
  @Column(name = "order_type", nullable = false, length = 40)
  var orderType: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "dose", length = 120)
  var dose: String? = null,
  @Column(name = "route", length = 80)
  var route: String? = null,
  @Column(name = "frequency", length = 80)
  var frequency: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "note_template_library", schema = "clincontent")
class ClinContentNoteTemplate(
  hospitalId: UUID,
  @Column(name = "template_code", nullable = false, length = 80)
  var templateCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "specialty", length = 120)
  var specialty: String? = null,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "body", columnDefinition = "text")
  var body: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "discharge_template", schema = "clincontent")
class ClinContentDischargeTemplate(
  hospitalId: UUID,
  @Column(name = "template_code", nullable = false, length = 80)
  var templateCode: String,
  @Column(name = "title", nullable = false, length = 240)
  var title: String,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "body", columnDefinition = "text")
  var body: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "patient_education_asset", schema = "clincontent")
class ClinContentPatientEducationAsset(
  hospitalId: UUID,
  @Column(name = "asset_code", nullable = false, length = 80)
  var assetCode: String,
  @Column(name = "title", nullable = false, length = 240)
  var title: String,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "content", columnDefinition = "text")
  var content: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "content_translation", schema = "clincontent")
class ClinContentTranslation(
  hospitalId: UUID,
  @Column(name = "content_type", nullable = false, length = 40)
  var contentType: String,
  @Column(name = "content_code", nullable = false, length = 80)
  var contentCode: String,
  @Column(name = "locale_code", nullable = false, length = 12)
  var localeCode: String,
  @Column(name = "translated_text", columnDefinition = "text")
  var translatedText: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "content_approval", schema = "clincontent")
class ClinContentApproval(
  hospitalId: UUID,
  @Column(name = "content_type", nullable = false, length = 40)
  var contentType: String,
  @Column(name = "content_code", nullable = false, length = 80)
  var contentCode: String,
  @Column(name = "content_version", length = 40)
  var contentVersion: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
