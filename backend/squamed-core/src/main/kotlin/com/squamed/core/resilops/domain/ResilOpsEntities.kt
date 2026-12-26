package com.squamed.core.resilops.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "backup_run", schema = "resilops")
class ResilOpsBackupRun(
  hospitalId: UUID,
  @Column(name = "backup_ref", nullable = false, length = 160)
  var backupRef: String,
  @Column(name = "backup_type", nullable = false, length = 20)
  var backupType: String,
  @Column(name = "size_mb", precision = 12, scale = 2)
  var sizeMb: BigDecimal? = null,
  @Column(name = "immutability_until")
  var immutabilityUntil: Instant? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPLETED",
  @Column(name = "completed_at")
  var completedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "restore_test", schema = "resilops")
class ResilOpsRestoreTest(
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
  @Column(name = "evidence_ref", length = 200)
  var evidenceRef: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "dr_plan", schema = "resilops")
class ResilOpsDrPlan(
  hospitalId: UUID,
  @Column(name = "plan_name", nullable = false, length = 200)
  var planName: String,
  @Column(name = "region", length = 80)
  var region: String? = null,
  @Column(name = "rpo_minutes", nullable = false)
  var rpoMinutes: Int,
  @Column(name = "rto_minutes", nullable = false)
  var rtoMinutes: Int,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "dr_drill", schema = "resilops")
class ResilOpsDrDrill(
  hospitalId: UUID,
  @Column(name = "dr_plan_id")
  var drPlanId: UUID? = null,
  @Column(name = "drill_date", nullable = false)
  var drillDate: LocalDate,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
  @Column(name = "result", length = 200)
  var result: String? = null,
  @Column(name = "evidence_ref", length = 200)
  var evidenceRef: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "chaos_experiment", schema = "resilops")
class ResilOpsChaosExperiment(
  hospitalId: UUID,
  @Column(name = "experiment_name", nullable = false, length = 200)
  var experimentName: String,
  @Column(name = "target_component", nullable = false, length = 160)
  var targetComponent: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
  @Column(name = "result", length = 200)
  var result: String? = null,
  @Column(name = "executed_at")
  var executedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "load_test_run", schema = "resilops")
class ResilOpsLoadTestRun(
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
@Table(name = "tenant_isolation_test", schema = "resilops")
class ResilOpsTenantIsolationTest(
  hospitalId: UUID,
  @Column(name = "test_name", nullable = false, length = 200)
  var testName: String,
  @Column(name = "result", nullable = false, length = 20)
  var result: String = "PASS",
  @Column(name = "details", columnDefinition = "text")
  var details: String? = null,
  @Column(name = "executed_at", nullable = false)
  var executedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "slo_definition", schema = "resilops")
class ResilOpsSloDefinition(
  hospitalId: UUID,
  @Column(name = "slo_code", nullable = false, length = 80)
  var sloCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "target_pct", nullable = false, precision = 5, scale = 2)
  var targetPct: BigDecimal,
  @Column(name = "window_days", nullable = false)
  var windowDays: Int,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "slo_measurement", schema = "resilops")
class ResilOpsSloMeasurement(
  hospitalId: UUID,
  @Column(name = "slo_id")
  var sloId: UUID? = null,
  @Column(name = "period", nullable = false, length = 40)
  var period: String,
  @Column(name = "actual_pct", nullable = false, precision = 5, scale = 2)
  var actualPct: BigDecimal,
  @Column(name = "error_budget_remaining_pct", precision = 5, scale = 2)
  var errorBudgetRemainingPct: BigDecimal? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "MEASURED",
  @Column(name = "measured_at", nullable = false)
  var measuredAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "incident_runbook", schema = "resilops")
class ResilOpsIncidentRunbook(
  hospitalId: UUID,
  @Column(name = "runbook_code", nullable = false, length = 80)
  var runbookCode: String,
  @Column(name = "title", nullable = false, length = 200)
  var title: String,
  @Column(name = "steps", columnDefinition = "text")
  var steps: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "status_page_component", schema = "resilops")
class ResilOpsStatusPageComponent(
  hospitalId: UUID,
  @Column(name = "component_name", nullable = false, length = 160)
  var componentName: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPERATIONAL",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "breach_drill", schema = "resilops")
class ResilOpsBreachDrill(
  hospitalId: UUID,
  @Column(name = "drill_date", nullable = false)
  var drillDate: LocalDate,
  @Column(name = "authority", length = 120)
  var authority: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PLANNED",
  @Column(name = "evidence_ref", length = 200)
  var evidenceRef: String? = null,
  @Column(name = "executed_at")
  var executedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
