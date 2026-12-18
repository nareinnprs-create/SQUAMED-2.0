package com.squamed.core.qms.service

import com.squamed.core.qms.api.AuditChecklistCreateDto
import com.squamed.core.qms.api.AuditChecklistUpdateDto
import com.squamed.core.qms.api.AuditDetailView
import com.squamed.core.qms.api.AuditUpdateDto
import com.squamed.core.qms.api.IncidentCapaDto
import com.squamed.core.qms.api.IncidentCloseDto
import com.squamed.core.qms.api.IncidentCreateDto
import com.squamed.core.qms.api.IncidentUpdateDto
import com.squamed.core.qms.api.MeetingCreateDto
import com.squamed.core.qms.api.MeetingUpdateDto
import com.squamed.core.qms.domain.Capa
import com.squamed.core.qms.domain.QmsAudit
import com.squamed.core.qms.domain.QmsAuditChecklistItem
import com.squamed.core.qms.domain.QmsCommitteeMeeting
import com.squamed.core.qms.domain.QmsIncident
import com.squamed.core.qms.repository.CapaRepository
import com.squamed.core.qms.repository.QmsAuditChecklistItemRepository
import com.squamed.core.qms.repository.QmsAuditRepository
import com.squamed.core.qms.repository.QmsCommitteeMeetingRepository
import com.squamed.core.qms.repository.QmsIncidentRepository
import com.squamed.core.qms.repository.QmsIndicatorRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class QmsIncidentService(
  private val incidentRepository: QmsIncidentRepository,
  private val capaRepository: CapaRepository,
) {
  companion object {
    private val SEVERITIES = setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")
    private val STATUSES = setOf("OPEN", "INVESTIGATING", "CAPA_INITIATED", "CLOSED")
  }

  @Transactional
  fun create(
    hospitalId: UUID,
    dto: IncidentCreateDto,
    actorId: UUID?,
  ): QmsIncident {
    if (dto.title.isBlank()) throw IllegalArgumentException("INCIDENT_TITLE_REQUIRED")
    val severity = normalizeSeverity(dto.severity)
    val code =
      "INC-" +
        UUID
          .randomUUID()
          .toString()
          .take(8)
          .uppercase()
    return incidentRepository.save(
      QmsIncident(
        hospitalId = hospitalId,
        code = code,
        title = dto.title.trim(),
        description = dto.description?.trim()?.ifEmpty { null },
        incidentType = dto.incidentType?.trim()?.ifEmpty { null },
        severity = severity,
        occurredAt = dto.occurredAt ?: Instant.now(),
        location = dto.location?.trim()?.ifEmpty { null },
        patientId = dto.patientId,
        reportedBy = actorId,
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional(readOnly = true)
  fun list(
    hospitalId: UUID,
    status: String?,
    severity: String?,
  ): List<QmsIncident> {
    val rows =
      if (status.isNullOrBlank()) {
        incidentRepository.findByHospitalIdOrderByOccurredAtDesc(hospitalId)
      } else {
        val normalized = status.trim().uppercase()
        if (normalized !in STATUSES) throw IllegalArgumentException("INCIDENT_STATUS_INVALID")
        incidentRepository.findByHospitalIdAndStatusOrderByOccurredAtDesc(hospitalId, normalized)
      }
    return if (severity.isNullOrBlank()) rows else rows.filter { it.severity == severity.trim().uppercase() }
  }

  @Transactional(readOnly = true)
  fun get(
    id: UUID,
    hospitalId: UUID,
  ): QmsIncident = incidentRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("INCIDENT_NOT_FOUND")

  @Transactional
  fun update(
    id: UUID,
    hospitalId: UUID,
    dto: IncidentUpdateDto,
    actorId: UUID?,
  ): QmsIncident {
    val incident = get(id, hospitalId)
    if (incident.status == "CLOSED") throw IllegalStateException("INCIDENT_CLOSED")
    dto.title?.let {
      if (it.isBlank()) throw IllegalArgumentException("INCIDENT_TITLE_REQUIRED")
      incident.title = it.trim()
    }
    dto.description?.let { incident.description = it.trim().ifEmpty { null } }
    dto.incidentType?.let { incident.incidentType = it.trim().ifEmpty { null } }
    dto.severity?.let { incident.severity = normalizeSeverity(it) }
    dto.occurredAt?.let { incident.occurredAt = it }
    dto.location?.let { incident.location = it.trim().ifEmpty { null } }
    dto.patientId?.let { incident.patientId = it }
    dto.rootCause?.let { incident.rootCause = it.trim().ifEmpty { null } }
    dto.correctiveAction?.let { incident.correctiveAction = it.trim().ifEmpty { null } }
    dto.preventiveAction?.let { incident.preventiveAction = it.trim().ifEmpty { null } }
    dto.status?.let { applyStatus(incident, it) }
    incident.updatedBy = actorId
    return incidentRepository.save(incident)
  }

  @Transactional
  fun close(
    id: UUID,
    hospitalId: UUID,
    dto: IncidentCloseDto,
    actorId: UUID?,
  ): QmsIncident {
    val incident = get(id, hospitalId)
    if (incident.status == "CLOSED") throw IllegalStateException("INCIDENT_ALREADY_CLOSED")
    dto.rootCause?.let { incident.rootCause = it.trim().ifEmpty { null } }
    dto.correctiveAction?.let { incident.correctiveAction = it.trim().ifEmpty { null } }
    dto.preventiveAction?.let { incident.preventiveAction = it.trim().ifEmpty { null } }
    if (incident.rootCause.isNullOrBlank() && incident.correctiveAction.isNullOrBlank()) {
      throw IllegalArgumentException("INCIDENT_CLOSURE_REQUIRES_ROOT_CAUSE_OR_ACTION")
    }
    incident.status = "CLOSED"
    incident.closedAt = Instant.now()
    incident.updatedBy = actorId
    return incidentRepository.save(incident)
  }

  @Transactional
  fun createCapa(
    id: UUID,
    hospitalId: UUID,
    dto: IncidentCapaDto,
    actorId: UUID?,
  ): Capa {
    val incident = get(id, hospitalId)
    if (incident.capaId != null) throw IllegalStateException("INCIDENT_CAPA_EXISTS")
    val code =
      dto.code
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: ("CAPA-" + incident.code.removePrefix("INC-"))
    if (capaRepository.findByHospitalIdAndCode(hospitalId, code) != null) throw IllegalStateException("CAPA_CODE_EXISTS")
    val rootCause = dto.rootCause?.trim()?.ifEmpty { null } ?: incident.rootCause
    val corrective = dto.correctiveAction?.trim()?.ifEmpty { null } ?: incident.correctiveAction
    val preventive = dto.preventiveAction?.trim()?.ifEmpty { null } ?: incident.preventiveAction
    val action = corrective ?: preventive ?: "Investigate and remediate incident ${incident.code}"
    val capa =
      capaRepository.save(
        Capa(
          hospitalId = hospitalId,
          code = code,
          title = "CAPA for ${incident.title}",
          rootCause = rootCause,
          action = action,
          dueOn = dto.dueOn,
          correctiveAction = corrective,
          preventiveAction = preventive,
          severity = incident.severity,
          incidentId = incident.id,
        ).also { it.createdBy = actorId },
      )
    incident.capaId = capa.id
    if (incident.status != "CLOSED") incident.status = "CAPA_INITIATED"
    incident.updatedBy = actorId
    incidentRepository.save(incident)
    return capa
  }

  private fun applyStatus(
    incident: QmsIncident,
    raw: String,
  ) {
    val next = raw.trim().uppercase()
    if (next !in STATUSES) throw IllegalArgumentException("INCIDENT_STATUS_INVALID")
    if (next == "CLOSED") {
      if (incident.rootCause.isNullOrBlank() && incident.correctiveAction.isNullOrBlank()) {
        throw IllegalArgumentException("INCIDENT_CLOSURE_REQUIRES_ROOT_CAUSE_OR_ACTION")
      }
      incident.closedAt = incident.closedAt ?: Instant.now()
    } else {
      incident.closedAt = null
    }
    incident.status = next
  }

  private fun normalizeSeverity(raw: String?): String {
    val severity = (raw ?: "MEDIUM").trim().uppercase()
    if (severity !in SEVERITIES) throw IllegalArgumentException("INCIDENT_SEVERITY_INVALID")
    return severity
  }
}

@Service
class QmsAuditService(
  private val auditRepository: QmsAuditRepository,
  private val checklistRepository: QmsAuditChecklistItemRepository,
) {
  @Transactional(readOnly = true)
  fun detail(
    id: UUID,
    hospitalId: UUID,
  ): AuditDetailView {
    val audit = auditRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("AUDIT_NOT_FOUND")
    return AuditDetailView(audit, checklistRepository.findByAuditIdOrderByCreatedAtAsc(id))
  }

  @Transactional
  fun addChecklistItem(
    auditId: UUID,
    hospitalId: UUID,
    dto: AuditChecklistCreateDto,
    actorId: UUID?,
  ): QmsAuditChecklistItem {
    val audit = auditRepository.findByIdAndHospitalId(auditId, hospitalId) ?: throw IllegalArgumentException("AUDIT_NOT_FOUND")
    if (audit.status == "COMPLETED") throw IllegalStateException("AUDIT_ALREADY_COMPLETED")
    if (dto.item.isBlank()) throw IllegalArgumentException("AUDIT_CHECKLIST_ITEM_REQUIRED")
    return checklistRepository.save(
      QmsAuditChecklistItem(
        hospitalId = hospitalId,
        auditId = auditId,
        item = dto.item.trim(),
        compliant = dto.compliant,
        finding = dto.finding?.trim()?.ifEmpty { null },
        action = dto.action?.trim()?.ifEmpty { null },
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional
  fun updateChecklistItem(
    auditId: UUID,
    itemId: UUID,
    hospitalId: UUID,
    dto: AuditChecklistUpdateDto,
    actorId: UUID?,
  ): QmsAuditChecklistItem {
    val audit = auditRepository.findByIdAndHospitalId(auditId, hospitalId) ?: throw IllegalArgumentException("AUDIT_NOT_FOUND")
    if (audit.status == "COMPLETED") throw IllegalStateException("AUDIT_ALREADY_COMPLETED")
    val item = checklistRepository.findByIdAndHospitalId(itemId, hospitalId) ?: throw IllegalArgumentException("AUDIT_CHECKLIST_ITEM_NOT_FOUND")
    if (item.auditId != auditId) throw IllegalArgumentException("AUDIT_CHECKLIST_ITEM_NOT_FOUND")
    dto.compliant?.let { item.compliant = it }
    dto.finding?.let { item.finding = it.trim().ifEmpty { null } }
    dto.action?.let { item.action = it.trim().ifEmpty { null } }
    item.updatedBy = actorId
    return checklistRepository.save(item)
  }

  @Transactional
  fun update(
    id: UUID,
    hospitalId: UUID,
    dto: AuditUpdateDto,
    actorId: UUID?,
  ): QmsAudit {
    val audit = auditRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("AUDIT_NOT_FOUND")
    dto.title?.let {
      if (it.isBlank()) throw IllegalArgumentException("AUDIT_TITLE_REQUIRED")
      audit.title = it.trim()
    }
    dto.scheduledOn?.let { audit.scheduledOn = it }
    dto.findings?.let { audit.findings = it.trim().ifEmpty { null } }
    dto.status?.let {
      val next = it.trim().uppercase()
      if (next !in setOf("PLANNED", "IN_PROGRESS", "COMPLETED")) throw IllegalArgumentException("AUDIT_STATUS_INVALID")
      audit.status = next
      audit.completedAt = if (next == "COMPLETED") (audit.completedAt ?: Instant.now()) else null
    }
    audit.updatedBy = actorId
    return auditRepository.save(audit)
  }
}

@Service
class QmsMeetingService(
  private val meetingRepository: QmsCommitteeMeetingRepository,
) {
  @Transactional
  fun create(
    hospitalId: UUID,
    dto: MeetingCreateDto,
    actorId: UUID?,
  ): QmsCommitteeMeeting {
    if (dto.title.isBlank()) throw IllegalArgumentException("MEETING_TITLE_REQUIRED")
    return meetingRepository.save(
      QmsCommitteeMeeting(
        hospitalId = hospitalId,
        title = dto.title.trim(),
        committee = dto.committee?.trim()?.ifEmpty { null },
        scheduledOn = dto.scheduledOn,
        agenda = dto.agenda?.trim()?.ifEmpty { null },
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional(readOnly = true)
  fun list(hospitalId: UUID): List<QmsCommitteeMeeting> = meetingRepository.findByHospitalIdOrderByScheduledOnDesc(hospitalId)

  @Transactional
  fun update(
    id: UUID,
    hospitalId: UUID,
    dto: MeetingUpdateDto,
    actorId: UUID?,
  ): QmsCommitteeMeeting {
    val meeting = meetingRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("MEETING_NOT_FOUND")
    dto.title?.let {
      if (it.isBlank()) throw IllegalArgumentException("MEETING_TITLE_REQUIRED")
      meeting.title = it.trim()
    }
    dto.committee?.let { meeting.committee = it.trim().ifEmpty { null } }
    dto.scheduledOn?.let { meeting.scheduledOn = it }
    dto.agenda?.let { meeting.agenda = it.trim().ifEmpty { null } }
    dto.minutes?.let { meeting.minutes = it.trim().ifEmpty { null } }
    dto.actionItems?.let { meeting.actionItems = it.trim().ifEmpty { null } }
    dto.status?.let {
      val next = it.trim().uppercase()
      if (next !in setOf("SCHEDULED", "HELD", "CLOSED", "CANCELLED")) throw IllegalArgumentException("MEETING_STATUS_INVALID")
      meeting.status = next
      meeting.closedAt = if (next == "CLOSED" || next == "CANCELLED") (meeting.closedAt ?: Instant.now()) else null
    }
    meeting.updatedBy = actorId
    return meetingRepository.save(meeting)
  }
}

@Service
class QmsIndicatorDashboardService(
  private val indicatorRepository: QmsIndicatorRepository,
) {
  @Transactional(readOnly = true)
  fun dashboard(hospitalId: UUID): Map<String, Any?> {
    val rows =
      indicatorRepository.findByHospitalIdOrderByCodeAsc(hospitalId).map { indicator ->
        val variance = indicator.actual.subtract(indicator.target)
        val achievement =
          if (indicator.target.signum() == 0) {
            null
          } else {
            indicator.actual.multiply(BigDecimal.valueOf(100)).divide(indicator.target, 1, RoundingMode.HALF_UP)
          }
        mapOf(
          "id" to indicator.id,
          "code" to indicator.code,
          "name" to indicator.name,
          "period" to indicator.period,
          "target" to indicator.target,
          "actual" to indicator.actual,
          "variance" to variance,
          "achievementPct" to achievement,
          "status" to indicator.status,
        )
      }
    return mapOf(
      "rows" to rows,
      "total" to rows.size,
      "onTrack" to rows.count { (it["status"] as String) == "ON_TRACK" },
      "offTrack" to rows.count { (it["status"] as String) == "OFF_TRACK" },
    )
  }
}
