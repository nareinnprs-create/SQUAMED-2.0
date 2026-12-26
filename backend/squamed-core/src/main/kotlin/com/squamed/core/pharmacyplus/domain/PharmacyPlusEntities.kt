package com.squamed.core.pharmacyplus.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "compounding_order", schema = "pharmacyplus")
class PharmacyPlusCompoundingOrder(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "order_type", nullable = false, length = 20)
  var orderType: String,
  @Column(name = "formula", nullable = false, columnDefinition = "text")
  var formula: String,
  @Column(name = "dose", length = 120)
  var dose: String? = null,
  @Column(name = "prepared_by")
  var preparedBy: UUID? = null,
  @Column(name = "checked_by")
  var checkedBy: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ORDERED",
  @Column(name = "prepared_at")
  var preparedAt: Instant? = null,
  @Column(name = "expiry_at")
  var expiryAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "unit_dose_cart", schema = "pharmacyplus")
class PharmacyPlusUnitDoseCart(
  hospitalId: UUID,
  @Column(name = "ward", nullable = false, length = 120)
  var ward: String,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "drug_name", nullable = false, length = 200)
  var drugName: String,
  @Column(name = "dose", nullable = false, length = 120)
  var dose: String,
  @Column(name = "frequency", length = 80)
  var frequency: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "filled_by")
  var filledBy: UUID? = null,
  @Column(name = "verified_by")
  var verifiedBy: UUID? = null,
  @Column(name = "filled_at")
  var filledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ndps_register", schema = "pharmacyplus")
class PharmacyPlusNdpsRegister(
  hospitalId: UUID,
  @Column(name = "drug_name", nullable = false, length = 200)
  var drugName: String,
  @Column(name = "batch_no", length = 80)
  var batchNo: String? = null,
  @Column(name = "quantity", nullable = false, precision = 12, scale = 2)
  var quantity: BigDecimal,
  @Column(name = "transaction_type", nullable = false, length = 20)
  var transactionType: String,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "witness_id")
  var witnessId: UUID? = null,
  @Column(name = "recorded_by")
  var recordedBy: UUID? = null,
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "schedule_h_register", schema = "pharmacyplus")
class PharmacyPlusScheduleHRegister(
  hospitalId: UUID,
  @Column(name = "drug_name", nullable = false, length = 200)
  var drugName: String,
  @Column(name = "schedule_class", nullable = false, length = 10)
  var scheduleClass: String,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "prescriber_name", length = 160)
  var prescriberName: String? = null,
  @Column(name = "quantity", nullable = false, precision = 12, scale = 2)
  var quantity: BigDecimal,
  @Column(name = "dispensed_by")
  var dispensedBy: UUID? = null,
  @Column(name = "dispensed_at", nullable = false)
  var dispensedAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DISPENSED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "clinical_med_rec", schema = "pharmacyplus")
class PharmacyPlusClinicalMedRec(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "encounter_id")
  var encounterId: UUID? = null,
  @Column(name = "medication_list", columnDefinition = "text")
  var medicationList: String? = null,
  @Column(name = "discrepancies", columnDefinition = "text")
  var discrepancies: String? = null,
  @Column(name = "recommendations", columnDefinition = "text")
  var recommendations: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "reviewed_by")
  var reviewedBy: UUID? = null,
  @Column(name = "reviewed_at")
  var reviewedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "drug_interaction_check", schema = "pharmacyplus")
class PharmacyPlusDrugInteractionCheck(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "drug_a", nullable = false, length = 200)
  var drugA: String,
  @Column(name = "drug_b", nullable = false, length = 200)
  var drugB: String,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String,
  @Column(name = "recommendation", columnDefinition = "text")
  var recommendation: String? = null,
  @Column(name = "override_reason", columnDefinition = "text")
  var overrideReason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "FLAGGED",
  @Column(name = "checked_at", nullable = false)
  var checkedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "pharmacy_return", schema = "pharmacyplus")
class PharmacyPlusReturn(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "drug_name", nullable = false, length = 200)
  var drugName: String,
  @Column(name = "quantity", nullable = false, precision = 12, scale = 2)
  var quantity: BigDecimal,
  @Column(name = "reason", columnDefinition = "text")
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
