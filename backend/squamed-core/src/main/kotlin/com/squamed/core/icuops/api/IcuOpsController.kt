package com.squamed.core.icuops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.icuops.service.IcuOpsService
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
@RequestMapping("/api/v1/icu-ops")
class IcuOpsController(
  private val service: IcuOpsService,
  private val tenantResolver: TenantResolver,
) {
  // --- HDU flowsheets ------------------------------------------------------
  @GetMapping("/flowsheets")
  @RequiresPermission("icuops:read:case")
  @Transactional(readOnly = true)
  fun flowsheets(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FlowSheetDto>> = ApiResponse.ok(service.flowsheets(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/flowsheets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("icuops:write:case")
  @Transactional
  fun createFlowSheet(
    @RequestBody req: FlowSheetRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FlowSheetDto> = ApiResponse.ok(service.createFlowSheet(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/flowsheets/{id}/status")
  @RequiresPermission("icuops:write:case")
  @Transactional
  fun updateFlowSheetStatus(
    @PathVariable id: UUID,
    @RequestBody req: FlowSheetStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FlowSheetDto> = ApiResponse.ok(service.updateFlowSheetStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Ventilator weaning --------------------------------------------------
  @GetMapping("/vent-weaning")
  @RequiresPermission("icuops:read:case")
  @Transactional(readOnly = true)
  fun ventWeaning(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VentWeaningDto>> = ApiResponse.ok(service.ventWeaning(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/vent-weaning")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("icuops:write:case")
  @Transactional
  fun createVentWeaning(
    @RequestBody req: VentWeaningRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VentWeaningDto> = ApiResponse.ok(service.createVentWeaning(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/vent-weaning/{id}/status")
  @RequiresPermission("icuops:write:case")
  @Transactional
  fun updateVentWeaningStatus(
    @PathVariable id: UUID,
    @RequestBody req: VentWeaningStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VentWeaningDto> = ApiResponse.ok(service.updateVentWeaningStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Infusion pumps ------------------------------------------------------
  @GetMapping("/infusions")
  @RequiresPermission("icuops:read:case")
  @Transactional(readOnly = true)
  fun infusions(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InfusionDto>> = ApiResponse.ok(service.infusions(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/infusions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("icuops:write:case")
  @Transactional
  fun createInfusion(
    @RequestBody req: InfusionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InfusionDto> = ApiResponse.ok(service.createInfusion(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/infusions/{id}/status")
  @RequiresPermission("icuops:write:case")
  @Transactional
  fun updateInfusionStatus(
    @PathVariable id: UUID,
    @RequestBody req: InfusionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InfusionDto> = ApiResponse.ok(service.updateInfusionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- NEWS-MEWS -----------------------------------------------------------
  @GetMapping("/news-scores")
  @RequiresPermission("icuops:read:case")
  @Transactional(readOnly = true)
  fun newsScores(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "riskLevel", required = false) riskLevel: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NewsScoreDto>> = ApiResponse.ok(service.newsScores(tenantResolver.pinOrDefault(principal, null), patientId, riskLevel))

  @PostMapping("/news-scores")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("icuops:write:case")
  @Transactional
  fun createNewsScore(
    @RequestBody req: NewsScoreRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NewsScoreDto> = ApiResponse.ok(service.createNewsScore(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/news-scores/{id}/escalate")
  @RequiresPermission("icuops:write:case")
  @Transactional
  fun escalateNewsScore(
    @PathVariable id: UUID,
    @RequestBody(required = false) req: NewsEscalateRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NewsScoreDto> = ApiResponse.ok(service.escalateNewsScore(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Code blue -----------------------------------------------------------
  @GetMapping("/code-blue")
  @RequiresPermission("icuops:read:case")
  @Transactional(readOnly = true)
  fun codeBlueEvents(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CodeBlueDto>> = ApiResponse.ok(service.codeBlueEvents(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/code-blue")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("icuops:write:case")
  @Transactional
  fun createCodeBlue(
    @RequestBody req: CodeBlueRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CodeBlueDto> = ApiResponse.ok(service.createCodeBlue(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/code-blue/{id}/status")
  @RequiresPermission("icuops:write:case")
  @Transactional
  fun updateCodeBlueStatus(
    @PathVariable id: UUID,
    @RequestBody req: CodeBlueStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CodeBlueDto> = ApiResponse.ok(service.updateCodeBlueStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Tele-ICU consults ---------------------------------------------------
  @GetMapping("/tele-icu")
  @RequiresPermission("icuops:read:case")
  @Transactional(readOnly = true)
  fun teleIcuConsults(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TeleIcuDto>> = ApiResponse.ok(service.teleIcuConsults(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/tele-icu")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("icuops:manage:teleicu")
  @Transactional
  fun createTeleIcuConsult(
    @RequestBody req: TeleIcuRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TeleIcuDto> = ApiResponse.ok(service.createTeleIcuConsult(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/tele-icu/{id}/status")
  @RequiresPermission("icuops:manage:teleicu")
  @Transactional
  fun updateTeleIcuStatus(
    @PathVariable id: UUID,
    @RequestBody req: TeleIcuStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TeleIcuDto> = ApiResponse.ok(service.updateTeleIcuStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Device telemetry ----------------------------------------------------
  @GetMapping("/devices")
  @RequiresPermission("icuops:read:case")
  @Transactional(readOnly = true)
  fun devices(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DeviceTelemetryDto>> = ApiResponse.ok(service.devices(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/devices")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("icuops:write:case")
  @Transactional
  fun createDeviceTelemetry(
    @RequestBody req: DeviceTelemetryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeviceTelemetryDto> = ApiResponse.ok(service.createDeviceTelemetry(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/devices/{id}/status")
  @RequiresPermission("icuops:write:case")
  @Transactional
  fun updateDeviceStatus(
    @PathVariable id: UUID,
    @RequestBody req: DeviceStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DeviceTelemetryDto> = ApiResponse.ok(service.updateDeviceStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("icuops:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
