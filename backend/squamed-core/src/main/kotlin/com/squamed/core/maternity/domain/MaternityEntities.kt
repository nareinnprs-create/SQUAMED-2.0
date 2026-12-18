package com.squamed.core.maternity.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "anc_registration", schema = "maternity")
class AncRegistration(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "gravida", nullable = false) var gravida: Int,
  @Column(name = "para", nullable = false) var para: Int = 0,
  @Column(name = "abortions", nullable = false) var abortions: Int = 0,
  @Column(name = "living_children", nullable = false) var livingChildren: Int = 0,
  @Column(name = "lmp_date") var lmpDate: LocalDate? = null,
  @Column(name = "edd_date") var eddDate: LocalDate? = null,
  @Column(name = "height_cm") var heightCm: Double? = null,
  @Column(name = "booking_weight_kg") var bookingWeightKg: Double? = null,
  @Column(name = "blood_group", length = 10) var bloodGroup: String? = null,
  @Column(name = "risk_factors") var riskFactors: String? = null,
  @Column(name = "high_risk", nullable = false) var highRisk: Boolean = false,
  @Column(name = "status", nullable = false, length = 20) var status: String = "active",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "anc_visit", schema = "maternity")
class AncVisit(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "registration_id", nullable = false) var registrationId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "visit_date", nullable = false) var visitDate: LocalDate = LocalDate.now(),
  @Column(name = "gestational_age_weeks") var gestationalAgeWeeks: Int? = null,
  @Column(name = "weight_kg") var weightKg: Double? = null,
  @Column(name = "bp_systolic") var bpSystolic: Int? = null,
  @Column(name = "bp_diastolic") var bpDiastolic: Int? = null,
  @Column(name = "urine_albumin", length = 20) var urineAlbumin: String? = null,
  @Column(name = "urine_sugar", length = 20) var urineSugar: String? = null,
  @Column(name = "hemoglobin") var hemoglobin: Double? = null,
  @Column(name = "fundal_height_cm") var fundalHeightCm: Double? = null,
  @Column(name = "fetal_heart_rate") var fetalHeartRate: Int? = null,
  @Column(name = "risk_factors") var riskFactors: String? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "labour_admission", schema = "maternity")
class LabourAdmission(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "registration_id") var registrationId: UUID? = null,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "admission_id") var admissionId: UUID? = null,
  @Column(name = "admitted_at", nullable = false) var admittedAt: Instant = Instant.now(),
  @Column(name = "gestation_weeks") var gestationWeeks: Int? = null,
  @Column(name = "cervical_dilation_cm") var cervicalDilationCm: Double? = null,
  @Column(name = "effacement_percent") var effacementPercent: Int? = null,
  @Column(name = "station", length = 20) var station: String? = null,
  @Column(name = "membrane_status", length = 20) var membraneStatus: String? = null,
  @Column(name = "contractions_per_10min") var contractionsPer10Min: Int? = null,
  @Column(name = "fetal_heart_rate") var fetalHeartRate: Int? = null,
  @Column(name = "bp_systolic") var bpSystolic: Int? = null,
  @Column(name = "bp_diastolic") var bpDiastolic: Int? = null,
  @Column(name = "risk_factors") var riskFactors: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "admitted",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "partogram_entry", schema = "maternity")
class PartogramEntry(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "labour_admission_id", nullable = false) var labourAdmissionId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "recorded_at", nullable = false) var recordedAt: Instant = Instant.now(),
  @Column(name = "cervical_dilation_cm") var cervicalDilationCm: Double? = null,
  @Column(name = "descent_station", length = 20) var descentStation: String? = null,
  @Column(name = "effacement_percent") var effacementPercent: Int? = null,
  @Column(name = "contractions_per_10min") var contractionsPer10Min: Int? = null,
  @Column(name = "contraction_duration_sec") var contractionDurationSec: Int? = null,
  @Column(name = "fetal_heart_rate") var fetalHeartRate: Int? = null,
  @Column(name = "bp_systolic") var bpSystolic: Int? = null,
  @Column(name = "bp_diastolic") var bpDiastolic: Int? = null,
  @Column(name = "pulse") var pulse: Int? = null,
  @Column(name = "temperature") var temperature: Double? = null,
  @Column(name = "urine_output_ml") var urineOutputMl: Int? = null,
  @Column(name = "amniotic_fluid", length = 30) var amnioticFluid: String? = null,
  @Column(name = "oxytocin_units") var oxytocinUnits: Double? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "delivery_record", schema = "maternity")
class DeliveryRecord(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "labour_admission_id") var labourAdmissionId: UUID? = null,
  @Column(name = "registration_id") var registrationId: UUID? = null,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "delivered_at", nullable = false) var deliveredAt: Instant = Instant.now(),
  @Column(name = "delivery_mode", nullable = false, length = 20) var deliveryMode: String = "normal",
  @Column(name = "presentation", length = 50) var presentation: String? = null,
  @Column(name = "outcome", nullable = false, length = 20) var outcome: String = "live_birth",
  @Column(name = "blood_loss_ml") var bloodLossMl: Int? = null,
  @Column(name = "episiotomy", nullable = false) var episiotomy: Boolean = false,
  @Column(name = "perineal_tear", length = 30) var perinealTear: String? = null,
  @Column(name = "complications") var complications: String? = null,
  @Column(name = "apgar_1") var apgar1: Int? = null,
  @Column(name = "apgar_5") var apgar5: Int? = null,
  @Column(name = "conducted_by") var conductedBy: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "newborn_record", schema = "maternity")
