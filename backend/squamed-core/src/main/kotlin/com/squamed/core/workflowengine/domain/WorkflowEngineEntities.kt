package com.squamed.core.workflowengine.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "state_machine", schema = "workflowengine")
class WorkflowEngineStateMachine(
  hospitalId: UUID,
  @Column(name = "machine_code", nullable = false, length = 80)
  var machineCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "entity_type", nullable = false, length = 80)
  var entityType: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "state_definition", schema = "workflowengine")
class WorkflowEngineStateDefinition(
  hospitalId: UUID,
  @Column(name = "machine_id")
  var machineId: UUID? = null,
  @Column(name = "state_code", nullable = false, length = 80)
  var stateCode: String,
  @Column(name = "label", nullable = false, length = 200)
  var label: String,
  @Column(name = "is_initial", nullable = false)
  var isInitial: Boolean = false,
  @Column(name = "is_terminal", nullable = false)
  var isTerminal: Boolean = false,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "transition_definition", schema = "workflowengine")
class WorkflowEngineTransitionDefinition(
  hospitalId: UUID,
  @Column(name = "machine_id")
  var machineId: UUID? = null,
  @Column(name = "from_state", nullable = false, length = 80)
  var fromState: String,
  @Column(name = "to_state", nullable = false, length = 80)
  var toState: String,
  @Column(name = "role_scope", length = 120)
  var roleScope: String? = null,
  @Column(name = "guard_expression", columnDefinition = "text")
  var guardExpression: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "transition_log", schema = "workflowengine")
class WorkflowEngineTransitionLog(
  hospitalId: UUID,
  @Column(name = "machine_code", nullable = false, length = 80)
  var machineCode: String,
  @Column(name = "entity_ref", nullable = false, length = 160)
  var entityRef: String,
  @Column(name = "from_state", nullable = false, length = 80)
  var fromState: String,
  @Column(name = "to_state", nullable = false, length = 80)
  var toState: String,
  @Column(name = "actor_id")
  var actorId: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "SUCCESS",
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "sla_timer", schema = "workflowengine")
class WorkflowEngineSlaTimer(
  hospitalId: UUID,
  @Column(name = "machine_code", nullable = false, length = 80)
  var machineCode: String,
  @Column(name = "entity_ref", nullable = false, length = 160)
  var entityRef: String,
  @Column(name = "due_at", nullable = false)
  var dueAt: Instant,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RUNNING",
  @Column(name = "breached_at")
  var breachedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "sla_escalation", schema = "workflowengine")
class WorkflowEngineSlaEscalation(
  hospitalId: UUID,
  @Column(name = "timer_id")
  var timerId: UUID? = null,
  @Column(name = "escalate_to_role", length = 120)
  var escalateToRole: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "escalated_at")
  var escalatedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
