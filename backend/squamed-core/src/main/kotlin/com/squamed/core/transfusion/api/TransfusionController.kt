package com.squamed.core.transfusion.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.transfusion.service.TransfusionService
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
@RequestMapping("/api/v1/transfusion")
class TransfusionController(
  private val transfusionService: TransfusionService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/donors")
  @RequiresPermission("transfusion:read:case")
  @Transactional(readOnly = true)
  fun listDonors(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "bloodGroup", required = false) bloodGroup: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DonorView>> = ApiResponse.ok(transfusionService.listDonors(status, bloodGroup, principal.hospitalId))

  @PostMapping("/donors")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("transfusion:write:case")
  @Transactional
  fun createDonor(
    @RequestBody dto: DonorCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DonorView> =
    ApiResponse.ok(transfusionService.createDonor(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/donors/{id}/status")
  @RequiresPermission("transfusion:write:case")
  @Transactional
  fun updateDonorStatus(
    @PathVariable id: UUID,
    @RequestBody dto: DonorStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DonorView> = ApiResponse.ok(transfusionService.updateDonorStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/donations")
  @RequiresPermission("transfusion:read:case")
  @Transactional(readOnly = true)
  fun listDonations(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "componentType", required = false) componentType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DonationView>> = ApiResponse.ok(transfusionService.listDonations(status, componentType, principal.hospitalId))

  @PostMapping("/donations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("transfusion:write:case")
  @Transactional
  fun createDonation(
    @RequestBody dto: DonationCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DonationView> =
    ApiResponse.ok(transfusionService.createDonation(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/donations/{id}/status")
  @RequiresPermission("transfusion:write:case")
  @Transactional
  fun updateDonationStatus(
    @PathVariable id: UUID,
    @RequestBody dto: DonationStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DonationView> = ApiResponse.ok(transfusionService.updateDonationStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/components")
  @RequiresPermission("transfusion:read:case")
  @Transactional(readOnly = true)
  fun listComponents(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "bloodGroup", required = false) bloodGroup: String?,
    @RequestParam(name = "componentType", required = false) componentType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ComponentUnitView>> = ApiResponse.ok(transfusionService.listComponents(status, bloodGroup, componentType, principal.hospitalId))

  @PostMapping("/components")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("transfusion:manage:inventory")
  @Transactional
  fun createComponent(
    @RequestBody dto: ComponentCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ComponentUnitView> =
    ApiResponse.ok(transfusionService.createComponent(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/components/{id}/status")
  @RequiresPermission("transfusion:manage:inventory")
  @Transactional
  fun updateComponentStatus(
    @PathVariable id: UUID,
    @RequestBody dto: ComponentStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ComponentUnitView> = ApiResponse.ok(transfusionService.updateComponentStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/crossmatch")
  @RequiresPermission("transfusion:read:case")
  @Transactional(readOnly = true)
  fun listCrossmatch(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CrossmatchView>> = ApiResponse.ok(transfusionService.listCrossmatch(status, patientId, principal.hospitalId))

  @PostMapping("/crossmatch")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("transfusion:write:case")
  @Transactional
  fun createCrossmatch(
    @RequestBody dto: CrossmatchCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CrossmatchView> =
    ApiResponse.ok(transfusionService.createCrossmatch(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/crossmatch/{id}/result")
  @RequiresPermission("transfusion:write:case")
  @Transactional
  fun updateCrossmatchResult(
    @PathVariable id: UUID,
    @RequestBody dto: CrossmatchResultDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CrossmatchView> = ApiResponse.ok(transfusionService.updateCrossmatchResult(id, dto, principal.userId, principal.hospitalId))

  @PostMapping("/crossmatch/{id}/issue")
  @RequiresPermission("transfusion:manage:inventory")
  @Transactional
  fun issueCrossmatch(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CrossmatchView> = ApiResponse.ok(transfusionService.issueCrossmatch(id, principal.userId, principal.hospitalId))

  @GetMapping("/reactions")
  @RequiresPermission("transfusion:read:case")
  @Transactional(readOnly = true)
  fun listReactions(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReactionView>> = ApiResponse.ok(transfusionService.listReactions(status, patientId, principal.hospitalId))

  @PostMapping("/reactions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("transfusion:write:case")
  @Transactional
  fun createReaction(
    @RequestBody dto: ReactionCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReactionView> =
    ApiResponse.ok(transfusionService.createReaction(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @PatchMapping("/reactions/{id}/status")
  @RequiresPermission("transfusion:write:case")
  @Transactional
  fun updateReactionStatus(
    @PathVariable id: UUID,
    @RequestBody dto: ReactionStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReactionView> = ApiResponse.ok(transfusionService.updateReactionStatus(id, dto, principal.userId, principal.hospitalId))

  @GetMapping("/summary")
  @RequiresPermission("transfusion:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TransfusionSummaryView> = ApiResponse.ok(transfusionService.summary(principal.hospitalId))
}
