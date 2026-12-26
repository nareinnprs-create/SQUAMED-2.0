package com.squamed.core.rcmdepth.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "patient_estimate", schema = "rcmdepth")
class RcmDepthPatientEstimate(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "package_name", length = 160)
  var packageName: String? = null,
  @Column(name = "estimated_amount_inr", nullable = false, precision = 14, scale = 2)
  var estimatedAmountInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ISSUED",
  @Column(name = "valid_until")
  var validUntil: LocalDate? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "cashier_shift", schema = "rcmdepth")
class RcmDepthCashierShift(
  hospitalId: UUID,
  @Column(name = "cashier_name", nullable = false, length = 160)
  var cashierName: String,
  @Column(name = "shift_code", nullable = false, length = 40)
  var shiftCode: String,
  @Column(name = "opening_cash_inr", nullable = false, precision = 14, scale = 2)
  var openingCashInr: BigDecimal,
  @Column(name = "closing_cash_inr", precision = 14, scale = 2)
  var closingCashInr: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "opened_at", nullable = false)
  var openedAt: Instant = Instant.now(),
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "refund_request", schema = "rcmdepth")
class RcmDepthRefundRequest(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "invoice_ref", length = 120)
  var invoiceRef: String? = null,
  @Column(name = "amount_inr", nullable = false, precision = 14, scale = 2)
  var amountInr: BigDecimal,
  @Column(name = "reason", length = 600)
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "waiver_request", schema = "rcmdepth")
class RcmDepthWaiverRequest(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "invoice_ref", length = 120)
  var invoiceRef: String? = null,
  @Column(name = "amount_inr", nullable = false, precision = 14, scale = 2)
  var amountInr: BigDecimal,
  @Column(name = "category", nullable = false, length = 20)
  var category: String,
  @Column(name = "reason", length = 600)
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "gst_invoice_export", schema = "rcmdepth")
class RcmDepthGstInvoiceExport(
  hospitalId: UUID,
  @Column(name = "invoice_ref", nullable = false, length = 120)
  var invoiceRef: String,
  @Column(name = "hsn_sac", length = 20)
  var hsnSac: String? = null,
  @Column(name = "taxable_inr", nullable = false, precision = 14, scale = 2)
  var taxableInr: BigDecimal,
  @Column(name = "gst_inr", nullable = false, precision = 14, scale = 2)
  var gstInr: BigDecimal,
  @Column(name = "irn", length = 120)
  var irn: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "exported_at")
  var exportedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "doctor_payout", schema = "rcmdepth")
class RcmDepthDoctorPayout(
  hospitalId: UUID,
  @Column(name = "doctor_name", nullable = false, length = 160)
  var doctorName: String,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "gross_inr", nullable = false, precision = 14, scale = 2)
  var grossInr: BigDecimal,
  @Column(name = "tds_inr", nullable = false, precision = 14, scale = 2)
  var tdsInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "net_inr", nullable = false, precision = 14, scale = 2)
  var netInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "cost_allocation", schema = "rcmdepth")
class RcmDepthCostAllocation(
  hospitalId: UUID,
  @Column(name = "cost_center", nullable = false, length = 160)
  var costCenter: String,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "total_cost_inr", nullable = false, precision = 14, scale = 2)
  var totalCostInr: BigDecimal,
  @Column(name = "allocation_basis", length = 160)
  var allocationBasis: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "daily_reconciliation", schema = "rcmdepth")
class RcmDepthDailyReconciliation(
  hospitalId: UUID,
  @Column(name = "business_date", nullable = false)
  var businessDate: LocalDate,
  @Column(name = "cash_collected_inr", nullable = false, precision = 14, scale = 2)
  var cashCollectedInr: BigDecimal,
  @Column(name = "stock_value_inr", nullable = false, precision = 14, scale = 2)
  var stockValueInr: BigDecimal,
  @Column(name = "billed_inr", nullable = false, precision = 14, scale = 2)
  var billedInr: BigDecimal,
  @Column(name = "variance_inr", nullable = false, precision = 14, scale = 2)
  var varianceInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "closed_by")
  var closedBy: UUID? = null,
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
