package com.squamed.core.secconsole.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "siem_alert", schema = "secconsole")
class SecConsoleSiemAlert(
  hospitalId: UUID,
  @Column(name = "source", nullable = false, length = 120)
  var source: String,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String,
  @Column(name = "alert_type", nullable = false, length = 120)
  var alertType: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "soc_ticket", schema = "secconsole")
class SecConsoleSocTicket(
  hospitalId: UUID,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String,
  @Column(name = "assigned_to")
  var assignedTo: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "opened_at", nullable = false)
  var openedAt: Instant = Instant.now(),
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "waf_policy", schema = "secconsole")
class SecConsoleWafPolicy(
  hospitalId: UUID,
  @Column(name = "policy_name", nullable = false, length = 160)
  var policyName: String,
  @Column(name = "rule_expression", columnDefinition = "text")
  var ruleExpression: String? = null,
  @Column(name = "action", nullable = false, length = 20)
  var action: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ddos_event", schema = "secconsole")
class SecConsoleDdosEvent(
  hospitalId: UUID,
  @Column(name = "source_ip", length = 64)
  var sourceIp: String? = null,
  @Column(name = "peak_rps")
  var peakRps: Int? = null,
  @Column(name = "mitigation", length = 200)
  var mitigation: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "MITIGATED",
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "pam_approval", schema = "secconsole")
class SecConsolePamApproval(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "resource_name", nullable = false, length = 200)
  var resourceName: String,
  @Column(name = "reason", columnDefinition = "text")
  var reason: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "break_glass_review", schema = "secconsole")
class SecConsoleBreakGlassReview(
  hospitalId: UUID,
  @Column(name = "break_glass_ref", nullable = false, length = 120)
  var breakGlassRef: String,
  @Column(name = "reviewer", length = 160)
  var reviewer: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "reviewed_at")
  var reviewedAt: Instant? = null,
  @Column(name = "findings", columnDefinition = "text")
  var findings: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "sbom_scan", schema = "secconsole")
class SecConsoleSbomScan(
  hospitalId: UUID,
  @Column(name = "component_count", nullable = false)
  var componentCount: Int = 0,
  @Column(name = "vulnerability_count", nullable = false)
  var vulnerabilityCount: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "CLEAN",
  @Column(name = "scanned_at", nullable = false)
  var scannedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "vulnerability_scan", schema = "secconsole")
class SecConsoleVulnerabilityScan(
  hospitalId: UUID,
  @Column(name = "scan_type", nullable = false, length = 60)
  var scanType: String,
  @Column(name = "critical_count", nullable = false)
  var criticalCount: Int = 0,
  @Column(name = "high_count", nullable = false)
  var highCount: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPLETED",
  @Column(name = "scanned_at", nullable = false)
  var scannedAt: Instant = Instant.now(),
  @Column(name = "report_ref", length = 200)
  var reportRef: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "red_team_finding", schema = "secconsole")
class SecConsoleRedTeamFinding(
  hospitalId: UUID,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "remediation", columnDefinition = "text")
  var remediation: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "forensics_case", schema = "secconsole")
class SecConsoleForensicsCase(
  hospitalId: UUID,
  @Column(name = "case_name", nullable = false, length = 200)
  var caseName: String,
  @Column(name = "evidence_ref", length = 200)
  var evidenceRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "opened_at", nullable = false)
  var openedAt: Instant = Instant.now(),
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "key_rotation", schema = "secconsole")
class SecConsoleKeyRotation(
  hospitalId: UUID,
  @Column(name = "key_alias", nullable = false, length = 160)
  var keyAlias: String,
  @Column(name = "rotation_due")
  var rotationDue: LocalDate? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "rotated_at")
  var rotatedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "tenant_isolation_check", schema = "secconsole")
class SecConsoleTenantIsolationCheck(
  hospitalId: UUID,
  @Column(name = "check_name", nullable = false, length = 160)
  var checkName: String,
  @Column(name = "result", nullable = false, length = 20)
  var result: String = "PASS",
  @Column(name = "details", columnDefinition = "text")
  var details: String? = null,
  @Column(name = "checked_at", nullable = false)
  var checkedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)
