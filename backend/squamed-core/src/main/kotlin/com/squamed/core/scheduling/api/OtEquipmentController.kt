package com.squamed.core.scheduling.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.scheduling.service.OtEquipmentService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/schedules")
class OtEquipmentController(
  private val service: OtEquipmentService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/ot")
  @RequiresPermission("scheduling:read:schedule")
  @Transactional(readOnly = true)
  fun otSchedules(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OtScheduleView>> = ApiResponse.ok(service.otSchedules(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/ot")
  @RequiresPermission("scheduling:write:schedule")
  @Transactional
  fun createOtSchedule(
    @RequestBody dto: OtScheduleCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtScheduleView> = ApiResponse.ok(service.createOtSchedule(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/ot/{id}/status")
  @RequiresPermission("scheduling:write:schedule")
  @Transactional
  fun updateOtStatus(
    @PathVariable id: UUID,
    @RequestBody dto: OtScheduleStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtScheduleView> = ApiResponse.ok(service.updateOtStatus(id, tenantResolver.pinOrDefault(principal, null), dto.status, principal.userId))

  @GetMapping("/equipment")
  @RequiresPermission("scheduling:read:schedule")
  @Transactional(readOnly = true)
  fun equipmentBookings(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EquipmentBookingView>> = ApiResponse.ok(service.equipmentBookings(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/equipment")
  @RequiresPermission("scheduling:write:schedule")
  @Transactional
  fun createEquipmentBooking(
    @RequestBody dto: EquipmentBookingCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EquipmentBookingView> = ApiResponse.ok(service.createEquipmentBooking(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/equipment/{id}/status")
  @RequiresPermission("scheduling:write:schedule")
  @Transactional
  fun updateEquipmentStatus(
    @PathVariable id: UUID,
    @RequestBody dto: EquipmentBookingStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EquipmentBookingView> =
    ApiResponse.ok(service.updateEquipmentStatus(id, tenantResolver.pinOrDefault(principal, null), dto.status, principal.userId))
}
