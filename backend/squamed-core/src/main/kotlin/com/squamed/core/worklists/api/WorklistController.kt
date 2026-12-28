package com.squamed.core.worklists.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPermissionEvaluator
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.worklists.service.WorklistService
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/**
 * Role worklists for high-volume counters and clinical desks. Each list rides the owning module's
 * existing read permission; the summary and picker sources use worklist:read:worklist.
 */
@RestController
@RequestMapping("/api/v1/worklists")
class WorklistController(
  private val worklistService: WorklistService,
  private val tenantResolver: TenantResolver,
  private val permissionEvaluator: SquamedPermissionEvaluator,
) {
  private fun hospitalId(principal: SquamedPrincipal): UUID = tenantResolver.pinOrDefault(principal, null)

  @GetMapping("/summary")
  @RequiresPermission("worklist:read:worklist")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WorklistSummaryView> = ApiResponse.ok(worklistService.summary(hospitalId(principal), principal, permissionEvaluator))

  @GetMapping("/doctor-opd")
  @RequiresPermission("encounter:read:encounter")
  @Transactional(readOnly = true)
  fun doctorOpd(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorklistItemView>> =
    ApiResponse.ok(
      worklistService.doctorOpd(
        hospitalId(principal),
        worklistService.doctorIdFor(principal, permissionEvaluator),
      ),
    )

  @GetMapping("/front-desk")
  @RequiresPermission("reception:read:visit")
  @Transactional(readOnly = true)
  fun frontDesk(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorklistItemView>> = ApiResponse.ok(worklistService.frontDesk(hospitalId(principal)))

  @GetMapping("/billing")
  @RequiresPermission("billing:read:invoice")
  @Transactional(readOnly = true)
  fun billing(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorklistItemView>> = ApiResponse.ok(worklistService.billing(hospitalId(principal)))

  @GetMapping("/ward-nurse")
  @RequiresPermission("nursing:read:nursing")
  @Transactional(readOnly = true)
  fun wardNurse(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorklistItemView>> = ApiResponse.ok(worklistService.wardNurse(hospitalId(principal)))

  @GetMapping("/ot")
  @RequiresPermission("surgery:read:surgery")
  @Transactional(readOnly = true)
  fun otList(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorklistItemView>> = ApiResponse.ok(worklistService.otList(hospitalId(principal)))

  @GetMapping("/pharmacy")
  @RequiresPermission("pharmacy:read:stock")
  @Transactional(readOnly = true)
  fun pharmacyQueue(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorklistItemView>> = ApiResponse.ok(worklistService.pharmacyQueue(hospitalId(principal)))

  @GetMapping("/insurance")
  @RequiresPermission("insurance:read:claim")
  @Transactional(readOnly = true)
  fun insuranceDesk(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorklistItemView>> = ApiResponse.ok(worklistService.insuranceDesk(hospitalId(principal)))

  @GetMapping("/mrd")
  @RequiresPermission("him:read:coding")
  @Transactional(readOnly = true)
  fun mrdPending(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorklistItemView>> = ApiResponse.ok(worklistService.mrdPending(hospitalId(principal)))

  @GetMapping("/laboratory")
  @RequiresPermission("laboratory:read:lab")
  @Transactional(readOnly = true)
  fun laboratory(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorklistItemView>> = ApiResponse.ok(worklistService.laboratory(hospitalId(principal)))

  @GetMapping("/radiology")
  @RequiresPermission("radiology:read:worklist")
  @Transactional(readOnly = true)
  fun radiology(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WorklistItemView>> = ApiResponse.ok(worklistService.radiology(hospitalId(principal)))

  @GetMapping("/pickers/doctors")
  @RequiresPermission("worklist:read:worklist")
  @Transactional(readOnly = true)
  fun pickerDoctors(
    @RequestParam(name = "query", required = false) query: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PickerOptionView>> = ApiResponse.ok(worklistService.pickerDoctors(hospitalId(principal), query))

  @GetMapping("/pickers/departments")
  @RequiresPermission("worklist:read:worklist")
  @Transactional(readOnly = true)
  fun pickerDepartments(
    @RequestParam(name = "query", required = false) query: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PickerOptionView>> = ApiResponse.ok(worklistService.pickerDepartments(hospitalId(principal), query))

  @GetMapping("/pickers/encounters")
  @RequiresPermission("worklist:read:worklist")
  @Transactional(readOnly = true)
  fun pickerEncounters(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "query", required = false) query: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PickerOptionView>> = ApiResponse.ok(worklistService.pickerEncounters(hospitalId(principal), patientId, query))
}
