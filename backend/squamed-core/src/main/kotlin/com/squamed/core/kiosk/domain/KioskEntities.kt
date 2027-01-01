package com.squamed.core.kiosk.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "payment_receipt", schema = "kiosk")
class KioskPaymentReceipt(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "invoice_id", nullable = false) var invoiceId: UUID,
  @Column(name = "payment_id", nullable = false) var paymentId: UUID,
  @Column(name = "amount_qar", nullable = false) var amountInr: BigDecimal,
  @Column(name = "method", nullable = false, length = 30) var method: String,
  @Column(name = "receipt_number", nullable = false, length = 40) var receiptNumber: String,
  @Column(name = "payment_reference", length = 120) var paymentReference: String? = null,
  @Column(name = "payment_status", nullable = false, length = 30) var paymentStatus: String = "completed",
) : BaseEntity()

@Entity
@Table(name = "report_collection", schema = "kiosk")
class KioskReportCollection(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "report_type", nullable = false, length = 10) var reportType: String,
  @Column(name = "report_id", nullable = false) var reportId: UUID,
  @Column(name = "receipt_number", nullable = false, length = 40) var receiptNumber: String,
  @Column(name = "collected_at", nullable = false) var collectedAt: Instant = Instant.now(),
) : BaseEntity()

@Entity
@Table(name = "campus", schema = "kiosk")
class KioskCampus(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "code", nullable = false, length = 40) var code: String,
  @Column(name = "name", nullable = false, length = 160) var name: String,
) : BaseEntity()

@Entity
@Table(name = "map_node", schema = "kiosk")
class KioskMapNode(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "campus_id", nullable = false) var campusId: UUID,
  @Column(name = "code", nullable = false, length = 40) var code: String,
  @Column(name = "name", nullable = false, length = 160) var name: String,
  @Column(name = "node_type", nullable = false, length = 30) var nodeType: String = "ROOM",
  @Column(name = "floor", length = 20) var floor: String? = null,
  @Column(name = "x") var x: BigDecimal? = null,
  @Column(name = "y") var y: BigDecimal? = null,
) : BaseEntity()

@Entity
@Table(name = "otp_challenge", schema = "kiosk")
class KioskOtpChallenge(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "identifier_type", nullable = false, length = 30) var identifierType: String,
  @Column(name = "otp_hash", nullable = false, length = 128) var otpHash: String,
  @Column(name = "otp_salt", nullable = false, length = 64) var otpSalt: String,
  @Column(name = "expires_at", nullable = false) var expiresAt: Instant,
  @Column(name = "attempts", nullable = false) var attempts: Int = 0,
  @Column(name = "max_attempts", nullable = false) var maxAttempts: Int = 5,
  @Column(name = "consumed_at") var consumedAt: Instant? = null,
  @Column(name = "verified_at") var verifiedAt: Instant? = null,
  @Column(name = "verification_token_hash", length = 128) var verificationTokenHash: String? = null,
  @Column(name = "verification_expires_at") var verificationExpiresAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "map_edge", schema = "kiosk")
class KioskMapEdge(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "campus_id", nullable = false) var campusId: UUID,
  @Column(name = "from_node_id", nullable = false) var fromNodeId: UUID,
  @Column(name = "to_node_id", nullable = false) var toNodeId: UUID,
  @Column(name = "distance_m", nullable = false) var distanceM: BigDecimal,
  @Column(name = "accessible", nullable = false) var accessible: Boolean = true,
  @Column(name = "bidirectional", nullable = false) var bidirectional: Boolean = true,
) : BaseEntity()
