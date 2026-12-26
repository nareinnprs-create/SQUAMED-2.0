package com.squamed.core.pharmacyplus.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.pharmacyplus.service.PharmacyPlusService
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
@RequestMapping("/api/v1/pharmacy-plus")
class PharmacyPlusController(
  private val service: PharmacyPlusService,
  private val tenantResolver: TenantResolver,
) {
  // --- Compounding ---------------------------------------------------------
  @GetMapping("/compounding")
  @RequiresPermission("pharmacyplus:read:case")
  @Transactional(readOnly = true)
  fun compoundingOrders(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PharmacyPlusCompoundingOrderDto>> =
    ApiResponse.ok(service.compoundingOrders(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/compounding")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("pharmacyplus:write:case")
  @Transactional
  fun createCompoundingOrder(
    @RequestBody req: PharmacyPlusCompoundingOrderRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyPlusCompoundingOrderDto> = ApiResponse.ok(service.createCompoundingOrder(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/compounding/{id}/status")
  @RequiresPermission("pharmacyplus:write:case")
  @Transactional
  fun updateCompoundingStatus(
    @PathVariable id: UUID,
    @RequestBody req: PharmacyPlusCompoundingStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyPlusCompoundingOrderDto> = ApiResponse.ok(service.updateCompoundingStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Unit-dose -----------------------------------------------------------
  @GetMapping("/unit-dose")
  @RequiresPermission("pharmacyplus:read:case")
  @Transactional(readOnly = true)
  fun unitDoseCarts(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PharmacyPlusUnitDoseDto>> = ApiResponse.ok(service.unitDoseCarts(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/unit-dose")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("pharmacyplus:write:case")
  @Transactional
  fun createUnitDose(
    @RequestBody req: PharmacyPlusUnitDoseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyPlusUnitDoseDto> = ApiResponse.ok(service.createUnitDose(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/unit-dose/{id}/status")
  @RequiresPermission("pharmacyplus:write:case")
  @Transactional
  fun updateUnitDoseStatus(
    @PathVariable id: UUID,
    @RequestBody req: PharmacyPlusUnitDoseStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyPlusUnitDoseDto> = ApiResponse.ok(service.updateUnitDoseStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- NDPS register -------------------------------------------------------
  @GetMapping("/ndps-register")
  @RequiresPermission("pharmacyplus:read:case")
  @Transactional(readOnly = true)
  fun ndpsEntries(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PharmacyPlusNdpsDto>> = ApiResponse.ok(service.ndpsEntries(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/ndps-register")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("pharmacyplus:manage:ndps")
  @Transactional
  fun createNdpsEntry(
    @RequestBody req: PharmacyPlusNdpsRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyPlusNdpsDto> = ApiResponse.ok(service.createNdpsEntry(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/ndps-register/{id}/status")
  @RequiresPermission("pharmacyplus:manage:ndps")
  @Transactional
  fun updateNdpsStatus(
    @PathVariable id: UUID,
    @RequestBody req: PharmacyPlusNdpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyPlusNdpsDto> = ApiResponse.ok(service.updateNdpsStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Schedule H register -------------------------------------------------
  @GetMapping("/schedule-h")
  @RequiresPermission("pharmacyplus:read:case")
  @Transactional(readOnly = true)
  fun scheduleHEntries(
    @RequestParam(name = "scheduleClass", required = false) scheduleClass: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PharmacyPlusScheduleHDto>> = ApiResponse.ok(service.scheduleHEntries(tenantResolver.pinOrDefault(principal, null), scheduleClass))

  @PostMapping("/schedule-h")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("pharmacyplus:write:case")
  @Transactional
  fun createScheduleHEntry(
    @RequestBody req: PharmacyPlusScheduleHRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyPlusScheduleHDto> = ApiResponse.ok(service.createScheduleHEntry(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/schedule-h/{id}/status")
  @RequiresPermission("pharmacyplus:write:case")
  @Transactional
  fun updateScheduleHStatus(
    @PathVariable id: UUID,
    @RequestBody req: PharmacyPlusScheduleHStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyPlusScheduleHDto> = ApiResponse.ok(service.updateScheduleHStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Medication reconciliation -------------------------------------------
  @GetMapping("/med-rec")
  @RequiresPermission("pharmacyplus:read:case")
  @Transactional(readOnly = true)
  fun medRecs(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PharmacyPlusMedRecDto>> = ApiResponse.ok(service.medRecs(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/med-rec")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("pharmacyplus:write:case")
  @Transactional
  fun createMedRec(
    @RequestBody req: PharmacyPlusMedRecRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyPlusMedRecDto> = ApiResponse.ok(service.createMedRec(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/med-rec/{id}/status")
  @RequiresPermission("pharmacyplus:write:case")
  @Transactional
  fun updateMedRecStatus(
    @PathVariable id: UUID,
    @RequestBody req: PharmacyPlusMedRecStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyPlusMedRecDto> = ApiResponse.ok(service.updateMedRecStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Drug interactions ---------------------------------------------------
  @GetMapping("/interactions")
  @RequiresPermission("pharmacyplus:read:case")
  @Transactional(readOnly = true)
  fun interactions(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PharmacyPlusInteractionDto>> = ApiResponse.ok(service.interactions(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/interactions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("pharmacyplus:write:case")
  @Transactional
  fun createInteraction(
    @RequestBody req: PharmacyPlusInteractionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyPlusInteractionDto> = ApiResponse.ok(service.createInteraction(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/interactions/{id}/status")
  @RequiresPermission("pharmacyplus:write:case")
  @Transactional
  fun updateInteractionStatus(
    @PathVariable id: UUID,
    @RequestBody req: PharmacyPlusInteractionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyPlusInteractionDto> = ApiResponse.ok(service.updateInteractionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Returns -------------------------------------------------------------
  @GetMapping("/returns")
  @RequiresPermission("pharmacyplus:read:case")
  @Transactional(readOnly = true)
  fun returns(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PharmacyPlusReturnDto>> = ApiResponse.ok(service.returns(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/returns")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("pharmacyplus:write:case")
  @Transactional
  fun createReturn(
    @RequestBody req: PharmacyPlusReturnRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyPlusReturnDto> = ApiResponse.ok(service.createReturn(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/returns/{id}/status")
  @RequiresPermission("pharmacyplus:write:case")
  @Transactional
  fun updateReturnStatus(
    @PathVariable id: UUID,
    @RequestBody req: PharmacyPlusReturnStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PharmacyPlusReturnDto> = ApiResponse.ok(service.updateReturnStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("pharmacyplus:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
