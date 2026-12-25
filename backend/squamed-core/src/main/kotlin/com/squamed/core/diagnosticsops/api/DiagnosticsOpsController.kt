package com.squamed.core.diagnosticsops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.diagnosticsops.service.DiagnosticsOpsService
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
@RequestMapping("/api/v1/diagnostics-ops")
class DiagnosticsOpsController(
  private val service: DiagnosticsOpsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/eqas")
  @RequiresPermission("diagnosticsops:read:case")
  @Transactional(readOnly = true)
  fun listEqas(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "labSection", required = false) labSection: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EqasView>> = ApiResponse.ok(service.listEqas(status, labSection, principal.hospitalId))

  @PostMapping("/eqas")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("diagnosticsops:write:case")
  @Transactional
  fun createEqas(
    @RequestBody dto: EqasCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EqasView> = ApiResponse.ok(service.createEqas(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/eqas/{id}/status")
  @RequiresPermission("diagnosticsops:manage:quality")
  @Transactional
  fun updateEqasStatus(
    @PathVariable id: UUID,
    @RequestBody dto: EqasStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EqasView> = ApiResponse.ok(service.updateEqasStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/home-collections")
  @RequiresPermission("diagnosticsops:read:case")
  @Transactional(readOnly = true)
  fun listHomeCollections(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "from", required = false) from: Instant?,
    @RequestParam(name = "to", required = false) to: Instant?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HomeCollectionView>> = ApiResponse.ok(service.listHomeCollections(status, patientId, from, to, principal.hospitalId))

  @PostMapping("/home-collections")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("diagnosticsops:write:case")
  @Transactional
  fun createHomeCollection(
    @RequestBody dto: HomeCollectionCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HomeCollectionView> =
    ApiResponse.ok(service.createHomeCollection(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/home-collections/{id}/status")
  @RequiresPermission("diagnosticsops:write:case")
  @Transactional
  fun updateHomeCollectionStatus(
    @PathVariable id: UUID,
    @RequestBody dto: HomeCollectionStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HomeCollectionView> = ApiResponse.ok(service.updateHomeCollectionStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/outsourced")
  @RequiresPermission("diagnosticsops:read:case")
  @Transactional(readOnly = true)
  fun listOutsourced(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OutsourcedLabView>> = ApiResponse.ok(service.listOutsourced(status, patientId, principal.hospitalId))

  @PostMapping("/outsourced")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("diagnosticsops:write:case")
  @Transactional
  fun createOutsourced(
    @RequestBody dto: OutsourcedLabCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OutsourcedLabView> =
    ApiResponse.ok(service.createOutsourced(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/outsourced/{id}/status")
  @RequiresPermission("diagnosticsops:write:case")
  @Transactional
  fun updateOutsourcedStatus(
    @PathVariable id: UUID,
    @RequestBody dto: OutsourcedLabStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OutsourcedLabView> = ApiResponse.ok(service.updateOutsourcedStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/amc")
  @RequiresPermission("diagnosticsops:read:case")
  @Transactional(readOnly = true)
  fun listAmc(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AnalyzerAmcView>> = ApiResponse.ok(service.listAmc(status, principal.hospitalId))

  @PostMapping("/amc")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("diagnosticsops:write:case")
  @Transactional
  fun createAmc(
    @RequestBody dto: AnalyzerAmcCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AnalyzerAmcView> = ApiResponse.ok(service.createAmc(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/amc/{id}/status")
  @RequiresPermission("diagnosticsops:write:case")
  @Transactional
  fun updateAmcStatus(
    @PathVariable id: UUID,
    @RequestBody dto: AnalyzerAmcStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AnalyzerAmcView> = ApiResponse.ok(service.updateAmcStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/traceability")
  @RequiresPermission("diagnosticsops:read:case")
  @Transactional(readOnly = true)
  fun listTraceability(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "barcode", required = false) barcode: String?,
    @RequestParam(name = "orderId", required = false) orderId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SampleTraceabilityView>> = ApiResponse.ok(service.listTraceability(status, barcode, orderId, principal.hospitalId))

  @PostMapping("/traceability")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("diagnosticsops:write:case")
  @Transactional
  fun createTraceability(
    @RequestBody dto: SampleTraceabilityCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SampleTraceabilityView> =
    ApiResponse.ok(service.createTraceability(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/traceability/{id}/status")
  @RequiresPermission("diagnosticsops:write:case")
  @Transactional
  fun updateTraceabilityStatus(
    @PathVariable id: UUID,
    @RequestBody dto: SampleTraceabilityStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SampleTraceabilityView> = ApiResponse.ok(service.updateTraceabilityStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/critical-closures")
  @RequiresPermission("diagnosticsops:read:case")
  @Transactional(readOnly = true)
  fun listCriticalClosures(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CriticalClosureView>> = ApiResponse.ok(service.listCriticalClosures(status, patientId, principal.hospitalId))

  @PostMapping("/critical-closures")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("diagnosticsops:write:case")
  @Transactional
  fun createCriticalClosure(
    @RequestBody dto: CriticalClosureCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CriticalClosureView> =
    ApiResponse.ok(service.createCriticalClosure(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/critical-closures/{id}/status")
  @RequiresPermission("diagnosticsops:write:case")
  @Transactional
  fun updateCriticalClosureStatus(
    @PathVariable id: UUID,
    @RequestBody dto: CriticalClosureStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CriticalClosureView> = ApiResponse.ok(service.updateCriticalClosureStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/summary")
  @RequiresPermission("diagnosticsops:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DiagnosticsOpsSummaryView> = ApiResponse.ok(service.summary(principal.hospitalId))
}
