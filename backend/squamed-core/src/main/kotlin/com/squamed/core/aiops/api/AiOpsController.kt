package com.squamed.core.aiops.api

import com.squamed.core.aiops.service.AiOpsService
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.common.tenant.TenantResolver
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/api/v1/ai-ops")
class AiOpsController(
  private val service: AiOpsService,
  private val tenantResolver: TenantResolver,
) {
  @PostMapping("/agents/run")
  @RequiresPermission("aiops:run:agent")
  @Transactional
  fun runAgent(
    @RequestBody dto: AgentRunRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AgentRunResultView> =
    ApiResponse.ok(
      service.runAgent(
        dto,
        tenantResolver.pinOrDefault(principal, dto.hospitalId),
        principal.userId,
      ),
    )

  @GetMapping("/insights")
  @RequiresPermission("aiops:read:insight")
  @Transactional(readOnly = true)
  fun listInsights(
    @RequestParam(name = "insightType", required = false) insightType: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "entityType", required = false) entityType: String?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<InsightView>> = ApiResponse.ok(service.listInsights(insightType, status, entityType, tenantResolver.pin(principal, hospitalId)))

  @GetMapping("/insights/{id}")
  @RequiresPermission("aiops:read:insight")
  @Transactional(readOnly = true)
  fun getInsight(
    @PathVariable id: UUID,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InsightView> = ApiResponse.ok(service.getInsight(id, tenantResolver.pin(principal, hospitalId)))

  @PatchMapping("/insights/{id}/status")
  @RequiresPermission("aiops:write:insight")
  @Transactional
  fun updateInsightStatus(
    @PathVariable id: UUID,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @RequestBody dto: InsightStatusRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InsightView> =
    ApiResponse.ok(
      service.updateInsightStatus(id, dto, tenantResolver.pin(principal, hospitalId), principal.userId),
    )

  @GetMapping("/runs")
  @RequiresPermission("aiops:read:insight")
  @Transactional(readOnly = true)
  fun listRuns(
    @RequestParam(name = "agentCode", required = false) agentCode: String?,
    @RequestParam(name = "status", required = false) status: String?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AgentRunView>> = ApiResponse.ok(service.listRuns(agentCode, status, tenantResolver.pin(principal, hospitalId)))

  @GetMapping("/audit")
  @RequiresPermission("aiops:read:insight")
  @Transactional(readOnly = true)
  fun listAudit(
    @RequestParam(name = "insightId", required = false) insightId: UUID?,
    @RequestParam(name = "runId", required = false) runId: UUID?,
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<List<AgentAuditView>> = ApiResponse.ok(service.listAudit(insightId, runId, tenantResolver.pin(principal, hospitalId)))

  @GetMapping("/summary")
  @RequiresPermission("aiops:read:insight")
  @Transactional(readOnly = true)
  fun summary(
    @RequestParam(name = "hospitalId", required = false) hospitalId: UUID?,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AiOpsSummaryView> = ApiResponse.ok(service.summary(tenantResolver.pin(principal, hospitalId)))
}
