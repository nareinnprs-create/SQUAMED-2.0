package com.squamed.core.dpdp.service

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** H1: versioned DPDP privacy notice per purpose and language. */
@Entity
@Table(name = "notice", schema = "dpdp")
class DpdpNotice(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "code", nullable = false, length = 60)
  var code: String,
  @Column(name = "notice_version", nullable = false)
  var noticeVersion: Int = 1,
  @Column(name = "title", nullable = false, length = 255)
  var title: String,
  @Column(name = "purpose", nullable = false, length = 200)
  var purpose: String,
  @Column(name = "language", nullable = false, length = 10)
  var language: String = "en",
  @Column(name = "content", nullable = false, columnDefinition = "text")
  var content: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "effective_from")
  var effectiveFrom: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "notice_acknowledgement", schema = "dpdp")
class DpdpNoticeAcknowledgement(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "notice_id", nullable = false)
  var noticeId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "channel", nullable = false, length = 30)
  var channel: String = "in_person",
  @Column(name = "acknowledged_at", nullable = false)
  var acknowledgedAt: Instant = Instant.now(),
) : BaseEntity()

@Entity
@Table(name = "breach_notification", schema = "dpdp")
class DpdpBreach(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "reference_no", nullable = false, length = 60)
  var referenceNo: String,
  @Column(name = "title", nullable = false, length = 255)
  var title: String,
  @Column(name = "description", columnDefinition = "text")
  var description: String? = null,
  @Column(name = "occurred_at")
  var occurredAt: Instant? = null,
  @Column(name = "discovered_at", nullable = false)
  var discoveredAt: Instant = Instant.now(),
  @Column(name = "affected_count", nullable = false)
  var affectedCount: Int = 0,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String = "MEDIUM",
  @Column(name = "status", nullable = false, length = 30)
  var status: String = "IDENTIFIED",
  @Column(name = "notified_authority_at")
  var notifiedAuthorityAt: Instant? = null,
  @Column(name = "notified_principals_at")
  var notifiedPrincipalsAt: Instant? = null,
  @Column(name = "remediation", length = 1000)
  var remediation: String? = null,
  @Column(name = "dpo_name", length = 200)
  var dpoName: String? = null,
  @Column(name = "dpo_email", length = 200)
  var dpoEmail: String? = null,
  @Column(name = "dpo_contact", length = 120)
  var dpoContact: String? = null,
  @Column(name = "escalated_to_dpo_at")
  var escalatedToDpoAt: Instant? = null,
  @Column(name = "escalation_level", nullable = false, length = 30)
  var escalationLevel: String = "NONE",
  @Column(name = "due_to_authority_at")
  var dueToAuthorityAt: Instant? = null,
  @Column(name = "due_to_principals_at")
  var dueToPrincipalsAt: Instant? = null,
  @Column(name = "notified_authority_ref", length = 120)
  var notifiedAuthorityRef: String? = null,
  @Column(name = "notified_principals_count", nullable = false)
  var notifiedPrincipalsCount: Int = 0,
  @Column(name = "root_cause", columnDefinition = "text")
  var rootCause: String? = null,
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "retention_rule", schema = "dpdp")
class DpdpRetentionRule(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "record_type", nullable = false, length = 120)
  var recordType: String,
  @Column(name = "retention_months", nullable = false)
  var retentionMonths: Int,
  @Column(name = "legal_basis", length = 300)
  var legalBasis: String? = null,
  @Column(name = "disposition", nullable = false, length = 200)
  var disposition: String = "ANONYMIZE",
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "dpia", schema = "dpdp")
class DpdpDpia(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "title", nullable = false, length = 255)
  var title: String,
  @Column(name = "processing_purpose", nullable = false, length = 300)
  var processingPurpose: String,
  @Column(name = "data_categories", length = 400)
  var dataCategories: String? = null,
  @Column(name = "risk_level", nullable = false, length = 20)
  var riskLevel: String = "MEDIUM",
  @Column(name = "mitigations", columnDefinition = "text")
  var mitigations: String? = null,
  @Column(name = "owner", length = 160)
  var owner: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "review_due_on")
  var reviewDueOn: LocalDate? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : BaseEntity()