class NewbornRecord(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "delivery_record_id", nullable = false) var deliveryRecordId: UUID,
  @Column(name = "mother_patient_id", nullable = false) var motherPatientId: UUID,
  @Column(name = "baby_patient_id") var babyPatientId: UUID? = null,
  @Column(name = "sex", length = 10) var sex: String? = null,
  @Column(name = "weight_kg") var weightKg: Double? = null,
  @Column(name = "length_cm") var lengthCm: Double? = null,
  @Column(name = "head_circumference_cm") var headCircumferenceCm: Double? = null,
  @Column(name = "apgar_1") var apgar1: Int? = null,
  @Column(name = "apgar_5") var apgar5: Int? = null,
  @Column(name = "apgar_10") var apgar10: Int? = null,
  @Column(name = "resuscitation", length = 120) var resuscitation: String? = null,
  @Column(name = "feeding_type", length = 30) var feedingType: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "stable",
  @Column(name = "nicu_admitted", nullable = false) var nicuAdmitted: Boolean = false,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "postnatal_care", schema = "maternity")
class PostnatalCare(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "registration_id") var registrationId: UUID? = null,
  @Column(name = "delivery_record_id") var deliveryRecordId: UUID? = null,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "care_date", nullable = false) var careDate: LocalDate = LocalDate.now(),
  @Column(name = "bp_systolic") var bpSystolic: Int? = null,
  @Column(name = "bp_diastolic") var bpDiastolic: Int? = null,
  @Column(name = "pulse") var pulse: Int? = null,
  @Column(name = "temperature") var temperature: Double? = null,
  @Column(name = "uterus_involution", length = 60) var uterusInvolution: String? = null,
  @Column(name = "lochia", length = 60) var lochia: String? = null,
  @Column(name = "perineum", length = 120) var perineum: String? = null,
  @Column(name = "breastfeeding", length = 60) var breastfeeding: String? = null,
  @Column(name = "pain_score") var painScore: Int? = null,
  @Column(name = "complications") var complications: String? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "maternity_discharge", schema = "maternity")
class MaternityDischarge(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "registration_id") var registrationId: UUID? = null,
  @Column(name = "delivery_record_id") var deliveryRecordId: UUID? = null,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "admission_id") var admissionId: UUID? = null,
  @Column(name = "discharged_at", nullable = false) var dischargedAt: Instant = Instant.now(),
  @Column(name = "discharge_type", nullable = false, length = 30) var dischargeType: String = "routine",
  @Column(name = "mother_condition") var motherCondition: String? = null,
  @Column(name = "baby_condition") var babyCondition: String? = null,
  @Column(name = "follow_up_date") var followUpDate: LocalDate? = null,
  @Column(name = "follow_up_plan") var followUpPlan: String? = null,
  @Column(name = "medications") var medications: String? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "nicu_admission", schema = "maternity")
class NicuAdmission(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "newborn_record_id") var newbornRecordId: UUID? = null,
  @Column(name = "patient_id") var patientId: UUID? = null,
  @Column(name = "mother_patient_id") var motherPatientId: UUID? = null,
  @Column(name = "baby_name", length = 150) var babyName: String? = null,
  @Column(name = "admitted_at", nullable = false) var admittedAt: Instant = Instant.now(),
  @Column(name = "indication") var indication: String? = null,
  @Column(name = "birth_weight_kg") var birthWeightKg: Double? = null,
  @Column(name = "current_weight_kg") var currentWeightKg: Double? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "admitted",
  @Column(name = "bed_label", length = 60) var bedLabel: String? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "nicu_vitals", schema = "maternity")
class NicuVitals(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "nicu_admission_id", nullable = false) var nicuAdmissionId: UUID,
  @Column(name = "recorded_at", nullable = false) var recordedAt: Instant = Instant.now(),
  @Column(name = "temperature") var temperature: Double? = null,
  @Column(name = "heart_rate") var heartRate: Int? = null,
  @Column(name = "respiratory_rate") var respiratoryRate: Int? = null,
  @Column(name = "spo2") var spo2: Int? = null,
  @Column(name = "bp_systolic") var bpSystolic: Int? = null,
  @Column(name = "bp_diastolic") var bpDiastolic: Int? = null,
  @Column(name = "weight_kg") var weightKg: Double? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "nicu_feed", schema = "maternity")
class NicuFeed(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "nicu_admission_id", nullable = false) var nicuAdmissionId: UUID,
  @Column(name = "fed_at", nullable = false) var fedAt: Instant = Instant.now(),
  @Column(name = "feed_type", length = 30) var feedType: String? = null,
  @Column(name = "route", length = 20) var route: String? = null,
  @Column(name = "volume_ml") var volumeMl: Double? = null,
  @Column(name = "tolerance", length = 120) var tolerance: String? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "nicu_ventilation", schema = "maternity")
class NicuVentilation(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "nicu_admission_id", nullable = false) var nicuAdmissionId: UUID,
  @Column(name = "recorded_at", nullable = false) var recordedAt: Instant = Instant.now(),
  @Column(name = "mode", nullable = false, length = 30) var mode: String = "room_air",
  @Column(name = "fio2_percent") var fio2Percent: Int? = null,
  @Column(name = "peep") var peep: Double? = null,
  @Column(name = "rate") var rate: Int? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "active",
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
) : BaseEntity()
