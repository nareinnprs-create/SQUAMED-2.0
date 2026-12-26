package com.squamed.core.supportops.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "biomedical_asset", schema = "supportops")
class BiomedicalAsset(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "asset_code", nullable = false, length = 80) var assetCode: String,
  @Column(name = "name", nullable = false, length = 200) var name: String,
  @Column(name = "category", nullable = false, length = 20) var category: String = "OTHER",
  @Column(name = "manufacturer", length = 160) var manufacturer: String? = null,
  @Column(name = "model", length = 120) var model: String? = null,
  @Column(name = "serial_number", length = 120) var serialNumber: String? = null,
  @Column(name = "location", length = 160) var location: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "ACTIVE",
  @Column(name = "last_pm_date") var lastPmDate: LocalDate? = null,
  @Column(name = "next_pm_date") var nextPmDate: LocalDate? = null,
  @Column(name = "amc_end") var amcEnd: LocalDate? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "biomedical_work_order", schema = "supportops")
class BiomedicalWorkOrder(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "asset_id") var assetId: UUID? = null,
  @Column(name = "asset_name", nullable = false, length = 200) var assetName: String,
  @Column(name = "issue_type", nullable = false, length = 20) var issueType: String,
  @Column(name = "priority", nullable = false, length = 20) var priority: String = "MEDIUM",
  @Column(name = "status", nullable = false, length = 20) var status: String = "OPEN",
  @Column(name = "reported_by") var reportedBy: UUID? = null,
  @Column(name = "assigned_to") var assignedTo: UUID? = null,
  @Column(name = "reported_at", nullable = false) var reportedAt: Instant = Instant.now(),
  @Column(name = "resolved_at") var resolvedAt: Instant? = null,
  @Column(name = "downtime_minutes") var downtimeMinutes: Int? = null,
  @Column(name = "resolution_notes") var resolutionNotes: String? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "housekeeping_task", schema = "supportops")
class HousekeepingTask(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "area", nullable = false, length = 160) var area: String,
  @Column(name = "task_type", nullable = false, length = 20) var taskType: String = "CLEANING",
  @Column(name = "priority", nullable = false, length = 20) var priority: String = "MEDIUM",
  @Column(name = "status", nullable = false, length = 20) var status: String = "OPEN",
  @Column(name = "assigned_to") var assignedTo: UUID? = null,
  @Column(name = "scheduled_at") var scheduledAt: Instant? = null,
  @Column(name = "completed_at") var completedAt: Instant? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "transport_request", schema = "supportops")
class TransportRequest(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id") var patientId: UUID? = null,
  @Column(name = "request_type", nullable = false, length = 20) var requestType: String,
  @Column(name = "from_location", nullable = false, length = 160) var fromLocation: String,
  @Column(name = "to_location", nullable = false, length = 160) var toLocation: String,
  @Column(name = "priority", nullable = false, length = 20) var priority: String = "ROUTINE",
  @Column(name = "status", nullable = false, length = 20) var status: String = "REQUESTED",
  @Column(name = "requested_at", nullable = false) var requestedAt: Instant = Instant.now(),
  @Column(name = "completed_at") var completedAt: Instant? = null,
  @Column(name = "assigned_to") var assignedTo: UUID? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "mortuary_record", schema = "supportops")
class MortuaryRecord(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id") var patientId: UUID? = null,
  @Column(name = "body_tag", nullable = false, length = 80) var bodyTag: String,
  @Column(name = "received_at", nullable = false) var receivedAt: Instant = Instant.now(),
  @Column(name = "released_at") var releasedAt: Instant? = null,
  @Column(name = "cause_of_death", length = 300) var causeOfDeath: String? = null,
  @Column(name = "police_case", nullable = false) var policeCase: Boolean = false,
  @Column(name = "mlc_number", length = 80) var mlcNumber: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "IN_MORTUARY",
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "kitchen_diet_order", schema = "supportops")
class KitchenDietOrder(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "diet_type", nullable = false, length = 20) var dietType: String,
  @Column(name = "allergies", length = 400) var allergies: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "ORDERED",
  @Column(name = "ordered_at", nullable = false) var orderedAt: Instant = Instant.now(),
  @Column(name = "delivered_at") var deliveredAt: Instant? = null,
  @Column(name = "notes") var notes: String? = null,
) : BaseEntity()
