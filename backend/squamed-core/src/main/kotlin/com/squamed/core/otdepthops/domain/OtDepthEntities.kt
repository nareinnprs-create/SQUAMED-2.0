package com.squamed.core.otdepthops.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "ot_schedule", schema = "otdepthops")
class OtDepthSchedule(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "theatre", nullable = false, length = 80)
  var theatre: String,
  @Column(name = "procedure_name", nullable = false, length = 200)
  var procedureName: String,
  @Column(name = "surgeon_name", length = 160)
  var surgeonName: String? = null,
  @Column(name = "anaesthetist_name", length = 160)
  var anaesthetistName: String? = null,
  @Column(name = "scheduled_start", nullable = false)
  var scheduledStart: Instant,
  @Column(name = "scheduled_end", nullable = false)
  var scheduledEnd: Instant,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SCHEDULED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "pac_assessment", schema = "otdepthops")
class OtDepthPacAssessment(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "asa_grade", length = 20)
  var asaGrade: String? = null,
  @Column(name = "airway_assessment", columnDefinition = "text")
  var airwayAssessment: String? = null,
  @Column(name = "anaesthesia_plan", columnDefinition = "text")
  var anaesthesiaPlan: String? = null,
  @Column(name = "risks", columnDefinition = "text")
  var risks: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "assessed_by")
  var assessedBy: UUID? = null,
  @Column(name = "assessed_at")
  var assessedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "who_checklist", schema = "otdepthops")
class OtDepthWhoChecklist(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "ot_schedule_id")
  var otScheduleId: UUID? = null,
  @Column(name = "sign_in", nullable = false)
  var signIn: Boolean = false,
  @Column(name = "time_out", nullable = false)
  var timeOut: Boolean = false,
  @Column(name = "sign_out", nullable = false)
  var signOut: Boolean = false,
  @Column(name = "team_members", columnDefinition = "text")
  var teamMembers: String? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "IN_PROGRESS",
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "anesthesia_record", schema = "otdepthops")
class OtDepthAnesthesiaRecord(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "ot_schedule_id")
  var otScheduleId: UUID? = null,
  @Column(name = "anaesthesia_type", nullable = false, length = 80)
  var anaesthesiaType: String,
  @Column(name = "agents", columnDefinition = "text")
  var agents: String? = null,
  @Column(name = "airway_device", length = 120)
  var airwayDevice: String? = null,
  @Column(name = "monitoring", columnDefinition = "text")
  var monitoring: String? = null,
  @Column(name = "complications", columnDefinition = "text")
  var complications: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "IN_PROGRESS",
  @Column(name = "started_at", nullable = false)
  var startedAt: Instant,
  @Column(name = "ended_at")
  var endedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "pacu_record", schema = "otdepthops")
class OtDepthPacuRecord(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "ot_schedule_id")
  var otScheduleId: UUID? = null,
  @Column(name = "aldrete_score")
  var aldreteScore: Int? = null,
  @Column(name = "pain_score")
  var painScore: Int? = null,
  @Column(name = "nausea", nullable = false)
  var nausea: Boolean = false,
  @Column(name = "discharge_criteria_met", nullable = false)
  var dischargeCriteriaMet: Boolean = false,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "IN_PACU",
  @Column(name = "admitted_at", nullable = false)
  var admittedAt: Instant,
  @Column(name = "discharged_at")
  var dischargedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "implant_trace", schema = "otdepthops")
class OtDepthImplantTrace(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "ot_schedule_id")
  var otScheduleId: UUID? = null,
  @Column(name = "implant_code", nullable = false, length = 120)
  var implantCode: String,
  @Column(name = "serial_number", length = 120)
  var serialNumber: String? = null,
  @Column(name = "lot_number", length = 120)
  var lotNumber: String? = null,
  @Column(name = "manufacturer", length = 160)
  var manufacturer: String? = null,
  @Column(name = "expiry_date")
  var expiryDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "IMPLANTED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "cssd_instrument_cycle", schema = "otdepthops")
class OtDepthCssdInstrumentCycle(
  hospitalId: UUID,
  @Column(name = "set_code", nullable = false, length = 80)
  var setCode: String,
  @Column(name = "set_name", nullable = false, length = 160)
  var setName: String,
  @Column(name = "washer_cycle", length = 80)
  var washerCycle: String? = null,
  @Column(name = "sterilizer_code", length = 80)
  var sterilizerCode: String? = null,
  @Column(name = "biological_indicator", length = 40)
  var biologicalIndicator: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "IN_CSSD",
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
