package com.squamed.core.inscounter.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.inscounter.service.InsCounterService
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
@RequestMapping("/api/v1/insurance-counter")
class InsCounterController(
  private val service: InsCounterService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/cases")
  @RequiresPermission("inscounter:read:case")
  @Transactional(readOnly = true)
  fun cases(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InsCounterCaseDto>> = ApiResponse.ok(service.cases(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/cases")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("inscounter:write:case")
  @Transactional
  fun createCase(
    @RequestBody req: InsCounterCaseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InsCounterCaseDto> = ApiResponse.ok(service.createCase(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/cases/{id}/status")
  @RequiresPermission("inscounter:write:case")
  @Transactional
  fun updateCaseStatus(
    @PathVariable id: UUID,
    @RequestBody req: InsCounterCaseStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InsCounterCaseDto> = ApiResponse.ok(service.updateCaseStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/checklists")
  @RequiresPermission("inscounter:read:case")
  @Transactional(readOnly = true)
  fun checklists(
    @RequestParam(name = "caseId", required = false) caseId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InsCounterChecklistDto>> = ApiResponse.ok(service.checklists(tenantResolver.pinOrDefault(principal, null), caseId, status))

  @PostMapping("/checklists")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("inscounter:write:case")
  @Transactional
  fun createChecklistItem(
    @RequestBody req: InsCounterChecklistRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InsCounterChecklistDto> = ApiResponse.ok(service.createChecklistItem(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/checklists/{id}/status")
  @RequiresPermission("inscounter:write:case")
  @Transactional
  fun updateChecklistStatus(
    @PathVariable id: UUID,
    @RequestBody req: InsCounterChecklistStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InsCounterChecklistDto> = ApiResponse.ok(service.updateChecklistStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/preauths")
  @RequiresPermission("inscounter:read:case")
  @Transactional(readOnly = true)
  fun preauths(
    @RequestParam(name = "caseId", required = false) caseId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InsCounterPreauthDto>> = ApiResponse.ok(service.preauths(tenantResolver.pinOrDefault(principal, null), caseId, status))

  @PostMapping("/preauths")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("inscounter:write:case")
  @Transactional
  fun createPreauth(
    @RequestBody req: InsCounterPreauthRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InsCounterPreauthDto> = ApiResponse.ok(service.createPreauth(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/preauths/{id}/status")
  @RequiresPermission("inscounter:manage:approval")
  @Transactional
  fun updatePreauthStatus(
    @PathVariable id: UUID,
    @RequestBody req: InsCounterPreauthStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InsCounterPreauthDto> = ApiResponse.ok(service.updatePreauthStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/claims")
  @RequiresPermission("inscounter:read:case")
  @Transactional(readOnly = true)
  fun claims(
    @RequestParam(name = "caseId", required = false) caseId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InsCounterClaimDto>> = ApiResponse.ok(service.claims(tenantResolver.pinOrDefault(principal, null), caseId, status))

  @PostMapping("/claims")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("inscounter:write:case")
  @Transactional
  fun createClaim(
    @RequestBody req: InsCounterClaimRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InsCounterClaimDto> = ApiResponse.ok(service.createClaim(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/claims/{id}/status")
  @RequiresPermission("inscounter:manage:approval")
  @Transactional
  fun updateClaimStatus(
    @PathVariable id: UUID,
    @RequestBody req: InsCounterClaimStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InsCounterClaimDto> = ApiResponse.ok(service.updateClaimStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/denials")
  @RequiresPermission("inscounter:read:case")
  @Transactional(readOnly = true)
  fun denials(
    @RequestParam(name = "claimId", required = false) claimId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InsCounterDenialDto>> = ApiResponse.ok(service.denials(tenantResolver.pinOrDefault(principal, null), claimId, status))

  @PostMapping("/denials")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("inscounter:write:case")
  @Transactional
  fun createDenial(
    @RequestBody req: InsCounterDenialRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InsCounterDenialDto> = ApiResponse.ok(service.createDenial(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/denials/{id}/status")
  @RequiresPermission("inscounter:manage:approval")
  @Transactional
  fun updateDenialStatus(
    @PathVariable id: UUID,
    @RequestBody req: InsCounterDenialStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InsCounterDenialDto> = ApiResponse.ok(service.updateDenialStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/settlements")
  @RequiresPermission("inscounter:read:case")
  @Transactional(readOnly = true)
  fun settlements(
    @RequestParam(name = "claimId", required = false) claimId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InsCounterSettlementDto>> = ApiResponse.ok(service.settlements(tenantResolver.pinOrDefault(principal, null), claimId, status))

  @PostMapping("/settlements")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("inscounter:write:case")
  @Transactional
  fun createSettlement(
    @RequestBody req: InsCounterSettlementRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InsCounterSettlementDto> = ApiResponse.ok(service.createSettlement(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/settlements/{id}/status")
  @RequiresPermission("inscounter:manage:approval")
  @Transactional
  fun updateSettlementStatus(
    @PathVariable id: UUID,
    @RequestBody req: InsCounterSettlementStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InsCounterSettlementDto> = ApiResponse.ok(service.updateSettlementStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("inscounter:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
