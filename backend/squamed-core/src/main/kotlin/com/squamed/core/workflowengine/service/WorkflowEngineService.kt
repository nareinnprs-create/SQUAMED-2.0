package com.squamed.core.workflowengine.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.workflowengine.api.WorkflowEngineEscalationDto
import com.squamed.core.workflowengine.api.WorkflowEngineEscalationRequest
import com.squamed.core.workflowengine.api.WorkflowEngineEscalationStatusRequest
import com.squamed.core.workflowengine.api.WorkflowEngineEvaluateRequest
import com.squamed.core.workflowengine.api.WorkflowEngineMachineDto
import com.squamed.core.workflowengine.api.WorkflowEngineMachineRequest
import com.squamed.core.workflowengine.api.WorkflowEngineSlaTimerDto
import com.squamed.core.workflowengine.api.WorkflowEngineSlaTimerRequest
import com.squamed.core.workflowengine.api.WorkflowEngineSlaTimerStatusRequest
import com.squamed.core.workflowengine.api.WorkflowEngineStateDto
import com.squamed.core.workflowengine.api.WorkflowEngineStateRequest
import com.squamed.core.workflowengine.api.WorkflowEngineStatusRequest
import com.squamed.core.workflowengine.api.WorkflowEngineTransitionDto
import com.squamed.core.workflowengine.api.WorkflowEngineTransitionLogDto
import com.squamed.core.workflowengine.api.WorkflowEngineTransitionLogRequest
import com.squamed.core.workflowengine.api.WorkflowEngineTransitionRequest
import com.squamed.core.workflowengine.domain.WorkflowEngineSlaEscalation
import com.squamed.core.workflowengine.domain.WorkflowEngineSlaTimer
import com.squamed.core.workflowengine.domain.WorkflowEngineStateDefinition
import com.squamed.core.workflowengine.domain.WorkflowEngineStateMachine
import com.squamed.core.workflowengine.domain.WorkflowEngineTransitionDefinition
import com.squamed.core.workflowengine.domain.WorkflowEngineTransitionLog
import com.squamed.core.workflowengine.repository.WorkflowEngineSlaEscalationRepository
import com.squamed.core.workflowengine.repository.WorkflowEngineSlaTimerRepository
import com.squamed.core.workflowengine.repository.WorkflowEngineStateDefinitionRepository
import com.squamed.core.workflowengine.repository.WorkflowEngineStateMachineRepository
import com.squamed.core.workflowengine.repository.WorkflowEngineTransitionDefinitionRepository
import com.squamed.core.workflowengine.repository.WorkflowEngineTransitionLogRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class WorkflowEngineService(
  private val machineRepository: WorkflowEngineStateMachineRepository,
  private val stateRepository: WorkflowEngineStateDefinitionRepository,
  private val transitionRepository: WorkflowEngineTransitionDefinitionRepository,
  private val logRepository: WorkflowEngineTransitionLogRepository,
  private val timerRepository: WorkflowEngineSlaTimerRepository,
  private val escalationRepository: WorkflowEngineSlaEscalationRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val DEFINITION_STATUSES = setOf("ACTIVE", "INACTIVE")
    val LOG_STATUSES = setOf("SUCCESS", "REJECTED")
    val TIMER_STATUSES = setOf("RUNNING", "BREACHED", "STOPPED")
    val ESCALATION_STATUSES = setOf("PENDING", "SENT", "ACKNOWLEDGED")
  }

  // --- Machines -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun machines(
    hospitalId: UUID,
    status: String?,
  ): List<WorkflowEngineMachineDto> {
    val st = normalizeOptional(status)
    if (st != null) require(st in DEFINITION_STATUSES) { "WORKFLOWENGINE_MACHINE_STATUS_INVALID" }
    return machineRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { WorkflowEngineMachineDto.from(it) }
  }

  @Transactional
  fun createMachine(
    hospitalId: UUID,
    req: WorkflowEngineMachineRequest,
  ): WorkflowEngineMachineDto {
    val code = requiredCode(req.machineCode, "WORKFLOWENGINE_MACHINE_CODE_INVALID", 80)
    val name = requiredText(req.name, "WORKFLOWENGINE_MACHINE_NAME_INVALID", 200)
    val entityType = requiredCode(req.entityType, "WORKFLOWENGINE_ENTITY_TYPE_INVALID", 80)
    val status = normalizeOptional(req.status) ?: "ACTIVE"
    require(status in DEFINITION_STATUSES) { "WORKFLOWENGINE_MACHINE_STATUS_INVALID" }
    require(machineRepository.findByHospitalIdAndMachineCode(hospitalId, code) == null) { "WORKFLOWENGINE_MACHINE_EXISTS" }
    val saved =
      machineRepository.save(
        WorkflowEngineStateMachine(
          hospitalId = hospitalId,
          machineCode = code,
          name = name,
          entityType = entityType,
          status = status,
        ),
      )
    return WorkflowEngineMachineDto.from(saved)
  }

  @Transactional
  fun updateMachineStatus(
    id: UUID,
    hospitalId: UUID,
    req: WorkflowEngineStatusRequest,
  ): WorkflowEngineMachineDto {
    val status = normalizeRequired(req.status, "WORKFLOWENGINE_MACHINE_STATUS_INVALID")
    require(status in DEFINITION_STATUSES) { "WORKFLOWENGINE_MACHINE_STATUS_INVALID" }
    val machine =
      machineRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("WORKFLOWENGINE_MACHINE_NOT_FOUND")
    machine.status = status
    return WorkflowEngineMachineDto.from(machineRepository.save(machine))
  }

  // --- States ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun states(
    hospitalId: UUID,
    machineId: UUID?,
    status: String?,
  ): List<WorkflowEngineStateDto> {
    val st = normalizeOptional(status)
    if (st != null) require(st in DEFINITION_STATUSES) { "WORKFLOWENGINE_STATE_STATUS_INVALID" }
    return stateRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { machineId == null || it.machineId == machineId }
      .filter { st == null || it.status == st }
      .map { WorkflowEngineStateDto.from(it) }
  }

  @Transactional
  fun createState(
    hospitalId: UUID,
    req: WorkflowEngineStateRequest,
  ): WorkflowEngineStateDto {
    req.machineId?.let { requireMachine(hospitalId, it) }
    val code = requiredCode(req.stateCode, "WORKFLOWENGINE_STATE_CODE_INVALID", 80)
    val label = requiredText(req.label, "WORKFLOWENGINE_STATE_LABEL_INVALID", 200)
    val status = normalizeOptional(req.status) ?: "ACTIVE"
    require(status in DEFINITION_STATUSES) { "WORKFLOWENGINE_STATE_STATUS_INVALID" }
    val saved =
      stateRepository.save(
        WorkflowEngineStateDefinition(
          hospitalId = hospitalId,
          machineId = req.machineId,
          stateCode = code,
          label = label,
          isInitial = req.isInitial ?: false,
          isTerminal = req.isTerminal ?: false,
          status = status,
        ),
      )
    return WorkflowEngineStateDto.from(saved)
  }

  @Transactional
  fun updateStateStatus(
    id: UUID,
    hospitalId: UUID,
    req: WorkflowEngineStatusRequest,
  ): WorkflowEngineStateDto {
    val status = normalizeRequired(req.status, "WORKFLOWENGINE_STATE_STATUS_INVALID")
    require(status in DEFINITION_STATUSES) { "WORKFLOWENGINE_STATE_STATUS_INVALID" }
    val state =
      stateRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("WORKFLOWENGINE_STATE_NOT_FOUND")
    state.status = status
    return WorkflowEngineStateDto.from(stateRepository.save(state))
  }

  // --- Transitions ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun transitions(
    hospitalId: UUID,
    machineId: UUID?,
    status: String?,
  ): List<WorkflowEngineTransitionDto> {
    val st = normalizeOptional(status)
    if (st != null) require(st in DEFINITION_STATUSES) { "WORKFLOWENGINE_TRANSITION_STATUS_INVALID" }
    return transitionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { machineId == null || it.machineId == machineId }
      .filter { st == null || it.status == st }
      .map { WorkflowEngineTransitionDto.from(it) }
  }

  @Transactional
  fun createTransition(
    hospitalId: UUID,
    req: WorkflowEngineTransitionRequest,
  ): WorkflowEngineTransitionDto {
    req.machineId?.let { requireMachine(hospitalId, it) }
    val fromState = requiredCode(req.fromState, "WORKFLOWENGINE_TRANSITION_FROM_INVALID", 80)
    val toState = requiredCode(req.toState, "WORKFLOWENGINE_TRANSITION_TO_INVALID", 80)
    val status = normalizeOptional(req.status) ?: "ACTIVE"
    require(status in DEFINITION_STATUSES) { "WORKFLOWENGINE_TRANSITION_STATUS_INVALID" }
    val saved =
      transitionRepository.save(
        WorkflowEngineTransitionDefinition(
          hospitalId = hospitalId,
          machineId = req.machineId,
          fromState = fromState,
          toState = toState,
          roleScope = normalizeOptional(req.roleScope)?.take(120),
          guardExpression = req.guardExpression?.trim()?.ifEmpty { null },
          status = status,
        ),
      )
    return WorkflowEngineTransitionDto.from(saved)
  }

  @Transactional
  fun updateTransitionStatus(
    id: UUID,
    hospitalId: UUID,
    req: WorkflowEngineStatusRequest,
  ): WorkflowEngineTransitionDto {
    val status = normalizeRequired(req.status, "WORKFLOWENGINE_TRANSITION_STATUS_INVALID")
    require(status in DEFINITION_STATUSES) { "WORKFLOWENGINE_TRANSITION_STATUS_INVALID" }
    val transition =
      transitionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("WORKFLOWENGINE_TRANSITION_NOT_FOUND")
    transition.status = status
    return WorkflowEngineTransitionDto.from(transitionRepository.save(transition))
  }

  // --- Transition logs ------------------------------------------------------
  @Transactional(readOnly = true)
  fun transitionLogs(
    hospitalId: UUID,
    machineCode: String?,
    entityRef: String?,
    status: String?,
  ): List<WorkflowEngineTransitionLogDto> {
    val st = normalizeOptional(status)
    if (st != null) require(st in LOG_STATUSES) { "WORKFLOWENGINE_LOG_STATUS_INVALID" }
    val code = normalizeOptional(machineCode)
    val entity = entityRef?.trim()?.ifEmpty { null }
    return logRepository
      .findByHospitalIdOrderByOccurredAtDesc(hospitalId)
      .filter { code == null || it.machineCode == code }
      .filter { entity == null || it.entityRef == entity }
      .filter { st == null || it.status == st }
      .map { WorkflowEngineTransitionLogDto.from(it) }
  }

  @Transactional
  fun createTransitionLog(
    hospitalId: UUID,
    req: WorkflowEngineTransitionLogRequest,
  ): WorkflowEngineTransitionLogDto {
    val code = requiredCode(req.machineCode, "WORKFLOWENGINE_MACHINE_CODE_INVALID", 80)
    val entityRef = requiredText(req.entityRef, "WORKFLOWENGINE_ENTITY_REF_INVALID", 160)
    val fromState = requiredCode(req.fromState, "WORKFLOWENGINE_TRANSITION_FROM_INVALID", 80)
    val toState = requiredCode(req.toState, "WORKFLOWENGINE_TRANSITION_TO_INVALID", 80)
    val status = normalizeOptional(req.status) ?: "SUCCESS"
    require(status in LOG_STATUSES) { "WORKFLOWENGINE_LOG_STATUS_INVALID" }
    val saved =
      logRepository.save(
        WorkflowEngineTransitionLog(
          hospitalId = hospitalId,
          machineCode = code,
          entityRef = entityRef,
          fromState = fromState,
          toState = toState,
          actorId = req.actorId,
          status = status,
          occurredAt = Instant.now(),
        ),
      )
    return WorkflowEngineTransitionLogDto.from(saved)
  }

  // --- Evaluate -------------------------------------------------------------
  @Transactional
  fun evaluate(
    hospitalId: UUID,
    req: WorkflowEngineEvaluateRequest,
  ): WorkflowEngineTransitionLogDto {
    val code = requiredCode(req.machineCode, "WORKFLOWENGINE_MACHINE_CODE_INVALID", 80)
    val entityRef = requiredText(req.entityRef, "WORKFLOWENGINE_ENTITY_REF_INVALID", 160)
    val fromState = requiredCode(req.fromState, "WORKFLOWENGINE_TRANSITION_FROM_INVALID", 80)
    val toState = requiredCode(req.toState, "WORKFLOWENGINE_TRANSITION_TO_INVALID", 80)
    val roleScope = normalizeOptional(req.roleScope)
    val machine =
      machineRepository.findByHospitalIdAndMachineCode(hospitalId, code)
        ?: throw IllegalArgumentException("WORKFLOWENGINE_MACHINE_NOT_FOUND")
    val candidates =
      transitionRepository
        .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
        .filter { it.status == "ACTIVE" }
        .filter { it.machineId == null || it.machineId == machine.id }
        .filter { it.fromState == fromState && it.toState == toState }
    val allowed =
      machine.status == "ACTIVE" &&
        candidates.any { transition ->
          val scope =
            transition.roleScope
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null }
          scope == null || scope == roleScope
        }
    val log =
      logRepository.save(
        WorkflowEngineTransitionLog(
          hospitalId = hospitalId,
          machineCode = code,
          entityRef = entityRef,
          fromState = fromState,
          toState = toState,
          actorId = req.actorId,
          status = if (allowed) "SUCCESS" else "REJECTED",
          occurredAt = Instant.now(),
        ),
      )
    if (allowed) {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "workflowengine.transitioned",
          occurredAt = Instant.now(),
          source = "workflowengine",
          entityType = "transition_log",
          entityId = log.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "transitionLogId" to log.id,
              "machineCode" to code,
              "entityRef" to entityRef,
              "fromState" to fromState,
              "toState" to toState,
              "actorId" to req.actorId,
              "roleScope" to roleScope,
            ),
        ),
      )
    }
    return WorkflowEngineTransitionLogDto.from(log)
  }

  // --- SLA timers -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun slaTimers(
    hospitalId: UUID,
    machineCode: String?,
    entityRef: String?,
    status: String?,
  ): List<WorkflowEngineSlaTimerDto> {
    val st = normalizeOptional(status)
    if (st != null) require(st in TIMER_STATUSES) { "WORKFLOWENGINE_TIMER_STATUS_INVALID" }
    val code = normalizeOptional(machineCode)
    val entity = entityRef?.trim()?.ifEmpty { null }
    return timerRepository
      .findByHospitalIdOrderByDueAtAsc(hospitalId)
      .filter { code == null || it.machineCode == code }
      .filter { entity == null || it.entityRef == entity }
      .filter { st == null || it.status == st }
      .map { WorkflowEngineSlaTimerDto.from(it) }
  }

  @Transactional
  fun createSlaTimer(
    hospitalId: UUID,
    req: WorkflowEngineSlaTimerRequest,
  ): WorkflowEngineSlaTimerDto {
    val code = requiredCode(req.machineCode, "WORKFLOWENGINE_MACHINE_CODE_INVALID", 80)
    val entityRef = requiredText(req.entityRef, "WORKFLOWENGINE_ENTITY_REF_INVALID", 160)
    val dueAt = req.dueAt ?: throw IllegalArgumentException("WORKFLOWENGINE_TIMER_DUE_AT_REQUIRED")
    val status = normalizeOptional(req.status) ?: "RUNNING"
    require(status in TIMER_STATUSES) { "WORKFLOWENGINE_TIMER_STATUS_INVALID" }
    val now = Instant.now()
    val saved =
      timerRepository.save(
        WorkflowEngineSlaTimer(
          hospitalId = hospitalId,
          machineCode = code,
          entityRef = entityRef,
          dueAt = dueAt,
          status = status,
          breachedAt = if (status == "BREACHED") now else null,
        ),
      )
    if (status == "BREACHED") publishSlaBreached(saved)
    return WorkflowEngineSlaTimerDto.from(saved)
  }

  @Transactional
  fun updateSlaTimerStatus(
    id: UUID,
    hospitalId: UUID,
    req: WorkflowEngineSlaTimerStatusRequest,
  ): WorkflowEngineSlaTimerDto {
    val status = normalizeRequired(req.status, "WORKFLOWENGINE_TIMER_STATUS_INVALID")
    require(status in TIMER_STATUSES) { "WORKFLOWENGINE_TIMER_STATUS_INVALID" }
    val timer =
      timerRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("WORKFLOWENGINE_TIMER_NOT_FOUND")
    val wasBreached = timer.status == "BREACHED"
    timer.status = status
    if (status == "BREACHED") {
      if (timer.breachedAt == null) timer.breachedAt = Instant.now()
    } else {
      timer.breachedAt = null
    }
    val saved = timerRepository.save(timer)
    if (status == "BREACHED" && !wasBreached) publishSlaBreached(saved)
    return WorkflowEngineSlaTimerDto.from(saved)
  }

  private fun publishSlaBreached(timer: WorkflowEngineSlaTimer) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "workflowengine.sla_breached",
        occurredAt = Instant.now(),
        source = "workflowengine",
        entityType = "sla_timer",
        entityId = timer.id,
        hospitalId = timer.hospitalId,
        payload =
          mapOf(
            "timerId" to timer.id,
            "machineCode" to timer.machineCode,
            "entityRef" to timer.entityRef,
            "dueAt" to timer.dueAt,
            "breachedAt" to timer.breachedAt,
          ),
      ),
    )
  }

  // --- Escalations ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun escalations(
    hospitalId: UUID,
    status: String?,
    timerId: UUID?,
  ): List<WorkflowEngineEscalationDto> {
    val st = normalizeOptional(status)
    if (st != null) require(st in ESCALATION_STATUSES) { "WORKFLOWENGINE_ESCALATION_STATUS_INVALID" }
    return escalationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { timerId == null || it.timerId == timerId }
      .filter { st == null || it.status == st }
      .map { WorkflowEngineEscalationDto.from(it) }
  }

  @Transactional
  fun createEscalation(
    hospitalId: UUID,
    req: WorkflowEngineEscalationRequest,
  ): WorkflowEngineEscalationDto {
    req.timerId?.let { timerId ->
      timerRepository.findByIdAndHospitalId(timerId, hospitalId)
        ?: throw IllegalArgumentException("WORKFLOWENGINE_TIMER_NOT_FOUND")
    }
    val status = normalizeOptional(req.status) ?: "PENDING"
    require(status in ESCALATION_STATUSES) { "WORKFLOWENGINE_ESCALATION_STATUS_INVALID" }
    val saved =
      escalationRepository.save(
        WorkflowEngineSlaEscalation(
          hospitalId = hospitalId,
          timerId = req.timerId,
          escalateToRole = normalizeOptional(req.escalateToRole)?.take(120),
          status = status,
          escalatedAt = req.escalatedAt ?: if (status == "SENT" || status == "ACKNOWLEDGED") Instant.now() else null,
        ),
      )
    return WorkflowEngineEscalationDto.from(saved)
  }

  @Transactional
  fun updateEscalationStatus(
    id: UUID,
    hospitalId: UUID,
    req: WorkflowEngineEscalationStatusRequest,
  ): WorkflowEngineEscalationDto {
    val status = normalizeRequired(req.status, "WORKFLOWENGINE_ESCALATION_STATUS_INVALID")
    require(status in ESCALATION_STATUSES) { "WORKFLOWENGINE_ESCALATION_STATUS_INVALID" }
    val escalation =
      escalationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("WORKFLOWENGINE_ESCALATION_NOT_FOUND")
    escalation.status = status
    if ((status == "SENT" || status == "ACKNOWLEDGED") && escalation.escalatedAt == null) {
      escalation.escalatedAt = Instant.now()
    }
    return WorkflowEngineEscalationDto.from(escalationRepository.save(escalation))
  }

  // --- Summary --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val machines = machineRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val states = stateRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val transitions = transitionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val logs = logRepository.findByHospitalIdOrderByOccurredAtDesc(hospitalId)
    val timers = timerRepository.findByHospitalIdOrderByDueAtAsc(hospitalId)
    val escalations = escalationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "machines" to machines.size,
      "activeMachines" to machines.count { it.status == "ACTIVE" },
      "states" to states.size,
      "transitions" to transitions.size,
      "transitionLogs" to logs.size,
      "rejectedTransitions" to logs.count { it.status == "REJECTED" },
      "runningTimers" to timers.count { it.status == "RUNNING" },
      "breachedTimers" to timers.count { it.status == "BREACHED" },
      "pendingEscalations" to escalations.count { it.status == "PENDING" },
    )
  }

  // --- Helpers --------------------------------------------------------------
  private fun requireMachine(
    hospitalId: UUID,
    machineId: UUID,
  ) {
    machineRepository.findByIdAndHospitalId(machineId, hospitalId)
      ?: throw IllegalArgumentException("WORKFLOWENGINE_MACHINE_NOT_FOUND")
  }

  private fun normalizeOptional(value: String?): String? = value?.trim()?.uppercase()?.ifEmpty { null }

  private fun normalizeRequired(
    value: String?,
    code: String,
  ): String = normalizeOptional(value) ?: throw IllegalArgumentException(code)

  private fun requiredCode(
    value: String?,
    code: String,
    maxLength: Int,
  ): String {
    val normalized = normalizeRequired(value, code)
    require(normalized.length <= maxLength) { code }
    return normalized
  }

  private fun requiredText(
    value: String?,
    code: String,
    maxLength: Int,
  ): String {
    val trimmed = value?.trim().orEmpty()
    require(trimmed.isNotEmpty() && trimmed.length <= maxLength) { code }
    return trimmed
  }
}
