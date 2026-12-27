package com.squamed.core.billingcounter.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "counter_bill", schema = "billingcounter")
class BillingCounterBill(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "visit_ref", length = 120)
  var visitRef: String? = null,
  @Column(name = "gross_inr", nullable = false, precision = 14, scale = 2)
  var grossInr: BigDecimal,
  @Column(name = "discount_inr", nullable = false, precision = 14, scale = 2)
  var discountInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "net_inr", nullable = false, precision = 14, scale = 2)
  var netInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "split_payment", schema = "billingcounter")
class BillingCounterSplitPayment(
  hospitalId: UUID,
  @Column(name = "bill_id")
  var billId: UUID? = null,
  @Column(name = "cash_inr", nullable = false, precision = 14, scale = 2)
  var cashInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "upi_inr", nullable = false, precision = 14, scale = 2)
  var upiInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "card_inr", nullable = false, precision = 14, scale = 2)
  var cardInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total_paid_inr", nullable = false, precision = 14, scale = 2)
  var totalPaidInr: BigDecimal,
  @Column(name = "receipt_ref", length = 120)
  var receiptRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPLETED",
  @Column(name = "paid_at")
  var paidAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "counter_estimate", schema = "billingcounter")
class BillingCounterEstimate(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "package_name", length = 200)
  var packageName: String? = null,
  @Column(name = "estimated_inr", nullable = false, precision = 14, scale = 2)
  var estimatedInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ISSUED",
  @Column(name = "valid_until")
  var validUntil: LocalDate? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "refund_waiver_request", schema = "billingcounter")
class BillingCounterRefundWaiverRequest(
  hospitalId: UUID,
  @Column(name = "bill_id")
  var billId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "request_type", nullable = false, length = 20)
  var requestType: String,
  @Column(name = "amount_inr", nullable = false, precision = 14, scale = 2)
  var amountInr: BigDecimal,
  @Column(name = "reason", columnDefinition = "text")
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "cash_handover", schema = "billingcounter")
class BillingCounterCashHandover(
  hospitalId: UUID,
  @Column(name = "cashier_name", nullable = false, length = 160)
  var cashierName: String,
  @Column(name = "shift_code", nullable = false, length = 40)
  var shiftCode: String,
  @Column(name = "expected_cash_inr", nullable = false, precision = 14, scale = 2)
  var expectedCashInr: BigDecimal,
  @Column(name = "counted_cash_inr", precision = 14, scale = 2)
  var countedCashInr: BigDecimal? = null,
  @Column(name = "variance_inr", precision = 14, scale = 2)
  var varianceInr: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "counter_print", schema = "billingcounter")
class BillingCounterPrint(
  hospitalId: UUID,
  @Column(name = "bill_id")
  var billId: UUID? = null,
  @Column(name = "print_type", nullable = false, length = 20)
  var printType: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "printed_at")
  var printedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
