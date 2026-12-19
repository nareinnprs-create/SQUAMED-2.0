package com.squamed.core.supplychain.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "consumable_stock", schema = "supplychain")
class ConsumableStock(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "item_code", nullable = false, length = 60)
  var itemCode: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "category", nullable = false, length = 30)
  var category: String = "CONSUMABLE",
  @Column(name = "batch_number", length = 100)
  var batchNumber: String? = null,
  @Column(name = "serial_number", length = 120)
  var serialNumber: String? = null,
  @Column(name = "lot_number", length = 120)
  var lotNumber: String? = null,
  @Column(name = "catalog_number", length = 120)
  var catalogNumber: String? = null,
  @Column(name = "manufacturer", length = 200)
  var manufacturer: String? = null,
  @Column(name = "expiry_date")
  var expiryDate: LocalDate? = null,
  @Column(name = "quantity_on_hand", nullable = false)
  var quantityOnHand: Int = 0,
  @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
  var unitPrice: BigDecimal = BigDecimal.ZERO,
  @Column(name = "gst_rate", nullable = false, precision = 5, scale = 2)
  var gstRate: BigDecimal = BigDecimal("5.00"),
  @Column(name = "hsn_code", length = 12)
  var hsnCode: String? = null,
  @Column(name = "barcode", length = 100)
  var barcode: String? = null,
  @Column(name = "location", length = 120)
  var location: String? = null,
  @Column(name = "vendor_id")
  var vendorId: UUID? = null,
  @Column(name = "is_implant", nullable = false)
  var isImplant: Boolean = false,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ot_issue", schema = "supplychain")
class OtIssue(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "issue_number", nullable = false, length = 60)
  var issueNumber: String,
  @Column(name = "surgery_schedule_id", nullable = false)
  var surgeryScheduleId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "admission_id")
  var admissionId: UUID? = null,
  @Column(name = "theatre", length = 120)
  var theatre: String? = null,
  @Column(name = "issued_by")
  var issuedBy: UUID? = null,
  @Column(name = "issued_at", nullable = false)
  var issuedAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ISSUED",
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ot_issue_line", schema = "supplychain")
class OtIssueLine(
  @Column(name = "issue_id", nullable = false)
  var issueId: UUID,
  @Column(name = "consumable_id", nullable = false)
  var consumableId: UUID,
  @Column(name = "item_code", nullable = false, length = 60)
  var itemCode: String,
  @Column(name = "item_name", nullable = false, length = 200)
  var itemName: String,
  @Column(name = "category", nullable = false, length = 30)
  var category: String = "CONSUMABLE",
  @Column(name = "batch_number", length = 100)
  var batchNumber: String? = null,
  @Column(name = "serial_number", length = 120)
  var serialNumber: String? = null,
  @Column(name = "lot_number", length = 120)
  var lotNumber: String? = null,
  @Column(name = "catalog_number", length = 120)
  var catalogNumber: String? = null,
  @Column(name = "manufacturer", length = 200)
  var manufacturer: String? = null,
  @Column(name = "expiry_date")
  var expiryDate: LocalDate? = null,
  @Column(name = "quantity", nullable = false)
  var quantity: Int,
  @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
  var unitPrice: BigDecimal = BigDecimal.ZERO,
  @Column(name = "gst_rate", nullable = false, precision = 5, scale = 2)
  var gstRate: BigDecimal = BigDecimal("5.00"),
  @Column(name = "hsn_code", length = 12)
  var hsnCode: String? = null,
  @Column(name = "is_implant", nullable = false)
  var isImplant: Boolean = false,
  @Column(name = "billed", nullable = false)
  var billed: Boolean = false,
  @Column(name = "charge_id")
  var chargeId: UUID? = null,
  @Column(name = "invoice_id")
  var invoiceId: UUID? = null,
  @Column(name = "billed_at")
  var billedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "implant_trace", schema = "supplychain")
class ImplantTrace(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "consumable_id")
  var consumableId: UUID? = null,
  @Column(name = "issue_line_id")
  var issueLineId: UUID? = null,
  @Column(name = "surgery_schedule_id", nullable = false)
  var surgeryScheduleId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "implant_name", nullable = false, length = 255)
  var implantName: String,
  @Column(name = "item_code", length = 60)
  var itemCode: String? = null,
  @Column(name = "serial_number", length = 120)
  var serialNumber: String? = null,
  @Column(name = "lot_number", length = 120)
  var lotNumber: String? = null,
  @Column(name = "catalog_number", length = 120)
  var catalogNumber: String? = null,
  @Column(name = "manufacturer", length = 200)
  var manufacturer: String? = null,
  @Column(name = "expiry_date")
  var expiryDate: LocalDate? = null,
  @Column(name = "quantity", nullable = false)
  var quantity: Int = 1,
  @Column(name = "implanted_by")
  var implantedBy: UUID? = null,
  @Column(name = "implanted_at")
  var implantedAt: Instant? = null,
  @Column(name = "charge_id")
  var chargeId: UUID? = null,
  @Column(name = "invoice_id")
  var invoiceId: UUID? = null,
  @Column(name = "billing_status", nullable = false, length = 20)
  var billingStatus: String = "PENDING",
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()
