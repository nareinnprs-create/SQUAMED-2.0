package com.squamed.core.supplyplus.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "vendor_qualification", schema = "supplyplus")
class SupplyPlusVendorQualification(
  hospitalId: UUID,
  @Column(name = "vendor_name", nullable = false, length = 200)
  var vendorName: String,
  @Column(name = "gstin", length = 20)
  var gstin: String? = null,
  @Column(name = "drug_licence_no", length = 120)
  var drugLicenceNo: String? = null,
  @Column(name = "licence_valid_until")
  var licenceValidUntil: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "verified_by")
  var verifiedBy: UUID? = null,
  @Column(name = "verified_at")
  var verifiedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "tender_record", schema = "supplyplus")
class SupplyPlusTenderRecord(
  hospitalId: UUID,
  @Column(name = "tender_no", nullable = false, length = 80)
  var tenderNo: String,
  @Column(name = "title", nullable = false, length = 255)
  var title: String,
  @Column(name = "category", length = 120)
  var category: String? = null,
  @Column(name = "estimated_value_inr", nullable = false, precision = 14, scale = 2)
  var estimatedValueInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "closing_date")
  var closingDate: LocalDate? = null,
  @Column(name = "awarded_vendor", length = 200)
  var awardedVendor: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "rate_contract", schema = "supplyplus")
class SupplyPlusRateContract(
  hospitalId: UUID,
  @Column(name = "vendor_name", nullable = false, length = 200)
  var vendorName: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "rate_inr", nullable = false, precision = 14, scale = 2)
  var rateInr: BigDecimal,
  @Column(name = "valid_from", nullable = false)
  var validFrom: LocalDate,
  @Column(name = "valid_until", nullable = false)
  var validUntil: LocalDate,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "grn_record", schema = "supplyplus")
class SupplyPlusGrnRecord(
  hospitalId: UUID,
  @Column(name = "grn_no", nullable = false, length = 80)
  var grnNo: String,
  @Column(name = "po_no", length = 80)
  var poNo: String? = null,
  @Column(name = "vendor_name", nullable = false, length = 200)
  var vendorName: String,
  @Column(name = "received_date", nullable = false)
  var receivedDate: LocalDate,
  @Column(name = "total_value_inr", nullable = false, precision = 14, scale = 2)
  var totalValueInr: BigDecimal,
  @Column(name = "gst_inr", nullable = false, precision = 14, scale = 2)
  var gstInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECEIVED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "purchase_return", schema = "supplyplus")
class SupplyPlusPurchaseReturn(
  hospitalId: UUID,
  @Column(name = "grn_id")
  var grnId: UUID? = null,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "quantity", nullable = false, precision = 12, scale = 2)
  var quantity: BigDecimal,
  @Column(name = "reason", length = 600)
  var reason: String? = null,
  @Column(name = "credit_note_inr", precision = 14, scale = 2)
  var creditNoteInr: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "cold_chain_log", schema = "supplyplus")
class SupplyPlusColdChainLog(
  hospitalId: UUID,
  @Column(name = "location", nullable = false, length = 160)
  var location: String,
  @Column(name = "min_temp_c", nullable = false, precision = 5, scale = 2)
  var minTempC: BigDecimal,
  @Column(name = "max_temp_c", nullable = false, precision = 5, scale = 2)
  var maxTempC: BigDecimal,
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant,
  @Column(name = "excursion", nullable = false)
  var excursion: Boolean = false,
  @Column(name = "action_taken", columnDefinition = "text")
  var actionTaken: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OK",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "implant_consignment", schema = "supplyplus")
class SupplyPlusImplantConsignment(
  hospitalId: UUID,
  @Column(name = "vendor_name", nullable = false, length = 200)
  var vendorName: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "batch_no", length = 100)
  var batchNo: String? = null,
  @Column(name = "quantity", nullable = false)
  var quantity: Int,
  @Column(name = "consumed_qty", nullable = false)
  var consumedQty: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "CONSIGNED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "itc_reconciliation", schema = "supplyplus")
class SupplyPlusItcReconciliation(
  hospitalId: UUID,
  @Column(name = "period", nullable = false, length = 20)
  var period: String,
  @Column(name = "books_tax_inr", nullable = false, precision = 14, scale = 2)
  var booksTaxInr: BigDecimal,
  @Column(name = "portal_tax_inr", nullable = false, precision = 14, scale = 2)
  var portalTaxInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "mismatch_inr", precision = 14, scale = 2)
  var mismatchInr: BigDecimal? = null,
  @Column(name = "reconciled_at")
  var reconciledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
