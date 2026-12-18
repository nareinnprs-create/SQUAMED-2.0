package com.squamed.core.ecosystem.service

import com.squamed.core.ai.repository.EvalRunRepository
import com.squamed.core.ai.service.AiGovernanceService
import com.squamed.core.ai.service.EvalRunView
import com.squamed.core.ecosystem.domain.AgentInvocation
import com.squamed.core.ecosystem.domain.ThirdPartyAgent
import com.squamed.core.ecosystem.repository.AgentInvocationRepository
import com.squamed.core.ecosystem.repository.AppRegistrationRepository
import com.squamed.core.ecosystem.repository.ThirdPartyAgentRepository
import com.squamed.core.events.EventCatalog
import com.squamed.core.task.api.TaskCreateDto
import com.squamed.core.task.service.TaskService
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

data class AgentView(
  val id: UUID?,
  val appId: UUID,
  val code: String,
  val name: String,
  val description: String?,
  val status: String,
  val tools: List<String>,
  val events: List<String>,
  val dailyCostCapUsd: BigDecimal,
  val suspendedReason: String?,
)

data class InvocationView(
  val id: UUID?,
  val tool: String,
  val status: String,
  val detail: String?,
  val costUsd: BigDecimal,
  val at: Instant?,
)

data class InvocationResult(
  val agentCode: String,
  val tool: String,
  val status: String,
  val detail: String?,
  val spentTodayUsd: BigDecimal,
)

/**
 * 08.02: the platform side of a third-party agent. Everything the plan calls "enforced by the
 * platform, not by trust" lives here: the tool allow-list, the eval gate before activation, the
 * per-agent kill switch and the daily cost cap. The agent only ever supplies a tool name and a
 * payload; it cannot widen its own rights.
 */
