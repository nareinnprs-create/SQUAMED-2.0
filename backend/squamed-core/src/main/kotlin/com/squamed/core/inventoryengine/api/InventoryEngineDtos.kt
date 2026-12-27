package com.squamed.core.inventoryengine.api

import com.squamed.core.inventoryengine.domain.InventoryEngineExpiryQuarantine
import com.squamed.core.inventoryengine.domain.InventoryEngineFefoLine
import com.squamed.core.inventoryengine.domain.InventoryEngineFefoRun
import com.squamed.core.inventoryengine.domain.InventoryEngineReorderSuggestion
import com.squamed.core.inventoryengine.domain.InventoryEngineStockBillingRecon
import com.squamed.core.inventoryengine.domain.InventoryEngineStockItem
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class InventoryEngineStockItemDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val itemCode: String,
  val itemName: String,
  val location: String,
  val batchNo: String?,
  val expiryDate: LocalDate?,
  val quantity: BigDecimal,
  val reorderLevel: BigDecimal,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: InventoryEngineStockItem) =
      InventoryEngineStockItemDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        itemCode = entity.itemCode,
        itemName = entity.itemName,
        location = entity.location,
        batchNo = entity.batchNo,
        expiryDate = entity.expiryDate,
        quantity = entity.quantity,
        reorderLevel = entity.reorderLevel,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class InventoryEngineStockItemRequest(
  val itemCode: String? = null,
  val itemName: String? = null,
  val location: String? = null,
  val batchNo: String? = null,
  val expiryDate: LocalDate? = null,
  val quantity: BigDecimal? = null,
  val reorderLevel: BigDecimal? = null,
  val status: String? = null,
)

data class InventoryEngineStatusRequest(
  val status: String? = null,
)

data class InventoryEngineFefoRunDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val requestRef: String,
  val itemCode: String,
  val requestedQty: BigDecimal,
  val allocatedQty: BigDecimal,
  val status: String,
  val ranAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: InventoryEngineFefoRun) =
      InventoryEngineFefoRunDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        requestRef = entity.requestRef,
        itemCode = entity.itemCode,
        requestedQty = entity.requestedQty,
        allocatedQty = entity.allocatedQty,
        status = entity.status,
        ranAt = entity.ranAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class InventoryEngineFefoRunRequest(
  val requestRef: String? = null,
  val itemCode: String? = null,
  val requestedQty: BigDecimal? = null,
)

data class InventoryEngineFefoLineDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val runId: UUID?,
  val stockItemId: UUID?,
  val batchNo: String?,
  val expiryDate: LocalDate?,
  val qty: BigDecimal,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: InventoryEngineFefoLine) =
      InventoryEngineFefoLineDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        runId = entity.runId,
        stockItemId = entity.stockItemId,
        batchNo = entity.batchNo,
        expiryDate = entity.expiryDate,
        qty = entity.qty,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class InventoryEngineFefoLineRequest(
  val runId: UUID? = null,
  val stockItemId: UUID? = null,
  val batchNo: String? = null,
  val expiryDate: LocalDate? = null,
  val qty: BigDecimal? = null,
  val status: String? = null,
)

data class InventoryEngineReorderSuggestionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val itemCode: String,
  val location: String,
  val currentQty: BigDecimal,
  val reorderLevel: BigDecimal,
  val suggestedQty: BigDecimal,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: InventoryEngineReorderSuggestion) =
      InventoryEngineReorderSuggestionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        itemCode = entity.itemCode,
        location = entity.location,
        currentQty = entity.currentQty,
        reorderLevel = entity.reorderLevel,
        suggestedQty = entity.suggestedQty,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class InventoryEngineReorderSuggestionRequest(
  val itemCode: String? = null,
  val location: String? = null,
  val currentQty: BigDecimal? = null,
  val reorderLevel: BigDecimal? = null,
  val suggestedQty: BigDecimal? = null,
)

data class InventoryEngineExpiryQuarantineDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val stockItemId: UUID?,
  val itemCode: String,
  val expiryDate: LocalDate,
  val quantity: BigDecimal,
  val status: String,
  val actionedBy: UUID?,
  val actionedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: InventoryEngineExpiryQuarantine) =
      InventoryEngineExpiryQuarantineDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        stockItemId = entity.stockItemId,
        itemCode = entity.itemCode,
        expiryDate = entity.expiryDate,
        quantity = entity.quantity,
        status = entity.status,
        actionedBy = entity.actionedBy,
        actionedAt = entity.actionedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class InventoryEngineExpiryQuarantineRequest(
  val stockItemId: UUID? = null,
  val itemCode: String? = null,
  val expiryDate: LocalDate? = null,
  val quantity: BigDecimal? = null,
)

data class InventoryEngineStockBillingReconDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val businessDate: LocalDate,
  val stockIssuedValueInr: BigDecimal,
  val billedValueInr: BigDecimal,
  val varianceInr: BigDecimal,
  val status: String,
  val reconciledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: InventoryEngineStockBillingRecon) =
      InventoryEngineStockBillingReconDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        businessDate = entity.businessDate,
        stockIssuedValueInr = entity.stockIssuedValueInr,
        billedValueInr = entity.billedValueInr,
        varianceInr = entity.varianceInr,
        status = entity.status,
        reconciledAt = entity.reconciledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class InventoryEngineStockBillingReconRequest(
  val businessDate: LocalDate? = null,
  val stockIssuedValueInr: BigDecimal? = null,
  val billedValueInr: BigDecimal? = null,
  val varianceInr: BigDecimal? = null,
)
