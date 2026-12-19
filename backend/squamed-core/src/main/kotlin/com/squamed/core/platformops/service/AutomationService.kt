package com.squamed.core.platformops.service

import com.squamed.core.platformops.api.ChecklistCreateRequest
import com.squamed.core.platformops.api.ChecklistUpdateRequest
import com.squamed.core.platformops.api.ChecklistView
import com.squamed.core.platformops.api.CostRecordRequest
import com.squamed.core.platformops.api.CostRecordView
import com.squamed.core.platformops.api.CostSummaryView
import com.squamed.core.platformops.api.RunbookRequest
import com.squamed.core.platformops.api.RunbookView
import com.squamed.core.platformops.domain.OpsAlertRunbook
import com.squamed.core.platformops.domain.OpsCostRecord
import com.squamed.core.platformops.repository.OpsAlertRunbookRepository
import com.squamed.core.platformops.repository.OpsCostRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class AutomationService(
  private val runbookRepository: OpsAlertRunbookRepository,
  private val costRecordRepository: OpsCostRecordRepository,
  private val reliabilityService: ReliabilityService,
) {
  private fun visible(
    hospitalId: UUID?,
    rowHospitalId: UUID?,
  ): Boolean = hospitalId == null || rowHospitalId == null || rowHospitalId == hospitalId

  @Transactional(readOnly = true)
  fun runbooks(hospitalId: UUID?): List<RunbookView> =
    runbookRepository.findAllByOrderByCreatedAtDesc().filter { visible(hospitalId, it.hospitalId) }.map(::runbookView)

  @Transactional
  fun upsertRunbook(
    req: RunbookRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): RunbookView {
    require(req.alertCode.isNotBlank() && req.title.isNotBlank() && req.steps.isNotBlank()) { "RUNBOOK_FIELDS_REQUIRED" }
    val existing =
      runbookRepository.findAllByOrderByCreatedAtDesc().firstOrNull {
        it.hospitalId == hospitalId && it.alertCode.equals(req.alertCode.trim(), true)
      }
    val row =
      existing ?: OpsAlertRunbook(hospitalId = hospitalId, alertCode = req.alertCode.trim(), title = req.title.trim(), steps = req.steps.trim())
        .also { it.createdBy = actorId }
    row.alertCode = req.alertCode.trim()
    row.title = req.title.trim()
    row.steps = req.steps.trim()
    row.owner = req.owner
    row.escalationContact = req.escalationContact
    row.lastReviewedAt = Instant.now()
    row.updatedBy = actorId
    return runbookView(runbookRepository.save(row))
  }

  @Transactional(readOnly = true)
  fun costRecords(hospitalId: UUID?): List<CostRecordView> =
    costRecordRepository.findAllByOrderByPeriodStartDesc().filter { visible(hospitalId, it.hospitalId) }.map(::costView)

  @Transactional
  fun createCostRecord(
    req: CostRecordRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): CostRecordView {
    require(req.category.isNotBlank()) { "COST_CATEGORY_REQUIRED" }
    require(req.amount >= BigDecimal.ZERO) { "COST_AMOUNT_INVALID" }
    require(!req.periodEnd.isBefore(req.periodStart)) { "COST_PERIOD_INVALID" }
    val saved =
      costRecordRepository.save(
        OpsCostRecord(
          hospitalId = hospitalId,
          category = req.category.trim().uppercase(),
          provider = req.provider,
          periodStart = req.periodStart,
          periodEnd = req.periodEnd,
          amount = req.amount,
          currency = req.currency.uppercase(),
          notes = req.notes,
        ).also { it.createdBy = actorId },
      )
    return costView(saved)
  }

  @Transactional(readOnly = true)
  fun costSummary(hospitalId: UUID?): CostSummaryView {
    val rows = costRecordRepository.findAllByOrderByPeriodStartDesc().filter { visible(hospitalId, it.hospitalId) }
    val total = rows.fold(BigDecimal.ZERO) { acc, row -> acc + row.amount }
    val byCategory = rows.groupBy { it.category }.mapValues { (_, list) -> list.fold(BigDecimal.ZERO) { acc, row -> acc + row.amount } }
    return CostSummaryView(
      hospitalId = hospitalId,
      totalAmount = total,
      currency = rows.firstOrNull()?.currency ?: "USD",
      byCategory = byCategory,
      records = rows.size,
    )
  }

  @Transactional(readOnly = true)
  fun loadChaosChecklist(hospitalId: UUID?): List<ChecklistView> = reliabilityService.checklist("LOAD_CHAOS", hospitalId)

  @Transactional
  fun createLoadChaosItem(
    req: ChecklistCreateRequest,
    hospitalId: UUID?,
    actorId: UUID?,
  ): ChecklistView = reliabilityService.createChecklistItem(req.copy(checklistType = "LOAD_CHAOS"), hospitalId, actorId)

  @Transactional
  fun updateLoadChaosItem(
    id: UUID,
    req: ChecklistUpdateRequest,
    boundHospitalId: UUID?,
    actorId: UUID?,
  ): ChecklistView = reliabilityService.updateChecklistItem(id, req, boundHospitalId, actorId)

  private fun runbookView(entity: OpsAlertRunbook) =
    RunbookView(
      entity.id,
      entity.hospitalId,
      entity.alertCode,
      entity.title,
      entity.steps,
      entity.owner,
      entity.escalationContact,
      entity.lastReviewedAt,
    )

  private fun costView(entity: OpsCostRecord) =
    CostRecordView(
      entity.id,
      entity.hospitalId,
      entity.category,
      entity.provider,
      entity.periodStart,
      entity.periodEnd,
      entity.amount,
      entity.currency,
      entity.notes,
    )
}
