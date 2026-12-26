package com.squamed.core.paedplus.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.paedplus.service.PaedPlusService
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
@RequestMapping("/api/v1/paediatrics-plus")
class PaedPlusController(
  private val service: PaedPlusService,
  private val tenantResolver: TenantResolver,
) {
  // --- PICU ----------------------------------------------------------------
  @GetMapping("/picu")
  @RequiresPermission("paedplus:read:case")
  @Transactional(readOnly = true)
  fun picuAdmissions(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PaedPlusPicuAdmissionDto>> = ApiResponse.ok(service.picuAdmissions(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/picu")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("paedplus:write:case")
  @Transactional
  fun createPicuAdmission(
    @RequestBody req: PaedPlusPicuAdmissionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaedPlusPicuAdmissionDto> = ApiResponse.ok(service.createPicuAdmission(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/picu/{id}/status")
  @RequiresPermission("paedplus:write:case")
  @Transactional
  fun updatePicuStatus(
    @PathVariable id: UUID,
    @RequestBody req: PaedPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaedPlusPicuAdmissionDto> = ApiResponse.ok(service.updatePicuStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- IMNCI ---------------------------------------------------------------
  @GetMapping("/imnci")
  @RequiresPermission("paedplus:read:case")
  @Transactional(readOnly = true)
  fun imnciCases(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PaedPlusImnciCaseDto>> = ApiResponse.ok(service.imnciCases(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/imnci")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("paedplus:write:case")
  @Transactional
  fun createImnciCase(
    @RequestBody req: PaedPlusImnciCaseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaedPlusImnciCaseDto> = ApiResponse.ok(service.createImnciCase(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/imnci/{id}/status")
  @RequiresPermission("paedplus:write:case")
  @Transactional
  fun updateImnciStatus(
    @PathVariable id: UUID,
    @RequestBody req: PaedPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaedPlusImnciCaseDto> = ApiResponse.ok(service.updateImnciStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- SAM/MAM -------------------------------------------------------------
  @GetMapping("/malnutrition")
  @RequiresPermission("paedplus:read:case")
  @Transactional(readOnly = true)
  fun malnutritionCases(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PaedPlusSamMamCaseDto>> = ApiResponse.ok(service.malnutritionCases(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/malnutrition")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("paedplus:write:case")
  @Transactional
  fun createMalnutritionCase(
    @RequestBody req: PaedPlusSamMamCaseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaedPlusSamMamCaseDto> = ApiResponse.ok(service.createMalnutritionCase(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/malnutrition/{id}/status")
  @RequiresPermission("paedplus:write:case")
  @Transactional
  fun updateMalnutritionStatus(
    @PathVariable id: UUID,
    @RequestBody req: PaedPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaedPlusSamMamCaseDto> = ApiResponse.ok(service.updateMalnutritionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- ORS-zinc ------------------------------------------------------------
  @GetMapping("/ors-zinc")
  @RequiresPermission("paedplus:read:case")
  @Transactional(readOnly = true)
  fun orsZincRecords(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PaedPlusOrsZincRecordDto>> = ApiResponse.ok(service.orsZincRecords(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/ors-zinc")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("paedplus:write:case")
  @Transactional
  fun createOrsZincRecord(
    @RequestBody req: PaedPlusOrsZincRecordRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaedPlusOrsZincRecordDto> = ApiResponse.ok(service.createOrsZincRecord(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/ors-zinc/{id}/status")
  @RequiresPermission("paedplus:write:case")
  @Transactional
  fun updateOrsZincStatus(
    @PathVariable id: UUID,
    @RequestBody req: PaedPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaedPlusOrsZincRecordDto> = ApiResponse.ok(service.updateOrsZincStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Vitamin A / deworming ----------------------------------------------
  @GetMapping("/vitamin-a")
  @RequiresPermission("paedplus:read:case")
  @Transactional(readOnly = true)
  fun vitaminARecords(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PaedPlusVitaminADewormingDto>> = ApiResponse.ok(service.vitaminARecords(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/vitamin-a")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("paedplus:write:case")
  @Transactional
  fun createVitaminARecord(
    @RequestBody req: PaedPlusVitaminADewormingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaedPlusVitaminADewormingDto> = ApiResponse.ok(service.createVitaminARecord(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/vitamin-a/{id}/status")
  @RequiresPermission("paedplus:write:case")
  @Transactional
  fun updateVitaminAStatus(
    @PathVariable id: UUID,
    @RequestBody req: PaedPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaedPlusVitaminADewormingDto> = ApiResponse.ok(service.updateVitaminAStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- UIP -----------------------------------------------------------------
  @GetMapping("/uip")
  @RequiresPermission("paedplus:read:case")
  @Transactional(readOnly = true)
  fun uipSchedules(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PaedPlusUipScheduleDto>> = ApiResponse.ok(service.uipSchedules(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/uip")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("paedplus:manage:uip")
  @Transactional
  fun createUipSchedule(
    @RequestBody req: PaedPlusUipScheduleRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaedPlusUipScheduleDto> = ApiResponse.ok(service.createUipSchedule(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/uip/{id}/status")
  @RequiresPermission("paedplus:manage:uip")
  @Transactional
  fun updateUipStatus(
    @PathVariable id: UUID,
    @RequestBody req: PaedPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaedPlusUipScheduleDto> = ApiResponse.ok(service.updateUipStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- AEFI ----------------------------------------------------------------
  @GetMapping("/aefi")
  @RequiresPermission("paedplus:read:case")
  @Transactional(readOnly = true)
  fun aefiReports(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PaedPlusAefiReportDto>> = ApiResponse.ok(service.aefiReports(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/aefi")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("paedplus:write:case")
  @Transactional
  fun createAefiReport(
    @RequestBody req: PaedPlusAefiReportRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaedPlusAefiReportDto> = ApiResponse.ok(service.createAefiReport(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/aefi/{id}/status")
  @RequiresPermission("paedplus:write:case")
  @Transactional
  fun updateAefiStatus(
    @PathVariable id: UUID,
    @RequestBody req: PaedPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaedPlusAefiReportDto> = ApiResponse.ok(service.updateAefiStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Growth --------------------------------------------------------------
  @GetMapping("/growth")
  @RequiresPermission("paedplus:read:case")
  @Transactional(readOnly = true)
  fun growthMeasurements(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PaedPlusGrowthMeasurementDto>> =
    ApiResponse.ok(service.growthMeasurements(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/growth")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("paedplus:write:case")
  @Transactional
  fun createGrowthMeasurement(
    @RequestBody req: PaedPlusGrowthMeasurementRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaedPlusGrowthMeasurementDto> = ApiResponse.ok(service.createGrowthMeasurement(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/growth/{id}/status")
  @RequiresPermission("paedplus:write:case")
  @Transactional
  fun updateGrowthStatus(
    @PathVariable id: UUID,
    @RequestBody req: PaedPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaedPlusGrowthMeasurementDto> = ApiResponse.ok(service.updateGrowthStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Paediatric dose orders ---------------------------------------------
  @GetMapping("/dose-orders")
  @RequiresPermission("paedplus:read:case")
  @Transactional(readOnly = true)
  fun doseOrders(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PaedPlusPaediatricDoseOrderDto>> = ApiResponse.ok(service.doseOrders(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/dose-orders")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("paedplus:write:case")
  @Transactional
  fun createDoseOrder(
    @RequestBody req: PaedPlusPaediatricDoseOrderRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaedPlusPaediatricDoseOrderDto> = ApiResponse.ok(service.createDoseOrder(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/dose-orders/{id}/status")
  @RequiresPermission("paedplus:write:case")
  @Transactional
  fun updateDoseOrderStatus(
    @PathVariable id: UUID,
    @RequestBody req: PaedPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaedPlusPaediatricDoseOrderDto> = ApiResponse.ok(service.updateDoseOrderStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- School screening ----------------------------------------------------
  @GetMapping("/school-screening")
  @RequiresPermission("paedplus:read:case")
  @Transactional(readOnly = true)
  fun schoolScreenings(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PaedPlusSchoolHealthScreeningDto>> =
    ApiResponse.ok(service.schoolScreenings(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/school-screening")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("paedplus:write:case")
  @Transactional
  fun createSchoolScreening(
    @RequestBody req: PaedPlusSchoolHealthScreeningRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaedPlusSchoolHealthScreeningDto> = ApiResponse.ok(service.createSchoolScreening(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/school-screening/{id}/status")
  @RequiresPermission("paedplus:write:case")
  @Transactional
  fun updateSchoolScreeningStatus(
    @PathVariable id: UUID,
    @RequestBody req: PaedPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PaedPlusSchoolHealthScreeningDto> = ApiResponse.ok(service.updateSchoolScreeningStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("paedplus:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
