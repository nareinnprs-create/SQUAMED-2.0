package com.squamed.core.billing.domain

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// M16: payer/scheme-specific price list header.
@Entity
@Table(name = "price_list", schema = "billing")
class BillingPriceList(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "payer_id")
  var payerId: UUID? = null,
  @Column(name = "payer_class", length = 30)
  var payerClass: String? = null,
  @Column(name = "scheme", length = 40)
  var scheme: String? = null,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "effective_from")
  var effectiveFrom: LocalDate? = null,
  @Column(name = "effective_to")
  var effectiveTo: LocalDate? = null,
  @Column(name = "is_active", nullable = false)
  var isActive: Boolean = true,
) : BaseEntity()

@Entity
@Table(name = "price_list_item", schema = "billing")
class BillingPriceListItem(
  @Column(name = "price_list_id", nullable = false)
  var priceListId: UUID,
  @Column(name = "code", nullable = false, length = 50)
  var code: String,
  @Column(name = "name", nullable = false, length = 255)
  var name: String,
  @Column(name = "category", length = 100)
  var category: String? = null,
  @Column(name = "procedure_code", length = 50)
  var procedureCode: String? = null,
  @Column(name = "package_id")
  var packageId: UUID? = null,
  @Column(name = "price_qar", nullable = false, precision = 12, scale = 2)
  var priceInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "hsn_sac", length = 12)
  var hsnSac: String? = null,
  @Column(name = "tax_category", nullable = false, length = 20)
  var taxCategory: String = "EXEMPT_SERVICE",
  @Column(name = "is_active", nullable = false)
  var isActive: Boolean = true,
) : BaseEntity()

// M18: consultant share rule per doctor/service.
@Entity
@Table(name = "doctor_share_rule", schema = "billing")
class DoctorShareRule(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "doctor_id", nullable = false)
  var doctorId: UUID,
  @Column(name = "doctor_name", length = 200)
  var doctorName: String? = null,
  @Column(name = "service_code", length = 50)
  var serviceCode: String? = null,
  @Column(name = "category", length = 100)
  var category: String? = null,
  @Column(name = "share_pct", nullable = false, precision = 5, scale = 2)
  var sharePct: BigDecimal,
  @Column(name = "tds_pct", nullable = false, precision = 5, scale = 2)
  var tdsPct: BigDecimal = BigDecimal("10"),
  @Column(name = "consultant_gstin", length = 20)
  var consultantGstin: String? = null,
  @Column(name = "gst_rate_pct", nullable = false, precision = 5, scale = 2)
  var gstRatePct: BigDecimal = BigDecimal.ZERO,
  @Column(name = "gst_applicable", nullable = false)
  var gstApplicable: Boolean = false,
  @Column(name = "is_active", nullable = false)
  var isActive: Boolean = true,
) : BaseEntity()

@Entity
@Table(name = "doctor_payout", schema = "billing")
class DoctorPayout(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "doctor_id", nullable = false)
  var doctorId: UUID,
  @Column(name = "doctor_name", nullable = false, length = 200)
  var doctorName: String,
  @Column(name = "period", length = 7)
  var period: String? = null,
  @Column(name = "invoice_id")
  var invoiceId: UUID? = null,
  @Column(name = "charge_id")
  var chargeId: UUID? = null,
  @Column(name = "gross_amount_qar", nullable = false, precision = 12, scale = 2)
  var grossAmountInr: BigDecimal,
  @Column(name = "share_pct", nullable = false, precision = 5, scale = 2)
  var sharePct: BigDecimal,
  @Column(name = "share_amount_qar", nullable = false, precision = 12, scale = 2)
  var shareAmountInr: BigDecimal,
  @Column(name = "tds_pct", nullable = false, precision = 5, scale = 2)
  var tdsPct: BigDecimal = BigDecimal.ZERO,
  @Column(name = "tds_amount_qar", nullable = false, precision = 12, scale = 2)
  var tdsAmountInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "net_payout_qar", nullable = false, precision = 12, scale = 2)
  var netPayoutInr: BigDecimal,
  @Column(name = "source_type", nullable = false, length = 30)
  var sourceType: String = "MANUAL",
  @Column(name = "source_id")
  var sourceId: UUID? = null,
  @Column(name = "consultation_id")
  var consultationId: UUID? = null,
  @Column(name = "tds_section", nullable = false, length = 20)
  var tdsSection: String = "194J",
  @Column(name = "consultant_gstin", length = 20)
  var consultantGstin: String? = null,
  @Column(name = "gst_rate_pct", nullable = false, precision = 5, scale = 2)
  var gstRatePct: BigDecimal = BigDecimal.ZERO,
  @Column(name = "gst_amount_qar", nullable = false, precision = 12, scale = 2)
  var gstAmountInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "tds_record_id")
  var tdsRecordId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
  @Column(name = "paid_at")
  var paidAt: Instant? = null,
  @Column(name = "note", length = 400)
  var note: String? = null,
) : BaseEntity()

