package com.squamed.core.ipd.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "bed_housekeeping", schema = "ipd")
class BedHousekeeping(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "bed_id", nullable = false)
  var bedId: UUID,
  @Column(name = "admission_id")
  var admissionId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DIRTY",
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "ROUTINE",
  @Column(name = "assigned_to")
  var assignedTo: UUID? = null,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
  @Column(name = "requested_at", nullable = false)
  var requestedAt: Instant = Instant.now(),
  @Column(name = "started_at")
  var startedAt: Instant? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
  @Column(name = "turnaround_minutes")
  var turnaroundMinutes: Int? = null,
) : BaseEntity()

@Entity
@Table(name = "bed_reservation", schema = "ipd")
class BedReservation(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "bed_id", nullable = false)
  var bedId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "admission_id")
  var admissionId: UUID? = null,
  @Column(name = "reserved_from", nullable = false)
  var reservedFrom: Instant = Instant.now(),
  @Column(name = "reserved_until")
  var reservedUntil: Instant? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "reason", length = 400)
  var reason: String? = null,
  @Column(name = "reserved_by")
  var reservedBy: UUID? = null,
  @Column(name = "released_at")
  var releasedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "discharge_clearance", schema = "ipd")
class DischargeClearance(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "admission_id", nullable = false)
  var admissionId: UUID,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "pharmacy_cleared", nullable = false)
  var pharmacyCleared: Boolean = false,
  @Column(name = "billing_cleared", nullable = false)
  var billingCleared: Boolean = false,
  @Column(name = "nursing_cleared", nullable = false)
  var nursingCleared: Boolean = false,
  @Column(name = "diet_cleared", nullable = false)
  var dietCleared: Boolean = false,
  @Column(name = "records_cleared", nullable = false)
  var recordsCleared: Boolean = false,
  @Column(name = "admin_cleared", nullable = false)
  var adminCleared: Boolean = false,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
  @Column(name = "cleared_by")
  var clearedBy: UUID? = null,
  @Column(name = "cleared_at")
  var clearedAt: Instant? = null,
) : BaseEntity()
