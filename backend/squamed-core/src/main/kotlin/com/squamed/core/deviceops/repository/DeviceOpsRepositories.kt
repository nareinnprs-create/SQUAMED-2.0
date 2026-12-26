package com.squamed.core.deviceops.repository

import com.squamed.core.deviceops.domain.DeviceOpsAlarm
import com.squamed.core.deviceops.domain.DeviceOpsBedsideObservation
import com.squamed.core.deviceops.domain.DeviceOpsCommand
import com.squamed.core.deviceops.domain.DeviceOpsDevice
import com.squamed.core.deviceops.domain.DeviceOpsMaintenance
import com.squamed.core.deviceops.domain.DeviceOpsMapping
import com.squamed.core.deviceops.domain.DeviceOpsTelemetry
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface DeviceOpsDeviceRepository : JpaRepository<DeviceOpsDevice, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DeviceOpsDevice>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DeviceOpsDevice?

  fun findByHospitalIdAndDeviceCode(
    hospitalId: UUID,
    deviceCode: String,
  ): DeviceOpsDevice?
}

interface DeviceOpsTelemetryRepository : JpaRepository<DeviceOpsTelemetry, UUID> {
  fun findByHospitalIdOrderByRecordedAtDesc(hospitalId: UUID): List<DeviceOpsTelemetry>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DeviceOpsTelemetry?
}

interface DeviceOpsAlarmRepository : JpaRepository<DeviceOpsAlarm, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DeviceOpsAlarm>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DeviceOpsAlarm?
}

interface DeviceOpsCommandRepository : JpaRepository<DeviceOpsCommand, UUID> {
  fun findByHospitalIdOrderByIssuedAtDesc(hospitalId: UUID): List<DeviceOpsCommand>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DeviceOpsCommand?
}

interface DeviceOpsMappingRepository : JpaRepository<DeviceOpsMapping, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DeviceOpsMapping>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DeviceOpsMapping?
}

interface DeviceOpsBedsideObservationRepository : JpaRepository<DeviceOpsBedsideObservation, UUID> {
  fun findByHospitalIdOrderByRecordedAtDesc(hospitalId: UUID): List<DeviceOpsBedsideObservation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DeviceOpsBedsideObservation?
}

interface DeviceOpsMaintenanceRepository : JpaRepository<DeviceOpsMaintenance, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DeviceOpsMaintenance>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DeviceOpsMaintenance?
}
