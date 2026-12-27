package com.squamed.core.workflowengine.api

import com.squamed.core.workflowengine.domain.WorkflowEngineSlaEscalation
import com.squamed.core.workflowengine.domain.WorkflowEngineSlaTimer
import com.squamed.core.workflowengine.domain.WorkflowEngineStateDefinition
import com.squamed.core.workflowengine.domain.WorkflowEngineStateMachine
import com.squamed.core.workflowengine.domain.WorkflowEngineTransitionDefinition
import com.squamed.core.workflowengine.domain.WorkflowEngineTransitionLog
import java.time.Instant
import java.util.UUID

data class WorkflowEngineMachineDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val machineCode: String,
  val name: String,
  val entityType: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: WorkflowEngineStateMachine) =
      WorkflowEngineMachineDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        machineCode = entity.machineCode,
        name = entity.name,
        entityType = entity.entityType,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class WorkflowEngineMachineRequest(
  val machineCode: String? = null,
  val name: String? = null,
  val entityType: String? = null,
  val status: String? = null,
)

data class WorkflowEngineStatusRequest(
  val status: String? = null,
)

data class WorkflowEngineStateDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val machineId: UUID?,
  val stateCode: String,
  val label: String,
  val isInitial: Boolean,
  val isTerminal: Boolean,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: WorkflowEngineStateDefinition) =
      WorkflowEngineStateDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        machineId = entity.machineId,
        stateCode = entity.stateCode,
        label = entity.label,
        isInitial = entity.isInitial,
        isTerminal = entity.isTerminal,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class WorkflowEngineStateRequest(
  val machineId: UUID? = null,
  val stateCode: String? = null,
  val label: String? = null,
  val isInitial: Boolean? = null,
  val isTerminal: Boolean? = null,
  val status: String? = null,
)

data class WorkflowEngineTransitionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val machineId: UUID?,
  val fromState: String,
  val toState: String,
  val roleScope: String?,
  val guardExpression: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: WorkflowEngineTransitionDefinition) =
      WorkflowEngineTransitionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        machineId = entity.machineId,
        fromState = entity.fromState,
        toState = entity.toState,
        roleScope = entity.roleScope,
        guardExpression = entity.guardExpression,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class WorkflowEngineTransitionRequest(
  val machineId: UUID? = null,
  val fromState: String? = null,
  val toState: String? = null,
  val roleScope: String? = null,
  val guardExpression: String? = null,
  val status: String? = null,
)

data class WorkflowEngineTransitionLogDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val machineCode: String,
  val entityRef: String,
  val fromState: String,
  val toState: String,
  val actorId: UUID?,
  val status: String,
  val occurredAt: Instant?,
  val createdAt: Instant?,
) {
  companion object {
    fun from(entity: WorkflowEngineTransitionLog) =
      WorkflowEngineTransitionLogDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        machineCode = entity.machineCode,
        entityRef = entity.entityRef,
        fromState = entity.fromState,
        toState = entity.toState,
        actorId = entity.actorId,
        status = entity.status,
        occurredAt = entity.occurredAt,
        createdAt = entity.createdAt,
      )
  }
}

data class WorkflowEngineTransitionLogRequest(
  val machineCode: String? = null,
  val entityRef: String? = null,
  val fromState: String? = null,
  val toState: String? = null,
  val actorId: UUID? = null,
  val status: String? = null,
)

data class WorkflowEngineEvaluateRequest(
  val machineCode: String? = null,
  val entityRef: String? = null,
  val fromState: String? = null,
  val toState: String? = null,
  val actorId: UUID? = null,
  val roleScope: String? = null,
)

data class WorkflowEngineSlaTimerDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val machineCode: String,
  val entityRef: String,
  val dueAt: Instant?,
  val status: String,
  val breachedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: WorkflowEngineSlaTimer) =
      WorkflowEngineSlaTimerDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        machineCode = entity.machineCode,
        entityRef = entity.entityRef,
        dueAt = entity.dueAt,
        status = entity.status,
        breachedAt = entity.breachedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class WorkflowEngineSlaTimerRequest(
  val machineCode: String? = null,
  val entityRef: String? = null,
  val dueAt: Instant? = null,
  val status: String? = null,
)

data class WorkflowEngineSlaTimerStatusRequest(
  val status: String? = null,
)

data class WorkflowEngineEscalationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val timerId: UUID?,
  val escalateToRole: String?,
  val status: String,
  val escalatedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: WorkflowEngineSlaEscalation) =
      WorkflowEngineEscalationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        timerId = entity.timerId,
        escalateToRole = entity.escalateToRole,
        status = entity.status,
        escalatedAt = entity.escalatedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class WorkflowEngineEscalationRequest(
  val timerId: UUID? = null,
  val escalateToRole: String? = null,
  val status: String? = null,
  val escalatedAt: Instant? = null,
)

data class WorkflowEngineEscalationStatusRequest(
  val status: String? = null,
)
