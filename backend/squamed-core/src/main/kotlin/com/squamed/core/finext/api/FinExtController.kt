package com.squamed.core.finext.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.finext.service.FinExtService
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
@RequestMapping("/api/v1/finance-ext")
class FinExtController(
  private val service: FinExtService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/gl-lines")
  @RequiresPermission("finext:read:finance")
  @Transactional(readOnly = true)
  fun glLines(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "accountCode", required = false) accountCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FinExtGlLineDto>> = ApiResponse.ok(service.glLines(tenantResolver.pinOrDefault(principal, null), status, accountCode))

  @PostMapping("/gl-lines")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("finext:write:finance")
  @Transactional
  fun createGlLine(
    @RequestBody req: FinExtGlLineRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinExtGlLineDto> = ApiResponse.ok(service.createGlLine(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PatchMapping("/gl-lines/{id}/status")
  @RequiresPermission("finext:write:finance")
  @Transactional
  fun updateGlLineStatus(
    @PathVariable id: UUID,
    @RequestBody req: FinExtGlLineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinExtGlLineDto> = ApiResponse.ok(service.updateGlLineStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/cost-centers")
  @RequiresPermission("finext:read:finance")
  @Transactional(readOnly = true)
  fun costCenters(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FinExtCostCenterDto>> = ApiResponse.ok(service.costCenters(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/cost-centers")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("finext:write:finance")
  @Transactional
  fun createCostCenter(
    @RequestBody req: FinExtCostCenterRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinExtCostCenterDto> = ApiResponse.ok(service.createCostCenter(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/cost-centers/{id}/status")
  @RequiresPermission("finext:write:finance")
  @Transactional
  fun updateCostCenterStatus(
    @PathVariable id: UUID,
    @RequestBody req: FinExtCostCenterStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinExtCostCenterDto> = ApiResponse.ok(service.updateCostCenterStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/budget-variances")
  @RequiresPermission("finext:read:finance")
  @Transactional(readOnly = true)
  fun budgetVariances(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "period", required = false) period: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FinExtBudgetVarianceDto>> = ApiResponse.ok(service.budgetVariances(tenantResolver.pinOrDefault(principal, null), status, period))

  @PostMapping("/budget-variances")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("finext:write:finance")
  @Transactional
  fun createBudgetVariance(
    @RequestBody req: FinExtBudgetVarianceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinExtBudgetVarianceDto> = ApiResponse.ok(service.createBudgetVariance(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/budget-variances/{id}/status")
  @RequiresPermission("finext:write:finance")
  @Transactional
  fun updateBudgetVarianceStatus(
    @PathVariable id: UUID,
    @RequestBody req: FinExtBudgetVarianceStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinExtBudgetVarianceDto> =
    ApiResponse.ok(service.updateBudgetVarianceStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/depreciation")
  @RequiresPermission("finext:read:finance")
  @Transactional(readOnly = true)
  fun depreciation(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "period", required = false) period: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FinExtDepreciationDto>> = ApiResponse.ok(service.depreciation(tenantResolver.pinOrDefault(principal, null), status, period))

  @PostMapping("/depreciation")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("finext:write:finance")
  @Transactional
  fun createDepreciation(
    @RequestBody req: FinExtDepreciationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinExtDepreciationDto> = ApiResponse.ok(service.createDepreciation(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/depreciation/{id}/status")
  @RequiresPermission("finext:write:finance")
  @Transactional
  fun updateDepreciationStatus(
    @PathVariable id: UUID,
    @RequestBody req: FinExtDepreciationStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinExtDepreciationDto> =
    ApiResponse.ok(service.updateDepreciationStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/bank-lines")
  @RequiresPermission("finext:read:finance")
  @Transactional(readOnly = true)
  fun bankLines(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FinExtBankLineDto>> = ApiResponse.ok(service.bankLines(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/bank-lines")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("finext:write:finance")
  @Transactional
  fun createBankLine(
    @RequestBody req: FinExtBankLineRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinExtBankLineDto> = ApiResponse.ok(service.createBankLine(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/bank-lines/{id}/status")
  @RequiresPermission("finext:write:finance")
  @Transactional
  fun updateBankLineStatus(
    @PathVariable id: UUID,
    @RequestBody req: FinExtBankLineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinExtBankLineDto> = ApiResponse.ok(service.updateBankLineStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/tax-filings")
  @RequiresPermission("finext:read:finance")
  @Transactional(readOnly = true)
  fun taxFilings(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "filingType", required = false) filingType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FinExtTaxFilingDto>> = ApiResponse.ok(service.taxFilings(tenantResolver.pinOrDefault(principal, null), status, filingType))

  @PostMapping("/tax-filings")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("finext:manage:tax")
  @Transactional
  fun createTaxFiling(
    @RequestBody req: FinExtTaxFilingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinExtTaxFilingDto> = ApiResponse.ok(service.createTaxFiling(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/tax-filings/{id}/status")
  @RequiresPermission("finext:manage:tax")
  @Transactional
  fun updateTaxFilingStatus(
    @PathVariable id: UUID,
    @RequestBody req: FinExtTaxFilingStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinExtTaxFilingDto> = ApiResponse.ok(service.updateTaxFilingStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/tds-returns")
  @RequiresPermission("finext:read:finance")
  @Transactional(readOnly = true)
  fun tdsReturns(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FinExtTdsReturnDto>> = ApiResponse.ok(service.tdsReturns(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/tds-returns")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("finext:manage:tax")
  @Transactional
  fun createTdsReturn(
    @RequestBody req: FinExtTdsReturnRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinExtTdsReturnDto> = ApiResponse.ok(service.createTdsReturn(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/tds-returns/{id}/status")
  @RequiresPermission("finext:manage:tax")
  @Transactional
  fun updateTdsReturnStatus(
    @PathVariable id: UUID,
    @RequestBody req: FinExtTdsReturnStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinExtTdsReturnDto> = ApiResponse.ok(service.updateTdsReturnStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/mis-packs")
  @RequiresPermission("finext:read:finance")
  @Transactional(readOnly = true)
  fun misPacks(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "period", required = false) period: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FinExtMisPackDto>> = ApiResponse.ok(service.misPacks(tenantResolver.pinOrDefault(principal, null), status, period))

  @PostMapping("/mis-packs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("finext:write:finance")
  @Transactional
  fun createMisPack(
    @RequestBody req: FinExtMisPackRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinExtMisPackDto> = ApiResponse.ok(service.createMisPack(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/mis-packs/{id}/status")
  @RequiresPermission("finext:write:finance")
  @Transactional
  fun updateMisPackStatus(
    @PathVariable id: UUID,
    @RequestBody req: FinExtMisPackStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinExtMisPackDto> = ApiResponse.ok(service.updateMisPackStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/summary")
  @RequiresPermission("finext:read:finance")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
