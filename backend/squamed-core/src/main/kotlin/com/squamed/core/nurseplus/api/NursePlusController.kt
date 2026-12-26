package com.squamed.core.nurseplus.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.nurseplus.service.NursePlusService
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
@RequestMapping("/api/v1/nursing-plus")
class NursePlusController(
  private val service: NursePlusService,
  private val tenantResolver: TenantResolver,
) {
  // --- Shift census ---------------------------------------------------------
  @GetMapping("/census")
  @RequiresPermission("nurseplus:read:ward")
  @Transactional(readOnly = true)
  fun census(
    @RequestParam(name = "ward", required = false) ward: String?,
    @RequestParam(name = "shift", required = false) shift: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate?,
    @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NursePlusShiftCensusDto>> = ApiResponse.ok(service.census(tenantResolver.pinOrDefault(principal, null), ward, shift, status, from, to))

  @PostMapping("/census")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("nurseplus:manage:census")
  @Transactional
  fun createCensus(
    @RequestBody req: NursePlusShiftCensusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NursePlusShiftCensusDto> = ApiResponse.ok(service.createCensus(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/census/{id}/status")
  @RequiresPermission("nurseplus:manage:census")
  @Transactional
  fun updateCensusStatus(
    @PathVariable id: UUID,
    @RequestBody req: NursePlusShiftCensusStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NursePlusShiftCensusDto> = ApiResponse.ok(service.updateCensusStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Nursing tasks --------------------------------------------------------
  @GetMapping("/tasks")
  @RequiresPermission("nurseplus:read:ward")
  @Transactional(readOnly = true)
  fun tasks(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "ward", required = false) ward: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "priority", required = false) priority: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NursePlusNursingTaskDto>> = ApiResponse.ok(service.tasks(tenantResolver.pinOrDefault(principal, null), patientId, ward, status, priority))

  @PostMapping("/tasks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("nurseplus:write:ward")
  @Transactional
  fun createTask(
    @RequestBody req: NursePlusNursingTaskRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NursePlusNursingTaskDto> = ApiResponse.ok(service.createTask(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/tasks/{id}/status")
  @RequiresPermission("nurseplus:write:ward")
  @Transactional
  fun updateTaskStatus(
    @PathVariable id: UUID,
    @RequestBody req: NursePlusNursingTaskStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NursePlusNursingTaskDto> = ApiResponse.ok(service.updateTaskStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Patient assignments --------------------------------------------------
  @GetMapping("/assignments")
  @RequiresPermission("nurseplus:read:ward")
  @Transactional(readOnly = true)
  fun assignments(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "ward", required = false) ward: String?,
    @RequestParam(name = "shift", required = false) shift: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NursePlusPatientAssignmentDto>> =
    ApiResponse.ok(service.assignments(tenantResolver.pinOrDefault(principal, null), patientId, ward, shift, status))

  @PostMapping("/assignments")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("nurseplus:write:ward")
  @Transactional
  fun createAssignment(
    @RequestBody req: NursePlusPatientAssignmentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NursePlusPatientAssignmentDto> = ApiResponse.ok(service.createAssignment(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/assignments/{id}/status")
  @RequiresPermission("nurseplus:write:ward")
  @Transactional
  fun updateAssignmentStatus(
    @PathVariable id: UUID,
    @RequestBody req: NursePlusPatientAssignmentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NursePlusPatientAssignmentDto> = ApiResponse.ok(service.updateAssignmentStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Acuity ---------------------------------------------------------------
  @GetMapping("/acuity")
  @RequiresPermission("nurseplus:read:ward")
  @Transactional(readOnly = true)
  fun acuity(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "ward", required = false) ward: String?,
    @RequestParam(name = "level", required = false) level: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NursePlusAcuityScoreDto>> = ApiResponse.ok(service.acuity(tenantResolver.pinOrDefault(principal, null), patientId, ward, level, status))

  @PostMapping("/acuity")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("nurseplus:write:ward")
  @Transactional
  fun createAcuity(
    @RequestBody req: NursePlusAcuityScoreRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NursePlusAcuityScoreDto> = ApiResponse.ok(service.createAcuity(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/acuity/{id}/status")
  @RequiresPermission("nurseplus:write:ward")
  @Transactional
  fun updateAcuityStatus(
    @PathVariable id: UUID,
    @RequestBody req: NursePlusAcuityScoreStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NursePlusAcuityScoreDto> = ApiResponse.ok(service.updateAcuityStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Handovers ------------------------------------------------------------
  @GetMapping("/handovers")
  @RequiresPermission("nurseplus:read:ward")
  @Transactional(readOnly = true)
  fun handovers(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "ward", required = false) ward: String?,
    @RequestParam(name = "shift", required = false) shift: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NursePlusHandoverItemDto>> =
    ApiResponse.ok(service.handovers(tenantResolver.pinOrDefault(principal, null), patientId, ward, shift, status))

  @PostMapping("/handovers")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("nurseplus:write:ward")
  @Transactional
  fun createHandover(
    @RequestBody req: NursePlusHandoverItemRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NursePlusHandoverItemDto> = ApiResponse.ok(service.createHandover(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/handovers/{id}/status")
  @RequiresPermission("nurseplus:write:ward")
  @Transactional
  fun updateHandoverStatus(
    @PathVariable id: UUID,
    @RequestBody req: NursePlusHandoverItemStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NursePlusHandoverItemDto> = ApiResponse.ok(service.updateHandoverStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Bed turnover ---------------------------------------------------------
  @GetMapping("/bed-turnover")
  @RequiresPermission("nurseplus:read:ward")
  @Transactional(readOnly = true)
  fun bedTurnover(
    @RequestParam(name = "ward", required = false) ward: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NursePlusBedTurnoverTaskDto>> = ApiResponse.ok(service.bedTurnover(tenantResolver.pinOrDefault(principal, null), ward, status))

  @PostMapping("/bed-turnover")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("nurseplus:write:ward")
  @Transactional
  fun createBedTurnover(
    @RequestBody req: NursePlusBedTurnoverTaskRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NursePlusBedTurnoverTaskDto> = ApiResponse.ok(service.createBedTurnover(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/bed-turnover/{id}/status")
  @RequiresPermission("nurseplus:write:ward")
  @Transactional
  fun updateBedTurnoverStatus(
    @PathVariable id: UUID,
    @RequestBody req: NursePlusBedTurnoverTaskStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NursePlusBedTurnoverTaskDto> = ApiResponse.ok(service.updateBedTurnoverStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Quality checks -------------------------------------------------------
  @GetMapping("/quality-checks")
  @RequiresPermission("nurseplus:read:ward")
  @Transactional(readOnly = true)
  fun qualityChecks(
    @RequestParam(name = "ward", required = false) ward: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<NursePlusNursingQualityCheckDto>> = ApiResponse.ok(service.qualityChecks(tenantResolver.pinOrDefault(principal, null), ward, status))

  @PostMapping("/quality-checks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("nurseplus:write:ward")
  @Transactional
  fun createQualityCheck(
    @RequestBody req: NursePlusNursingQualityCheckRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NursePlusNursingQualityCheckDto> = ApiResponse.ok(service.createQualityCheck(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/quality-checks/{id}/status")
  @RequiresPermission("nurseplus:write:ward")
  @Transactional
  fun updateQualityCheckStatus(
    @PathVariable id: UUID,
    @RequestBody req: NursePlusNursingQualityCheckStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<NursePlusNursingQualityCheckDto> = ApiResponse.ok(service.updateQualityCheckStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("nurseplus:read:ward")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
