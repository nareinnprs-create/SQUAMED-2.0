package com.squamed.core.qms.api

import com.squamed.core.qms.domain.QmsAudit
import com.squamed.core.qms.domain.QmsAuditChecklistItem
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class IncidentCreateDto(
  val title: String,
  val description: String? = null,
  val incidentType: String? = null,
  val severity: String? = null,
  val occurredAt: Instant? = null,
  val location: String? = null,
  val patientId: UUID? = null,
)

data class IncidentUpdateDto(
  val title: String? = null,
  val description: String? = null,
  val incidentType: String? = null,
  val severity: String? = null,
  val status: String? = null,
  val occurredAt: Instant? = null,
  val location: String? = null,
  val patientId: UUID? = null,
  val rootCause: String? = null,
  val correctiveAction: String? = null,
  val preventiveAction: String? = null,
)

data class IncidentCloseDto(
  val rootCause: String? = null,
  val correctiveAction: String? = null,
  val preventiveAction: String? = null,
)

data class IncidentCapaDto(
  val code: String? = null,
  val dueOn: LocalDate? = null,
  val rootCause: String? = null,
  val correctiveAction: String? = null,
  val preventiveAction: String? = null,
)

data class AuditChecklistCreateDto(
  val item: String,
  val compliant: Boolean? = null,
  val finding: String? = null,
  val action: String? = null,
)

data class AuditChecklistUpdateDto(
  val compliant: Boolean? = null,
  val finding: String? = null,
  val action: String? = null,
)

data class AuditUpdateDto(
  val title: String? = null,
  val scheduledOn: LocalDate? = null,
  val findings: String? = null,
  val status: String? = null,
)

data class AuditDetailView(
  val audit: QmsAudit,
  val checklist: List<QmsAuditChecklistItem>,
)

data class MeetingCreateDto(
  val title: String,
  val committee: String? = null,
  val scheduledOn: LocalDate,
  val agenda: String? = null,
)

data class MeetingUpdateDto(
  val title: String? = null,
  val committee: String? = null,
  val scheduledOn: LocalDate? = null,
  val status: String? = null,
  val agenda: String? = null,
  val minutes: String? = null,
  val actionItems: String? = null,
)
