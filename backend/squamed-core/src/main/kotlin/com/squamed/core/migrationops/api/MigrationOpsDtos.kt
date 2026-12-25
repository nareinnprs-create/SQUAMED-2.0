package com.squamed.core.migrationops.api

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.migrationops.domain.CutoverChecklistItem
import com.squamed.core.migrationops.domain.DualRunComparison
import com.squamed.core.migrationops.domain.MigrationBatch
import com.squamed.core.migrationops.domain.MigrationRowError
import com.squamed.core.migrationops.domain.RollbackPlan
import com.squamed.core.migrationops.domain.SourceMapping
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class MappingCreateDto(
  val hospitalId: UUID? = null,
  val sourceSystem: String? = null,
  val entityType: String? = null,
  val sourceField: String? = null,
  val targetField: String? = null,
  val transformRule: String? = null,
  val notes: String? = null,
)

data class MappingStatusDto(
  val status: String? = null,
  val notes: String? = null,
)

data class MappingView(
  val id: UUID?,
  val hospitalId: UUID,
  val sourceSystem: String,
  val entityType: String,
  val sourceField: String,
  val targetField: String,
  val transformRule: String?,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SourceMapping) =
      MappingView(
        e.id,
        e.hospitalId,
        e.sourceSystem,
        e.entityType,
        e.sourceField,
        e.targetField,
        e.transformRule,
        e.status,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class BatchCreateDto(
  val hospitalId: UUID? = null,
  val batchNumber: String? = null,
  val sourceSystem: String? = null,
  val entityType: String? = null,
  val totalRows: Int? = null,
  val notes: String? = null,
)

data class BatchStatusDto(
  val status: String? = null,
  val processedRows: Int? = null,
  val succeededRows: Int? = null,
  val failedRows: Int? = null,
  val completedAt: Instant? = null,
)

data class BatchView(
  val id: UUID?,
  val hospitalId: UUID,
  val batchNumber: String,
  val sourceSystem: String,
  val entityType: String,
  val totalRows: Int,
  val processedRows: Int,
  val succeededRows: Int,
  val failedRows: Int,
  val status: String,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: MigrationBatch) =
      BatchView(
        e.id,
        e.hospitalId,
        e.batchNumber,
        e.sourceSystem,
        e.entityType,
        e.totalRows,
        e.processedRows,
        e.succeededRows,
        e.failedRows,
        e.status,
        e.startedAt,
        e.completedAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class RowErrorCreateDto(
  val hospitalId: UUID? = null,
  val batchId: UUID? = null,
  val rowNumber: Int? = null,
  val sourceKey: String? = null,
  val errorMessage: String? = null,
  val payload: JsonNode? = null,
  val notes: String? = null,
)

data class RowErrorStatusDto(
  val status: String? = null,
  val notes: String? = null,
)

data class RowErrorView(
  val id: UUID?,
  val hospitalId: UUID,
  val batchId: UUID,
  val rowNumber: Int,
  val sourceKey: String?,
  val errorMessage: String,
  val payload: JsonNode?,
  val status: String,
  val resolvedBy: UUID?,
  val resolvedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: MigrationRowError) =
      RowErrorView(
        e.id,
        e.hospitalId,
        e.batchId,
        e.rowNumber,
        e.sourceKey,
        e.errorMessage,
        e.payload,
        e.status,
        e.resolvedBy,
        e.resolvedAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class DualRunCreateDto(
  val hospitalId: UUID? = null,
  val comparisonDate: LocalDate? = null,
  val module: String? = null,
  val sourceTotal: Int? = null,
  val targetTotal: Int? = null,
  val notes: String? = null,
)

data class DualRunStatusDto(
  val status: String? = null,
  val reviewedBy: UUID? = null,
  val notes: String? = null,
)

data class DualRunView(
  val id: UUID?,
  val hospitalId: UUID,
  val comparisonDate: LocalDate,
  val module: String,
  val sourceTotal: Int,
  val targetTotal: Int,
  val variance: Int,
  val status: String,
  val reviewedBy: UUID?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: DualRunComparison) =
      DualRunView(
        e.id,
        e.hospitalId,
        e.comparisonDate,
        e.module,
        e.sourceTotal,
        e.targetTotal,
        e.variance,
        e.status,
        e.reviewedBy,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class CutoverCreateDto(
  val hospitalId: UUID? = null,
  val goLiveDate: LocalDate? = null,
  val itemCode: String? = null,
  val itemName: String? = null,
  val category: String? = null,
  val owner: String? = null,
  val dueDate: LocalDate? = null,
  val evidenceReference: String? = null,
  val notes: String? = null,
)

data class CutoverStatusDto(
  val status: String? = null,
  val owner: String? = null,
  val evidenceReference: String? = null,
  val notes: String? = null,
)

data class CutoverView(
  val id: UUID?,
  val hospitalId: UUID,
  val goLiveDate: LocalDate?,
  val itemCode: String,
  val itemName: String,
  val category: String,
  val status: String,
  val owner: String?,
  val dueDate: LocalDate?,
  val evidenceReference: String?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: CutoverChecklistItem) =
      CutoverView(
        e.id,
        e.hospitalId,
        e.goLiveDate,
        e.itemCode,
        e.itemName,
        e.category,
        e.status,
        e.owner,
        e.dueDate,
        e.evidenceReference,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class RollbackPlanCreateDto(
  val hospitalId: UUID? = null,
  val planName: String? = null,
  val triggerCondition: String? = null,
  val rollbackSteps: JsonNode? = null,
  val notes: String? = null,
)

data class RollbackStatusDto(
  val status: String? = null,
  val testedAt: Instant? = null,
  val approvedBy: UUID? = null,
)

data class RollbackPlanView(
  val id: UUID?,
  val hospitalId: UUID,
  val planName: String,
  val triggerCondition: String?,
  val rollbackSteps: JsonNode?,
  val status: String,
  val testedAt: Instant?,
  val approvedBy: UUID?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: RollbackPlan) =
      RollbackPlanView(
        e.id,
        e.hospitalId,
        e.planName,
        e.triggerCondition,
        e.rollbackSteps,
        e.status,
        e.testedAt,
        e.approvedBy,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class MigrationOpsSummaryView(
  val openBatches: Long,
  val openRowErrors: Long,
  val dualRunVariances: Long,
  val cutoverBlocked: Long,
  val cutoverPending: Long,
  val approvedRollbackPlans: Long,
)
