package com.squamed.core.clinicalchart.api

import com.squamed.core.clinicalchart.service.ClinChartService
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
@RequestMapping("/api/v1/clinical-chart")
class ClinChartController(
  private val service: ClinChartService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/notes")
  @RequiresPermission("clinicalchart:read:chart")
  @Transactional(readOnly = true)
  fun notes(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "noteType", required = false) noteType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinChartNoteDto>> = ApiResponse.ok(service.notes(tenantResolver.pinOrDefault(principal, null), patientId, status, noteType))

  @PostMapping("/notes")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalchart:write:chart")
  @Transactional
  fun createNote(
    @RequestBody req: ClinChartNoteRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinChartNoteDto> = ApiResponse.ok(service.createNote(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/notes/{id}/status")
  @RequiresPermission("clinicalchart:sign:note")
  @Transactional
  fun updateNoteStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinChartNoteStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinChartNoteDto> = ApiResponse.ok(service.updateNoteStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/orders")
  @RequiresPermission("clinicalchart:read:chart")
  @Transactional(readOnly = true)
  fun orders(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "orderType", required = false) orderType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinChartOrderDto>> = ApiResponse.ok(service.orders(tenantResolver.pinOrDefault(principal, null), patientId, status, orderType))

  @PostMapping("/orders")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalchart:write:chart")
  @Transactional
  fun createOrder(
    @RequestBody req: ClinChartOrderRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinChartOrderDto> = ApiResponse.ok(service.createOrder(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/orders/{id}/status")
  @RequiresPermission("clinicalchart:write:chart")
  @Transactional
  fun updateOrderStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinChartOrderStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinChartOrderDto> = ApiResponse.ok(service.updateOrderStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/alerts")
  @RequiresPermission("clinicalchart:read:chart")
  @Transactional(readOnly = true)
  fun alerts(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinChartAlertDto>> = ApiResponse.ok(service.alerts(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/alerts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalchart:write:chart")
  @Transactional
  fun createAlert(
    @RequestBody req: ClinChartAlertRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinChartAlertDto> = ApiResponse.ok(service.createAlert(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/alerts/{id}/status")
  @RequiresPermission("clinicalchart:write:chart")
  @Transactional
  fun updateAlertStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinChartAlertStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinChartAlertDto> = ApiResponse.ok(service.updateAlertStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/care-team")
  @RequiresPermission("clinicalchart:read:chart")
  @Transactional(readOnly = true)
  fun careTeam(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinChartCareTeamDto>> = ApiResponse.ok(service.careTeam(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/care-team")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalchart:write:chart")
  @Transactional
  fun createCareTeamMember(
    @RequestBody req: ClinChartCareTeamRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinChartCareTeamDto> = ApiResponse.ok(service.createCareTeamMember(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/care-team/{id}/status")
  @RequiresPermission("clinicalchart:write:chart")
  @Transactional
  fun updateCareTeamStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinChartCareTeamStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinChartCareTeamDto> = ApiResponse.ok(service.updateCareTeamStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/documents")
  @RequiresPermission("clinicalchart:read:chart")
  @Transactional(readOnly = true)
  fun documents(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinChartDocumentDto>> = ApiResponse.ok(service.documents(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/documents")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalchart:write:chart")
  @Transactional
  fun createDocument(
    @RequestBody req: ClinChartDocumentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinChartDocumentDto> = ApiResponse.ok(service.createDocument(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/documents/{id}/status")
  @RequiresPermission("clinicalchart:write:chart")
  @Transactional
  fun updateDocumentStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinChartDocumentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinChartDocumentDto> = ApiResponse.ok(service.updateDocumentStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/discharge-checklist")
  @RequiresPermission("clinicalchart:read:chart")
  @Transactional(readOnly = true)
  fun dischargeChecklist(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinChartDischargeChecklistDto>> =
    ApiResponse.ok(service.dischargeChecklist(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/discharge-checklist")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalchart:write:chart")
  @Transactional
  fun createChecklistItem(
    @RequestBody req: ClinChartDischargeChecklistRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinChartDischargeChecklistDto> = ApiResponse.ok(service.createChecklistItem(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/discharge-checklist/{id}/status")
  @RequiresPermission("clinicalchart:write:chart")
  @Transactional
  fun updateChecklistStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinChartDischargeChecklistStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinChartDischargeChecklistDto> = ApiResponse.ok(service.updateChecklistStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/referral-letters")
  @RequiresPermission("clinicalchart:read:chart")
  @Transactional(readOnly = true)
  fun referralLetters(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinChartReferralLetterDto>> = ApiResponse.ok(service.referralLetters(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/referral-letters")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("clinicalchart:write:chart")
  @Transactional
  fun createReferralLetter(
    @RequestBody req: ClinChartReferralLetterRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinChartReferralLetterDto> = ApiResponse.ok(service.createReferralLetter(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/referral-letters/{id}/status")
  @RequiresPermission("clinicalchart:write:chart")
  @Transactional
  fun updateReferralStatus(
    @PathVariable id: UUID,
    @RequestBody req: ClinChartReferralLetterStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ClinChartReferralLetterDto> = ApiResponse.ok(service.updateReferralStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/patient/{patientId}/timeline")
  @RequiresPermission("clinicalchart:read:chart")
  @Transactional(readOnly = true)
  fun timeline(
    @PathVariable patientId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ClinChartTimelineItemDto>> = ApiResponse.ok(service.timeline(tenantResolver.pinOrDefault(principal, null), patientId))

  @GetMapping("/summary")
  @RequiresPermission("clinicalchart:read:chart")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
