package com.squamed.core.dicomview.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.dicomview.service.DicomViewService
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
@RequestMapping("/api/v1/dicom-viewer")
class DicomViewController(
  private val service: DicomViewService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/series")
  @RequiresPermission("dicomview:read:viewer")
  @Transactional(readOnly = true)
  fun series(
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "modality", required = false) modality: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DicomViewSeriesDto>> = ApiResponse.ok(service.series(tenantResolver.pinOrDefault(principal, null), patientId, status, modality))

  @PostMapping("/series")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dicomview:write:viewer")
  @Transactional
  fun createSeries(
    @RequestBody req: DicomViewSeriesRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DicomViewSeriesDto> = ApiResponse.ok(service.createSeries(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/series/{id}/status")
  @RequiresPermission("dicomview:write:viewer")
  @Transactional
  fun updateSeriesStatus(
    @PathVariable id: UUID,
    @RequestBody req: DicomViewStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DicomViewSeriesDto> = ApiResponse.ok(service.updateSeriesStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/instances")
  @RequiresPermission("dicomview:read:viewer")
  @Transactional(readOnly = true)
  fun instances(
    @RequestParam(name = "seriesId", required = false) seriesId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DicomViewInstanceDto>> = ApiResponse.ok(service.instances(tenantResolver.pinOrDefault(principal, null), seriesId, status))

  @PostMapping("/instances")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dicomview:write:viewer")
  @Transactional
  fun createInstance(
    @RequestBody req: DicomViewInstanceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DicomViewInstanceDto> = ApiResponse.ok(service.createInstance(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/instances/{id}/status")
  @RequiresPermission("dicomview:write:viewer")
  @Transactional
  fun updateInstanceStatus(
    @PathVariable id: UUID,
    @RequestBody req: DicomViewStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DicomViewInstanceDto> = ApiResponse.ok(service.updateInstanceStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/presets")
  @RequiresPermission("dicomview:read:viewer")
  @Transactional(readOnly = true)
  fun presets(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DicomViewPresetDto>> = ApiResponse.ok(service.presets(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/presets")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dicomview:manage:preset")
  @Transactional
  fun createPreset(
    @RequestBody req: DicomViewPresetRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DicomViewPresetDto> = ApiResponse.ok(service.createPreset(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/presets/{id}/status")
  @RequiresPermission("dicomview:manage:preset")
  @Transactional
  fun updatePresetStatus(
    @PathVariable id: UUID,
    @RequestBody req: DicomViewStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DicomViewPresetDto> = ApiResponse.ok(service.updatePresetStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/annotations")
  @RequiresPermission("dicomview:read:viewer")
  @Transactional(readOnly = true)
  fun annotations(
    @RequestParam(name = "seriesId", required = false) seriesId: UUID?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "annotationType", required = false) annotationType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DicomViewAnnotationDto>> =
    ApiResponse.ok(service.annotations(tenantResolver.pinOrDefault(principal, null), seriesId, patientId, status, annotationType))

  @PostMapping("/annotations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dicomview:write:viewer")
  @Transactional
  fun createAnnotation(
    @RequestBody req: DicomViewAnnotationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DicomViewAnnotationDto> = ApiResponse.ok(service.createAnnotation(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/annotations/{id}/status")
  @RequiresPermission("dicomview:write:viewer")
  @Transactional
  fun updateAnnotationStatus(
    @PathVariable id: UUID,
    @RequestBody req: DicomViewStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DicomViewAnnotationDto> = ApiResponse.ok(service.updateAnnotationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/layouts")
  @RequiresPermission("dicomview:read:viewer")
  @Transactional(readOnly = true)
  fun layouts(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DicomViewLayoutDto>> = ApiResponse.ok(service.layouts(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/layouts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dicomview:write:viewer")
  @Transactional
  fun createLayout(
    @RequestBody req: DicomViewLayoutRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DicomViewLayoutDto> = ApiResponse.ok(service.createLayout(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/layouts/{id}/status")
  @RequiresPermission("dicomview:write:viewer")
  @Transactional
  fun updateLayoutStatus(
    @PathVariable id: UUID,
    @RequestBody req: DicomViewStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DicomViewLayoutDto> = ApiResponse.ok(service.updateLayoutStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/session-events")
  @RequiresPermission("dicomview:read:viewer")
  @Transactional(readOnly = true)
  fun sessionEvents(
    @RequestParam(name = "sessionId", required = false) sessionId: UUID?,
    @RequestParam(name = "eventType", required = false) eventType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DicomViewSessionEventDto>> = ApiResponse.ok(service.sessionEvents(tenantResolver.pinOrDefault(principal, null), sessionId, eventType))

  @PostMapping("/session-events")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("dicomview:write:viewer")
  @Transactional
  fun createSessionEvent(
    @RequestBody req: DicomViewSessionEventRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DicomViewSessionEventDto> = ApiResponse.ok(service.createSessionEvent(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("dicomview:read:viewer")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
