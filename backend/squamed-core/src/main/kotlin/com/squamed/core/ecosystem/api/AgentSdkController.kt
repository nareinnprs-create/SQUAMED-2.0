package com.squamed.core.ecosystem.api

import com.squamed.core.ai.service.EvalRunView
import com.squamed.core.common.api.ApiResponse
import com.squamed.core.ecosystem.service.AgentSdkService
import com.squamed.core.ecosystem.service.AgentView
import com.squamed.core.ecosystem.service.InvocationResult
import com.squamed.core.ecosystem.service.InvocationView
import com.squamed.core.identity.security.RequiresPermission
import com.squamed.core.identity.security.SquamedPrincipal
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.math.BigDecimal
import java.util.UUID

data class AgentRegisterRequest(
  val appId: UUID,
  val code: String,
  val name: String,
  val description: String? = null,
  val tools: List<String>,
  val events: List<String> = emptyList(),
  val dailyCostCapUsd: BigDecimal = BigDecimal.ONE,
)

data class AgentSuspendRequest(
  val reason: String,
)

data class AgentEvalRequest(
  val casesPassed: Int,
  val casesTotal: Int,
  val suiteName: String = "third_party_agent",
  val notes: String? = null,
)

data class KnowledgeRequest(
  val key: String,
  val content: String,
)

data class MemoryRequest(
  val sessionKey: String,
  val role: String,
  val content: String,
)

data class AgentInvokeRequest(
  val tool: String,
  val payload: Map<String, Any?> = emptyMap(),
)

@RestController
@RequestMapping("/api/v1/agent-sdk")
class AgentSdkController(
  private val agentSdkService: AgentSdkService,
  private val agentContextService: com.squamed.core.ecosystem.service.AgentContextService,
) {
  @GetMapping("/agents")
  @RequiresPermission("agent-sdk:read:agent")
  fun agents(
    @RequestParam(name = "appId", required = false) appId: UUID?,
  ): ApiResponse<List<AgentView>> = ApiResponse.ok(agentSdkService.agents(appId))

  @PostMapping("/agents")
  @RequiresPermission("agent-sdk:manage:agent")
  fun register(
    @RequestBody req: AgentRegisterRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AgentView> =
    ApiResponse.ok(
      agentSdkService.register(
        req.appId,
        req.code,
        req.name,
        req.description,
        req.tools,
        req.events,
        req.dailyCostCapUsd,
        principal.userId,
      ),
    )

  @PostMapping("/agents/{agentId}/activate")
  @RequiresPermission("agent-sdk:manage:agent")
  fun activate(
    @PathVariable agentId: UUID,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AgentView> = ApiResponse.ok(agentSdkService.activate(agentId, principal.userId))

  @PostMapping("/agents/{agentId}/suspend")
  @RequiresPermission("agent-sdk:manage:agent")
  fun suspend(
    @PathVariable agentId: UUID,
    @RequestBody req: AgentSuspendRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<AgentView> = ApiResponse.ok(agentSdkService.suspend(agentId, req.reason, principal.userId))

  @GetMapping("/agents/{agentId}/evals")
  @RequiresPermission("agent-sdk:read:agent")
  fun evals(
    @PathVariable agentId: UUID,
  ): ApiResponse<List<EvalRunView>> = ApiResponse.ok(agentSdkService.evals(agentId))

  @PostMapping("/agents/{agentId}/evals")
  @RequiresPermission("agent-sdk:manage:agent")
  fun recordEval(
    @PathVariable agentId: UUID,
    @RequestBody req: AgentEvalRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<EvalRunView> =
    ApiResponse.ok(
      agentSdkService.recordEval(
        agentId,
        req.suiteName,
        req.casesPassed,
        req.casesTotal,
        req.notes,
        principal.userId,
      ),
    )

  @GetMapping("/agents/{agentId}/invocations")
  @RequiresPermission("agent-sdk:read:agent")
  fun invocations(
    @PathVariable agentId: UUID,
  ): ApiResponse<List<InvocationView>> = ApiResponse.ok(agentSdkService.invocations(agentId))

  /** What an SDK would call. The platform re-checks every rule on every call. */
  @PostMapping("/agents/{code}/invoke")
  @RequiresPermission("agent-sdk:manage:agent")
  fun invoke(
    @PathVariable code: String,
    @RequestBody req: AgentInvokeRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<InvocationResult> = ApiResponse.ok(agentSdkService.invoke(code, req.tool, req.payload, principal.userId))

  // 08.02: knowledge and memory, both bounded by the platform.
  @GetMapping("/agents/{agentId}/knowledge")
  @RequiresPermission("agent-sdk:read:agent")
  fun knowledge(
    @PathVariable agentId: UUID,
  ): ApiResponse<List<com.squamed.core.ecosystem.service.KnowledgeView>> = ApiResponse.ok(agentContextService.knowledge(agentId))

  @PostMapping("/agents/{agentId}/knowledge")
  @RequiresPermission("agent-sdk:manage:agent")
  fun putKnowledge(
    @PathVariable agentId: UUID,
    @RequestBody req: KnowledgeRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.ecosystem.service.KnowledgeView> =
    ApiResponse.ok(agentContextService.putKnowledge(agentId, req.key, req.content, principal.userId))

  @GetMapping("/agents/{code}/memory")
  @RequiresPermission("agent-sdk:read:agent")
  fun memory(
    @PathVariable code: String,
    @RequestParam(name = "sessionKey") sessionKey: String,
  ): ApiResponse<List<com.squamed.core.ecosystem.service.MemoryView>> = ApiResponse.ok(agentContextService.memory(code, sessionKey))

  @PostMapping("/agents/{code}/memory")
  @RequiresPermission("agent-sdk:manage:agent")
  fun appendMemory(
    @PathVariable code: String,
    @RequestBody req: MemoryRequest,
    @AuthenticationPrincipal principal: SquamedPrincipal,
  ): ApiResponse<com.squamed.core.ecosystem.service.MemoryView> =
    ApiResponse.ok(agentContextService.appendMemory(code, req.sessionKey, req.role, req.content, principal.userId))
}
