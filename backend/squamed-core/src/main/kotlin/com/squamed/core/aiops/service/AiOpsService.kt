package com.squamed.core.aiops.service

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.aiops.api.AgentAuditView
import com.squamed.core.aiops.api.AgentRunRequest
import com.squamed.core.aiops.api.AgentRunResultView
import com.squamed.core.aiops.api.AgentRunView
import com.squamed.core.aiops.api.AiOpsSummaryView
import com.squamed.core.aiops.api.InsightStatusRequest
import com.squamed.core.aiops.api.InsightView
import com.squamed.core.aiops.domain.OpsAgentAudit
import com.squamed.core.aiops.domain.OpsAgentRun
import com.squamed.core.aiops.domain.OpsInsight
import com.squamed.core.aiops.repository.OpsAgentAuditRepository
import com.squamed.core.aiops.repository.OpsAgentRunRepository
import com.squamed.core.aiops.repository.OpsInsightRepository
import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

/**
 * AI Operations & Revenue Agents: deterministic rule-based scoring, no external LLM calls.
 * Every run produces a COMPLETED agent run, 1-3 insights and GENERATED audit rows.
 */
@Service
class AiOpsService(
  private val insightRepository: OpsInsightRepository,
  private val runRepository: OpsAgentRunRepository,
  private val auditRepository: OpsAgentAuditRepository,
  private val objectMapper: ObjectMapper,
  private val eventPublisher: DomainEventPublisher,
) {
  @Transactional
  fun runAgent(
    dto: AgentRunRequest,
    hospitalId: UUID,
    actorId: UUID,
  ): AgentRunResultView {
    val agentCode =
      dto.agentCode
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("AIOPS_AGENT_CODE_REQUIRED")
    if (agentCode !in AGENT_CODES) throw IllegalArgumentException("AIOPS_AGENT_CODE_INVALID")
    val triggerType =
      dto.triggerType
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "MANUAL"
    if (triggerType !in TRIGGER_TYPES) throw IllegalArgumentException("AIOPS_TRIGGER_TYPE_INVALID")

    val input = dto.input ?: objectMapper.createObjectNode()
    val generated = generate(agentCode, input)
    val now = Instant.now()

    val run =
      runRepository.save(
        OpsAgentRun(
          hospitalId = hospitalId,
          agentCode = agentCode,
          triggerType = triggerType,
          status = "COMPLETED",
          startedAt = now,
          completedAt = now,
          insightsCreated = generated.size,
          notes = dto.notes?.trim()?.ifEmpty { null },
        ).also {
          it.createdBy = actorId
          it.updatedBy = actorId
        },
      )

    val savedInsights =
      generated.map { draft ->
        val row =
          insightRepository.save(
            OpsInsight(
              hospitalId = hospitalId,
              insightType = draft.insightType,
              entityType = draft.entityType,
              entityId = draft.entityId,
              riskScore = round1(draft.riskScore),
              confidence = draft.confidence,
              recommendation = draft.recommendation,
              factors = objectMapper.valueToTree(draft.factors),
              status = "OPEN",
              modelName = MODEL_NAME,
              generatedAt = now,
            ).also {
              it.createdBy = actorId
              it.updatedBy = actorId
            },
          )
        recordAudit(
          hospitalId = hospitalId,
          runId = run.id,
          insightId = row.id,
          action = "GENERATED",
          actorId = actorId,
          details =
            mapOf(
              "agentCode" to agentCode,
              "triggerType" to triggerType,
              "insightType" to row.insightType,
              "riskScore" to row.riskScore,
            ),
        )
        row
      }

    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "aiops.agent_run_completed",
        occurredAt = now,
        source = "ai-ops-service",
        entityType = "ops_agent_run",
        entityId = run.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "runId" to run.id?.toString(),
            "agentCode" to agentCode,
            "triggerType" to triggerType,
            "insightsCreated" to savedInsights.size,
            "location" to "AI",
          ),
      ),
    )

    return AgentRunResultView(
      run = AgentRunView.from(run),
      insights = savedInsights.map { InsightView.from(it) },
    )
  }

  @Transactional(readOnly = true)
  fun listInsights(
    insightType: String?,
    status: String?,
    entityType: String?,
    hospitalId: UUID?,
  ): List<InsightView> {
    val normalizedType = insightType?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedType != null && normalizedType !in INSIGHT_TYPES) {
      throw IllegalArgumentException("AIOPS_INSIGHT_TYPE_INVALID")
    }
    val normalizedStatus = status?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedStatus != null && normalizedStatus !in INSIGHT_STATUSES) {
      throw IllegalArgumentException("AIOPS_STATUS_INVALID")
    }
    val normalizedEntity = entityType?.trim()?.uppercase()?.ifEmpty { null }
    return insightRepository.search(hospitalId, normalizedType, normalizedStatus, normalizedEntity).map { InsightView.from(it) }
  }

  @Transactional(readOnly = true)
  fun getInsight(
    id: UUID,
    hospitalId: UUID?,
  ): InsightView = InsightView.from(findInsight(id, hospitalId))

  @Transactional
  fun updateInsightStatus(
    id: UUID,
    dto: InsightStatusRequest,
    hospitalId: UUID?,
    actorId: UUID,
  ): InsightView {
    val nextStatus =
      dto.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: throw IllegalArgumentException("AIOPS_STATUS_REQUIRED")
    if (nextStatus !in REVIEW_ACTIONS) throw IllegalArgumentException("AIOPS_STATUS_INVALID")
    val row = findInsight(id, hospitalId)
    val now = Instant.now()
    row.status = nextStatus
    row.reviewedBy = actorId
    row.reviewedAt = now
    dto.notes?.let { row.notes = it.trim().ifEmpty { null } }
    row.updatedBy = actorId
    insightRepository.save(row)
    recordAudit(
      hospitalId = row.hospitalId,
      runId = null,
      insightId = row.id,
      action = nextStatus,
      actorId = actorId,
      details =
        mapOf(
          "insightType" to row.insightType,
          "riskScore" to row.riskScore,
          "notes" to row.notes,
        ),
    )
    return InsightView.from(row)
  }

  @Transactional(readOnly = true)
  fun listRuns(
    agentCode: String?,
    status: String?,
    hospitalId: UUID?,
  ): List<AgentRunView> {
    val normalizedAgent = agentCode?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedAgent != null && normalizedAgent !in AGENT_CODES) {
      throw IllegalArgumentException("AIOPS_AGENT_CODE_INVALID")
    }
    val normalizedStatus = status?.trim()?.uppercase()?.ifEmpty { null }
    if (normalizedStatus != null && normalizedStatus !in RUN_STATUSES) {
      throw IllegalArgumentException("AIOPS_RUN_STATUS_INVALID")
    }
    return runRepository.search(hospitalId, normalizedAgent, normalizedStatus).map { AgentRunView.from(it) }
  }

  @Transactional(readOnly = true)
  fun listAudit(
    insightId: UUID?,
    runId: UUID?,
    hospitalId: UUID?,
  ): List<AgentAuditView> = auditRepository.search(hospitalId, insightId, runId).map { AgentAuditView.from(it) }

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID?): AiOpsSummaryView {
    val insights = insightRepository.search(hospitalId, null, null, null)
    val open = insights.filter { it.status == "OPEN" }
    val openByType = INSIGHT_TYPES.associateWith { type -> open.count { it.insightType == type }.toLong() }
    val runs = runRepository.search(hospitalId, null, null)
    return AiOpsSummaryView(
      openInsights = open.size.toLong(),
      openInsightsByType = openByType,
      highRiskCount = open.count { it.riskScore >= HIGH_RISK_THRESHOLD }.toLong(),
      runsCompleted = runs.count { it.status == "COMPLETED" }.toLong(),
      actedCount = insights.count { it.status == "ACTED" }.toLong(),
      totalInsights = insights.size.toLong(),
      totalRuns = runs.size.toLong(),
    )
  }

  private fun findInsight(
    id: UUID,
    hospitalId: UUID?,
  ): OpsInsight {
    val row = insightRepository.findById(id).orElseThrow { IllegalArgumentException("AIOPS_INSIGHT_NOT_FOUND") }
    requireSameHospital(hospitalId, row.hospitalId)
    return row
  }

  private fun recordAudit(
    hospitalId: UUID,
    runId: UUID?,
    insightId: UUID?,
    action: String,
    actorId: UUID?,
    details: Map<String, Any?>,
  ) {
    auditRepository.save(
      OpsAgentAudit(
        hospitalId = hospitalId,
        runId = runId,
        insightId = insightId,
        action = action,
        actorId = actorId,
        details = objectMapper.valueToTree(details),
        occurredAt = Instant.now(),
      ),
    )
  }

  private data class GeneratedInsight(
    val insightType: String,
    val entityType: String,
    val entityId: UUID?,
    val riskScore: Double,
    val confidence: Double,
    val recommendation: String,
    val factors: Map<String, Any?>,
  )

  private fun generate(
    agentCode: String,
    input: JsonNode,
  ): List<GeneratedInsight> {
    val entityId = parseUuid(input.get("entityId")?.asText())
    return when (agentCode) {
      "DENIAL_RISK" -> {
        val claimAmount = num(input, "claimAmount", 50_000.0).coerceAtLeast(0.0)
        val denialHistory = num(input, "denialHistory", 0.0).coerceAtLeast(0.0)
        val risk = clamp(15.0 + (min(claimAmount, 500_000.0) / 500_000.0) * 35.0 + min(denialHistory, 5.0) * 10.0)
        buildList {
          add(
            GeneratedInsight(
              insightType = "DENIAL_RISK",
              entityType = "CLAIM",
              entityId = entityId,
              riskScore = risk,
              confidence = 0.82,
              recommendation =
                when {
                  risk >= 70.0 -> "Pre-authorise and attach supporting clinical documentation before submitting claim."
                  risk >= 40.0 -> "Run coding and documentation scrub before claim submission."
                  else -> "Proceed with standard claim submission and monitor remittance."
                },
              factors = mapOf("claimAmount" to claimAmount, "denialHistory" to denialHistory, "rule" to "DENIAL_RISK_V1"),
            ),
          )
          if (denialHistory >= 2.0) {
            add(
              GeneratedInsight(
                insightType = "DENIAL_RISK",
                entityType = "PAYER_ACCOUNT",
                entityId = entityId,
                riskScore = clamp(risk + 10.0),
                confidence = 0.8,
                recommendation = "Escalate recurring denials to the payer desk and review appeal history.",
                factors = mapOf("denialHistory" to denialHistory, "recurring" to true, "rule" to "DENIAL_RISK_V1"),
              ),
            )
          }
        }
      }

      "NO_SHOW" -> {
        val days = num(input, "daysToAppointment", 3.0).coerceAtLeast(0.0)
        val historyRate = num(input, "historicalNoShowRate", 0.15).let { if (it > 1.0) it / 100.0 else it }.coerceIn(0.0, 1.0)
        val risk = clamp(historyRate * 100.0 + max(0.0, 14.0 - days) * 2.0)
        buildList {
          add(
            GeneratedInsight(
              insightType = "NO_SHOW_RISK",
              entityType = "APPOINTMENT",
              entityId = entityId,
              riskScore = risk,
              confidence = 0.78,
              recommendation =
                when {
                  risk >= 60.0 -> "Call patient to confirm attendance and offer an alternative slot."
                  risk >= 30.0 -> "Send SMS reminder 24 hours before the appointment."
                  else -> "Standard appointment reminder."
                },
              factors = mapOf("daysToAppointment" to days, "historicalNoShowRate" to historyRate, "rule" to "NO_SHOW_V1"),
            ),
          )
          if (risk >= 60.0) {
            add(
              GeneratedInsight(
                insightType = "NO_SHOW_RISK",
                entityType = "APPOINTMENT_SLOT",
                entityId = entityId,
                riskScore = clamp(risk - 5.0),
                confidence = 0.75,
                recommendation = "Keep a standby patient list to backfill the high-risk slot.",
                factors = mapOf("daysToAppointment" to days, "slotBackfill" to true, "rule" to "NO_SHOW_V1"),
              ),
            )
          }
        }
      }

      "BED_FORECAST" -> {
        val occupancy = fraction(input, "bedOccupancy", 0.75)
        val projectedAdmissions = num(input, "projectedAdmissions", 8.0).coerceAtLeast(0.0)
        val projectedDischarges = num(input, "projectedDischarges", 6.0).coerceAtLeast(0.0)
        val risk = clamp(occupancy * 100.0 + max(0.0, projectedAdmissions - projectedDischarges) * 2.0)
        buildList {
          add(
            GeneratedInsight(
              insightType = "BED_FORECAST",
              entityType = "BED_POOL",
              entityId = entityId,
              riskScore = risk,
              confidence = 0.8,
              recommendation =
                when {
                  risk >= 85.0 -> "Open surge beds and defer elective admissions."
                  risk >= 70.0 -> "Accelerate planned discharges and review the bed board."
                  else -> "Maintain current bed allocation plan."
                },
              factors =
                mapOf(
                  "bedOccupancy" to occupancy,
                  "projectedAdmissions" to projectedAdmissions,
                  "projectedDischarges" to projectedDischarges,
                  "rule" to "BED_FORECAST_V1",
                ),
            ),
          )
          if (occupancy >= 0.85) {
            add(
              GeneratedInsight(
                insightType = "BED_FORECAST",
                entityType = "BED_ESCALATION",
                entityId = entityId,
                riskScore = clamp(risk + 5.0),
                confidence = 0.77,
                recommendation = "Activate escalation bed-management protocol for the next 48 hours.",
                factors = mapOf("bedOccupancy" to occupancy, "escalation" to true, "rule" to "BED_FORECAST_V1"),
              ),
            )
          }
        }
      }

      "OT_UTILISATION" -> {
        val availableMinutes = num(input, "availableMinutes", 480.0).coerceAtLeast(1.0)
        val bookedMinutes =
          if (input.has("bookedMinutes")) {
            num(input, "bookedMinutes", 0.0).coerceAtLeast(0.0)
          } else {
            fraction(input, if (input.has("otUtilisation")) "otUtilisation" else "utilisation", 0.72) * availableMinutes
          }
        val utilisation = (bookedMinutes / availableMinutes).coerceIn(0.0, 1.0)
        val risk = clamp((1.0 - utilisation) * 100.0)
        buildList {
          add(
            GeneratedInsight(
              insightType = "OT_UTILISATION",
              entityType = "OT_THEATRE",
              entityId = entityId,
              riskScore = risk,
              confidence = 0.76,
              recommendation =
                when {
                  risk >= 40.0 -> "Fill idle theatre slots with waitlisted elective cases."
                  risk >= 20.0 -> "Review start-time delays and theatre turnover time."
                  else -> "Theatre utilisation is within target range."
                },
              factors =
                mapOf(
                  "bookedMinutes" to bookedMinutes,
                  "availableMinutes" to availableMinutes,
                  "utilisation" to utilisation,
                  "rule" to "OT_UTILISATION_V1",
                ),
            ),
          )
          if (risk >= 40.0) {
            add(
              GeneratedInsight(
                insightType = "OT_UTILISATION",
                entityType = "OT_SCHEDULE",
                entityId = entityId,
                riskScore = clamp(risk - 10.0),
                confidence = 0.72,
                recommendation = "Rebalance the OT list across theatres to reduce idle time.",
                factors = mapOf("utilisation" to utilisation, "rebalance" to true, "rule" to "OT_UTILISATION_V1"),
              ),
            )
          }
        }
      }

      "INVENTORY" -> {
        val orStockQty = num(input, "orStockQty", 120.0).coerceAtLeast(0.0)
        val reorderLevel = num(input, "reorderLevel", 50.0).coerceAtLeast(1.0)
        val avgDailyUsage = num(input, "avgDailyUsage", 4.0).coerceAtLeast(0.1)
        val leadTimeDays = num(input, "leadTimeDays", 5.0).coerceAtLeast(1.0)
        val coverageDays = orStockQty / avgDailyUsage
        var risk = clamp((1.0 - min(coverageDays, leadTimeDays * 2.0) / (leadTimeDays * 2.0)) * 100.0)
        if (orStockQty <= reorderLevel) risk = max(risk, 75.0)
        buildList {
          add(
            GeneratedInsight(
              insightType = "INVENTORY_REORDER",
              entityType = "OR_STOCK_ITEM",
              entityId = entityId,
              riskScore = risk,
              confidence = 0.85,
              recommendation =
                when {
                  orStockQty <= reorderLevel -> "Raise a purchase order immediately to replenish OR stock."
                  risk >= 50.0 -> "Schedule replenishment before stock falls below reorder level."
                  else -> "Stock levels adequate; continue routine monitoring."
                },
              factors =
                mapOf(
                  "orStockQty" to orStockQty,
                  "reorderLevel" to reorderLevel,
                  "avgDailyUsage" to avgDailyUsage,
                  "leadTimeDays" to leadTimeDays,
                  "coverageDays" to round1(coverageDays),
                  "rule" to "INVENTORY_V1",
                ),
            ),
          )
          if (orStockQty <= reorderLevel * 0.5) {
            add(
              GeneratedInsight(
                insightType = "INVENTORY_REORDER",
                entityType = "OR_STOCK_TRANSFER",
                entityId = entityId,
                riskScore = 95.0,
                confidence = 0.88,
                recommendation = "Emergency stock transfer from satellite store to prevent OT cancellation.",
                factors = mapOf("orStockQty" to orStockQty, "reorderLevel" to reorderLevel, "emergency" to true, "rule" to "INVENTORY_V1"),
              ),
            )
          }
        }
      }

      "COLLECTION" -> {
        val revenue = num(input, "revenue", 1_000_000.0).coerceAtLeast(1.0)
        val outstanding = num(input, "outstanding", 250_000.0).coerceAtLeast(0.0)
        val agingDays = num(input, "agingDays", 30.0).coerceAtLeast(0.0)
        val ratio = outstanding / revenue
        val risk = clamp(ratio * 120.0 + max(0.0, agingDays - 30.0) * 0.5)
        val projected30DayCollection = round2(outstanding * (1.0 - risk / 200.0))
        buildList {
          add(
            GeneratedInsight(
              insightType = "COLLECTION_FORECAST",
              entityType = "REVENUE_CYCLE",
              entityId = entityId,
              riskScore = risk,
              confidence = 0.8,
              recommendation =
                when {
                  risk >= 60.0 -> "Escalate aged receivables and initiate payer follow-up."
                  risk >= 30.0 -> "Run weekly collection follow-up on outstanding invoices."
                  else -> "Collections are on track."
                },
              factors =
                mapOf(
                  "revenue" to revenue,
                  "outstanding" to outstanding,
                  "agingDays" to agingDays,
                  "projected30DayCollection" to projected30DayCollection,
                  "rule" to "COLLECTION_V1",
                ),
            ),
          )
          if (risk >= 60.0) {
            add(
              GeneratedInsight(
                insightType = "COLLECTION_FORECAST",
                entityType = "PAYER_RECEIVABLE",
                entityId = entityId,
                riskScore = clamp(risk + 5.0),
                confidence = 0.77,
                recommendation = "Prioritise high-value outstanding claims for immediate follow-up.",
                factors = mapOf("outstanding" to outstanding, "priority" to "HIGH", "rule" to "COLLECTION_V1"),
              ),
            )
          }
        }
      }

      "CODING" -> {
        val documentedCodes = num(input, "documentedCodes", 2.0).coerceAtLeast(0.0)
        val suggestedCodes = num(input, "suggestedCodes", 3.0).coerceAtLeast(0.0)
        val missingDocs = num(input, "missingDocs", 1.0).coerceAtLeast(0.0)
        val risk = clamp(missingDocs * 20.0 + max(0.0, suggestedCodes - documentedCodes) * 10.0)
        buildList {
          add(
            GeneratedInsight(
              insightType = "CODING_SUGGESTION",
              entityType = "ENCOUNTER",
              entityId = entityId,
              riskScore = risk,
              confidence = 0.74,
              recommendation =
                when {
                  missingDocs > 0.0 -> "Attach missing clinical documentation and review suggested codes before submission."
                  suggestedCodes > documentedCodes -> "Review suggested additional codes with the treating clinician."
                  else -> "Coding is consistent with documentation."
                },
              factors =
                mapOf(
                  "documentedCodes" to documentedCodes,
                  "suggestedCodes" to suggestedCodes,
                  "missingDocs" to missingDocs,
                  "rule" to "CODING_V1",
                ),
            ),
          )
          if (suggestedCodes > documentedCodes) {
            add(
              GeneratedInsight(
                insightType = "CODING_SUGGESTION",
                entityType = "CLAIM_CODING",
                entityId = entityId,
                riskScore = clamp(max(0.0, suggestedCodes - documentedCodes) * 15.0),
                confidence = 0.7,
                recommendation = "Validate additional procedure codes against operative notes.",
                factors = mapOf("suggestedCodes" to suggestedCodes, "documentedCodes" to documentedCodes, "rule" to "CODING_V1"),
              ),
            )
          }
        }
      }

      else -> {
        throw IllegalArgumentException("AIOPS_AGENT_CODE_INVALID")
      }
    }
  }

  private fun num(
    input: JsonNode,
    field: String,
    default: Double,
  ): Double {
    val node = input.get(field) ?: return default
    return when {
      node.isNumber -> node.asDouble()
      node.isTextual -> node.asText().trim().toDoubleOrNull() ?: default
      else -> default
    }
  }

  private fun fraction(
    input: JsonNode,
    field: String,
    default: Double,
  ): Double {
    val raw = num(input, field, default)
    return (if (raw > 1.0) raw / 100.0 else raw).coerceIn(0.0, 1.0)
  }

  private fun parseUuid(raw: String?): UUID? = raw?.trim()?.takeIf { it.isNotEmpty() }?.let { value -> runCatching { UUID.fromString(value) }.getOrNull() }

  private fun clamp(value: Double): Double = value.coerceIn(0.0, 100.0)

  private fun round1(value: Double): Double = BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).toDouble()

  private fun round2(value: Double): Double = BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()

  companion object {
    const val MODEL_NAME = "aiops-rules-v1"
    const val HIGH_RISK_THRESHOLD = 70.0
    val AGENT_CODES =
      setOf("DENIAL_RISK", "NO_SHOW", "BED_FORECAST", "OT_UTILISATION", "INVENTORY", "COLLECTION", "CODING")
    val TRIGGER_TYPES = setOf("SCHEDULED", "MANUAL", "EVENT")
    val RUN_STATUSES = setOf("RUNNING", "COMPLETED", "FAILED")
    val INSIGHT_TYPES =
      setOf("DENIAL_RISK", "NO_SHOW_RISK", "BED_FORECAST", "OT_UTILISATION", "INVENTORY_REORDER", "COLLECTION_FORECAST", "CODING_SUGGESTION")
    val INSIGHT_STATUSES = setOf("OPEN", "ACKNOWLEDGED", "ACTED", "DISMISSED")
    val REVIEW_ACTIONS = setOf("ACKNOWLEDGED", "ACTED", "DISMISSED")
  }
}
