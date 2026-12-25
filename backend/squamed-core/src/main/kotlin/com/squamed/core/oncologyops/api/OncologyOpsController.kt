package com.squamed.core.oncologyops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.oncologyops.service.OncologyOpsService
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
@RequestMapping("/api/v1/oncology-ops")
class OncologyOpsController(
  private val service: OncologyOpsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/protocols")
  @RequiresPermission("oncologyops:read:case")
  @Transactional(readOnly = true)
  fun listProtocols(
    @RequestParam(name = "activeOnly", required = false, defaultValue = "false") activeOnly: Boolean,
  ): ApiResponse<List<ProtocolView>> = ApiResponse.ok(service.listProtocols(activeOnly))

  @GetMapping("/protocols/{code}")
  @RequiresPermission("oncologyops:read:case")
  @Transactional(readOnly = true)
  fun getProtocol(
    @PathVariable code: String,
  ): ApiResponse<ProtocolView> = ApiResponse.ok(service.getProtocol(code))

  @GetMapping("/cycles")
  @RequiresPermission("oncologyops:read:case")
  @Transactional(readOnly = true)
  fun listCycles(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "protocolCode", required = false) protocolCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ChemoCycleView>> = ApiResponse.ok(service.listCycles(patientId, status, protocolCode, principal.hospitalId))

  @PostMapping("/cycles")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncologyops:write:case")
  @Transactional
  fun createCycle(
    @RequestBody dto: ChemoCycleCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChemoCycleView> = ApiResponse.ok(service.createCycle(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/cycles/{id}/status")
  @RequiresPermission("oncologyops:write:case")
  @Transactional
  fun updateCycleStatus(
    @PathVariable id: UUID,
    @RequestBody dto: ChemoCycleStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChemoCycleView> = ApiResponse.ok(service.updateCycleStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/extravasations")
  @RequiresPermission("oncologyops:read:case")
  @Transactional(readOnly = true)
  fun listExtravasations(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ExtravasationView>> = ApiResponse.ok(service.listExtravasations(status, patientId, principal.hospitalId))

  @PostMapping("/extravasations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncologyops:write:case")
  @Transactional
  fun createExtravasation(
    @RequestBody dto: ExtravasationCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ExtravasationView> =
    ApiResponse.ok(service.createExtravasation(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/extravasations/{id}/close")
  @RequiresPermission("oncologyops:write:case")
  @Transactional
  fun closeExtravasation(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ExtravasationView> = ApiResponse.ok(service.closeExtravasation(id, principal.userId, principal.hospitalId))

  @GetMapping("/tumor-boards")
  @RequiresPermission("oncologyops:read:case")
  @Transactional(readOnly = true)
  fun listTumorBoards(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TumorBoardView>> = ApiResponse.ok(service.listTumorBoards(status, patientId, principal.hospitalId))

  @PostMapping("/tumor-boards")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncologyops:write:case")
  @Transactional
  fun createTumorBoard(
    @RequestBody dto: TumorBoardCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TumorBoardView> =
    ApiResponse.ok(service.createTumorBoard(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/tumor-boards/{id}/status")
  @RequiresPermission("oncologyops:write:case")
  @Transactional
  fun updateTumorBoardStatus(
    @PathVariable id: UUID,
    @RequestBody dto: TumorBoardStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TumorBoardView> = ApiResponse.ok(service.updateTumorBoardStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/registry")
  @RequiresPermission("oncologyops:read:case")
  @Transactional(readOnly = true)
  fun listRegistry(
    @RequestParam(name = "registryType", required = false) registryType: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "notified", required = false) notified: Boolean?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CancerRegistryView>> = ApiResponse.ok(service.listRegistry(registryType, patientId, notified, principal.hospitalId))

  @PostMapping("/registry")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncologyops:manage:registry")
  @Transactional
  fun createRegistry(
    @RequestBody dto: CancerRegistryCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CancerRegistryView> =
    ApiResponse.ok(service.createRegistry(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PostMapping("/registry/{id}/notify")
  @RequiresPermission("oncologyops:manage:registry")
  @Transactional
  fun notifyRegistry(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CancerRegistryView> = ApiResponse.ok(service.notifyRegistry(id, principal.userId, principal.hospitalId))

  @GetMapping("/palliative")
  @RequiresPermission("oncologyops:read:case")
  @Transactional(readOnly = true)
  fun listPalliative(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PalliativeVisitView>> = ApiResponse.ok(service.listPalliativeVisits(patientId, principal.hospitalId))

  @PostMapping("/palliative")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncologyops:write:case")
  @Transactional
  fun createPalliative(
    @RequestBody dto: PalliativeVisitCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PalliativeVisitView> =
    ApiResponse.ok(service.createPalliativeVisit(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/summary")
  @RequiresPermission("oncologyops:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OncologyOpsSummaryView> = ApiResponse.ok(service.summary(principal.hospitalId))
}
