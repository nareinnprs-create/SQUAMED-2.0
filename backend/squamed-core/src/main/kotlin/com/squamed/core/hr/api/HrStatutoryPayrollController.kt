package com.squamed.core.hr.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.hr.service.HrStatutoryPayrollService
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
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
@RequestMapping("/api/v1/hr/statutory")
class HrStatutoryPayrollController(
  private val service: HrStatutoryPayrollService,
  private val tenantResolver: TenantResolver,
) {
  @PostMapping("/payroll/calculate")
  @RequiresPermission("hr:write:statutory")
  @Transactional
  fun calculate(
    @RequestBody dto: StatutoryPayrollCalculateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StatutoryPayrollRunView> = ApiResponse.ok(service.calculate(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/payroll")
  @RequiresPermission("hr:read:statutory")
  @Transactional(readOnly = true)
  fun listPayroll(
    @RequestParam(name = "periodMonth", required = false) periodMonth: Int?,
    @RequestParam(name = "periodYear", required = false) periodYear: Int?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StatutoryPayrollRunView>> = ApiResponse.ok(service.listRuns(tenantResolver.pinOrDefault(principal, null), periodMonth, periodYear))

  @PostMapping("/payroll/{id}/finalize")
  @RequiresPermission("hr:write:statutory")
  @Transactional
  fun finalizePayroll(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StatutoryPayrollRunView> = ApiResponse.ok(service.finalizeRun(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/returns/generate")
  @RequiresPermission("hr:write:statutory")
  @Transactional
  fun generateReturn(
    @RequestBody dto: StatutoryReturnGenerateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StatutoryReturnView> = ApiResponse.ok(service.generateReturn(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/returns")
  @RequiresPermission("hr:read:statutory")
  @Transactional(readOnly = true)
  fun listReturns(
    @RequestParam(name = "returnType", required = false) returnType: String?,
    @RequestParam(name = "periodMonth", required = false) periodMonth: Int?,
    @RequestParam(name = "periodYear", required = false) periodYear: Int?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StatutoryReturnView>> =
    ApiResponse.ok(service.listReturns(tenantResolver.pinOrDefault(principal, null), returnType, periodMonth, periodYear))

  @PatchMapping("/returns/{id}/file")
  @RequiresPermission("hr:file:statutory")
  @Transactional
  fun fileReturn(
    @PathVariable id: UUID,
    @RequestBody dto: StatutoryReturnFileDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StatutoryReturnView> = ApiResponse.ok(service.fileReturn(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))
}
