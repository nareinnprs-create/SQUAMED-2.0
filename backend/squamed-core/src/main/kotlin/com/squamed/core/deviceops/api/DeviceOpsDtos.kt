package com.squamed.core.deviceops.api

import com.squamed.core.deviceops.domain.DeviceOpsAlarm
import com.squamed.core.deviceops.domain.DeviceOpsBedsideObservation
import com.squamed.core.deviceops.domain.DeviceOpsCommand
import com.squamed.core.deviceops.domain.DeviceOpsDevice
import com.squamed.core.deviceops.domain.DeviceOpsMaintenance
import com.squamed.core.deviceops.domain.DeviceOpsMapping
import com.squamed.core.deviceops.domain.DeviceOpsTelemetry
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class DeviceOpsStatusRequest(
  val status: String? = null,
)

data class DeviceOpsDeviceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val deviceCode: String,
  val deviceName: String,
  val deviceType: String,
  val location: String?,
  val status: String,
  val lastSeenAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DeviceOpsDevice) =
      DeviceOpsDeviceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        deviceCode = entity.deviceCode,
        deviceName = entity.deviceName,
        deviceType = entity.deviceType,
        location = entity.location,
        status = entity.status,
        lastSeenAt = entity.lastSeenAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DeviceOpsDeviceRequest(
  val deviceCode: String? = null,
  val deviceName: String? = null,
  val deviceType: String? = null,
  val location: String? = null,
  val status: String? = null,
)

data class DeviceOpsTelemetryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val deviceId: UUID?,
  val patientId: UUID?,
  val metricName: String,
  val metricValue: BigDecimal,
  val unit: String?,
  val status: String,
  val recordedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DeviceOpsTelemetry) =
      DeviceOpsTelemetryDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        deviceId = entity.deviceId,
        patientId = entity.patientId,
        metricName = entity.metricName,
        metricValue = entity.metricValue,
        unit = entity.unit,
        status = entity.status,
        recordedAt = entity.recordedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DeviceOpsTelemetryRequest(
  val deviceId: UUID? = null,
  val patientId: UUID? = null,
  val metricName: String? = null,
  val metricValue: BigDecimal? = null,
  val unit: String? = null,
  val status: String? = null,
  val recordedAt: Instant? = null,
)

data class DeviceOpsAlarmDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val deviceId: UUID?,
  val patientId: UUID?,
  val alarmCode: String,
  val severity: String,
  val message: String?,
  val status: String,
  val acknowledgedBy: UUID?,
  val acknowledgedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DeviceOpsAlarm) =
      DeviceOpsAlarmDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        deviceId = entity.deviceId,
        patientId = entity.patientId,
        alarmCode = entity.alarmCode,
        severity = entity.severity,
        message = entity.message,
        status = entity.status,
        acknowledgedBy = entity.acknowledgedBy,
        acknowledgedAt = entity.acknowledgedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DeviceOpsAlarmRequest(
  val deviceId: UUID? = null,
  val patientId: UUID? = null,
  val alarmCode: String? = null,
  val severity: String? = null,
  val message: String? = null,
)

data class DeviceOpsCommandDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val deviceId: UUID?,
  val commandType: String,
  val payload: String?,
  val status: String,
  val issuedBy: UUID?,
  val issuedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DeviceOpsCommand) =
      DeviceOpsCommandDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        deviceId = entity.deviceId,
        commandType = entity.commandType,
        payload = entity.payload,
        status = entity.status,
        issuedBy = entity.issuedBy,
        issuedAt = entity.issuedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DeviceOpsCommandRequest(
  val deviceId: UUID? = null,
  val commandType: String? = null,
  val payload: String? = null,
  val status: String? = null,
)

data class DeviceOpsMappingDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val deviceId: UUID?,
  val vendorCode: String,
  val internalCode: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DeviceOpsMapping) =
      DeviceOpsMappingDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        deviceId = entity.deviceId,
        vendorCode = entity.vendorCode,
        internalCode = entity.internalCode,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DeviceOpsMappingRequest(
  val deviceId: UUID? = null,
  val vendorCode: String? = null,
  val internalCode: String? = null,
  val status: String? = null,
)

data class DeviceOpsBedsideDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val deviceId: UUID?,
  val observationType: String,
  val payload: String?,
  val status: String,
  val recordedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DeviceOpsBedsideObservation) =
      DeviceOpsBedsideDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        deviceId = entity.deviceId,
        observationType = entity.observationType,
        payload = entity.payload,
        status = entity.status,
        recordedAt = entity.recordedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DeviceOpsBedsideRequest(
  val patientId: UUID? = null,
  val deviceId: UUID? = null,
  val observationType: String? = null,
  val payload: String? = null,
  val recordedAt: Instant? = null,
)

data class DeviceOpsMaintenanceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val deviceId: UUID?,
  val maintenanceType: String,
  val dueDate: LocalDate?,
  val status: String,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: DeviceOpsMaintenance) =
      DeviceOpsMaintenanceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        deviceId = entity.deviceId,
        maintenanceType = entity.maintenanceType,
        dueDate = entity.dueDate,
        status = entity.status,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class DeviceOpsMaintenanceRequest(
  val deviceId: UUID? = null,
  val maintenanceType: String? = null,
  val dueDate: LocalDate? = null,
  val status: String? = null,
)
