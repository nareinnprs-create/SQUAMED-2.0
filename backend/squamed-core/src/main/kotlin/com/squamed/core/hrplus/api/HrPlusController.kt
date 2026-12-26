package com.squamed.core.hrplus.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.hrplus.service.HrPlusService
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.format.annotation.DateTimeFormat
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
import java.time.LocalDate
import java.util.UUID

@RestController
@RequestMapping("/api/v1/hr-plus")
class HrPlusController(
  private val service: HrPlusService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/roster")
  @RequiresPermission("hrplus:read:case")
  @Transactional(readOnly = true)
  fun roster(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "department", required = false) department: String?,
    @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate?,
    @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HrPlusRosterDto>> = ApiResponse.ok(service.roster(tenantResolver.pinOrDefault(principal, null), status, department, from, to))

  @PostMapping("/roster")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hrplus:write:case")
  @Transactional
  fun createRoster(
    @RequestBody req: HrPlusRosterRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPlusRosterDto> = ApiResponse.ok(service.createRoster(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/roster/{id}/status")
  @RequiresPermission("hrplus:write:case")
  @Transactional
  fun updateRosterStatus(
    @PathVariable id: UUID,
    @RequestBody req: HrPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPlusRosterDto> = ApiResponse.ok(service.updateRosterStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/duty-hours")
  @RequiresPermission("hrplus:read:case")
  @Transactional(readOnly = true)
  fun dutyHours(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "staffId", required = false) staffId: UUID?,
    @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate?,
    @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HrPlusDutyHoursDto>> = ApiResponse.ok(service.dutyHours(tenantResolver.pinOrDefault(principal, null), status, staffId, from, to))

  @PostMapping("/duty-hours")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hrplus:write:case")
  @Transactional
  fun createDutyHours(
    @RequestBody req: HrPlusDutyHoursRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPlusDutyHoursDto> = ApiResponse.ok(service.createDutyHours(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/duty-hours/{id}/status")
  @RequiresPermission("hrplus:write:case")
  @Transactional
  fun updateDutyHoursStatus(
    @PathVariable id: UUID,
    @RequestBody req: HrPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPlusDutyHoursDto> = ApiResponse.ok(service.updateDutyHoursStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/credentialing")
  @RequiresPermission("hrplus:read:case")
  @Transactional(readOnly = true)
  fun credentialing(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "staffId", required = false) staffId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HrPlusCredentialingDto>> = ApiResponse.ok(service.credentialing(tenantResolver.pinOrDefault(principal, null), status, staffId))

  @PostMapping("/credentialing")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hrplus:write:case")
  @Transactional
  fun createCredentialing(
    @RequestBody req: HrPlusCredentialingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPlusCredentialingDto> = ApiResponse.ok(service.createCredentialing(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/credentialing/{id}/status")
  @RequiresPermission("hrplus:write:case")
  @Transactional
  fun updateCredentialingStatus(
    @PathVariable id: UUID,
    @RequestBody req: HrPlusCredentialingStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPlusCredentialingDto> = ApiResponse.ok(service.updateCredentialingStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/training")
  @RequiresPermission("hrplus:read:case")
  @Transactional(readOnly = true)
  fun training(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "category", required = false) category: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HrPlusTrainingDto>> = ApiResponse.ok(service.training(tenantResolver.pinOrDefault(principal, null), status, category))

  @PostMapping("/training")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hrplus:write:case")
  @Transactional
  fun createTraining(
    @RequestBody req: HrPlusTrainingRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPlusTrainingDto> = ApiResponse.ok(service.createTraining(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/training/{id}/status")
  @RequiresPermission("hrplus:write:case")
  @Transactional
  fun updateTrainingStatus(
    @PathVariable id: UUID,
    @RequestBody req: HrPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPlusTrainingDto> = ApiResponse.ok(service.updateTrainingStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/employee-health")
  @RequiresPermission("hrplus:read:case")
  @Transactional(readOnly = true)
  fun employeeHealth(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "recordType", required = false) recordType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HrPlusEmployeeHealthDto>> = ApiResponse.ok(service.employeeHealth(tenantResolver.pinOrDefault(principal, null), status, recordType))

  @PostMapping("/employee-health")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hrplus:write:case")
  @Transactional
  fun createEmployeeHealth(
    @RequestBody req: HrPlusEmployeeHealthRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPlusEmployeeHealthDto> = ApiResponse.ok(service.createEmployeeHealth(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/employee-health/{id}/status")
  @RequiresPermission("hrplus:write:case")
  @Transactional
  fun updateEmployeeHealthStatus(
    @PathVariable id: UUID,
    @RequestBody req: HrPlusEmployeeHealthStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPlusEmployeeHealthDto> = ApiResponse.ok(service.updateEmployeeHealthStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/biometric")
  @RequiresPermission("hrplus:read:case")
  @Transactional(readOnly = true)
  fun biometric(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "staffId", required = false) staffId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HrPlusBiometricDto>> = ApiResponse.ok(service.biometric(tenantResolver.pinOrDefault(principal, null), status, staffId))

  @PostMapping("/biometric")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hrplus:write:case")
  @Transactional
  fun createBiometric(
    @RequestBody req: HrPlusBiometricRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPlusBiometricDto> = ApiResponse.ok(service.createBiometric(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/biometric/{id}/status")
  @RequiresPermission("hrplus:write:case")
  @Transactional
  fun updateBiometricStatus(
    @PathVariable id: UUID,
    @RequestBody req: HrPlusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPlusBiometricDto> = ApiResponse.ok(service.updateBiometricStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/payroll-runs")
  @RequiresPermission("hrplus:read:case")
  @Transactional(readOnly = true)
  fun payrollRuns(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "periodMonth", required = false) periodMonth: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<HrPlusPayrollRunDto>> = ApiResponse.ok(service.payrollRuns(tenantResolver.pinOrDefault(principal, null), status, periodMonth))

  @PostMapping("/payroll-runs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("hrplus:manage:payroll")
  @Transactional
  fun createPayrollRun(
    @RequestBody req: HrPlusPayrollRunRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPlusPayrollRunDto> = ApiResponse.ok(service.createPayrollRun(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/payroll-runs/{id}/status")
  @RequiresPermission("hrplus:manage:payroll")
  @Transactional
  fun updatePayrollStatus(
    @PathVariable id: UUID,
    @RequestBody req: HrPlusPayrollStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<HrPlusPayrollRunDto> = ApiResponse.ok(service.updatePayrollStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("hrplus:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
