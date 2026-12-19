package com.squamed.core.ops.api

import com.squamed.core.ops.domain.RateContract
import com.squamed.core.ops.domain.StockTag
import com.squamed.core.ops.domain.StockTransfer
import com.squamed.core.ops.domain.StockTransferLine
import com.squamed.core.ops.domain.Tender
import com.squamed.core.ops.domain.TenderBid
import com.squamed.core.ops.domain.VendorInvoice
import com.squamed.core.ops.domain.VendorScorecard
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class VendorInvoiceCreateDto(
  val vendorId: UUID,
  val poId: UUID? = null,
  val grnId: UUID? = null,
  val invoiceNumber: String,
  val invoiceDate: LocalDate,
  val subtotal: BigDecimal = BigDecimal.ZERO,
  val taxAmount: BigDecimal = BigDecimal.ZERO,
  val totalAmount: BigDecimal,
  val notes: String? = null,
)

data class VendorInvoicePayDto(
  val amount: BigDecimal,
  val method: String? = null,
  val reference: String? = null,
)

data class VendorInvoiceView(
  val id: UUID?,
  val hospitalId: UUID,
  val vendorId: UUID,
  val poId: UUID?,
  val grnId: UUID?,
  val invoiceNumber: String,
  val invoiceDate: LocalDate,
  val subtotal: BigDecimal,
  val taxAmount: BigDecimal,
  val totalAmount: BigDecimal,
  val matchedAmount: BigDecimal?,
  val matchStatus: String,
  val mismatchReason: String?,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val paidAmount: BigDecimal,
  val notes: String?,
) {
  companion object {
    fun from(e: VendorInvoice) =
      VendorInvoiceView(
        e.id,
        e.hospitalId,
        e.vendorId,
        e.poId,
        e.grnId,
        e.invoiceNumber,
        e.invoiceDate,
        e.subtotal,
        e.taxAmount,
        e.totalAmount,
        e.matchedAmount,
        e.matchStatus,
        e.mismatchReason,
        e.approvedBy,
        e.approvedAt,
        e.paidAmount,
        e.notes,
      )
  }
}

data class VendorScorecardCreateDto(
  val vendorId: UUID,
  val periodStart: LocalDate,
  val periodEnd: LocalDate,
  val qualityScore: BigDecimal? = null,
  val deliveryScore: BigDecimal? = null,
  val priceScore: BigDecimal? = null,
  val serviceScore: BigDecimal? = null,
  val notes: String? = null,
)

data class VendorScorecardView(
  val id: UUID?,
  val hospitalId: UUID,
  val vendorId: UUID,
  val periodStart: LocalDate,
  val periodEnd: LocalDate,
  val qualityScore: BigDecimal,
  val deliveryScore: BigDecimal,
  val priceScore: BigDecimal,
  val serviceScore: BigDecimal,
  val overallScore: BigDecimal,
  val ordersCount: Int,
  val onTimeCount: Int,
  val defectCount: Int,
  val notes: String?,
  val scoredBy: UUID?,
) {
  companion object {
    fun from(e: VendorScorecard) =
      VendorScorecardView(
        e.id,
        e.hospitalId,
        e.vendorId,
        e.periodStart,
        e.periodEnd,
        e.qualityScore,
        e.deliveryScore,
        e.priceScore,
        e.serviceScore,
        e.overallScore,
        e.ordersCount,
        e.onTimeCount,
        e.defectCount,
        e.notes,
        e.scoredBy,
      )
  }
}

data class RateContractCreateDto(
  val vendorId: UUID,
  val contractRef: String? = null,
  val itemCode: String,
  val itemName: String,
  val rate: BigDecimal,
  val unit: String? = null,
  val minQuantity: Int = 0,
  val validFrom: LocalDate,
  val validTo: LocalDate,
  val notes: String? = null,
)

data class RateContractView(
  val id: UUID?,
  val hospitalId: UUID,
  val vendorId: UUID,
  val contractRef: String?,
  val itemCode: String,
  val itemName: String,
  val rate: BigDecimal,
  val unit: String,
  val minQuantity: Int,
  val validFrom: LocalDate,
  val validTo: LocalDate,
  val status: String,
  val notes: String?,
) {
  companion object {
    fun from(e: RateContract) =
      RateContractView(
        e.id,
        e.hospitalId,
        e.vendorId,
        e.contractRef,
        e.itemCode,
        e.itemName,
        e.rate,
        e.unit,
        e.minQuantity,
        e.validFrom,
        e.validTo,
        e.status,
        e.notes,
      )
  }
}

