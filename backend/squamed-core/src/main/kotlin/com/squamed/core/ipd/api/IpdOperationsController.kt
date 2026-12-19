package com.squamed.core.ipd.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.ipd.service.IpdOperationsService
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
@RequestMapping("/api/v1/ipd")
class IpdOperationsController(
  private val service: IpdOperationsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/housekeeping")
  @RequiresPermission("ipd:read:admission")
  @Transactional(readOnly = true)
  fun housekeeping(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BedHousekeepingView>> = ApiResponse.ok(service.housekeeping(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/housekeeping")
  @RequiresPermission("ipd:write:admission")
  @Transactional
  fun requestHousekeeping(
    @RequestBody dto: HousekeepingRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BedHousekeepingView> = ApiResponse.ok(service.requestHousekeeping(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/housekeeping/{id}/start")
  @RequiresPermission("ipd:write:admission")
  @Transactional
  fun startHousekeeping(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BedHousekeepingView> = ApiResponse.ok(service.startHousekeeping(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/housekeeping/{id}/complete")
  @RequiresPermission("ipd:write:admission")
  @Transactional
  fun completeHousekeeping(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: HousekeepingActionDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BedHousekeepingView> = ApiResponse.ok(service.completeHousekeeping(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/reservations")
  @RequiresPermission("ipd:read:admission")
  @Transactional(readOnly = true)
  fun reservations(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BedReservationView>> = ApiResponse.ok(service.reservations(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/reservations")
  @RequiresPermission("ipd:write:admission")
  @Transactional
  fun createReservation(
    @RequestBody dto: ReservationCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BedReservationView> = ApiResponse.ok(service.createReservation(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/reservations/{id}/cancel")
  @RequiresPermission("ipd:write:admission")
  @Transactional
  fun cancelReservation(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BedReservationView> = ApiResponse.ok(service.cancelReservation(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/reservations/{id}/fulfil")
  @RequiresPermission("ipd:write:admission")
  @Transactional
  fun fulfilReservation(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: ReservationFulfilDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BedReservationView> = ApiResponse.ok(service.fulfilReservation(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/discharge-clearance")
  @RequiresPermission("ipd:read:admission")
  @Transactional(readOnly = true)
  fun clearances(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DischargeClearanceView>> = ApiResponse.ok(service.clearances(tenantResolver.pinOrDefault(principal, null), status))

  @GetMapping("/admissions/{admissionId}/discharge-clearance")
  @RequiresPermission("ipd:read:admission")
  @Transactional(readOnly = true)
  fun clearanceForAdmission(
    @PathVariable admissionId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DischargeClearanceView> = ApiResponse.ok(service.clearanceForAdmission(admissionId, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/admissions/{admissionId}/discharge-clearance")
  @RequiresPermission("ipd:write:admission")
  @Transactional
  fun initClearance(
    @PathVariable admissionId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DischargeClearanceView> = ApiResponse.ok(service.initClearance(admissionId, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/discharge-clearance/{id}/item")
  @RequiresPermission("ipd:write:admission")
  @Transactional
  fun setClearanceItem(
    @PathVariable id: UUID,
    @RequestBody dto: ClearanceItemDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DischargeClearanceView> = ApiResponse.ok(service.setClearanceItem(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/discharge-clearance/{id}/complete")
  @RequiresPermission("ipd:write:admission")
  @Transactional
  fun completeClearance(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DischargeClearanceView> = ApiResponse.ok(service.completeClearance(id, tenantResolver.pinOrDefault(principal, null), principal.userId))
}
