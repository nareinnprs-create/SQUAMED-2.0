package com.squamed.core.clinicalsafety.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** India clinical audit: structured age estimation when DOB is unknown (dental/radiographic/physical). */
@Entity
@Table(name = "age_estimation", schema = "clinical")
class AgeEstimation(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "estimated_age_years", nullable = false) var estimatedAgeYears: Int,
  @Column(name = "estimated_dob") var estimatedDob: LocalDate? = null,
  @Column(name = "method", nullable = false, length = 60) var method: String,
  @Column(name = "confidence", length = 20) var confidence: String? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
  @Column(name = "recorded_at", nullable = false) var recordedAt: Instant = Instant.now(),
) : BaseEntity()

/** India clinical audit: structured death summary (cause chain, MLC, informant, finalization). */
@Entity
@Table(name = "death_summary", schema = "clinical")
class DeathSummary(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "encounter_id") var encounterId: UUID? = null,
  @Column(name = "admission_id") var admissionId: UUID? = null,
  @Column(name = "death_datetime", nullable = false) var deathDateTime: Instant = Instant.now(),
  @Column(name = "death_type", length = 40) var deathType: String? = null,
  @Column(name = "immediate_cause", nullable = false, length = 400) var immediateCause: String,
  @Column(name = "antecedent_cause", length = 400) var antecedentCause: String? = null,
  @Column(name = "underlying_cause", length = 400) var underlyingCause: String? = null,
  @Column(name = "duration_of_illness", length = 120) var durationOfIllness: String? = null,
  @Column(name = "manner_of_death", length = 40) var mannerOfDeath: String? = null,
  @Column(name = "place_of_death", length = 80) var placeOfDeath: String? = null,
  @Column(name = "mlc_number", length = 80) var mlcNumber: String? = null,
  @Column(name = "postmortem_required", nullable = false) var postmortemRequired: Boolean = false,
  @Column(name = "informant_name", length = 160) var informantName: String? = null,
  @Column(name = "informant_relation", length = 60) var informantRelation: String? = null,
  @Column(name = "informant_phone", length = 30) var informantPhone: String? = null,
  @Column(name = "body_handed_to", length = 160) var bodyHandedTo: String? = null,
  @Column(name = "declared_by_doctor_id") var declaredByDoctorId: UUID? = null,
  @Column(name = "declared_by_doctor_name", length = 160) var declaredByDoctorName: String? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "draft",
  @Column(name = "finalized_at") var finalizedAt: Instant? = null,
  @Column(name = "finalized_by") var finalizedBy: UUID? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
  @Column(name = "recorded_at", nullable = false) var recordedAt: Instant = Instant.now(),
) : BaseEntity()

/** India clinical audit: DAMA/LAMA risk-explained consent with relative/witness capture. */
@Entity
@Table(name = "dama_consent", schema = "clinical")
class DamaConsent(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "encounter_id") var encounterId: UUID? = null,
  @Column(name = "admission_id") var admissionId: UUID? = null,
  @Column(name = "consent_type", nullable = false, length = 20) var consentType: String = "DAMA",
  @Column(name = "reason_category", length = 80) var reasonCategory: String? = null,
  @Column(name = "reason_detail") var reasonDetail: String? = null,
  @Column(name = "risks_explained", nullable = false) var risksExplained: String,
  @Column(name = "risks_acknowledged", nullable = false) var risksAcknowledged: Boolean = false,
  @Column(name = "understanding_confirmed", nullable = false) var understandingConfirmed: Boolean = false,
  @Column(name = "capacity_assessed", nullable = false) var capacityAssessed: Boolean = false,
  @Column(name = "consent_by", nullable = false, length = 30) var consentBy: String,
  @Column(name = "relative_name", length = 160) var relativeName: String? = null,
  @Column(name = "relative_relation", length = 60) var relativeRelation: String? = null,
  @Column(name = "relative_phone", length = 30) var relativePhone: String? = null,
  @Column(name = "witness_name", length = 160) var witnessName: String? = null,
  @Column(name = "doctor_id") var doctorId: UUID? = null,
  @Column(name = "doctor_name", length = 160) var doctorName: String? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "signed_at", nullable = false) var signedAt: Instant = Instant.now(),
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
  @Column(name = "recorded_at", nullable = false) var recordedAt: Instant = Instant.now(),
) : BaseEntity()

