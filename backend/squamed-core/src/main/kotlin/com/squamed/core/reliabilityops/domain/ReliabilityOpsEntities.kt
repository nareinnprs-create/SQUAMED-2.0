package com.squamed.core.reliabilityops.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "slo_dashboard", schema = "reliabilityops")
class ReliabilityOpsSloDashboard(
  hospitalId: UUID,
  @Column(name = "slo_code", nullable = false, length = 60)
  var sloCode: String,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "service_name", nullable = false, length = 120)
  var serviceName: String,
  @Column(name = "target_pct", nullable = false, precision = 5, scale = 2)
  var targetPct: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "slo_alert_rule", schema = "reliabilityops")
class ReliabilityOpsSloAlertRule(
  hospitalId: UUID,
  @Column(name = "slo_id")
  var sloId: UUID? = null,
  @Column(name = "rule_name", nullable = false, length = 160)
  var ruleName: String,
  @Column(name = "threshold_pct", nullable = false, precision = 5, scale = 2)
  var thresholdPct: BigDecimal,
  @Column(name = "severity", nullable = false, length = 20)
  var severity: String = "WARNING",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "slo_alert_event", schema = "reliabilityops")
class ReliabilityOpsSloAlertEvent(
  hospitalId: UUID,
  @Column(name = "rule_id")
  var ruleId: UUID? = null,
  @Column(name = "observed_pct", nullable = false, precision = 5, scale = 2)
  var observedPct: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "triggered_at", nullable = false)
  var triggeredAt: Instant = Instant.now(),
  @Column(name = "acknowledged_by")
  var acknowledgedBy: UUID? = null,
  @Column(name = "acknowledged_at")
  var acknowledgedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "worker_monitor", schema = "reliabilityops")
class ReliabilityOpsWorkerMonitor(
  hospitalId: UUID,
  @Column(name = "worker_name", nullable = false, length = 160)
  var workerName: String,
  @Column(name = "last_heartbeat_at")
  var lastHeartbeatAt: Instant? = null,
  @Column(name = "queue_depth", nullable = false)
  var queueDepth: Int = 0,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "HEALTHY",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "circuit_breaker", schema = "reliabilityops")
class ReliabilityOpsCircuitBreaker(
  hospitalId: UUID,
  @Column(name = "dependency_name", nullable = false, length = 160)
  var dependencyName: String,
  @Column(name = "failure_threshold", nullable = false)
  var failureThreshold: Int = 5,
  @Column(name = "state", nullable = false, length = 20)
  var state: String = "CLOSED",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "backup_dr_automation", schema = "reliabilityops")
class ReliabilityOpsBackupDrAutomation(
  hospitalId: UUID,
  @Column(name = "job_name", nullable = false, length = 160)
  var jobName: String,
  @Column(name = "schedule_cron", length = 80)
  var scheduleCron: String? = null,
  @Column(name = "last_run_status", length = 20)
  var lastRunStatus: String? = null,
  @Column(name = "last_run_at")
  var lastRunAt: Instant? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "load_chaos_script", schema = "reliabilityops")
class ReliabilityOpsLoadChaosScript(
  hospitalId: UUID,
  @Column(name = "script_name", nullable = false, length = 160)
  var scriptName: String,
  @Column(name = "script_type", nullable = false, length = 20)
  var scriptType: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "READY",
  @Column(name = "last_run_at")
  var lastRunAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "oncall_contact", schema = "reliabilityops")
class ReliabilityOpsOncallContact(
  hospitalId: UUID,
  @Column(name = "role_code", nullable = false, length = 60)
  var roleCode: String,
  @Column(name = "contact_name", nullable = false, length = 160)
  var contactName: String,
  @Column(name = "channel", length = 80)
  var channel: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)
