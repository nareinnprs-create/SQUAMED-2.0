package com.squamed.core.qms.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "indicator", schema = "qms")
class QmsIndicator(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "code", nullable = false, length = 40) var code: String,
  @Column(name = "name", nullable = false, length = 200) var name: String,
  @Column(name = "target", nullable = false) var target: BigDecimal = BigDecimal.ZERO,
  @Column(name = "actual", nullable = false) var actual: BigDecimal = BigDecimal.ZERO,
  @Column(name = "period", nullable = false, length = 20) var period: String,
  @Column(name = "status", nullable = false, length = 20) var status: String = "ON_TRACK",
) : BaseEntity()

@Entity
@Table(name = "capa", schema = "qms")
class Capa(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "code", nullable = false, length = 40) var code: String,
  @Column(name = "title", nullable = false, length = 200) var title: String,
  @Column(name = "root_cause", length = 600) var rootCause: String? = null,
  @Column(name = "action", nullable = false, length = 600) var action: String,
  @Column(name = "due_on") var dueOn: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "OPEN",
  @Column(name = "closed_at") var closedAt: Instant? = null,
  @Column(name = "corrective_action", length = 600) var correctiveAction: String? = null,
  @Column(name = "preventive_action", length = 600) var preventiveAction: String? = null,
  @Column(name = "severity", length = 20) var severity: String? = null,
  @Column(name = "incident_id") var incidentId: UUID? = null,
  @Column(name = "verification_due_on") var verificationDueOn: LocalDate? = null,
  @Column(name = "effectiveness_check", length = 600) var effectivenessCheck: String? = null,
  @Column(name = "verified_by") var verifiedBy: UUID? = null,
  @Column(name = "verified_at") var verifiedAt: Instant? = null,
  @Column(name = "effectiveness_result", length = 30) var effectivenessResult: String? = null,
) : BaseEntity()

@Entity
@Table(name = "audit", schema = "qms")
class QmsAudit(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "title", nullable = false, length = 200) var title: String,
  @Column(name = "scheduled_on", nullable = false) var scheduledOn: LocalDate,
  @Column(name = "status", nullable = false, length = 20) var status: String = "PLANNED",
  @Column(name = "findings", length = 800) var findings: String? = null,
  @Column(name = "completed_at") var completedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "risk", schema = "qms")
class QmsRisk(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "title", nullable = false, length = 200) var title: String,
  @Column(name = "likelihood", nullable = false) var likelihood: Int,
  @Column(name = "impact", nullable = false) var impact: Int,
  @Column(name = "score", nullable = false) var score: Int,
  @Column(name = "owner", length = 120) var owner: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "OPEN",
) : BaseEntity()

@Entity
@Table(name = "infection_case", schema = "qms")
class InfectionCase(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "patient_id", nullable = false) var patientId: UUID,
  @Column(name = "infection_type", nullable = false, length = 30) var infectionType: String,
  @Column(name = "organism", length = 120) var organism: String? = null,
  @Column(name = "identified_on", nullable = false) var identifiedOn: LocalDate,
  @Column(name = "status", nullable = false, length = 20) var status: String = "ACTIVE",
  @Column(name = "resolved_at") var resolvedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "outbreak", schema = "qms")
class Outbreak(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "code", nullable = false, length = 40) var code: String,
  @Column(name = "pathogen", nullable = false, length = 120) var pathogen: String,
  @Column(name = "status", nullable = false, length = 20) var status: String = "ACTIVE",
  @Column(name = "declared_at", nullable = false) var declaredAt: Instant = Instant.now(),
  @Column(name = "closed_at") var closedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "hand_hygiene", schema = "qms")
class HandHygiene(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "ward_id") var wardId: UUID? = null,
  @Column(name = "period", nullable = false, length = 20) var period: String,
  @Column(name = "opportunities", nullable = false) var opportunities: Int,
  @Column(name = "compliant", nullable = false) var compliant: Int,
) : BaseEntity()

@Entity
@Table(name = "litigation_hold", schema = "qms")
class LitigationHold(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "case_ref", nullable = false, length = 80) var caseRef: String,
  @Column(name = "subject_type", nullable = false, length = 60) var subjectType: String,
  @Column(name = "subject_id", nullable = false) var subjectId: UUID,
  @Column(name = "reason", nullable = false, length = 400) var reason: String,
  @Column(name = "active", nullable = false) var active: Boolean = true,
  @Column(name = "released_at") var releasedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "incident", schema = "qms")
class QmsIncident(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "code", nullable = false, length = 40) var code: String,
  @Column(name = "title", nullable = false, length = 200) var title: String,
  @Column(name = "description", columnDefinition = "text") var description: String? = null,
  @Column(name = "incident_type", length = 60) var incidentType: String? = null,
  @Column(name = "severity", nullable = false, length = 20) var severity: String = "MEDIUM",
  @Column(name = "occurred_at", nullable = false) var occurredAt: Instant = Instant.now(),
  @Column(name = "location", length = 160) var location: String? = null,
  @Column(name = "patient_id") var patientId: UUID? = null,
  @Column(name = "reported_by") var reportedBy: UUID? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "OPEN",
  @Column(name = "root_cause", length = 1000) var rootCause: String? = null,
  @Column(name = "corrective_action", length = 1000) var correctiveAction: String? = null,
  @Column(name = "preventive_action", length = 1000) var preventiveAction: String? = null,
  @Column(name = "capa_id") var capaId: UUID? = null,
  @Column(name = "closed_at") var closedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "audit_checklist_item", schema = "qms")
class QmsAuditChecklistItem(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "audit_id", nullable = false) var auditId: UUID,
  @Column(name = "item", nullable = false, length = 300) var item: String,
  @Column(name = "compliant") var compliant: Boolean? = null,
  @Column(name = "finding", length = 800) var finding: String? = null,
  @Column(name = "action", length = 800) var action: String? = null,
) : BaseEntity()

@Entity
@Table(name = "committee_meeting", schema = "qms")
class QmsCommitteeMeeting(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "title", nullable = false, length = 200) var title: String,
  @Column(name = "committee", length = 120) var committee: String? = null,
  @Column(name = "scheduled_on", nullable = false) var scheduledOn: LocalDate,
  @Column(name = "status", nullable = false, length = 20) var status: String = "SCHEDULED",
  @Column(name = "agenda", columnDefinition = "text") var agenda: String? = null,
  @Column(name = "minutes", columnDefinition = "text") var minutes: String? = null,
  @Column(name = "action_items", columnDefinition = "text") var actionItems: String? = null,
  @Column(name = "closed_at") var closedAt: Instant? = null,
) : BaseEntity()
