package com.squamed.core.adtops.api

import com.squamed.core.adtops.service.AdtOpsService
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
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
@RequestMapping("/api/v1/adt-ops")
class AdtOpsController(
  private val service: AdtOpsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/admissions")
  @RequiresPermission("adtops:read:case")
  @Transactional(readOnly = true)
  fun admissions(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AdtAdmissionDto>> = ApiResponse.ok(service.admissions(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/admissions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("adtops:write:case")
  @Transactional
  fun createAdmission(
    @RequestBody req: AdtAdmissionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdtAdmissionDto> = ApiResponse.ok(service.createAdmission(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/admissions/{id}/status")
  @RequiresPermission("adtops:write:case")
  @Transactional
  fun updateAdmissionStatus(
    @PathVariable id: UUID,
    @RequestBody req: AdtAdmissionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdtAdmissionDto> = ApiResponse.ok(service.updateAdmissionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/bed-board")
  @RequiresPermission("adtops:read:case")
  @Transactional(readOnly = true)
  fun bedBoard(
    @RequestParam(name = "ward", required = false) ward: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AdtBedBoardRow>> = ApiResponse.ok(service.bedBoard(tenantResolver.pinOrDefault(principal, null), ward))

  @GetMapping("/reservations")
  @RequiresPermission("adtops:read:case")
  @Transactional(readOnly = true)
  fun reservations(
    @RequestParam(name = "ward", required = false) ward: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AdtBedReservationDto>> = ApiResponse.ok(service.reservations(tenantResolver.pinOrDefault(principal, null), ward, status))

  @PostMapping("/reservations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("adtops:manage:bed")
  @Transactional
  fun createReservation(
    @RequestBody req: AdtBedReservationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdtBedReservationDto> = ApiResponse.ok(service.createReservation(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/reservations/{id}/status")
  @RequiresPermission("adtops:manage:bed")
  @Transactional
  fun updateReservationStatus(
    @PathVariable id: UUID,
    @RequestBody req: AdtBedReservationStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdtBedReservationDto> = ApiResponse.ok(service.updateReservationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/transfers")
  @RequiresPermission("adtops:read:case")
  @Transactional(readOnly = true)
  fun transfers(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AdtTransferDto>> = ApiResponse.ok(service.transfers(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/transfers")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("adtops:write:case")
  @Transactional
  fun createTransfer(
    @RequestBody req: AdtTransferRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdtTransferDto> = ApiResponse.ok(service.createTransfer(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/transfers/{id}/status")
  @RequiresPermission("adtops:write:case")
  @Transactional
  fun updateTransferStatus(
    @PathVariable id: UUID,
    @RequestBody req: AdtTransferStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdtTransferDto> = ApiResponse.ok(service.updateTransferStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/discharge-plans")
  @RequiresPermission("adtops:read:case")
  @Transactional(readOnly = true)
  fun dischargePlans(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AdtDischargePlanDto>> = ApiResponse.ok(service.dischargePlans(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/discharge-plans")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("adtops:write:case")
  @Transactional
  fun createDischargePlan(
    @RequestBody req: AdtDischargePlanRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdtDischargePlanDto> = ApiResponse.ok(service.createDischargePlan(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/discharge-plans/{id}/status")
  @RequiresPermission("adtops:write:case")
  @Transactional
  fun updateDischargePlanStatus(
    @PathVariable id: UUID,
    @RequestBody req: AdtDischargePlanStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdtDischargePlanDto> =
    ApiResponse.ok(
      service.updateDischargePlanStatus(id, tenantResolver.pinOrDefault(principal, null), principal.userId, req),
    )

  @GetMapping("/discharge-summaries")
  @RequiresPermission("adtops:read:case")
  @Transactional(readOnly = true)
  fun dischargeSummaries(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AdtDischargeSummaryDto>> = ApiResponse.ok(service.dischargeSummaries(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/discharge-summaries")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("adtops:write:case")
  @Transactional
  fun createDischargeSummary(
    @RequestBody req: AdtDischargeSummaryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdtDischargeSummaryDto> = ApiResponse.ok(service.createDischargeSummary(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/discharge-summaries/{id}/finalize")
  @RequiresPermission("adtops:write:case")
  @Transactional
  fun finalizeDischargeSummary(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdtDischargeSummaryDto> =
    ApiResponse.ok(
      service.finalizeDischargeSummary(id, tenantResolver.pinOrDefault(principal, null), principal.userId),
    )

  @GetMapping("/tto-items")
  @RequiresPermission("adtops:read:case")
  @Transactional(readOnly = true)
  fun ttoItems(
    @RequestParam(name = "dischargePlanId", required = false) dischargePlanId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AdtTtoItemDto>> = ApiResponse.ok(service.ttoItems(tenantResolver.pinOrDefault(principal, null), dischargePlanId))

  @PostMapping("/tto-items")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("adtops:write:case")
  @Transactional
  fun createTtoItem(
    @RequestBody req: AdtTtoItemRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdtTtoItemDto> = ApiResponse.ok(service.createTtoItem(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/birth-death")
  @RequiresPermission("adtops:read:case")
  @Transactional(readOnly = true)
  fun birthDeathRecords(
    @RequestParam(name = "recordType", required = false) recordType: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AdtBirthDeathDto>> = ApiResponse.ok(service.birthDeathRecords(tenantResolver.pinOrDefault(principal, null), recordType, status))

  @PostMapping("/birth-death")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("adtops:write:case")
  @Transactional
  fun createBirthDeathRecord(
    @RequestBody req: AdtBirthDeathRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdtBirthDeathDto> = ApiResponse.ok(service.createBirthDeathRecord(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/birth-death/{id}/status")
  @RequiresPermission("adtops:write:case")
  @Transactional
  fun updateBirthDeathStatus(
    @PathVariable id: UUID,
    @RequestBody req: AdtBirthDeathStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AdtBirthDeathDto> = ApiResponse.ok(service.updateBirthDeathStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("adtops:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
