package com.squamed.core.pharmacyops.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity(name = "PharmacyOpsAdrReport")
@Table(name = "adr_report", schema = "pharmacyops")
class AdrReport(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "drug_name", nullable = false, length = 255)
  var drugName: String,
  @Column(name = "batch_number", length = 100)
  var batchNumber: String? = null,
  @Column(name = "reaction_description", nullable = false)
  var reactionDescription: String,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String = "MILD",
  @Column(name = "seriousness", nullable = false, length = 20)
  var seriousness: String = "NON_SERIOUS",
  @Column(name = "reporter_name", nullable = false, length = 200)
  var reporterName: String,
  @Column(name = "status", nullable = false, length = 30)
  var status: String = "DRAFT",
  @Column(name = "pvpi_reference", length = 120)
  var pvpiReference: String? = null,
  @Column(name = "reported_at")
  var reportedAt: Instant? = null,
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()

@Entity(name = "PharmacyOpsDrugRecall")
@Table(name = "drug_recall", schema = "pharmacyops")
class PharmacyOpsDrugRecall(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "drug_name", nullable = false, length = 255)
  var drugName: String,
  @Column(name = "batch_number", length = 100)
  var batchNumber: String? = null,
  @Column(name = "manufacturer", length = 200)
  var manufacturer: String? = null,
  @Column(name = "recall_class", nullable = false, length = 20)
  var recallClass: String = "CLASS_II",
  @Column(name = "reason")
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "initiated_at", nullable = false)
  var initiatedAt: Instant = Instant.now(),
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
  @Column(name = "affected_quantity", nullable = false, precision = 14, scale = 2)
  var affectedQuantity: BigDecimal = BigDecimal.ZERO,
  @Column(name = "recovered_quantity", nullable = false, precision = 14, scale = 2)
  var recoveredQuantity: BigDecimal = BigDecimal.ZERO,
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()

@Entity(name = "PharmacyOpsExpiryQuarantine")
@Table(name = "expiry_quarantine", schema = "pharmacyops")
class ExpiryQuarantine(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "stock_id")
  var stockId: UUID? = null,
  @Column(name = "drug_name", nullable = false, length = 255)
  var drugName: String,
  @Column(name = "batch_number", length = 100)
  var batchNumber: String? = null,
  @Column(name = "expiry_date")
  var expiryDate: LocalDate? = null,
  @Column(name = "quantity", nullable = false, precision = 14, scale = 2)
  var quantity: BigDecimal = BigDecimal.ZERO,
  @Column(name = "location", length = 120)
  var location: String? = null,
  @Column(name = "status", nullable = false, length = 30)
  var status: String = "QUARANTINED",
  @Column(name = "action_date")
  var actionDate: LocalDate? = null,
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()

@Entity(name = "PharmacyOpsControlledSubstanceAudit")
@Table(name = "controlled_substance_audit", schema = "pharmacyops")
class ControlledSubstanceAudit(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "register_type", nullable = false, length = 20)
  var registerType: String,
  @Column(name = "audit_date", nullable = false)
  var auditDate: LocalDate = LocalDate.now(),
  @Column(name = "opening_balance", nullable = false, precision = 14, scale = 2)
  var openingBalance: BigDecimal = BigDecimal.ZERO,
  @Column(name = "received_qty", nullable = false, precision = 14, scale = 2)
  var receivedQty: BigDecimal = BigDecimal.ZERO,
  @Column(name = "dispensed_qty", nullable = false, precision = 14, scale = 2)
  var dispensedQty: BigDecimal = BigDecimal.ZERO,
  @Column(name = "closing_balance", nullable = false, precision = 14, scale = 2)
  var closingBalance: BigDecimal = BigDecimal.ZERO,
  @Column(name = "variance", nullable = false, precision = 14, scale = 2)
  var variance: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "BALANCED",
  @Column(name = "audited_by")
  var auditedBy: UUID? = null,
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()

@Entity(name = "PharmacyOpsGenericSubstitution")
@Table(name = "generic_substitution", schema = "pharmacyops")
class GenericSubstitution(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "prescribed_drug", nullable = false, length = 255)
  var prescribedDrug: String,
  @Column(name = "substituted_drug", nullable = false, length = 255)
  var substitutedDrug: String,
  @Column(name = "jan_aushadhi", nullable = false)
  var janAushadhi: Boolean = false,
  @Column(name = "price_saved_inr", nullable = false, precision = 14, scale = 2)
  var priceSavedInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "doctor_approval", nullable = false)
  var doctorApproval: Boolean = false,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()

@Entity(name = "PharmacyOpsColdChainLog")
@Table(name = "cold_chain_log", schema = "pharmacyops")
class PharmacyOpsColdChainLog(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "location", nullable = false, length = 120)
  var location: String,
  @Column(name = "equipment_name", nullable = false, length = 200)
  var equipmentName: String,
  @Column(name = "temperature_c", nullable = false, precision = 6, scale = 2)
  var temperatureC: BigDecimal,
  @Column(name = "min_c", nullable = false, precision = 6, scale = 2)
  var minC: BigDecimal = BigDecimal("2.00"),
  @Column(name = "max_c", nullable = false, precision = 6, scale = 2)
  var maxC: BigDecimal = BigDecimal("8.00"),
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OK",
  @Column(name = "corrective_action")
  var correctiveAction: String? = null,
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()
