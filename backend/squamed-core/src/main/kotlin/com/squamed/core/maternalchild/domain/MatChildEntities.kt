package com.squamed.core.maternalchild.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "high_risk_pregnancy", schema = "maternalchild")
class MatChildHighRiskPregnancy(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "gravida")
  var gravida: Int? = null,
  @Column(name = "para")
  var para: Int? = null,
  @Column(name = "risk_factors", columnDefinition = "text")
  var riskFactors: String? = null,
  @Column(name = "risk_level", nullable = false, length = 40)
  var riskLevel: String,
  @Column(name = "edd")
  var edd: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "partogram", schema = "maternalchild")
class MatChildPartogram(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "admission_id")
  var admissionId: UUID? = null,
  @Column(name = "cervical_dilation_cm", precision = 4, scale = 1)
  var cervicalDilationCm: BigDecimal? = null,
  @Column(name = "fetal_heart_rate")
  var fetalHeartRate: Int? = null,
  @Column(name = "contractions", length = 200)
  var contractions: String? = null,
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ctg_record", schema = "maternalchild")
class MatChildCtgRecord(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "trace_summary", columnDefinition = "text")
  var traceSummary: String? = null,
  @Column(name = "category", nullable = false, length = 20)
  var category: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "delivery_record", schema = "maternalchild")
class MatChildDeliveryRecord(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "delivery_type", nullable = false, length = 20)
  var deliveryType: String,
  @Column(name = "outcome", length = 200)
  var outcome: String? = null,
  @Column(name = "baby_sex", length = 20)
  var babySex: String? = null,
  @Column(name = "birth_weight_g")
  var birthWeightG: Int? = null,
  @Column(name = "delivered_at", nullable = false)
  var deliveredAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPLETED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "mtp_case", schema = "maternalchild")
class MatChildMtpCase(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "gestation_weeks", nullable = false)
  var gestationWeeks: Int,
  @Column(name = "approval_ref", length = 120)
  var approvalRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "pcpndt_form", schema = "maternalchild")
class MatChildPcpndtForm(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "form_type", nullable = false, length = 10)
  var formType: String,
  @Column(name = "registration_no", length = 80)
  var registrationNo: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "nicu_admission", schema = "maternalchild")
class MatChildNicuAdmission(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "baby_name", length = 160)
  var babyName: String? = null,
  @Column(name = "birth_weight_g")
  var birthWeightG: Int? = null,
  @Column(name = "gestation_weeks")
  var gestationWeeks: Int? = null,
  @Column(name = "nicu_level", nullable = false, length = 20)
  var nicuLevel: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ADMITTED",
  @Column(name = "admitted_at", nullable = false)
  var admittedAt: Instant = Instant.now(),
  @Column(name = "discharged_at")
  var dischargedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "kmc_record", schema = "maternalchild")
class MatChildKmcRecord(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "mother_name", length = 160)
  var motherName: String? = null,
  @Column(name = "hours_per_day", precision = 4, scale = 1)
  var hoursPerDay: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "mcp_card_entry", schema = "maternalchild")
class MatChildMcpCardEntry(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "milestone", nullable = false, length = 160)
  var milestone: String,
  @Column(name = "due_date")
  var dueDate: LocalDate? = null,
  @Column(name = "completed", nullable = false)
  var completed: Boolean = false,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "referral_transport", schema = "maternalchild")
class MatChildReferralTransport(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "from_facility", length = 200)
  var fromFacility: String? = null,
  @Column(name = "to_facility", nullable = false, length = 200)
  var toFacility: String,
  @Column(name = "reason", columnDefinition = "text")
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "dispatched_at")
  var dispatchedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "imnci_assessment", schema = "maternalchild")
class MatChildImnciAssessment(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "age_months")
  var ageMonths: Int? = null,
  @Column(name = "danger_signs", columnDefinition = "text")
  var dangerSigns: String? = null,
  @Column(name = "classification", length = 200)
  var classification: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPLETED",
  @Column(name = "assessed_at", nullable = false)
  var assessedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "malnutrition_record", schema = "maternalchild")
class MatChildMalnutritionRecord(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "weight_for_height", length = 80)
  var weightForHeight: String? = null,
  @Column(name = "grade", nullable = false, length = 10)
  var grade: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ENROLLED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "uip_immunization", schema = "maternalchild")
class MatChildUipImmunization(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "vaccine_code", nullable = false, length = 60)
  var vaccineCode: String,
  @Column(name = "dose_number", nullable = false)
  var doseNumber: Int,
  @Column(name = "aefi", nullable = false)
  var aefi: Boolean = false,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DUE",
  @Column(name = "administered_at")
  var administeredAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "growth_chart_entry", schema = "maternalchild")
class MatChildGrowthChartEntry(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "age_months", nullable = false)
  var ageMonths: Int,
  @Column(name = "weight_kg", nullable = false, precision = 5, scale = 2)
  var weightKg: BigDecimal,
  @Column(name = "height_cm", precision = 5, scale = 2)
  var heightCm: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "paediatric_dose_check", schema = "maternalchild")
class MatChildPaediatricDoseCheck(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "drug_name", nullable = false, length = 200)
  var drugName: String,
  @Column(name = "weight_kg", nullable = false, precision = 5, scale = 2)
  var weightKg: BigDecimal,
  @Column(name = "calculated_dose", length = 120)
  var calculatedDose: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "CHECKED",
  @Column(name = "checked_at", nullable = false)
  var checkedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
