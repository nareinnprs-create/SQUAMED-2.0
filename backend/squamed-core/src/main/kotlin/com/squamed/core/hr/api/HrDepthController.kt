package com.squamed.core.hr.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.hr.service.HrDepthService
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate
import java.util.UUID

@RestController
@RequestMapping("/api/v1/hr")
class HrDepthController(
  private val service: HrDepthService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/statutory-settings")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun statutorySettings(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StatutorySettingView>> = ApiResponse.ok(service.statutorySettings(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/statutory-settings")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun upsertStatutorySetting(
    @RequestBody dto: StatutorySettingDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StatutorySettingView> = ApiResponse.ok(service.upsertStatutorySetting(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/payroll/runs")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun payrollRuns(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PayrollRunView>> = ApiResponse.ok(service.payrollRuns(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/payroll/runs")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun createPayrollRun(
    @RequestBody dto: PayrollRunCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayrollRunView> = ApiResponse.ok(service.createPayrollRun(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/payroll/runs/{id}")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun payrollRun(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayrollRunView> = ApiResponse.ok(service.payrollRun(id, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/payroll/runs/{id}/approve")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun approvePayrollRun(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayrollRunView> = ApiResponse.ok(service.approvePayrollRun(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/payroll/runs/{id}/pay")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun payPayrollRun(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayrollRunView> = ApiResponse.ok(service.payPayrollRun(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @GetMapping("/payroll/runs/{id}/statutory")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun statutorySummary(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayrollStatutorySummaryView> = ApiResponse.ok(service.payrollStatutorySummary(id, tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/biometric/punches")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun biometricPunches(
    @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) date: LocalDate?,
    @RequestParam(name = "employeeId", required = false) employeeId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BiometricPunchView>> = ApiResponse.ok(service.biometricPunches(tenantResolver.pinOrDefault(principal, null), date, employeeId))

  @PostMapping("/biometric/punches")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun ingestBiometricPunch(
    @RequestBody dto: BiometricPunchDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BiometricPunchView> = ApiResponse.ok(service.ingestBiometricPunch(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/biometric/punches/batch")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun ingestBiometricBatch(
    @RequestBody punches: List<BiometricPunchDto>,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BiometricPunchView>> =
    ApiResponse.ok(service.ingestBiometricBatch(tenantResolver.pinOrDefault(principal, null), punches, principal.userId))

  @GetMapping("/privileges")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun privileges(
    @RequestParam(name = "employeeId", required = false) employeeId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PrivilegeView>> = ApiResponse.ok(service.privileges(tenantResolver.pinOrDefault(principal, null), employeeId))

  @PostMapping("/privileges")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun createPrivilege(
    @RequestBody dto: PrivilegeCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrivilegeView> = ApiResponse.ok(service.createPrivilege(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/privileges/{id}/approve")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun approvePrivilege(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrivilegeView> = ApiResponse.ok(service.approvePrivilege(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/privileges/{id}/revoke")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun revokePrivilege(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrivilegeView> = ApiResponse.ok(service.revokePrivilege(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @GetMapping("/training/programs")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun trainingPrograms(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TrainingProgramView>> = ApiResponse.ok(service.trainingPrograms(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/training/programs")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun createTrainingProgram(
    @RequestBody dto: TrainingProgramDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TrainingProgramView> = ApiResponse.ok(service.createTrainingProgram(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/training/assignments")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun trainingAssignments(
    @RequestParam(name = "employeeId", required = false) employeeId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TrainingAssignmentView>> = ApiResponse.ok(service.trainingAssignments(tenantResolver.pinOrDefault(principal, null), employeeId))

  @PostMapping("/training/assignments")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun assignTraining(
    @RequestBody dto: TrainingAssignDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TrainingAssignmentView> = ApiResponse.ok(service.assignTraining(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/training/assignments/{id}/status")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun updateTrainingAssignment(
    @PathVariable id: UUID,
    @RequestBody dto: TrainingCompleteDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TrainingAssignmentView> =
    ApiResponse.ok(service.updateTrainingAssignment(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/appraisals")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun appraisals(
    @RequestParam(name = "employeeId", required = false) employeeId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AppraisalView>> = ApiResponse.ok(service.appraisals(tenantResolver.pinOrDefault(principal, null), employeeId))

  @PostMapping("/appraisals")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun createAppraisal(
    @RequestBody dto: AppraisalCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AppraisalView> = ApiResponse.ok(service.createAppraisal(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PutMapping("/appraisals/{id}")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun updateAppraisal(
    @PathVariable id: UUID,
    @RequestBody dto: AppraisalUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AppraisalView> = ApiResponse.ok(service.updateAppraisal(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/appraisals/{id}/submit")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun submitAppraisal(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AppraisalView> = ApiResponse.ok(service.submitAppraisal(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/appraisals/{id}/review")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun reviewAppraisal(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AppraisalView> = ApiResponse.ok(service.reviewAppraisal(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/appraisals/{id}/acknowledge")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun acknowledgeAppraisal(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AppraisalView> = ApiResponse.ok(service.acknowledgeAppraisal(id, tenantResolver.pinOrDefault(principal, null), principal.userId))
}
