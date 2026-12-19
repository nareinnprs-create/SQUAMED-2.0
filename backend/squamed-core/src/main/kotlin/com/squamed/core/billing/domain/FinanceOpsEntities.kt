package com.squamed.core.billing.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// V273: payout payment records (bank/UPI/cheque) for consultant payouts.
@Entity
@Table(name = "doctor_payout_payment", schema = "billing")
class DoctorPayoutPayment(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "payout_id", nullable = false)
  var payoutId: UUID,
  @Column(name = "amount_qar", nullable = false, precision = 12, scale = 2)
  var amountInr: BigDecimal,
  @Column(name = "method", nullable = false, length = 30)
  var method: String = "bank",
  @Column(name = "reference", length = 120)
  var reference: String? = null,
  @Column(name = "paid_on", nullable = false)
  var paidOn: LocalDate = LocalDate.now(),
  @Column(name = "note", length = 400)
  var note: String? = null,
  @Column(name = "paid_by")
  var paidBy: UUID? = null,
) : BaseEntity()

// V273: manual patient credit ledger entries (derived entries come from invoices/payments/refunds/credit notes/deposits).
@Entity
@Table(name = "patient_credit_entry", schema = "billing")
class PatientCreditEntry(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "entry_type", nullable = false, length = 20)
  var entryType: String,
  @Column(name = "source_type", nullable = false, length = 30)
  var sourceType: String = "MANUAL",
  @Column(name = "source_id")
  var sourceId: UUID? = null,
  @Column(name = "invoice_id")
  var invoiceId: UUID? = null,
  @Column(name = "amount_qar", nullable = false, precision = 12, scale = 2)
  var amountInr: BigDecimal,
  @Column(name = "reason", nullable = false, length = 400)
  var reason: String,
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
) : BaseEntity()

// V273: patient collection follow-up worklist.
@Entity
@Table(name = "credit_follow_up", schema = "billing")
class CreditFollowUp(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "invoice_id")
  var invoiceId: UUID? = null,
  @Column(name = "owner_id")
  var ownerId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "promised_amount_qar", precision = 12, scale = 2)
  var promisedAmountInr: BigDecimal? = null,
  @Column(name = "promised_date")
  var promisedDate: LocalDate? = null,
  @Column(name = "next_follow_up_date")
  var nextFollowUpDate: LocalDate? = null,
  @Column(name = "last_contact_at")
  var lastContactAt: Instant? = null,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
  @Column(name = "resolution_note", length = 400)
  var resolutionNote: String? = null,
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
) : BaseEntity()

// V273: patient collection reminder queue (SMS/WhatsApp/call/email/letter).
@Entity
@Table(name = "collection_reminder", schema = "billing")
class CollectionReminder(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "invoice_id")
  var invoiceId: UUID? = null,
  @Column(name = "channel", nullable = false, length = 20)
  var channel: String = "SMS",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "due_date")
  var dueDate: LocalDate? = null,
  @Column(name = "amount_due_qar", precision = 12, scale = 2)
  var amountDueInr: BigDecimal? = null,
  @Column(name = "message", nullable = false, length = 500)
  var message: String,
  @Column(name = "sent_at")
  var sentAt: Instant? = null,
  @Column(name = "sent_by")
  var sentBy: UUID? = null,
) : BaseEntity()
