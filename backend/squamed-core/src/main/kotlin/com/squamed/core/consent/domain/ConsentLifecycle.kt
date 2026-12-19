package com.squamed.core.consent.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

/** G8: versioned, multilingual consent template (procedure / anesthesia / blood / telemedicine / AI). */
@Entity
@Table(name = "consent_template", schema = "consents")
class ConsentTemplate(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "code", nullable = false, length = 60)
  var code: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "consent_type", nullable = false, length = 30)
  var consentType: String,
  @Column(name = "template_version", nullable = false)
  var templateVersion: Int = 1,
  @Column(name = "language", nullable = false, length = 10)
  var language: String = "en",
  @Column(name = "title", nullable = false, length = 255)
  var title: String,
  @Column(name = "body", nullable = false, columnDefinition = "text")
  var body: String,
  @Column(name = "requires_witness", nullable = false)
  var requiresWitness: Boolean = false,
  @Column(name = "requires_signature", nullable = false)
  var requiresSignature: Boolean = true,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
  @Column(name = "statutory_form_code", length = 60)
  var statutoryFormCode: String? = null,
) : BaseEntity()

/** G8: immutable audit trail of consent lifecycle transitions (created / signed / witnessed / revoked / expired). */
@Entity
@Table(name = "consent_history", schema = "consents")
class ConsentHistory(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "consent_id", nullable = false)
  var consentId: UUID,
  @Column(name = "version_no", nullable = false)
  var versionNo: Int,
  @Column(name = "event_type", nullable = false, length = 30)
  var eventType: String,
  @Column(name = "status", length = 20)
  var status: String? = null,
  @Column(name = "language", length = 10)
  var language: String? = null,
  @Column(name = "scope", columnDefinition = "text")
  var scope: String? = null,
  @Column(name = "signature_hash", length = 128)
  var signatureHash: String? = null,
  @Column(name = "witness_name", length = 255)
  var witnessName: String? = null,
  @Column(name = "note", length = 400)
  var note: String? = null,
  @Column(name = "actor_id")
  var actorId: UUID? = null,
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
) : BaseEntity()
