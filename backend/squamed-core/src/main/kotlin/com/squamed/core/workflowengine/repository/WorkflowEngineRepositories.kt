package com.squamed.core.workflowengine.repository

import com.squamed.core.workflowengine.domain.WorkflowEngineSlaEscalation
import com.squamed.core.workflowengine.domain.WorkflowEngineSlaTimer
import com.squamed.core.workflowengine.domain.WorkflowEngineStateDefinition
import com.squamed.core.workflowengine.domain.WorkflowEngineStateMachine
import com.squamed.core.workflowengine.domain.WorkflowEngineTransitionDefinition
import com.squamed.core.workflowengine.domain.WorkflowEngineTransitionLog
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface WorkflowEngineStateMachineRepository : JpaRepository<WorkflowEngineStateMachine, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<WorkflowEngineStateMachine>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): WorkflowEngineStateMachine?

  fun findByHospitalIdAndMachineCode(
    hospitalId: UUID,
    machineCode: String,
  ): WorkflowEngineStateMachine?
}

interface WorkflowEngineStateDefinitionRepository : JpaRepository<WorkflowEngineStateDefinition, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<WorkflowEngineStateDefinition>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): WorkflowEngineStateDefinition?
}

interface WorkflowEngineTransitionDefinitionRepository : JpaRepository<WorkflowEngineTransitionDefinition, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<WorkflowEngineTransitionDefinition>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): WorkflowEngineTransitionDefinition?
}

interface WorkflowEngineTransitionLogRepository : JpaRepository<WorkflowEngineTransitionLog, UUID> {
  fun findByHospitalIdOrderByOccurredAtDesc(hospitalId: UUID): List<WorkflowEngineTransitionLog>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): WorkflowEngineTransitionLog?
}

interface WorkflowEngineSlaTimerRepository : JpaRepository<WorkflowEngineSlaTimer, UUID> {
  fun findByHospitalIdOrderByDueAtAsc(hospitalId: UUID): List<WorkflowEngineSlaTimer>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): WorkflowEngineSlaTimer?
}

interface WorkflowEngineSlaEscalationRepository : JpaRepository<WorkflowEngineSlaEscalation, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<WorkflowEngineSlaEscalation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): WorkflowEngineSlaEscalation?
}