@Service
class AgentSdkService(
  private val agentRepository: ThirdPartyAgentRepository,
  private val invocationRepository: AgentInvocationRepository,
  private val appRepository: AppRegistrationRepository,
  private val evalRunRepository: EvalRunRepository,
  private val aiGovernanceService: AiGovernanceService,
  private val taskService: TaskService,
  private val redis: StringRedisTemplate,
) {
  companion object {
    private val DAY = DateTimeFormatter.ofPattern("yyyyMMdd")

    // The platform's tool registry. A tool exists here or it cannot be granted to an agent.
    val TOOL_REGISTRY: Set<String> = setOf("ping", "create_task")

    // Flat per-call cost used for the cap. A real provider would report actual usage.
    private val COST_PER_CALL = BigDecimal("0.01")
  }

  fun agents(appId: UUID?): List<AgentView> =
    (appId?.let { agentRepository.findByAppIdOrderByCreatedAtDesc(it) } ?: agentRepository.findAllByOrderByCreatedAtDesc()).map(::view)

  @Transactional
  fun register(
    appId: UUID,
    code: String,
    name: String,
    description: String?,
    tools: List<String>,
    events: List<String>,
    dailyCostCapUsd: BigDecimal,
    actorId: UUID?,
  ): AgentView {
    val app = appRepository.findById(appId).orElseThrow { IllegalArgumentException("DEVELOPER_APP_NOT_FOUND") }
    require(app.status == "ACTIVE") { "DEVELOPER_APP_SUSPENDED" }
    require(code.isNotBlank() && name.isNotBlank()) { "AGENT_DETAILS_INVALID" }
    require(tools.isNotEmpty()) { "AGENT_TOOLS_REQUIRED" }
    val unknownTools = tools.filterNot { it in TOOL_REGISTRY }
    require(unknownTools.isEmpty()) { "AGENT_TOOL_NOT_IN_REGISTRY: ${unknownTools.joinToString(",")}" }
    val knownEvents = EventCatalog.all().map { it.wireName }.toSet()
    val unknownEvents = events.filterNot { it in knownEvents }
    require(unknownEvents.isEmpty()) { "AGENT_EVENT_NOT_IN_CATALOG: ${unknownEvents.joinToString(",")}" }
    require(dailyCostCapUsd.signum() > 0) { "AGENT_COST_CAP_INVALID" }
    require(agentRepository.findByAppIdAndCode(appId, code) == null) { "AGENT_CODE_EXISTS" }
    val agent =
      agentRepository.save(
        ThirdPartyAgent(
          appId = appId,
          code = code,
          name = name,
          description = description,
          toolAllowlist = tools.joinToString(","),
          eventSubscriptions = events.joinToString(","),
          dailyCostCapUsd = dailyCostCapUsd,
        ).also { it.createdBy = actorId },
      )
    return view(agent)
  }

  /** Eval runs for an agent, scoped to the hospital its app is bound to. */
  @Transactional(readOnly = true)
  fun evals(agentId: UUID): List<EvalRunView> {
    val agent = find(agentId)
    val hospitalId = hospitalIdOf(agent)
    return evalRunRepository.findByHospitalIdAndSubjectOrderByRecordedAtDesc(hospitalId, "agent:${agent.code}").map(EvalRunView::from)
  }

  /** Records an eval run through the 05.02 registry so the activation gate reads the same rows. */
  @Transactional
  fun recordEval(
    agentId: UUID,
    suiteName: String,
    casesPassed: Int,
    casesTotal: Int,
    notes: String?,
    actorId: UUID?,
  ): EvalRunView {
    val agent = find(agentId)
    val hospitalId = hospitalIdOf(agent)
    return aiGovernanceService.recordEval(
      hospitalId = hospitalId,
      capability = "agent",
      subject = "agent:${agent.code}",
      suiteName = suiteName.trim().ifBlank { "third_party_agent" },
      casesPassed = casesPassed,
      casesTotal = casesTotal,
      notes = notes,
      actorId = actorId,
    )
  }

  private fun hospitalIdOf(agent: ThirdPartyAgent): UUID {
    val app = appRepository.findById(agent.appId).orElseThrow { IllegalArgumentException("DEVELOPER_APP_NOT_FOUND") }
    return app.hospitalId ?: throw IllegalStateException("AGENT_APP_NOT_TENANT_BOUND")
  }

  /** Activation is gated on an eval run: an agent that has never been measured cannot run. */
  @Transactional
  fun activate(
    agentId: UUID,
    actorId: UUID?,
  ): AgentView {
    val agent = find(agentId)
    val app = appRepository.findById(agent.appId).orElseThrow { IllegalArgumentException("DEVELOPER_APP_NOT_FOUND") }
    val hospitalId = app.hospitalId ?: throw IllegalStateException("AGENT_APP_NOT_TENANT_BOUND")
    val runs = evalRunRepository.findByHospitalIdAndSubjectOrderByRecordedAtDesc(hospitalId, "agent:${agent.code}")
    require(runs.any { it.verdict == "PASS" }) { "AGENT_EVAL_REQUIRED" }
    agent.status = "ACTIVE"
    agent.suspendedReason = null
    agent.updatedBy = actorId
    return view(agentRepository.save(agent))
  }

  /** Kill switch: effective on the next invocation, no redeploy, no agent cooperation needed. */
  @Transactional
  fun suspend(
    agentId: UUID,
    reason: String,
    actorId: UUID?,
  ): AgentView {
    val agent = find(agentId)
    require(reason.isNotBlank()) { "AGENT_SUSPEND_REASON_REQUIRED" }
    agent.status = "SUSPENDED"
    agent.suspendedReason = reason.take(300)
    agent.updatedBy = actorId
    return view(agentRepository.save(agent))
  }

  @Transactional
  fun invoke(
    agentCode: String,
    tool: String,
    payload: Map<String, Any?>,
    actorId: UUID?,
  ): InvocationResult {
    val agent = agentRepository.findByCode(agentCode) ?: throw IllegalArgumentException("AGENT_NOT_FOUND")
    require(agent.status == "ACTIVE") { "AGENT_NOT_ACTIVE" }
    require(tool in toolsOf(agent)) { "AGENT_TOOL_NOT_ALLOWED: $tool" }
    val spent = spentToday(agent.id!!)
    require(spent + COST_PER_CALL <= agent.dailyCostCapUsd) { "AGENT_COST_CAP_REACHED" }
    val app = appRepository.findById(agent.appId).orElseThrow { IllegalArgumentException("DEVELOPER_APP_NOT_FOUND") }
    val detail =
      when (tool) {
        "ping" -> {
          "pong"
        }

        "create_task" -> {
          val title = payload["title"] as? String ?: throw IllegalArgumentException("AGENT_TASK_TITLE_REQUIRED")
          val hospitalId = app.hospitalId ?: throw IllegalStateException("AGENT_APP_NOT_TENANT_BOUND")
          val task =
            taskService.createTask(
              TaskCreateDto(
                hospitalId = hospitalId,
                title = title.take(200),
                description = payload["description"] as? String,
                assigneeId = null,
                assignerId = null,
              ),
              actorId ?: app.id!!,
            )
          "task ${task.id}"
        }

        else -> {
          throw IllegalArgumentException("AGENT_TOOL_NOT_IN_REGISTRY: $tool")
        }
      }
    val after = recordSpend(agent.id!!)
    invocationRepository.save(
      AgentInvocation(
        agentId = agent.id!!,
        tool = tool,
        status = "OK",
        detail = detail.take(400),
        costUsd = COST_PER_CALL,
      ).also { it.createdBy = actorId },
    )
    return InvocationResult(agent.code, tool, "OK", detail, after)
  }

  fun invocations(agentId: UUID): List<InvocationView> =
    invocationRepository.findByAgentIdOrderByCreatedAtDesc(agentId).map {
      InvocationView(it.id, it.tool, it.status, it.detail, it.costUsd, it.createdAt)
    }

  /** Used by the marketplace: a listing points at an agent by code, not by internal id. */
  fun agentByCode(code: String): ThirdPartyAgent? = agentRepository.findByCode(code)

  private fun find(agentId: UUID): ThirdPartyAgent = agentRepository.findById(agentId).orElseThrow { IllegalArgumentException("AGENT_NOT_FOUND") }

  private fun toolsOf(agent: ThirdPartyAgent): List<String> =
    agent.toolAllowlist
      .split(',')
      .map { it.trim() }
      .filter { it.isNotEmpty() }

  private fun spendKey(agentId: UUID): String = "squamed:agent:spend:$agentId:${LocalDate.now(ZoneOffset.UTC).format(DAY)}"

  private fun spentToday(agentId: UUID): BigDecimal = redis.opsForValue().get(spendKey(agentId))?.toBigDecimalOrNull() ?: BigDecimal.ZERO

  private fun recordSpend(agentId: UUID): BigDecimal {
    val key = spendKey(agentId)
    val next = spentToday(agentId) + COST_PER_CALL
    redis.opsForValue().set(key, next.toPlainString(), Duration.ofDays(2))
    return next
  }

  private fun view(agent: ThirdPartyAgent): AgentView =
    AgentView(
      id = agent.id,
      appId = agent.appId,
      code = agent.code,
      name = agent.name,
      description = agent.description,
      status = agent.status,
      tools = toolsOf(agent),
      events =
        agent.eventSubscriptions
          ?.split(',')
          ?.map { it.trim() }
          ?.filter { it.isNotEmpty() } ?: emptyList(),
      dailyCostCapUsd = agent.dailyCostCapUsd,
      suspendedReason = agent.suspendedReason,
    )
}
