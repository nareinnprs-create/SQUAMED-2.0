package com.squamed.core.transplant.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "transplant_case", schema = "transplant")
class TransplantCase(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "donor_patient_id") var donorPatientId: UUID? = null,
  @Column(name = "case_number", nullable = false, length = 30) var caseNumber: String,
  @Column(name = "organ_type", nullable = false, length = 30) var organType: String,
  @Column(name = "case_type", nullable = false, length = 30) var caseType: String,
  @Column(name = "status", nullable = false, length = 30) var status: String = "WORKUP",
  @Column(name = "notto_reference", length = 120) var nottoReference: String? = null,
  @Column(name = "brain_death_certified", nullable = false) var brainDeathCertified: Boolean = false,
  @Column(name = "brain_death_certified_at") var brainDeathCertifiedAt: Instant? = null,
  @Column(name = "transplant_date") var transplantDate: LocalDate? = null,
  @Column(name = "surgeon_name", length = 200) var surgeonName: String? = null,
  @Column(name = "coordinator_name", length = 200) var coordinatorName: String? = null,
  @Column(name = "hla_matching", length = 255) var hlaMatching: String? = null,
  @Column(name = "crossmatch_result", length = 120) var crossmatchResult: String? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "donor_workup", schema = "transplant")
class DonorWorkup(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "transplant_case_id", nullable = false) var transplantCaseId: UUID,
  @Column(name = "step_code", nullable = false, length = 60) var stepCode: String,
  @Column(name = "step_name", nullable = false, length = 200) var stepName: String,
  @Column(name = "status", nullable = false, length = 20) var status: String = "PENDING",
  @Column(name = "completed_at") var completedAt: Instant? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "immunosuppression_plan", schema = "transplant")
class ImmunosuppressionPlan(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "transplant_case_id", nullable = false) var transplantCaseId: UUID,
  @Column(name = "drug_name", nullable = false, length = 200) var drugName: String,
  @Column(name = "dose", length = 100) var dose: String? = null,
  @Column(name = "frequency", length = 100) var frequency: String? = null,
  @Column(name = "start_date") var startDate: LocalDate? = null,
  @Column(name = "end_date") var endDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "ACTIVE",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "followup_visit", schema = "transplant")
class FollowupVisit(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "transplant_case_id", nullable = false) var transplantCaseId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "visit_date", nullable = false) var visitDate: LocalDate,
  @Column(name = "creatinine") var creatinine: Double? = null,
  @Column(name = "egfr") var egfr: Double? = null,
  @Column(name = "tacrolimus_level") var tacrolimusLevel: Double? = null,
  @Column(name = "bp_systolic") var bpSystolic: Int? = null,
  @Column(name = "bp_diastolic") var bpDiastolic: Int? = null,
  @Column(name = "rejection_episode", nullable = false) var rejectionEpisode: Boolean = false,
  @Column(name = "infection", nullable = false) var infection: Boolean = false,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()
