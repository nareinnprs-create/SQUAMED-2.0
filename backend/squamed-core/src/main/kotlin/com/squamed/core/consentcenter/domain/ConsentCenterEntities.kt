package com.squamed.core.consentcenter.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EntityListeners
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.hibernate.annotations.UuidGenerator
import org.springframework.data.annotation.CreatedBy
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.LastModifiedBy
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "consent_template", schema = "consentcenter")
@EntityListeners(AuditingEntityListener::class)
class ConsentCenterTemplate(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "template_code", nullable = false, length = 60)
  var templateCode: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "procedure_or_purpose", length = 200)
  var procedureOrPurpose: String? = null,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "body", columnDefinition = "text")
  var body: String? = null,
  // DB column `version` stores the human template version (e.g. "v2"), not the optimistic-lock counter.
  @Column(name = "version", length = 40)
  var templateVersion: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) {
  @Id
  @GeneratedValue
  @UuidGenerator
  @Column(name = "id", updatable = false, nullable = false)
  var id: UUID? = null

  @CreatedDate
  @Column(name = "created_at", nullable = false, updatable = false)
  var createdAt: Instant? = null

  @LastModifiedDate
  @Column(name = "updated_at", nullable = false)
  var updatedAt: Instant? = null

  @CreatedBy
  @Column(name = "created_by", updatable = false)
  var createdBy: UUID? = null

  @LastModifiedBy
  @Column(name = "updated_by")
  var updatedBy: UUID? = null
}

@Entity
@Table(name = "consent_record", schema = "consentcenter")
class ConsentCenterRecord(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "template_id")
  var templateId: UUID? = null,
  @Column(name = "consent_type", nullable = false, length = 30)
  var consentType: String,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "signed_by", length = 200)
  var signedBy: String? = null,
  @Column(name = "relationship", nullable = false, length = 20)
  var relationship: String = "SELF",
  @Column(name = "witness_name", length = 160)
  var witnessName: String? = null,
  @Column(name = "interpreter_name", length = 160)
  var interpreterName: String? = null,
  @Column(name = "signed_at")
  var signedAt: Instant? = null,
  @Column(name = "expires_at")
  var expiresAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "consent_evidence", schema = "consentcenter")
class ConsentCenterEvidence(
  hospitalId: UUID,
  @Column(name = "consent_id")
  var consentId: UUID? = null,
  @Column(name = "evidence_type", nullable = false, length = 20)
  var evidenceType: String,
  @Column(name = "evidence_ref", length = 240)
  var evidenceRef: String? = null,
  @Column(name = "otp_code", length = 20)
  var otpCode: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "CAPTURED",
  @Column(name = "captured_at", nullable = false)
  var capturedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "consent_withdrawal", schema = "consentcenter")
class ConsentCenterWithdrawal(
  hospitalId: UUID,
  @Column(name = "consent_id")
  var consentId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "reason", columnDefinition = "text")
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "processed_by")
  var processedBy: UUID? = null,
  @Column(name = "processed_at")
  var processedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "consent_requirement", schema = "consentcenter")
class ConsentCenterRequirement(
  hospitalId: UUID,
  @Column(name = "procedure_or_purpose", nullable = false, length = 200)
  var procedureOrPurpose: String,
  @Column(name = "consent_type", nullable = false, length = 30)
  var consentType: String,
  @Column(name = "template_code", length = 60)
  var templateCode: String? = null,
  @Column(name = "mandatory", nullable = false)
  var mandatory: Boolean = true,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "consent_audit_log", schema = "consentcenter")
class ConsentCenterAuditLog(
  hospitalId: UUID,
  @Column(name = "consent_id")
  var consentId: UUID? = null,
  @Column(name = "action", nullable = false, length = 60)
  var action: String,
  @Column(name = "actor_id")
  var actorId: UUID? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
