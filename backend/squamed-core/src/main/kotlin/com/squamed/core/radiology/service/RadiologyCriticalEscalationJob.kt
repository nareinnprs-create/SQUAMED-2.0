package com.squamed.core.radiology.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.radiology.domain.CriticalFindingCommunication
import com.squamed.core.radiology.repository.CriticalFindingCommunicationRepository
import com.squamed.core.radiology.repository.RadiologyCriticalFindingRepository
import com.squamed.core.task.api.TaskCreateDto
import com.squamed.core.task.service.TaskService
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import java.util.UUID

/** Closed-loop escalation for radiology critical findings: HOD at the SLA, CMO at twice the SLA. */
@Service
class RadiologyCriticalEscalationJob(
  private val criticalFindingRepository: RadiologyCriticalFindingRepository,
  private val criticalCommunicationRepository: CriticalFindingCommunicationRepository,
  private val taskService: TaskService,
  private val eventPublisher: DomainEventPublisher,
) {
  private val logger = LoggerFactory.getLogger(javaClass)
  private val systemActor = UUID.fromString("00000000-0000-0000-0000-000000000000")

  @Scheduled(fixedDelayString = "\${squamed.radiology.critical-escalation-ms:60000}")
  @Transactional
  fun escalate() {
    val now = Instant.now()
    val open = criticalFindingRepository.findAllForHospital(null, "OPEN")
    for (finding in open) {
      val minutesOpen = Duration.between(finding.raisedAt, now).toMinutes()
      val level =
        when {
          minutesOpen >= finding.slaMinutes * 2L -> 2
          minutesOpen >= finding.slaMinutes.toLong() -> 1
          else -> 0
        }
      if (level <= finding.escalatedLevel) continue
      val role = if (level >= 2) "CMO" else "department head"
      taskService.createTask(
        TaskCreateDto(
          hospitalId = finding.hospitalId,
          title = "Critical imaging finding escalation L$level ($role)".take(200),
          description =
            "Critical finding ${finding.severity} has been open $minutesOpen min against a ${finding.slaMinutes} min SLA. " +
              "Escalated to the $role.",
          priority = if (level >= 2) "critical" else "high",
          relatedType = "RAD_CRITICAL_FINDING",
          relatedId = finding.id,
          dueAt = now,
        ),
        finding.raisedBy ?: systemActor,
      )
      val findingId = finding.id ?: continue
      criticalCommunicationRepository.save(
        CriticalFindingCommunication(
          hospitalId = finding.hospitalId,
          criticalFindingId = findingId,
          recipientType = if (level >= 2) "CMO" else "HOD",
          recipientName = role,
          channel = "IN_APP",
          status = "NOTIFIED",
          message = "Escalation L$level ($role): critical imaging finding open $minutesOpen min",
          attemptedBy = systemActor,
          attemptedAt = now,
        ),
      )
      eventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "radiology.critical_escalated",
          occurredAt = now,
          source = "radiology-service",
          entityType = "critical_finding",
          entityId = findingId,
          hospitalId = finding.hospitalId,
          payload = mapOf("findingId" to findingId, "level" to level, "minutesOpen" to minutesOpen),
        ),
      )
      finding.escalatedLevel = level
      criticalFindingRepository.save(finding)
      logger.info("radiology critical finding {} escalated to level {}", findingId, level)
    }
  }
}
