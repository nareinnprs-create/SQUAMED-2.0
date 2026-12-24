package com.squamed.core.revenueintegrity.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.revenueintegrity.service.RevenueIntegrityService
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
import java.time.LocalDate
import java.util.UUID

@RestController
@RequestMapping("/api/v1/revenue-integrity")
class RevenueIntegrityController(
  private val service: RevenueIntegrityService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/reconciliation")
  @RequiresPermission("revenue:read:reconciliation")
  @Transactional(readOnly = true)
  fun reconciliation(
    @RequestParam(name = "businessDate", required = false) businessDate: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DailyReconciliationView> = ApiResponse.ok(service.getReconciliation(tenantResolver.pinOrDefault(principal, null), businessDate))

  @PostMapping("/reconciliation/open")
  @RequiresPermission("revenue:write:reconciliation")
  @Transactional
  fun openReconciliation(
    @RequestBody req: OpenReconciliationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DailyReconciliationView> = ApiResponse.ok(service.openReconciliation(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PostMapping("/reconciliation/{id}/close")
  @RequiresPermission("revenue:write:reconciliation")
  @Transactional
  fun closeReconciliation(
    @PathVariable id: UUID,
    @RequestBody(required = false) req: CloseReconciliationRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DailyReconciliationView> = ApiResponse.ok(service.closeReconciliation(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/waivers")
  @RequiresPermission("revenue:read:reconciliation")
  @Transactional(readOnly = true)
  fun waivers(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WaiverRequestView>> = ApiResponse.ok(service.listWaivers(tenantResolver.pinOrDefault(principal, null), status, patientId))

  @PostMapping("/waivers")
  @RequiresPermission("revenue:write:reconciliation")
  @Transactional
  fun createWaiver(
    @RequestBody req: WaiverCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WaiverRequestView> = ApiResponse.ok(service.createWaiver(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PostMapping("/waivers/{id}/approve")
  @RequiresPermission("revenue:approve:waiver")
  @Transactional
  fun approveWaiver(
    @PathVariable id: UUID,
    @RequestBody(required = false) req: WaiverDecisionRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WaiverRequestView> = ApiResponse.ok(service.decideWaiver(id, tenantResolver.pinOrDefault(principal, null), true, req, principal.userId))

  @PostMapping("/waivers/{id}/reject")
  @RequiresPermission("revenue:approve:waiver")
  @Transactional
  fun rejectWaiver(
    @PathVariable id: UUID,
    @RequestBody(required = false) req: WaiverDecisionRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WaiverRequestView> = ApiResponse.ok(service.decideWaiver(id, tenantResolver.pinOrDefault(principal, null), false, req, principal.userId))

  @GetMapping("/leakage")
  @RequiresPermission("revenue:read:reconciliation")
  @Transactional(readOnly = true)
  fun leakage(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "severity", required = false) severity: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LeakageAlertView>> = ApiResponse.ok(service.listLeakage(tenantResolver.pinOrDefault(principal, null), status, severity))

  @PostMapping("/leakage/scan")
  @RequiresPermission("revenue:write:reconciliation")
  @Transactional
  fun scanLeakage(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LeakageScanResultView> = ApiResponse.ok(service.scanLeakage(tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PatchMapping("/leakage/{id}/status")
  @RequiresPermission("revenue:write:reconciliation")
  @Transactional
  fun updateLeakageStatus(
    @PathVariable id: UUID,
    @RequestBody req: LeakageStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LeakageAlertView> = ApiResponse.ok(service.updateLeakageStatus(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/deductions")
  @RequiresPermission("revenue:read:reconciliation")
  @Transactional(readOnly = true)
  fun deductions(
    @RequestParam(name = "invoiceId", required = false) invoiceId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SchemeDeductionView>> = ApiResponse.ok(service.listDeductions(tenantResolver.pinOrDefault(principal, null), invoiceId))

  @PostMapping("/deductions")
  @RequiresPermission("revenue:write:reconciliation")
  @Transactional
  fun createDeduction(
    @RequestBody req: SchemeDeductionCreateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SchemeDeductionView> = ApiResponse.ok(service.createDeduction(tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @PatchMapping("/deductions/{id}/adjust")
  @RequiresPermission("revenue:write:reconciliation")
  @Transactional
  fun adjustDeduction(
    @PathVariable id: UUID,
    @RequestBody(required = false) req: SchemeDeductionAdjustRequest?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SchemeDeductionView> = ApiResponse.ok(service.adjustDeduction(id, tenantResolver.pinOrDefault(principal, null), req, principal.userId))

  @GetMapping("/summary")
  @RequiresPermission("revenue:read:reconciliation")
  @Transactional(readOnly = true)
  fun summary(
    @RequestParam(name = "businessDate", required = false) businessDate: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RevenueIntegritySummaryView> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null), businessDate))
}