/** India clinical audit: referral-to-higher-centre packet with a generated clinical snapshot. */
@Entity
@Table(name = "referral_packet", schema = "clinical")
class ReferralPacket(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "referral_id") var referralId: UUID? = null,
  @Column(name = "encounter_id", nullable = false) var encounterId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "target_facility", nullable = false, length = 200) var targetFacility: String,
  @Column(name = "referral_level", length = 40) var referralLevel: String? = null,
  @Column(name = "reason_for_referral", nullable = false) var reasonForReferral: String,
  @Column(name = "diagnosis_summary") var diagnosisSummary: String? = null,
  @Column(name = "vitals_snapshot_json", columnDefinition = "TEXT") var vitalsSnapshotJson: String? = null,
  @Column(name = "investigations_summary") var investigationsSummary: String? = null,
  @Column(name = "treatment_given") var treatmentGiven: String? = null,
  @Column(name = "medications_json", columnDefinition = "TEXT") var medicationsJson: String? = null,
  @Column(name = "allergies", length = 800) var allergies: String? = null,
  @Column(name = "pregnancy_status", length = 80) var pregnancyStatus: String? = null,
  @Column(name = "consent_obtained", nullable = false) var consentObtained: Boolean = false,
  @Column(name = "transport_mode", length = 80) var transportMode: String? = null,
  @Column(name = "escort_details", length = 300) var escortDetails: String? = null,
  @Column(name = "receiving_facility_contact", length = 200) var receivingFacilityContact: String? = null,
  @Column(name = "referring_doctor_id") var referringDoctorId: UUID? = null,
  @Column(name = "referring_doctor_name", length = 160) var referringDoctorName: String? = null,
  @Column(name = "referring_doctor_registration", length = 60) var referringDoctorRegistration: String? = null,
  @Column(name = "packet_status", nullable = false, length = 20) var packetStatus: String = "draft",
  @Column(name = "sent_at") var sentAt: Instant? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

/** India clinical audit: outcome registry feeding NABH/quality indicators. */
@Entity
@Table(name = "outcome_registry_event", schema = "clinical")
class OutcomeRegistryEvent(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "encounter_id") var encounterId: UUID? = null,
  @Column(name = "admission_id") var admissionId: UUID? = null,
  @Column(name = "event_type", nullable = false, length = 40) var eventType: String,
  @Column(name = "event_date", nullable = false) var eventDate: LocalDate = LocalDate.now(),
  @Column(name = "category", length = 80) var category: String? = null,
  @Column(name = "severity", length = 40) var severity: String? = null,
  @Column(name = "outcome", length = 80) var outcome: String? = null,
  @Column(name = "readmission_within_days") var readmissionWithinDays: Int? = null,
  @Column(name = "ssi_grade", length = 20) var ssiGrade: String? = null,
  @Column(name = "reaction_type", length = 80) var reactionType: String? = null,
  @Column(name = "related_id") var relatedId: UUID? = null,
  @Column(name = "details_json", columnDefinition = "TEXT") var detailsJson: String? = null,
  @Column(name = "reported_by") var reportedBy: UUID? = null,
  @Column(name = "reported_at", nullable = false) var reportedAt: Instant = Instant.now(),
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

/** NABH/quality indicator definition; values are computed live from the outcome registry. */
@Entity
@Table(name = "nabh_indicator", schema = "clinical")
class ClinicalOutcomeIndicator(
  @Column(name = "code", nullable = false, unique = true, length = 60) var code: String,
  @Column(name = "name", nullable = false, length = 200) var name: String,
  @Column(name = "description", length = 800) var description: String? = null,
  @Column(name = "target_percent") var targetPercent: Double? = null,
  @Column(name = "numerator_label", length = 160) var numeratorLabel: String? = null,
  @Column(name = "denominator_label", length = 160) var denominatorLabel: String? = null,
  @Column(name = "sort_order", nullable = false) var sortOrder: Int = 0,
  @Column(name = "is_active", nullable = false) var isActive: Boolean = true,
) : BaseEntity()