data class TenderCreateDto(
  val tenderNumber: String? = null,
  val title: String,
  val description: String? = null,
  val category: String? = null,
  val estimatedValue: BigDecimal? = null,
  val submissionDeadline: LocalDate? = null,
)

data class TenderAwardDto(
  val vendorId: UUID? = null,
  val bidId: UUID? = null,
  val awardedAmount: BigDecimal? = null,
  val awardNotes: String? = null,
)

data class TenderView(
  val id: UUID?,
  val hospitalId: UUID,
  val tenderNumber: String,
  val title: String,
  val description: String?,
  val category: String?,
  val estimatedValue: BigDecimal?,
  val publishDate: LocalDate?,
  val submissionDeadline: LocalDate?,
  val status: String,
  val awardedVendorId: UUID?,
  val awardedAmount: BigDecimal?,
  val awardNotes: String?,
) {
  companion object {
    fun from(e: Tender) =
      TenderView(
        e.id,
        e.hospitalId,
        e.tenderNumber,
        e.title,
        e.description,
        e.category,
        e.estimatedValue,
        e.publishDate,
        e.submissionDeadline,
        e.status,
        e.awardedVendorId,
        e.awardedAmount,
        e.awardNotes,
      )
  }
}

data class TenderBidCreateDto(
  val vendorId: UUID,
  val bidAmount: BigDecimal,
  val technicalScore: BigDecimal? = null,
  val commercialScore: BigDecimal? = null,
  val notes: String? = null,
)

data class TenderBidEvaluateDto(
  val technicalScore: BigDecimal,
  val commercialScore: BigDecimal,
  val status: String? = null,
  val notes: String? = null,
)

data class TenderBidView(
  val id: UUID?,
  val hospitalId: UUID,
  val tenderId: UUID,
  val vendorId: UUID,
  val bidAmount: BigDecimal,
  val technicalScore: BigDecimal?,
  val commercialScore: BigDecimal?,
  val status: String,
  val notes: String?,
  val submittedAt: Instant?,
) {
  companion object {
    fun from(e: TenderBid) =
      TenderBidView(e.id, e.hospitalId, e.tenderId, e.vendorId, e.bidAmount, e.technicalScore, e.commercialScore, e.status, e.notes, e.submittedAt)
  }
}

data class StockTransferLineDto(
  val itemCode: String,
  val itemName: String,
  val quantity: Int,
  val batchNumber: String? = null,
  val expiryDate: LocalDate? = null,
  val notes: String? = null,
)

data class StockTransferCreateDto(
  val fromLocation: String,
  val toLocation: String,
  val notes: String? = null,
  val lines: List<StockTransferLineDto>,
)

data class StockTransferView(
  val id: UUID?,
  val hospitalId: UUID,
  val transferNumber: String,
  val fromLocation: String,
  val toLocation: String,
  val requestedBy: UUID?,
  val status: String,
  val notes: String?,
  val shippedAt: Instant?,
  val receivedAt: Instant?,
  val lines: List<StockTransferLineDto>,
) {
  companion object {
    fun from(
      e: StockTransfer,
      lines: List<StockTransferLine>,
    ) = StockTransferView(
      e.id,
      e.hospitalId,
      e.transferNumber,
      e.fromLocation,
      e.toLocation,
      e.requestedBy,
      e.status,
      e.notes,
      e.shippedAt,
      e.receivedAt,
      lines.map { StockTransferLineDto(it.itemCode, it.itemName, it.quantity, it.batchNumber, it.expiryDate, it.notes) },
    )
  }
}

data class StockTagCreateDto(
  val itemCode: String,
  val itemName: String,
  val tagType: String? = null,
  val tagValue: String? = null,
  val batchNumber: String? = null,
  val expiryDate: LocalDate? = null,
  val location: String? = null,
  val assignedTo: UUID? = null,
  val notes: String? = null,
)

data class StockTagStatusDto(
  val status: String,
  val assignedTo: UUID? = null,
  val notes: String? = null,
)

data class StockTagView(
  val id: UUID?,
  val hospitalId: UUID,
  val itemCode: String,
  val itemName: String,
  val tagType: String,
  val tagValue: String,
  val batchNumber: String?,
  val expiryDate: LocalDate?,
  val location: String?,
  val status: String,
  val assignedTo: UUID?,
  val lastScannedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: StockTag) =
      StockTagView(
        e.id,
        e.hospitalId,
        e.itemCode,
        e.itemName,
        e.tagType,
        e.tagValue,
        e.batchNumber,
        e.expiryDate,
        e.location,
        e.status,
        e.assignedTo,
        e.lastScannedAt,
        e.notes,
      )
  }
}
