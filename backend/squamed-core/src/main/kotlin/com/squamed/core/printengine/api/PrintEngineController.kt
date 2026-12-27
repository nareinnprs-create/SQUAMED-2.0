package com.squamed.core.printengine.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.printengine.service.PrintEngineService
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
@RequestMapping("/api/v1/print-engine")
class PrintEngineController(
  private val service: PrintEngineService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/templates")
  @RequiresPermission("printengine:read:print")
  @Transactional(readOnly = true)
  fun templates(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "printType", required = false) printType: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PrintEngineTemplateDto>> = ApiResponse.ok(service.templates(tenantResolver.pinOrDefault(principal, null), status, printType))

  @PostMapping("/templates")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("printengine:manage:template")
  @Transactional
  fun createTemplate(
    @RequestBody req: PrintEngineTemplateRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintEngineTemplateDto> = ApiResponse.ok(service.createTemplate(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/templates/{id}/status")
  @RequiresPermission("printengine:manage:template")
  @Transactional
  fun updateTemplateStatus(
    @PathVariable id: UUID,
    @RequestBody req: PrintEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintEngineTemplateDto> = ApiResponse.ok(service.updateTemplateStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/jobs")
  @RequiresPermission("printengine:read:print")
  @Transactional(readOnly = true)
  fun jobs(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "templateCode", required = false) templateCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PrintEngineJobDto>> = ApiResponse.ok(service.jobs(tenantResolver.pinOrDefault(principal, null), status, templateCode))

  @PostMapping("/jobs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("printengine:write:print")
  @Transactional
  fun createJob(
    @RequestBody req: PrintEngineJobRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintEngineJobDto> = ApiResponse.ok(service.createJob(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/jobs/{id}/status")
  @RequiresPermission("printengine:write:print")
  @Transactional
  fun updateJobStatus(
    @PathVariable id: UUID,
    @RequestBody req: PrintEngineJobStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintEngineJobDto> = ApiResponse.ok(service.updateJobStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/statutory-library")
  @RequiresPermission("printengine:read:print")
  @Transactional(readOnly = true)
  fun statutoryLibrary(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "printCode", required = false) printCode: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PrintEngineStatutoryDto>> = ApiResponse.ok(service.statutoryLibrary(tenantResolver.pinOrDefault(principal, null), status, printCode))

  @PostMapping("/statutory-library")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("printengine:write:print")
  @Transactional
  fun createStatutoryItem(
    @RequestBody req: PrintEngineStatutoryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintEngineStatutoryDto> = ApiResponse.ok(service.createStatutoryItem(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/statutory-library/{id}/status")
  @RequiresPermission("printengine:write:print")
  @Transactional
  fun updateStatutoryStatus(
    @PathVariable id: UUID,
    @RequestBody req: PrintEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintEngineStatutoryDto> = ApiResponse.ok(service.updateStatutoryStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/scheduled-reports")
  @RequiresPermission("printengine:read:print")
  @Transactional(readOnly = true)
  fun scheduledReports(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PrintEngineScheduledReportDto>> = ApiResponse.ok(service.scheduledReports(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/scheduled-reports")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("printengine:write:print")
  @Transactional
  fun createScheduledReport(
    @RequestBody req: PrintEngineScheduledReportRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintEngineScheduledReportDto> = ApiResponse.ok(service.createScheduledReport(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/scheduled-reports/{id}/status")
  @RequiresPermission("printengine:write:print")
  @Transactional
  fun updateScheduledReportStatus(
    @PathVariable id: UUID,
    @RequestBody req: PrintEngineStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintEngineScheduledReportDto> = ApiResponse.ok(service.updateScheduledReportStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/report-runs")
  @RequiresPermission("printengine:read:print")
  @Transactional(readOnly = true)
  fun reportRuns(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "period", required = false) period: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PrintEngineReportRunDto>> = ApiResponse.ok(service.reportRuns(tenantResolver.pinOrDefault(principal, null), status, period))

  @PostMapping("/report-runs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("printengine:write:print")
  @Transactional
  fun createReportRun(
    @RequestBody req: PrintEngineReportRunRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintEngineReportRunDto> = ApiResponse.ok(service.createReportRun(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/mis-exports")
  @RequiresPermission("printengine:read:print")
  @Transactional(readOnly = true)
  fun misExports(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "period", required = false) period: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<PrintEngineMisExportDto>> = ApiResponse.ok(service.misExports(tenantResolver.pinOrDefault(principal, null), status, period))

  @PostMapping("/mis-exports")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("printengine:write:print")
  @Transactional
  fun createMisExport(
    @RequestBody req: PrintEngineMisExportRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<PrintEngineMisExportDto> = ApiResponse.ok(service.createMisExport(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("printengine:read:print")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
