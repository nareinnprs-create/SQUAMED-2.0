package com.squamed.core.scanops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.scanops.service.ScanOpsService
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
@RequestMapping("/api/v1/scan-ops")
class ScanOpsController(
  private val service: ScanOpsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/scanners")
  @RequiresPermission("scanops:read:scan")
  @Transactional(readOnly = true)
  fun scanners(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "scannerType", required = false) scannerType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ScannerDeviceDto>> = ApiResponse.ok(service.scanners(tenantResolver.pinOrDefault(principal, null), status, scannerType))

  @PostMapping("/scanners")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("scanops:write:scan")
  @Transactional
  fun createScanner(
    @RequestBody req: ScannerDeviceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ScannerDeviceDto> = ApiResponse.ok(service.createScanner(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/scanners/{id}/status")
  @RequiresPermission("scanops:write:scan")
  @Transactional
  fun updateScannerStatus(
    @PathVariable id: UUID,
    @RequestBody req: ScanOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ScannerDeviceDto> = ApiResponse.ok(service.updateScannerStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/scans")
  @RequiresPermission("scanops:read:scan")
  @Transactional(readOnly = true)
  fun scans(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "scanType", required = false) scanType: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<BarcodeScanDto>> = ApiResponse.ok(service.scans(tenantResolver.pinOrDefault(principal, null), status, scanType, patientId))

  @PostMapping("/scans")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("scanops:write:scan")
  @Transactional
  fun createScan(
    @RequestBody req: BarcodeScanRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BarcodeScanDto> = ApiResponse.ok(service.createScan(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/scans/{id}/status")
  @RequiresPermission("scanops:write:scan")
  @Transactional
  fun updateScanStatus(
    @PathVariable id: UUID,
    @RequestBody req: ScanOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<BarcodeScanDto> = ApiResponse.ok(service.updateScanStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/label-templates")
  @RequiresPermission("scanops:read:scan")
  @Transactional(readOnly = true)
  fun labelTemplates(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "labelType", required = false) labelType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LabelTemplateDto>> = ApiResponse.ok(service.labelTemplates(tenantResolver.pinOrDefault(principal, null), status, labelType))

  @PostMapping("/label-templates")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("scanops:print:label")
  @Transactional
  fun createLabelTemplate(
    @RequestBody req: LabelTemplateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LabelTemplateDto> = ApiResponse.ok(service.createLabelTemplate(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/label-templates/{id}/status")
  @RequiresPermission("scanops:print:label")
  @Transactional
  fun updateLabelTemplateStatus(
    @PathVariable id: UUID,
    @RequestBody req: ScanOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LabelTemplateDto> = ApiResponse.ok(service.updateLabelTemplateStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/print-jobs")
  @RequiresPermission("scanops:read:scan")
  @Transactional(readOnly = true)
  fun printJobs(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<LabelPrintJobDto>> = ApiResponse.ok(service.printJobs(tenantResolver.pinOrDefault(principal, null), status, patientId))

  @PostMapping("/print-jobs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("scanops:print:label")
  @Transactional
  fun createPrintJob(
    @RequestBody req: LabelPrintJobRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LabelPrintJobDto> = ApiResponse.ok(service.createPrintJob(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/print-jobs/{id}/status")
  @RequiresPermission("scanops:print:label")
  @Transactional
  fun updatePrintJobStatus(
    @PathVariable id: UUID,
    @RequestBody req: ScanOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<LabelPrintJobDto> = ApiResponse.ok(service.updatePrintJobStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/wristbands")
  @RequiresPermission("scanops:read:scan")
  @Transactional(readOnly = true)
  fun wristbands(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<WristbandPrintDto>> = ApiResponse.ok(service.wristbands(tenantResolver.pinOrDefault(principal, null), status, patientId))

  @PostMapping("/wristbands")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("scanops:print:label")
  @Transactional
  fun createWristband(
    @RequestBody req: WristbandPrintRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WristbandPrintDto> = ApiResponse.ok(service.createWristband(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/wristbands/{id}/status")
  @RequiresPermission("scanops:print:label")
  @Transactional
  fun updateWristbandStatus(
    @PathVariable id: UUID,
    @RequestBody req: ScanOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<WristbandPrintDto> = ApiResponse.ok(service.updateWristbandStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/specimen-labels")
  @RequiresPermission("scanops:read:scan")
  @Transactional(readOnly = true)
  fun specimenLabels(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<SpecimenLabelDto>> = ApiResponse.ok(service.specimenLabels(tenantResolver.pinOrDefault(principal, null), status, patientId))

  @PostMapping("/specimen-labels")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("scanops:print:label")
  @Transactional
  fun createSpecimenLabel(
    @RequestBody req: SpecimenLabelRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecimenLabelDto> = ApiResponse.ok(service.createSpecimenLabel(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/specimen-labels/{id}/status")
  @RequiresPermission("scanops:print:label")
  @Transactional
  fun updateSpecimenLabelStatus(
    @PathVariable id: UUID,
    @RequestBody req: ScanOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<SpecimenLabelDto> = ApiResponse.ok(service.updateSpecimenLabelStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/statutory-prints")
  @RequiresPermission("scanops:read:scan")
  @Transactional(readOnly = true)
  fun statutoryPrints(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "printType", required = false) printType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<StatutoryPrintDto>> = ApiResponse.ok(service.statutoryPrints(tenantResolver.pinOrDefault(principal, null), status, printType))

  @PostMapping("/statutory-prints")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("scanops:print:label")
  @Transactional
  fun createStatutoryPrint(
    @RequestBody req: StatutoryPrintRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StatutoryPrintDto> = ApiResponse.ok(service.createStatutoryPrint(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/statutory-prints/{id}/status")
  @RequiresPermission("scanops:print:label")
  @Transactional
  fun updateStatutoryPrintStatus(
    @PathVariable id: UUID,
    @RequestBody req: ScanOpsStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<StatutoryPrintDto> = ApiResponse.ok(service.updateStatutoryPrintStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("scanops:read:scan")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
