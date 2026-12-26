package com.squamed.core.supplyplus.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.supplyplus.service.SupplyPlusService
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
@RequestMapping("/api/v1/supply-plus")
class SupplyPlusController(
  private val service: SupplyPlusService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID = tenantResolver.pinOrDefault(principal, null)

  @GetMapping("/vendors")
  @RequiresPermission("supplyplus:read:case")
  @Transactional(readOnly = true)
  fun vendors(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<VendorQualificationDto>> = ApiResponse.ok(service.vendors(hospitalId(principal), status))

  @PostMapping("/vendors")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("supplyplus:manage:vendor")
  @Transactional
  fun createVendor(
    @RequestBody req: VendorQualificationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorQualificationDto> = ApiResponse.ok(service.createVendor(hospitalId(principal), req))

  @PatchMapping("/vendors/{id}/status")
  @RequiresPermission("supplyplus:manage:vendor")
  @Transactional
  fun updateVendorStatus(
    @PathVariable id: UUID,
    @RequestBody req: VendorStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<VendorQualificationDto> = ApiResponse.ok(service.updateVendorStatus(id, hospitalId(principal), req, principal.userId))

  @GetMapping("/tenders")
  @RequiresPermission("supplyplus:read:case")
  @Transactional(readOnly = true)
  fun tenders(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TenderRecordDto>> = ApiResponse.ok(service.tenders(hospitalId(principal), status))

  @PostMapping("/tenders")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("supplyplus:write:case")
  @Transactional
  fun createTender(
    @RequestBody req: TenderRecordRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TenderRecordDto> = ApiResponse.ok(service.createTender(hospitalId(principal), req))

  @PatchMapping("/tenders/{id}/status")
  @RequiresPermission("supplyplus:write:case")
  @Transactional
  fun updateTenderStatus(
    @PathVariable id: UUID,
    @RequestBody req: TenderStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TenderRecordDto> = ApiResponse.ok(service.updateTenderStatus(id, hospitalId(principal), req))

  @GetMapping("/rate-contracts")
  @RequiresPermission("supplyplus:read:case")
  @Transactional(readOnly = true)
  fun rateContracts(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RateContractDto>> = ApiResponse.ok(service.rateContracts(hospitalId(principal), status))

  @PostMapping("/rate-contracts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("supplyplus:write:case")
  @Transactional
  fun createRateContract(
    @RequestBody req: RateContractRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RateContractDto> = ApiResponse.ok(service.createRateContract(hospitalId(principal), req))

  @PatchMapping("/rate-contracts/{id}/status")
  @RequiresPermission("supplyplus:write:case")
  @Transactional
  fun updateRateContractStatus(
    @PathVariable id: UUID,
    @RequestBody req: RateContractStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RateContractDto> = ApiResponse.ok(service.updateRateContractStatus(id, hospitalId(principal), req))

  @GetMapping("/grns")
  @RequiresPermission("supplyplus:read:case")
  @Transactional(readOnly = true)
  fun grns(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<GrnRecordDto>> = ApiResponse.ok(service.grns(hospitalId(principal), status))

  @PostMapping("/grns")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("supplyplus:write:case")
  @Transactional
  fun createGrn(
    @RequestBody req: GrnRecordRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<GrnRecordDto> = ApiResponse.ok(service.createGrn(hospitalId(principal), req))

  @PatchMapping("/grns/{id}/status")
  @RequiresPermission("supplyplus:write:case")
  @Transactional
  fun updateGrnStatus(
    @PathVariable id: UUID,
    @RequestBody req: GrnStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<GrnRecordDto> = ApiResponse.ok(service.updateGrnStatus(id, hospitalId(principal), req))

  @GetMapping("/returns")
  @RequiresPermission("supplyplus:read:case")
  @Transactional(readOnly = true)
  fun returns(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PurchaseReturnDto>> = ApiResponse.ok(service.returns(hospitalId(principal), status))

  @PostMapping("/returns")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("supplyplus:write:case")
  @Transactional
  fun createReturn(
    @RequestBody req: PurchaseReturnRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PurchaseReturnDto> = ApiResponse.ok(service.createReturn(hospitalId(principal), req))

  @PatchMapping("/returns/{id}/status")
  @RequiresPermission("supplyplus:write:case")
  @Transactional
  fun updateReturnStatus(
    @PathVariable id: UUID,
    @RequestBody req: PurchaseReturnStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PurchaseReturnDto> = ApiResponse.ok(service.updateReturnStatus(id, hospitalId(principal), req))

  @GetMapping("/cold-chain")
  @RequiresPermission("supplyplus:read:case")
  @Transactional(readOnly = true)
  fun coldChain(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ColdChainLogDto>> = ApiResponse.ok(service.coldChain(hospitalId(principal), status))

  @PostMapping("/cold-chain")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("supplyplus:write:case")
  @Transactional
  fun createColdChainLog(
    @RequestBody req: ColdChainLogRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ColdChainLogDto> = ApiResponse.ok(service.createColdChainLog(hospitalId(principal), req))

  @PatchMapping("/cold-chain/{id}/status")
  @RequiresPermission("supplyplus:write:case")
  @Transactional
  fun updateColdChainStatus(
    @PathVariable id: UUID,
    @RequestBody req: ColdChainStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ColdChainLogDto> = ApiResponse.ok(service.updateColdChainStatus(id, hospitalId(principal), req))

  @GetMapping("/consignments")
  @RequiresPermission("supplyplus:read:case")
  @Transactional(readOnly = true)
  fun consignments(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ImplantConsignmentDto>> = ApiResponse.ok(service.consignments(hospitalId(principal), status))

  @PostMapping("/consignments")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("supplyplus:write:case")
  @Transactional
  fun createConsignment(
    @RequestBody req: ImplantConsignmentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImplantConsignmentDto> = ApiResponse.ok(service.createConsignment(hospitalId(principal), req))

  @PatchMapping("/consignments/{id}/status")
  @RequiresPermission("supplyplus:write:case")
  @Transactional
  fun updateConsignmentStatus(
    @PathVariable id: UUID,
    @RequestBody req: ConsignmentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImplantConsignmentDto> = ApiResponse.ok(service.updateConsignmentStatus(id, hospitalId(principal), req))

  @GetMapping("/itc-reconciliation")
  @RequiresPermission("supplyplus:read:case")
  @Transactional(readOnly = true)
  fun itcReconciliation(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ItcReconciliationDto>> = ApiResponse.ok(service.itcReconciliation(hospitalId(principal), status))

  @PostMapping("/itc-reconciliation")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("supplyplus:write:case")
  @Transactional
  fun createItcReconciliation(
    @RequestBody req: ItcReconciliationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ItcReconciliationDto> = ApiResponse.ok(service.createItcReconciliation(hospitalId(principal), req))

  @PatchMapping("/itc-reconciliation/{id}/status")
  @RequiresPermission("supplyplus:write:case")
  @Transactional
  fun updateItcStatus(
    @PathVariable id: UUID,
    @RequestBody req: ItcStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ItcReconciliationDto> = ApiResponse.ok(service.updateItcStatus(id, hospitalId(principal), req))

  @GetMapping("/summary")
  @RequiresPermission("supplyplus:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(hospitalId(principal)))
}
