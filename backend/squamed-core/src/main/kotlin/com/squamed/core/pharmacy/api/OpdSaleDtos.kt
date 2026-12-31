package com.squamed.core.pharmacy.api

import com.squamed.core.pharmacy.domain.OpdCounterShift
import com.squamed.core.pharmacy.domain.OpdSale
import com.squamed.core.pharmacy.domain.OpdSaleLine
import com.squamed.core.pharmacy.domain.OpdSaleReturn
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class OpdSaleLineRequestDto(
  val stockId: UUID? = null,
  val barcode: String? = null,
  val drugId: UUID? = null,
  val drugName: String? = null,
  val quantity: Int,
  val unitPrice: BigDecimal? = null,
  val gstRate: BigDecimal? = null,
)

data class OpdSaleCreateDto(
  val counterName: String? = null,
  val shiftId: UUID? = null,
  val patientId: UUID? = null,
  val patientName: String? = null,
  val phone: String? = null,
  val prescriptionNumber: String? = null,
  val prescriptionId: UUID? = null,
  val prescriberName: String? = null,
  val prescriberRegNo: String? = null,
  val secondAuthorizerId: UUID? = null,
  val saleType: String? = null,
  val paymentMethod: String? = null,
  val paidAmount: BigDecimal? = null,
  val discount: BigDecimal? = null,
  val notes: String? = null,
  val lines: List<OpdSaleLineRequestDto>,
)

data class OpdSaleLineView(
  val id: UUID?,
  val drugId: UUID?,
  val stockId: UUID?,
  val drugName: String,
  val batchNumber: String?,
  val expiryDate: LocalDate?,
  val barcode: String?,
  val schedule: String,
  val quantity: Int,
  val unitPrice: BigDecimal,
  val gstRate: BigDecimal,
  val taxAmount: BigDecimal,
  val lineTotal: BigDecimal,
  val returnedQuantity: Int,
) {
  companion object {
    fun from(e: OpdSaleLine) =
      OpdSaleLineView(
        e.id,
        e.drugId,
        e.stockId,
        e.drugName,
        e.batchNumber,
        e.expiryDate,
        e.barcode,
        e.schedule,
        e.quantity,
        e.unitPrice,
        e.gstRate,
        e.taxAmount,
        e.lineTotal,
        e.returnedQuantity,
      )
  }
}

data class OpdSaleView(
  val id: UUID?,
  val hospitalId: UUID,
  val receiptNumber: String,
  val counterName: String,
  val shiftId: UUID?,
  val patientId: UUID?,
  val patientName: String?,
  val phone: String?,
  val prescriptionNumber: String?,
  val prescriberName: String?,
  val prescriberRegNo: String?,
  val saleType: String,
  val subtotal: BigDecimal,
  val discount: BigDecimal,
  val taxAmount: BigDecimal,
  val totalAmount: BigDecimal,
  val paymentMethod: String,
  val paidAmount: BigDecimal,
  val changeAmount: BigDecimal,
  val status: String,
  val chargeId: UUID?,
  val invoiceId: UUID?,
  val billed: Boolean,
  val notes: String?,
  val createdAt: Instant?,
  val lines: List<OpdSaleLineView>,
) {
  companion object {
    fun from(
      e: OpdSale,
      lines: List<OpdSaleLine>,
    ) = OpdSaleView(
      e.id,
      e.hospitalId,
      e.receiptNumber,
      e.counterName,
      e.shiftId,
      e.patientId,
      e.patientName,
      e.phone,
      e.prescriptionNumber,
      e.prescriberName,
      e.prescriberRegNo,
      e.saleType,
      e.subtotal,
      e.discount,
      e.taxAmount,
      e.totalAmount,
      e.paymentMethod,
      e.paidAmount,
      e.changeAmount,
      e.status,
      e.chargeId,
      e.invoiceId,
      e.billed,
      e.notes,
      e.createdAt,
      lines.map(OpdSaleLineView::from),
    )
  }
}

data class OpdSaleReturnCreateDto(
  val saleId: UUID,
  val lineId: UUID? = null,
  val quantity: Int? = null,
  val reason: String,
  val refundMethod: String? = null,
  val restock: Boolean? = null,
  val notes: String? = null,
)

data class OpdSaleReturnView(
  val id: UUID?,
  val hospitalId: UUID,
  val saleId: UUID,
  val returnNumber: String,
  val reason: String,
  val refundAmount: BigDecimal,
  val refundMethod: String,
  val restocked: Boolean,
  val shiftId: UUID?,
  val processedBy: UUID?,
  val processedAt: Instant?,
  val notes: String?,
  val saleReceiptNumber: String? = null,
) {
  companion object {
    fun from(
      e: OpdSaleReturn,
      saleReceiptNumber: String? = null,
    ) = OpdSaleReturnView(
      e.id,
      e.hospitalId,
      e.saleId,
      e.returnNumber,
      e.reason,
      e.refundAmount,
      e.refundMethod,
      e.restocked,
      e.shiftId,
      e.processedBy,
      e.processedAt,
      e.notes,
      saleReceiptNumber,
    )
  }
}

data class OpdShiftOpenDto(
  val counterName: String? = null,
  val openingFloat: BigDecimal? = null,
)

data class OpdShiftCloseDto(
  val countedCash: BigDecimal? = null,
  val notes: String? = null,
)

data class OpdShiftView(
  val id: UUID?,
  val hospitalId: UUID,
  val counterName: String,
  val cashierId: UUID?,
  val openedAt: Instant?,
  val closedAt: Instant?,
  val openingFloat: BigDecimal,
  val cashCollected: BigDecimal,
  val cardCollected: BigDecimal,
  val upiCollected: BigDecimal,
  val otherCollected: BigDecimal,
  val refunds: BigDecimal,
  val totalCollected: BigDecimal,
  val countedCash: BigDecimal?,
  val variance: BigDecimal?,
  val status: String,
  val billingHandoffRef: String?,
  val notes: String?,
) {
  companion object {
    fun from(e: OpdCounterShift) =
      OpdShiftView(
        e.id,
        e.hospitalId,
        e.counterName,
        e.cashierId,
        e.openedAt,
        e.closedAt,
        e.openingFloat,
        e.cashCollected,
        e.cardCollected,
        e.upiCollected,
        e.otherCollected,
        e.refunds,
        e.totalCollected,
        e.countedCash,
        e.variance,
        e.status,
        e.billingHandoffRef,
        e.notes,
      )
  }
}
