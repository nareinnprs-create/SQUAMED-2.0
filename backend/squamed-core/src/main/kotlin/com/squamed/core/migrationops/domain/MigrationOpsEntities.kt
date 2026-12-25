package com.squamed.core.migrationops.domain

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "source_mapping", schema = "migrationops")
class SourceMapping(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "source_system", nullable = false, length = 120) var sourceSystem: String,
  @Column(name = "entity_type", nullable = false, length = 20) var entityType: String,
  @Column(name = "source_field", nullable = false, length = 200) var sourceField: String,
  @Column(name = "target_field", nullable = false, length = 200) var targetField: String,
  @Column(name = "transform_rule", columnDefinition = "text") var transformRule: String? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "DRAFT",
  @Column(name = "notes", columnDefinition = "text") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "migration_batch", schema = "migrationops")
class MigrationBatch(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "batch_number", nullable = false, length = 120) var batchNumber: String,
  @Column(name = "source_system", nullable = false, length = 120) var sourceSystem: String,
  @Column(name = "entity_type", nullable = false, length = 20) var entityType: String,
  @Column(name = "total_rows", nullable = false) var totalRows: Int = 0,
  @Column(name = "processed_rows", nullable = false) var processedRows: Int = 0,
  @Column(name = "succeeded_rows", nullable = false) var succeededRows: Int = 0,
  @Column(name = "failed_rows", nullable = false) var failedRows: Int = 0,
  @Column(name = "status", nullable = false, length = 20) var status: String = "CREATED",
  @Column(name = "started_at") var startedAt: Instant? = null,
  @Column(name = "completed_at") var completedAt: Instant? = null,
  @Column(name = "notes", columnDefinition = "text") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "migration_row_error", schema = "migrationops")
class MigrationRowError(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "batch_id", nullable = false) var batchId: UUID,
  @Column(name = "row_number", nullable = false) var rowNumber: Int,
  @Column(name = "source_key", length = 200) var sourceKey: String? = null,
  @Column(name = "error_message", nullable = false, columnDefinition = "text") var errorMessage: String,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "payload", columnDefinition = "jsonb") var payload: JsonNode? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "OPEN",
  @Column(name = "resolved_by") var resolvedBy: UUID? = null,
  @Column(name = "resolved_at") var resolvedAt: Instant? = null,
  @Column(name = "notes", columnDefinition = "text") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "dual_run_comparison", schema = "migrationops")
class DualRunComparison(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "comparison_date", nullable = false) var comparisonDate: LocalDate,
  @Column(name = "module", nullable = false, length = 120) var module: String,
  @Column(name = "source_total", nullable = false) var sourceTotal: Int = 0,
  @Column(name = "target_total", nullable = false) var targetTotal: Int = 0,
  @Column(name = "variance", nullable = false) var variance: Int = 0,
  @Column(name = "status", nullable = false, length = 20) var status: String = "MATCH",
  @Column(name = "reviewed_by") var reviewedBy: UUID? = null,
  @Column(name = "notes", columnDefinition = "text") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "cutover_checklist", schema = "migrationops")
class CutoverChecklistItem(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "go_live_date") var goLiveDate: LocalDate? = null,
  @Column(name = "item_code", nullable = false, length = 120) var itemCode: String,
  @Column(name = "item_name", nullable = false, length = 200) var itemName: String,
  @Column(name = "category", nullable = false, length = 20) var category: String,
  @Column(name = "status", nullable = false, length = 20) var status: String = "PENDING",
  @Column(name = "owner", length = 200) var owner: String? = null,
  @Column(name = "due_date") var dueDate: LocalDate? = null,
  @Column(name = "evidence_reference", length = 255) var evidenceReference: String? = null,
  @Column(name = "notes", columnDefinition = "text") var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "rollback_plan", schema = "migrationops")
class RollbackPlan(
  @Column(name = "hospital_id", nullable = false) var hospitalId: UUID,
  @Column(name = "plan_name", nullable = false, length = 200) var planName: String,
  @Column(name = "trigger_condition", columnDefinition = "text") var triggerCondition: String? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "rollback_steps", columnDefinition = "jsonb") var rollbackSteps: JsonNode? = null,
  @Column(name = "status", nullable = false, length = 20) var status: String = "DRAFT",
  @Column(name = "tested_at") var testedAt: Instant? = null,
  @Column(name = "approved_by") var approvedBy: UUID? = null,
  @Column(name = "notes", columnDefinition = "text") var notes: String? = null,
) : BaseEntity()
