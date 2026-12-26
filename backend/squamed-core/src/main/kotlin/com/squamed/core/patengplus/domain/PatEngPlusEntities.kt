package com.squamed.core.patengplus.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "abha_session", schema = "patengplus")
class PatEngPlusAbhaSession(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "abha_address", length = 100)
  var abhaAddress: String? = null,
  @Column(name = "session_type", nullable = false, length = 20)
  var sessionType: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "INITIATED",
  @Column(name = "initiated_at", nullable = false)
  var initiatedAt: Instant = Instant.now(),
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "whatsapp_message", schema = "patengplus")
class PatEngPlusWhatsappMessage(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "phone", nullable = false, length = 20)
  var phone: String,
  @Column(name = "template_code", length = 80)
  var templateCode: String? = null,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "body", columnDefinition = "text")
  var body: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "sent_at")
  var sentAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ivr_call", schema = "patengplus")
class PatEngPlusIvrCall(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "phone", nullable = false, length = 20)
  var phone: String,
  @Column(name = "call_type", nullable = false, length = 20)
  var callType: String,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "called_at")
  var calledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "upi_payment_link", schema = "patengplus")
class PatEngPlusUpiPaymentLink(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "invoice_ref", length = 120)
  var invoiceRef: String? = null,
  @Column(name = "amount_inr", nullable = false, precision = 14, scale = 2)
  var amountInr: BigDecimal,
  @Column(name = "link_ref", length = 120)
  var linkRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "CREATED",
  @Column(name = "paid_at")
  var paidAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "pass_gate_scan", schema = "patengplus")
class PatEngPlusPassGateScan(
  hospitalId: UUID,
  @Column(name = "pass_code", nullable = false, length = 80)
  var passCode: String,
  @Column(name = "gate", nullable = false, length = 80)
  var gate: String,
  @Column(name = "scan_result", nullable = false, length = 20)
  var scanResult: String = "ALLOWED",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SCANNED",
  @Column(name = "scanned_at", nullable = false)
  var scannedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "education_content", schema = "patengplus")
class PatEngPlusEducationContent(
  hospitalId: UUID,
  @Column(name = "topic", nullable = false, length = 200)
  var topic: String,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "content", columnDefinition = "text")
  var content: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "published_at")
  var publishedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "education_delivery", schema = "patengplus")
class PatEngPlusEducationDelivery(
  hospitalId: UUID,
  @Column(name = "content_id")
  var contentId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "channel", nullable = false, length = 20)
  var channel: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SENT",
  @Column(name = "delivered_at")
  var deliveredAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "queue_wait_update", schema = "patengplus")
class PatEngPlusQueueWaitUpdate(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "token_no", length = 40)
  var tokenNo: String? = null,
  @Column(name = "department", nullable = false, length = 120)
  var department: String,
  @Column(name = "estimated_wait_minutes", nullable = false)
  var estimatedWaitMinutes: Int,
  @Column(name = "channel", nullable = false, length = 20)
  var channel: String = "DISPLAY",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "notified_at")
  var notifiedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "feedback_entry", schema = "patengplus")
class PatEngPlusFeedbackEntry(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "rating", nullable = false)
  var rating: Int,
  @Column(name = "comments", columnDefinition = "text")
  var comments: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "home_care_order", schema = "patengplus")
class PatEngPlusHomeCareOrder(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "service_type", nullable = false, length = 120)
  var serviceType: String,
  @Column(name = "address", columnDefinition = "text")
  var address: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "assigned_to")
  var assignedTo: UUID? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
