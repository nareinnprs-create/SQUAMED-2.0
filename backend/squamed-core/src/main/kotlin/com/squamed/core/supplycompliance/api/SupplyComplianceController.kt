package com.squamed.core.supplycompliance.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.supplycompliance.service.SupplyComplianceService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/supply-compliance")
class SupplyComplianceController(
  private val service: SupplyComplianceService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID = tenantResolver.pinOrDefault(principal, null)

  @GetMapping("/licences")
  @RequiresPermission("supply:read:compliance")
  @Transactional(readOnly = true)
  fun licences(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "vendorId", required = false) vendorId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VendorLicenceView>> = ApiResponse.ok(service.listLicences(hospitalId(principal), status, vendorId))

  @PostMapping("/licences")
  @RequiresPermission("supply:write:compliance")
  @Transactional
  fun createLicence(
    @RequestBody dto: VendorLicenceCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorLicenceView> = ApiResponse.ok(service.createLicence(hospitalId(principal), dto, principal.userId))

  @PatchMapping("/licences/{id}/verify")
  @RequiresPermission("supply:write:compliance")
  @Transactional
  fun verifyLicence(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorLicenceView> = ApiResponse.ok(service.verifyLicence(id, hospitalId(principal), principal.userId))

  @PatchMapping("/licences/{id}/status")
  @RequiresPermission("supply:write:compliance")
  @Transactional
  fun updateLicenceStatus(
    @PathVariable id: UUID,
    @RequestBody dto: VendorLicenceStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorLicenceView> = ApiResponse.ok(service.updateLicenceStatus(id, hospitalId(principal), dto, principal.userId))

  @GetMapping("/tenders")
  @RequiresPermission("supply:read:compliance")
  @Transactional(readOnly = true)
  fun tenders(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<GemTenderView>> = ApiResponse.ok(service.listTenders(hospitalId(principal), status))

  @PostMapping("/tenders")
  @RequiresPermission("supply:write:compliance")
  @Transactional
  fun createTender(
    @RequestBody dto: GemTenderCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<GemTenderView> = ApiResponse.ok(service.createTender(hospitalId(principal), dto, principal.userId))

  @PatchMapping("/tenders/{id}/status")
  @RequiresPermission("supply:write:compliance")
  @Transactional
  fun updateTenderStatus(
    @PathVariable id: UUID,
    @RequestBody dto: TenderStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<GemTenderView> = ApiResponse.ok(service.updateTenderStatus(id, hospitalId(principal), dto, principal.userId))

  @PostMapping("/tenders/{id}/bids")
  @RequiresPermission("supply:write:compliance")
  @Transactional
  fun addBid(
    @PathVariable id: UUID,
    @RequestBody dto: TenderBidCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TenderBidView> = ApiResponse.ok(service.addBid(id, hospitalId(principal), dto, principal.userId))

  @PostMapping("/tenders/{id}/award")
  @RequiresPermission("supply:approve:tender")
  @Transactional
  fun awardTender(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: AwardTenderDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<GemTenderView> = ApiResponse.ok(service.awardTender(id, hospitalId(principal), dto ?: AwardTenderDto(), principal.userId))

  @GetMapping("/cold-chain")
  @RequiresPermission("supply:read:compliance")
  @Transactional(readOnly = true)
  fun coldChain(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ColdChainExcursionView>> = ApiResponse.ok(service.listColdChain(hospitalId(principal), status))

  @PostMapping("/cold-chain")
  @RequiresPermission("supply:write:compliance")
  @Transactional
  fun createColdChain(
    @RequestBody dto: ColdChainCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ColdChainExcursionView> = ApiResponse.ok(service.createColdChain(hospitalId(principal), dto, principal.userId))

  @PatchMapping("/cold-chain/{id}/close")
  @RequiresPermission("supply:write:compliance")
  @Transactional
  fun closeColdChain(
    @PathVariable id: UUID,
    @RequestBody dto: ColdChainCloseDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ColdChainExcursionView> = ApiResponse.ok(service.closeColdChain(id, hospitalId(principal), dto, principal.userId))

  @GetMapping("/implants")
  @RequiresPermission("supply:read:compliance")
  @Transactional(readOnly = true)
  fun implants(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsignmentImplantView>> = ApiResponse.ok(service.listImplants(hospitalId(principal), status, patientId))

  @PostMapping("/implants")
  @RequiresPermission("supply:write:compliance")
  @Transactional
  fun createImplant(
    @RequestBody dto: ConsignmentImplantCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsignmentImplantView> = ApiResponse.ok(service.createImplant(hospitalId(principal), dto, principal.userId))

  @PostMapping("/implants/{id}/issue")
  @RequiresPermission("supply:write:compliance")
  @Transactional
  fun issueImplant(
    @PathVariable id: UUID,
    @RequestBody dto: ImplantIssueDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsignmentImplantView> = ApiResponse.ok(service.issueImplant(id, hospitalId(principal), dto, principal.userId))

  @PostMapping("/implants/{id}/bill")
  @RequiresPermission("supply:write:compliance")
  @Transactional
  fun billImplant(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsignmentImplantView> = ApiResponse.ok(service.billImplant(id, hospitalId(principal), principal.userId))

  @PostMapping("/implants/{id}/return")
  @RequiresPermission("supply:write:compliance")
  @Transactional
  fun returnImplant(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsignmentImplantView> = ApiResponse.ok(service.returnImplant(id, hospitalId(principal), principal.userId))

  @GetMapping("/summary")
  @RequiresPermission("supply:read:compliance")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ComplianceSummaryView> = ApiResponse.ok(service.summary(hospitalId(principal)))
}
