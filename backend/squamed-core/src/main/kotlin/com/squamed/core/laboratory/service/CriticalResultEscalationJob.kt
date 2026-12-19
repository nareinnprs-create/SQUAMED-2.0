package com.squamed.core.laboratory.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.laboratory.domain.CriticalResultCommunication
import com.squamed.core.laboratory.repository.CriticalResultCommunicationRepository
import com.squamed.core.laboratory.repository.CriticalResultRepository
import com.squamed.core.task.api.TaskCreateDto
import com.squamed.core.task.service.TaskService
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

/**
 * H2.4: a critical result that nobody acknowledges escalates on a timer - the department head at the
 * SLA, the CMO at twice the SLA. The level is recorded so each step pushes exactly once; the push is
 * a task plus an event, never a silent log line.
 */
@Service
class CriticalResultEscalationJob(
  private val criticalResultRepository: CriticalResultRepository,
  private val criticalCommunicationRepository: CriticalResultCommunicationRepository,
  private val taskService: TaskService,
  private val eventPublisher: DomainEventPublisher,
) {
  private val logger = LoggerFactory.getLogger(javaClass)

  // The job runs with no signed-in user; the nil id marks it as the platform actor in the task trail.
  private val systemActor = UUID.fromString("00000000-0000-0000-0000-000000000000")

  @Scheduled(fixedDelayString = "\${squamed.lab.critical-escalation-ms:60000}")
  @Transactional
  fun escalate() {
    val now = Instant.now()
    val open = criticalResultRepository.findAllForHospital(null).filter { it.status == "OPEN" }
    for (result in open) {
      val minutesOpen = result.createdAt?.until(now, ChronoUnit.MINUTES) ?: 0
      val level =
        when {
          minutesOpen >= result.slaMinutes * 2L -> 2
          minutesOpen >= result.slaMinutes.toLong() -> 1
          else -> 0
        }
      if (level <= result.escalatedLevel) continue
      val role = if (level >= 2) "CMO" else "department head"
      taskService.createTask(
        TaskCreateDto(
          hospitalId = result.hospitalId,
          title = "Critical result escalation L$level ($role): ${result.testName} ${result.resultValue ?: ""}".trim(),
          description =
            "Lab result ${result.testName} ${result.resultValue ?: ""} on patient ${result.patientId} " +
              "has been open $minutesOpen min against a ${result.slaMinutes} min SLA. " +
              "Escalated to the $role.",
          priority = if (level >= 2) "critical" else "high",
          relatedType = "LAB_CRITICAL_RESULT",
          relatedId = result.id,
          dueAt = now,
        ),
        result.createdBy ?: systemActor,
      )
      val resultId = result.id ?: continue
      criticalCommunicationRepository.save(
        CriticalResultCommunication(
          hospitalId = result.hospitalId,
          criticalResultId = resultId,
          recipientType = if (level >= 2) "CMO" else "HOD",
          recipientName = role,
          channel = "IN_APP",
          status = "NOTIFIED",
          message = "Escalation L$level ($role): critical result ${result.testName} open $minutesOpen min",
          attemptedBy = systemActor,
          attemptedAt = now,
        ),
      )
      eventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "lab.critical_escalated",
          occurredAt = now,
          source = "laboratory-service",
          entityType = "critical_result",
          entityId = resultId,
          hospitalId = result.hospitalId,
          payload =
            mapOf(
              "patientId" to result.patientId,
              "testName" to result.testName,
              "level" to level,
              "minutesOpen" to minutesOpen,
            ),
        ),
      )
      result.escalatedLevel = level
      criticalResultRepository.save(result)
      logger.info("critical result {} escalated to level {}", resultId, level)
    }
  }
}
