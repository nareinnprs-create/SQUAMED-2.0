package com.squamed.core.consent.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

/** Chunk-00 item 11 consent record: purpose-scoped, eSign-ready signature, withdrawal, expiry. */
@Entity
@Table(name = "consent", schema = "consents")
class Consent(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "purpose", nullable = false, length = 30)
  var purpose: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "granted",
  @Column(name = "scope")
  var scope: String? = null,
  /** eSign-ready capture: base64 signature payload (handwriting/image/hash of signed doc). */
  @Column(name = "signature_data", columnDefinition = "text")
  var signatureData: String? = null,
  @Column(name = "signed_by_name", length = 255)
  var signedByName: String? = null,
  @Column(name = "signed_at")
  var signedAt: Instant? = null,
  @Column(name = "expires_at")
  var expiresAt: Instant? = null,
  @Column(name = "withdrawn_at")
  var withdrawnAt: Instant? = null,
  @Column(name = "withdrawn_by")
  var withdrawnBy: UUID? = null,
  @Column(name = "encounter_id")
  var encounterId: UUID? = null,
  @Column(name = "consent_type", length = 30)
  var consentType: String? = null,
  @Column(name = "template_id")
  var templateId: UUID? = null,
  @Column(name = "template_version")
  var templateVersion: Int? = null,
  @Column(name = "language", nullable = false, length = 10)
  var language: String = "en",
  @Column(name = "witness_name", length = 255)
  var witnessName: String? = null,
  @Column(name = "witness_relation", length = 120)
  var witnessRelation: String? = null,
  @Column(name = "witness_signed_at")
  var witnessSignedAt: Instant? = null,
  @Column(name = "revoked_at")
  var revokedAt: Instant? = null,
  @Column(name = "revocation_reason", length = 400)
  var revocationReason: String? = null,
  @Column(name = "signature_method", length = 30)
  var signatureMethod: String? = null,
  @Column(name = "signature_hash", length = 128)
  var signatureHash: String? = null,
  @Column(name = "witness_id_type", length = 40)
  var witnessIdType: String? = null,
  @Column(name = "witness_id_number", length = 80)
  var witnessIdNumber: String? = null,
  @Column(name = "witness_photo_data", columnDefinition = "text")
  var witnessPhotoData: String? = null,
  @Column(name = "witness_photo_hash", length = 128)
  var witnessPhotoHash: String? = null,
  @Column(name = "statutory_form_code", length = 60)
  var statutoryFormCode: String? = null,
  @Column(name = "procedure_code", length = 60)
  var procedureCode: String? = null,
  @Column(name = "procedure_name", length = 200)
  var procedureName: String? = null,
  @Column(name = "print_count", nullable = false)
  var printCount: Int = 0,
  @Column(name = "last_printed_at")
  var lastPrintedAt: Instant? = null,
) : BaseEntity() {
  companion object {
    val PURPOSES: Set<String> = setOf("treatment", "data_sharing", "communications")
    val TYPES: Set<String> = setOf("procedure", "anesthesia", "blood", "telemedicine", "ai")

    /** Effective status: revocation/withdrawal wins, then expiry (derived at read time). */
    fun effectiveStatus(
      status: String,
      expiresAt: Instant?,
      withdrawnAt: Instant?,
      now: Instant,
      revokedAt: Instant? = null,
    ): String =
      when {
        status == "revoked" || revokedAt != null -> "revoked"
        status == "withdrawn" || withdrawnAt != null -> "withdrawn"
        expiresAt != null && !expiresAt.isAfter(now) -> "expired"
        else -> status
      }
  }
}
