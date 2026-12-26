package com.squamed.core.deviceops.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "device_registry", schema = "deviceops")
class DeviceOpsDevice(
  hospitalId: UUID,
  @Column(name = "device_code", nullable = false, length = 80)
  var deviceCode: String,
  @Column(name = "device_name", nullable = false, length = 160)
  var deviceName: String,
  @Column(name = "device_type", nullable = false, length = 20)
  var deviceType: String,
  @Column(name = "location", length = 160)
  var location: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ONLINE",
  @Column(name = "last_seen_at")
  var lastSeenAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "device_telemetry", schema = "deviceops")
class DeviceOpsTelemetry(
  hospitalId: UUID,
  @Column(name = "device_id")
  var deviceId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "metric_name", nullable = false, length = 120)
  var metricName: String,
  @Column(name = "metric_value", nullable = false, precision = 12, scale = 3)
  var metricValue: BigDecimal,
  @Column(name = "unit", length = 40)
  var unit: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "device_alarm", schema = "deviceops")
class DeviceOpsAlarm(
  hospitalId: UUID,
  @Column(name = "device_id")
  var deviceId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "alarm_code", nullable = false, length = 60)
  var alarmCode: String,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String,
  @Column(name = "message", columnDefinition = "text")
  var message: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "acknowledged_by")
  var acknowledgedBy: UUID? = null,
  @Column(name = "acknowledged_at")
  var acknowledgedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "device_command", schema = "deviceops")
class DeviceOpsCommand(
  hospitalId: UUID,
  @Column(name = "device_id")
  var deviceId: UUID? = null,
  @Column(name = "command_type", nullable = false, length = 80)
  var commandType: String,
  @Column(name = "payload", columnDefinition = "text")
  var payload: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "QUEUED",
  @Column(name = "issued_by")
  var issuedBy: UUID? = null,
  @Column(name = "issued_at", nullable = false)
  var issuedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "device_mapping", schema = "deviceops")
class DeviceOpsMapping(
  hospitalId: UUID,
  @Column(name = "device_id")
  var deviceId: UUID? = null,
  @Column(name = "vendor_code", nullable = false, length = 80)
  var vendorCode: String,
  @Column(name = "internal_code", nullable = false, length = 80)
  var internalCode: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "bedside_observation", schema = "deviceops")
class DeviceOpsBedsideObservation(
  hospitalId: UUID,
  @Column(name = "patient_id", nullable = false)
  var patientId: UUID,
  @Column(name = "device_id")
  var deviceId: UUID? = null,
  @Column(name = "observation_type", nullable = false, length = 20)
  var observationType: String,
  @Column(name = "payload", columnDefinition = "text")
  var payload: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
  @Column(name = "recorded_at", nullable = false)
  var recordedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "device_maintenance", schema = "deviceops")
class DeviceOpsMaintenance(
  hospitalId: UUID,
  @Column(name = "device_id")
  var deviceId: UUID? = null,
  @Column(name = "maintenance_type", nullable = false, length = 20)
  var maintenanceType: String,
  @Column(name = "due_date")
  var dueDate: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
