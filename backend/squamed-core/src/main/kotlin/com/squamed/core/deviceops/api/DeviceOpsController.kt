package com.squamed.core.deviceops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.deviceops.service.DeviceOpsService
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/device-ops")
class DeviceOpsController(
  private val service: DeviceOpsService,
  private val tenantResolver: TenantResolver,
) {
  // --- Devices -------------------------------------------------------------
  @GetMapping("/devices")
  @RequiresPermission("deviceops:read:device")
  @Transactional(readOnly = true)
  fun devices(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "deviceType", required = false) deviceType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DeviceOpsDeviceDto>> = ApiResponse.ok(service.devices(tenantResolver.pinOrDefault(principal, null), status, deviceType))

  @PostMapping("/devices")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("deviceops:write:device")
  @Transactional
  fun createDevice(
    @RequestBody req: DeviceOpsDeviceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeviceOpsDeviceDto> = ApiResponse.ok(service.createDevice(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/devices/{id}/status")
  @RequiresPermission("deviceops:write:device")
  @Transactional
  fun updateDeviceStatus(
    @PathVariable id: UUID,
    @RequestBody req: DeviceOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeviceOpsDeviceDto> = ApiResponse.ok(service.updateDeviceStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Telemetry -----------------------------------------------------------
  @GetMapping("/telemetry")
  @RequiresPermission("deviceops:read:device")
  @Transactional(readOnly = true)
  fun telemetry(
    @RequestParam(name = "deviceId", required = false) deviceId: UUID?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DeviceOpsTelemetryDto>> = ApiResponse.ok(service.telemetry(tenantResolver.pinOrDefault(principal, null), deviceId, patientId, status))

  @PostMapping("/telemetry")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("deviceops:write:device")
  @Transactional
  fun createTelemetry(
    @RequestBody req: DeviceOpsTelemetryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeviceOpsTelemetryDto> = ApiResponse.ok(service.createTelemetry(tenantResolver.pinOrDefault(principal, null), req))

  // --- Alarms --------------------------------------------------------------
  @GetMapping("/alarms")
  @RequiresPermission("deviceops:read:device")
  @Transactional(readOnly = true)
  fun alarms(
    @RequestParam(name = "deviceId", required = false) deviceId: UUID?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "severity", required = false) severity: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DeviceOpsAlarmDto>> = ApiResponse.ok(service.alarms(tenantResolver.pinOrDefault(principal, null), deviceId, patientId, status, severity))

  @PostMapping("/alarms")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("deviceops:manage:alarm")
  @Transactional
  fun createAlarm(
    @RequestBody req: DeviceOpsAlarmRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeviceOpsAlarmDto> = ApiResponse.ok(service.createAlarm(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/alarms/{id}/status")
  @RequiresPermission("deviceops:manage:alarm")
  @Transactional
  fun updateAlarmStatus(
    @PathVariable id: UUID,
    @RequestBody req: DeviceOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeviceOpsAlarmDto> = ApiResponse.ok(service.updateAlarmStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  // --- Commands ------------------------------------------------------------
  @GetMapping("/commands")
  @RequiresPermission("deviceops:read:device")
  @Transactional(readOnly = true)
  fun commands(
    @RequestParam(name = "deviceId", required = false) deviceId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DeviceOpsCommandDto>> = ApiResponse.ok(service.commands(tenantResolver.pinOrDefault(principal, null), deviceId, status))

  @PostMapping("/commands")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("deviceops:write:device")
  @Transactional
  fun createCommand(
    @RequestBody req: DeviceOpsCommandRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeviceOpsCommandDto> = ApiResponse.ok(service.createCommand(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PatchMapping("/commands/{id}/status")
  @RequiresPermission("deviceops:write:device")
  @Transactional
  fun updateCommandStatus(
    @PathVariable id: UUID,
    @RequestBody req: DeviceOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeviceOpsCommandDto> = ApiResponse.ok(service.updateCommandStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Mappings ------------------------------------------------------------
  @GetMapping("/mappings")
  @RequiresPermission("deviceops:read:device")
  @Transactional(readOnly = true)
  fun mappings(
    @RequestParam(name = "deviceId", required = false) deviceId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DeviceOpsMappingDto>> = ApiResponse.ok(service.mappings(tenantResolver.pinOrDefault(principal, null), deviceId, status))

  @PostMapping("/mappings")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("deviceops:write:device")
  @Transactional
  fun createMapping(
    @RequestBody req: DeviceOpsMappingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeviceOpsMappingDto> = ApiResponse.ok(service.createMapping(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/mappings/{id}/status")
  @RequiresPermission("deviceops:write:device")
  @Transactional
  fun updateMappingStatus(
    @PathVariable id: UUID,
    @RequestBody req: DeviceOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeviceOpsMappingDto> = ApiResponse.ok(service.updateMappingStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Bedside observations ------------------------------------------------
  @GetMapping("/bedside")
  @RequiresPermission("deviceops:read:device")
  @Transactional(readOnly = true)
  fun bedside(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DeviceOpsBedsideDto>> = ApiResponse.ok(service.bedside(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/bedside")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("deviceops:write:device")
  @Transactional
  fun createBedside(
    @RequestBody req: DeviceOpsBedsideRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeviceOpsBedsideDto> = ApiResponse.ok(service.createBedside(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/bedside/{id}/status")
  @RequiresPermission("deviceops:write:device")
  @Transactional
  fun updateBedsideStatus(
    @PathVariable id: UUID,
    @RequestBody req: DeviceOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeviceOpsBedsideDto> = ApiResponse.ok(service.updateBedsideStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Maintenance ---------------------------------------------------------
  @GetMapping("/maintenance")
  @RequiresPermission("deviceops:read:device")
  @Transactional(readOnly = true)
  fun maintenance(
    @RequestParam(name = "deviceId", required = false) deviceId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DeviceOpsMaintenanceDto>> = ApiResponse.ok(service.maintenance(tenantResolver.pinOrDefault(principal, null), deviceId, status))

  @PostMapping("/maintenance")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("deviceops:write:device")
  @Transactional
  fun createMaintenance(
    @RequestBody req: DeviceOpsMaintenanceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeviceOpsMaintenanceDto> = ApiResponse.ok(service.createMaintenance(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/maintenance/{id}/status")
  @RequiresPermission("deviceops:write:device")
  @Transactional
  fun updateMaintenanceStatus(
    @PathVariable id: UUID,
    @RequestBody req: DeviceOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeviceOpsMaintenanceDto> = ApiResponse.ok(service.updateMaintenanceStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("deviceops:read:device")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
