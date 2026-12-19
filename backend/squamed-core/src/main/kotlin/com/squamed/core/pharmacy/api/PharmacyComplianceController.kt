package com.squamed.core.pharmacy.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.pharmacy.service.PharmacyComplianceService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/pharmacy")
class PharmacyComplianceController(
  private val service: PharmacyComplianceService,
  private val tenantResolver: TenantResolver,
) {
  // ---- drug licence / premises compliance ----
  @GetMapping("/regulatory/licences")
  @RequiresPermission("pharmacy:read:stock")
  @Transactional(readOnly = true)
  fun licences(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DrugLicenceView>> = ApiResponse.ok(service.licences(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/regulatory/licences/compliance")
  @RequiresPermission("pharmacy:read:stock")
  @Transactional(readOnly = true)
  fun licenceCompliance(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LicenceComplianceView> = ApiResponse.ok(service.licenceCompliance(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/regulatory/licences")
  @RequiresPermission("pharmacy:manage:regulatory")
  @Transactional
  fun createLicence(
    @RequestBody dto: DrugLicenceDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DrugLicenceView> = ApiResponse.ok(service.createLicence(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/regulatory/licences/{id}/status")
  @RequiresPermission("pharmacy:manage:regulatory")
  @Transactional
  fun setLicenceStatus(
    @PathVariable id: UUID,
    @RequestParam(name = "status") status: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DrugLicenceView> = ApiResponse.ok(service.setLicenceStatus(id, tenantResolver.pinOrDefault(principal, null), status, principal.userId))

  // ---- expiry returns / recalls ----
  @GetMapping("/regulatory/recalls")
  @RequiresPermission("pharmacy:read:stock")
  @Transactional(readOnly = true)
  fun recalls(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DrugRecallView>> = ApiResponse.ok(service.recalls(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/regulatory/recalls")
  @RequiresPermission("pharmacy:manage:regulatory")
  @Transactional
  fun createRecall(
    @RequestBody dto: DrugRecallCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DrugRecallView> = ApiResponse.ok(service.createRecall(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/regulatory/recalls/{id}/dispatch")
  @RequiresPermission("pharmacy:manage:regulatory")
  @Transactional
  fun dispatchRecall(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DrugRecallView> = ApiResponse.ok(service.dispatchRecall(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/regulatory/recalls/{id}/complete")
  @RequiresPermission("pharmacy:manage:regulatory")
  @Transactional
  fun completeRecall(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: DrugRecallCompleteDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DrugRecallView> =
    ApiResponse.ok(service.completeRecall(id, tenantResolver.pinOrDefault(principal, null), dto ?: DrugRecallCompleteDto(), principal.userId))

  // ---- distributor credit terms / consignment ----
  @GetMapping("/regulatory/credit-terms")
  @RequiresPermission("pharmacy:read:stock")
  @Transactional(readOnly = true)
  fun creditTerms(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DistributorCreditTermView>> = ApiResponse.ok(service.creditTerms(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/regulatory/credit-terms")
  @RequiresPermission("pharmacy:manage:regulatory")
  @Transactional
  fun upsertCreditTerm(
    @RequestBody dto: DistributorCreditTermDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DistributorCreditTermView> = ApiResponse.ok(service.upsertCreditTerm(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  // ---- Jan Aushadhi / generic substitution approvals ----
  @GetMapping("/substitution-approvals")
  @RequiresPermission("pharmacy:read:stock")
  @Transactional(readOnly = true)
  fun substitutionApprovals(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SubstitutionApprovalView>> =
    ApiResponse.ok(service.substitutionApprovals(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/substitution-approvals")
  @RequiresPermission("pharmacy:write:stock")
  @Transactional
  fun requestSubstitution(
    @RequestBody dto: SubstitutionApprovalRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SubstitutionApprovalView> = ApiResponse.ok(service.requestSubstitution(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/substitution-approvals/{id}/decision")
  @RequiresPermission("pharmacy:approve:substitution")
  @Transactional
  fun decideSubstitution(
    @PathVariable id: UUID,
    @RequestBody dto: SubstitutionDecisionDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SubstitutionApprovalView> = ApiResponse.ok(service.decideSubstitution(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  // ---- generic / Jan Aushadhi alternatives ----
  @GetMapping("/formulary/alternatives")
  @RequiresPermission("pharmacy:read:stock")
  @Transactional(readOnly = true)
  fun alternatives(
    @RequestParam(name = "drugId") drugId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<GenericAlternativeView>> = ApiResponse.ok(service.genericAlternatives(tenantResolver.pinOrDefault(principal, null), drugId))

  // ---- bin-level stock transfer / statement ----
  @PostMapping("/stock/transfer")
  @RequiresPermission("pharmacy:write:stock")
  @Transactional
  fun transferBin(
    @RequestBody dto: BinTransferRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BinTransferResultView> = ApiResponse.ok(service.transferBin(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/stock/statement")
  @RequiresPermission("pharmacy:read:stock")
  @Transactional(readOnly = true)
  fun stockStatement(
    @RequestParam(name = "ward", required = false) ward: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StockStatementView> = ApiResponse.ok(service.stockStatement(tenantResolver.pinOrDefault(principal, null), ward))
}
