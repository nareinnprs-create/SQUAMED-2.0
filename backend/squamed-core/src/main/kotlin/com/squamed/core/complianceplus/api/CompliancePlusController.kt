package com.squamed.core.complianceplus.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.complianceplus.service.CompPlusService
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
@RequestMapping("/api/v1/compliance-plus")
class CompPlusController(
  private val service: CompPlusService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID = tenantResolver.pinOrDefault(principal, null)

  // --- NABH evidence -------------------------------------------------------
  @GetMapping("/nabh-evidence")
  @RequiresPermission("complianceplus:read:compliance")
  @Transactional(readOnly = true)
  fun nabhEvidence(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CompPlusNabhEvidenceDto>> = ApiResponse.ok(service.nabhEvidence(hospitalId(principal), status))

  @PostMapping("/nabh-evidence")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("complianceplus:write:compliance")
  @Transactional
  fun createNabhEvidence(
    @RequestBody req: CompPlusNabhEvidenceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusNabhEvidenceDto> = ApiResponse.ok(service.createNabhEvidence(hospitalId(principal), req))

  @PatchMapping("/nabh-evidence/{id}/status")
  @RequiresPermission("complianceplus:write:compliance")
  @Transactional
  fun updateNabhStatus(
    @PathVariable id: UUID,
    @RequestBody req: CompPlusNabhStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusNabhEvidenceDto> = ApiResponse.ok(service.updateNabhStatus(id, hospitalId(principal), req))

  // --- Compliance calendar -------------------------------------------------
  @GetMapping("/calendar")
  @RequiresPermission("complianceplus:read:compliance")
  @Transactional(readOnly = true)
  fun calendar(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CompPlusCalendarDto>> = ApiResponse.ok(service.calendar(hospitalId(principal), status))

  @PostMapping("/calendar")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("complianceplus:write:compliance")
  @Transactional
  fun createCalendar(
    @RequestBody req: CompPlusCalendarRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusCalendarDto> = ApiResponse.ok(service.createCalendar(hospitalId(principal), req))

  @PatchMapping("/calendar/{id}/status")
  @RequiresPermission("complianceplus:write:compliance")
  @Transactional
  fun updateCalendarStatus(
    @PathVariable id: UUID,
    @RequestBody req: CompPlusCalendarStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusCalendarDto> = ApiResponse.ok(service.updateCalendarStatus(id, hospitalId(principal), req))

  // --- M&M cases -----------------------------------------------------------
  @GetMapping("/mm-cases")
  @RequiresPermission("complianceplus:read:compliance")
  @Transactional(readOnly = true)
  fun mmCases(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CompPlusMmCaseDto>> = ApiResponse.ok(service.mmCases(hospitalId(principal), status))

  @PostMapping("/mm-cases")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("complianceplus:write:compliance")
  @Transactional
  fun createMmCase(
    @RequestBody req: CompPlusMmCaseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusMmCaseDto> = ApiResponse.ok(service.createMmCase(hospitalId(principal), req))

  @PatchMapping("/mm-cases/{id}/status")
  @RequiresPermission("complianceplus:write:compliance")
  @Transactional
  fun updateMmCaseStatus(
    @PathVariable id: UUID,
    @RequestBody req: CompPlusMmCaseStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusMmCaseDto> = ApiResponse.ok(service.updateMmCaseStatus(id, hospitalId(principal), req))

  // --- Outcome registry ----------------------------------------------------
  @GetMapping("/outcome-registry")
  @RequiresPermission("complianceplus:read:compliance")
  @Transactional(readOnly = true)
  fun outcomeRegistry(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CompPlusOutcomeRegistryDto>> = ApiResponse.ok(service.outcomeRegistry(hospitalId(principal), status))

  @PostMapping("/outcome-registry")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("complianceplus:write:compliance")
  @Transactional
  fun createOutcomeRegistry(
    @RequestBody req: CompPlusOutcomeRegistryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusOutcomeRegistryDto> = ApiResponse.ok(service.createOutcomeRegistry(hospitalId(principal), req))

  // --- PV & device vigilance -----------------------------------------------
  @GetMapping("/pv-events")
  @RequiresPermission("complianceplus:read:compliance")
  @Transactional(readOnly = true)
  fun pvEvents(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CompPlusPvEventDto>> = ApiResponse.ok(service.pvEvents(hospitalId(principal), status))

  @PostMapping("/pv-events")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("complianceplus:write:compliance")
  @Transactional
  fun createPvEvent(
    @RequestBody req: CompPlusPvEventRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusPvEventDto> = ApiResponse.ok(service.createPvEvent(hospitalId(principal), req))

  @PatchMapping("/pv-events/{id}/status")
  @RequiresPermission("complianceplus:write:compliance")
  @Transactional
  fun updatePvEventStatus(
    @PathVariable id: UUID,
    @RequestBody req: CompPlusPvEventStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusPvEventDto> = ApiResponse.ok(service.updatePvEventStatus(id, hospitalId(principal), req))

  // --- Regulatory rule versions -------------------------------------------
  @GetMapping("/rule-versions")
  @RequiresPermission("complianceplus:read:compliance")
  @Transactional(readOnly = true)
  fun ruleVersions(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CompPlusRuleVersionDto>> = ApiResponse.ok(service.ruleVersions(hospitalId(principal), status))

  @PostMapping("/rule-versions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("complianceplus:manage:regulatory")
  @Transactional
  fun createRuleVersion(
    @RequestBody req: CompPlusRuleVersionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusRuleVersionDto> = ApiResponse.ok(service.createRuleVersion(hospitalId(principal), req))

  @PatchMapping("/rule-versions/{id}/status")
  @RequiresPermission("complianceplus:manage:regulatory")
  @Transactional
  fun updateRuleVersionStatus(
    @PathVariable id: UUID,
    @RequestBody req: CompPlusRuleVersionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusRuleVersionDto> = ApiResponse.ok(service.updateRuleVersionStatus(id, hospitalId(principal), req))

  // --- Regulatory alerts ---------------------------------------------------
  @GetMapping("/alerts")
  @RequiresPermission("complianceplus:read:compliance")
  @Transactional(readOnly = true)
  fun alerts(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CompPlusAlertDto>> = ApiResponse.ok(service.alerts(hospitalId(principal), status))

  @PostMapping("/alerts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("complianceplus:manage:regulatory")
  @Transactional
  fun createAlert(
    @RequestBody req: CompPlusAlertRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusAlertDto> = ApiResponse.ok(service.createAlert(hospitalId(principal), req))

  @PatchMapping("/alerts/{id}/status")
  @RequiresPermission("complianceplus:manage:regulatory")
  @Transactional
  fun updateAlertStatus(
    @PathVariable id: UUID,
    @RequestBody req: CompPlusAlertStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusAlertDto> = ApiResponse.ok(service.updateAlertStatus(id, hospitalId(principal), req, principal.userId))

  // --- Statutory submissions ----------------------------------------------
  @GetMapping("/statutory-submissions")
  @RequiresPermission("complianceplus:read:compliance")
  @Transactional(readOnly = true)
  fun statutorySubmissions(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CompPlusStatutorySubmissionDto>> = ApiResponse.ok(service.statutorySubmissions(hospitalId(principal), status))

  @PostMapping("/statutory-submissions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("complianceplus:manage:regulatory")
  @Transactional
  fun createStatutorySubmission(
    @RequestBody req: CompPlusStatutorySubmissionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusStatutorySubmissionDto> = ApiResponse.ok(service.createStatutorySubmission(hospitalId(principal), req))

  @PatchMapping("/statutory-submissions/{id}/status")
  @RequiresPermission("complianceplus:manage:regulatory")
  @Transactional
  fun updateStatutorySubmissionStatus(
    @PathVariable id: UUID,
    @RequestBody req: CompPlusStatutorySubmissionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusStatutorySubmissionDto> = ApiResponse.ok(service.updateStatutorySubmissionStatus(id, hospitalId(principal), req))

  // --- PCPNDT forms --------------------------------------------------------
  @GetMapping("/pcpndt-forms")
  @RequiresPermission("complianceplus:read:compliance")
  @Transactional(readOnly = true)
  fun pcpndtForms(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CompPlusPcpndtFormDto>> = ApiResponse.ok(service.pcpndtForms(hospitalId(principal), status))

  @PostMapping("/pcpndt-forms")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("complianceplus:write:compliance")
  @Transactional
  fun createPcpndtForm(
    @RequestBody req: CompPlusPcpndtFormRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusPcpndtFormDto> = ApiResponse.ok(service.createPcpndtForm(hospitalId(principal), req))

  @PatchMapping("/pcpndt-forms/{id}/status")
  @RequiresPermission("complianceplus:write:compliance")
  @Transactional
  fun updatePcpndtFormStatus(
    @PathVariable id: UUID,
    @RequestBody req: CompPlusPcpndtFormStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusPcpndtFormDto> = ApiResponse.ok(service.updatePcpndtFormStatus(id, hospitalId(principal), req))

  // --- MTP records ---------------------------------------------------------
  @GetMapping("/mtp-records")
  @RequiresPermission("complianceplus:read:compliance")
  @Transactional(readOnly = true)
  fun mtpRecords(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CompPlusMtpRecordDto>> = ApiResponse.ok(service.mtpRecords(hospitalId(principal), status))

  @PostMapping("/mtp-records")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("complianceplus:write:compliance")
  @Transactional
  fun createMtpRecord(
    @RequestBody req: CompPlusMtpRecordRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusMtpRecordDto> = ApiResponse.ok(service.createMtpRecord(hospitalId(principal), req))

  @PatchMapping("/mtp-records/{id}/status")
  @RequiresPermission("complianceplus:write:compliance")
  @Transactional
  fun updateMtpRecordStatus(
    @PathVariable id: UUID,
    @RequestBody req: CompPlusMtpRecordStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusMtpRecordDto> = ApiResponse.ok(service.updateMtpRecordStatus(id, hospitalId(principal), req, principal.userId))

  // --- Birth/death reports -------------------------------------------------
  @GetMapping("/birth-death-reports")
  @RequiresPermission("complianceplus:read:compliance")
  @Transactional(readOnly = true)
  fun birthDeathReports(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CompPlusBirthDeathReportDto>> = ApiResponse.ok(service.birthDeathReports(hospitalId(principal), status))

  @PostMapping("/birth-death-reports")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("complianceplus:write:compliance")
  @Transactional
  fun createBirthDeathReport(
    @RequestBody req: CompPlusBirthDeathReportRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusBirthDeathReportDto> = ApiResponse.ok(service.createBirthDeathReport(hospitalId(principal), req))

  @PatchMapping("/birth-death-reports/{id}/status")
  @RequiresPermission("complianceplus:write:compliance")
  @Transactional
  fun updateBirthDeathReportStatus(
    @PathVariable id: UUID,
    @RequestBody req: CompPlusBirthDeathReportStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusBirthDeathReportDto> = ApiResponse.ok(service.updateBirthDeathReportStatus(id, hospitalId(principal), req))

  // --- Inspection evidence -------------------------------------------------
  @GetMapping("/inspection-evidence")
  @RequiresPermission("complianceplus:read:compliance")
  @Transactional(readOnly = true)
  fun inspectionEvidence(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<CompPlusInspectionEvidenceDto>> = ApiResponse.ok(service.inspectionEvidence(hospitalId(principal), status))

  @PostMapping("/inspection-evidence")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("complianceplus:write:compliance")
  @Transactional
  fun createInspectionEvidence(
    @RequestBody req: CompPlusInspectionEvidenceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusInspectionEvidenceDto> = ApiResponse.ok(service.createInspectionEvidence(hospitalId(principal), req))

  @PatchMapping("/inspection-evidence/{id}/status")
  @RequiresPermission("complianceplus:write:compliance")
  @Transactional
  fun updateInspectionEvidenceStatus(
    @PathVariable id: UUID,
    @RequestBody req: CompPlusInspectionEvidenceStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<CompPlusInspectionEvidenceDto> = ApiResponse.ok(service.updateInspectionEvidenceStatus(id, hospitalId(principal), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("complianceplus:read:compliance")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(hospitalId(principal)))
}
