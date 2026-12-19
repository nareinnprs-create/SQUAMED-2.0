package com.squamed.core.platformops.service

import com.squamed.core.common.tenant.requireSameHospital
import com.squamed.core.platformops.api.IncidentEventRequest
import com.squamed.core.platformops.api.IncidentEventView
import com.squamed.core.platformops.api.IncidentRequest
import com.squamed.core.platformops.api.IncidentUpdateRequest
import com.squamed.core.platformops.api.IncidentView
import com.squamed.core.platformops.domain.OpsIncident
import com.squamed.core.platformops.domain.OpsIncidentEvent
import com.squamed.core.platformops.repository.OpsIncidentEventRepository
import com.squamed.core.platformops.repository.OpsIncidentRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

@Service
class IncidentService(
  private val incidentRepository: OpsIncidentRepository,
  private val eventRepository: OpsIncidentEventRepository,
) {
  private fun visible(
    hospitalId: UUID?,
    rowHospitalId: UUID?,
  ): Boolean = hospitalId == null || rowHospitalId == null || rowHospitalId == hospitalId

  @Transactional(readOnly = true)
  fun list(hospitalId: UUID?): List<IncidentView> =
    incidentRepository.findAllByOrderByDetectedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map { view(it, true) }

  @Transactional
  fun create(
    req: IncidentRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): IncidentView {
    require(req.title.isNotBlank()) { "INCIDENT_TITLE_REQUIRED" }
    val severity =
      req.severity
        .trim()
        .uppercase()
        .ifBlank { "SEV3" }
    require(severity in setOf("SEV1", "SEV2", "SEV3", "SEV4")) { "INCIDENT_SEVERITY_INVALID" }
    val now = Instant.now()
    val ref =
      "INC-" + now.atZone(ZoneOffset.UTC).format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-" +
        UUID
          .randomUUID()
          .toString()
          .take(6)
          .uppercase()
    val saved =
      incidentRepository.save(
        OpsIncident(
          hospitalId = hospitalId,
          incidentRef = ref,
          title = req.title.trim(),
          severity = severity,
          status = "OPEN",
          category =
            req.category
              .trim()
              .uppercase()
              .ifBlank { "SECURITY" },
          detectedAt = req.detectedAt ?: now,
          commander = req.commander?.trim()?.takeIf { it.isNotEmpty() },
          summary = req.summary,
          linkedAlertCode = req.linkedAlertCode?.trim()?.takeIf { it.isNotEmpty() },
        ).also { it.createdBy = actorId },
      )
    eventRepository.save(
      OpsIncidentEvent(
        hospitalId = hospitalId,
        incidentId = saved.id!!,
        eventType = "DECLARED",
        message = "Incident declared: ${saved.title} ($severity)",
        actorId = actorId,
      ).also { it.createdBy = actorId },
    )
    return view(saved, true)
  }

  @Transactional
  fun update(
    id: UUID,
    req: IncidentUpdateRequest,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): IncidentView {
    val row = incidentRepository.findById(id).orElseThrow { IllegalArgumentException("INCIDENT_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    val now = Instant.now()
    req.severity?.let { value ->
      val severity = value.trim().uppercase()
      require(severity in setOf("SEV1", "SEV2", "SEV3", "SEV4")) { "INCIDENT_SEVERITY_INVALID" }
      row.severity = severity
    }
    req.status?.let { value ->
      val status = value.trim().uppercase()
      require(status in setOf("OPEN", "ACKNOWLEDGED", "MITIGATED", "RESOLVED", "CLOSED")) { "INCIDENT_STATUS_INVALID" }
      row.status = status
      when (status) {
        "ACKNOWLEDGED" -> if (row.acknowledgedAt == null) row.acknowledgedAt = now
        "MITIGATED" -> if (row.mitigatedAt == null) row.mitigatedAt = now
        "RESOLVED", "CLOSED" -> if (row.resolvedAt == null) row.resolvedAt = now
        else -> Unit
      }
    }
    req.commander?.let { row.commander = it.trim().takeIf { v -> v.isNotEmpty() } }
    req.summary?.let { row.summary = it }
    req.rootCause?.let { row.rootCause = it }
    req.actions?.let { row.actions = it }
    row.updatedBy = actorId
    val saved = incidentRepository.save(row)
    eventRepository.save(
      OpsIncidentEvent(
        hospitalId = saved.hospitalId,
        incidentId = saved.id!!,
        eventType = "STATUS_UPDATE",
        message = "Incident updated to ${saved.status}/${saved.severity}",
        actorId = actorId,
      ).also { it.createdBy = actorId },
    )
    return view(saved, true)
  }

  @Transactional
  fun addEvent(
    id: UUID,
    req: IncidentEventRequest,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): IncidentEventView {
    val row = incidentRepository.findById(id).orElseThrow { IllegalArgumentException("INCIDENT_NOT_FOUND") }
    requireSameHospital(boundHospitalId, row.hospitalId)
    require(req.message.isNotBlank()) { "INCIDENT_EVENT_MESSAGE_REQUIRED" }
    val saved =
      eventRepository.save(
        OpsIncidentEvent(
          hospitalId = row.hospitalId,
          incidentId = row.id!!,
          eventType =
            req.eventType
              .trim()
              .uppercase()
              .ifBlank { "UPDATE" },
          message = req.message.trim(),
          actorId = actorId,
          occurredAt = Instant.now(),
        ).also { it.createdBy = actorId },
      )
    return eventView(saved)
  }

  private fun view(
    row: OpsIncident,
    includeEvents: Boolean,
  ): IncidentView {
    val events = if (includeEvents) eventRepository.findByIncidentIdOrderByOccurredAtAsc(row.id!!).map(::eventView) else emptyList()
    return IncidentView(
      id = row.id,
      hospitalId = row.hospitalId,
      incidentRef = row.incidentRef,
      title = row.title,
      severity = row.severity,
      status = row.status,
      category = row.category,
      detectedAt = row.detectedAt,
      acknowledgedAt = row.acknowledgedAt,
      mitigatedAt = row.mitigatedAt,
      resolvedAt = row.resolvedAt,
      commander = row.commander,
      summary = row.summary,
      rootCause = row.rootCause,
      actions = row.actions,
      linkedAlertCode = row.linkedAlertCode,
      events = events,
    )
  }

  private fun eventView(row: OpsIncidentEvent) =
    IncidentEventView(
      id = row.id,
      incidentId = row.incidentId,
      eventType = row.eventType,
      message = row.message,
      actorId = row.actorId,
      occurredAt = row.occurredAt,
    )
}
