package com.squamed.core.ops.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "vendor_invoice", schema = "ops")
class VendorInvoice(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "vendor_id", nullable = false)
  var vendorId: UUID,
  @Column(name = "po_id")
  var poId: UUID? = null,
  @Column(name = "grn_id")
  var grnId: UUID? = null,
  @Column(name = "invoice_number", nullable = false, length = 80)
  var invoiceNumber: String,
  @Column(name = "invoice_date", nullable = false)
  var invoiceDate: LocalDate,
  @Column(name = "subtotal", nullable = false)
  var subtotal: BigDecimal = BigDecimal.ZERO,
  @Column(name = "tax_amount", nullable = false)
  var taxAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total_amount", nullable = false)
  var totalAmount: BigDecimal,
  @Column(name = "matched_amount")
  var matchedAmount: BigDecimal? = null,
  @Column(name = "match_status", nullable = false, length = 20)
  var matchStatus: String = "PENDING",
  @Column(name = "mismatch_reason", length = 600)
  var mismatchReason: String? = null,
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
  @Column(name = "paid_amount", nullable = false)
  var paidAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
  @Column(name = "supplier_gstin", length = 20)
  var supplierGstin: String? = null,
  @Column(name = "place_of_supply", length = 60)
  var placeOfSupply: String? = null,
  @Column(name = "invoice_type", nullable = false, length = 30)
  var invoiceType: String = "GST",
  @Column(name = "cgst_amount", nullable = false, precision = 14, scale = 2)
  var cgstAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "sgst_amount", nullable = false, precision = 14, scale = 2)
  var sgstAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "igst_amount", nullable = false, precision = 14, scale = 2)
  var igstAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "cess_amount", nullable = false, precision = 14, scale = 2)
  var cessAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "tds_amount", nullable = false, precision = 14, scale = 2)
  var tdsAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "reverse_charge", nullable = false)
  var reverseCharge: Boolean = false,
  @Column(name = "itc_eligible", nullable = false)
  var itcEligible: Boolean = true,
  @Column(name = "itc_claimed", nullable = false)
  var itcClaimed: Boolean = false,
  @Column(name = "itc_claim_period", length = 10)
  var itcClaimPeriod: String? = null,
  @Column(name = "irn", length = 80)
  var irn: String? = null,
  @Column(name = "eway_bill_no", length = 40)
  var ewayBillNo: String? = null,
  @Column(name = "due_date")
  var dueDate: LocalDate? = null,
  @Column(name = "credit_days")
  var creditDays: Int? = null,
  @Column(name = "gst_match_status", nullable = false, length = 20)
  var gstMatchStatus: String = "PENDING",
  @Column(name = "gst_mismatch_reason", length = 600)
  var gstMismatchReason: String? = null,
) : BaseEntity()

@Entity
@Table(name = "vendor_scorecard", schema = "ops")
class VendorScorecard(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "vendor_id", nullable = false)
  var vendorId: UUID,
  @Column(name = "period_start", nullable = false)
  var periodStart: LocalDate,
  @Column(name = "period_end", nullable = false)
  var periodEnd: LocalDate,
  @Column(name = "quality_score", nullable = false, precision = 5, scale = 2)
  var qualityScore: BigDecimal = BigDecimal.ZERO,
  @Column(name = "delivery_score", nullable = false, precision = 5, scale = 2)
  var deliveryScore: BigDecimal = BigDecimal.ZERO,
  @Column(name = "price_score", nullable = false, precision = 5, scale = 2)
  var priceScore: BigDecimal = BigDecimal.ZERO,
  @Column(name = "service_score", nullable = false, precision = 5, scale = 2)
  var serviceScore: BigDecimal = BigDecimal.ZERO,
  @Column(name = "overall_score", nullable = false, precision = 5, scale = 2)
  var overallScore: BigDecimal = BigDecimal.ZERO,
  @Column(name = "orders_count", nullable = false)
  var ordersCount: Int = 0,
  @Column(name = "on_time_count", nullable = false)
  var onTimeCount: Int = 0,
  @Column(name = "defect_count", nullable = false)
  var defectCount: Int = 0,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
  @Column(name = "scored_by")
  var scoredBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "rate_contract", schema = "ops")
