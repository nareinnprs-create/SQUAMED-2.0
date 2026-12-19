package com.squamed.core.finance.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.finance.service.FinanceService
import com.squamed.core.finance.service.JournalLineInput
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

data class CostCentreRequest(
  val code: String,
  val name: String,
)

data class JournalLineDto(
  val accountCode: String,
  val debitInr: BigDecimal = BigDecimal.ZERO,
  val creditInr: BigDecimal = BigDecimal.ZERO,
  val costCentre: String? = null,
  val description: String? = null,
)

data class ManualJournalRequest(
  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) val entryDate: LocalDate,
  val description: String,
  val lines: List<JournalLineDto>,
)

data class PeriodRequest(
  val period: String,
)

data class FxForwardRequest(
  val counterparty: String,
  val baseCurrency: String,
  val quoteCurrency: String,
  val notional: BigDecimal,
  val contractedRate: BigDecimal,
  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) val maturity: LocalDate,
)

data class ApInvoiceRequest(
  val vendorName: String,
  val number: String,
  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) val invoiceDate: LocalDate,
  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) val dueDate: LocalDate? = null,
  val amountInr: BigDecimal,
  val costCentre: String? = null,
  val vendorGstin: String? = null,
  val taxableValueInr: BigDecimal = BigDecimal.ZERO,
  val taxInr: BigDecimal = BigDecimal.ZERO,
)

data class ApPaymentRequest(
  val amountInr: BigDecimal,
  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) val paidOn: LocalDate,
  val method: String,
)

data class BankAccountRequest(
  val code: String,
  val name: String,
  val openingBalance: BigDecimal = BigDecimal.ZERO,
)

data class StatementLineRequest(
  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) val statementDate: LocalDate,
  val amountInr: BigDecimal,
  val reference: String? = null,
)

data class BudgetRequest(
  val accountCode: String,
  val period: String,
  val amountInr: BigDecimal,
  val costCentre: String = "",
)

data class AssetRequest(
  val code: String,
  val name: String,
  val category: String = "equipment",
  val costInr: BigDecimal,
  val usefulLifeMonths: Int,
  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) val acquiredOn: LocalDate,
  val costCentre: String? = null,
)

