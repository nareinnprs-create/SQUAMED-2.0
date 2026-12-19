package com.squamed.core.oncology.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "tumour_board_case", schema = "oncology")
class TumourBoardCase(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "diagnosis_id") var diagnosisId: UUID? = null,
  @Column(name = "board_date", nullable = false) var boardDate: LocalDate = LocalDate.now(),
  @Column(name = "presentation") var presentation: String? = null,
  @Column(name = "staging_summary") var stagingSummary: String? = null,
  @Column(name = "recommendation") var recommendation: String? = null,
  @Column(name = "decision", length = 40) var decision: String? = null,
  @Column(name = "attendees") var attendees: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "scheduled",
  @Column(name = "presented_by") var presentedBy: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "chemo_safety_check", schema = "oncology")
class ChemoSafetyCheck(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "order_id", nullable = false) var orderId: UUID,
  @Column(name = "height_weight_verified", nullable = false) var heightWeightVerified: Boolean = false,
  @Column(name = "bsa_verified", nullable = false) var bsaVerified: Boolean = false,
  @Column(name = "drug_dose_verified", nullable = false) var drugDoseVerified: Boolean = false,
  @Column(name = "protocol_verified", nullable = false) var protocolVerified: Boolean = false,
  @Column(name = "allergy_check", nullable = false) var allergyCheck: Boolean = false,
  @Column(name = "consent_verified", nullable = false) var consentVerified: Boolean = false,
  @Column(name = "extravasation_kit_ready", nullable = false) var extravasationKitReady: Boolean = false,
  @Column(name = "checked_by") var checkedBy: UUID? = null,
  @Column(name = "checked_at", nullable = false) var checkedAt: Instant = Instant.now(),
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "extravasation_record", schema = "oncology")
class ExtravasationRecord(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "infusion_record_id") var infusionRecordId: UUID? = null,
  @Column(name = "chemo_order_id") var chemoOrderId: UUID? = null,
  @Column(name = "drug_name", nullable = false, length = 255) var drugName: String,
  @Column(name = "site", length = 100) var site: String? = null,
  @Column(name = "occurred_at", nullable = false) var occurredAt: Instant = Instant.now(),
  @Column(name = "grade", length = 20) var grade: String? = null,
  @Column(name = "symptoms") var symptoms: String? = null,
  @Column(name = "antidote_given", length = 200) var antidoteGiven: String? = null,
  @Column(name = "actions_taken") var actionsTaken: String? = null,
  @Column(name = "outcome") var outcome: String? = null,
  @Column(name = "reported_by") var reportedBy: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "protocol_template", schema = "oncology")
class ProtocolTemplate(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "code", nullable = false, length = 50) var code: String,
  @Column(name = "name", nullable = false, length = 200) var name: String,
  @Column(name = "cancer_type", length = 150) var cancerType: String? = null,
  @Column(name = "drugs") var drugs: String? = null,
  @Column(name = "cycle_days") var cycleDays: Int? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "active", nullable = false) var active: Boolean = true,
) : BaseEntity()

@Entity
@Table(name = "staging_assessment", schema = "oncology")
class StagingAssessment(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "diagnosis_id") var diagnosisId: UUID? = null,
  @Column(name = "assessed_on", nullable = false) var assessedOn: LocalDate = LocalDate.now(),
  @Column(name = "staging_system", length = 30) var stagingSystem: String? = null,
  @Column(name = "tnm_t", length = 20) var tnmT: String? = null,
  @Column(name = "tnm_n", length = 20) var tnmN: String? = null,
  @Column(name = "tnm_m", length = 20) var tnmM: String? = null,
  @Column(name = "overall_stage", length = 30) var overallStage: String? = null,
  @Column(name = "grade", length = 20) var grade: String? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "clinical_trial_flag", schema = "oncology")
class ClinicalTrialFlag(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "diagnosis_id") var diagnosisId: UUID? = null,
  @Column(name = "trial_code", nullable = false, length = 80) var trialCode: String,
  @Column(name = "trial_name", length = 200) var trialName: String? = null,
  @Column(name = "phase", length = 20) var phase: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "screening",
  @Column(name = "eligibility_notes") var eligibilityNotes: String? = null,
  @Column(name = "flagged_by") var flaggedBy: UUID? = null,
  @Column(name = "flagged_at", nullable = false) var flaggedAt: Instant = Instant.now(),
) : BaseEntity()
