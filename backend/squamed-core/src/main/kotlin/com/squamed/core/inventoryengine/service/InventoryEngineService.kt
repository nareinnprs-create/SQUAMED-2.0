package com.squamed.core.inventoryengine.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.inventoryengine.api.InventoryEngineExpiryQuarantineDto
import com.squamed.core.inventoryengine.api.InventoryEngineExpiryQuarantineRequest
import com.squamed.core.inventoryengine.api.InventoryEngineFefoLineDto
import com.squamed.core.inventoryengine.api.InventoryEngineFefoLineRequest
import com.squamed.core.inventoryengine.api.InventoryEngineFefoRunDto
import com.squamed.core.inventoryengine.api.InventoryEngineFefoRunRequest
import com.squamed.core.inventoryengine.api.InventoryEngineReorderSuggestionDto
import com.squamed.core.inventoryengine.api.InventoryEngineReorderSuggestionRequest
import com.squamed.core.inventoryengine.api.InventoryEngineStatusRequest
import com.squamed.core.inventoryengine.api.InventoryEngineStockBillingReconDto
import com.squamed.core.inventoryengine.api.InventoryEngineStockBillingReconRequest
import com.squamed.core.inventoryengine.api.InventoryEngineStockItemDto
import com.squamed.core.inventoryengine.api.InventoryEngineStockItemRequest
import com.squamed.core.inventoryengine.domain.InventoryEngineExpiryQuarantine
import com.squamed.core.inventoryengine.domain.InventoryEngineFefoLine
import com.squamed.core.inventoryengine.domain.InventoryEngineFefoRun
import com.squamed.core.inventoryengine.domain.InventoryEngineReorderSuggestion
import com.squamed.core.inventoryengine.domain.InventoryEngineStockBillingRecon
import com.squamed.core.inventoryengine.domain.InventoryEngineStockItem
import com.squamed.core.inventoryengine.repository.InventoryEngineExpiryQuarantineRepository
import com.squamed.core.inventoryengine.repository.InventoryEngineFefoLineRepository
import com.squamed.core.inventoryengine.repository.InventoryEngineFefoRunRepository
import com.squamed.core.inventoryengine.repository.InventoryEngineReorderSuggestionRepository
import com.squamed.core.inventoryengine.repository.InventoryEngineStockBillingReconRepository
import com.squamed.core.inventoryengine.repository.InventoryEngineStockItemRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Service
class InventoryEngineService(
  private val stockItemRepository: InventoryEngineStockItemRepository,
  private val fefoRunRepository: InventoryEngineFefoRunRepository,
  private val fefoLineRepository: InventoryEngineFefoLineRepository,
  private val reorderRepository: InventoryEngineReorderSuggestionRepository,
  private val quarantineRepository: InventoryEngineExpiryQuarantineRepository,
  private val reconRepository: InventoryEngineStockBillingReconRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val ITEM_STATUSES = setOf("ACTIVE", "QUARANTINED", "EXPIRED")
    val RUN_STATUSES = setOf("COMPLETED", "FAILED")
    val LINE_STATUSES = setOf("ALLOCATED", "SHORT")
    val REORDER_STATUSES = setOf("OPEN", "ORDERED", "IGNORED")
    val QUARANTINE_STATUSES = setOf("QUARANTINED", "DISCARDED", "RELEASED")
    val RECON_STATUSES = setOf("OPEN", "RECONCILED", "VARIANCE")
  }

  // --- Stock items ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun stockItems(
    hospitalId: UUID,
    itemCode: String?,
    location: String?,
    status: String?,
  ): List<InventoryEngineStockItemDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ITEM_STATUSES) { "INVENTORYENGINE_ITEM_STATUS_INVALID" }
    val code = itemCode?.trim()?.ifEmpty { null }
    val loc = location?.trim()?.ifEmpty { null }
    return stockItemRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { code == null || it.itemCode.equals(code, ignoreCase = true) }
      .filter { loc == null || it.location.equals(loc, ignoreCase = true) }
      .filter { st == null || it.status == st }
      .map { InventoryEngineStockItemDto.from(it) }
  }

  @Transactional
  fun createStockItem(
    hospitalId: UUID,
    req: InventoryEngineStockItemRequest,
  ): InventoryEngineStockItemDto {
    val itemCode = req.itemCode?.trim().orEmpty()
    require(itemCode.isNotEmpty() && itemCode.length <= 60) { "INVENTORYENGINE_ITEM_CODE_INVALID" }
    val itemName = req.itemName?.trim().orEmpty()
    require(itemName.isNotEmpty() && itemName.length <= 200) { "INVENTORYENGINE_ITEM_NAME_INVALID" }
    val location = req.location?.trim().orEmpty()
    require(location.isNotEmpty() && location.length <= 120) { "INVENTORYENGINE_LOCATION_INVALID" }
    val quantity = req.quantity ?: throw IllegalArgumentException("INVENTORYENGINE_QUANTITY_REQUIRED")
    require(quantity >= BigDecimal.ZERO) { "INVENTORYENGINE_QUANTITY_INVALID" }
    val reorderLevel = req.reorderLevel ?: BigDecimal.ZERO
    require(reorderLevel >= BigDecimal.ZERO) { "INVENTORYENGINE_REORDER_LEVEL_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in ITEM_STATUSES) { "INVENTORYENGINE_ITEM_STATUS_INVALID" }
    val saved =
      stockItemRepository.save(
        InventoryEngineStockItem(
          hospitalId = hospitalId,
          itemCode = itemCode,
          itemName = itemName,
          location = location,
          batchNo =
            req.batchNo
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          expiryDate = req.expiryDate,
          quantity = quantity,
          reorderLevel = reorderLevel,
          status = status,
        ),
      )
    return InventoryEngineStockItemDto.from(saved)
  }

  @Transactional
  fun updateStockItemStatus(
    id: UUID,
    hospitalId: UUID,
    req: InventoryEngineStatusRequest,
  ): InventoryEngineStockItemDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ITEM_STATUSES) { "INVENTORYENGINE_ITEM_STATUS_INVALID" }
    val item =
      stockItemRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("INVENTORYENGINE_STOCK_ITEM_NOT_FOUND")
    item.status = status
    return InventoryEngineStockItemDto.from(stockItemRepository.save(item))
  }

  // --- FEFO runs -----------------------------------------------------------
  @Transactional(readOnly = true)
  fun fefoRuns(
    hospitalId: UUID,
    itemCode: String?,
    status: String?,
  ): List<InventoryEngineFefoRunDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RUN_STATUSES) { "INVENTORYENGINE_RUN_STATUS_INVALID" }
    val code = itemCode?.trim()?.ifEmpty { null }
    return fefoRunRepository
      .findByHospitalIdOrderByRanAtDesc(hospitalId)
      .filter { code == null || it.itemCode.equals(code, ignoreCase = true) }
      .filter { st == null || it.status == st }
      .map { InventoryEngineFefoRunDto.from(it) }
  }

  @Transactional
  fun createFefoRun(
    hospitalId: UUID,
    req: InventoryEngineFefoRunRequest,
  ): InventoryEngineFefoRunDto {
    val requestRef = req.requestRef?.trim().orEmpty()
    require(requestRef.isNotEmpty() && requestRef.length <= 120) { "INVENTORYENGINE_REQUEST_REF_INVALID" }
    val itemCode = req.itemCode?.trim().orEmpty()
    require(itemCode.isNotEmpty() && itemCode.length <= 60) { "INVENTORYENGINE_ITEM_CODE_INVALID" }
    val requestedQty = req.requestedQty ?: throw IllegalArgumentException("INVENTORYENGINE_REQUESTED_QTY_REQUIRED")
    require(requestedQty > BigDecimal.ZERO) { "INVENTORYENGINE_REQUESTED_QTY_INVALID" }

    val today = LocalDate.now()
    val candidates =
      stockItemRepository
        .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
        .filter { it.status == "ACTIVE" && it.itemCode.equals(itemCode, ignoreCase = true) }
        .filter { it.quantity > BigDecimal.ZERO }
        .filter { it.expiryDate == null || !it.expiryDate!!.isBefore(today) }
        .sortedWith(compareBy(nullsLast()) { it.expiryDate })

    var remaining = requestedQty
    var allocated = BigDecimal.ZERO
    val run =
      fefoRunRepository.save(
        InventoryEngineFefoRun(
          hospitalId = hospitalId,
          requestRef = requestRef,
          itemCode = itemCode,
          requestedQty = requestedQty,
          allocatedQty = BigDecimal.ZERO,
          status = "COMPLETED",
          ranAt = Instant.now(),
        ),
      )

    for (item in candidates) {
      if (remaining <= BigDecimal.ZERO) break
      val take = minOf(remaining, item.quantity)
      if (take <= BigDecimal.ZERO) continue
      item.quantity = item.quantity - take
      stockItemRepository.save(item)
      fefoLineRepository.save(
        InventoryEngineFefoLine(
          hospitalId = hospitalId,
          runId = run.id,
          stockItemId = item.id,
          batchNo = item.batchNo,
          expiryDate = item.expiryDate,
          qty = take,
          status = "ALLOCATED",
        ),
      )
      remaining -= take
      allocated += take
    }

    if (remaining > BigDecimal.ZERO) {
      fefoLineRepository.save(
        InventoryEngineFefoLine(
          hospitalId = hospitalId,
          runId = run.id,
          stockItemId = null,
          batchNo = null,
          expiryDate = null,
          qty = remaining,
          status = "SHORT",
        ),
      )
    }

    run.allocatedQty = allocated
    run.status = if (remaining > BigDecimal.ZERO) "FAILED" else "COMPLETED"
    val saved = fefoRunRepository.save(run)

    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "inventoryengine.fefo_allocated",
        occurredAt = Instant.now(),
        source = "inventoryengine",
        entityType = "fefo_allocation_run",
        entityId = saved.id,
        hospitalId = hospitalId,
        payload =
          mapOf(
            "runId" to saved.id,
            "requestRef" to saved.requestRef,
            "itemCode" to saved.itemCode,
            "requestedQty" to saved.requestedQty,
            "allocatedQty" to saved.allocatedQty,
            "status" to saved.status,
            "location" to "INVENTORY",
          ),
      ),
    )
    return InventoryEngineFefoRunDto.from(saved)
  }

  // --- FEFO lines ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun fefoLines(
    hospitalId: UUID,
    runId: UUID?,
    status: String?,
  ): List<InventoryEngineFefoLineDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in LINE_STATUSES) { "INVENTORYENGINE_LINE_STATUS_INVALID" }
    return fefoLineRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { runId == null || it.runId == runId }
      .filter { st == null || it.status == st }
      .map { InventoryEngineFefoLineDto.from(it) }
  }

  @Transactional
  fun createFefoLine(
    hospitalId: UUID,
    req: InventoryEngineFefoLineRequest,
  ): InventoryEngineFefoLineDto {
    val qty = req.qty ?: throw IllegalArgumentException("INVENTORYENGINE_QTY_REQUIRED")
    require(qty >= BigDecimal.ZERO) { "INVENTORYENGINE_QTY_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ALLOCATED"
    require(status in LINE_STATUSES) { "INVENTORYENGINE_LINE_STATUS_INVALID" }
    req.runId?.let {
      fefoRunRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("INVENTORYENGINE_RUN_NOT_FOUND")
    }
    req.stockItemId?.let {
      stockItemRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("INVENTORYENGINE_STOCK_ITEM_NOT_FOUND")
    }
    val saved =
      fefoLineRepository.save(
        InventoryEngineFefoLine(
          hospitalId = hospitalId,
          runId = req.runId,
          stockItemId = req.stockItemId,
          batchNo =
            req.batchNo
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          expiryDate = req.expiryDate,
          qty = qty,
          status = status,
        ),
      )
    return InventoryEngineFefoLineDto.from(saved)
  }

  // --- Reorder suggestions -------------------------------------------------
  @Transactional(readOnly = true)
  fun reorderSuggestions(
    hospitalId: UUID,
    status: String?,
    itemCode: String?,
  ): List<InventoryEngineReorderSuggestionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in REORDER_STATUSES) { "INVENTORYENGINE_REORDER_STATUS_INVALID" }
    val code = itemCode?.trim()?.ifEmpty { null }
    return reorderRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { code == null || it.itemCode.equals(code, ignoreCase = true) }
      .map { InventoryEngineReorderSuggestionDto.from(it) }
  }

  @Transactional
  fun createReorderSuggestion(
    hospitalId: UUID,
    req: InventoryEngineReorderSuggestionRequest,
  ): InventoryEngineReorderSuggestionDto {
    val itemCode = req.itemCode?.trim().orEmpty()
    require(itemCode.isNotEmpty() && itemCode.length <= 60) { "INVENTORYENGINE_ITEM_CODE_INVALID" }
    val location = req.location?.trim().orEmpty()
    require(location.isNotEmpty() && location.length <= 120) { "INVENTORYENGINE_LOCATION_INVALID" }
    val currentQty = req.currentQty ?: BigDecimal.ZERO
    require(currentQty >= BigDecimal.ZERO) { "INVENTORYENGINE_CURRENT_QTY_INVALID" }
    val reorderLevel = req.reorderLevel ?: BigDecimal.ZERO
    require(reorderLevel >= BigDecimal.ZERO) { "INVENTORYENGINE_REORDER_LEVEL_INVALID" }
    val suggestedQty = req.suggestedQty ?: (reorderLevel - currentQty).max(BigDecimal.ZERO)
    require(suggestedQty >= BigDecimal.ZERO) { "INVENTORYENGINE_SUGGESTED_QTY_INVALID" }
    val saved =
      reorderRepository.save(
        InventoryEngineReorderSuggestion(
          hospitalId = hospitalId,
          itemCode = itemCode,
          location = location,
          currentQty = currentQty,
          reorderLevel = reorderLevel,
          suggestedQty = suggestedQty,
          status = "OPEN",
        ),
      )
    return InventoryEngineReorderSuggestionDto.from(saved)
  }

  @Transactional
  fun updateReorderStatus(
    id: UUID,
    hospitalId: UUID,
    req: InventoryEngineStatusRequest,
  ): InventoryEngineReorderSuggestionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in REORDER_STATUSES) { "INVENTORYENGINE_REORDER_STATUS_INVALID" }
    val suggestion =
      reorderRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("INVENTORYENGINE_REORDER_NOT_FOUND")
    val wasOrdered = suggestion.status == "ORDERED"
    suggestion.status = status
    val saved = reorderRepository.save(suggestion)
    if (status == "ORDERED" && !wasOrdered) {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "inventoryengine.reorder_ordered",
          occurredAt = Instant.now(),
          source = "inventoryengine",
          entityType = "reorder_suggestion",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "reorderId" to saved.id,
              "itemCode" to saved.itemCode,
              "itemLocation" to saved.location,
              "suggestedQty" to saved.suggestedQty,
              "status" to saved.status,
              "location" to "INVENTORY",
            ),
        ),
      )
    }
    return InventoryEngineReorderSuggestionDto.from(saved)
  }

  // --- Expiry quarantine ---------------------------------------------------
  @Transactional(readOnly = true)
  fun expiryQuarantine(
    hospitalId: UUID,
    status: String?,
    itemCode: String?,
  ): List<InventoryEngineExpiryQuarantineDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in QUARANTINE_STATUSES) { "INVENTORYENGINE_QUARANTINE_STATUS_INVALID" }
    val code = itemCode?.trim()?.ifEmpty { null }
    return quarantineRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { code == null || it.itemCode.equals(code, ignoreCase = true) }
      .map { InventoryEngineExpiryQuarantineDto.from(it) }
  }

  @Transactional
  fun createExpiryQuarantine(
    hospitalId: UUID,
    req: InventoryEngineExpiryQuarantineRequest,
  ): InventoryEngineExpiryQuarantineDto {
    val itemCode = req.itemCode?.trim().orEmpty()
    require(itemCode.isNotEmpty() && itemCode.length <= 60) { "INVENTORYENGINE_ITEM_CODE_INVALID" }
    val expiryDate = req.expiryDate ?: throw IllegalArgumentException("INVENTORYENGINE_EXPIRY_DATE_REQUIRED")
    val quantity = req.quantity ?: throw IllegalArgumentException("INVENTORYENGINE_QUANTITY_REQUIRED")
    require(quantity >= BigDecimal.ZERO) { "INVENTORYENGINE_QUANTITY_INVALID" }
    req.stockItemId?.let {
      stockItemRepository.findByIdAndHospitalId(it, hospitalId)
        ?: throw IllegalArgumentException("INVENTORYENGINE_STOCK_ITEM_NOT_FOUND")
    }
    val saved =
      quarantineRepository.save(
        InventoryEngineExpiryQuarantine(
          hospitalId = hospitalId,
          stockItemId = req.stockItemId,
          itemCode = itemCode,
          expiryDate = expiryDate,
          quantity = quantity,
          status = "QUARANTINED",
        ),
      )
    return InventoryEngineExpiryQuarantineDto.from(saved)
  }

  @Transactional
  fun updateQuarantineStatus(
    id: UUID,
    hospitalId: UUID,
    actorId: UUID?,
    req: InventoryEngineStatusRequest,
  ): InventoryEngineExpiryQuarantineDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in QUARANTINE_STATUSES) { "INVENTORYENGINE_QUARANTINE_STATUS_INVALID" }
    val record =
      quarantineRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("INVENTORYENGINE_QUARANTINE_NOT_FOUND")
    record.status = status
    if (status == "QUARANTINED") {
      record.actionedBy = null
      record.actionedAt = null
    } else {
      record.actionedBy = actorId
      record.actionedAt = Instant.now()
    }
    return InventoryEngineExpiryQuarantineDto.from(quarantineRepository.save(record))
  }

  // --- Stock-billing reconciliation ---------------------------------------
  @Transactional(readOnly = true)
  fun stockBillingRecon(
    hospitalId: UUID,
    status: String?,
    from: LocalDate?,
    to: LocalDate?,
  ): List<InventoryEngineStockBillingReconDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RECON_STATUSES) { "INVENTORYENGINE_RECON_STATUS_INVALID" }
    return reconRepository
      .findByHospitalIdOrderByBusinessDateDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { from == null || !it.businessDate.isBefore(from) }
      .filter { to == null || !it.businessDate.isAfter(to) }
      .map { InventoryEngineStockBillingReconDto.from(it) }
  }

  @Transactional
  fun createStockBillingRecon(
    hospitalId: UUID,
    req: InventoryEngineStockBillingReconRequest,
  ): InventoryEngineStockBillingReconDto {
    val businessDate = req.businessDate ?: throw IllegalArgumentException("INVENTORYENGINE_BUSINESS_DATE_REQUIRED")
    val stockIssued = req.stockIssuedValueInr ?: BigDecimal.ZERO
    val billed = req.billedValueInr ?: BigDecimal.ZERO
    require(stockIssued >= BigDecimal.ZERO) { "INVENTORYENGINE_STOCK_VALUE_INVALID" }
    require(billed >= BigDecimal.ZERO) { "INVENTORYENGINE_BILLED_VALUE_INVALID" }
    val variance = req.varianceInr ?: (stockIssued - billed)
    val saved =
      reconRepository.save(
        InventoryEngineStockBillingRecon(
          hospitalId = hospitalId,
          businessDate = businessDate,
          stockIssuedValueInr = stockIssued,
          billedValueInr = billed,
          varianceInr = variance,
          status = "OPEN",
        ),
      )
    return InventoryEngineStockBillingReconDto.from(saved)
  }

  @Transactional
  fun updateReconStatus(
    id: UUID,
    hospitalId: UUID,
    req: InventoryEngineStatusRequest,
  ): InventoryEngineStockBillingReconDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RECON_STATUSES) { "INVENTORYENGINE_RECON_STATUS_INVALID" }
    val recon =
      reconRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("INVENTORYENGINE_RECON_NOT_FOUND")
    val wasVariance = recon.status == "VARIANCE"
    recon.status = status
    recon.reconciledAt =
      when (status) {
        "RECONCILED" -> recon.reconciledAt ?: Instant.now()
        else -> null
      }
    val saved = reconRepository.save(recon)
    if (status == "VARIANCE" && !wasVariance) {
      domainEventPublisher.publish(
        DomainEvent(
          eventId = UUID.randomUUID(),
          eventType = "inventoryengine.stock_variance",
          occurredAt = Instant.now(),
          source = "inventoryengine",
          entityType = "stock_billing_recon",
          entityId = saved.id,
          hospitalId = hospitalId,
          payload =
            mapOf(
              "reconId" to saved.id,
              "businessDate" to saved.businessDate,
              "stockIssuedValueInr" to saved.stockIssuedValueInr,
              "billedValueInr" to saved.billedValueInr,
              "varianceInr" to saved.varianceInr,
              "status" to saved.status,
              "location" to "INVENTORY",
            ),
        ),
      )
    }
    return InventoryEngineStockBillingReconDto.from(saved)
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val items = stockItemRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val runs = fefoRunRepository.findByHospitalIdOrderByRanAtDesc(hospitalId)
    val lines = fefoLineRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val suggestions = reorderRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val quarantine = quarantineRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val recons = reconRepository.findByHospitalIdOrderByBusinessDateDesc(hospitalId)
    return mapOf(
      "activeStockItems" to items.count { it.status == "ACTIVE" },
      "completedFefoRuns" to runs.count { it.status == "COMPLETED" },
      "shortFefoLines" to lines.count { it.status == "SHORT" },
      "openReorderSuggestions" to suggestions.count { it.status == "OPEN" },
      "quarantinedItems" to quarantine.count { it.status == "QUARANTINED" },
      "openRecons" to recons.count { it.status == "OPEN" },
      "varianceRecons" to recons.count { it.status == "VARIANCE" },
    )
  }
}
