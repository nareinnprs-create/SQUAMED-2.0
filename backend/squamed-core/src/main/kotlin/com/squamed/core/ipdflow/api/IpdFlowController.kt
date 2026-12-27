package com.squamed.core.ipdflow.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.ipdflow.service.IpdFlowService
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
@RequestMapping("/api/v1/ipd-flow")
class IpdFlowController(
  private val service: IpdFlowService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/cases")
  @RequiresPermission("ipdflow:read:ipd")
  @Transactional(readOnly = true)
  fun cases(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<IpdFlowCaseDto>> = ApiResponse.ok(service.cases(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/cases")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("ipdflow:write:ipd")
  @Transactional
  fun createCase(
    @RequestBody req: IpdFlowCaseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IpdFlowCaseDto> = ApiResponse.ok(service.createCase(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/cases/{id}/status")
  @RequiresPermission("ipdflow:write:ipd")
  @Transactional
  fun updateCaseStatus(
    @PathVariable id: UUID,
    @RequestBody req: IpdFlowCaseStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IpdFlowCaseDto> = ApiResponse.ok(service.updateCaseStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/nursing-tasks")
  @RequiresPermission("ipdflow:read:ipd")
  @Transactional(readOnly = true)
  fun nursingTasks(
    @RequestParam(name = "caseId", required = false) caseId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<IpdFlowNursingTaskDto>> = ApiResponse.ok(service.nursingTasks(tenantResolver.pinOrDefault(principal, null), caseId, status))

  @PostMapping("/nursing-tasks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("ipdflow:write:ipd")
  @Transactional
  fun createNursingTask(
    @RequestBody req: IpdFlowNursingTaskRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IpdFlowNursingTaskDto> = ApiResponse.ok(service.createNursingTask(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/nursing-tasks/{id}/status")
  @RequiresPermission("ipdflow:write:ipd")
  @Transactional
  fun updateNursingTaskStatus(
    @PathVariable id: UUID,
    @RequestBody req: IpdFlowNursingTaskStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IpdFlowNursingTaskDto> = ApiResponse.ok(service.updateNursingTaskStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/emar")
  @RequiresPermission("ipdflow:read:ipd")
  @Transactional(readOnly = true)
  fun emarDoses(
    @RequestParam(name = "caseId", required = false) caseId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<IpdFlowEmarDoseDto>> = ApiResponse.ok(service.emarDoses(tenantResolver.pinOrDefault(principal, null), caseId, status))

  @PostMapping("/emar")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("ipdflow:write:ipd")
  @Transactional
  fun createEmarDose(
    @RequestBody req: IpdFlowEmarDoseRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IpdFlowEmarDoseDto> = ApiResponse.ok(service.createEmarDose(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/emar/{id}/status")
  @RequiresPermission("ipdflow:write:ipd")
  @Transactional
  fun updateEmarStatus(
    @PathVariable id: UUID,
    @RequestBody req: IpdFlowEmarStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IpdFlowEmarDoseDto> = ApiResponse.ok(service.updateEmarStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/discharge")
  @RequiresPermission("ipdflow:read:ipd")
  @Transactional(readOnly = true)
  fun discharges(
    @RequestParam(name = "caseId", required = false) caseId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<IpdFlowDischargeDto>> = ApiResponse.ok(service.discharges(tenantResolver.pinOrDefault(principal, null), caseId, status))

  @PostMapping("/discharge")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("ipdflow:write:ipd")
  @Transactional
  fun createDischarge(
    @RequestBody req: IpdFlowDischargeRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IpdFlowDischargeDto> = ApiResponse.ok(service.createDischarge(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/discharge/{id}/status")
  @RequiresPermission("ipdflow:discharge:case")
  @Transactional
  fun updateDischargeStatus(
    @PathVariable id: UUID,
    @RequestBody req: IpdFlowDischargeStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IpdFlowDischargeDto> = ApiResponse.ok(service.updateDischargeStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/transfers")
  @RequiresPermission("ipdflow:read:ipd")
  @Transactional(readOnly = true)
  fun transfers(
    @RequestParam(name = "caseId", required = false) caseId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<IpdFlowTransferDto>> = ApiResponse.ok(service.transfers(tenantResolver.pinOrDefault(principal, null), caseId, status))

  @PostMapping("/transfers")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("ipdflow:write:ipd")
  @Transactional
  fun createTransfer(
    @RequestBody req: IpdFlowTransferRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IpdFlowTransferDto> = ApiResponse.ok(service.createTransfer(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/transfers/{id}/status")
  @RequiresPermission("ipdflow:write:ipd")
  @Transactional
  fun updateTransferStatus(
    @PathVariable id: UUID,
    @RequestBody req: IpdFlowTransferStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IpdFlowTransferDto> = ApiResponse.ok(service.updateTransferStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/round-notes")
  @RequiresPermission("ipdflow:read:ipd")
  @Transactional(readOnly = true)
  fun roundNotes(
    @RequestParam(name = "caseId", required = false) caseId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<IpdFlowRoundNoteDto>> = ApiResponse.ok(service.roundNotes(tenantResolver.pinOrDefault(principal, null), caseId))

  @PostMapping("/round-notes")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("ipdflow:write:ipd")
  @Transactional
  fun createRoundNote(
    @RequestBody req: IpdFlowRoundNoteRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IpdFlowRoundNoteDto> = ApiResponse.ok(service.createRoundNote(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("ipdflow:read:ipd")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