class RateContract(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "vendor_id", nullable = false)
  var vendorId: UUID,
  @Column(name = "contract_ref", length = 120)
  var contractRef: String? = null,
  @Column(name = "item_code", nullable = false, length = 60)
  var itemCode: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "rate", nullable = false, precision = 14, scale = 2)
  var rate: BigDecimal,
  @Column(name = "unit", nullable = false, length = 30)
  var unit: String = "UNIT",
  @Column(name = "min_quantity", nullable = false)
  var minQuantity: Int = 0,
  @Column(name = "valid_from", nullable = false)
  var validFrom: LocalDate,
  @Column(name = "valid_to", nullable = false)
  var validTo: LocalDate,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "tender", schema = "ops")
class Tender(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "tender_number", nullable = false, length = 60)
  var tenderNumber: String,
  @Column(name = "title", nullable = false, length = 240)
  var title: String,
  @Column(name = "description", length = 1000)
  var description: String? = null,
  @Column(name = "category", length = 100)
  var category: String? = null,
  @Column(name = "estimated_value", precision = 14, scale = 2)
  var estimatedValue: BigDecimal? = null,
  @Column(name = "publish_date")
  var publishDate: LocalDate? = null,
  @Column(name = "submission_deadline")
  var submissionDeadline: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "awarded_vendor_id")
  var awardedVendorId: UUID? = null,
  @Column(name = "awarded_amount", precision = 14, scale = 2)
  var awardedAmount: BigDecimal? = null,
  @Column(name = "award_notes", length = 600)
  var awardNotes: String? = null,
  @Column(name = "awarded_bid_id")
  var awardedBidId: UUID? = null,
  @Column(name = "awarded_at")
  var awardedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "tender_bid", schema = "ops")
class TenderBid(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "tender_id", nullable = false)
  var tenderId: UUID,
  @Column(name = "vendor_id", nullable = false)
  var vendorId: UUID,
  @Column(name = "bid_amount", nullable = false, precision = 14, scale = 2)
  var bidAmount: BigDecimal,
  @Column(name = "technical_score", precision = 5, scale = 2)
  var technicalScore: BigDecimal? = null,
  @Column(name = "commercial_score", precision = 5, scale = 2)
  var commercialScore: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SUBMITTED",
  @Column(name = "notes", length = 600)
  var notes: String? = null,
  @Column(name = "submitted_at", nullable = false)
  var submittedAt: Instant = Instant.now(),
) : BaseEntity()

@Entity
@Table(name = "stock_transfer", schema = "ops")
class StockTransfer(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "transfer_number", nullable = false, length = 60)
  var transferNumber: String,
  @Column(name = "from_location", nullable = false, length = 120)
  var fromLocation: String,
  @Column(name = "to_location", nullable = false, length = 120)
  var toLocation: String,
  @Column(name = "requested_by")
  var requestedBy: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "notes", length = 600)
  var notes: String? = null,
  @Column(name = "shipped_at")
  var shippedAt: Instant? = null,
  @Column(name = "received_at")
  var receivedAt: Instant? = null,
  @Column(name = "bin_rebalanced", nullable = false)
  var binRebalanced: Boolean = false,
) : BaseEntity()

@Entity
@Table(name = "stock_transfer_line", schema = "ops")
class StockTransferLine(
  @Column(name = "transfer_id", nullable = false)
  var transferId: UUID,
  @Column(name = "item_code", nullable = false, length = 60)
  var itemCode: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "quantity", nullable = false)
  var quantity: Int,
  @Column(name = "batch_number", length = 100)
  var batchNumber: String? = null,
  @Column(name = "expiry_date")
  var expiryDate: LocalDate? = null,
  @Column(name = "notes", length = 300)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "stock_tag", schema = "ops")
class StockTag(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "item_code", nullable = false, length = 60)
  var itemCode: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "tag_type", nullable = false, length = 20)
  var tagType: String = "BARCODE",
  @Column(name = "tag_value", nullable = false, length = 160)
  var tagValue: String,
  @Column(name = "batch_number", length = 100)
  var batchNumber: String? = null,
  @Column(name = "expiry_date")
  var expiryDate: LocalDate? = null,
  @Column(name = "location", length = 120)
  var location: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "assigned_to")
  var assignedTo: UUID? = null,
  @Column(name = "last_scanned_at")
  var lastScannedAt: Instant? = null,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
) : BaseEntity()
