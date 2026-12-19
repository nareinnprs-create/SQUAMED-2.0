package com.squamed.core.radiology.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.radiology.service.RadiologyDepthService
import org.springframework.http.HttpStatus
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/radiology")
class RadiologyDepthController(
  private val radiologyDepthService: RadiologyDepthService,
  private val tenantResolver: TenantResolver,
) {
  // -- radiation dose tracking ---------------------------------------------

  @PostMapping("/orders/{id}/doses")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("radiology:record:dose")
  fun recordDose(
    @PathVariable id: UUID,
    @RequestBody dto: RadiationDoseRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RadiationDoseView> = ApiResponse.ok(radiologyDepthService.recordDose(id, dto, principal))

  @GetMapping("/doses")
  @RequiresPermission("radiology:read:worklist")
  fun listDoses(
    @RequestParam(name = "orderId", required = false) orderId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<RadiationDoseView>> = ApiResponse.ok(radiologyDepthService.doses(tenantResolver.pin(principal, null), orderId))

  @GetMapping("/doses/summary")
  @RequiresPermission("radiology:read:worklist")
  fun doseSummary(
    @RequestParam(name = "orderId", required = false) orderId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<RadiationDoseSummaryView> = ApiResponse.ok(radiologyDepthService.doseSummary(tenantResolver.pin(principal, null), orderId))

  // -- DICOM / PACS / MWL configuration records ----------------------------

  @GetMapping("/dicom-config")
  @RequiresPermission("radiology:read:worklist")
  fun listDicomConfigs(
    @RequestParam(name = "type", required = false) type: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<DicomConfigView>> = ApiResponse.ok(radiologyDepthService.dicomConfigs(tenantResolver.pin(principal, null), type))

  @PostMapping("/dicom-config")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("radiology:manage:config")
  fun createDicomConfig(
    @RequestBody dto: DicomConfigRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DicomConfigView> =
    ApiResponse.ok(
      radiologyDepthService.createDicomConfig(
        tenantResolver.pinOrDefault(principal, dto.hospitalId),
        dto,
        principal,
      ),
    )

  @PutMapping("/dicom-config/{id}")
  @RequiresPermission("radiology:manage:config")
  fun updateDicomConfig(
    @PathVariable id: UUID,
    @RequestBody dto: DicomConfigRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<DicomConfigView> = ApiResponse.ok(radiologyDepthService.updateDicomConfig(id, dto, principal))

  // -- teleradiology workflow / assignment ---------------------------------

  @GetMapping("/teleradiology/assignments")
  @RequiresPermission("radiology:read:worklist")
  fun listAssignments(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "orderId", required = false) orderId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TeleradAssignmentView>> = ApiResponse.ok(radiologyDepthService.assignments(tenantResolver.pin(principal, null), status, orderId))

  @PostMapping("/orders/{id}/teleradiology/assignments")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("radiology:assign:telerad")
  fun assignTeleradiology(
    @PathVariable id: UUID,
    @RequestBody dto: TeleradAssignmentRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TeleradAssignmentView> = ApiResponse.ok(radiologyDepthService.assign(id, dto, principal))

  @PostMapping("/teleradiology/assignments/{id}/status")
  @RequiresPermission("radiology:assign:telerad")
  fun updateAssignmentStatus(
    @PathVariable id: UUID,
    @RequestBody dto: TeleradStatusRequestDto,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TeleradAssignmentView> = ApiResponse.ok(radiologyDepthService.updateAssignmentStatus(id, dto, principal))
}
