package com.squamed.core.erpadapter.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.erpadapter.service.ErpAdapterService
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
@RequestMapping("/api/v1/erp-adapter")
class ErpAdapterController(
  private val service: ErpAdapterService,
  private val tenantResolver: TenantResolver,
) {
  // --- Connections ---------------------------------------------------------
  @GetMapping("/connections")
  @RequiresPermission("erpadapter:read:erp")
  @Transactional(readOnly = true)
  fun connections(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "erpName", required = false) erpName: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ErpConnectionDto>> = ApiResponse.ok(service.connections(tenantResolver.pinOrDefault(principal, null), status, erpName))

  @PostMapping("/connections")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("erpadapter:write:erp")
  @Transactional
  fun createConnection(
    @RequestBody req: ErpConnectionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ErpConnectionDto> = ApiResponse.ok(service.createConnection(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/connections/{id}/status")
  @RequiresPermission("erpadapter:write:erp")
  @Transactional
  fun updateConnectionStatus(
    @PathVariable id: UUID,
    @RequestBody req: ErpConnectionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ErpConnectionDto> = ApiResponse.ok(service.updateConnectionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Export batches ------------------------------------------------------
  @GetMapping("/export-batches")
  @RequiresPermission("erpadapter:read:erp")
  @Transactional(readOnly = true)
  fun exportBatches(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "exportType", required = false) exportType: String?,
    @RequestParam(name = "connectionId", required = false) connectionId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ExportBatchDto>> = ApiResponse.ok(service.exportBatches(tenantResolver.pinOrDefault(principal, null), status, exportType, connectionId))

  @PostMapping("/export-batches")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("erpadapter:write:erp")
  @Transactional
  fun createExportBatch(
    @RequestBody req: ExportBatchRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ExportBatchDto> = ApiResponse.ok(service.createExportBatch(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/export-batches/{id}/status")
  @RequiresPermission("erpadapter:write:erp")
  @Transactional
  fun updateExportBatchStatus(
    @PathVariable id: UUID,
    @RequestBody req: ExportBatchStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ExportBatchDto> = ApiResponse.ok(service.updateExportBatchStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- GST submissions -----------------------------------------------------
  @GetMapping("/gst-submissions")
  @RequiresPermission("erpadapter:read:erp")
  @Transactional(readOnly = true)
  fun gstSubmissions(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "invoiceRef", required = false) invoiceRef: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<GstSubmissionDto>> = ApiResponse.ok(service.gstSubmissions(tenantResolver.pinOrDefault(principal, null), status, invoiceRef))

  @PostMapping("/gst-submissions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("erpadapter:write:erp")
  @Transactional
  fun createGstSubmission(
    @RequestBody req: GstSubmissionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<GstSubmissionDto> = ApiResponse.ok(service.createGstSubmission(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/gst-submissions/{id}/status")
  @RequiresPermission("erpadapter:file:tax")
  @Transactional
  fun updateGstSubmissionStatus(
    @PathVariable id: UUID,
    @RequestBody req: GstSubmissionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<GstSubmissionDto> = ApiResponse.ok(service.updateGstSubmissionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- IRP attempts --------------------------------------------------------
  @GetMapping("/irp-attempts")
  @RequiresPermission("erpadapter:read:erp")
  @Transactional(readOnly = true)
  fun irpAttempts(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "gstSubmissionId", required = false) gstSubmissionId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<IrpAttemptDto>> = ApiResponse.ok(service.irpAttempts(tenantResolver.pinOrDefault(principal, null), status, gstSubmissionId))

  @PostMapping("/irp-attempts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("erpadapter:write:erp")
  @Transactional
  fun createIrpAttempt(
    @RequestBody req: IrpAttemptRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IrpAttemptDto> = ApiResponse.ok(service.createIrpAttempt(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/irp-attempts/{id}/status")
  @RequiresPermission("erpadapter:file:tax")
  @Transactional
  fun updateIrpAttemptStatus(
    @PathVariable id: UUID,
    @RequestBody req: IrpAttemptStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<IrpAttemptDto> = ApiResponse.ok(service.updateIrpAttemptStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- TDS submissions -----------------------------------------------------
  @GetMapping("/tds-submissions")
  @RequiresPermission("erpadapter:read:erp")
  @Transactional(readOnly = true)
  fun tdsSubmissions(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "quarter", required = false) quarter: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TdsSubmissionDto>> = ApiResponse.ok(service.tdsSubmissions(tenantResolver.pinOrDefault(principal, null), status, quarter))

  @PostMapping("/tds-submissions")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("erpadapter:write:erp")
  @Transactional
  fun createTdsSubmission(
    @RequestBody req: TdsSubmissionRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TdsSubmissionDto> = ApiResponse.ok(service.createTdsSubmission(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/tds-submissions/{id}/status")
  @RequiresPermission("erpadapter:file:tax")
  @Transactional
  fun updateTdsSubmissionStatus(
    @PathVariable id: UUID,
    @RequestBody req: TdsSubmissionStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TdsSubmissionDto> = ApiResponse.ok(service.updateTdsSubmissionStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Filing attempts -----------------------------------------------------
  @GetMapping("/filing-attempts")
  @RequiresPermission("erpadapter:read:erp")
  @Transactional(readOnly = true)
  fun filingAttempts(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "filingType", required = false) filingType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<FilingAttemptDto>> = ApiResponse.ok(service.filingAttempts(tenantResolver.pinOrDefault(principal, null), status, filingType))

  @PostMapping("/filing-attempts")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("erpadapter:write:erp")
  @Transactional
  fun createFilingAttempt(
    @RequestBody req: FilingAttemptRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FilingAttemptDto> = ApiResponse.ok(service.createFilingAttempt(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/filing-attempts/{id}/status")
  @RequiresPermission("erpadapter:file:tax")
  @Transactional
  fun updateFilingAttemptStatus(
    @PathVariable id: UUID,
    @RequestBody req: FilingAttemptStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<FilingAttemptDto> = ApiResponse.ok(service.updateFilingAttemptStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Reconciliations -----------------------------------------------------
  @GetMapping("/reconciliations")
  @RequiresPermission("erpadapter:read:erp")
  @Transactional(readOnly = true)
  fun reconciliations(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "period", required = false) period: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<ReconciliationDto>> = ApiResponse.ok(service.reconciliations(tenantResolver.pinOrDefault(principal, null), status, period))

  @PostMapping("/reconciliations")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("erpadapter:write:erp")
  @Transactional
  fun createReconciliation(
    @RequestBody req: ReconciliationRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReconciliationDto> = ApiResponse.ok(service.createReconciliation(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/reconciliations/{id}/status")
  @RequiresPermission("erpadapter:write:erp")
  @Transactional
  fun updateReconciliationStatus(
    @PathVariable id: UUID,
    @RequestBody req: ReconciliationStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<ReconciliationDto> = ApiResponse.ok(service.updateReconciliationStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  // --- Summary -------------------------------------------------------------
  @GetMapping("/summary")
  @RequiresPermission("erpadapter:read:erp")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
