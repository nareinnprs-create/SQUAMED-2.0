package com.squamed.core.migrationops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.migrationops.api.BatchCreateDto
import com.squamed.core.migrationops.api.BatchStatusDto
import com.squamed.core.migrationops.api.BatchView
import com.squamed.core.migrationops.api.CutoverCreateDto
import com.squamed.core.migrationops.api.CutoverStatusDto
import com.squamed.core.migrationops.api.CutoverView
import com.squamed.core.migrationops.api.DualRunCreateDto
import com.squamed.core.migrationops.api.DualRunStatusDto
import com.squamed.core.migrationops.api.DualRunView
import com.squamed.core.migrationops.api.MappingCreateDto
import com.squamed.core.migrationops.api.MappingStatusDto
import com.squamed.core.migrationops.api.MappingView
import com.squamed.core.migrationops.api.MigrationOpsSummaryView
import com.squamed.core.migrationops.api.RollbackPlanCreateDto
import com.squamed.core.migrationops.api.RollbackPlanView
import com.squamed.core.migrationops.api.RollbackStatusDto
import com.squamed.core.migrationops.api.RowErrorCreateDto
import com.squamed.core.migrationops.api.RowErrorStatusDto
import com.squamed.core.migrationops.api.RowErrorView
import com.squamed.core.migrationops.domain.CutoverChecklistItem
import com.squamed.core.migrationops.domain.DualRunComparison
import com.squamed.core.migrationops.domain.MigrationBatch
import com.squamed.core.migrationops.domain.MigrationRowError
import com.squamed.core.migrationops.domain.RollbackPlan
import com.squamed.core.migrationops.domain.SourceMapping
import com.squamed.core.migrationops.repository.CutoverChecklistRepository
import com.squamed.core.migrationops.repository.DualRunComparisonRepository
import com.squamed.core.migrationops.repository.MigrationBatchRepository
import com.squamed.core.migrationops.repository.MigrationRowErrorRepository
import com.squamed.core.migrationops.repository.RollbackPlanRepository
import com.squamed.core.migrationops.repository.SourceMappingRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class MigrationOpsService(
  private val mappingRepository: SourceMappingRepository,
  private val batchRepository: MigrationBatchRepository,
  private val rowErrorRepository: MigrationRowErrorRepository,
  private val dualRunRepository: DualRunComparisonRepository,
  private val cutoverRepository: CutoverChecklistRepository,
  private val rollbackRepository: RollbackPlanRepository,
  private val eventPublisher: DomainEventPublisher,
) {
  private val entityTypes = setOf("PATIENT", "DOCTOR", "ITEM", "PRICE", "PAYER", "ENCOUNTER", "CHARGE")
  private val mappingStatuses = setOf("DRAFT", "APPROVED", "ACTIVE")
  private val batchStatuses = setOf("CREATED", "RUNNING", "COMPLETED", "FAILED", "RECONCILED")
  private val rowErrorStatuses = setOf("OPEN", "RESOLVED", "IGNORED")
  private val dualRunStatuses = setOf("MATCH", "VARIANCE", "REVIEW")
  private val cutoverCategories = setOf("DATA", "CLINICAL", "BILLING", "INFRA", "TRAINING")
  private val cutoverStatuses = setOf("PENDING", "IN_PROGRESS", "COMPLETED", "BLOCKED")
  private val rollbackStatuses = setOf("DRAFT", "APPROVED", "TESTED")

  private fun String?.trimOrNull(): String? = this?.trim()?.ifEmpty { null }

  private fun publishEvent(
    eventType: String,
    entityType: String,
    entityId: UUID?,
    hospitalId: UUID?,
    payload: Map<String, Any?>,
  ) {
    eventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "migration-ops-service",
        entityType = entityType,
        entityId = entityId,
        hospitalId = hospitalId,
        payload = payload + ("location" to "MIGRATION"),
      ),
    )
  }

  private fun <T> scoped(
    hospitalId: UUID?,
    all: () -> List<T>,
    byHospital: (UUID) -> List<T>,
  ): List<T> = if (hospitalId != null) byHospital(hospitalId) else all()

  // --- source mappings -------------------------------------------------------
  @Transactional(readOnly = true)
  fun listMappings(
    hospitalId: UUID?,
    entityType: String?,
    status: String?,
  ): List<MappingView> {
    val wantedEntity = entityType.trimOrNull()?.uppercase()
    val wantedStatus = status.trimOrNull()?.uppercase()
    return scoped(
      hospitalId,
      { mappingRepository.findAllByOrderByCreatedAtDesc() },
      { mappingRepository.findByHospitalIdOrderByCreatedAtDesc(it) },
    ).filter { wantedEntity == null || it.entityType.equals(wantedEntity, ignoreCase = true) }
      .filter { wantedStatus == null || it.status.equals(wantedStatus, ignoreCase = true) }
      .map(MappingView::from)
  }

  @Transactional
  fun createMapping(
    hospitalId: UUID,
    dto: MappingCreateDto,
    actorId: UUID?,
  ): MappingView {
    val sourceSystem = dto.sourceSystem.trimOrNull() ?: throw IllegalArgumentException("MAPPING_SOURCE_SYSTEM_REQUIRED")
    val entityType = dto.entityType.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("MAPPING_ENTITY_TYPE_REQUIRED")
    if (entityType !in entityTypes) throw IllegalArgumentException("MAPPING_ENTITY_TYPE_INVALID")
    val sourceField = dto.sourceField.trimOrNull() ?: throw IllegalArgumentException("MAPPING_SOURCE_FIELD_REQUIRED")
    val targetField = dto.targetField.trimOrNull() ?: throw IllegalArgumentException("MAPPING_TARGET_FIELD_REQUIRED")
    val saved =
      mappingRepository.save(
        SourceMapping(
          hospitalId = hospitalId,
          sourceSystem = sourceSystem,
          entityType = entityType,
          sourceField = sourceField,
          targetField = targetField,
          transformRule = dto.transformRule.trimOrNull(),
          status = "DRAFT",
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return MappingView.from(saved)
  }

  @Transactional
  fun updateMappingStatus(
    hospitalId: UUID?,
    id: UUID,
    dto: MappingStatusDto,
    actorId: UUID?,
  ): MappingView {
    val mapping =
      mappingRepository.findById(id).orElseThrow { IllegalArgumentException("MAPPING_NOT_FOUND") }
    if (hospitalId != null && mapping.hospitalId != hospitalId) throw IllegalArgumentException("MAPPING_NOT_FOUND")
    val next = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("MAPPING_STATUS_REQUIRED")
    if (next !in mappingStatuses) throw IllegalArgumentException("MAPPING_STATUS_INVALID")
    mapping.status = next
    dto.notes.trimOrNull()?.let { mapping.notes = it }
    mapping.updatedBy = actorId
    return MappingView.from(mappingRepository.save(mapping))
  }

  // --- migration batches -----------------------------------------------------
  @Transactional(readOnly = true)
  fun listBatches(
    hospitalId: UUID?,
    status: String?,
    entityType: String?,
  ): List<BatchView> {
    val wantedStatus = status.trimOrNull()?.uppercase()
    val wantedEntity = entityType.trimOrNull()?.uppercase()
    return scoped(
      hospitalId,
      { batchRepository.findAllByOrderByCreatedAtDesc() },
      { batchRepository.findByHospitalIdOrderByCreatedAtDesc(it) },
    ).filter { wantedStatus == null || it.status.equals(wantedStatus, ignoreCase = true) }
      .filter { wantedEntity == null || it.entityType.equals(wantedEntity, ignoreCase = true) }
      .map(BatchView::from)
  }

  @Transactional
  fun createBatch(
    hospitalId: UUID,
    dto: BatchCreateDto,
    actorId: UUID?,
  ): BatchView {
    val batchNumber = dto.batchNumber.trimOrNull() ?: throw IllegalArgumentException("BATCH_NUMBER_REQUIRED")
    val sourceSystem = dto.sourceSystem.trimOrNull() ?: throw IllegalArgumentException("BATCH_SOURCE_SYSTEM_REQUIRED")
    val entityType = dto.entityType.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("BATCH_ENTITY_TYPE_REQUIRED")
    if (entityType !in entityTypes) throw IllegalArgumentException("BATCH_ENTITY_TYPE_INVALID")
    val totalRows = dto.totalRows ?: 0
    if (totalRows < 0) throw IllegalArgumentException("BATCH_TOTAL_ROWS_INVALID")
    val saved =
      batchRepository.save(
        MigrationBatch(
          hospitalId = hospitalId,
          batchNumber = batchNumber,
          sourceSystem = sourceSystem,
          entityType = entityType,
          totalRows = totalRows,
          status = "CREATED",
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return BatchView.from(saved)
  }

  @Transactional
  fun updateBatchStatus(
    hospitalId: UUID?,
    id: UUID,
    dto: BatchStatusDto,
    actorId: UUID?,
  ): BatchView {
    val batch =
      batchRepository.findById(id).orElseThrow { IllegalArgumentException("BATCH_NOT_FOUND") }
    if (hospitalId != null && batch.hospitalId != hospitalId) throw IllegalArgumentException("BATCH_NOT_FOUND")
    val next = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("BATCH_STATUS_REQUIRED")
    if (next !in batchStatuses) throw IllegalArgumentException("BATCH_STATUS_INVALID")
    dto.processedRows?.let {
      if (it < 0) throw IllegalArgumentException("BATCH_COUNTS_INVALID")
      batch.processedRows = it
    }
    dto.succeededRows?.let {
      if (it < 0) throw IllegalArgumentException("BATCH_COUNTS_INVALID")
      batch.succeededRows = it
    }
    dto.failedRows?.let {
      if (it < 0) throw IllegalArgumentException("BATCH_COUNTS_INVALID")
      batch.failedRows = it
    }
    batch.status = next
    if (next == "RUNNING" && batch.startedAt == null) batch.startedAt = Instant.now()
    if (next == "COMPLETED") {
      batch.completedAt = dto.completedAt ?: batch.completedAt ?: Instant.now()
    } else {
      dto.completedAt?.let { batch.completedAt = it }
    }
    batch.updatedBy = actorId
    val saved = batchRepository.save(batch)
    if (next == "COMPLETED") {
      publishEvent(
        eventType = "migrationops.batch_completed",
        entityType = "migration_batch",
        entityId = saved.id,
        hospitalId = saved.hospitalId,
        payload =
          mapOf(
            "batchId" to saved.id,
            "batchNumber" to saved.batchNumber,
            "entityType" to saved.entityType,
            "totalRows" to saved.totalRows,
            "processedRows" to saved.processedRows,
            "succeededRows" to saved.succeededRows,
            "failedRows" to saved.failedRows,
            "status" to saved.status,
            "completedAt" to saved.completedAt,
          ),
      )
    }
    return BatchView.from(saved)
  }

  // --- row errors ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun listRowErrors(
    hospitalId: UUID?,
    batchId: UUID?,
    status: String?,
  ): List<RowErrorView> {
    val wantedStatus = status.trimOrNull()?.uppercase()
    return scoped(
      hospitalId,
      { rowErrorRepository.findAllByOrderByCreatedAtDesc() },
      { rowErrorRepository.findByHospitalIdOrderByCreatedAtDesc(it) },
    ).filter { batchId == null || it.batchId == batchId }
      .filter { wantedStatus == null || it.status.equals(wantedStatus, ignoreCase = true) }
      .map(RowErrorView::from)
  }

  @Transactional
  fun createRowError(
    hospitalId: UUID,
    dto: RowErrorCreateDto,
    actorId: UUID?,
  ): RowErrorView {
    val batchId = dto.batchId ?: throw IllegalArgumentException("ERROR_BATCH_REQUIRED")
    val batch =
      batchRepository.findById(batchId).orElseThrow { IllegalArgumentException("ERROR_BATCH_NOT_FOUND") }
    if (batch.hospitalId != hospitalId) throw IllegalArgumentException("ERROR_BATCH_NOT_FOUND")
    val rowNumber = dto.rowNumber ?: throw IllegalArgumentException("ERROR_ROW_NUMBER_REQUIRED")
    if (rowNumber < 1) throw IllegalArgumentException("ERROR_ROW_NUMBER_INVALID")
    val errorMessage = dto.errorMessage.trimOrNull() ?: throw IllegalArgumentException("ERROR_MESSAGE_REQUIRED")
    val saved =
      rowErrorRepository.save(
        MigrationRowError(
          hospitalId = hospitalId,
          batchId = batchId,
          rowNumber = rowNumber,
          sourceKey = dto.sourceKey.trimOrNull(),
          errorMessage = errorMessage,
          payload = dto.payload,
          status = "OPEN",
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return RowErrorView.from(saved)
  }

  @Transactional
  fun updateRowErrorStatus(
    hospitalId: UUID?,
    id: UUID,
    dto: RowErrorStatusDto,
    actorId: UUID?,
  ): RowErrorView {
    val error =
      rowErrorRepository.findById(id).orElseThrow { IllegalArgumentException("ERROR_NOT_FOUND") }
    if (hospitalId != null && error.hospitalId != hospitalId) throw IllegalArgumentException("ERROR_NOT_FOUND")
    val next = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("ERROR_STATUS_REQUIRED")
    if (next !in rowErrorStatuses) throw IllegalArgumentException("ERROR_STATUS_INVALID")
    error.status = next
    if (next == "OPEN") {
      error.resolvedBy = null
      error.resolvedAt = null
    } else {
      error.resolvedBy = actorId
      error.resolvedAt = Instant.now()
    }
    dto.notes.trimOrNull()?.let { error.notes = it }
    error.updatedBy = actorId
    return RowErrorView.from(rowErrorRepository.save(error))
  }

  // --- dual-run comparisons --------------------------------------------------
  @Transactional(readOnly = true)
  fun listDualRuns(
    hospitalId: UUID?,
    module: String?,
    status: String?,
  ): List<DualRunView> {
    val wantedModule = module.trimOrNull()
    val wantedStatus = status.trimOrNull()?.uppercase()
    return scoped(
      hospitalId,
      { dualRunRepository.findAllByOrderByCreatedAtDesc() },
      { dualRunRepository.findByHospitalIdOrderByCreatedAtDesc(it) },
    ).filter { wantedModule == null || it.module.equals(wantedModule, ignoreCase = true) }
      .filter { wantedStatus == null || it.status.equals(wantedStatus, ignoreCase = true) }
      .map(DualRunView::from)
  }

  @Transactional
  fun createDualRun(
    hospitalId: UUID,
    dto: DualRunCreateDto,
    actorId: UUID?,
  ): DualRunView {
    val comparisonDate = dto.comparisonDate ?: throw IllegalArgumentException("DUAL_RUN_DATE_REQUIRED")
    val module = dto.module.trimOrNull() ?: throw IllegalArgumentException("DUAL_RUN_MODULE_REQUIRED")
    val sourceTotal = dto.sourceTotal ?: 0
    val targetTotal = dto.targetTotal ?: 0
    if (sourceTotal < 0 || targetTotal < 0) throw IllegalArgumentException("DUAL_RUN_TOTALS_INVALID")
    val variance = targetTotal - sourceTotal
    val status = if (variance == 0) "MATCH" else "VARIANCE"
    val saved =
      dualRunRepository.save(
        DualRunComparison(
          hospitalId = hospitalId,
          comparisonDate = comparisonDate,
          module = module,
          sourceTotal = sourceTotal,
          targetTotal = targetTotal,
          variance = variance,
          status = status,
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    if (status == "VARIANCE") {
      publishDualRunVariance(saved)
    }
    return DualRunView.from(saved)
  }

  @Transactional
  fun updateDualRunStatus(
    hospitalId: UUID?,
    id: UUID,
    dto: DualRunStatusDto,
    actorId: UUID?,
  ): DualRunView {
    val comparison =
      dualRunRepository.findById(id).orElseThrow { IllegalArgumentException("DUAL_RUN_NOT_FOUND") }
    if (hospitalId != null && comparison.hospitalId != hospitalId) throw IllegalArgumentException("DUAL_RUN_NOT_FOUND")
    val next = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("DUAL_RUN_STATUS_REQUIRED")
    if (next !in dualRunStatuses) throw IllegalArgumentException("DUAL_RUN_STATUS_INVALID")
    comparison.status = next
    dto.reviewedBy?.let { comparison.reviewedBy = it }
    dto.notes.trimOrNull()?.let { comparison.notes = it }
    comparison.updatedBy = actorId
    val saved = dualRunRepository.save(comparison)
    if (next == "VARIANCE") {
      publishDualRunVariance(saved)
    }
    return DualRunView.from(saved)
  }

  private fun publishDualRunVariance(comparison: DualRunComparison) {
    publishEvent(
      eventType = "migrationops.dual_run_variance",
      entityType = "dual_run_comparison",
      entityId = comparison.id,
      hospitalId = comparison.hospitalId,
      payload =
        mapOf(
          "comparisonId" to comparison.id,
          "comparisonDate" to comparison.comparisonDate,
          "module" to comparison.module,
          "sourceTotal" to comparison.sourceTotal,
          "targetTotal" to comparison.targetTotal,
          "variance" to comparison.variance,
          "status" to comparison.status,
        ),
    )
  }

  // --- cutover checklist -----------------------------------------------------
  @Transactional(readOnly = true)
  fun listCutover(
    hospitalId: UUID?,
    status: String?,
    category: String?,
  ): List<CutoverView> {
    val wantedStatus = status.trimOrNull()?.uppercase()
    val wantedCategory = category.trimOrNull()?.uppercase()
    return scoped(
      hospitalId,
      { cutoverRepository.findAllByOrderByCreatedAtDesc() },
      { cutoverRepository.findByHospitalIdOrderByCreatedAtDesc(it) },
    ).filter { wantedStatus == null || it.status.equals(wantedStatus, ignoreCase = true) }
      .filter { wantedCategory == null || it.category.equals(wantedCategory, ignoreCase = true) }
      .map(CutoverView::from)
  }

  @Transactional
  fun createCutover(
    hospitalId: UUID,
    dto: CutoverCreateDto,
    actorId: UUID?,
  ): CutoverView {
    val itemCode = dto.itemCode.trimOrNull() ?: throw IllegalArgumentException("CUTOVER_ITEM_CODE_REQUIRED")
    val itemName = dto.itemName.trimOrNull() ?: throw IllegalArgumentException("CUTOVER_ITEM_NAME_REQUIRED")
    val category = dto.category.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("CUTOVER_CATEGORY_REQUIRED")
    if (category !in cutoverCategories) throw IllegalArgumentException("CUTOVER_CATEGORY_INVALID")
    val saved =
      cutoverRepository.save(
        CutoverChecklistItem(
          hospitalId = hospitalId,
          goLiveDate = dto.goLiveDate,
          itemCode = itemCode,
          itemName = itemName,
          category = category,
          status = "PENDING",
          owner = dto.owner.trimOrNull(),
          dueDate = dto.dueDate,
          evidenceReference = dto.evidenceReference.trimOrNull(),
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return CutoverView.from(saved)
  }

  @Transactional
  fun updateCutoverStatus(
    hospitalId: UUID?,
    id: UUID,
    dto: CutoverStatusDto,
    actorId: UUID?,
  ): CutoverView {
    val item =
      cutoverRepository.findById(id).orElseThrow { IllegalArgumentException("CUTOVER_NOT_FOUND") }
    if (hospitalId != null && item.hospitalId != hospitalId) throw IllegalArgumentException("CUTOVER_NOT_FOUND")
    val next = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("CUTOVER_STATUS_REQUIRED")
    if (next !in cutoverStatuses) throw IllegalArgumentException("CUTOVER_STATUS_INVALID")
    item.status = next
    dto.owner.trimOrNull()?.let { item.owner = it }
    dto.evidenceReference.trimOrNull()?.let { item.evidenceReference = it }
    dto.notes.trimOrNull()?.let { item.notes = it }
    item.updatedBy = actorId
    return CutoverView.from(cutoverRepository.save(item))
  }

  // --- rollback plans --------------------------------------------------------
  @Transactional(readOnly = true)
  fun listRollbackPlans(
    hospitalId: UUID?,
    status: String?,
  ): List<RollbackPlanView> {
    val wantedStatus = status.trimOrNull()?.uppercase()
    return scoped(
      hospitalId,
      { rollbackRepository.findAllByOrderByCreatedAtDesc() },
      { rollbackRepository.findByHospitalIdOrderByCreatedAtDesc(it) },
    ).filter { wantedStatus == null || it.status.equals(wantedStatus, ignoreCase = true) }
      .map(RollbackPlanView::from)
  }

  @Transactional
  fun createRollbackPlan(
    hospitalId: UUID,
    dto: RollbackPlanCreateDto,
    actorId: UUID?,
  ): RollbackPlanView {
    val planName = dto.planName.trimOrNull() ?: throw IllegalArgumentException("ROLLBACK_PLAN_NAME_REQUIRED")
    val triggerCondition = dto.triggerCondition.trimOrNull() ?: throw IllegalArgumentException("ROLLBACK_TRIGGER_REQUIRED")
    val saved =
      rollbackRepository.save(
        RollbackPlan(
          hospitalId = hospitalId,
          planName = planName,
          triggerCondition = triggerCondition,
          rollbackSteps = dto.rollbackSteps,
          status = "DRAFT",
          notes = dto.notes.trimOrNull(),
        ).also { it.createdBy = actorId },
      )
    return RollbackPlanView.from(saved)
  }

  @Transactional
  fun updateRollbackPlanStatus(
    hospitalId: UUID?,
    id: UUID,
    dto: RollbackStatusDto,
    actorId: UUID?,
  ): RollbackPlanView {
    val plan =
      rollbackRepository.findById(id).orElseThrow { IllegalArgumentException("ROLLBACK_PLAN_NOT_FOUND") }
    if (hospitalId != null && plan.hospitalId != hospitalId) throw IllegalArgumentException("ROLLBACK_PLAN_NOT_FOUND")
    val next = dto.status.trimOrNull()?.uppercase() ?: throw IllegalArgumentException("ROLLBACK_STATUS_REQUIRED")
    if (next !in rollbackStatuses) throw IllegalArgumentException("ROLLBACK_STATUS_INVALID")
    plan.status = next
    if (next == "TESTED") {
      plan.testedAt = dto.testedAt ?: plan.testedAt ?: Instant.now()
    } else {
      dto.testedAt?.let { plan.testedAt = it }
    }
    if (next == "APPROVED" || next == "TESTED") {
      plan.approvedBy = dto.approvedBy ?: plan.approvedBy ?: actorId
    } else {
      dto.approvedBy?.let { plan.approvedBy = it }
    }
    plan.updatedBy = actorId
    return RollbackPlanView.from(rollbackRepository.save(plan))
  }

  // --- summary ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID?): MigrationOpsSummaryView {
    val batches =
      scoped(
        hospitalId,
        { batchRepository.findAll() },
        { batchRepository.findByHospitalIdOrderByCreatedAtDesc(it) },
      )
    val rowErrors =
      scoped(
        hospitalId,
        { rowErrorRepository.findAll() },
        { rowErrorRepository.findByHospitalIdOrderByCreatedAtDesc(it) },
      )
    val dualRuns =
      scoped(
        hospitalId,
        { dualRunRepository.findAll() },
        { dualRunRepository.findByHospitalIdOrderByCreatedAtDesc(it) },
      )
    val cutover =
      scoped(
        hospitalId,
        { cutoverRepository.findAll() },
        { cutoverRepository.findByHospitalIdOrderByCreatedAtDesc(it) },
      )
    val rollbacks =
      scoped(
        hospitalId,
        { rollbackRepository.findAll() },
        { rollbackRepository.findByHospitalIdOrderByCreatedAtDesc(it) },
      )
    return MigrationOpsSummaryView(
      openBatches = batches.count { it.status !in setOf("COMPLETED", "RECONCILED") }.toLong(),
      openRowErrors = rowErrors.count { it.status == "OPEN" }.toLong(),
      dualRunVariances = dualRuns.count { it.status == "VARIANCE" }.toLong(),
      cutoverBlocked = cutover.count { it.status == "BLOCKED" }.toLong(),
      cutoverPending = cutover.count { it.status == "PENDING" }.toLong(),
      approvedRollbackPlans = rollbacks.count { it.status == "APPROVED" }.toLong(),
    )
  }
}
