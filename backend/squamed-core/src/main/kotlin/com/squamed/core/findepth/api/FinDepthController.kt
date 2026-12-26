package com.squamed.core.findepth.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.findepth.service.FinDepthService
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
@RequestMapping("/api/v1/finance-depth")
class FinDepthController(
  private val service: FinDepthService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/gl-accounts")
  @RequiresPermission("findepth:read:finance")
  @Transactional(readOnly = true)
  fun glAccounts(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FinDepthGlAccountDto>> = ApiResponse.ok(service.glAccounts(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/gl-accounts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("findepth:write:finance")
  @Transactional
  fun createGlAccount(
    @RequestBody req: FinDepthGlAccountRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinDepthGlAccountDto> = ApiResponse.ok(service.createGlAccount(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/gl-accounts/{id}/status")
  @RequiresPermission("findepth:write:finance")
  @Transactional
  fun updateGlAccountStatus(
    @PathVariable id: UUID,
    @RequestBody req: FinDepthGlAccountStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinDepthGlAccountDto> = ApiResponse.ok(service.updateGlAccountStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/journals")
  @RequiresPermission("findepth:read:finance")
  @Transactional(readOnly = true)
  fun journals(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FinDepthGlJournalDto>> = ApiResponse.ok(service.journals(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/journals")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("findepth:write:finance")
  @Transactional
  fun createJournal(
    @RequestBody req: FinDepthGlJournalRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinDepthGlJournalDto> = ApiResponse.ok(service.createJournal(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/journals/{id}/status")
  @RequiresPermission("findepth:write:finance")
  @Transactional
  fun updateJournalStatus(
    @PathVariable id: UUID,
    @RequestBody req: FinDepthGlJournalStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinDepthGlJournalDto> = ApiResponse.ok(service.updateJournalStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/ap-invoices")
  @RequiresPermission("findepth:read:finance")
  @Transactional(readOnly = true)
  fun apInvoices(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FinDepthApInvoiceDto>> = ApiResponse.ok(service.apInvoices(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/ap-invoices")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("findepth:write:finance")
  @Transactional
  fun createApInvoice(
    @RequestBody req: FinDepthApInvoiceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinDepthApInvoiceDto> = ApiResponse.ok(service.createApInvoice(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/ap-invoices/{id}/status")
  @RequiresPermission("findepth:write:finance")
  @Transactional
  fun updateApInvoiceStatus(
    @PathVariable id: UUID,
    @RequestBody req: FinDepthApInvoiceStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinDepthApInvoiceDto> = ApiResponse.ok(service.updateApInvoiceStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/ar-invoices")
  @RequiresPermission("findepth:read:finance")
  @Transactional(readOnly = true)
  fun arInvoices(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FinDepthArInvoiceDto>> = ApiResponse.ok(service.arInvoices(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/ar-invoices")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("findepth:write:finance")
  @Transactional
  fun createArInvoice(
    @RequestBody req: FinDepthArInvoiceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinDepthArInvoiceDto> = ApiResponse.ok(service.createArInvoice(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/ar-invoices/{id}/status")
  @RequiresPermission("findepth:write:finance")
  @Transactional
  fun updateArInvoiceStatus(
    @PathVariable id: UUID,
    @RequestBody req: FinDepthArInvoiceStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinDepthArInvoiceDto> = ApiResponse.ok(service.updateArInvoiceStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/budgets")
  @RequiresPermission("findepth:read:finance")
  @Transactional(readOnly = true)
  fun budgets(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "period", required = false) period: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FinDepthBudgetLineDto>> = ApiResponse.ok(service.budgets(tenantResolver.pinOrDefault(principal, null), status, period))

  @PostMapping("/budgets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("findepth:write:finance")
  @Transactional
  fun createBudget(
    @RequestBody req: FinDepthBudgetLineRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinDepthBudgetLineDto> = ApiResponse.ok(service.createBudget(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/budgets/{id}/status")
  @RequiresPermission("findepth:write:finance")
  @Transactional
  fun updateBudgetStatus(
    @PathVariable id: UUID,
    @RequestBody req: FinDepthBudgetLineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinDepthBudgetLineDto> = ApiResponse.ok(service.updateBudgetStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/fixed-assets")
  @RequiresPermission("findepth:read:finance")
  @Transactional(readOnly = true)
  fun fixedAssets(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FinDepthFixedAssetDto>> = ApiResponse.ok(service.fixedAssets(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/fixed-assets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("findepth:write:finance")
  @Transactional
  fun createFixedAsset(
    @RequestBody req: FinDepthFixedAssetRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinDepthFixedAssetDto> = ApiResponse.ok(service.createFixedAsset(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/fixed-assets/{id}/status")
  @RequiresPermission("findepth:write:finance")
  @Transactional
  fun updateFixedAssetStatus(
    @PathVariable id: UUID,
    @RequestBody req: FinDepthFixedAssetStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinDepthFixedAssetDto> = ApiResponse.ok(service.updateFixedAssetStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/bank-recon")
  @RequiresPermission("findepth:read:finance")
  @Transactional(readOnly = true)
  fun bankRecons(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "period", required = false) period: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FinDepthBankReconDto>> = ApiResponse.ok(service.bankRecons(tenantResolver.pinOrDefault(principal, null), status, period))

  @PostMapping("/bank-recon")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("findepth:write:finance")
  @Transactional
  fun createBankRecon(
    @RequestBody req: FinDepthBankReconRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinDepthBankReconDto> = ApiResponse.ok(service.createBankRecon(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/bank-recon/{id}/status")
  @RequiresPermission("findepth:write:finance")
  @Transactional
  fun updateBankReconStatus(
    @PathVariable id: UUID,
    @RequestBody req: FinDepthBankReconStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinDepthBankReconDto> = ApiResponse.ok(service.updateBankReconStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/period-close")
  @RequiresPermission("findepth:read:finance")
  @Transactional(readOnly = true)
  fun periodCloses(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "period", required = false) period: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FinDepthPeriodCloseDto>> = ApiResponse.ok(service.periodCloses(tenantResolver.pinOrDefault(principal, null), status, period))

  @PostMapping("/period-close")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("findepth:write:finance")
  @Transactional
  fun createPeriodClose(
    @RequestBody req: FinDepthPeriodCloseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinDepthPeriodCloseDto> = ApiResponse.ok(service.createPeriodClose(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/period-close/{id}/status")
  @RequiresPermission("findepth:close:period")
  @Transactional
  fun updatePeriodCloseStatus(
    @PathVariable id: UUID,
    @RequestBody req: FinDepthPeriodCloseStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinDepthPeriodCloseDto> = ApiResponse.ok(service.updatePeriodCloseStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/mis-reports")
  @RequiresPermission("findepth:read:finance")
  @Transactional(readOnly = true)
  fun misReports(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "period", required = false) period: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FinDepthMisReportDto>> = ApiResponse.ok(service.misReports(tenantResolver.pinOrDefault(principal, null), status, period))

  @PostMapping("/mis-reports")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("findepth:write:finance")
  @Transactional
  fun createMisReport(
    @RequestBody req: FinDepthMisReportRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinDepthMisReportDto> = ApiResponse.ok(service.createMisReport(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/mis-reports/{id}/status")
  @RequiresPermission("findepth:write:finance")
  @Transactional
  fun updateMisReportStatus(
    @PathVariable id: UUID,
    @RequestBody req: FinDepthMisReportStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FinDepthMisReportDto> = ApiResponse.ok(service.updateMisReportStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("findepth:read:finance")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
