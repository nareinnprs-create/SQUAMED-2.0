package com.squamed.core.journeyops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.journeyops.api.JourneyOpsBottleneckDto
import com.squamed.core.journeyops.api.JourneyOpsBottleneckRequest
import com.squamed.core.journeyops.api.JourneyOpsDefinitionDto
import com.squamed.core.journeyops.api.JourneyOpsDefinitionRequest
import com.squamed.core.journeyops.api.JourneyOpsEventDto
import com.squamed.core.journeyops.api.JourneyOpsEventRequest
import com.squamed.core.journeyops.api.JourneyOpsRunDto
import com.squamed.core.journeyops.api.JourneyOpsRunRequest
import com.squamed.core.journeyops.api.JourneyOpsRunStepDto
import com.squamed.core.journeyops.api.JourneyOpsRunStepRequest
import com.squamed.core.journeyops.api.JourneyOpsStatusRequest
import com.squamed.core.journeyops.api.JourneyOpsStepDto
import com.squamed.core.journeyops.api.JourneyOpsStepRequest
import com.squamed.core.journeyops.domain.JourneyOpsBottleneck
import com.squamed.core.journeyops.domain.JourneyOpsDefinition
import com.squamed.core.journeyops.domain.JourneyOpsEvent
import com.squamed.core.journeyops.domain.JourneyOpsRun
import com.squamed.core.journeyops.domain.JourneyOpsRunStep
import com.squamed.core.journeyops.domain.JourneyOpsStep
import com.squamed.core.journeyops.repository.JourneyOpsBottleneckRepository
import com.squamed.core.journeyops.repository.JourneyOpsDefinitionRepository
import com.squamed.core.journeyops.repository.JourneyOpsEventRepository
import com.squamed.core.journeyops.repository.JourneyOpsRunRepository
import com.squamed.core.journeyops.repository.JourneyOpsRunStepRepository
import com.squamed.core.journeyops.repository.JourneyOpsStepRepository
import com.squamed.core.patient.repository.PatientRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class JourneyOpsService(
  private val definitionRepository: JourneyOpsDefinitionRepository,
  private val stepRepository: JourneyOpsStepRepository,
  private val runRepository: JourneyOpsRunRepository,
  private val runStepRepository: JourneyOpsRunStepRepository,
  private val eventRepository: JourneyOpsEventRepository,
  private val bottleneckRepository: JourneyOpsBottleneckRepository,
  private val patientRecordRepository: PatientRecordRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val DEFINITION_TYPES = setOf("OPD", "ED", "IPD", "OT", "DIAGNOSTICS", "PHARMACY", "BILLING", "PATIENT")
    val DEFINITION_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    val STEP_STATUSES = setOf("ACTIVE", "INACTIVE")
    val RUN_STATUSES = setOf("IN_PROGRESS", "COMPLETED", "ABANDONED")
    val RUN_STEP_STATUSES = setOf("PENDING", "IN_PROGRESS", "COMPLETED", "SKIPPED")
    val BOTTLENECK_STATUSES = setOf("OPEN", "REVIEWED", "RESOLVED")
  }

  // --- Definitions ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun definitions(
    hospitalId: UUID,
    status: String?,
    journeyType: String?,
  ): List<JourneyOpsDefinitionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DEFINITION_STATUSES) { "JOURNEYOPS_DEFINITION_STATUS_INVALID" }
    val type = journeyType?.trim()?.uppercase()?.ifEmpty { null }
    if (type != null) require(type in DEFINITION_TYPES) { "JOURNEYOPS_DEFINITION_TYPE_INVALID" }
    return definitionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { type == null || it.journeyType == type }
      .map { JourneyOpsDefinitionDto.from(it) }
  }

  @Transactional
  fun createDefinition(
    hospitalId: UUID,
    req: JourneyOpsDefinitionRequest,
  ): JourneyOpsDefinitionDto {
    val code =
      req.journeyCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(code.isNotEmpty() && code.length <= 40) { "JOURNEYOPS_DEFINITION_CODE_INVALID" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "JOURNEYOPS_DEFINITION_NAME_INVALID" }
    val type =
      req.journeyType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type in DEFINITION_TYPES) { "JOURNEYOPS_DEFINITION_TYPE_INVALID" }
    val saved =
      definitionRepository.save(
        JourneyOpsDefinition(
          hospitalId = hospitalId,
          journeyCode = code,
          name = name,
          journeyType = type,
          status = "DRAFT",
        ),
      )
    return JourneyOpsDefinitionDto.from(saved)
  }

  @Transactional
  fun updateDefinitionStatus(
    id: UUID,
    hospitalId: UUID,
    req: JourneyOpsStatusRequest,
  ): JourneyOpsDefinitionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in DEFINITION_STATUSES) { "JOURNEYOPS_DEFINITION_STATUS_INVALID" }
    val definition =
      definitionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("JOURNEYOPS_DEFINITION_NOT_FOUND")
    definition.status = status
    return JourneyOpsDefinitionDto.from(definitionRepository.save(definition))
  }

  // --- Steps ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun steps(
    hospitalId: UUID,
    journeyId: UUID?,
    status: String?,
  ): List<JourneyOpsStepDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in STEP_STATUSES) { "JOURNEYOPS_STEP_STATUS_INVALID" }
    return stepRepository
      .findByHospitalIdOrderByStepOrderAsc(hospitalId)
      .filter { journeyId == null || it.journeyId == journeyId }
      .filter { st == null || it.status == st }
      .map { JourneyOpsStepDto.from(it) }
  }

  @Transactional
  fun createStep(
    hospitalId: UUID,
    req: JourneyOpsStepRequest,
  ): JourneyOpsStepDto {
    val order = req.stepOrder ?: throw IllegalArgumentException("JOURNEYOPS_STEP_ORDER_REQUIRED")
    require(order >= 1) { "JOURNEYOPS_STEP_ORDER_INVALID" }
    val code =
      req.stepCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(code.isNotEmpty() && code.length <= 40) { "JOURNEYOPS_STEP_CODE_INVALID" }
    val name = req.stepName?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "JOURNEYOPS_STEP_NAME_INVALID" }
    req.journeyId?.let { findDefinition(hospitalId, it) }
    val sla = req.slaMinutes
    if (sla != null) require(sla > 0) { "JOURNEYOPS_STEP_SLA_INVALID" }
    val saved =
      stepRepository.save(
        JourneyOpsStep(
          hospitalId = hospitalId,
          journeyId = req.journeyId,
          stepOrder = order,
          stepCode = code,
          stepName = name,
          routePath =
            req.routePath
              ?.trim()
              ?.take(240)
              ?.ifEmpty { null },
          roleScope =
            req.roleScope
              ?.trim()
              ?.uppercase()
              ?.take(60)
              ?.ifEmpty { null },
          slaMinutes = sla,
          status = "ACTIVE",
        ),
      )
    return JourneyOpsStepDto.from(saved)
  }

  @Transactional
  fun updateStepStatus(
    id: UUID,
    hospitalId: UUID,
    req: JourneyOpsStatusRequest,
  ): JourneyOpsStepDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in STEP_STATUSES) { "JOURNEYOPS_STEP_STATUS_INVALID" }
    val step =
      stepRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("JOURNEYOPS_STEP_NOT_FOUND")
    step.status = status
    return JourneyOpsStepDto.from(stepRepository.save(step))
  }

  // --- Runs ----------------------------------------------------------------
  @Transactional(readOnly = true)
  fun runs(
    hospitalId: UUID,
    status: String?,
    patientId: UUID?,
    journeyId: UUID?,
  ): List<JourneyOpsRunDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RUN_STATUSES) { "JOURNEYOPS_RUN_STATUS_INVALID" }
    return runRepository
      .findByHospitalIdOrderByStartedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { patientId == null || it.patientId == patientId }
      .filter { journeyId == null || it.journeyId == journeyId }
      .map { JourneyOpsRunDto.from(it) }
  }

  @Transactional
  fun createRun(
    hospitalId: UUID,
    req: JourneyOpsRunRequest,
  ): JourneyOpsRunDto {
    req.journeyId?.let { findDefinition(hospitalId, it) }
    req.patientId?.let { findPatient(hospitalId, it) }
    val stepOrder = req.currentStepOrder ?: 1
    require(stepOrder >= 1) { "JOURNEYOPS_RUN_STEP_ORDER_INVALID" }
    val saved =
      runRepository.save(
        JourneyOpsRun(
          hospitalId = hospitalId,
          journeyId = req.journeyId,
          patientId = req.patientId,
          encounterId = req.encounterId,
          currentStepOrder = stepOrder,
          status = "IN_PROGRESS",
          startedAt = Instant.now(),
        ),
      )
    return JourneyOpsRunDto.from(saved)
  }

  @Transactional
  fun updateRunStatus(
    id: UUID,
    hospitalId: UUID,
    req: JourneyOpsStatusRequest,
  ): JourneyOpsRunDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RUN_STATUSES) { "JOURNEYOPS_RUN_STATUS_INVALID" }
    val run =
      runRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("JOURNEYOPS_RUN_NOT_FOUND")
    val previous = run.status
    run.status = status
    run.completedAt =
      when (status) {
        "COMPLETED", "ABANDONED" -> run.completedAt ?: Instant.now()
        else -> null
      }
    val saved = runRepository.save(run)
    if (status == "COMPLETED" && previous != "COMPLETED") publishRunCompleted(saved)
    return JourneyOpsRunDto.from(saved)
  }

  private fun publishRunCompleted(run: JourneyOpsRun) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "journeyops.run_completed",
        occurredAt = Instant.now(),
        source = "journeyops",
        entityType = "journey_run",
        entityId = run.id,
        hospitalId = run.hospitalId,
        payload =
          mapOf(
            "runId" to run.id,
            "journeyId" to run.journeyId,
            "patientId" to run.patientId,
            "encounterId" to run.encounterId,
            "status" to run.status,
            "location" to "JOURNEY_OPS",
          ),
      ),
    )
  }

  // --- Run steps -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun runSteps(
    hospitalId: UUID,
    runId: UUID?,
    status: String?,
  ): List<JourneyOpsRunStepDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RUN_STEP_STATUSES) { "JOURNEYOPS_RUN_STEP_STATUS_INVALID" }
    return runStepRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { runId == null || it.runId == runId }
      .filter { st == null || it.status == st }
      .map { JourneyOpsRunStepDto.from(it) }
  }

  @Transactional
  fun createRunStep(
    hospitalId: UUID,
    req: JourneyOpsRunStepRequest,
  ): JourneyOpsRunStepDto {
    req.runId?.let { runId ->
      runRepository.findByIdAndHospitalId(runId, hospitalId)
        ?: throw IllegalArgumentException("JOURNEYOPS_RUN_NOT_FOUND")
    }
    req.stepId?.let { stepId ->
      stepRepository.findByIdAndHospitalId(stepId, hospitalId)
        ?: throw IllegalArgumentException("JOURNEYOPS_STEP_NOT_FOUND")
    }
    val saved =
      runStepRepository.save(
        JourneyOpsRunStep(
          hospitalId = hospitalId,
          runId = req.runId,
          stepId = req.stepId,
          status = "PENDING",
        ),
      )
    return JourneyOpsRunStepDto.from(saved)
  }

  @Transactional
  fun updateRunStepStatus(
    id: UUID,
    hospitalId: UUID,
    req: JourneyOpsStatusRequest,
  ): JourneyOpsRunStepDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RUN_STEP_STATUSES) { "JOURNEYOPS_RUN_STEP_STATUS_INVALID" }
    val runStep =
      runStepRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("JOURNEYOPS_RUN_STEP_NOT_FOUND")
    val now = Instant.now()
    runStep.status = status
    when (status) {
      "IN_PROGRESS" -> {
        if (runStep.startedAt == null) runStep.startedAt = now
        runStep.completedAt = null
      }

      "COMPLETED", "SKIPPED" -> {
        if (runStep.startedAt == null) runStep.startedAt = now
        runStep.completedAt = runStep.completedAt ?: now
      }

      "PENDING" -> {
        runStep.startedAt = null
        runStep.completedAt = null
        runStep.completedBy = null
      }
    }
    return JourneyOpsRunStepDto.from(runStepRepository.save(runStep))
  }

  // --- Events --------------------------------------------------------------
  @Transactional(readOnly = true)
  fun events(
    hospitalId: UUID,
    runId: UUID?,
    eventType: String?,
  ): List<JourneyOpsEventDto> {
    val type = eventType?.trim()?.uppercase()?.ifEmpty { null }
    return eventRepository
      .findByHospitalIdOrderByOccurredAtDesc(hospitalId)
      .filter { runId == null || it.runId == runId }
      .filter { type == null || it.eventType.uppercase() == type }
      .map { JourneyOpsEventDto.from(it) }
  }

  @Transactional
  fun createEvent(
    hospitalId: UUID,
    req: JourneyOpsEventRequest,
  ): JourneyOpsEventDto {
    val type =
      req.eventType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(type.isNotEmpty() && type.length <= 60) { "JOURNEYOPS_EVENT_TYPE_INVALID" }
    req.runId?.let { runId ->
      runRepository.findByIdAndHospitalId(runId, hospitalId)
        ?: throw IllegalArgumentException("JOURNEYOPS_RUN_NOT_FOUND")
    }
    val saved =
      eventRepository.save(
        JourneyOpsEvent(
          hospitalId = hospitalId,
          runId = req.runId,
          eventType = type,
          detail = req.detail?.trim()?.ifEmpty { null },
          occurredAt = Instant.now(),
          status = "RECORDED",
        ),
      )
    return JourneyOpsEventDto.from(saved)
  }

  // --- Bottlenecks ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun bottlenecks(
    hospitalId: UUID,
    status: String?,
    journeyId: UUID?,
  ): List<JourneyOpsBottleneckDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in BOTTLENECK_STATUSES) { "JOURNEYOPS_BOTTLENECK_STATUS_INVALID" }
    return bottleneckRepository
      .findByHospitalIdOrderByMeasuredAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { journeyId == null || it.journeyId == journeyId }
      .map { JourneyOpsBottleneckDto.from(it) }
  }

  @Transactional
  fun createBottleneck(
    hospitalId: UUID,
    req: JourneyOpsBottleneckRequest,
  ): JourneyOpsBottleneckDto {
    val stepCode =
      req.stepCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(stepCode.isNotEmpty() && stepCode.length <= 40) { "JOURNEYOPS_BOTTLENECK_STEP_CODE_INVALID" }
    val avgMinutes = req.avgMinutes ?: BigDecimal.ZERO
    require(avgMinutes >= BigDecimal.ZERO) { "JOURNEYOPS_BOTTLENECK_AVG_MINUTES_INVALID" }
    val breachCount = req.breachCount ?: 0
    require(breachCount >= 0) { "JOURNEYOPS_BOTTLENECK_BREACH_COUNT_INVALID" }
    req.journeyId?.let { findDefinition(hospitalId, it) }
    val saved =
      bottleneckRepository.save(
        JourneyOpsBottleneck(
          hospitalId = hospitalId,
          journeyId = req.journeyId,
          stepCode = stepCode,
          avgMinutes = avgMinutes,
          breachCount = breachCount,
          status = "OPEN",
          measuredAt = Instant.now(),
        ),
      )
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "journeyops.bottleneck_opened",
        occurredAt = Instant.now(),
        source = "journeyops",
        entityType = "journey_bottleneck",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "bottleneckId" to saved.id,
            "journeyId" to saved.journeyId,
            "stepCode" to saved.stepCode,
            "avgMinutes" to saved.avgMinutes,
            "breachCount" to saved.breachCount,
            "status" to saved.status,
            "location" to "JOURNEY_OPS",
          ),
      ),
    )
    return JourneyOpsBottleneckDto.from(saved)
  }

  @Transactional
  fun updateBottleneckStatus(
    id: UUID,
    hospitalId: UUID,
    req: JourneyOpsStatusRequest,
  ): JourneyOpsBottleneckDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in BOTTLENECK_STATUSES) { "JOURNEYOPS_BOTTLENECK_STATUS_INVALID" }
    val bottleneck =
      bottleneckRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("JOURNEYOPS_BOTTLENECK_NOT_FOUND")
    bottleneck.status = status
    return JourneyOpsBottleneckDto.from(bottleneckRepository.save(bottleneck))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val definitions = definitionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val steps = stepRepository.findByHospitalIdOrderByStepOrderAsc(hospitalId)
    val runs = runRepository.findByHospitalIdOrderByStartedAtDesc(hospitalId)
    val bottlenecks = bottleneckRepository.findByHospitalIdOrderByMeasuredAtDesc(hospitalId)
    val runSteps = runStepRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val events = eventRepository.findByHospitalIdOrderByOccurredAtDesc(hospitalId)
    return mapOf(
      "activeDefinitions" to definitions.count { it.status == "ACTIVE" },
      "activeSteps" to steps.count { it.status == "ACTIVE" },
      "runsInProgress" to runs.count { it.status == "IN_PROGRESS" },
      "completedRuns" to runs.count { it.status == "COMPLETED" },
      "openBottlenecks" to bottlenecks.count { it.status == "OPEN" },
      "pendingRunSteps" to runSteps.count { it.status == "PENDING" || it.status == "IN_PROGRESS" },
      "recordedEvents" to events.size,
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun findDefinition(
    hospitalId: UUID,
    id: UUID,
  ): JourneyOpsDefinition =
    definitionRepository.findByIdAndHospitalId(id, hospitalId)
      ?: throw IllegalArgumentException("JOURNEYOPS_DEFINITION_NOT_FOUND")

  private fun findPatient(
    hospitalId: UUID,
    patientId: UUID,
  ) {
    val patient =
      patientRecordRepository.findById(patientId).orElseThrow {
        IllegalArgumentException("JOURNEYOPS_PATIENT_NOT_FOUND")
      }
    require(patient.hospitalId == null || patient.hospitalId == hospitalId) { "JOURNEYOPS_PATIENT_NOT_FOUND" }
  }
}
