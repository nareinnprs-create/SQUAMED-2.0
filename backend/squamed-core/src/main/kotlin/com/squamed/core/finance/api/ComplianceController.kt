package com.squamed.core.finance.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.finance.service.AccountingExportView
import com.squamed.core.finance.service.ComplianceService
import com.squamed.core.finance.service.FinanceService
import com.squamed.core.finance.service.TdsRecordView
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/finance")
class ComplianceController(
  private val complianceService: ComplianceService,
  private val financeService: FinanceService,
  private val tenantResolver: TenantResolver,
) {
  // -- M19 accounting integration exports (Tally / Zoho / SAP) --

  @GetMapping("/integrations/exports")
  @RequiresPermission("finance:read:finance")
  @Transactional(readOnly = true)
  fun listExports(
    @RequestParam(name = "period", required = false) period: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AccountingExportView>> =
    ApiResponse.ok(
      complianceService.listAccountingExports(
        tenantResolver.pinOrDefault(principal, null),
        period,
      ),
    )

  @GetMapping("/integrations/exports/{id}")
  @RequiresPermission("finance:read:finance")
  @Transactional(readOnly = true)
  fun getExport(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AccountingExportView> =
    ApiResponse.ok(
      complianceService.accountingExport(
        tenantResolver.pinOrDefault(principal, null),
        id,
      ),
    )

  @PostMapping("/integrations/exports")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("finance:manage:compliance")
  @Transactional
  fun generateExport(
    @RequestBody request: AccountingExportRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AccountingExportView> =
    ApiResponse.ok(
      complianceService.generateAccountingExport(
        tenantResolver.pinOrDefault(principal, request.hospitalId),
        request,
        principal.userId,
      ),
    )

  @PostMapping("/integrations/exports/{id}/mark-exported")
  @RequiresPermission("finance:manage:compliance")
  @Transactional
  fun markExported(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AccountingExportView> =
    ApiResponse.ok(
      complianceService.markAccountingExportExported(
        tenantResolver.pinOrDefault(principal, null),
        id,
        principal.userId,
      ),
    )

  // -- M19/H4 TDS records --

  @GetMapping("/tds")
  @RequiresPermission("finance:read:finance")
  @Transactional(readOnly = true)
  fun listTds(
    @RequestParam(name = "period", required = false) period: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TdsRecordView>> =
    ApiResponse.ok(
      complianceService.listTdsRecords(
        tenantResolver.pinOrDefault(principal, null),
        period,
      ),
    )

  @PostMapping("/tds")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("finance:manage:compliance")
  @Transactional
  fun createTds(
    @RequestBody request: TdsRecordRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TdsRecordView> =
    ApiResponse.ok(
      complianceService.createTdsRecord(
        tenantResolver.pinOrDefault(principal, request.hospitalId),
        request,
        principal.userId,
      ),
    )

  @PostMapping("/tds/{id}/deposit")
  @RequiresPermission("finance:manage:compliance")
  @Transactional
  fun depositTds(
    @PathVariable id: UUID,
    @RequestBody request: TdsDepositRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TdsRecordView> =
    ApiResponse.ok(
      complianceService.depositTds(
        tenantResolver.pinOrDefault(principal, null),
        id,
        request,
        principal.userId,
      ),
    )

  // -- M19 compliance summary --

  @GetMapping("/compliance/summary")
  @RequiresPermission("finance:read:finance")
  @Transactional(readOnly = true)
  fun complianceSummary(
    @RequestParam(name = "period") period: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> =
    ApiResponse.ok(
      complianceService.complianceSummary(
        tenantResolver.pinOrDefault(principal, null),
        period,
      ),
    )

  // -- M19 bank reconciliation manual match + summary --

  @PostMapping("/bank/statement-lines/{id}/match")
  @RequiresPermission("finance:write:finance")
  @Transactional
  fun matchStatementLine(
    @PathVariable id: UUID,
    @RequestBody request: BankMatchRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.finance.domain.BankStatementLine> =
    ApiResponse.ok(
      financeService.matchStatementLine(
        tenantResolver.pinOrDefault(principal, null),
        id,
        request.entryId,
        principal.userId,
      ),
    )

  @PostMapping("/bank/statement-lines/{id}/unmatch")
  @RequiresPermission("finance:write:finance")
  @Transactional
  fun unmatchStatementLine(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.finance.domain.BankStatementLine> =
    ApiResponse.ok(
      financeService.unmatchStatementLine(
        tenantResolver.pinOrDefault(principal, null),
        id,
        principal.userId,
      ),
    )

  @GetMapping("/bank/reconciliation")
  @RequiresPermission("finance:read:finance")
  @Transactional(readOnly = true)
  fun bankReconciliation(
    @RequestParam(name = "bankAccountId", required = false) bankAccountId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> =
    ApiResponse.ok(
      financeService.bankReconciliationSummary(
        tenantResolver.pinOrDefault(principal, null),
        bankAccountId,
      ),
    )
}