@RestController
@RequestMapping("/api/v1/finance")
class FinanceController(
  private val financeService: FinanceService,
  private val financeReportingService: com.squamed.core.finance.service.FinanceReportingService,
  private val fxForwardService: com.squamed.core.finance.service.FxForwardService,
  private val tenantResolver: TenantResolver,
) {
  // 08.06: the international desk. Recording a forward is arithmetic; deciding to hedge is not.
  @PostMapping("/fx-forwards")
  @RequiresPermission("finance:write:finance")
  fun recordForward(
    @RequestBody req: FxForwardRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.finance.service.FxForwardView> =
    ApiResponse.ok(
      fxForwardService.record(
        tenantResolver.pinOrDefault(principal, null),
        req.counterparty,
        req.baseCurrency,
        req.quoteCurrency,
        req.notional,
        req.contractedRate,
        req.maturity,
        principal.userId,
      ),
    )

  @GetMapping("/fx-forwards")
  @RequiresPermission("finance:read:finance")
  fun forwards(
    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) asOf: LocalDate,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<com.squamed.core.finance.service.FxForwardView>> =
    ApiResponse.ok(fxForwardService.list(tenantResolver.pinOrDefault(principal, null), asOf))

  @PostMapping("/fx-forwards/{id}/settle")
  @RequiresPermission("finance:write:finance")
  fun settleForward(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.finance.service.FxForwardView> =
    ApiResponse.ok(fxForwardService.settle(tenantResolver.pinOrDefault(principal, null), id, principal.userId))

  @GetMapping("/fx-exposure")
  @RequiresPermission("finance:read:finance")
  fun fxExposure(
    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) asOf: LocalDate,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.finance.service.FxExposureView> =
    ApiResponse.ok(fxForwardService.exposure(tenantResolver.pinOrDefault(principal, null), asOf))

  @PostMapping("/accounts/seed")
  @RequiresPermission("finance:write:finance")
  fun seedAccounts(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.ensureChart(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/journals")
  @RequiresPermission("finance:read:finance")
  fun journals(
    @RequestParam(name = "period", required = false) period: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.journalEntries(tenantResolver.pinOrDefault(principal, null), period))

  @GetMapping("/accounts")
  @RequiresPermission("finance:read:finance")
  fun accounts(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.accounts(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/cost-centres")
  @RequiresPermission("finance:write:finance")
  fun createCostCentre(
    @RequestBody dto: CostCentreRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> =
    ApiResponse.ok(
      financeService.createCostCentre(
        tenantResolver.pinOrDefault(principal, null),
        dto.code,
        dto.name,
        principal.userId,
      ),
    )

  @GetMapping("/cost-centres")
  @RequiresPermission("finance:read:finance")
  fun costCentres(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.costCentres(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/journals")
  @RequiresPermission("finance:write:finance")
  fun postManualJournal(
    @RequestBody dto: ManualJournalRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> =
    ApiResponse.ok(
      financeService.postJournal(
        tenantResolver.pinOrDefault(principal, null),
        dto.entryDate,
        "MANUAL",
        UUID.randomUUID(),
        dto.description,
        dto.lines.map { JournalLineInput(it.accountCode, it.debitInr, it.creditInr, it.costCentre, it.description) },
        principal.userId,
      ),
    )

  @PostMapping("/gl/post-operations")
  @RequiresPermission("finance:write:finance")
  fun postOperations(
    @RequestBody dto: PeriodRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.postOperations(tenantResolver.pinOrDefault(principal, null), dto.period, principal.userId))

  @PostMapping("/ap/invoices")
  @RequiresPermission("finance:write:finance")
  fun createApInvoice(
    @RequestBody dto: ApInvoiceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> =
    ApiResponse.ok(
      financeService.createApInvoice(
        tenantResolver.pinOrDefault(principal, null),
        dto.vendorName,
        dto.number,
        dto.invoiceDate,
        dto.dueDate,
        dto.amountInr,
        dto.costCentre,
        principal.userId,
        dto.vendorGstin,
        dto.taxableValueInr,
        dto.taxInr,
      ),
    )

  @GetMapping("/ap/invoices")
  @RequiresPermission("finance:read:finance")
  fun apInvoices(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.apInvoices(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/ap/invoices/{id}/pay")
  @RequiresPermission("finance:write:finance")
  fun payApInvoice(
    @PathVariable id: UUID,
    @RequestBody dto: ApPaymentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> =
    ApiResponse.ok(
      financeService.payApInvoice(
        id,
        tenantResolver.pinOrDefault(principal, null),
        dto.amountInr,
        dto.paidOn,
        dto.method,
        principal.userId,
      ),
    )

  @PostMapping("/bank/accounts")
  @RequiresPermission("finance:write:finance")
  fun createBankAccount(
    @RequestBody dto: BankAccountRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> =
    ApiResponse.ok(
      financeService.createBankAccount(
        tenantResolver.pinOrDefault(principal, null),
        dto.code,
        dto.name,
        dto.openingBalance,
        principal.userId,
      ),
    )

  @GetMapping("/bank/accounts")
  @RequiresPermission("finance:read:finance")
  fun bankAccounts(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.bankAccounts(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/bank/accounts/{id}/statement-lines")
  @RequiresPermission("finance:write:finance")
  fun importStatementLine(
    @PathVariable id: UUID,
    @RequestBody dto: StatementLineRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> =
    ApiResponse.ok(
      financeService.importStatementLine(
        tenantResolver.pinOrDefault(principal, null),
        id,
        dto.statementDate,
        dto.amountInr,
        dto.reference,
        principal.userId,
      ),
    )

  @PostMapping("/bank/accounts/{id}/statement-lines/import")
  @RequiresPermission("finance:write:finance")
  fun importStatementLines(
    @PathVariable id: UUID,
    @RequestBody dto: BankStatementImportRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> =
    ApiResponse.ok(
      financeService.importStatementLines(
        tenantResolver.pinOrDefault(principal, null),
        id,
        dto.lines,
        dto.importBatch,
        principal.userId,
      ),
    )

  @GetMapping("/bank/statement-lines")
  @RequiresPermission("finance:read:finance")
  fun statementLines(
    @RequestParam(name = "bankAccountId", required = false) bankAccountId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.statementLines(tenantResolver.pinOrDefault(principal, null), bankAccountId))

  @PostMapping("/bank/auto-match")
  @RequiresPermission("finance:write:finance")
  fun autoMatchBank(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.autoMatchBank(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/budgets")
  @RequiresPermission("finance:write:finance")
  fun upsertBudget(
    @RequestBody dto: BudgetRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> =
    ApiResponse.ok(
      financeService.upsertBudget(
        tenantResolver.pinOrDefault(principal, null),
        dto.accountCode,
        dto.period,
        dto.amountInr,
        dto.costCentre,
        principal.userId,
      ),
    )

  @GetMapping("/budgets")
  @RequiresPermission("finance:read:finance")
  fun budgets(
    @RequestParam(name = "period", required = false) period: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.listBudgets(tenantResolver.pinOrDefault(principal, null), period))

  @GetMapping("/budgets/vs-actual")
  @RequiresPermission("finance:read:finance")
  fun budgetVsActual(
    @RequestParam(name = "period") period: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.budgetVsActual(tenantResolver.pinOrDefault(principal, null), period))

  @GetMapping("/reports/fiscal-year")
  @RequiresPermission("finance:read:finance")
  fun fiscalYear(
    @RequestParam(name = "fy") fy: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeReportingService.fiscalYearReport(tenantResolver.pinOrDefault(principal, null), fy))

  @GetMapping("/reports/cost-centre-pnl")
  @RequiresPermission("finance:read:finance")
  fun costCentrePnl(
    @RequestParam(name = "period") period: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeReportingService.costCentrePnl(tenantResolver.pinOrDefault(principal, null), period))

  @GetMapping("/reports/payer-margin")
  @RequiresPermission("finance:read:finance")
  fun payerMargin(
    @RequestParam(name = "period") period: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeReportingService.payerMargin(tenantResolver.pinOrDefault(principal, null), period))

  @PostMapping("/assets")
  @RequiresPermission("finance:write:finance")
  fun createAsset(
    @RequestBody dto: AssetRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> =
    ApiResponse.ok(
      financeService.createAsset(
        tenantResolver.pinOrDefault(principal, null),
        dto.code,
        dto.name,
        dto.category,
        dto.costInr,
        dto.usefulLifeMonths,
        dto.acquiredOn,
        principal.userId,
        dto.costCentre,
      ),
    )

  @PostMapping("/assets/{id}/dispose")
  @RequiresPermission("finance:write:finance")
  fun disposeAsset(
    @PathVariable id: UUID,
    @RequestBody dto: AssetDisposeRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> =
    ApiResponse.ok(
      financeService.disposeAsset(
        tenantResolver.pinOrDefault(principal, null),
        id,
        dto.disposalDate,
        dto.proceedsInr,
        dto.note,
        principal.userId,
      ),
    )

  @GetMapping("/assets")
  @RequiresPermission("finance:read:finance")
  fun assets(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.assets(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/depreciation/{period}")
  @RequiresPermission("finance:write:finance")
  fun runDepreciation(
    @PathVariable period: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.runDepreciation(tenantResolver.pinOrDefault(principal, null), period, principal.userId))

  @GetMapping("/depreciation")
  @RequiresPermission("finance:read:finance")
  fun depreciationRuns(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.depreciationRuns(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/reports/ar-aging")
  @RequiresPermission("finance:read:finance")
  fun arAging(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.arAging(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/reports/forecast")
  @RequiresPermission("finance:read:finance")
  fun forecast(
    @RequestParam(name = "period") period: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.forecast(tenantResolver.pinOrDefault(principal, null), period))

  @GetMapping("/reports/trial-balance")
  @RequiresPermission("finance:read:finance")
  fun trialBalance(
    @RequestParam(name = "period") period: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.trialBalance(tenantResolver.pinOrDefault(principal, null), period))

  @GetMapping("/reports/pnl")
  @RequiresPermission("finance:read:finance")
  fun profitAndLoss(
    @RequestParam(name = "period") period: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.profitAndLoss(tenantResolver.pinOrDefault(principal, null), period))

  @GetMapping("/reports/balance-sheet")
  @RequiresPermission("finance:read:finance")
  fun balanceSheet(
    @RequestParam(name = "period") period: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.balanceSheet(tenantResolver.pinOrDefault(principal, null), period))

  @PostMapping("/gst/{period}/generate")
  @RequiresPermission("finance:write:finance")
  fun generateGstReturn(
    @PathVariable period: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.generateGstReturn(tenantResolver.pinOrDefault(principal, null), period, principal.userId))

  @PostMapping("/gst/{period}/file")
  @RequiresPermission("finance:write:finance")
  fun fileGstReturn(
    @PathVariable period: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.fileGstReturn(tenantResolver.pinOrDefault(principal, null), period, principal.userId))

  @GetMapping("/gst")
  @RequiresPermission("finance:read:finance")
  fun gstReturns(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.gstReturns(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/gst/{period}/summary")
  @RequiresPermission("finance:read:finance")
  fun gstSummary(
    @PathVariable period: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.gstSummary(tenantResolver.pinOrDefault(principal, null), period))

  @GetMapping("/gst/{period}/export")
  @RequiresPermission("finance:read:finance")
  fun gstExport(
    @PathVariable period: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> =
    ApiResponse.ok(
      financeService.gstSummary(tenantResolver.pinOrDefault(principal, null), period) +
        mapOf(
          "generatedAt" to
            java.time.Instant
              .now()
              .toString(),
        ),
    )

  @PostMapping("/close/{period}")
  @RequiresPermission("finance:close:finance")
  fun closePeriod(
    @PathVariable period: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.closePeriod(tenantResolver.pinOrDefault(principal, null), period, principal.userId))

  @GetMapping("/closes")
  @RequiresPermission("finance:read:finance")
  fun closes(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Any> = ApiResponse.ok(financeService.closes(tenantResolver.pinOrDefault(principal, null)))
}
