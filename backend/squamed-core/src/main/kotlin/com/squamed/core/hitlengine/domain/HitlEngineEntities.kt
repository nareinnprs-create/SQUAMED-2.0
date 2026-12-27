package com.squamed.core.hitlengine.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "routing_rule", schema = "hitlengine")
class HitlEngineRoutingRule(
  hospitalId: UUID,
  @Column(name = "rule_code", nullable = false, length = 60)
  var ruleCode: String,
  @Column(name = "domain", nullable = false, length = 60)
  var domain: String,
  @Column(name = "trigger_action", length = 80)
  var triggerAction: String? = null,
  @Column(name = "approver_role", nullable = false, length = 60)
  var approverRole: String,
  @Column(name = "escalation_role", length = 60)
  var escalationRole: String? = null,
  @Column(name = "sla_minutes", nullable = false)
  var slaMinutes: Int = 60,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "routing_request", schema = "hitlengine")
class HitlEngineRoutingRequest(
  hospitalId: UUID,
  @Column(name = "rule_id")
  var ruleId: UUID? = null,
  @Column(name = "domain", nullable = false, length = 60)
  var domain: String,
  @Column(name = "entity_ref", nullable = false, length = 160)
  var entityRef: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "assigned_role", length = 60)
  var assignedRole: String? = null,
  @Column(name = "assigned_user")
  var assignedUser: UUID? = null,
  @Column(name = "due_at")
  var dueAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "routing_step", schema = "hitlengine")
class HitlEngineRoutingStep(
  hospitalId: UUID,
  @Column(name = "request_id")
  var requestId: UUID? = null,
  @Column(name = "step_order", nullable = false)
  var stepOrder: Int = 1,
  @Column(name = "approver_role", length = 60)
  var approverRole: String? = null,
  @Column(name = "approver_user")
  var approverUser: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "decided_at")
  var decidedAt: Instant? = null,
  @Column(name = "comment", columnDefinition = "text")
  var comment: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "delegation_rule", schema = "hitlengine")
class HitlEngineDelegationRule(
  hospitalId: UUID,
  @Column(name = "delegator_role", nullable = false, length = 60)
  var delegatorRole: String,
  @Column(name = "delegate_role", nullable = false, length = 60)
  var delegateRole: String,
  @Column(name = "domain", length = 60)
  var domain: String? = null,
  @Column(name = "starts_at", nullable = false)
  var startsAt: Instant,
  @Column(name = "ends_at", nullable = false)
  var endsAt: Instant,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "sla_breach", schema = "hitlengine")
class HitlEngineSlaBreach(
  hospitalId: UUID,
  @Column(name = "request_id")
  var requestId: UUID? = null,
  @Column(name = "breached_at", nullable = false)
  var breachedAt: Instant = Instant.now(),
  @Column(name = "escalated_to_role", length = 60)
  var escalatedToRole: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "routing_audit", schema = "hitlengine")
class HitlEngineRoutingAudit(
  hospitalId: UUID,
  @Column(name = "request_id")
  var requestId: UUID? = null,
  @Column(name = "action", nullable = false, length = 80)
  var action: String,
  @Column(name = "actor_id")
  var actorId: UUID? = null,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
