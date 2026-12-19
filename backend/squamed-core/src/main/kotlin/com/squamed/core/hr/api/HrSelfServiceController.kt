package com.squamed.core.hr.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.hr.service.HrSelfService
import com.squamed.core.hr.service.SelfLeaveRequestDto
import com.squamed.core.hr.service.SelfTrainingCompleteDto
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate
import java.util.UUID

@RestController
@RequestMapping("/api/v1/hr/self")
class HrSelfServiceController(
  private val service: HrSelfService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/profile")
  @RequiresPermission("hr:read:self")
  @Transactional(readOnly = true)
  fun profile(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrSelfProfileView> = ApiResponse.ok(service.profile(tenantResolver.pinOrDefault(principal, null), principal.userId))

  @GetMapping("/summary")
  @RequiresPermission("hr:read:self")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrSelfSummaryView> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null), principal.userId))

  @GetMapping("/shifts")
  @RequiresPermission("hr:read:self")
  @Transactional(readOnly = true)
  fun shifts(
    @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate?,
    @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ShiftScheduleRowView>> = ApiResponse.ok(service.shifts(tenantResolver.pinOrDefault(principal, null), principal.userId, from, to))

  @GetMapping("/leave")
  @RequiresPermission("hr:read:self")
  @Transactional(readOnly = true)
  fun leave(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LeaveView>> = ApiResponse.ok(service.leaveRequests(tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/leave")
  @RequiresPermission("hr:write:self")
  @Transactional
  fun requestLeave(
    @RequestBody dto: SelfLeaveRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LeaveView> = ApiResponse.ok(service.requestLeave(tenantResolver.pinOrDefault(principal, null), principal.userId, dto, principal.userId))

  @GetMapping("/leave/balances")
  @RequiresPermission("hr:read:self")
  @Transactional(readOnly = true)
  fun leaveBalances(
    @RequestParam(name = "year", required = false) year: Int?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LeaveBalanceView>> = ApiResponse.ok(service.leaveBalances(tenantResolver.pinOrDefault(principal, null), principal.userId, year))

  @GetMapping("/attendance")
  @RequiresPermission("hr:read:self")
  @Transactional(readOnly = true)
  fun attendance(
    @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AttendanceView>> = ApiResponse.ok(service.attendance(tenantResolver.pinOrDefault(principal, null), principal.userId, date))

  @GetMapping("/payslips")
  @RequiresPermission("hr:read:self")
  @Transactional(readOnly = true)
  fun payslips(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PayrollLineView>> = ApiResponse.ok(service.payslips(tenantResolver.pinOrDefault(principal, null), principal.userId))

  @GetMapping("/training")
  @RequiresPermission("hr:read:self")
  @Transactional(readOnly = true)
  fun training(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TrainingAssignmentView>> = ApiResponse.ok(service.training(tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/training/{id}/complete")
  @RequiresPermission("hr:write:self")
  @Transactional
  fun completeTraining(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: SelfTrainingCompleteDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TrainingAssignmentView> =
    ApiResponse.ok(service.completeTraining(tenantResolver.pinOrDefault(principal, null), principal.userId, id, dto, principal.userId))

  @GetMapping("/appraisals")
  @RequiresPermission("hr:read:self")
  @Transactional(readOnly = true)
  fun appraisals(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AppraisalView>> = ApiResponse.ok(service.appraisals(tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/appraisals/{id}/acknowledge")
  @RequiresPermission("hr:write:self")
  @Transactional
  fun acknowledgeAppraisal(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AppraisalView> =
    ApiResponse.ok(service.acknowledgeAppraisal(tenantResolver.pinOrDefault(principal, null), principal.userId, id, principal.userId))
}
