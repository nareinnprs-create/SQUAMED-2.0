package com.squamed.core.bloodbankplus.api

import com.squamed.core.bloodbankplus.service.BloodPlusService
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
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
@RequestMapping("/api/v1/blood-bank-plus")
class BloodPlusController(
  private val service: BloodPlusService,
  private val tenantResolver: TenantResolver,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID = tenantResolver.pinOrDefault(principal, null)

  // --- Camps ---------------------------------------------------------------
  @GetMapping("/camps")
  @RequiresPermission("bloodbankplus:read:case")
  @Transactional(readOnly = true)
  fun camps(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BloodPlusCampDto>> = ApiResponse.ok(service.camps(hospitalId(principal), status))

  @PostMapping("/camps")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("bloodbankplus:write:case")
  @Transactional
  fun createCamp(
    @RequestBody req: BloodPlusCampRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusCampDto> = ApiResponse.ok(service.createCamp(hospitalId(principal), req))

  @PatchMapping("/camps/{id}/status")
  @RequiresPermission("bloodbankplus:write:case")
  @Transactional
  fun updateCampStatus(
    @PathVariable id: UUID,
    @RequestBody req: BloodPlusCampStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusCampDto> = ApiResponse.ok(service.updateCampStatus(id, hospitalId(principal), req))

  // --- Donor appointments --------------------------------------------------
  @GetMapping("/donor-appointments")
  @RequiresPermission("bloodbankplus:read:case")
  @Transactional(readOnly = true)
  fun appointments(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BloodPlusAppointmentDto>> = ApiResponse.ok(service.appointments(hospitalId(principal), status))

  @PostMapping("/donor-appointments")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("bloodbankplus:write:case")
  @Transactional
  fun createAppointment(
    @RequestBody req: BloodPlusAppointmentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusAppointmentDto> = ApiResponse.ok(service.createAppointment(hospitalId(principal), req))

  @PatchMapping("/donor-appointments/{id}/status")
  @RequiresPermission("bloodbankplus:write:case")
  @Transactional
  fun updateAppointmentStatus(
    @PathVariable id: UUID,
    @RequestBody req: BloodPlusAppointmentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusAppointmentDto> = ApiResponse.ok(service.updateAppointmentStatus(id, hospitalId(principal), req))

  // --- Components ----------------------------------------------------------
  @GetMapping("/components")
  @RequiresPermission("bloodbankplus:read:case")
  @Transactional(readOnly = true)
  fun components(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BloodPlusComponentDto>> = ApiResponse.ok(service.components(hospitalId(principal), status))

  @PostMapping("/components")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("bloodbankplus:write:case")
  @Transactional
  fun createComponent(
    @RequestBody req: BloodPlusComponentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusComponentDto> = ApiResponse.ok(service.createComponent(hospitalId(principal), req))

  @PatchMapping("/components/{id}/status")
  @RequiresPermission("bloodbankplus:write:case")
  @Transactional
  fun updateComponentStatus(
    @PathVariable id: UUID,
    @RequestBody req: BloodPlusComponentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusComponentDto> = ApiResponse.ok(service.updateComponentStatus(id, hospitalId(principal), req))

  // --- NAT tests -----------------------------------------------------------
  @GetMapping("/nat-tests")
  @RequiresPermission("bloodbankplus:read:case")
  @Transactional(readOnly = true)
  fun natTests(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BloodPlusNatTestDto>> = ApiResponse.ok(service.natTests(hospitalId(principal), status))

  @PostMapping("/nat-tests")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("bloodbankplus:write:case")
  @Transactional
  fun createNatTest(
    @RequestBody req: BloodPlusNatTestRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusNatTestDto> = ApiResponse.ok(service.createNatTest(hospitalId(principal), req))

  @PatchMapping("/nat-tests/{id}/status")
  @RequiresPermission("bloodbankplus:write:case")
  @Transactional
  fun updateNatTestStatus(
    @PathVariable id: UUID,
    @RequestBody req: BloodPlusNatTestStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusNatTestDto> = ApiResponse.ok(service.updateNatTestStatus(id, hospitalId(principal), req))

  // --- Crossmatch ----------------------------------------------------------
  @GetMapping("/crossmatches")
  @RequiresPermission("bloodbankplus:read:case")
  @Transactional(readOnly = true)
  fun crossmatches(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BloodPlusCrossmatchDto>> = ApiResponse.ok(service.crossmatches(hospitalId(principal), status))

  @PostMapping("/crossmatches")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("bloodbankplus:write:case")
  @Transactional
  fun createCrossmatch(
    @RequestBody req: BloodPlusCrossmatchRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusCrossmatchDto> = ApiResponse.ok(service.createCrossmatch(hospitalId(principal), req, principal.userId))

  @PatchMapping("/crossmatches/{id}/status")
  @RequiresPermission("bloodbankplus:write:case")
  @Transactional
  fun updateCrossmatchStatus(
    @PathVariable id: UUID,
    @RequestBody req: BloodPlusCrossmatchStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusCrossmatchDto> = ApiResponse.ok(service.updateCrossmatchStatus(id, hospitalId(principal), req, principal.userId))

  // --- Issues --------------------------------------------------------------
  @GetMapping("/issues")
  @RequiresPermission("bloodbankplus:read:case")
  @Transactional(readOnly = true)
  fun issues(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BloodPlusIssueDto>> = ApiResponse.ok(service.issues(hospitalId(principal), status))

  @PostMapping("/issues")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("bloodbankplus:write:case")
  @Transactional
  fun createIssue(
    @RequestBody req: BloodPlusIssueRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusIssueDto> = ApiResponse.ok(service.createIssue(hospitalId(principal), req, principal.userId))

  @PatchMapping("/issues/{id}/status")
  @RequiresPermission("bloodbankplus:write:case")
  @Transactional
  fun updateIssueStatus(
    @PathVariable id: UUID,
    @RequestBody req: BloodPlusIssueStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusIssueDto> = ApiResponse.ok(service.updateIssueStatus(id, hospitalId(principal), req))

  // --- Returns -------------------------------------------------------------
  @GetMapping("/returns")
  @RequiresPermission("bloodbankplus:read:case")
  @Transactional(readOnly = true)
  fun returns(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BloodPlusReturnDto>> = ApiResponse.ok(service.returns(hospitalId(principal), status))

  @PostMapping("/returns")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("bloodbankplus:write:case")
  @Transactional
  fun createReturn(
    @RequestBody req: BloodPlusReturnRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusReturnDto> = ApiResponse.ok(service.createReturn(hospitalId(principal), req))

  @PatchMapping("/returns/{id}/status")
  @RequiresPermission("bloodbankplus:write:case")
  @Transactional
  fun updateReturnStatus(
    @PathVariable id: UUID,
    @RequestBody req: BloodPlusReturnStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusReturnDto> = ApiResponse.ok(service.updateReturnStatus(id, hospitalId(principal), req))

  // --- Reactions -----------------------------------------------------------
  @GetMapping("/reactions")
  @RequiresPermission("bloodbankplus:read:case")
  @Transactional(readOnly = true)
  fun reactions(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BloodPlusReactionDto>> = ApiResponse.ok(service.reactions(hospitalId(principal), status))

  @PostMapping("/reactions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("bloodbankplus:manage:hemovigilance")
  @Transactional
  fun createReaction(
    @RequestBody req: BloodPlusReactionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusReactionDto> = ApiResponse.ok(service.createReaction(hospitalId(principal), req))

  @PatchMapping("/reactions/{id}/status")
  @RequiresPermission("bloodbankplus:manage:hemovigilance")
  @Transactional
  fun updateReactionStatus(
    @PathVariable id: UUID,
    @RequestBody req: BloodPlusReactionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusReactionDto> = ApiResponse.ok(service.updateReactionStatus(id, hospitalId(principal), req, principal.userId))

  // --- Hemovigilance -------------------------------------------------------
  @GetMapping("/hemovigilance")
  @RequiresPermission("bloodbankplus:read:case")
  @Transactional(readOnly = true)
  fun hemovigilance(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BloodPlusHemovigilanceDto>> = ApiResponse.ok(service.hemovigilance(hospitalId(principal), status))

  @PostMapping("/hemovigilance")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("bloodbankplus:manage:hemovigilance")
  @Transactional
  fun createHemovigilance(
    @RequestBody req: BloodPlusHemovigilanceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusHemovigilanceDto> = ApiResponse.ok(service.createHemovigilance(hospitalId(principal), req))

  @PatchMapping("/hemovigilance/{id}/status")
  @RequiresPermission("bloodbankplus:manage:hemovigilance")
  @Transactional
  fun updateHemovigilanceStatus(
    @PathVariable id: UUID,
    @RequestBody req: BloodPlusHemovigilanceStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusHemovigilanceDto> = ApiResponse.ok(service.updateHemovigilanceStatus(id, hospitalId(principal), req))

  // --- e-RaktKosh ----------------------------------------------------------
  @GetMapping("/eraktkosh")
  @RequiresPermission("bloodbankplus:read:case")
  @Transactional(readOnly = true)
  fun eraktkosh(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BloodPlusEraktkoshDto>> = ApiResponse.ok(service.eraktkosh(hospitalId(principal), status))

  @PostMapping("/eraktkosh")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("bloodbankplus:write:case")
  @Transactional
  fun createEraktkosh(
    @RequestBody req: BloodPlusEraktkoshRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusEraktkoshDto> = ApiResponse.ok(service.createEraktkosh(hospitalId(principal), req))

  @PatchMapping("/eraktkosh/{id}/status")
  @RequiresPermission("bloodbankplus:write:case")
  @Transactional
  fun updateEraktkoshStatus(
    @PathVariable id: UUID,
    @RequestBody req: BloodPlusEraktkoshStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusEraktkoshDto> = ApiResponse.ok(service.updateEraktkoshStatus(id, hospitalId(principal), req))

  // --- Licence register ----------------------------------------------------
  @GetMapping("/licence-register")
  @RequiresPermission("bloodbankplus:read:case")
  @Transactional(readOnly = true)
  fun licences(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BloodPlusLicenceDto>> = ApiResponse.ok(service.licences(hospitalId(principal), status))

  @PostMapping("/licence-register")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("bloodbankplus:write:case")
  @Transactional
  fun createLicence(
    @RequestBody req: BloodPlusLicenceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusLicenceDto> = ApiResponse.ok(service.createLicence(hospitalId(principal), req))

  @PatchMapping("/licence-register/{id}/status")
  @RequiresPermission("bloodbankplus:write:case")
  @Transactional
  fun updateLicenceStatus(
    @PathVariable id: UUID,
    @RequestBody req: BloodPlusLicenceStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BloodPlusLicenceDto> = ApiResponse.ok(service.updateLicenceStatus(id, hospitalId(principal), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("bloodbankplus:read:case")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(hospitalId(principal)))
}
