package com.squamed.core.hrpay.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.hrpay.service.HrPayService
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
@RequestMapping("/api/v1/hr-payroll")
class HrPayController(
  private val service: HrPayService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/payroll-runs")
  @RequiresPermission("hrpay:read:case")
  @Transactional(readOnly = true)
  fun payrollRuns(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "periodMonth", required = false) periodMonth: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HrPayPayrollRunDto>> = ApiResponse.ok(service.payrollRuns(tenantResolver.pinOrDefault(principal, null), status, periodMonth))

  @PostMapping("/payroll-runs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hrpay:manage:payroll")
  @Transactional
  fun createPayrollRun(
    @RequestBody req: HrPayPayrollRunRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPayPayrollRunDto> = ApiResponse.ok(service.createPayrollRun(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/payroll-runs/{id}/status")
  @RequiresPermission("hrpay:manage:payroll")
  @Transactional
  fun updatePayrollRunStatus(
    @PathVariable id: UUID,
    @RequestBody req: HrPayPayrollRunStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPayPayrollRunDto> = ApiResponse.ok(service.updatePayrollRunStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/payslips")
  @RequiresPermission("hrpay:read:case")
  @Transactional(readOnly = true)
  fun payslips(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "payrollRunId", required = false) payrollRunId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HrPayPayslipDto>> = ApiResponse.ok(service.payslips(tenantResolver.pinOrDefault(principal, null), status, payrollRunId))

  @PostMapping("/payslips")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hrpay:manage:payroll")
  @Transactional
  fun createPayslip(
    @RequestBody req: HrPayPayslipRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPayPayslipDto> = ApiResponse.ok(service.createPayslip(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/payslips/{id}/status")
  @RequiresPermission("hrpay:manage:payroll")
  @Transactional
  fun updatePayslipStatus(
    @PathVariable id: UUID,
    @RequestBody req: HrPayPayslipStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPayPayslipDto> = ApiResponse.ok(service.updatePayslipStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/biometric-devices")
  @RequiresPermission("hrpay:read:case")
  @Transactional(readOnly = true)
  fun biometricDevices(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HrPayBiometricDeviceDto>> = ApiResponse.ok(service.biometricDevices(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/biometric-devices")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hrpay:write:case")
  @Transactional
  fun createBiometricDevice(
    @RequestBody req: HrPayBiometricDeviceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPayBiometricDeviceDto> = ApiResponse.ok(service.createBiometricDevice(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/biometric-devices/{id}/status")
  @RequiresPermission("hrpay:write:case")
  @Transactional
  fun updateBiometricDeviceStatus(
    @PathVariable id: UUID,
    @RequestBody req: HrPayBiometricDeviceStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPayBiometricDeviceDto> = ApiResponse.ok(service.updateBiometricDeviceStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/attendance")
  @RequiresPermission("hrpay:read:case")
  @Transactional(readOnly = true)
  fun attendance(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "staffName", required = false) staffName: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HrPayAttendanceDto>> = ApiResponse.ok(service.attendance(tenantResolver.pinOrDefault(principal, null), status, staffName))

  @PostMapping("/attendance")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hrpay:write:case")
  @Transactional
  fun createAttendance(
    @RequestBody req: HrPayAttendanceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPayAttendanceDto> = ApiResponse.ok(service.createAttendance(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/attendance/{id}/status")
  @RequiresPermission("hrpay:write:case")
  @Transactional
  fun updateAttendanceStatus(
    @PathVariable id: UUID,
    @RequestBody req: HrPayAttendanceStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPayAttendanceDto> = ApiResponse.ok(service.updateAttendanceStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/credentials")
  @RequiresPermission("hrpay:read:case")
  @Transactional(readOnly = true)
  fun credentials(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HrPayCredentialDto>> = ApiResponse.ok(service.credentials(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/credentials")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hrpay:write:case")
  @Transactional
  fun createCredential(
    @RequestBody req: HrPayCredentialRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPayCredentialDto> = ApiResponse.ok(service.createCredential(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/credentials/{id}/status")
  @RequiresPermission("hrpay:write:case")
  @Transactional
  fun updateCredentialStatus(
    @PathVariable id: UUID,
    @RequestBody req: HrPayCredentialStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPayCredentialDto> = ApiResponse.ok(service.updateCredentialStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/visiting-consultants")
  @RequiresPermission("hrpay:read:case")
  @Transactional(readOnly = true)
  fun visitingConsultants(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HrPayVisitingConsultantDto>> = ApiResponse.ok(service.visitingConsultants(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/visiting-consultants")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hrpay:write:case")
  @Transactional
  fun createVisitingConsultant(
    @RequestBody req: HrPayVisitingConsultantRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPayVisitingConsultantDto> = ApiResponse.ok(service.createVisitingConsultant(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/visiting-consultants/{id}/status")
  @RequiresPermission("hrpay:write:case")
  @Transactional
  fun updateVisitingConsultantStatus(
    @PathVariable id: UUID,
    @RequestBody req: HrPayVisitingConsultantStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPayVisitingConsultantDto> = ApiResponse.ok(service.updateVisitingConsultantStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/openings")
  @RequiresPermission("hrpay:read:case")
  @Transactional(readOnly = true)
  fun openings(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HrPayRecruitmentOpeningDto>> = ApiResponse.ok(service.openings(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/openings")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hrpay:write:case")
  @Transactional
  fun createOpening(
    @RequestBody req: HrPayRecruitmentOpeningRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPayRecruitmentOpeningDto> = ApiResponse.ok(service.createOpening(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/openings/{id}/status")
  @RequiresPermission("hrpay:write:case")
  @Transactional
  fun updateOpeningStatus(
    @PathVariable id: UUID,
    @RequestBody req: HrPayRecruitmentOpeningStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPayRecruitmentOpeningDto> = ApiResponse.ok(service.updateOpeningStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/applications")
  @RequiresPermission("hrpay:read:case")
  @Transactional(readOnly = true)
  fun applications(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "openingId", required = false) openingId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HrPayCandidateApplicationDto>> = ApiResponse.ok(service.applications(tenantResolver.pinOrDefault(principal, null), status, openingId))

  @PostMapping("/applications")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hrpay:write:case")
  @Transactional
  fun createApplication(
    @RequestBody req: HrPayCandidateApplicationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPayCandidateApplicationDto> = ApiResponse.ok(service.createApplication(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/applications/{id}/status")
  @RequiresPermission("hrpay:write:case")
  @Transactional
  fun updateApplicationStatus(
    @PathVariable id: UUID,
    @RequestBody req: HrPayCandidateApplicationStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPayCandidateApplicationDto> = ApiResponse.ok(service.updateApplicationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/training")
  @RequiresPermission("hrpay:read:case")
  @Transactional(readOnly = true)
  fun training(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HrPayCompetencyTrainingDto>> = ApiResponse.ok(service.training(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/training")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hrpay:write:case")
  @Transactional
  fun createTraining(
    @RequestBody req: HrPayCompetencyTrainingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPayCompetencyTrainingDto> = ApiResponse.ok(service.createTraining(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/training/{id}/status")
  @RequiresPermission("hrpay:write:case")
  @Transactional
  fun updateTrainingStatus(
    @PathVariable id: UUID,
    @RequestBody req: HrPayCompetencyTrainingStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPayCompetencyTrainingDto> = ApiResponse.ok(service.updateTrainingStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("hrpay:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
