package com.squamed.core.pharmacy.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "drug_licence", schema = "pharmacy")
class DrugLicence(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "licence_type", nullable = false, length = 40)
  var licenceType: String = "RETAIL_20B_20C",
  @Column(name = "licence_number", nullable = false, length = 100)
  var licenceNumber: String,
  @Column(name = "issued_by", nullable = false, length = 160)
  var issuedBy: String = "State Drugs Controller",
  @Column(name = "premises_address", length = 600)
  var premisesAddress: String? = null,
  @Column(name = "premises_type", nullable = false, length = 60)
  var premisesType: String = "HOSPITAL_PHARMACY",
  @Column(name = "pharmacist_name", length = 200)
  var pharmacistName: String? = null,
  @Column(name = "pharmacist_reg_no", length = 80)
  var pharmacistRegNo: String? = null,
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
@Table(name = "drug_recall", schema = "pharmacy")
class DrugRecall(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "stock_id")
  var stockId: UUID? = null,
  @Column(name = "drug_id")
  var drugId: UUID? = null,
  @Column(name = "drug_name", nullable = false, length = 255)
  var drugName: String,
  @Column(name = "batch_number", length = 100)
  var batchNumber: String? = null,
  @Column(name = "recall_number", nullable = false, length = 80)
  var recallNumber: String,
  @Column(name = "recall_type", nullable = false, length = 30)
  var recallType: String = "EXPIRY_RETURN",
  @Column(name = "quantity", nullable = false)
  var quantity: Int = 0,
  @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
  var unitPrice: BigDecimal = BigDecimal.ZERO,
  @Column(name = "credit_note_value", nullable = false, precision = 14, scale = 2)
  var creditNoteValue: BigDecimal = BigDecimal.ZERO,
  @Column(name = "vendor_id")
  var vendorId: UUID? = null,
  @Column(name = "credit_note_ref", length = 120)
  var creditNoteRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "INITIATED",
  @Column(name = "reason", length = 600)
  var reason: String? = null,
  @Column(name = "initiated_at", nullable = false)
  var initiatedAt: Instant = Instant.now(),
  @Column(name = "dispatched_at")
  var dispatchedAt: Instant? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "distributor_credit_term", schema = "pharmacy")
class DistributorCreditTerm(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "vendor_id", nullable = false)
  var vendorId: UUID,
  @Column(name = "credit_days", nullable = false)
  var creditDays: Int = 30,
  @Column(name = "credit_limit", nullable = false, precision = 14, scale = 2)
  var creditLimit: BigDecimal = BigDecimal.ZERO,
  @Column(name = "consignment", nullable = false)
  var consignment: Boolean = false,
  @Column(name = "settlement_terms", length = 600)
  var settlementTerms: String? = null,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "substitution_approval", schema = "pharmacy")
class SubstitutionApproval(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "prescription_id")
  var prescriptionId: UUID? = null,
  @Column(name = "dispensation_id")
  var dispensationId: UUID? = null,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "from_drug_id")
  var fromDrugId: UUID? = null,
  @Column(name = "from_drug_name", nullable = false, length = 255)
  var fromDrugName: String,
  @Column(name = "to_drug_id")
  var toDrugId: UUID? = null,
  @Column(name = "to_drug_name", nullable = false, length = 255)
  var toDrugName: String,
  @Column(name = "is_jan_aushadhi", nullable = false)
  var isJanAushadhi: Boolean = false,
  @Column(name = "reason", length = 400)
  var reason: String? = null,
  @Column(name = "doctor_id")
  var doctorId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "decided_by")
  var decidedBy: UUID? = null,
  @Column(name = "decided_at")
  var decidedAt: Instant? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "opd_counter_shift", schema = "pharmacy")
class OpdCounterShift(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "counter_name", nullable = false, length = 80)
  var counterName: String,
  @Column(name = "cashier_id")
  var cashierId: UUID? = null,
  @Column(name = "opened_at", nullable = false)
  var openedAt: Instant = Instant.now(),
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
  @Column(name = "opening_float", nullable = false, precision = 12, scale = 2)
  var openingFloat: BigDecimal = BigDecimal.ZERO,
  @Column(name = "cash_collected", nullable = false, precision = 12, scale = 2)
  var cashCollected: BigDecimal = BigDecimal.ZERO,
  @Column(name = "card_collected", nullable = false, precision = 12, scale = 2)
  var cardCollected: BigDecimal = BigDecimal.ZERO,
  @Column(name = "upi_collected", nullable = false, precision = 12, scale = 2)
  var upiCollected: BigDecimal = BigDecimal.ZERO,
  @Column(name = "other_collected", nullable = false, precision = 12, scale = 2)
  var otherCollected: BigDecimal = BigDecimal.ZERO,
  @Column(name = "refunds", nullable = false, precision = 12, scale = 2)
  var refunds: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total_collected", nullable = false, precision = 12, scale = 2)
  var totalCollected: BigDecimal = BigDecimal.ZERO,
  @Column(name = "counted_cash", precision = 12, scale = 2)
  var countedCash: BigDecimal? = null,
  @Column(name = "variance", precision = 12, scale = 2)
  var variance: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "billing_handoff_ref", length = 120)
  var billingHandoffRef: String? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "opd_sale", schema = "pharmacy")
