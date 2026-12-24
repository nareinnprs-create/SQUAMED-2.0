package com.squamed.core.supplycompliance.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "vendor_licence", schema = "supplycompliance")
class VendorLicence(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "vendor_id")
  var vendorId: UUID? = null,
  @Column(name = "vendor_name", nullable = false, length = 200)
  var vendorName: String,
  @Column(name = "licence_type", nullable = false, length = 20)
  var licenceType: String,
  @Column(name = "licence_number", nullable = false, length = 120)
  var licenceNumber: String,
  @Column(name = "issuing_authority", length = 200)
  var issuingAuthority: String? = null,
  @Column(name = "valid_from")
  var validFrom: LocalDate? = null,
  @Column(name = "valid_until")
  var validUntil: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "VALID",
  @Column(name = "document_reference", length = 200)
  var documentReference: String? = null,
  @Column(name = "verified_by")
  var verifiedBy: UUID? = null,
  @Column(name = "verified_at")
  var verifiedAt: Instant? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "gem_tender", schema = "supplycompliance")
class GemTender(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "tender_number", nullable = false, length = 80)
  var tenderNumber: String,
  @Column(name = "title", nullable = false, length = 255)
  var title: String,
  @Column(name = "department", length = 120)
  var department: String? = null,
  @Column(name = "item_category", length = 120)
  var itemCategory: String? = null,
  @Column(name = "estimated_value_inr", nullable = false, precision = 14, scale = 2)
  var estimatedValueInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "published_at")
  var publishedAt: Instant? = null,
  @Column(name = "closing_at")
  var closingAt: Instant? = null,
  @Column(name = "awarded_vendor_name", length = 200)
  var awardedVendorName: String? = null,
  @Column(name = "awarded_value_inr", precision = 14, scale = 2)
  var awardedValueInr: BigDecimal? = null,
  @Column(name = "awarded_at")
  var awardedAt: Instant? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity(name = "SupplyComplianceTenderBid")
@Table(name = "tender_bid", schema = "supplycompliance")
class TenderBid(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "tender_id", nullable = false)
  var tenderId: UUID,
  @Column(name = "vendor_name", nullable = false, length = 200)
  var vendorName: String,
  @Column(name = "bid_amount_inr", nullable = false, precision = 14, scale = 2)
  var bidAmountInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "gstin", length = 20)
  var gstin: String? = null,
  @Column(name = "drug_licence_number", length = 120)
  var drugLicenceNumber: String? = null,
  @Column(name = "technical_score", precision = 5, scale = 2)
  var technicalScore: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 30)
  var status: String = "SUBMITTED",
  @Column(name = "submitted_at", nullable = false)
  var submittedAt: Instant = Instant.now(),
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "cold_chain_excursion", schema = "supplycompliance")
class ColdChainExcursion(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "location_code", nullable = false, length = 80)
  var locationCode: String,
  @Column(name = "equipment_name", nullable = false, length = 200)
  var equipmentName: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "batch_number", length = 100)
  var batchNumber: String? = null,
  @Column(name = "min_temp_c", precision = 5, scale = 2)
  var minTempC: BigDecimal? = null,
  @Column(name = "max_temp_c", precision = 5, scale = 2)
  var maxTempC: BigDecimal? = null,
  @Column(name = "observed_temp_c", nullable = false, precision = 5, scale = 2)
  var observedTempC: BigDecimal,
  @Column(name = "started_at", nullable = false)
  var startedAt: Instant = Instant.now(),
  @Column(name = "ended_at")
  var endedAt: Instant? = null,
  @Column(name = "duration_minutes")
  var durationMinutes: Int? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "action_taken", length = 600)
  var actionTaken: String? = null,
  @Column(name = "reported_by")
  var reportedBy: UUID? = null,
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "consignment_implant", schema = "supplycompliance")
class ConsignmentImplant(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "vendor_id")
  var vendorId: UUID? = null,
  @Column(name = "vendor_name", length = 200)
  var vendorName: String? = null,
  @Column(name = "item_code", nullable = false, length = 60)
  var itemCode: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "batch_number", length = 100)
  var batchNumber: String? = null,
  @Column(name = "serial_number", length = 120)
  var serialNumber: String? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "encounter_id")
  var encounterId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "CONSIGNMENT",
  @Column(name = "received_at", nullable = false)
  var receivedAt: Instant = Instant.now(),
  @Column(name = "issued_at")
  var issuedAt: Instant? = null,
  @Column(name = "billed", nullable = false)
  var billed: Boolean = false,
  @Column(name = "charge_id")
  var chargeId: UUID? = null,
  @Column(name = "unit_price_inr", nullable = false, precision = 12, scale = 2)
  var unitPriceInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "gst_rate", nullable = false, precision = 5, scale = 2)
  var gstRate: BigDecimal = BigDecimal("5.00"),
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()
