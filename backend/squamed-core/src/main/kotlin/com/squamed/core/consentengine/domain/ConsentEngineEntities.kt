package com.squamed.core.consentengine.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "purpose_policy", schema = "consentengine")
class ConsentEnginePurposePolicy(
  hospitalId: UUID,
  @Column(name = "purpose_code", nullable = false, length = 60)
  var purposeCode: String,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "consent_required", nullable = false)
  var consentRequired: Boolean = true,
  @Column(name = "allowed_roles", length = 600)
  var allowedRoles: String? = null,
  @Column(name = "retention_days")
  var retentionDays: Int? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "access_decision", schema = "consentengine")
class ConsentEngineAccessDecision(
  hospitalId: UUID,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "actor_id")
  var actorId: UUID? = null,
  @Column(name = "purpose_code", nullable = false, length = 60)
  var purposeCode: String,
  @Column(name = "resource_type", nullable = false, length = 80)
  var resourceType: String,
  @Column(name = "decision", nullable = false, length = 10)
  var decision: String,
  @Column(name = "reason", columnDefinition = "text")
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "LOGGED",
  @Column(name = "decided_at", nullable = false)
  var decidedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "field_redaction_rule", schema = "consentengine")
class ConsentEngineFieldRedactionRule(
  hospitalId: UUID,
  @Column(name = "purpose_code", nullable = false, length = 60)
  var purposeCode: String,
  @Column(name = "field_pattern", nullable = false, length = 160)
  var fieldPattern: String,
  @Column(name = "action", nullable = false, length = 20)
  var action: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "consent_evidence_check", schema = "consentengine")
class ConsentEngineEvidenceCheck(
  hospitalId: UUID,
  @Column(name = "consent_ref", nullable = false, length = 120)
  var consentRef: String,
  @Column(name = "evidence_type", nullable = false, length = 60)
  var evidenceType: String,
  @Column(name = "result", nullable = false, length = 20)
  var result: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPLETED",
  @Column(name = "checked_at", nullable = false)
  var checkedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "breach_workflow", schema = "consentengine")
class ConsentEngineBreachWorkflow(
  hospitalId: UUID,
  @Column(name = "incident_ref", nullable = false, length = 120)
  var incidentRef: String,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String,
  @Column(name = "authority_notified", nullable = false)
  var authorityNotified: Boolean = false,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "opened_at", nullable = false)
  var openedAt: Instant = Instant.now(),
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "breach_action", schema = "consentengine")
class ConsentEngineBreachAction(
  hospitalId: UUID,
  @Column(name = "breach_id")
  var breachId: UUID? = null,
  @Column(name = "action_type", nullable = false, length = 80)
  var actionType: String,
  @Column(name = "notes", columnDefinition = "text")
  var notes: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