class OpdSale(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "receipt_number", nullable = false, length = 60)
  var receiptNumber: String,
  @Column(name = "counter_name", nullable = false, length = 80)
  var counterName: String = "MAIN",
  @Column(name = "shift_id")
  var shiftId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "patient_name", length = 200)
  var patientName: String? = null,
  @Column(name = "phone", length = 30)
  var phone: String? = null,
  @Column(name = "prescription_number", length = 80)
  var prescriptionNumber: String? = null,
  @Column(name = "prescription_id")
  var prescriptionId: UUID? = null,
  @Column(name = "prescriber_name", length = 200)
  var prescriberName: String? = null,
  @Column(name = "prescriber_reg_no", length = 80)
  var prescriberRegNo: String? = null,
  @Column(name = "sale_type", nullable = false, length = 20)
  var saleType: String = "OTC",
  @Column(name = "subtotal", nullable = false, precision = 12, scale = 2)
  var subtotal: BigDecimal = BigDecimal.ZERO,
  @Column(name = "discount", nullable = false, precision = 12, scale = 2)
  var discount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "tax_amount", nullable = false, precision = 12, scale = 2)
  var taxAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total_amount", nullable = false, precision = 12, scale = 2)
  var totalAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "payment_method", nullable = false, length = 30)
  var paymentMethod: String = "CASH",
  @Column(name = "paid_amount", nullable = false, precision = 12, scale = 2)
  var paidAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "change_amount", nullable = false, precision = 12, scale = 2)
  var changeAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPLETED",
  @Column(name = "charge_id")
  var chargeId: UUID? = null,
  @Column(name = "invoice_id")
  var invoiceId: UUID? = null,
  @Column(name = "billed", nullable = false)
  var billed: Boolean = false,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "opd_sale_line", schema = "pharmacy")
class OpdSaleLine(
  @Column(name = "sale_id", nullable = false)
  var saleId: UUID,
  @Column(name = "drug_id")
  var drugId: UUID? = null,
  @Column(name = "stock_id")
  var stockId: UUID? = null,
  @Column(name = "drug_name", nullable = false, length = 255)
  var drugName: String,
  @Column(name = "batch_number", length = 100)
  var batchNumber: String? = null,
  @Column(name = "expiry_date")
  var expiryDate: LocalDate? = null,
  @Column(name = "barcode", length = 100)
  var barcode: String? = null,
  @Column(name = "schedule", nullable = false, length = 10)
  var schedule: String = "OTC",
  @Column(name = "quantity", nullable = false)
  var quantity: Int,
  @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
  var unitPrice: BigDecimal = BigDecimal.ZERO,
  @Column(name = "gst_rate", nullable = false, precision = 5, scale = 2)
  var gstRate: BigDecimal = BigDecimal("5.00"),
  @Column(name = "tax_amount", nullable = false, precision = 12, scale = 2)
  var taxAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "line_total", nullable = false, precision = 12, scale = 2)
  var lineTotal: BigDecimal = BigDecimal.ZERO,
  @Column(name = "returned_quantity", nullable = false)
  var returnedQuantity: Int = 0,
) : BaseEntity()

@Entity
@Table(name = "opd_sale_return", schema = "pharmacy")
class OpdSaleReturn(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "sale_id", nullable = false)
  var saleId: UUID,
  @Column(name = "return_number", nullable = false, length = 60)
  var returnNumber: String,
  @Column(name = "reason", nullable = false, length = 400)
  var reason: String,
  @Column(name = "refund_amount", nullable = false, precision = 12, scale = 2)
  var refundAmount: BigDecimal = BigDecimal.ZERO,
  @Column(name = "refund_method", nullable = false, length = 30)
  var refundMethod: String = "CASH",
  @Column(name = "restocked", nullable = false)
  var restocked: Boolean = true,
  @Column(name = "shift_id")
  var shiftId: UUID? = null,
  @Column(name = "processed_by")
  var processedBy: UUID? = null,
  @Column(name = "processed_at", nullable = false)
  var processedAt: Instant = Instant.now(),
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()
