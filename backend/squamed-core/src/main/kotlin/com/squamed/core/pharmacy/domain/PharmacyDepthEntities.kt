package com.squamed.core.pharmacy.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "ipd_medication_order", schema = "pharmacy")
class IpdMedicationOrder(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "admission_id", nullable = false)
  var admissionId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "drug_id")
  var drugId: UUID? = null,
  @Column(name = "drug_name", nullable = false, length = 255)
  var drugName: String,
  @Column(name = "dose", length = 100)
  var dose: String? = null,
  @Column(name = "route", length = 60)
  var route: String? = null,
  @Column(name = "frequency", length = 60)
  var frequency: String? = null,
  @Column(name = "quantity", nullable = false)
  var quantity: Int = 1,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PRESCRIBED",
  @Column(name = "prescribed_by")
  var prescribedBy: UUID? = null,
  @Column(name = "verified_by")
  var verifiedBy: UUID? = null,
  @Column(name = "verified_at")
  var verifiedAt: Instant? = null,
  @Column(name = "dispensed_by")
  var dispensedBy: UUID? = null,
  @Column(name = "dispensed_at")
  var dispensedAt: Instant? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
  @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
  var unitPrice: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total_price", nullable = false, precision = 12, scale = 2)
  var totalPrice: BigDecimal = BigDecimal.ZERO,
  @Column(name = "billed", nullable = false)
  var billed: Boolean = false,
  @Column(name = "charge_id")
  var chargeId: UUID? = null,
  @Column(name = "invoice_id")
  var invoiceId: UUID? = null,
  @Column(name = "billed_at")
  var billedAt: Instant? = null,
  @Column(name = "ward", length = 100)
  var ward: String? = null,
  @Column(name = "bin_code", length = 60)
  var binCode: String? = null,
  @Column(name = "prescription_number", length = 80)
  var prescriptionNumber: String? = null,
  @Column(name = "prescriber_name", length = 200)
  var prescriberName: String? = null,
  @Column(name = "prescriber_reg_no", length = 80)
  var prescriberRegNo: String? = null,
) : BaseEntity()

@Entity
@Table(name = "iv_admixture", schema = "pharmacy")
class IvAdmixture(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "admission_id")
  var admissionId: UUID? = null,
  @Column(name = "order_id")
  var orderId: UUID? = null,
  @Column(name = "base_fluid", nullable = false, length = 120)
  var baseFluid: String,
  @Column(name = "volume_ml", nullable = false)
  var volumeMl: Int = 100,
  @Column(name = "additives", length = 600)
  var additives: String? = null,
  @Column(name = "diluent", length = 120)
  var diluent: String? = null,
  @Column(name = "rate_ml_hr", precision = 8, scale = 2)
  var rateMlHr: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PREPARED",
  @Column(name = "prepared_by")
  var preparedBy: UUID? = null,
  @Column(name = "prepared_at", nullable = false)
  var preparedAt: Instant = Instant.now(),
  @Column(name = "checked_by")
  var checkedBy: UUID? = null,
  @Column(name = "checked_at")
  var checkedAt: Instant? = null,
  @Column(name = "beyond_use_at")
  var beyondUseAt: Instant? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ndps_register", schema = "pharmacy")
class NdpsRegisterEntry(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "drug_id")
  var drugId: UUID? = null,
  @Column(name = "drug_name", nullable = false, length = 255)
  var drugName: String,
  @Column(name = "batch_number", length = 100)
  var batchNumber: String? = null,
  @Column(name = "transaction_type", nullable = false, length = 20)
  var transactionType: String,
  @Column(name = "quantity_in", nullable = false)
  var quantityIn: Int = 0,
  @Column(name = "quantity_out", nullable = false)
  var quantityOut: Int = 0,
  @Column(name = "balance_after", nullable = false)
  var balanceAfter: Int = 0,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "prescriber", length = 200)
  var prescriber: String? = null,
  @Column(name = "witness_name", length = 200)
  var witnessName: String? = null,
  @Column(name = "reference_number", length = 120)
  var referenceNumber: String? = null,
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
  @Column(name = "recorded_by")
  var recordedBy: UUID? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "cold_chain_log", schema = "pharmacy")
class ColdChainLog(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "location", nullable = false, length = 120)
  var location: String,
  @Column(name = "equipment_name", length = 120)
  var equipmentName: String? = null,
  @Column(name = "temperature_c", nullable = false, precision = 6, scale = 2)
  var temperatureC: BigDecimal,
  @Column(name = "min_c", nullable = false, precision = 6, scale = 2)
  var minC: BigDecimal = BigDecimal("2.00"),
  @Column(name = "max_c", nullable = false, precision = 6, scale = 2)
  var maxC: BigDecimal = BigDecimal("8.00"),
  @Column(name = "humidity_pct", precision = 5, scale = 2)
  var humidityPct: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OK",
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
  @Column(name = "recorded_by")
  var recordedBy: UUID? = null,
  @Column(name = "corrective_action", length = 600)
  var correctiveAction: String? = null,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "auto_reorder_rule", schema = "pharmacy")
class AutoReorderRule(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "drug_id")
  var drugId: UUID? = null,
  @Column(name = "drug_name", nullable = false, length = 255)
  var drugName: String,
  @Column(name = "stock_id")
  var stockId: UUID? = null,
  @Column(name = "threshold_qty", nullable = false)
  var thresholdQty: Int,
  @Column(name = "reorder_qty", nullable = false)
  var reorderQty: Int,
  @Column(name = "enabled", nullable = false)
  var enabled: Boolean = true,
  @Column(name = "lead_days", nullable = false)
  var leadDays: Int = 3,
  @Column(name = "last_triggered_at")
  var lastTriggeredAt: Instant? = null,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "substitution_rule", schema = "pharmacy")
class SubstitutionRule(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "from_drug_id")
  var fromDrugId: UUID? = null,
  @Column(name = "from_drug_name", nullable = false, length = 255)
  var fromDrugName: String,
  @Column(name = "to_drug_id")
  var toDrugId: UUID? = null,
  @Column(name = "to_drug_name", nullable = false, length = 255)
  var toDrugName: String,
  @Column(name = "reason", length = 400)
  var reason: String? = null,
  @Column(name = "approved", nullable = false)
  var approved: Boolean = false,
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "prescription_audit", schema = "pharmacy")
class PrescriptionAudit(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "prescription_id")
  var prescriptionId: UUID? = null,
  @Column(name = "dispensation_id")
  var dispensationId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "audit_type", nullable = false, length = 30)
  var auditType: String = "CLINICAL",
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String = "MEDIUM",
  @Column(name = "finding", nullable = false, length = 600)
  var finding: String,
  @Column(name = "recommendation", length = 600)
  var recommendation: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "auditor_id")
  var auditorId: UUID? = null,
  @Column(name = "audited_at", nullable = false)
  var auditedAt: Instant = Instant.now(),
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
  @Column(name = "resolution_notes", length = 600)
  var resolutionNotes: String? = null,
) : BaseEntity()
