package com.squamed.core.patient.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

/** M22: front-desk visitor/attendant pass with time-bound validity and a scannable QR token. */
@Entity
@Table(name = "visitor_pass", schema = "patient")
class VisitorPass(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "visit_id") var visitId: UUID? = null,
  @Column(name = "pass_number", nullable = false, length = 30) var passNumber: String,
  @Column(name = "visitor_name", nullable = false, length = 120) var visitorName: String,
  @Column(name = "relation", nullable = false, length = 30) var relation: String = "attendant",
  @Column(name = "phone", length = 30) var phone: String? = null,
  @Column(name = "id_reference", length = 60) var idReference: String? = null,
  @Column(name = "purpose", length = 200) var purpose: String? = null,
  @Column(name = "host_name", length = 160) var hostName: String? = null,
  @Column(name = "qr_token", nullable = false, length = 80) var qrToken: String,
  @Column(name = "status", nullable = false, length = 20) var status: String = "active",
  @Column(name = "valid_from", nullable = false) var validFrom: Instant = Instant.now(),
  @Column(name = "valid_until") var validUntil: Instant? = null,
  @Column(name = "issued_by") var issuedBy: UUID? = null,
  @Column(name = "returned_at") var returnedAt: Instant? = null,
  @Column(name = "revoked_at") var revokedAt: Instant? = null,
  @Column(name = "revoke_reason", length = 300) var revokeReason: String? = null,
) : BaseEntity()
