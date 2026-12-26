package com.squamed.core.vendordepth.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "vendor_portal_account", schema = "vendordepth")
class VendorDepthVendorPortalAccount(
  hospitalId: UUID,
  @Column(name = "vendor_name", nullable = false, length = 200)
  var vendorName: String,
  @Column(name = "gstin", length = 20)
  var gstin: String? = null,
  @Column(name = "drug_licence_no", length = 80)
  var drugLicenceNo: String? = null,
  @Column(name = "email", length = 160)
  var email: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "gem_tender", schema = "vendordepth")
class VendorDepthGemTender(
  hospitalId: UUID,
  @Column(name = "gem_ref", nullable = false, length = 120)
  var gemRef: String,
  @Column(name = "title", nullable = false, length = 300)
  var title: String,
  @Column(name = "category", length = 120)
  var category: String? = null,
  @Column(name = "estimated_value_inr", nullable = false, precision = 14, scale = 2)
  var estimatedValueInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "closing_date")
  var closingDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "awarded_vendor", length = 200)
  var awardedVendor: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "purchase_order", schema = "vendordepth")
class VendorDepthPurchaseOrder(
  hospitalId: UUID,
  @Column(name = "po_no", nullable = false, length = 120)
  var poNo: String,
  @Column(name = "vendor_name", nullable = false, length = 200)
  var vendorName: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "quantity", nullable = false, precision = 12, scale = 2)
  var quantity: BigDecimal,
  @Column(name = "rate_inr", nullable = false, precision = 14, scale = 2)
  var rateInr: BigDecimal,
  @Column(name = "total_inr", nullable = false, precision = 14, scale = 2)
  var totalInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "goods_receipt_note", schema = "vendordepth")
class VendorDepthGoodsReceiptNote(
  hospitalId: UUID,
  @Column(name = "grn_no", nullable = false, length = 120)
  var grnNo: String,
  @Column(name = "po_id")
  var poId: UUID? = null,
  @Column(name = "received_date", nullable = false)
  var receivedDate: LocalDate,
  @Column(name = "accepted_qty", nullable = false, precision = 12, scale = 2)
  var acceptedQty: BigDecimal,
  @Column(name = "rejected_qty", nullable = false, precision = 12, scale = 2)
  var rejectedQty: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECEIVED",
  @Column(name = "verified_by")
  var verifiedBy: UUID? = null,
  @Column(name = "verified_at")
  var verifiedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "purchase_return_note", schema = "vendordepth")
class VendorDepthPurchaseReturnNote(
  hospitalId: UUID,
  @Column(name = "grn_id")
  var grnId: UUID? = null,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "quantity", nullable = false, precision = 12, scale = 2)
  var quantity: BigDecimal,
  @Column(name = "credit_note_inr", precision = 14, scale = 2)
  var creditNoteInr: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "itc_claim", schema = "vendordepth")
class VendorDepthItcClaim(
  hospitalId: UUID,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "books_tax_inr", nullable = false, precision = 14, scale = 2)
  var booksTaxInr: BigDecimal,
  @Column(name = "portal_tax_inr", nullable = false, precision = 14, scale = 2)
  var portalTaxInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "reconciled_at")
  var reconciledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "expiry_alert", schema = "vendordepth")
class VendorDepthExpiryAlert(
  hospitalId: UUID,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "batch_no", length = 80)
  var batchNo: String? = null,
  @Column(name = "expiry_date", nullable = false)
  var expiryDate: LocalDate,
  @Column(name = "quantity", nullable = false, precision = 12, scale = 2)
  var quantity: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "actioned_by")
  var actionedBy: UUID? = null,
  @Column(name = "actioned_at")
  var actionedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "stock_forecast", schema = "vendordepth")
class VendorDepthStockForecast(
  hospitalId: UUID,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "forecast_qty", nullable = false, precision = 12, scale = 2)
  var forecastQty: BigDecimal,
  @Column(name = "actual_qty", precision = 12, scale = 2)
  var actualQty: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "GENERATED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "cold_chain_excursion", schema = "vendordepth")
class VendorDepthColdChainExcursion(
  hospitalId: UUID,
  @Column(name = "location", nullable = false, length = 200)
  var location: String,
  @Column(name = "min_temp_c", nullable = false, precision = 5, scale = 2)
  var minTempC: BigDecimal,
  @Column(name = "max_temp_c", nullable = false, precision = 5, scale = 2)
  var maxTempC: BigDecimal,
  @Column(name = "action_taken", columnDefinition = "text")
  var actionTaken: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "resolved_by")
  var resolvedBy: UUID? = null,
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
