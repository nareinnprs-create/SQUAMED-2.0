package com.squamed.core.hr.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.hr.service.HrBiometricComplianceService
import com.squamed.core.hr.service.HrConsultantService
import com.squamed.core.hr.service.HrOrganogramService
import com.squamed.core.hr.service.HrPayrollStatutoryService
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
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
class HrOrganogramController(
  private val service: HrOrganogramService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/organogram")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun organogram(
    @RequestParam(name = "department", required = false) department: String?,
    @RequestParam(name = "cadre", required = false) cadre: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<OrganogramSeatView>> = ApiResponse.ok(service.seats(tenantResolver.pinOrDefault(principal, null), department, cadre))

  @GetMapping("/organogram/roles")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun roles(): ApiResponse<List<RoleOptionView>> = ApiResponse.ok(service.roles())

  @PostMapping("/organogram/seats")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun createSeat(
    @RequestBody dto: OrganogramSeatDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OrganogramSeatView> = ApiResponse.ok(service.createSeat(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PutMapping("/organogram/seats/{id}")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun updateSeat(
    @PathVariable id: UUID,
    @RequestBody dto: OrganogramSeatDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OrganogramSeatView> = ApiResponse.ok(service.updateSeat(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/organogram/seats/{id}/assign")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun assign(
    @PathVariable id: UUID,
    @RequestBody dto: OrganogramAssignDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OrganogramSeatView> = ApiResponse.ok(service.assign(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/organogram/assignments/{id}/end")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun endAssignment(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<OrganogramSeatView> = ApiResponse.ok(service.endAssignment(id, tenantResolver.pinOrDefault(principal, null), principal.userId))
}

@RestController
@RequestMapping("/api/v1/hr")
class HrConsultantController(
  private val service: HrConsultantService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/consultants")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun list(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsultantView>> = ApiResponse.ok(service.list(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/consultants/{id}")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun get(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsultantView> = ApiResponse.ok(service.get(id, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/consultants")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun create(
    @RequestBody dto: ConsultantUpsertDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsultantView> = ApiResponse.ok(service.create(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PutMapping("/consultants/{id}")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun update(
    @PathVariable id: UUID,
    @RequestBody dto: ConsultantUpsertDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsultantView> = ApiResponse.ok(service.update(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/consultants/{id}/sessions")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun sessions(
    @PathVariable id: UUID,
    @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate?,
    @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsultantSessionView>> = ApiResponse.ok(service.sessions(id, tenantResolver.pinOrDefault(principal, null), from, to))

  @PostMapping("/consultants/{id}/sessions")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun createSession(
    @PathVariable id: UUID,
    @RequestBody dto: ConsultantSessionDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsultantSessionView> = ApiResponse.ok(service.createSession(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PatchMapping("/consultants/{id}/sessions/{sessionId}/status")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun updateSessionStatus(
    @PathVariable id: UUID,
    @PathVariable sessionId: UUID,
    @RequestBody dto: ConsultantSessionStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsultantSessionView> =
    ApiResponse.ok(service.updateSessionStatus(sessionId, tenantResolver.pinOrDefault(principal, null), dto.status, principal.userId))

  @PatchMapping("/consultants/{id}/onboarding/{itemId}")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun updateOnboarding(
    @PathVariable id: UUID,
    @PathVariable itemId: UUID,
    @RequestBody dto: ConsultantOnboardingUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsultantView> = ApiResponse.ok(service.updateOnboardingItem(id, itemId, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/consultants/payouts")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun payouts(
    @RequestParam(name = "consultantId", required = false) consultantId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsultantPayoutView>> = ApiResponse.ok(service.payouts(tenantResolver.pinOrDefault(principal, null), consultantId))

  @GetMapping("/consultants/{id}/payouts")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun consultantPayouts(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ConsultantPayoutView>> = ApiResponse.ok(service.payouts(tenantResolver.pinOrDefault(principal, null), id))

  @PostMapping("/consultants/{id}/payouts")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun createPayout(
    @PathVariable id: UUID,
    @RequestBody dto: ConsultantPayoutCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsultantPayoutView> = ApiResponse.ok(service.createPayout(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/consultants/payouts/{payoutId}/approve")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun approvePayout(
    @PathVariable payoutId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsultantPayoutView> = ApiResponse.ok(service.approvePayout(payoutId, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/consultants/payouts/{payoutId}/pay")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun payPayout(
    @PathVariable payoutId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsultantPayoutView> = ApiResponse.ok(service.payPayout(payoutId, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @GetMapping("/consultants/payouts/{payoutId}/statement")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun payoutStatement(
    @PathVariable payoutId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ConsultantPayoutStatementView> = ApiResponse.ok(service.payoutStatement(payoutId, tenantResolver.pinOrDefault(principal, null)))
}

@RestController
@RequestMapping("/api/v1/hr")
class HrPayrollStatutoryController(
  private val service: HrPayrollStatutoryService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/statutory/profiles")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun profiles(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<EmployeeStatutoryProfileView>> = ApiResponse.ok(service.profiles(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/statutory/profiles")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun upsertProfile(
    @RequestBody dto: EmployeeStatutoryProfileDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EmployeeStatutoryProfileView> = ApiResponse.ok(service.upsertProfile(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/statutory/pt-slabs")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun slabs(
    @RequestParam(name = "state", required = false) state: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ProfessionalTaxSlabView>> = ApiResponse.ok(service.slabs(tenantResolver.pinOrDefault(principal, null), state))

  @PostMapping("/statutory/pt-slabs")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun createSlab(
    @RequestBody dto: ProfessionalTaxSlabDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ProfessionalTaxSlabView> = ApiResponse.ok(service.createSlab(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/payroll/runs/{id}/bank-transfer-file")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun bankTransferFile(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BankTransferFileView> = ApiResponse.ok(service.bankTransferFile(id, tenantResolver.pinOrDefault(principal, null), principal.userId))

  @PostMapping("/payroll/runs/{id}/filings/{type}")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun generateFiling(
    @PathVariable id: UUID,
    @PathVariable type: String,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StatutoryFilingView> = ApiResponse.ok(service.generateFiling(id, tenantResolver.pinOrDefault(principal, null), type, principal.userId))

  @GetMapping("/payroll/runs/{id}/filings")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun runFilings(
    @PathVariable id: UUID,
    @RequestParam(name = "type", required = false) type: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StatutoryFilingView>> = ApiResponse.ok(service.filings(tenantResolver.pinOrDefault(principal, null), id, type))

  @GetMapping("/statutory/filings")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun filings(
    @RequestParam(name = "runId", required = false) runId: UUID?,
    @RequestParam(name = "type", required = false) type: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StatutoryFilingView>> = ApiResponse.ok(service.filings(tenantResolver.pinOrDefault(principal, null), runId, type))

  @GetMapping("/statutory/filings/{id}")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun filing(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StatutoryFilingView> = ApiResponse.ok(service.filing(id, tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/payroll/lines/{lineId}/payslip")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun payslip(
    @PathVariable lineId: UUID,
    @RequestParam(name = "runId", required = false) runId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PayslipView> = ApiResponse.ok(service.payslip(lineId, runId, tenantResolver.pinOrDefault(principal, null)))
}

@RestController
@RequestMapping("/api/v1/hr")
class HrWorkforceComplianceController(
  private val service: HrBiometricComplianceService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/biometric/devices")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun devices(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BiometricDeviceView>> = ApiResponse.ok(service.devices(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/biometric/devices")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun createDevice(
    @RequestBody dto: BiometricDeviceDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BiometricDeviceView> = ApiResponse.ok(service.createDevice(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PutMapping("/biometric/devices/{id}")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun updateDevice(
    @PathVariable id: UUID,
    @RequestBody dto: BiometricDeviceDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BiometricDeviceView> = ApiResponse.ok(service.updateDevice(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/biometric/enrollments")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun enrollments(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BiometricEnrollmentView>> = ApiResponse.ok(service.enrollments(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/biometric/enrollments")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun createEnrollment(
    @RequestBody dto: BiometricEnrollmentDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BiometricEnrollmentView> = ApiResponse.ok(service.createEnrollment(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/biometric/devices/{id}/sync")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun syncDevice(
    @PathVariable id: UUID,
    @RequestBody dto: BiometricSyncRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BiometricSyncResultView> = ApiResponse.ok(service.syncDevice(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/coverage")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun coverage(
    @RequestParam(name = "from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate,
    @RequestParam(name = "to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate,
    @RequestParam(name = "wardId", required = false) wardId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CoverageRowView>> = ApiResponse.ok(service.coverage(tenantResolver.pinOrDefault(principal, null), from, to, wardId))

  @GetMapping("/staff-health/checks")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun healthChecks(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StaffHealthCheckView>> = ApiResponse.ok(service.healthChecks(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/staff-health/checks")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun createHealthCheck(
    @RequestBody dto: StaffHealthCheckDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffHealthCheckView> = ApiResponse.ok(service.createHealthCheck(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/staff-health/immunizations")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun immunizations(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StaffImmunizationView>> = ApiResponse.ok(service.immunizations(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/staff-health/immunizations")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun createImmunization(
    @RequestBody dto: StaffImmunizationDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StaffImmunizationView> = ApiResponse.ok(service.createImmunization(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/indemnity-insurance")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun indemnityPolicies(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<IndemnityInsuranceView>> = ApiResponse.ok(service.indemnityPolicies(tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/indemnity-insurance")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun createIndemnityPolicy(
    @RequestBody dto: IndemnityInsuranceDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IndemnityInsuranceView> = ApiResponse.ok(service.createIndemnityPolicy(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/exit-clearances")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun exitClearances(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ExitClearanceView>> = ApiResponse.ok(service.exitClearances(tenantResolver.pinOrDefault(principal, null)))

  @GetMapping("/exit-clearances/{id}")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun exitClearance(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ExitClearanceView> = ApiResponse.ok(service.exitClearance(id, tenantResolver.pinOrDefault(principal, null)))

  @PostMapping("/exit-clearances")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun createExitClearance(
    @RequestBody dto: ExitClearanceCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ExitClearanceView> = ApiResponse.ok(service.createExitClearance(tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PatchMapping("/exit-clearances/{id}/items/{itemId}")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun updateExitItem(
    @PathVariable id: UUID,
    @PathVariable itemId: UUID,
    @RequestBody dto: ExitClearanceItemUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ExitClearanceView> = ApiResponse.ok(service.updateExitItem(id, itemId, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @PostMapping("/exit-clearances/{id}/complete")
  @RequiresPermission("hr:write:hr")
  @Transactional
  fun completeExitClearance(
    @PathVariable id: UUID,
    @RequestBody dto: ExitClearanceCompleteDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ExitClearanceView> = ApiResponse.ok(service.completeExitClearance(id, tenantResolver.pinOrDefault(principal, null), dto, principal.userId))

  @GetMapping("/exit-clearances/{id}/certificate")
  @RequiresPermission("hr:read:hr")
  @Transactional(readOnly = true)
  fun exitClearanceCertificate(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ExitClearanceCertificateView> = ApiResponse.ok(service.exitClearanceCertificate(id, tenantResolver.pinOrDefault(principal, null)))
}
