package com.squamed.core.securityplus.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.AttributeOverride
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "zero_trust_policy", schema = "securityplus")
class SecPlusZeroTrustPolicy(
  hospitalId: UUID,
  @Column(name = "policy_name", nullable = false, length = 200)
  var policyName: String,
  @Column(name = "scope", nullable = false, length = 255)
  var scope: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "siem_event", schema = "securityplus")
class SecPlusSiemEvent(
  hospitalId: UUID,
  @Column(name = "source", nullable = false, length = 120)
  var source: String,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String,
  @Column(name = "event_type", nullable = false, length = 120)
  var eventType: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "soc_incident", schema = "securityplus")
class SecPlusSocIncident(
  hospitalId: UUID,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "assigned_to")
  var assignedTo: UUID? = null,
  @Column(name = "opened_at", nullable = false)
  var openedAt: Instant = Instant.now(),
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "waf_rule", schema = "securityplus")
class SecPlusWafRule(
  hospitalId: UUID,
  @Column(name = "rule_name", nullable = false, length = 200)
  var ruleName: String,
  @Column(name = "pattern", length = 500)
  var pattern: String? = null,
  @Column(name = "action", nullable = false, length = 20)
  var action: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "pam_credential", schema = "securityplus")
class SecPlusPamCredential(
  hospitalId: UUID,
  @Column(name = "credential_name", nullable = false, length = 200)
  var credentialName: String,
  @Column(name = "vault_ref", length = 255)
  var vaultRef: String? = null,
  @Column(name = "rotation_due")
  var rotationDue: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "immutable_backup", schema = "securityplus")
class SecPlusImmutableBackup(
  hospitalId: UUID,
  @Column(name = "backup_ref", nullable = false, length = 200)
  var backupRef: String,
  @Column(name = "backup_type", nullable = false, length = 20)
  var backupType: String,
  @Column(name = "immutability_until")
  var immutabilityUntil: Instant? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPLETED",
  @Column(name = "completed_at", nullable = false)
  var completedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "restore_drill", schema = "securityplus")
class SecPlusRestoreDrill(
  hospitalId: UUID,
  @Column(name = "backup_id")
  var backupId: UUID? = null,
  @Column(name = "rpo_minutes")
  var rpoMinutes: Int? = null,
  @Column(name = "rto_minutes")
  var rtoMinutes: Int? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
  @Column(name = "executed_at")
  var executedAt: Instant? = null,
  @Column(name = "evidence_ref", length = 255)
  var evidenceRef: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "load_test_run", schema = "securityplus")
class SecPlusLoadTestRun(
  hospitalId: UUID,
  @Column(name = "scenario", nullable = false, length = 200)
  var scenario: String,
  @Column(name = "virtual_users", nullable = false)
  var virtualUsers: Int,
  @Column(name = "p95_ms")
  var p95Ms: Int? = null,
  @Column(name = "error_pct", precision = 6, scale = 2)
  var errorPct: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
  @Column(name = "executed_at")
  var executedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "chaos_experiment", schema = "securityplus")
class SecPlusChaosExperiment(
  hospitalId: UUID,
  @Column(name = "experiment_name", nullable = false, length = 200)
  var experimentName: String,
  @Column(name = "target_component", nullable = false, length = 200)
  var targetComponent: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
  @Column(name = "result", length = 400)
  var result: String? = null,
  @Column(name = "executed_at")
  var executedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "incident_response_case", schema = "securityplus")
class SecPlusIncidentResponseCase(
  hospitalId: UUID,
  @Column(name = "incident_type", nullable = false, length = 80)
  var incidentType: String,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "notified_at")
  var notifiedAt: Instant? = null,
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "breach_notification", schema = "securityplus")
class SecPlusBreachNotification(
  hospitalId: UUID,
  @Column(name = "case_id")
  var caseId: UUID? = null,
  @Column(name = "authority", length = 160)
  var authority: String? = null,
  @Column(name = "notified_at")
  var notifiedAt: Instant? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "vapt_engagement", schema = "securityplus")
class SecPlusVaptEngagement(
  hospitalId: UUID,
  @Column(name = "vendor_name", nullable = false, length = 200)
  var vendorName: String,
  @Column(name = "scope", columnDefinition = "text")
  var scope: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
  @Column(name = "report_ref", length = 255)
  var reportRef: String? = null,
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "sbom_component", schema = "securityplus")
@AttributeOverride(name = "version", column = Column(name = "lock_version", nullable = false))
class SecPlusSbomComponent(
  hospitalId: UUID,
  @Column(name = "component_name", nullable = false, length = 200)
  var componentName: String,
  @Column(name = "version", nullable = false, length = 60)
  var componentVersion: String,
  @Column(name = "license", length = 120)
  var license: String? = null,
  @Column(name = "vulnerability_status", nullable = false, length = 20)
  var vulnerabilityStatus: String = "CLEAN",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "key_custody_record", schema = "securityplus")
class SecPlusKeyCustodyRecord(
  hospitalId: UUID,
  @Column(name = "key_alias", nullable = false, length = 200)
  var keyAlias: String,
  @Column(name = "custodian", length = 160)
  var custodian: String? = null,
  @Column(name = "rotation_due")
  var rotationDue: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)
