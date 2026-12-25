package com.squamed.core.criticalcare.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.criticalcare.service.CriticalCareService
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
import java.time.Instant
import java.util.UUID

@RestController
@RequestMapping("/api/v1/critical-care")
class CriticalCareController(
  private val service: CriticalCareService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/flowsheets")
  @RequiresPermission("criticalcare:read:flow")
  @Transactional(readOnly = true)
  fun listFlowSheets(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "from", required = false) from: Instant?,
    @RequestParam(name = "to", required = false) to: Instant?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FlowSheetView>> = ApiResponse.ok(service.listFlowSheets(patientId, from, to, principal.hospitalId))

  @PostMapping("/flowsheets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("criticalcare:write:flow")
  @Transactional
  fun createFlowSheet(
    @RequestBody dto: FlowSheetCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FlowSheetView> =
    ApiResponse.ok(service.createFlowSheet(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/ventilators")
  @RequiresPermission("criticalcare:read:flow")
  @Transactional(readOnly = true)
  fun listVentilators(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VentilatorView>> = ApiResponse.ok(service.listVentilators(patientId, principal.hospitalId))

  @PostMapping("/ventilators")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("criticalcare:write:flow")
  @Transactional
  fun createVentilator(
    @RequestBody dto: VentilatorCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VentilatorView> =
    ApiResponse.ok(service.createVentilator(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/infusions")
  @RequiresPermission("criticalcare:read:flow")
  @Transactional(readOnly = true)
  fun listInfusions(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InfusionView>> = ApiResponse.ok(service.listInfusions(patientId, status, principal.hospitalId))

  @PostMapping("/infusions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("criticalcare:write:flow")
  @Transactional
  fun createInfusion(
    @RequestBody dto: InfusionCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InfusionView> = ApiResponse.ok(service.createInfusion(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/infusions/{id}/status")
  @RequiresPermission("criticalcare:write:flow")
  @Transactional
  fun updateInfusionStatus(
    @PathVariable id: UUID,
    @RequestBody dto: InfusionStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InfusionView> = ApiResponse.ok(service.updateInfusionStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/news")
  @RequiresPermission("criticalcare:read:flow")
  @Transactional(readOnly = true)
  fun listNews(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "riskLevel", required = false) riskLevel: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NewsView>> = ApiResponse.ok(service.listNews(patientId, riskLevel, principal.hospitalId))

  @PostMapping("/news")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("criticalcare:write:flow")
  @Transactional
  fun createNews(
    @RequestBody dto: NewsCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NewsView> = ApiResponse.ok(service.createNews(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/news/{id}/acknowledge")
  @RequiresPermission("criticalcare:write:flow")
  @Transactional
  fun acknowledgeNews(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NewsView> = ApiResponse.ok(service.acknowledgeNews(id, principal.userId, principal.hospitalId))

  @GetMapping("/code-blue")
  @RequiresPermission("criticalcare:read:flow")
  @Transactional(readOnly = true)
  fun listCodeBlue(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CodeBlueView>> = ApiResponse.ok(service.listCodeBlue(status, principal.hospitalId))

  @PostMapping("/code-blue")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("criticalcare:write:flow")
  @Transactional
  fun createCodeBlue(
    @RequestBody dto: CodeBlueCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CodeBlueView> = ApiResponse.ok(service.createCodeBlue(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/code-blue/{id}")
  @RequiresPermission("criticalcare:write:flow")
  @Transactional
  fun updateCodeBlue(
    @PathVariable id: UUID,
    @RequestBody dto: CodeBlueUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CodeBlueView> = ApiResponse.ok(service.updateCodeBlue(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/summary")
  @RequiresPermission("criticalcare:read:flow")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CriticalCareSummaryView> = ApiResponse.ok(service.summary(principal.hospitalId))
}
