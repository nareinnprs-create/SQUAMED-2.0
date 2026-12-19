package com.squamed.core.ops.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "asset_pm_schedule", schema = "ops")
class AssetPmSchedule(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "asset_id", nullable = false)
  var assetId: UUID,
  @Column(name = "schedule_type", nullable = false, length = 30)
  var scheduleType: String = "PM",
  @Column(name = "frequency_days", nullable = false)
  var frequencyDays: Int = 90,
  @Column(name = "last_done_on")
  var lastDoneOn: LocalDate? = null,
  @Column(name = "next_due_on", nullable = false)
  var nextDueOn: LocalDate,
  @Column(name = "vendor_id")
  var vendorId: UUID? = null,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "asset_downtime", schema = "ops")
class AssetDowntime(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "asset_id", nullable = false)
  var assetId: UUID,
  @Column(name = "work_order_id")
  var workOrderId: UUID? = null,
  @Column(name = "reason", nullable = false, length = 400)
  var reason: String,
  @Column(name = "started_at", nullable = false)
  var startedAt: Instant = Instant.now(),
  @Column(name = "ended_at")
  var endedAt: Instant? = null,
  @Column(name = "downtime_minutes")
  var downtimeMinutes: Int? = null,
  @Column(name = "impact", nullable = false, length = 30)
  var impact: String = "MEDIUM",
  @Column(name = "notes", length = 600)
  var notes: String? = null,
  @Column(name = "recorded_by")
  var recordedBy: UUID? = null,
) : BaseEntity()

@Entity
@Table(name = "vendor_sla", schema = "ops")
class VendorSla(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "vendor_id", nullable = false)
  var vendorId: UUID,
  @Column(name = "contract_ref", length = 120)
  var contractRef: String? = null,
  @Column(name = "response_hours", nullable = false)
  var responseHours: Int = 4,
  @Column(name = "resolution_hours", nullable = false)
  var resolutionHours: Int = 24,
  @Column(name = "uptime_target_pct", nullable = false, precision = 5, scale = 2)
  var uptimeTargetPct: BigDecimal = BigDecimal("98.00"),
  @Column(name = "penalty_pct", nullable = false, precision = 5, scale = 2)
  var penaltyPct: BigDecimal = BigDecimal("0.00"),
  @Column(name = "starts_on")
  var startsOn: LocalDate? = null,
  @Column(name = "ends_on")
  var endsOn: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "notes", length = 600)
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "safety_check", schema = "ops")
class SafetyCheck(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "check_type", nullable = false, length = 30)
  var checkType: String = "FIRE",
  @Column(name = "location", nullable = false, length = 160)
  var location: String,
  @Column(name = "checklist_item", nullable = false, length = 300)
  var checklistItem: String,
  @Column(name = "frequency", nullable = false, length = 20)
  var frequency: String = "MONTHLY",
  @Column(name = "due_on")
  var dueOn: LocalDate? = null,
  @Column(name = "performed_on")
  var performedOn: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "result_notes", length = 600)
  var resultNotes: String? = null,
  @Column(name = "performed_by")
  var performedBy: UUID? = null,
  @Column(name = "certificate_ref", length = 120)
  var certificateRef: String? = null,
) : BaseEntity()
