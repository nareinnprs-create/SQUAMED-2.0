package com.squamed.core.nurseplus.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "shift_census", schema = "nurseplus")
class NursePlusShiftCensus(
  hospitalId: UUID,
  @Column(name = "ward", nullable = false, length = 120)
  var ward: String,
  @Column(name = "shift", nullable = false, length = 20)
  var shift: String,
  @Column(name = "census_date", nullable = false)
  var censusDate: LocalDate,
  @Column(name = "total_beds", nullable = false)
  var totalBeds: Int,
  @Column(name = "occupied_beds", nullable = false)
  var occupiedBeds: Int,
  @Column(name = "admissions", nullable = false)
  var admissions: Int = 0,
  @Column(name = "discharges", nullable = false)
  var discharges: Int = 0,
  @Column(name = "transfers", nullable = false)
  var transfers: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "submitted_by")
  var submittedBy: UUID? = null,
  @Column(name = "submitted_at")
  var submittedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "nursing_task", schema = "nurseplus")
class NursePlusNursingTask(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "ward", length = 120)
  var ward: String? = null,
  @Column(name = "task_type", nullable = false, length = 20)
  var taskType: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "due_at")
  var dueAt: Instant? = null,
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "MEDIUM",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "assigned_to")
  var assignedTo: UUID? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "patient_assignment", schema = "nurseplus")
class NursePlusPatientAssignment(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "ward", nullable = false, length = 120)
  var ward: String,
  @Column(name = "bed_code", length = 40)
  var bedCode: String? = null,
  @Column(name = "nurse_name", nullable = false, length = 160)
  var nurseName: String,
  @Column(name = "shift", nullable = false, length = 20)
  var shift: String,
  @Column(name = "acuity", nullable = false, length = 20)
  var acuity: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "assigned_at", nullable = false)
  var assignedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "acuity_score", schema = "nurseplus")
class NursePlusAcuityScore(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "ward", length = 120)
  var ward: String? = null,
  @Column(name = "score", nullable = false)
  var score: Int,
  @Column(name = "level", nullable = false, length = 20)
  var level: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
  @Column(name = "recorded_by")
  var recordedBy: UUID? = null,
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "handover_item", schema = "nurseplus")
class NursePlusHandoverItem(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "ward", nullable = false, length = 120)
  var ward: String,
  @Column(name = "shift", nullable = false, length = 20)
  var shift: String,
  @Column(name = "summary", columnDefinition = "text")
  var summary: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "accepted_by")
  var acceptedBy: UUID? = null,
  @Column(name = "accepted_at")
  var acceptedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "bed_turnover_task", schema = "nurseplus")
class NursePlusBedTurnoverTask(
  hospitalId: UUID,
  @Column(name = "ward", nullable = false, length = 120)
  var ward: String,
  @Column(name = "bed_code", nullable = false, length = 40)
  var bedCode: String,
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "HIGH",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "assigned_to")
  var assignedTo: UUID? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "nursing_quality_check", schema = "nurseplus")
class NursePlusNursingQualityCheck(
  hospitalId: UUID,
  @Column(name = "ward", nullable = false, length = 120)
  var ward: String,
  @Column(name = "check_type", nullable = false, length = 120)
  var checkType: String,
  @Column(name = "result", nullable = false, length = 20)
  var result: String = "PASS",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
  @Column(name = "checked_by")
  var checkedBy: UUID? = null,
  @Column(name = "checked_at", nullable = false)
  var checkedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
