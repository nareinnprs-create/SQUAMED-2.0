package com.squamed.core.facilitiesops.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "laundry_batch", schema = "facilitiesops")
class FacilitiesLaundryBatch(
  hospitalId: UUID,
  @Column(name = "batch_no", nullable = false, length = 60)
  var batchNo: String,
  @Column(name = "linen_type", nullable = false, length = 80)
  var linenType: String,
  @Column(name = "soiled_count", nullable = false)
  var soiledCount: Int,
  @Column(name = "clean_count", nullable = false)
  var cleanCount: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECEIVED",
  @Column(name = "received_at", nullable = false)
  var receivedAt: Instant = Instant.now(),
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "engineering_work_order", schema = "facilitiesops")
class FacilitiesEngineeringWorkOrder(
  hospitalId: UUID,
  @Column(name = "asset_or_area", nullable = false, length = 160)
  var assetOrArea: String,
  @Column(name = "category", nullable = false, length = 20)
  var category: String,
  @Column(name = "issue", nullable = false, columnDefinition = "text")
  var issue: String,
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "MEDIUM",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "assigned_to")
  var assignedTo: UUID? = null,
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
  @Column(name = "downtime_minutes")
  var downtimeMinutes: Int? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "medical_gas_check", schema = "facilitiesops")
class FacilitiesMedicalGasCheck(
  hospitalId: UUID,
  @Column(name = "location", nullable = false, length = 160)
  var location: String,
  @Column(name = "gas_type", nullable = false, length = 20)
  var gasType: String,
  @Column(name = "pressure_bar", nullable = false, precision = 8, scale = 2)
  var pressureBar: BigDecimal,
  @Column(name = "checked_by")
  var checkedBy: UUID? = null,
  @Column(name = "checked_at", nullable = false)
  var checkedAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OK",
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "fire_safety_drill", schema = "facilitiesops")
class FacilitiesFireSafetyDrill(
  hospitalId: UUID,
  @Column(name = "drill_date", nullable = false)
  var drillDate: LocalDate,
  @Column(name = "conducted_by", length = 160)
  var conductedBy: String? = null,
  @Column(name = "evacuation_time_sec")
  var evacuationTimeSec: Int? = null,
  @Column(name = "participants")
  var participants: Int? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPLETED",
  @Column(name = "findings", columnDefinition = "text")
  var findings: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "gate_pass", schema = "facilitiesops")
class FacilitiesGatePass(
  hospitalId: UUID,
  @Column(name = "pass_type", nullable = false, length = 20)
  var passType: String,
  @Column(name = "pass_no", nullable = false, length = 60)
  var passNo: String,
  @Column(name = "person_name", nullable = false, length = 160)
  var personName: String,
  @Column(name = "purpose", columnDefinition = "text")
  var purpose: String? = null,
  @Column(name = "valid_from", nullable = false)
  var validFrom: Instant = Instant.now(),
  @Column(name = "valid_until", nullable = false)
  var validUntil: Instant,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ISSUED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "helpdesk_ticket", schema = "facilitiesops")
class FacilitiesHelpdeskTicket(
  hospitalId: UUID,
  @Column(name = "category", nullable = false, length = 20)
  var category: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "description", columnDefinition = "text")
  var description: String? = null,
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "MEDIUM",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "raised_by")
  var raisedBy: UUID? = null,
  @Column(name = "assigned_to")
  var assignedTo: UUID? = null,
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "call_centre_log", schema = "facilitiesops")
class FacilitiesCallCentreLog(
  hospitalId: UUID,
  @Column(name = "caller_phone", length = 30)
  var callerPhone: String? = null,
  @Column(name = "caller_name", length = 160)
  var callerName: String? = null,
  @Column(name = "call_type", nullable = false, length = 20)
  var callType: String,
  @Column(name = "language_code", nullable = false, length = 12)
  var languageCode: String = "en",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "LOGGED",
  @Column(name = "agent_id")
  var agentId: UUID? = null,
  @Column(name = "logged_at", nullable = false)
  var loggedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
