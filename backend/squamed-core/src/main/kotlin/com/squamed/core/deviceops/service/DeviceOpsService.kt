package com.squamed.core.deviceops.service

import com.squamed.core.deviceops.api.DeviceOpsAlarmDto
import com.squamed.core.deviceops.api.DeviceOpsAlarmRequest
import com.squamed.core.deviceops.api.DeviceOpsBedsideDto
import com.squamed.core.deviceops.api.DeviceOpsBedsideRequest
import com.squamed.core.deviceops.api.DeviceOpsCommandDto
import com.squamed.core.deviceops.api.DeviceOpsCommandRequest
import com.squamed.core.deviceops.api.DeviceOpsDeviceDto
import com.squamed.core.deviceops.api.DeviceOpsDeviceRequest
import com.squamed.core.deviceops.api.DeviceOpsMaintenanceDto
import com.squamed.core.deviceops.api.DeviceOpsMaintenanceRequest
import com.squamed.core.deviceops.api.DeviceOpsMappingDto
import com.squamed.core.deviceops.api.DeviceOpsMappingRequest
import com.squamed.core.deviceops.api.DeviceOpsStatusRequest
import com.squamed.core.deviceops.api.DeviceOpsTelemetryDto
import com.squamed.core.deviceops.api.DeviceOpsTelemetryRequest
import com.squamed.core.deviceops.domain.DeviceOpsAlarm
import com.squamed.core.deviceops.domain.DeviceOpsBedsideObservation
import com.squamed.core.deviceops.domain.DeviceOpsCommand
import com.squamed.core.deviceops.domain.DeviceOpsDevice
import com.squamed.core.deviceops.domain.DeviceOpsMaintenance
import com.squamed.core.deviceops.domain.DeviceOpsMapping
import com.squamed.core.deviceops.domain.DeviceOpsTelemetry
import com.squamed.core.deviceops.repository.DeviceOpsAlarmRepository
import com.squamed.core.deviceops.repository.DeviceOpsBedsideObservationRepository
import com.squamed.core.deviceops.repository.DeviceOpsCommandRepository
import com.squamed.core.deviceops.repository.DeviceOpsDeviceRepository
import com.squamed.core.deviceops.repository.DeviceOpsMaintenanceRepository
import com.squamed.core.deviceops.repository.DeviceOpsMappingRepository
import com.squamed.core.deviceops.repository.DeviceOpsTelemetryRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.patient.domain.PatientRecord
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class DeviceOpsService(
  private val deviceRepository: DeviceOpsDeviceRepository,
  private val telemetryRepository: DeviceOpsTelemetryRepository,
  private val alarmRepository: DeviceOpsAlarmRepository,
  private val commandRepository: DeviceOpsCommandRepository,
  private val mappingRepository: DeviceOpsMappingRepository,
  private val bedsideRepository: DeviceOpsBedsideObservationRepository,
  private val maintenanceRepository: DeviceOpsMaintenanceRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val DEVICE_TYPES = setOf("VENTILATOR", "PUMP", "MONITOR", "OXYGEN", "ANALYZER")
    val DEVICE_STATUSES = setOf("ONLINE", "OFFLINE", "MAINTENANCE", "ALARM")
    val TELEMETRY_STATUSES = setOf("RECORDED", "FLAGGED")
    val ALARM_SEVERITIES = setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")
    val ALARM_STATUSES = setOf("ACTIVE", "ACKNOWLEDGED", "CLEARED")
    val COMMAND_STATUSES = setOf("QUEUED", "SENT", "ACKNOWLEDGED", "FAILED")
    val MAPPING_STATUSES = setOf("ACTIVE", "INACTIVE")
    val OBSERVATION_TYPES = setOf("VITALS", "INFUSION", "VENTILATOR", "GLUCOSE")
    val BEDSIDE_STATUSES = setOf("RECORDED", "REVIEWED")
    val MAINTENANCE_TYPES = setOf("PM", "CALIBRATION", "REPAIR")
    val MAINTENANCE_STATUSES = setOf("PENDING", "COMPLETED", "OVERDUE")
  }

  // --- Devices -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun devices(
    hospitalId: UUID,
    status: String?,
    deviceType: String?,
  ): List<DeviceOpsDeviceDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DEVICE_STATUSES) { "DEVICEOPS_DEVICE_STATUS_INVALID" }
    val type = deviceType?.trim()?.uppercase()?.ifEmpty { null }
    if (type != null) require(type in DEVICE_TYPES) { "DEVICEOPS_DEVICE_TYPE_INVALID" }
    return deviceRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.deviceType == type }
      .map { DeviceOpsDeviceDto.from(it) }
  }

  @Transactional
  fun createDevice(
    hospitalId: UUID,
    req: DeviceOpsDeviceRequest,
  ): DeviceOpsDeviceDto {
    val code = req.deviceCode?.trim().orEmpty()
    require(code.isNotEmpty() && code.length <= 80) { "DEVICEOPS_DEVICE_CODE_INVALID" }
    require(deviceRepository.findByHospitalIdAndDeviceCode(hospitalId, code) == null) { "DEVICEOPS_DEVICE_CODE_EXISTS" }
    val name = req.deviceName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "DEVICEOPS_DEVICE_NAME_INVALID" }
    val type =
      req.deviceType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in DEVICE_TYPES) { "DEVICEOPS_DEVICE_TYPE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ONLINE"
    require(status in DEVICE_STATUSES) { "DEVICEOPS_DEVICE_STATUS_INVALID" }
    val saved =
      deviceRepository.save(
        DeviceOpsDevice(
          hospitalId = hospitalId,
          deviceCode = code,
          deviceName = name,
          deviceType = type,
          location =
            req.location
              ?.trim()
              ?.take(160)
              ?.ifEmpty { null },
          status = status,
          lastSeenAt = if (status == "ONLINE") Instant.now() else null,
        ),
      )
    if (status == "OFFLINE") publishDeviceOffline(saved)
    return DeviceOpsDeviceDto.from(saved)
  }

  @Transactional
  fun updateDeviceStatus(
    id: UUID,
    hospitalId: UUID,
    req: DeviceOpsStatusRequest,
  ): DeviceOpsDeviceDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in DEVICE_STATUSES) { "DEVICEOPS_DEVICE_STATUS_INVALID" }
    val device =
      deviceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DEVICEOPS_DEVICE_NOT_FOUND")
    val wasOffline = device.status == "OFFLINE"
    device.status = status
    if (status == "ONLINE") device.lastSeenAt = Instant.now()
    val saved = deviceRepository.save(device)
    if (status == "OFFLINE" && !wasOffline) publishDeviceOffline(saved)
    return DeviceOpsDeviceDto.from(saved)
  }

  private fun publishDeviceOffline(device: DeviceOpsDevice) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "deviceops.device_offline",
        occurredAt = Instant.now(),
        source = "deviceops",
        entityType = "device_registry",
        entityId = device.id,
        hospitalId = device.hospitalId,
        payload =
          mapOf(
            "deviceId" to device.id,
            "deviceCode" to device.deviceCode,
            "deviceName" to device.deviceName,
            "deviceType" to device.deviceType,
            "location" to device.location,
            "status" to device.status,
          ),
      ),
    )
  }

  // --- Telemetry -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun telemetry(
    hospitalId: UUID,
    deviceId: UUID?,
    patientId: UUID?,
    status: String?,
  ): List<DeviceOpsTelemetryDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in TELEMETRY_STATUSES) { "DEVICEOPS_TELEMETRY_STATUS_INVALID" }
    return telemetryRepository
      .findByHospitalIdOrderByRecordedAtDesc(hospitalId)
      .filter { deviceId == null || it.deviceId == deviceId }
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { DeviceOpsTelemetryDto.from(it) }
  }

  @Transactional
  fun createTelemetry(
    hospitalId: UUID,
    req: DeviceOpsTelemetryRequest,
  ): DeviceOpsTelemetryDto {
    req.deviceId?.let { requireDevice(hospitalId, it) }
    req.patientId?.let { findPatient(hospitalId, it) }
    val metricName = req.metricName?.trim().orEmpty()
    require(metricName.isNotEmpty() && metricName.length <= 120) { "DEVICEOPS_TELEMETRY_METRIC_INVALID" }
    val metricValue = req.metricValue ?: throw IllegalArgumentException("DEVICEOPS_TELEMETRY_VALUE_REQUIRED")
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "RECORDED"
    require(status in TELEMETRY_STATUSES) { "DEVICEOPS_TELEMETRY_STATUS_INVALID" }
    val saved =
      telemetryRepository.save(
        DeviceOpsTelemetry(
          hospitalId = hospitalId,
          deviceId = req.deviceId,
          patientId = req.patientId,
          metricName = metricName,
          metricValue = metricValue,
          unit =
            req.unit
              ?.trim()
              ?.take(40)
              ?.ifEmpty { null },
          status = status,
          recordedAt = req.recordedAt ?: Instant.now(),
        ),
      )
    return DeviceOpsTelemetryDto.from(saved)
  }

  // --- Alarms --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun alarms(
    hospitalId: UUID,
    deviceId: UUID?,
    patientId: UUID?,
    status: String?,
    severity: String?,
  ): List<DeviceOpsAlarmDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ALARM_STATUSES) { "DEVICEOPS_ALARM_STATUS_INVALID" }
    val sev = severity?.trim()?.uppercase()?.ifEmpty { null }
    if (sev != null) require(sev in ALARM_SEVERITIES) { "DEVICEOPS_ALARM_SEVERITY_INVALID" }
    return alarmRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { deviceId == null || it.deviceId == deviceId }
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .filter { sev == null || it.severity == sev }
      .map { DeviceOpsAlarmDto.from(it) }
  }

  @Transactional
  fun createAlarm(
    hospitalId: UUID,
    req: DeviceOpsAlarmRequest,
  ): DeviceOpsAlarmDto {
    req.deviceId?.let { requireDevice(hospitalId, it) }
    req.patientId?.let { findPatient(hospitalId, it) }
    val alarmCode = req.alarmCode?.trim().orEmpty()
    require(alarmCode.isNotEmpty() && alarmCode.length <= 60) { "DEVICEOPS_ALARM_CODE_INVALID" }
    val severity =
      req.severity
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(severity in ALARM_SEVERITIES) { "DEVICEOPS_ALARM_SEVERITY_INVALID" }
    val saved =
      alarmRepository.save(
        DeviceOpsAlarm(
          hospitalId = hospitalId,
          deviceId = req.deviceId,
          patientId = req.patientId,
          alarmCode = alarmCode,
          severity = severity,
          message = req.message?.trim()?.ifEmpty { null },
          status = "ACTIVE",
        ),
      )
    if (severity == "CRITICAL") publishCriticalAlarm(saved)
    return DeviceOpsAlarmDto.from(saved)
  }

  @Transactional
  fun updateAlarmStatus(
    id: UUID,
    hospitalId: UUID,
    req: DeviceOpsStatusRequest,
    actorId: UUID?,
  ): DeviceOpsAlarmDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ALARM_STATUSES) { "DEVICEOPS_ALARM_STATUS_INVALID" }
    val alarm =
      alarmRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DEVICEOPS_ALARM_NOT_FOUND")
    alarm.status = status
    when (status) {
      "ACKNOWLEDGED" -> {
        alarm.acknowledgedBy = actorId ?: alarm.acknowledgedBy
        alarm.acknowledgedAt = alarm.acknowledgedAt ?: Instant.now()
      }

      "CLEARED" -> {
        alarm.acknowledgedAt = alarm.acknowledgedAt ?: Instant.now()
      }

      else -> {
        alarm.acknowledgedBy = null
        alarm.acknowledgedAt = null
      }
    }
    return DeviceOpsAlarmDto.from(alarmRepository.save(alarm))
  }

  private fun publishCriticalAlarm(alarm: DeviceOpsAlarm) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "deviceops.critical_alarm",
        occurredAt = Instant.now(),
        source = "deviceops",
        entityType = "device_alarm",
        entityId = alarm.id,
        hospitalId = alarm.hospitalId,
        payload =
          mapOf(
            "alarmId" to alarm.id,
            "deviceId" to alarm.deviceId,
            "patientId" to alarm.patientId,
            "alarmCode" to alarm.alarmCode,
            "severity" to alarm.severity,
            "message" to alarm.message,
            "status" to alarm.status,
          ),
      ),
    )
  }

  // --- Commands ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun commands(
    hospitalId: UUID,
    deviceId: UUID?,
    status: String?,
  ): List<DeviceOpsCommandDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in COMMAND_STATUSES) { "DEVICEOPS_COMMAND_STATUS_INVALID" }
    return commandRepository
      .findByHospitalIdOrderByIssuedAtDesc(hospitalId)
      .filter { deviceId == null || it.deviceId == deviceId }
      .filter { st == null || it.status == st }
      .map { DeviceOpsCommandDto.from(it) }
  }

  @Transactional
  fun createCommand(
    hospitalId: UUID,
    req: DeviceOpsCommandRequest,
    actorId: UUID?,
  ): DeviceOpsCommandDto {
    req.deviceId?.let { requireDevice(hospitalId, it) }
    val commandType = req.commandType?.trim().orEmpty()
    require(commandType.isNotEmpty() && commandType.length <= 80) { "DEVICEOPS_COMMAND_TYPE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "QUEUED"
    require(status in COMMAND_STATUSES) { "DEVICEOPS_COMMAND_STATUS_INVALID" }
    val saved =
      commandRepository.save(
        DeviceOpsCommand(
          hospitalId = hospitalId,
          deviceId = req.deviceId,
          commandType = commandType,
          payload = req.payload?.trim()?.ifEmpty { null },
          status = status,
          issuedBy = actorId,
          issuedAt = Instant.now(),
        ),
      )
    if (status == "SENT") publishCommandSent(saved)
    return DeviceOpsCommandDto.from(saved)
  }

  @Transactional
  fun updateCommandStatus(
    id: UUID,
    hospitalId: UUID,
    req: DeviceOpsStatusRequest,
  ): DeviceOpsCommandDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in COMMAND_STATUSES) { "DEVICEOPS_COMMAND_STATUS_INVALID" }
    val command =
      commandRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DEVICEOPS_COMMAND_NOT_FOUND")
    val wasSent = command.status == "SENT"
    command.status = status
    val saved = commandRepository.save(command)
    if (status == "SENT" && !wasSent) publishCommandSent(saved)
    return DeviceOpsCommandDto.from(saved)
  }

  private fun publishCommandSent(command: DeviceOpsCommand) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "deviceops.command_sent",
        occurredAt = Instant.now(),
        source = "deviceops",
        entityType = "device_command",
        entityId = command.id,
        hospitalId = command.hospitalId,
        payload =
          mapOf(
            "commandId" to command.id,
            "deviceId" to command.deviceId,
            "commandType" to command.commandType,
            "status" to command.status,
            "issuedBy" to command.issuedBy,
          ),
      ),
    )
  }

  // --- Mappings ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun mappings(
    hospitalId: UUID,
    deviceId: UUID?,
    status: String?,
  ): List<DeviceOpsMappingDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in MAPPING_STATUSES) { "DEVICEOPS_MAPPING_STATUS_INVALID" }
    return mappingRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { deviceId == null || it.deviceId == deviceId }
      .filter { st == null || it.status == st }
      .map { DeviceOpsMappingDto.from(it) }
  }

  @Transactional
  fun createMapping(
    hospitalId: UUID,
    req: DeviceOpsMappingRequest,
  ): DeviceOpsMappingDto {
    req.deviceId?.let { requireDevice(hospitalId, it) }
    val vendorCode = req.vendorCode?.trim().orEmpty()
    require(vendorCode.isNotEmpty() && vendorCode.length <= 80) { "DEVICEOPS_MAPPING_VENDOR_CODE_INVALID" }
    val internalCode = req.internalCode?.trim().orEmpty()
    require(internalCode.isNotEmpty() && internalCode.length <= 80) { "DEVICEOPS_MAPPING_INTERNAL_CODE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in MAPPING_STATUSES) { "DEVICEOPS_MAPPING_STATUS_INVALID" }
    val saved =
      mappingRepository.save(
        DeviceOpsMapping(
          hospitalId = hospitalId,
          deviceId = req.deviceId,
          vendorCode = vendorCode,
          internalCode = internalCode,
          status = status,
        ),
      )
    return DeviceOpsMappingDto.from(saved)
  }

  @Transactional
  fun updateMappingStatus(
    id: UUID,
    hospitalId: UUID,
    req: DeviceOpsStatusRequest,
  ): DeviceOpsMappingDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in MAPPING_STATUSES) { "DEVICEOPS_MAPPING_STATUS_INVALID" }
    val mapping =
      mappingRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DEVICEOPS_MAPPING_NOT_FOUND")
    mapping.status = status
    return DeviceOpsMappingDto.from(mappingRepository.save(mapping))
  }

  // --- Bedside observations ------------------------------------------------
  @Transactional(readOnly = true)
  fun bedside(
    hospitalId: UUID,
    patientId: UUID?,
    status: String?,
  ): List<DeviceOpsBedsideDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in BEDSIDE_STATUSES) { "DEVICEOPS_BEDSIDE_STATUS_INVALID" }
    return bedsideRepository
      .findByHospitalIdOrderByRecordedAtDesc(hospitalId)
      .filter { patientId == null || it.patientId == patientId }
      .filter { st == null || it.status == st }
      .map { DeviceOpsBedsideDto.from(it) }
  }

  @Transactional
  fun createBedside(
    hospitalId: UUID,
    req: DeviceOpsBedsideRequest,
  ): DeviceOpsBedsideDto {
    val patientId = req.patientId ?: throw IllegalArgumentException("DEVICEOPS_PATIENT_REQUIRED")
    findPatient(hospitalId, patientId)
    req.deviceId?.let { requireDevice(hospitalId, it) }
    val type =
      req.observationType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in OBSERVATION_TYPES) { "DEVICEOPS_BEDSIDE_TYPE_INVALID" }
    val saved =
      bedsideRepository.save(
        DeviceOpsBedsideObservation(
          hospitalId = hospitalId,
          patientId = patientId,
          deviceId = req.deviceId,
          observationType = type,
          payload = req.payload?.trim()?.ifEmpty { null },
          status = "RECORDED",
          recordedAt = req.recordedAt ?: Instant.now(),
        ),
      )
    return DeviceOpsBedsideDto.from(saved)
  }

  @Transactional
  fun updateBedsideStatus(
    id: UUID,
    hospitalId: UUID,
    req: DeviceOpsStatusRequest,
  ): DeviceOpsBedsideDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in BEDSIDE_STATUSES) { "DEVICEOPS_BEDSIDE_STATUS_INVALID" }
    val observation =
      bedsideRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DEVICEOPS_BEDSIDE_NOT_FOUND")
    observation.status = status
    return DeviceOpsBedsideDto.from(bedsideRepository.save(observation))
  }

  // --- Maintenance ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun maintenance(
    hospitalId: UUID,
    deviceId: UUID?,
    status: String?,
  ): List<DeviceOpsMaintenanceDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in MAINTENANCE_STATUSES) { "DEVICEOPS_MAINTENANCE_STATUS_INVALID" }
    return maintenanceRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { deviceId == null || it.deviceId == deviceId }
      .filter { st == null || it.status == st }
      .map { DeviceOpsMaintenanceDto.from(it) }
  }

  @Transactional
  fun createMaintenance(
    hospitalId: UUID,
    req: DeviceOpsMaintenanceRequest,
  ): DeviceOpsMaintenanceDto {
    req.deviceId?.let { requireDevice(hospitalId, it) }
    val type =
      req.maintenanceType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in MAINTENANCE_TYPES) { "DEVICEOPS_MAINTENANCE_TYPE_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PENDING"
    require(status in MAINTENANCE_STATUSES) { "DEVICEOPS_MAINTENANCE_STATUS_INVALID" }
    val saved =
      maintenanceRepository.save(
        DeviceOpsMaintenance(
          hospitalId = hospitalId,
          deviceId = req.deviceId,
          maintenanceType = type,
          dueDate = req.dueDate,
          status = status,
          completedAt = if (status == "COMPLETED") Instant.now() else null,
        ),
      )
    return DeviceOpsMaintenanceDto.from(saved)
  }

  @Transactional
  fun updateMaintenanceStatus(
    id: UUID,
    hospitalId: UUID,
    req: DeviceOpsStatusRequest,
  ): DeviceOpsMaintenanceDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in MAINTENANCE_STATUSES) { "DEVICEOPS_MAINTENANCE_STATUS_INVALID" }
    val maintenance =
      maintenanceRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("DEVICEOPS_MAINTENANCE_NOT_FOUND")
    maintenance.status = status
    maintenance.completedAt = if (status == "COMPLETED") maintenance.completedAt ?: Instant.now() else null
    return DeviceOpsMaintenanceDto.from(maintenanceRepository.save(maintenance))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val devices = deviceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val alarms = alarmRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val commands = commandRepository.findByHospitalIdOrderByIssuedAtDesc(hospitalId)
    val mappings = mappingRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val bedside = bedsideRepository.findByHospitalIdOrderByRecordedAtDesc(hospitalId)
    val maintenance = maintenanceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "totalDevices" to devices.size,
      "onlineDevices" to devices.count { it.status == "ONLINE" },
      "offlineDevices" to devices.count { it.status == "OFFLINE" },
      "activeAlarms" to alarms.count { it.status == "ACTIVE" },
      "criticalAlarms" to alarms.count { it.status == "ACTIVE" && it.severity == "CRITICAL" },
      "queuedCommands" to commands.count { it.status == "QUEUED" },
      "activeMappings" to mappings.count { it.status == "ACTIVE" },
      "bedsideObservations" to bedside.size,
      "pendingMaintenance" to maintenance.count { it.status == "PENDING" || it.status == "OVERDUE" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun requireDevice(
    hospitalId: UUID,
    deviceId: UUID,
  ): DeviceOpsDevice =
    deviceRepository.findByIdAndHospitalId(deviceId, hospitalId)
      ?: throw IllegalArgumentException("DEVICEOPS_DEVICE_NOT_FOUND")

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ): PatientRecord {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("DEVICEOPS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "DEVICEOPS_PATIENT_NOT_FOUND" }
    return patient
  }
}