// M18: split billing allocations across patient/insurer/scheme/corporate.
@Entity
@Table(name = "split_bill_allocation", schema = "billing")
class SplitBillAllocation(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "invoice_id", nullable = false)
  var invoiceId: UUID,
  @Column(name = "payer_type", nullable = false, length = 30)
  var payerType: String,
  @Column(name = "payer_name", length = 200)
  var payerName: String? = null,
  @Column(name = "payer_id")
  var payerId: UUID? = null,
  @Column(name = "amount_qar", nullable = false, precision = 12, scale = 2)
  var amountInr: BigDecimal,
  @Column(name = "percentage", precision = 5, scale = 2)
  var percentage: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ALLOCATED",
  @Column(name = "note", length = 400)
  var note: String? = null,
) : BaseEntity()

// M18: final-bill audit checklist/findings.
@Entity
@Table(name = "final_bill_audit", schema = "billing")
class FinalBillAudit(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "invoice_id", nullable = false)
  var invoiceId: UUID,
  @Column(name = "status", nullable = false, length = 20)
  var status: String,
  @Column(name = "score", nullable = false)
  var score: Int = 100,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "findings", columnDefinition = "jsonb", nullable = false)
  var findings: JsonNode,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "checklist", columnDefinition = "jsonb", nullable = false)
  var checklist: JsonNode,
  @Column(name = "audited_by")
  var auditedBy: UUID? = null,
  @Column(name = "audited_at", nullable = false)
  var auditedAt: Instant = Instant.now(),
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
  @Column(name = "note", length = 400)
  var note: String? = null,
) : BaseEntity()

// M18: amount-tier refund approval matrix.
@Entity
@Table(name = "refund_approval_rule", schema = "billing")
class RefundApprovalRule(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "min_amount_qar", nullable = false, precision = 12, scale = 2)
  var minAmountInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "max_amount_qar", precision = 12, scale = 2)
  var maxAmountInr: BigDecimal? = null,
  @Column(name = "required_permission", nullable = false, length = 80)
  var requiredPermission: String,
  @Column(name = "level", nullable = false)
  var level: Int = 1,
  @Column(name = "is_active", nullable = false)
  var isActive: Boolean = true,
) : BaseEntity()

// M19: cashier shift handover to the next cashier.
@Entity
@Table(name = "cashier_handover", schema = "billing")
class CashierHandover(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "cashup_id")
  var cashupId: UUID? = null,
  @Column(name = "from_cashier_id", nullable = false)
  var fromCashierId: UUID,
  @Column(name = "to_cashier_id", nullable = false)
  var toCashierId: UUID,
  @Column(name = "cash_handed_qar", nullable = false, precision = 12, scale = 2)
  var cashHandedInr: BigDecimal,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "denominations", columnDefinition = "jsonb")
  var denominations: JsonNode? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "handed_at", nullable = false)
  var handedAt: Instant = Instant.now(),
  @Column(name = "acknowledged_at")
  var acknowledgedAt: Instant? = null,
  @Column(name = "note", length = 400)
  var note: String? = null,
) : BaseEntity()

// H4: e-way bill record for goods movement.
@Entity
@Table(name = "eway_bill", schema = "billing")
class EWayBill(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "invoice_id", nullable = false)
  var invoiceId: UUID,
  @Column(name = "eway_bill_no", length = 40)
  var ewayBillNo: String? = null,
  @Column(name = "transporter_name", length = 200)
  var transporterName: String? = null,
  @Column(name = "transporter_gstin", length = 20)
  var transporterGstin: String? = null,
  @Column(name = "vehicle_no", length = 30)
  var vehicleNo: String? = null,
  @Column(name = "distance_km")
  var distanceKm: Int? = null,
  @Column(name = "supply_type", nullable = false, length = 20)
  var supplyType: String = "OUTWARD",
  @Column(name = "document_no", nullable = false, length = 60)
  var documentNo: String,
  @Column(name = "document_date", nullable = false)
  var documentDate: LocalDate,
  @Column(name = "taxable_value_qar", nullable = false, precision = 12, scale = 2)
  var taxableValueInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total_value_qar", nullable = false, precision = 12, scale = 2)
  var totalValueInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "GENERATED",
  @Column(name = "valid_until")
  var validUntil: Instant? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "payload", columnDefinition = "jsonb")
  var payload: JsonNode? = null,
  @Column(name = "generated_by")
  var generatedBy: UUID? = null,
  @Column(name = "generated_at", nullable = false)
  var generatedAt: Instant = Instant.now(),
  @Column(name = "cancelled_at")
  var cancelledAt: Instant? = null,
  @Column(name = "cancel_reason", length = 400)
  var cancelReason: String? = null,
) : BaseEntity()

// H4: GST/HSN/SAC master.
@Entity
@Table(name = "hsn_sac_code", schema = "billing")
class HsnSacCode(
  @Column(name = "code", nullable = false, length = 12)
  var code: String,
  @Column(name = "description", nullable = false, length = 255)
  var description: String,
  @Column(name = "code_type", nullable = false, length = 10)
  var codeType: String,
  @Column(name = "gst_rate_pct", nullable = false, precision = 5, scale = 2)
  var gstRatePct: BigDecimal = BigDecimal.ZERO,
  @Column(name = "is_exempt", nullable = false)
  var isExempt: Boolean = false,
  @Column(name = "is_active", nullable = false)
  var isActive: Boolean = true,
) : BaseEntity()
