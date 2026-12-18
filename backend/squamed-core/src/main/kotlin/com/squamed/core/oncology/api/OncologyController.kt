package com.squamed.core.oncology.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.oncology.service.OncologyService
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
@RequestMapping("/api/v1/oncology")
class OncologyController(
  private val oncologyService: OncologyService,
  private val tenantResolver: TenantResolver,
) {
  // -- diagnosis / staging --

  @PostMapping("/diagnoses")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncology:write:oncology")
  @Transactional
  fun createDiagnosis(
    @RequestBody dto: DiagnosisCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DiagnosisView> =
    ApiResponse.ok(oncologyService.createDiagnosis(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/diagnoses")
  @RequiresPermission("oncology:read:oncology")
  @Transactional(readOnly = true)
  fun listDiagnoses(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DiagnosisView>> = ApiResponse.ok(oncologyService.listDiagnoses(patientId, status, tenantResolver.pin(principal, hospitalId)))

  @GetMapping("/diagnoses/{id}")
  @RequiresPermission("oncology:read:oncology")
  @Transactional(readOnly = true)
  fun getDiagnosis(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DiagnosisView> = ApiResponse.ok(oncologyService.getDiagnosis(id, principal.hospitalId))

  @PatchMapping("/diagnoses/{id}")
  @RequiresPermission("oncology:write:oncology")
  @Transactional
  fun updateDiagnosis(
    @PathVariable id: UUID,
    @RequestBody dto: DiagnosisUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DiagnosisView> = ApiResponse.ok(oncologyService.updateDiagnosis(id, dto, principal.userId, principal.hospitalId))

  // -- chemotherapy orders --

  @PostMapping("/orders")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncology:write:oncology")
  @Transactional
  fun createOrder(
    @RequestBody dto: ChemoOrderCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChemoOrderView> =
    ApiResponse.ok(oncologyService.createOrder(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/orders")
  @RequiresPermission("oncology:read:oncology")
  @Transactional(readOnly = true)
  fun listOrders(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "diagnosisId", required = false) diagnosisId: UUID?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ChemoOrderView>> = ApiResponse.ok(oncologyService.listOrders(patientId, status, diagnosisId, tenantResolver.pin(principal, hospitalId)))

  @GetMapping("/orders/{id}")
  @RequiresPermission("oncology:read:oncology")
  @Transactional(readOnly = true)
  fun getOrder(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChemoOrderView> = ApiResponse.ok(oncologyService.getOrder(id, principal.hospitalId))

  @PatchMapping("/orders/{id}/status")
  @RequiresPermission("oncology:write:oncology")
  @Transactional
  fun updateOrderStatus(
    @PathVariable id: UUID,
    @RequestBody dto: ChemoOrderStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChemoOrderView> = ApiResponse.ok(oncologyService.updateOrderStatus(id, dto, principal.userId, principal.hospitalId))

  @PostMapping("/orders/{id}/next-cycle")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncology:write:oncology")
  @Transactional
  fun nextCycle(
    @PathVariable id: UUID,
    @RequestBody(required = false) dto: NextCycleDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChemoOrderView> = ApiResponse.ok(oncologyService.nextCycle(id, dto ?: NextCycleDto(), principal.userId, principal.hospitalId))

  // -- pre-chemo checklist --

  @GetMapping("/orders/{id}/checklist")
  @RequiresPermission("oncology:read:oncology")
  @Transactional(readOnly = true)
  fun getChecklist(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ChecklistItemView>> = ApiResponse.ok(oncologyService.getChecklist(id, principal.hospitalId))

  @PostMapping("/orders/{id}/checklist/seed")
  @RequiresPermission("oncology:write:oncology")
  @Transactional
  fun seedChecklist(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ChecklistItemView>> = ApiResponse.ok(oncologyService.seedChecklist(id, principal.userId, principal.hospitalId))

  @PatchMapping("/orders/{id}/checklist/{itemId}/check")
  @RequiresPermission("oncology:write:oncology")
  @Transactional
  fun checkChecklistItem(
    @PathVariable id: UUID,
    @PathVariable itemId: UUID,
    @RequestBody(required = false) dto: ChecklistCheckDto?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ChecklistItemView> =
    ApiResponse.ok(oncologyService.checkChecklistItem(id, itemId, dto ?: ChecklistCheckDto(), principal.userId, principal.hospitalId))

  // -- day-care admission / chair-bed assignment --

  @PostMapping("/daycare/admissions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncology:write:oncology")
  @Transactional
  fun createDaycareAdmission(
    @RequestBody dto: DaycareAdmissionCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DaycareAdmissionView> =
    ApiResponse.ok(
      oncologyService.createDaycareAdmission(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId),
    )

  @GetMapping("/daycare/admissions")
  @RequiresPermission("oncology:read:oncology")
  @Transactional(readOnly = true)
  fun listDaycareAdmissions(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DaycareAdmissionView>> =
    ApiResponse.ok(oncologyService.listDaycareAdmissions(status, patientId, tenantResolver.pin(principal, hospitalId)))

  @PatchMapping("/daycare/admissions/{id}/assign")
  @RequiresPermission("oncology:write:oncology")
  @Transactional
  fun assignDaycareResource(
    @PathVariable id: UUID,
    @RequestBody dto: DaycareAssignDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DaycareAdmissionView> = ApiResponse.ok(oncologyService.assignDaycareResource(id, dto, principal.userId, principal.hospitalId))

  @PatchMapping("/daycare/admissions/{id}/status")
  @RequiresPermission("oncology:write:oncology")
  @Transactional
  fun updateDaycareStatus(
    @PathVariable id: UUID,
    @RequestBody dto: DaycareStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DaycareAdmissionView> = ApiResponse.ok(oncologyService.updateDaycareStatus(id, dto, principal.userId, principal.hospitalId))

  // -- infusion administration record --

  @PostMapping("/infusions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncology:write:oncology")
  @Transactional
  fun startInfusion(
    @RequestBody dto: InfusionCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InfusionView> =
    ApiResponse.ok(oncologyService.startInfusion(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/infusions")
  @RequiresPermission("oncology:read:oncology")
  @Transactional(readOnly = true)
  fun listInfusions(
    @RequestParam(name = "orderId", required = false) orderId: UUID?,
    @RequestParam(name = "admissionId", required = false) admissionId: UUID?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InfusionView>> = ApiResponse.ok(oncologyService.listInfusions(orderId, admissionId, patientId, tenantResolver.pin(principal, hospitalId)))

  @PatchMapping("/infusions/{id}")
  @RequiresPermission("oncology:write:oncology")
  @Transactional
  fun updateInfusion(
    @PathVariable id: UUID,
    @RequestBody dto: InfusionUpdateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InfusionView> = ApiResponse.ok(oncologyService.updateInfusion(id, dto, principal.userId, principal.hospitalId))

  // -- supportive medications --

  @PostMapping("/supportive-meds")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncology:write:oncology")
  @Transactional
  fun createSupportiveMed(
    @RequestBody dto: SupportiveMedCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SupportiveMedView> =
    ApiResponse.ok(oncologyService.createSupportiveMed(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/supportive-meds")
  @RequiresPermission("oncology:read:oncology")
  @Transactional(readOnly = true)
  fun listSupportiveMeds(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "orderId", required = false) orderId: UUID?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SupportiveMedView>> = ApiResponse.ok(oncologyService.listSupportiveMeds(patientId, orderId, tenantResolver.pin(principal, hospitalId)))

  @PatchMapping("/supportive-meds/{id}/administer")
  @RequiresPermission("oncology:write:oncology")
  @Transactional
  fun administerSupportiveMed(
    @PathVariable id: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SupportiveMedView> = ApiResponse.ok(oncologyService.administerSupportiveMed(id, principal.userId, principal.hospitalId))

  // -- follow-up --

  @PostMapping("/follow-ups")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("oncology:write:oncology")
  @Transactional
  fun createFollowUp(
    @RequestBody dto: FollowUpCreateDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FollowUpView> =
    ApiResponse.ok(oncologyService.createFollowUp(dto.copy(hospitalId = tenantResolver.pin(principal, dto.hospitalId)), principal.userId))

  @GetMapping("/follow-ups")
  @RequiresPermission("oncology:read:oncology")
  @Transactional(readOnly = true)
  fun listFollowUps(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FollowUpView>> = ApiResponse.ok(oncologyService.listFollowUps(patientId, status, tenantResolver.pin(principal, hospitalId)))

  @PatchMapping("/follow-ups/{id}/status")
  @RequiresPermission("oncology:write:oncology")
  @Transactional
  fun updateFollowUpStatus(
    @PathVariable id: UUID,
    @RequestBody dto: FollowUpStatusDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FollowUpView> = ApiResponse.ok(oncologyService.updateFollowUpStatus(id, dto, principal.userId, principal.hospitalId))
}
