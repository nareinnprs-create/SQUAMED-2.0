package com.squamed.core.imagingops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.imagingops.service.ImagingOpsService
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
@RequestMapping("/api/v1/imaging-ops")
class ImagingOpsController(
  private val service: ImagingOpsService,
  private val tenantResolver: TenantResolver,
) {
  // --- PACS connections ----------------------------------------------------
  @GetMapping("/pacs-connections")
  @RequiresPermission("imagingops:read:imaging")
  @Transactional(readOnly = true)
  fun pacsConnections(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ImagingOpsPacsConnectionDto>> = ApiResponse.ok(service.pacsConnections(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/pacs-connections")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("imagingops:manage:dicom")
  @Transactional
  fun createPacsConnection(
    @RequestBody req: ImagingOpsPacsConnectionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImagingOpsPacsConnectionDto> = ApiResponse.ok(service.createPacsConnection(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/pacs-connections/{id}/status")
  @RequiresPermission("imagingops:manage:dicom")
  @Transactional
  fun updatePacsStatus(
    @PathVariable id: UUID,
    @RequestBody req: ImagingOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImagingOpsPacsConnectionDto> = ApiResponse.ok(service.updatePacsStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- RIS worklist --------------------------------------------------------
  @GetMapping("/ris-worklist")
  @RequiresPermission("imagingops:read:imaging")
  @Transactional(readOnly = true)
  fun risWorklist(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ImagingOpsRisWorklistItemDto>> = ApiResponse.ok(service.risWorklist(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/ris-worklist")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("imagingops:write:imaging")
  @Transactional
  fun createRisWorklistItem(
    @RequestBody req: ImagingOpsRisWorklistItemRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImagingOpsRisWorklistItemDto> = ApiResponse.ok(service.createRisWorklistItem(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/ris-worklist/{id}/status")
  @RequiresPermission("imagingops:write:imaging")
  @Transactional
  fun updateRisWorklistStatus(
    @PathVariable id: UUID,
    @RequestBody req: ImagingOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImagingOpsRisWorklistItemDto> = ApiResponse.ok(service.updateRisWorklistStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- DICOM viewer sessions -----------------------------------------------
  @GetMapping("/viewer-sessions")
  @RequiresPermission("imagingops:read:imaging")
  @Transactional(readOnly = true)
  fun viewerSessions(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ImagingOpsDicomViewerSessionDto>> =
    ApiResponse.ok(service.viewerSessions(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/viewer-sessions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("imagingops:write:imaging")
  @Transactional
  fun createViewerSession(
    @RequestBody req: ImagingOpsDicomViewerSessionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImagingOpsDicomViewerSessionDto> = ApiResponse.ok(service.createViewerSession(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/viewer-sessions/{id}/status")
  @RequiresPermission("imagingops:write:imaging")
  @Transactional
  fun updateViewerSessionStatus(
    @PathVariable id: UUID,
    @RequestBody req: ImagingOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImagingOpsDicomViewerSessionDto> = ApiResponse.ok(service.updateViewerSessionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Radiology reports ---------------------------------------------------
  @GetMapping("/reports")
  @RequiresPermission("imagingops:read:imaging")
  @Transactional(readOnly = true)
  fun reports(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ImagingOpsRadiologyReportDto>> = ApiResponse.ok(service.reports(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/reports")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("imagingops:write:imaging")
  @Transactional
  fun createReport(
    @RequestBody req: ImagingOpsRadiologyReportRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImagingOpsRadiologyReportDto> = ApiResponse.ok(service.createReport(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/reports/{id}/status")
  @RequiresPermission("imagingops:write:imaging")
  @Transactional
  fun updateReportStatus(
    @PathVariable id: UUID,
    @RequestBody req: ImagingOpsRadiologyReportStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImagingOpsRadiologyReportDto> = ApiResponse.ok(service.updateReportStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Teleradiology -------------------------------------------------------
  @GetMapping("/teleradiology")
  @RequiresPermission("imagingops:read:imaging")
  @Transactional(readOnly = true)
  fun teleradiology(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ImagingOpsTeleradiologyConsultDto>> =
    ApiResponse.ok(service.teleradiology(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/teleradiology")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("imagingops:write:imaging")
  @Transactional
  fun createTeleradiologyConsult(
    @RequestBody req: ImagingOpsTeleradiologyConsultRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImagingOpsTeleradiologyConsultDto> = ApiResponse.ok(service.createTeleradiologyConsult(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/teleradiology/{id}/status")
  @RequiresPermission("imagingops:write:imaging")
  @Transactional
  fun updateTeleradiologyStatus(
    @PathVariable id: UUID,
    @RequestBody req: ImagingOpsTeleradiologyStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImagingOpsTeleradiologyConsultDto> = ApiResponse.ok(service.updateTeleradiologyStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Dose records --------------------------------------------------------
  @GetMapping("/dose-records")
  @RequiresPermission("imagingops:read:imaging")
  @Transactional(readOnly = true)
  fun doseRecords(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ImagingOpsDoseRecordDto>> = ApiResponse.ok(service.doseRecords(tenantResolver.pinOrDefault(principal, null), patientId))

  @PostMapping("/dose-records")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("imagingops:write:imaging")
  @Transactional
  fun createDoseRecord(
    @RequestBody req: ImagingOpsDoseRecordRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImagingOpsDoseRecordDto> = ApiResponse.ok(service.createDoseRecord(tenantResolver.pinOrDefault(principal, null), req))

  // --- Contrast consents ---------------------------------------------------
  @GetMapping("/contrast-consents")
  @RequiresPermission("imagingops:read:imaging")
  @Transactional(readOnly = true)
  fun contrastConsents(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ImagingOpsContrastConsentDto>> = ApiResponse.ok(service.contrastConsents(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/contrast-consents")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("imagingops:write:imaging")
  @Transactional
  fun createContrastConsent(
    @RequestBody req: ImagingOpsContrastConsentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImagingOpsContrastConsentDto> = ApiResponse.ok(service.createContrastConsent(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/contrast-consents/{id}/status")
  @RequiresPermission("imagingops:write:imaging")
  @Transactional
  fun updateContrastConsentStatus(
    @PathVariable id: UUID,
    @RequestBody req: ImagingOpsContrastConsentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImagingOpsContrastConsentDto> = ApiResponse.ok(service.updateContrastConsentStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- AI routes -----------------------------------------------------------
  @GetMapping("/ai-routes")
  @RequiresPermission("imagingops:read:imaging")
  @Transactional(readOnly = true)
  fun aiRoutes(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ImagingOpsAiRouteDto>> = ApiResponse.ok(service.aiRoutes(tenantResolver.pinOrDefault(principal, null), patientId, status))

  @PostMapping("/ai-routes")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("imagingops:write:imaging")
  @Transactional
  fun createAiRoute(
    @RequestBody req: ImagingOpsAiRouteRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImagingOpsAiRouteDto> = ApiResponse.ok(service.createAiRoute(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/ai-routes/{id}/status")
  @RequiresPermission("imagingops:write:imaging")
  @Transactional
  fun updateAiRouteStatus(
    @PathVariable id: UUID,
    @RequestBody req: ImagingOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ImagingOpsAiRouteDto> = ApiResponse.ok(service.updateAiRouteStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("imagingops:read:imaging")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
