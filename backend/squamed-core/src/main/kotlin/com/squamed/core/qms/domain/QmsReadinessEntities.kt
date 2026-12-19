package com.squamed.core.qms.domain

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "capa_action", schema = "qms")
class CapaAction(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "capa_id", nullable = false) var capaId: UUID,
  @Column(name = "description", nullable = false, length = 600) var description: String,
  @Column(name = "owner", length = 160) var owner: String? = null,
  @Column(name = "due_on") var dueOn: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "OPEN",
  @Column(name = "completed_at") var completedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "nabh_indicator", schema = "qms")
class NabhIndicator(
  @Column(name = "code", nullable = false, length = 60) var code: String,
  @Column(name = "name", nullable = false, length = 255) var name: String,
  @Column(name = "category", nullable = false, length = 80) var category: String,
  @Column(name = "unit", nullable = false, length = 30) var unit: String = "%",
  @Column(name = "target", nullable = false) var target: BigDecimal = BigDecimal.ZERO,
  @Column(name = "frequency", nullable = false, length = 30) var frequency: String = "MONTHLY",
  @Column(name = "active", nullable = false) var active: Boolean = true,
) : BaseEntity()

@Entity
@Table(name = "audit_template", schema = "qms")
class AuditTemplate(
  @Column(name = "hospital_id") var hospitalId: UUID? = null,
  @Column(name = "code", nullable = false, length = 60) var code: String,
  @Column(name = "name", nullable = false, length = 255) var name: String,
  @Column(name = "standard", nullable = false, length = 60) var standard: String = "NABH",
  @Column(name = "template_version", nullable = false) var templateVersion: Int = 1,
  @Column(name = "active", nullable = false) var active: Boolean = true,
) : BaseEntity()

@Entity
@Table(name = "audit_template_item", schema = "qms")
class AuditTemplateItem(
  @Column(name = "template_id", nullable = false) var templateId: UUID,
  @Column(name = "section", length = 120) var section: String? = null,
  @Column(name = "item", nullable = false, length = 400) var item: String,
  @Column(name = "weight", nullable = false) var weight: Int = 1,
) : BaseEntity()

@Entity
@Table(name = "mock_audit", schema = "qms")
class MockAudit(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "template_id") var templateId: UUID? = null,
  @Column(name = "title", nullable = false, length = 255) var title: String,
  @Column(name = "standard", nullable = false, length = 60) var standard: String = "NABH",
  @Column(name = "scheduled_on", nullable = false) var scheduledOn: LocalDate = LocalDate.now(),
  @Column(name = "status", nullable = false, length = 20) var status: String = "PLANNED",
  @Column(name = "score") var score: Int? = null,
  @Column(name = "max_score") var maxScore: Int? = null,
  @Column(name = "findings", columnDefinition = "text") var findings: String? = null,
  @Column(name = "completed_at") var completedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "mock_audit_item", schema = "qms")
class MockAuditItem(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "mock_audit_id", nullable = false) var mockAuditId: UUID,
  @Column(name = "item", nullable = false, length = 400) var item: String,
  @Column(name = "section", length = 120) var section: String? = null,
  @Column(name = "compliant") var compliant: Boolean? = null,
  @Column(name = "score", nullable = false) var score: Int = 0,
  @Column(name = "finding", length = 800) var finding: String? = null,
  @Column(name = "action", length = 800) var action: String? = null,
) : BaseEntity()

@Entity
@Table(name = "sop_document", schema = "qms")
class SopDocument(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "code", nullable = false, length = 60) var code: String,
  @Column(name = "title", nullable = false, length = 255) var title: String,
  @Column(name = "category", length = 80) var category: String? = null,
  @Column(name = "doc_version", nullable = false) var docVersion: Int = 1,
  @Column(name = "status", nullable = false, length = 20) var status: String = "DRAFT",
  @Column(name = "effective_on") var effectiveOn: LocalDate? = null,
  @Column(name = "review_due_on") var reviewDueOn: LocalDate? = null,
  @Column(name = "owner", length = 160) var owner: String? = null,
  @Column(name = "body", columnDefinition = "text") var body: String? = null,
) : BaseEntity()

@Entity
@Table(name = "training_record", schema = "qms")
class TrainingRecord(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "staff_user_id") var staffUserId: UUID? = null,
  @Column(name = "staff_name", nullable = false, length = 200) var staffName: String,
  @Column(name = "topic", nullable = false, length = 255) var topic: String,
  @Column(name = "training_type", nullable = false, length = 60) var trainingType: String = "INDUCTION",
  @Column(name = "completed_on", nullable = false) var completedOn: LocalDate = LocalDate.now(),
  @Column(name = "valid_until") var validUntil: LocalDate? = null,
  @Column(name = "score", precision = 5, scale = 2) var score: BigDecimal? = null,
  @Column(name = "trainer", length = 200) var trainer: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "COMPLETED",
) : BaseEntity()

@Entity
@Table(name = "clinical_audit", schema = "qms")
class ClinicalAudit(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "title", nullable = false, length = 255) var title: String,
  @Column(name = "audit_type", nullable = false, length = 30) var auditType: String = "CLINICAL",
  @Column(name = "department", length = 160) var department: String? = null,
  @Column(name = "period", length = 30) var period: String? = null,
  @Column(name = "cases_reviewed", nullable = false) var casesReviewed: Int = 0,
  @Column(name = "cases_compliant", nullable = false) var casesCompliant: Int = 0,
  @Column(name = "findings", columnDefinition = "text") var findings: String? = null,
  @Column(name = "recommendations", columnDefinition = "text") var recommendations: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "OPEN",
  @Column(name = "reviewed_on", nullable = false) var reviewedOn: LocalDate = LocalDate.now(),
) : BaseEntity()

@Entity
@Table(name = "regulatory_pack", schema = "qms")
class RegulatoryPack(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "pack_type", nullable = false, length = 60) var packType: String,
  @Column(name = "title", nullable = false, length = 255) var title: String,
  @Column(name = "period_from") var periodFrom: LocalDate? = null,
  @Column(name = "period_to") var periodTo: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "DRAFT",
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "content", columnDefinition = "jsonb", nullable = false) var content: JsonNode,
  @Column(name = "generated_at", nullable = false) var generatedAt: Instant = Instant.now(),
  @Column(name = "submitted_at") var submittedAt: Instant? = null,
  @Column(name = "reference_no", length = 120) var referenceNo: String? = null,
  @Column(name = "notes", length = 600) var notes: String? = null,
) : BaseEntity()
