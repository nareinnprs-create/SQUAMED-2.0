package com.squamed.core.aiexec.api

import com.squamed.core.aiexec.service.AiExecService
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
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
@RequestMapping("/api/v1/ai-execution")
class AiExecController(
  private val service: AiExecService,
  private val tenantResolver: TenantResolver,
) {
  @GetMapping("/providers")
  @RequiresPermission("aiexec:read:execution")
  @Transactional(readOnly = true)
  fun providers(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiExecProviderDto>> = ApiResponse.ok(service.providers(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/providers")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiexec:manage:provider")
  @Transactional
  fun createProvider(
    @RequestBody req: AiExecProviderRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiExecProviderDto> = ApiResponse.ok(service.createProvider(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/providers/{id}/status")
  @RequiresPermission("aiexec:manage:provider")
  @Transactional
  fun updateProviderStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiExecProviderStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiExecProviderDto> = ApiResponse.ok(service.updateProviderStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/runs")
  @RequiresPermission("aiexec:read:execution")
  @Transactional(readOnly = true)
  fun runs(
    @RequestParam(name = "runType", required = false) runType: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "providerId", required = false) providerId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiExecRunDto>> = ApiResponse.ok(service.runs(tenantResolver.pinOrDefault(principal, null), runType, status, providerId))

  @PostMapping("/runs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiexec:write:execution")
  @Transactional
  fun createRun(
    @RequestBody req: AiExecRunRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiExecRunDto> = ApiResponse.ok(service.createRun(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/runs/{id}/status")
  @RequiresPermission("aiexec:write:execution")
  @Transactional
  fun updateRunStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiExecRunStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiExecRunDto> = ApiResponse.ok(service.updateRunStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/rag-documents")
  @RequiresPermission("aiexec:read:execution")
  @Transactional(readOnly = true)
  fun ragDocuments(
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiExecRagDocumentDto>> = ApiResponse.ok(service.ragDocuments(tenantResolver.pinOrDefault(principal, null), status))

  @PostMapping("/rag-documents")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiexec:write:execution")
  @Transactional
  fun createRagDocument(
    @RequestBody req: AiExecRagDocumentRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiExecRagDocumentDto> = ApiResponse.ok(service.createRagDocument(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/rag-documents/{id}/status")
  @RequiresPermission("aiexec:write:execution")
  @Transactional
  fun updateRagDocumentStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiExecRagDocumentStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiExecRagDocumentDto> = ApiResponse.ok(service.updateRagDocumentStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/rag-chunks")
  @RequiresPermission("aiexec:read:execution")
  @Transactional(readOnly = true)
  fun ragChunks(
    @RequestParam(name = "documentId", required = false) documentId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiExecRagChunkDto>> = ApiResponse.ok(service.ragChunks(tenantResolver.pinOrDefault(principal, null), documentId, status))

  @PostMapping("/rag-chunks")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiexec:write:execution")
  @Transactional
  fun createRagChunk(
    @RequestBody req: AiExecRagChunkRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiExecRagChunkDto> = ApiResponse.ok(service.createRagChunk(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/retrievals")
  @RequiresPermission("aiexec:read:execution")
  @Transactional(readOnly = true)
  fun retrievals(
    @RequestParam(name = "runId", required = false) runId: UUID?,
    @RequestParam(name = "status", required = false) status: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiExecRetrievalDto>> = ApiResponse.ok(service.retrievals(tenantResolver.pinOrDefault(principal, null), runId, status))

  @PostMapping("/retrievals")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiexec:write:execution")
  @Transactional
  fun createRetrieval(
    @RequestBody req: AiExecRetrievalRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiExecRetrievalDto> = ApiResponse.ok(service.createRetrieval(tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/asr-jobs")
  @RequiresPermission("aiexec:read:execution")
  @Transactional(readOnly = true)
  fun asrJobs(
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "patientId", required = false) patientId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiExecAsrJobDto>> = ApiResponse.ok(service.asrJobs(tenantResolver.pinOrDefault(principal, null), status, patientId))

  @PostMapping("/asr-jobs")
  @ResponseStatus(HttpStatus.CREATED)
  @RequiresPermission("aiexec:write:execution")
  @Transactional
  fun createAsrJob(
    @RequestBody req: AiExecAsrJobRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiExecAsrJobDto> = ApiResponse.ok(service.createAsrJob(tenantResolver.pinOrDefault(principal, null), req))

  @PatchMapping("/asr-jobs/{id}/status")
  @RequiresPermission("aiexec:write:execution")
  @Transactional
  fun updateAsrJobStatus(
    @PathVariable id: UUID,
    @RequestBody req: AiExecAsrJobStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiExecAsrJobDto> = ApiResponse.ok(service.updateAsrJobStatus(id, tenantResolver.pinOrDefault(principal, null), req))

  @GetMapping("/audit")
  @RequiresPermission("aiexec:read:execution")
  @Transactional(readOnly = true)
  fun audit(
    @RequestParam(name = "runId", required = false) runId: UUID?,
    @RequestParam(name = "action", required = false) action: String?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AiExecAuditDto>> = ApiResponse.ok(service.audit(tenantResolver.pinOrDefault(principal, null), runId, action))

  @GetMapping("/summary")
  @RequiresPermission("aiexec:read:execution")
  @Transactional(readOnly = true)
  fun summary(
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<Map<String, Any?>> = ApiResponse.ok(service.summary(tenantResolver.pinOrDefault(principal, null)))
}
