package com.squamed.core.scheduling.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "ot_schedule", schema = "scheduling")
class OtSchedule(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "surgeon_id")
  var surgeonId: UUID? = null,
  @Column(name = "anaesthetist_id")
  var anaesthetistId: UUID? = null,
  @Column(name = "theatre", nullable = false, length = 80)
  var theatre: String,
  @Column(name = "procedure_name", nullable = false, length = 200)
  var procedureName: String,
  @Column(name = "scheduled_start_at", nullable = false)
  var scheduledStartAt: Instant,
  @Column(name = "scheduled_end_at")
  var scheduledEndAt: Instant? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SCHEDULED",
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "ELECTIVE",
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "equipment_booking", schema = "scheduling")
class EquipmentBooking(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "equipment_name", nullable = false, length = 200)
  var equipmentName: String,
  @Column(name = "equipment_code", length = 80)
  var equipmentCode: String? = null,
  @Column(name = "asset_id")
  var assetId: UUID? = null,
  @Column(name = "ot_schedule_id")
  var otScheduleId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "booked_from", nullable = false)
  var bookedFrom: Instant,
  @Column(name = "booked_until")
  var bookedUntil: Instant? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "BOOKED",
  @Column(name = "notes", length = 400)
  var notes: String? = null,
  @Column(name = "booked_by")
  var bookedBy: UUID? = null,
) : BaseEntity()
