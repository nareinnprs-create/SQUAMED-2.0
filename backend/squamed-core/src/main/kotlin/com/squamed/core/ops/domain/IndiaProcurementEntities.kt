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
@Table(name = "vendor_invoice_line", schema = "ops")
class VendorInvoiceLine(
  @Column(name = "invoice_id", nullable = false)
  var invoiceId: UUID,
  @Column(name = "item_code", nullable = false, length = 60)
  var itemCode: String,
  @Column(name = "item_name", length = 200)
  var itemName: String? = null,
  @Column(name = "hsn_code", length = 12)
  var hsnCode: String? = null,
  @Column(name = "quantity", nullable = false)
  var quantity: Int = 0,
  @Column(name = "unit_price", nullable = false, precision = 14, scale = 2)
  var unitPrice: BigDecimal = BigDecimal.ZERO,
  @Column(name = "taxable_value", nullable = false, precision = 14, scale = 2)
  var taxableValue: BigDecimal = BigDecimal.ZERO,
  @Column(name = "gst_rate", nullable = false, precision = 5, scale = 2)
  var gstRate: BigDecimal = BigDecimal.ZERO,
  @Column(name = "cgst_amount", nullable = false, precision = 14, scale = 2)
  var cgstAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "sgst_amount", nullable = false, precision = 14, scale = 2)
  var sgstAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "igst_amount", nullable = false, precision = 14, scale = 2)
  var igstAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "cess_amount", nullable = false, precision = 14, scale = 2)
  var cessAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "line_total", nullable = false, precision = 14, scale = 2)
  var lineTotal: BigDecimal = BigDecimal.ZERO,
  @Column(name = "matched_quantity", nullable = false)
  var matchedQuantity: Int = 0,
  @Column(name = "rate_contract_id")
  var rateContractId: UUID? = null,
  @Column(name = "rate_contract_rate", precision = 14, scale = 2)
  var rateContractRate: BigDecimal? = null,
  @Column(name = "rate_variance", nullable = false, precision = 14, scale = 2)
  var rateVariance: BigDecimal = BigDecimal.ZERO,
) : BaseEntity()

@Entity
@Table(name = "gst_itc_entry", schema = "ops")
class GstItcEntry(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "vendor_invoice_id", nullable = false)
  var vendorInvoiceId: UUID,
  @Column(name = "vendor_id")
  var vendorId: UUID? = null,
  @Column(name = "supplier_gstin", length = 20)
  var supplierGstin: String? = null,
  @Column(name = "invoice_number", nullable = false, length = 80)
  var invoiceNumber: String,
  @Column(name = "invoice_date", nullable = false)
  var invoiceDate: LocalDate,
  @Column(name = "taxable_value", nullable = false, precision = 14, scale = 2)
  var taxableValue: BigDecimal = BigDecimal.ZERO,
  @Column(name = "cgst_amount", nullable = false, precision = 14, scale = 2)
  var cgstAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "sgst_amount", nullable = false, precision = 14, scale = 2)
  var sgstAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "igst_amount", nullable = false, precision = 14, scale = 2)
  var igstAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "cess_amount", nullable = false, precision = 14, scale = 2)
  var cessAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total_itc", nullable = false, precision = 14, scale = 2)
  var totalItc: BigDecimal = BigDecimal.ZERO,
  @Column(name = "eligible", nullable = false)
  var eligible: Boolean = true,
  @Column(name = "claimed", nullable = false)
  var claimed: Boolean = false,
  @Column(name = "claim_period", length = 10)
  var claimPeriod: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "reversal_reason", length = 400)
  var reversalReason: String? = null,
  @Column(name = "claimed_by")
  var claimedBy: UUID? = null,
  @Column(name = "claimed_at")
  var claimedAt: Instant? = null,
  @Column(name = "reversed_at")
  var reversedAt: Instant? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "tender_item", schema = "ops")
class TenderItem(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "tender_id", nullable = false)
  var tenderId: UUID,
  @Column(name = "item_code", nullable = false, length = 60)
  var itemCode: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "quantity", nullable = false)
  var quantity: Int = 1,
  @Column(name = "unit", nullable = false, length = 30)
  var unit: String = "UNIT",
  @Column(name = "estimated_rate", nullable = false, precision = 14, scale = 2)
  var estimatedRate: BigDecimal = BigDecimal.ZERO,
) : BaseEntity()

@Entity
@Table(name = "vendor_portal_access", schema = "ops")
class VendorPortalAccess(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "vendor_id", nullable = false)
  var vendorId: UUID,
  @Column(name = "portal_token", nullable = false, length = 80)
  var portalToken: String,
  @Column(name = "contact_email", length = 255)
  var contactEmail: String? = null,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
  @Column(name = "expires_at")
  var expiresAt: Instant? = null,
  @Column(name = "last_login_at")
  var lastLoginAt: Instant? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "vendor_portal_submission", schema = "ops")
class VendorPortalSubmission(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "vendor_id", nullable = false)
  var vendorId: UUID,
  @Column(name = "access_id")
  var accessId: UUID? = null,
  @Column(name = "submission_type", nullable = false, length = 30)
  var submissionType: String,
  @Column(name = "reference_id")
  var referenceId: UUID? = null,
  @Column(name = "reference_number", length = 80)
  var referenceNumber: String? = null,
  @Column(name = "payload", length = 4000)
  var payload: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SUBMITTED",
  @Column(name = "submitted_at", nullable = false)
  var submittedAt: Instant = Instant.now(),
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "bin_stock", schema = "ops")
class BinStock(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "location", nullable = false, length = 120)
  var location: String,
  @Column(name = "item_code", nullable = false, length = 60)
  var itemCode: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "batch_number", length = 100)
  var batchNumber: String? = null,
  @Column(name = "expiry_date")
  var expiryDate: LocalDate? = null,
  @Column(name = "quantity_on_hand", nullable = false)
  var quantityOnHand: Int = 0,
  @Column(name = "unit_price", nullable = false, precision = 14, scale = 2)
  var unitPrice: BigDecimal = BigDecimal.ZERO,
) : BaseEntity()
