package com.squamed.core.tableops.api

import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import com.squamed.core.tableops.service.TableOpsService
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
@RequestMapping("/api/v1/table-ops")
class TableOpsController(
  private val service: TableOpsService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/views")
  @RequiresPermission("tableops:read:table")
  @Transactional(readOnly = true)
  fun views(
    @RequestParam(name = "tableCode", required = false) tableCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TableOpsViewDto>> = ApiResponse.ok(service.views(tenantResolver.pinOrDefault(principal, null), tableCode, status))

  @PostMapping("/views")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("tableops:write:table")
  @Transactional
  fun createView(
    @RequestBody req: TableOpsViewRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TableOpsViewDto> = ApiResponse.ok(service.createView(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/views/{id}/status")
  @RequiresPermission("tableops:write:table")
  @Transactional
  fun updateViewStatus(
    @PathVariable id: UUID,
    @RequestBody req: TableOpsViewStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TableOpsViewDto> = ApiResponse.ok(service.updateViewStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/preferences")
  @RequiresPermission("tableops:read:table")
  @Transactional(readOnly = true)
  fun preferences(
    @RequestParam(name = "tableCode", required = false) tableCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TableOpsPreferenceDto>> = ApiResponse.ok(service.preferences(tenantResolver.pinOrDefault(principal, null), tableCode, status))

  @PostMapping("/preferences")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("tableops:write:table")
  @Transactional
  fun createPreference(
    @RequestBody req: TableOpsPreferenceRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TableOpsPreferenceDto> = ApiResponse.ok(service.createPreference(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/preferences/{id}/status")
  @RequiresPermission("tableops:write:table")
  @Transactional
  fun updatePreferenceStatus(
    @PathVariable id: UUID,
    @RequestBody req: TableOpsPreferenceStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TableOpsPreferenceDto> = ApiResponse.ok(service.updatePreferenceStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/bulk-jobs")
  @RequiresPermission("tableops:read:table")
  @Transactional(readOnly = true)
  fun bulkJobs(
    @RequestParam(name = "tableCode", required = false) tableCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TableOpsBulkJobDto>> = ApiResponse.ok(service.bulkJobs(tenantResolver.pinOrDefault(principal, null), tableCode, status))

  @PostMapping("/bulk-jobs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("tableops:write:table")
  @Transactional
  fun createBulkJob(
    @RequestBody req: TableOpsBulkJobRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TableOpsBulkJobDto> = ApiResponse.ok(service.createBulkJob(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/bulk-jobs/{id}/status")
  @RequiresPermission("tableops:write:table")
  @Transactional
  fun updateBulkJobStatus(
    @PathVariable id: UUID,
    @RequestBody req: TableOpsBulkJobStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TableOpsBulkJobDto> = ApiResponse.ok(service.updateBulkJobStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/export-jobs")
  @RequiresPermission("tableops:read:table")
  @Transactional(readOnly = true)
  fun exportJobs(
    @RequestParam(name = "tableCode", required = false) tableCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<TableOpsExportJobDto>> = ApiResponse.ok(service.exportJobs(tenantResolver.pinOrDefault(principal, null), tableCode, status))

  @PostMapping("/export-jobs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("tableops:export:table")
  @Transactional
  fun createExportJob(
    @RequestBody req: TableOpsExportJobRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TableOpsExportJobDto> = ApiResponse.ok(service.createExportJob(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/export-jobs/{id}/status")
  @RequiresPermission("tableops:export:table")
  @Transactional
  fun updateExportJobStatus(
    @PathVariable id: UUID,
    @RequestBody req: TableOpsExportJobStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<TableOpsExportJobDto> = ApiResponse.ok(service.updateExportJobStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/summary")
  @RequiresPermission("tableops:read:table")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
