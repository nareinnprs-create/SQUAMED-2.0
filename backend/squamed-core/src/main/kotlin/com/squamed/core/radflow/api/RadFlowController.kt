package com.squamed.core.radflow.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.radflow.service.RadFlowService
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
@RequestMapping("/api/v1/radiology-flow")
class RadFlowController(
  private val service: RadFlowService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/worklist")
  @RequiresPermission("radflow:read:rad")
  @Transactional(readOnly = true)
  fun worklist(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "modality", required = false) modality: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RadFlowWorklistDto>> = ApiResponse.ok(service.worklist(tenantResolver.pinOrDefault(principal, null), patientId, status, modality))

  @PostMapping("/worklist")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("radflow:write:rad")
  @Transactional
  fun createWorklist(
    @RequestBody req: RadFlowWorklistRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RadFlowWorklistDto> = ApiResponse.ok(service.createWorklist(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/worklist/{id}/status")
  @RequiresPermission("radflow:write:rad")
  @Transactional
  fun updateWorklistStatus(
    @PathVariable id: UUID,
    @RequestBody req: RadFlowWorklistStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RadFlowWorklistDto> = ApiResponse.ok(service.updateWorklistStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/acquisitions")
  @RequiresPermission("radflow:read:rad")
  @Transactional(readOnly = true)
  fun acquisitions(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "worklistId", required = false) worklistId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RadFlowAcquisitionDto>> = ApiResponse.ok(service.acquisitions(tenantResolver.pinOrDefault(principal, null), status, worklistId))

  @PostMapping("/acquisitions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("radflow:write:rad")
  @Transactional
  fun createAcquisition(
    @RequestBody req: RadFlowAcquisitionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RadFlowAcquisitionDto> = ApiResponse.ok(service.createAcquisition(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/acquisitions/{id}/status")
  @RequiresPermission("radflow:write:rad")
  @Transactional
  fun updateAcquisitionStatus(
    @PathVariable id: UUID,
    @RequestBody req: RadFlowAcquisitionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RadFlowAcquisitionDto> = ApiResponse.ok(service.updateAcquisitionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/reading-sessions")
  @RequiresPermission("radflow:read:rad")
  @Transactional(readOnly = true)
  fun readingSessions(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "worklistId", required = false) worklistId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RadFlowReadingSessionDto>> = ApiResponse.ok(service.readingSessions(tenantResolver.pinOrDefault(principal, null), status, worklistId))

  @PostMapping("/reading-sessions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("radflow:write:rad")
  @Transactional
  fun createReadingSession(
    @RequestBody req: RadFlowReadingSessionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RadFlowReadingSessionDto> = ApiResponse.ok(service.createReadingSession(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/reading-sessions/{id}/status")
  @RequiresPermission("radflow:write:rad")
  @Transactional
  fun updateReadingSessionStatus(
    @PathVariable id: UUID,
    @RequestBody req: RadFlowReadingSessionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RadFlowReadingSessionDto> = ApiResponse.ok(service.updateReadingSessionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/reports")
  @RequiresPermission("radflow:read:rad")
  @Transactional(readOnly = true)
  fun reports(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "worklistId", required = false) worklistId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RadFlowReportDto>> = ApiResponse.ok(service.reports(tenantResolver.pinOrDefault(principal, null), status, worklistId))

  @PostMapping("/reports")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("radflow:write:rad")
  @Transactional
  fun createReport(
    @RequestBody req: RadFlowReportRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RadFlowReportDto> = ApiResponse.ok(service.createReport(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/reports/{id}/status")
  @RequiresPermission("radflow:sign:report")
  @Transactional
  fun updateReportStatus(
    @PathVariable id: UUID,
    @RequestBody req: RadFlowReportStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RadFlowReportDto> = ApiResponse.ok(service.updateReportStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/dicom-links")
  @RequiresPermission("radflow:read:rad")
  @Transactional(readOnly = true)
  fun dicomLinks(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "worklistId", required = false) worklistId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RadFlowDicomLinkDto>> = ApiResponse.ok(service.dicomLinks(tenantResolver.pinOrDefault(principal, null), status, worklistId))

  @PostMapping("/dicom-links")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("radflow:write:rad")
  @Transactional
  fun createDicomLink(
    @RequestBody req: RadFlowDicomLinkRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RadFlowDicomLinkDto> = ApiResponse.ok(service.createDicomLink(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/dicom-links/{id}/status")
  @RequiresPermission("radflow:write:rad")
  @Transactional
  fun updateDicomLinkStatus(
    @PathVariable id: UUID,
    @RequestBody req: RadFlowDicomLinkStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RadFlowDicomLinkDto> = ApiResponse.ok(service.updateDicomLinkStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/telerad")
  @RequiresPermission("radflow:read:rad")
  @Transactional(readOnly = true)
  fun telerad(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "worklistId", required = false) worklistId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RadFlowTeleradDto>> = ApiResponse.ok(service.telerad(tenantResolver.pinOrDefault(principal, null), status, worklistId))

  @PostMapping("/telerad")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("radflow:write:rad")
  @Transactional
  fun createTelerad(
    @RequestBody req: RadFlowTeleradRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RadFlowTeleradDto> = ApiResponse.ok(service.createTelerad(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/telerad/{id}/status")
  @RequiresPermission("radflow:write:rad")
  @Transactional
  fun updateTeleradStatus(
    @PathVariable id: UUID,
    @RequestBody req: RadFlowTeleradStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RadFlowTeleradDto> = ApiResponse.ok(service.updateTeleradStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("radflow:read:rad")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
