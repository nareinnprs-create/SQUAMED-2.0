package com.squamed.core.ecosystem.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.util.UUID

// 08.02: a third-party agent. The platform owns the allow-list, the cost cap and the kill switch;
// the agent's own declarations are the starting point, not the enforcement.
@Entity
@Table(name = "third_party_agent", schema = "ecosystem")
class ThirdPartyAgent(
  @Column(name = "app_id", nullable = false)
  var appId: UUID,
  @Column(name = "code", nullable = false, length = 80)
  var code: String,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "description", length = 400)
  var description: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "tool_allowlist", nullable = false, columnDefinition = "TEXT")
  var toolAllowlist: String,
  @Column(name = "event_subscriptions", columnDefinition = "TEXT")
  var eventSubscriptions: String? = null,
  @Column(name = "daily_cost_cap_usd", nullable = false, precision = 10, scale = 2)
  var dailyCostCapUsd: BigDecimal = BigDecimal.ONE,
  @Column(name = "suspended_reason", length = 300)
  var suspendedReason: String? = null,
) : BaseEntity()

@Entity
@Table(name = "agent_invocation", schema = "ecosystem")
class AgentInvocation(
  @Column(name = "agent_id", nullable = false)
  var agentId: UUID,
  @Column(name = "tool", nullable = false, length = 80)
  var tool: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String,
  @Column(name = "detail", length = 400)
  var detail: String? = null,
  @Column(name = "cost_usd", nullable = false, precision = 10, scale = 4)
  var costUsd: BigDecimal = BigDecimal.ZERO,
) : BaseEntity()
