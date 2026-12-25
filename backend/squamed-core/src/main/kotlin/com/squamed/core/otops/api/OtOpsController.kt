package com.squamed.core.otops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.otops.service.OtOpsService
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
@RequestMapping("/api/v1/ot-ops")
class OtOpsController(
  private val service: OtOpsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/checklists")
  @RequiresPermission("otops:read:case")
  @Transactional(readOnly = true)
  fun listChecklists(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PreopChecklistView>> = ApiResponse.ok(service.listChecklists(patientId, status, principal.hospitalId))

  @PostMapping("/checklists")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("otops:write:case")
  @Transactional
  fun createChecklist(
    @RequestBody dto: PreopChecklistCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PreopChecklistView> =
    ApiResponse.ok(service.createChecklist(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/checklists/{id}/complete")
  @RequiresPermission("otops:write:case")
  @Transactional
  fun completeChecklist(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: PreopChecklistCompleteDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PreopChecklistView> = ApiResponse.ok(service.completeChecklist(id, dto ?: PreopChecklistCompleteDto(), principal.userId, principal.hospitalId))

  @GetMapping("/anesthesia")
  @RequiresPermission("otops:read:case")
  @Transactional(readOnly = true)
  fun listAnesthesia(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "surgeryId", required = false) surgeryId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AnesthesiaView>> = ApiResponse.ok(service.listAnesthesia(patientId, surgeryId, principal.hospitalId))

  @PostMapping("/anesthesia")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("otops:write:case")
  @Transactional
  fun createAnesthesia(
    @RequestBody dto: AnesthesiaCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AnesthesiaView> =
    ApiResponse.ok(service.createAnesthesia(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/anesthesia/{id}/status")
  @RequiresPermission("otops:write:case")
  @Transactional
  fun updateAnesthesiaStatus(
    @PathVariable id: UUID,
    @RequestBody dto: AnesthesiaStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AnesthesiaView> = ApiResponse.ok(service.updateAnesthesiaStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/implants")
  @RequiresPermission("otops:read:case")
  @Transactional(readOnly = true)
  fun listImplants(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "surgeryId", required = false) surgeryId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ImplantView>> = ApiResponse.ok(service.listImplants(patientId, surgeryId, principal.hospitalId))

  @PostMapping("/implants")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("otops:write:case")
  @Transactional
  fun createImplant(
    @RequestBody dto: ImplantCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImplantView> = ApiResponse.ok(service.createImplant(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PostMapping("/implants/{id}/bill")
  @RequiresPermission("otops:write:case")
  @Transactional
  fun billImplant(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImplantView> = ApiResponse.ok(service.billImplant(id, principal.userId, principal.hospitalId))

  @GetMapping("/recovery")
  @RequiresPermission("otops:read:case")
  @Transactional(readOnly = true)
  fun listRecovery(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RecoveryView>> = ApiResponse.ok(service.listRecovery(status, principal.hospitalId))

  @PostMapping("/recovery")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("otops:write:case")
  @Transactional
  fun createRecovery(
    @RequestBody dto: RecoveryCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RecoveryView> = ApiResponse.ok(service.createRecovery(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/recovery/{id}/status")
  @RequiresPermission("otops:write:case")
  @Transactional
  fun updateRecoveryStatus(
    @PathVariable id: UUID,
    @RequestBody dto: RecoveryStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RecoveryView> = ApiResponse.ok(service.updateRecoveryStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/cssd")
  @RequiresPermission("otops:read:case")
  @Transactional(readOnly = true)
  fun listCssd(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CssdView>> = ApiResponse.ok(service.listCssd(status, principal.hospitalId))

  @PostMapping("/cssd")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("otops:manage:cssd")
  @Transactional
  fun createCssd(
    @RequestBody dto: CssdCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CssdView> = ApiResponse.ok(service.createCssd(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/cssd/{id}/status")
  @RequiresPermission("otops:manage:cssd")
  @Transactional
  fun updateCssdStatus(
    @PathVariable id: UUID,
    @RequestBody dto: CssdStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CssdView> = ApiResponse.ok(service.updateCssdStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/summary")
  @RequiresPermission("otops:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OtOpsSummaryView> = ApiResponse.ok(service.summary(principal.hospitalId))
}
