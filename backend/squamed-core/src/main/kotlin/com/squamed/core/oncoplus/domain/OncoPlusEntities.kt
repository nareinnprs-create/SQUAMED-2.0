package com.squamed.core.oncoplus.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "radiotherapy_plan", schema = "oncoplus")
class OncoPlusRadiotherapyPlan(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "site", nullable = false, length = 160)
  var site: String,
  @Column(name = "dose_gy", nullable = false, precision = 8, scale = 2)
  var doseGy: BigDecimal,
  @Column(name = "fractions", nullable = false)
  var fractions: Int,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "nuclear_medicine_scan", schema = "oncoplus")
class OncoPlusNuclearMedicineScan(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "isotope", nullable = false, length = 60)
  var isotope: String,
  @Column(name = "scan_type", nullable = false, length = 120)
  var scanType: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ORDERED",
  @Column(name = "reported_at")
  var reportedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "tumour_board_case", schema = "oncoplus")
class OncoPlusTumourBoardCase(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "diagnosis", nullable = false, length = 240)
  var diagnosis: String,
  @Column(name = "recommendation", columnDefinition = "text")
  var recommendation: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SCHEDULED",
  @Column(name = "held_at")
  var heldAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "cancer_registry_submission", schema = "oncoplus")
class OncoPlusCancerRegistrySubmission(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "registry_type", nullable = false, length = 10)
  var registryType: String,
  @Column(name = "period", nullable = false, length = 20)
  var period: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "survivorship_followup", schema = "oncoplus")
class OncoPlusSurvivorshipFollowup(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "visit_date", nullable = false)
  var visitDate: LocalDate,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "clinical_trial_patient", schema = "oncoplus")
class OncoPlusClinicalTrialPatient(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "trial_code", nullable = false, length = 80)
  var trialCode: String,
  @Column(name = "phase", length = 20)
  var phase: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SCREENING",
  @Column(name = "enrolled_at")
  var enrolledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "onco_nutrition_plan", schema = "oncoplus")
class OncoPlusNutritionPlan(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "plan_summary", columnDefinition = "text")
  var planSummary: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "chemo_cycle", schema = "oncoplus")
class OncoPlusChemoCycle(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "regimen", nullable = false, length = 160)
  var regimen: String,
  @Column(name = "cycle_no", nullable = false)
  var cycleNo: Int,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
  @Column(name = "started_at")
  var startedAt: Instant? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "transplant_workup", schema = "oncoplus")
class OncoPlusTransplantWorkup(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "organ", nullable = false, length = 60)
  var organ: String,
  @Column(name = "donor_name", length = 160)
  var donorName: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "cleared_at")
  var clearedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "notto_approval", schema = "oncoplus")
class OncoPlusNottoApproval(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "donor_ref", length = 120)
  var donorRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "brain_death_certification", schema = "oncoplus")
class OncoPlusBrainDeathCertification(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "panel_members", length = 400)
  var panelMembers: String? = null,
  @Column(name = "certified_at")
  var certifiedAt: Instant? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "immunosuppression_followup", schema = "oncoplus")
class OncoPlusImmunosuppressionFollowup(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "drug_level", length = 80)
  var drugLevel: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SCHEDULED",
  @Column(name = "visit_date", nullable = false)
  var visitDate: LocalDate,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "cath_stemi_case", schema = "oncoplus")
class OncoPlusCathStemiCase(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "door_to_balloon_min")
  var doorToBalloonMin: Int? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ARRIVED",
  @Column(name = "activated_at", nullable = false)
  var activatedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "cath_post_recovery", schema = "oncoplus")
class OncoPlusCathPostRecovery(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "sheath_removed", nullable = false)
  var sheathRemoved: Boolean = false,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OBSERVATION",
  @Column(name = "discharged_at")
  var dischargedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
