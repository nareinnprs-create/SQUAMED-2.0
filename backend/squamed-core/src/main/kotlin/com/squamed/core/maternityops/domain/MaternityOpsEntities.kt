package com.squamed.core.maternityops.domain

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "high_risk_pregnancy", schema = "maternityops")
class HighRiskPregnancy(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "gravida") var gravida: Int? = null,
  @Column(name = "para") var para: Int? = null,
  @Column(name = "lmp") var lmp: LocalDate? = null,
  @Column(name = "edd") var edd: LocalDate? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "risk_factors", columnDefinition = "jsonb") var riskFactors: JsonNode? = null,
  @Column(name = "risk_level", nullable = false, length = 20) var riskLevel: String = "LOW",
  @Column(name = "status", nullable = false, length = 20) var status: String = "ACTIVE",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "partogram_record", schema = "maternityops")
class PartogramRecord(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "admission_id") var admissionId: UUID? = null,
  @Column(name = "recorded_at", nullable = false) var recordedAt: Instant = Instant.now(),
  @Column(name = "cervical_dilation_cm") var cervicalDilationCm: Double? = null,
  @Column(name = "fetal_heart_rate") var fetalHeartRate: Int? = null,
  @Column(name = "contractions_per_10min") var contractionsPer10Min: Int? = null,
  @Column(name = "membrane_status", length = 40) var membraneStatus: String? = null,
  @Column(name = "bp_systolic") var bpSystolic: Int? = null,
  @Column(name = "bp_diastolic") var bpDiastolic: Int? = null,
  @Column(name = "temperature") var temperature: Double? = null,
  @Column(name = "urine_output") var urineOutput: Double? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "delivery_record", schema = "maternityops")
class MaternityDeliveryRecord(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "admission_id") var admissionId: UUID? = null,
  @Column(name = "delivery_type", nullable = false, length = 20) var deliveryType: String,
  @Column(name = "outcome", nullable = false, length = 20) var outcome: String,
  @Column(name = "baby_sex", length = 20) var babySex: String? = null,
  @Column(name = "birth_weight_kg") var birthWeightKg: Double? = null,
  @Column(name = "apgar_1") var apgar1: Int? = null,
  @Column(name = "apgar_5") var apgar5: Int? = null,
  @Column(name = "delivered_at", nullable = false) var deliveredAt: Instant = Instant.now(),
  @Column(name = "blood_loss_ml") var bloodLossMl: Int? = null,
  @Column(name = "placenta_complete", nullable = false) var placentaComplete: Boolean = false,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "mtp_record", schema = "maternityops")
class MtpRecord(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "mtp_number", nullable = false, length = 60) var mtpNumber: String,
  @Column(name = "gestation_weeks") var gestationWeeks: Double? = null,
  @Column(name = "indication") var indication: String? = null,
  @Column(name = "method", length = 120) var method: String? = null,
  @Column(name = "consent_recorded", nullable = false) var consentRecorded: Boolean = false,
  @Column(name = "pc_pndt_compliant", nullable = false) var pcPndtCompliant: Boolean = false,
  @Column(name = "performed_at") var performedAt: Instant? = null,
  @Column(name = "performed_by", length = 200) var performedBy: String? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "nicu_admission", schema = "maternityops")
class MaternityNicuAdmission(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "admission_id") var admissionId: UUID? = null,
  @Column(name = "birth_weight_kg") var birthWeightKg: Double? = null,
  @Column(name = "gestational_age_weeks") var gestationalAgeWeeks: Double? = null,
  @Column(name = "nicu_level", nullable = false, length = 20) var nicuLevel: String = "LEVEL_II",
  @Column(name = "status", nullable = false, length = 20) var status: String = "ADMITTED",
  @Column(name = "admitted_at", nullable = false) var admittedAt: Instant = Instant.now(),
  @Column(name = "discharged_at") var dischargedAt: Instant? = null,
  @Column(name = "kmc_started", nullable = false) var kmcStarted: Boolean = false,
  @Column(name = "immunization_due_date") var immunizationDueDate: LocalDate? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()
