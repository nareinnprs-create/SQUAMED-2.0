package com.squamed.core.hitlops.domain

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.common.domain.BaseEntity
import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "approval_request", schema = "hitlops")
class HitlApprovalRequest(
  hospitalId: UUID,
  @Column(name = "domain", nullable = false, length = 80)
  var domain: String,
  @Column(name = "entity_type", nullable = false, length = 80)
  var entityType: String,
  @Column(name = "entity_id")
  var entityId: UUID? = null,
  @Column(name = "title", nullable = false, length = 240)
  var title: String,
  @Column(name = "summary", columnDefinition = "text")
  var summary: String? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "payload", columnDefinition = "jsonb")
  var payload: JsonNode? = null,
  @Column(name = "requested_by")
  var requestedBy: UUID? = null,
  @Column(name = "requested_at", nullable = false)
  var requestedAt: Instant = Instant.now(),
  @Column(name = "assignee_role", length = 80)
  var assigneeRole: String? = null,
  @Column(name = "assignee_user_id")
  var assigneeUserId: UUID? = null,
  @Column(name = "priority", nullable = false, length = 20)
  var priority: String = "MEDIUM",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "due_at")
  var dueAt: Instant? = null,
  @Column(name = "decided_by")
  var decidedBy: UUID? = null,
  @Column(name = "decided_at")
  var decidedAt: Instant? = null,
  @Column(name = "decision_reason", columnDefinition = "text")
  var decisionReason: String? = null,
  @Column(name = "escalated_to")
  var escalatedTo: UUID? = null,
  @Column(name = "escalated_at")
  var escalatedAt: Instant? = null,
  @Column(name = "sla_minutes")
  var slaMinutes: Int? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "approval_step", schema = "hitlops")
class HitlApprovalStep(
  @Column(name = "request_id", nullable = false)
  var requestId: UUID,
  @Column(name = "step_order", nullable = false)
  var stepOrder: Int,
  @Column(name = "reviewer_role", length = 80)
  var reviewerRole: String? = null,
  @Column(name = "reviewer_user_id")
  var reviewerUserId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "decided_at")
  var decidedAt: Instant? = null,
  @Column(name = "comment", columnDefinition = "text")
  var comment: String? = null,
) : BaseEntity()

@Entity
@Table(name = "approval_rule", schema = "hitlops")
class HitlApprovalRule(
  hospitalId: UUID,
  @Column(name = "domain", nullable = false, length = 80)
  var domain: String,
  @Column(name = "rule_name", nullable = false, length = 160)
  var ruleName: String,
  @Column(name = "condition_summary", columnDefinition = "text")
  var conditionSummary: String? = null,
  @Column(name = "approver_role", nullable = false, length = 80)
  var approverRole: String,
  @Column(name = "escalation_role", length = 80)
  var escalationRole: String? = null,
  @Column(name = "sla_minutes", nullable = false)
  var slaMinutes: Int = 60,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "approval_delegation", schema = "hitlops")
class HitlApprovalDelegation(
  hospitalId: UUID,
  @Column(name = "delegator_user_id")
  var delegatorUserId: UUID? = null,
  @Column(name = "delegate_user_id")
  var delegateUserId: UUID? = null,
  @Column(name = "role_code", length = 80)
  var roleCode: String? = null,
  @Column(name = "starts_at", nullable = false)
  var startsAt: Instant,
  @Column(name = "ends_at", nullable = false)
  var endsAt: Instant,
  @Column(name = "active", nullable = false)
  var active: Boolean = true,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "approval_action_log", schema = "hitlops")
class HitlApprovalActionLog(
  @Column(name = "request_id", nullable = false)
  var requestId: UUID,
  @Column(name = "action", nullable = false, length = 60)
  var action: String,
  @Column(name = "actor_id")
  var actorId: UUID? = null,
  @Column(name = "comment", columnDefinition = "text")
  var comment: String? = null,
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
) : BaseEntity()
