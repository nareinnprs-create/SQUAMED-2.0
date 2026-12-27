package com.squamed.core.labflow.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.labflow.service.LabFlowService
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
@RequestMapping("/api/v1/lab-flow")
class LabFlowController(
  private val service: LabFlowService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/rounds")
  @RequiresPermission("labflow:read:lab")
  @Transactional(readOnly = true)
  fun rounds(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "roundDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) roundDate: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LabFlowRoundDto>> = ApiResponse.ok(service.rounds(tenantResolver.pinOrDefault(principal, null), status, roundDate))

  @PostMapping("/rounds")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("labflow:write:lab")
  @Transactional
  fun createRound(
    @RequestBody req: LabFlowRoundRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LabFlowRoundDto> = ApiResponse.ok(service.createRound(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/rounds/{id}/status")
  @RequiresPermission("labflow:write:lab")
  @Transactional
  fun updateRoundStatus(
    @PathVariable id: UUID,
    @RequestBody req: LabFlowStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LabFlowRoundDto> = ApiResponse.ok(service.updateRoundStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/collection-tasks")
  @RequiresPermission("labflow:read:lab")
  @Transactional(readOnly = true)
  fun tasks(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "roundId", required = false) roundId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LabFlowTaskDto>> = ApiResponse.ok(service.tasks(tenantResolver.pinOrDefault(principal, null), status, roundId))

  @PostMapping("/collection-tasks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("labflow:write:lab")
  @Transactional
  fun createTask(
    @RequestBody req: LabFlowTaskRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LabFlowTaskDto> = ApiResponse.ok(service.createTask(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/collection-tasks/{id}/status")
  @RequiresPermission("labflow:write:lab")
  @Transactional
  fun updateTaskStatus(
    @PathVariable id: UUID,
    @RequestBody req: LabFlowStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LabFlowTaskDto> = ApiResponse.ok(service.updateTaskStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/accessions")
  @RequiresPermission("labflow:read:lab")
  @Transactional(readOnly = true)
  fun accessions(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LabFlowAccessionDto>> = ApiResponse.ok(service.accessions(tenantResolver.pinOrDefault(principal, null), status, patientId))

  @PostMapping("/accessions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("labflow:write:lab")
  @Transactional
  fun createAccession(
    @RequestBody req: LabFlowAccessionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LabFlowAccessionDto> = ApiResponse.ok(service.createAccession(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/accessions/{id}/status")
  @RequiresPermission("labflow:write:lab")
  @Transactional
  fun updateAccessionStatus(
    @PathVariable id: UUID,
    @RequestBody req: LabFlowStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LabFlowAccessionDto> = ApiResponse.ok(service.updateAccessionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/results")
  @RequiresPermission("labflow:read:lab")
  @Transactional(readOnly = true)
  fun results(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "flag", required = false) flag: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LabFlowResultDto>> = ApiResponse.ok(service.results(tenantResolver.pinOrDefault(principal, null), status, patientId, flag))

  @PostMapping("/results")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("labflow:write:lab")
  @Transactional
  fun createResult(
    @RequestBody req: LabFlowResultRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LabFlowResultDto> = ApiResponse.ok(service.createResult(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/results/{id}/status")
  @RequiresPermission("labflow:write:lab")
  @Transactional
  fun updateResultStatus(
    @PathVariable id: UUID,
    @RequestBody req: LabFlowStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LabFlowResultDto> = ApiResponse.ok(service.updateResultStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/critical-callbacks")
  @RequiresPermission("labflow:read:lab")
  @Transactional(readOnly = true)
  fun callbacks(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LabFlowCallbackDto>> = ApiResponse.ok(service.callbacks(tenantResolver.pinOrDefault(principal, null), status, patientId))

  @PostMapping("/critical-callbacks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("labflow:write:lab")
  @Transactional
  fun createCallback(
    @RequestBody req: LabFlowCallbackRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LabFlowCallbackDto> = ApiResponse.ok(service.createCallback(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/critical-callbacks/{id}/status")
  @RequiresPermission("labflow:write:lab")
  @Transactional
  fun updateCallbackStatus(
    @PathVariable id: UUID,
    @RequestBody req: LabFlowStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LabFlowCallbackDto> = ApiResponse.ok(service.updateCallbackStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/reports")
  @RequiresPermission("labflow:read:lab")
  @Transactional(readOnly = true)
  fun reports(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LabFlowReportDto>> = ApiResponse.ok(service.reports(tenantResolver.pinOrDefault(principal, null), status, patientId))

  @PostMapping("/reports")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("labflow:write:lab")
  @Transactional
  fun createReport(
    @RequestBody req: LabFlowReportRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LabFlowReportDto> = ApiResponse.ok(service.createReport(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/reports/{id}/status")
  @RequiresPermission("labflow:release:report")
  @Transactional
  fun updateReportStatus(
    @PathVariable id: UUID,
    @RequestBody req: LabFlowStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LabFlowReportDto> = ApiResponse.ok(service.updateReportStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("labflow:read:lab")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
