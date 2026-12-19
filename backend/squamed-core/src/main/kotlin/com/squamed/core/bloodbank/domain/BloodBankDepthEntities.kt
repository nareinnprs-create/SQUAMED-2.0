package com.squamed.core.bloodbank.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "donor_camp", schema = "bloodbank")
class DonorCamp(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "camp_code", nullable = false, length = 40) var campCode: String,
  @Column(name = "name", nullable = false, length = 200) var name: String,
  @Column(name = "location", length = 200) var location: String? = null,
  @Column(name = "camp_date", nullable = false) var campDate: LocalDate = LocalDate.now(),
  @Column(name = "start_time", length = 10) var startTime: String? = null,
  @Column(name = "end_time", length = 10) var endTime: String? = null,
  @Column(name = "organizer", length = 150) var organizer: String? = null,
  @Column(name = "contact_person", length = 120) var contactPerson: String? = null,
  @Column(name = "contact_phone", length = 30) var contactPhone: String? = null,
  @Column(name = "target_units") var targetUnits: Int? = null,
  @Column(name = "collected_units", nullable = false) var collectedUnits: Int = 0,
  @Column(name = "status", nullable = false, length = 20) var status: String = "planned",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "donor_screening", schema = "bloodbank")
class DonorScreening(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "donor_id", nullable = false) var donorId: UUID,
  @Column(name = "screening_date", nullable = false) var screeningDate: LocalDate = LocalDate.now(),
  @Column(name = "hemoglobin") var hemoglobin: Double? = null,
  @Column(name = "weight_kg") var weightKg: Double? = null,
  @Column(name = "bp_systolic") var bpSystolic: Int? = null,
  @Column(name = "bp_diastolic") var bpDiastolic: Int? = null,
  @Column(name = "pulse") var pulse: Int? = null,
  @Column(name = "temperature_c") var temperatureC: Double? = null,
  @Column(name = "questionnaire_clear", nullable = false) var questionnaireClear: Boolean = true,
  @Column(name = "eligible", nullable = false) var eligible: Boolean = true,
  @Column(name = "deferral_reason", length = 400) var deferralReason: String? = null,
  @Column(name = "screened_by") var screenedBy: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "component_separation", schema = "bloodbank")
class ComponentSeparation(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "parent_unit_id", nullable = false) var parentUnitId: UUID,
  @Column(name = "separated_at", nullable = false) var separatedAt: Instant = Instant.now(),
  @Column(name = "method", length = 60) var method: String? = null,
  @Column(name = "prbc_unit_id") var prbcUnitId: UUID? = null,
  @Column(name = "ffp_unit_id") var ffpUnitId: UUID? = null,
  @Column(name = "platelet_unit_id") var plateletUnitId: UUID? = null,
  @Column(name = "cryo_unit_id") var cryoUnitId: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "performed_by") var performedBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "antibody_screen", schema = "bloodbank")
class AntibodyScreen(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "screen_date", nullable = false) var screenDate: LocalDate = LocalDate.now(),
  @Column(name = "result", nullable = false, length = 30) var result: String,
  @Column(name = "antibody_identified", length = 200) var antibodyIdentified: String? = null,
  @Column(name = "autocontrol", length = 30) var autocontrol: String? = null,
  @Column(name = "notes") var notes: String? = null,
  @Column(name = "performed_by") var performedBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "hemovigilance_report", schema = "bloodbank")
class HemovigilanceReport(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "reaction_id", nullable = false) var reactionId: UUID,
  @Column(name = "transfusion_record_id", nullable = false) var transfusionRecordId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "report_date", nullable = false) var reportDate: LocalDate = LocalDate.now(),
  @Column(name = "reporter_name", length = 150) var reporterName: String? = null,
  @Column(name = "imputability", length = 30) var imputability: String? = null,
  @Column(name = "severity_grade", length = 30) var severityGrade: String? = null,
  @Column(name = "outcome", length = 80) var outcome: String? = null,
  @Column(name = "investigation_summary") var investigationSummary: String? = null,
  @Column(name = "blood_bank_comment") var bloodBankComment: String? = null,
  @Column(name = "reported_to_authority", nullable = false) var reportedToAuthority: Boolean = false,
  @Column(name = "authority_ref", length = 80) var authorityRef: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "open",
  @Column(name = "closed_at") var closedAt: Instant? = null,
  @Column(name = "recorded_by") var recordedBy: UUID? = null,
) : BaseEntity()
