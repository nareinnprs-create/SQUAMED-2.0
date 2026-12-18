package com.squamed.core.oncology.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "diagnosis", schema = "oncology")
class OncologyDiagnosis(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "cancer_type", nullable = false, length = 255) var cancerType: String,
  @Column(name = "primary_site", length = 150) var primarySite: String? = null,
  @Column(name = "histology", length = 150) var histology: String? = null,
  @Column(name = "icd_code", length = 20) var icdCode: String? = null,
  @Column(name = "staging_system", length = 30) var stagingSystem: String? = null,
  @Column(name = "tnm_t", length = 20) var tnmT: String? = null,
  @Column(name = "tnm_n", length = 20) var tnmN: String? = null,
  @Column(name = "tnm_m", length = 20) var tnmM: String? = null,
  @Column(name = "overall_stage", length = 30) var overallStage: String? = null,
  @Column(name = "grade", length = 20) var grade: String? = null,
  @Column(name = "diagnosis_date") var diagnosisDate: LocalDate? = null,
  @Column(name = "oncologist_name", length = 255) var oncologistName: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "active",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "chemo_order", schema = "oncology")
class ChemoOrder(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "diagnosis_id") var diagnosisId: UUID? = null,
  @Column(name = "regimen_name", nullable = false, length = 255) var regimenName: String,
  @Column(name = "regimen_code", length = 50) var regimenCode: String? = null,
  @Column(name = "cycle_number", nullable = false) var cycleNumber: Int = 1,
  @Column(name = "total_cycles") var totalCycles: Int? = null,
  @Column(name = "height_cm", nullable = false) var heightCm: Double,
  @Column(name = "weight_kg", nullable = false) var weightKg: Double,
  @Column(name = "bsa_m2", nullable = false, precision = 6, scale = 4) var bsaM2: BigDecimal,
  @Column(name = "planned_date") var plannedDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "planned",
  @Column(name = "ordered_by_name", length = 255) var orderedByName: String? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "chemo_order_drug", schema = "oncology")
class ChemoOrderDrug(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "order_id", nullable = false) var orderId: UUID,
  @Column(name = "drug_name", nullable = false, length = 255) var drugName: String,
  @Column(name = "dose_per_m2", precision = 12, scale = 2) var dosePerM2: BigDecimal? = null,
  @Column(name = "dose_mg", precision = 12, scale = 2) var doseMg: BigDecimal? = null,
  @Column(name = "dose_unit", nullable = false, length = 20) var doseUnit: String = "mg",
  @Column(name = "route", nullable = false, length = 30) var route: String = "IV",
  @Column(name = "infusion_duration_min") var infusionDurationMin: Int? = null,
  @Column(name = "day_number", nullable = false) var dayNumber: Int = 1,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "pre_chemo_checklist", schema = "oncology")
class PreChemoChecklist(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "order_id", nullable = false) var orderId: UUID,
  @Column(name = "item_code", nullable = false, length = 50) var itemCode: String,
  @Column(name = "item_name", nullable = false, length = 255) var itemName: String,
  @Column(name = "category", nullable = false, length = 30) var category: String = "lab",
  @Column(name = "required", nullable = false) var required: Boolean = true,
  @Column(name = "checked", nullable = false) var checked: Boolean = false,
  @Column(name = "result_value", length = 255) var resultValue: String? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "checked_by") var checkedBy: UUID? = null,
  @Column(name = "checked_at") var checkedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "daycare_admission", schema = "oncology")
class DaycareAdmission(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "chemo_order_id") var chemoOrderId: UUID? = null,
  @Column(name = "admission_number", length = 40) var admissionNumber: String? = null,
  @Column(name = "unit_name", nullable = false, length = 100) var unitName: String = "Day Care",
  @Column(name = "resource_type", length = 20) var resourceType: String? = null,
  @Column(name = "resource_label", length = 50) var resourceLabel: String? = null,
  @Column(name = "attending_doctor", length = 255) var attendingDoctor: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "admitted",
  @Column(name = "admitted_at", nullable = false) var admittedAt: Instant = Instant.now(),
  @Column(name = "discharged_at") var dischargedAt: Instant? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "infusion_record", schema = "oncology")
class InfusionRecord(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "chemo_order_id") var chemoOrderId: UUID? = null,
  @Column(name = "daycare_admission_id") var daycareAdmissionId: UUID? = null,
  @Column(name = "drug_name", nullable = false, length = 255) var drugName: String,
  @Column(name = "dose", length = 100) var dose: String? = null,
  @Column(name = "dose_mg", precision = 12, scale = 2) var doseMg: BigDecimal? = null,
  @Column(name = "rate_ml_per_hr") var rateMlPerHr: Double? = null,
  @Column(name = "route", nullable = false, length = 30) var route: String = "IV",
  @Column(name = "start_time", nullable = false) var startTime: Instant = Instant.now(),
  @Column(name = "end_time") var endTime: Instant? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "running",
  @Column(name = "adverse_reaction") var adverseReaction: String? = null,
  @Column(name = "reaction_severity", length = 20) var reactionSeverity: String? = null,
  @Column(name = "reaction_action") var reactionAction: String? = null,
  @Column(name = "administered_by") var administeredBy: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "supportive_medication", schema = "oncology")
class SupportiveMedication(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "chemo_order_id") var chemoOrderId: UUID? = null,
  @Column(name = "drug_name", nullable = false, length = 255) var drugName: String,
  @Column(name = "dose", length = 100) var dose: String? = null,
  @Column(name = "route", length = 30) var route: String? = null,
  @Column(name = "frequency", length = 100) var frequency: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "planned",
  @Column(name = "given_at") var givenAt: Instant? = null,
  @Column(name = "given_by") var givenBy: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "follow_up", schema = "oncology")
class OncologyFollowUp(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "diagnosis_id") var diagnosisId: UUID? = null,
  @Column(name = "chemo_order_id") var chemoOrderId: UUID? = null,
  @Column(name = "follow_up_date", nullable = false) var followUpDate: LocalDate,
  @Column(name = "purpose", length = 255) var purpose: String? = null,
  @Column(name = "clinician_name", length = 255) var clinicianName: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "scheduled",
  @Column(name = "outcome") var outcome: String? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()
