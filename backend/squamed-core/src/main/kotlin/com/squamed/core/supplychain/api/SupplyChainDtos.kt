package com.squamed.core.supplychain.api

import com.squamed.core.supplychain.domain.ConsumableStock
import com.squamed.core.supplychain.domain.ImplantTrace
import com.squamed.core.supplychain.domain.OtIssue
import com.squamed.core.supplychain.domain.OtIssueLine
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class ConsumableStockCreateDto(
  val itemCode: String,
  val itemName: String,
  val category: String? = null,
  val batchNumber: String? = null,
  val serialNumber: String? = null,
  val lotNumber: String? = null,
  val catalogNumber: String? = null,
  val manufacturer: String? = null,
  val expiryDate: LocalDate? = null,
  val quantityOnHand: Int = 0,
  val unitPrice: BigDecimal = BigDecimal.ZERO,
  val gstRate: BigDecimal? = null,
  val hsnCode: String? = null,
  val barcode: String? = null,
  val location: String? = null,
  val vendorId: UUID? = null,
  val isImplant: Boolean? = null,
  val notes: String? = null,
)

data class ConsumableStockView(
  val id: UUID?,
  val hospitalId: UUID,
  val itemCode: String,
  val itemName: String,
  val category: String,
  val batchNumber: String?,
  val serialNumber: String?,
  val lotNumber: String?,
  val catalogNumber: String?,
  val manufacturer: String?,
  val expiryDate: LocalDate?,
  val quantityOnHand: Int,
  val unitPrice: BigDecimal,
  val gstRate: BigDecimal,
  val hsnCode: String?,
  val barcode: String?,
  val location: String?,
  val vendorId: UUID?,
  val isImplant: Boolean,
  val active: Boolean,
  val notes: String?,
) {
  companion object {
    fun from(e: ConsumableStock) =
      ConsumableStockView(
        e.id,
        e.hospitalId,
        e.itemCode,
        e.itemName,
        e.category,
        e.batchNumber,
        e.serialNumber,
        e.lotNumber,
        e.catalogNumber,
        e.manufacturer,
        e.expiryDate,
        e.quantityOnHand,
        e.unitPrice,
        e.gstRate,
        e.hsnCode,
        e.barcode,
        e.location,
        e.vendorId,
        e.isImplant,
        e.active,
        e.notes,
      )
  }
}

data class ConsumableStockAdjustDto(
  val quantityDelta: Int,
  val reason: String,
)

data class OtIssueLineRequestDto(
  val consumableId: UUID,
  val quantity: Int = 1,
)

data class OtIssueCreateDto(
  val surgeryScheduleId: UUID,
  val theatre: String? = null,
  val notes: String? = null,
  val lines: List<OtIssueLineRequestDto>,
)

data class OtIssueLineView(
  val id: UUID?,
  val consumableId: UUID,
  val itemCode: String,
  val itemName: String,
  val category: String,
  val batchNumber: String?,
  val serialNumber: String?,
  val lotNumber: String?,
  val catalogNumber: String?,
  val manufacturer: String?,
  val expiryDate: LocalDate?,
  val quantity: Int,
  val unitPrice: BigDecimal,
  val gstRate: BigDecimal,
  val hsnCode: String?,
  val isImplant: Boolean,
  val billed: Boolean,
  val chargeId: UUID?,
  val invoiceId: UUID?,
  val billedAt: Instant?,
) {
  companion object {
    fun from(e: OtIssueLine) =
      OtIssueLineView(
        e.id,
        e.consumableId,
        e.itemCode,
        e.itemName,
        e.category,
        e.batchNumber,
        e.serialNumber,
        e.lotNumber,
        e.catalogNumber,
        e.manufacturer,
        e.expiryDate,
        e.quantity,
        e.unitPrice,
        e.gstRate,
        e.hsnCode,
        e.isImplant,
        e.billed,
        e.chargeId,
        e.invoiceId,
        e.billedAt,
      )
  }
}

data class ImplantTraceView(
  val id: UUID?,
  val hospitalId: UUID,
  val consumableId: UUID?,
  val issueLineId: UUID?,
  val surgeryScheduleId: UUID,
  val patientId: UUID?,
  val implantName: String,
  val itemCode: String?,
  val serialNumber: String?,
  val lotNumber: String?,
  val catalogNumber: String?,
  val manufacturer: String?,
  val expiryDate: LocalDate?,
  val quantity: Int,
  val implantedBy: UUID?,
  val implantedAt: Instant?,
  val chargeId: UUID?,
  val invoiceId: UUID?,
  val billingStatus: String,
  val notes: String?,
) {
  companion object {
    fun from(e: ImplantTrace) =
      ImplantTraceView(
        e.id,
        e.hospitalId,
        e.consumableId,
        e.issueLineId,
        e.surgeryScheduleId,
        e.patientId,
        e.implantName,
        e.itemCode,
        e.serialNumber,
        e.lotNumber,
        e.catalogNumber,
        e.manufacturer,
        e.expiryDate,
        e.quantity,
        e.implantedBy,
        e.implantedAt,
        e.chargeId,
        e.invoiceId,
        e.billingStatus,
        e.notes,
      )
  }
}

data class ImplantTraceUpdateDto(
  val implantedBy: UUID? = null,
  val notes: String? = null,
)

data class OtIssueView(
  val id: UUID?,
  val hospitalId: UUID,
  val issueNumber: String,
  val surgeryScheduleId: UUID,
  val patientId: UUID?,
  val admissionId: UUID?,
  val theatre: String?,
  val issuedBy: UUID?,
  val issuedAt: Instant?,
  val status: String,
  val notes: String?,
  val lines: List<OtIssueLineView>,
  val implants: List<ImplantTraceView>,
) {
  companion object {
    fun from(
      e: OtIssue,
      lines: List<OtIssueLine>,
      implants: List<ImplantTrace>,
    ) = OtIssueView(
      e.id,
      e.hospitalId,
      e.issueNumber,
      e.surgeryScheduleId,
      e.patientId,
      e.admissionId,
      e.theatre,
      e.issuedBy,
      e.issuedAt,
      e.status,
      e.notes,
      lines.map(OtIssueLineView::from),
      implants.map(ImplantTraceView::from),
    )
  }
}
