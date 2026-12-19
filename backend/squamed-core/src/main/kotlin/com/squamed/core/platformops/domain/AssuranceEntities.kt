package com.squamed.core.platformops.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "ops_incident", schema = "platform_ops")
class OpsIncident(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "incident_ref", nullable = false, length = 60)
  var incidentRef: String,
  @Column(name = "title", nullable = false, length = 240)
  var title: String,
  @Column(name = "severity", nullable = false, length = 10)
  var severity: String = "SEV3",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "category", nullable = false, length = 60)
  var category: String = "SECURITY",
  @Column(name = "detected_at", nullable = false)
  var detectedAt: Instant = Instant.now(),
  @Column(name = "acknowledged_at")
  var acknowledgedAt: Instant? = null,
  @Column(name = "mitigated_at")
  var mitigatedAt: Instant? = null,
  @Column(name = "resolved_at")
  var resolvedAt: Instant? = null,
  @Column(name = "commander", length = 160)
  var commander: String? = null,
  @Column(name = "summary")
  var summary: String? = null,
  @Column(name = "root_cause")
  var rootCause: String? = null,
  @Column(name = "actions")
  var actions: String? = null,
  @Column(name = "linked_alert_code", length = 80)
  var linkedAlertCode: String? = null,
) : BaseEntity()

@Entity
@Table(name = "ops_incident_event", schema = "platform_ops")
class OpsIncidentEvent(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "incident_id", nullable = false)
  var incidentId: UUID,
  @Column(name = "event_type", nullable = false, length = 40)
  var eventType: String = "UPDATE",
  @Column(name = "message", nullable = false)
  var message: String,
  @Column(name = "actor_id")
  var actorId: UUID? = null,
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
) : BaseEntity()

@Entity
@Table(name = "ops_alert_eval", schema = "platform_ops")
class OpsAlertEval(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "rule_id", nullable = false)
  var ruleId: UUID,
  @Column(name = "rule_code", nullable = false, length = 80)
  var ruleCode: String,
  @Column(name = "metric", nullable = false, length = 160)
  var metric: String,
  @Column(name = "observed_value", nullable = false, precision = 18, scale = 4)
  var observedValue: BigDecimal = BigDecimal.ZERO,
  @Column(name = "threshold", nullable = false, precision = 14, scale = 4)
  var threshold: BigDecimal = BigDecimal.ZERO,
  @Column(name = "comparison", nullable = false, length = 8)
  var comparison: String = "GT",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OK",
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String = "WARNING",
  @Column(name = "detail")
  var detail: String? = null,
  @Column(name = "evaluated_at", nullable = false)
  var evaluatedAt: Instant = Instant.now(),
) : BaseEntity()

@Entity
@Table(name = "ops_vapt_finding", schema = "platform_ops")
class OpsVaptFinding(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "scan_type", nullable = false, length = 20)
  var scanType: String = "VAPT",
  @Column(name = "title", nullable = false, length = 240)
  var title: String,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String = "MEDIUM",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "cvss", precision = 4, scale = 1)
  var cvss: BigDecimal? = null,
  @Column(name = "component", length = 200)
  var component: String? = null,
  @Column(name = "description")
  var description: String? = null,
  @Column(name = "evidence")
  var evidence: String? = null,
  @Column(name = "remediation")
  var remediation: String? = null,
  @Column(name = "owner", length = 160)
  var owner: String? = null,
  @Column(name = "due_date")
  var dueDate: LocalDate? = null,
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
) : BaseEntity()
