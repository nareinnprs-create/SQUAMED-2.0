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

data class VendorInvoiceLineDto(
  val itemCode: String,
  val itemName: String? = null,
  val hsnCode: String? = null,
  val quantity: Int,
  val unitPrice: BigDecimal,
  val gstRate: BigDecimal = BigDecimal.ZERO,
  val cgstAmount: BigDecimal? = null,
  val sgstAmount: BigDecimal? = null,
  val igstAmount: BigDecimal? = null,
  val cessAmount: BigDecimal? = null,
)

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
  val supplierGstin: String? = null,
  val placeOfSupply: String? = null,
  val invoiceType: String? = null,
  val cgstAmount: BigDecimal? = null,
  val sgstAmount: BigDecimal? = null,
  val igstAmount: BigDecimal? = null,
  val cessAmount: BigDecimal? = null,
  val tdsAmount: BigDecimal? = null,
  val reverseCharge: Boolean? = null,
  val itcEligible: Boolean? = null,
  val irn: String? = null,
  val ewayBillNo: String? = null,
  val creditDays: Int? = null,
  val lines: List<VendorInvoiceLineDto> = emptyList(),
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
  val supplierGstin: String? = null,
  val placeOfSupply: String? = null,
  val invoiceType: String = "GST",
  val cgstAmount: BigDecimal = BigDecimal.ZERO,
  val sgstAmount: BigDecimal = BigDecimal.ZERO,
  val igstAmount: BigDecimal = BigDecimal.ZERO,
  val cessAmount: BigDecimal = BigDecimal.ZERO,
  val tdsAmount: BigDecimal = BigDecimal.ZERO,
  val reverseCharge: Boolean = false,
  val itcEligible: Boolean = true,
  val itcClaimed: Boolean = false,
  val itcClaimPeriod: String? = null,
  val irn: String? = null,
  val ewayBillNo: String? = null,
  val dueDate: LocalDate? = null,
  val creditDays: Int? = null,
  val gstMatchStatus: String = "PENDING",
  val gstMismatchReason: String? = null,
  val lines: List<VendorInvoiceLineView> = emptyList(),
) {
  companion object {
    fun from(
      e: VendorInvoice,
      lines: List<com.squamed.core.ops.domain.VendorInvoiceLine> = emptyList(),
    ) = VendorInvoiceView(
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
      e.supplierGstin,
      e.placeOfSupply,
      e.invoiceType,
      e.cgstAmount,
      e.sgstAmount,
      e.igstAmount,
      e.cessAmount,
      e.tdsAmount,
      e.reverseCharge,
      e.itcEligible,
      e.itcClaimed,
      e.itcClaimPeriod,
      e.irn,
      e.ewayBillNo,
      e.dueDate,
      e.creditDays,
      e.gstMatchStatus,
      e.gstMismatchReason,
      lines.map(VendorInvoiceLineView::from),
    )
  }
}

data class VendorInvoiceLineView(
  val id: UUID?,
  val itemCode: String,
  val itemName: String?,
  val hsnCode: String?,
  val quantity: Int,
  val unitPrice: BigDecimal,
  val taxableValue: BigDecimal,
  val gstRate: BigDecimal,
  val cgstAmount: BigDecimal,
  val sgstAmount: BigDecimal,
  val igstAmount: BigDecimal,
  val cessAmount: BigDecimal,
  val lineTotal: BigDecimal,
  val matchedQuantity: Int,
  val rateContractId: UUID?,
  val rateContractRate: BigDecimal?,
  val rateVariance: BigDecimal,
) {
  companion object {
    fun from(e: com.squamed.core.ops.domain.VendorInvoiceLine) =
      VendorInvoiceLineView(
        e.id,
        e.itemCode,
        e.itemName,
        e.hsnCode,
        e.quantity,
        e.unitPrice,
        e.taxableValue,
        e.gstRate,
        e.cgstAmount,
        e.sgstAmount,
        e.igstAmount,
        e.cessAmount,
        e.lineTotal,
        e.matchedQuantity,
        e.rateContractId,
        e.rateContractRate,
        e.rateVariance,
      )
  }
}

data class ItcClaimDto(
  val claimPeriod: String,
  val notes: String? = null,
)

data class ItcReverseDto(
  val reason: String,
)

data class ItcEntryView(
  val id: UUID?,
  val hospitalId: UUID,
  val vendorInvoiceId: UUID,
  val vendorId: UUID?,
  val supplierGstin: String?,
  val invoiceNumber: String,
  val invoiceDate: LocalDate,
  val taxableValue: BigDecimal,
  val cgstAmount: BigDecimal,
  val sgstAmount: BigDecimal,
  val igstAmount: BigDecimal,
  val cessAmount: BigDecimal,
  val totalItc: BigDecimal,
  val eligible: Boolean,
  val claimed: Boolean,
  val claimPeriod: String?,
  val status: String,
  val reversalReason: String?,
  val claimedBy: UUID?,
  val claimedAt: Instant?,
  val reversedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: com.squamed.core.ops.domain.GstItcEntry) =
      ItcEntryView(
        e.id,
        e.hospitalId,
        e.vendorInvoiceId,
        e.vendorId,
        e.supplierGstin,
        e.invoiceNumber,
        e.invoiceDate,
        e.taxableValue,
        e.cgstAmount,
        e.sgstAmount,
        e.igstAmount,
        e.cessAmount,
        e.totalItc,
        e.eligible,
        e.claimed,
        e.claimPeriod,
        e.status,
        e.reversalReason,
        e.claimedBy,
        e.claimedAt,
        e.reversedAt,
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

data class TenderItemDto(
  val itemCode: String,
  val itemName: String,
  val quantity: Int = 1,
  val unit: String? = null,
  val estimatedRate: BigDecimal = BigDecimal.ZERO,
)

data class TenderItemView(
  val id: UUID?,
  val itemCode: String,
  val itemName: String,
  val quantity: Int,
  val unit: String,
  val estimatedRate: BigDecimal,
) {
  companion object {
    fun from(e: com.squamed.core.ops.domain.TenderItem) = TenderItemView(e.id, e.itemCode, e.itemName, e.quantity, e.unit, e.estimatedRate)
  }
}

data class TenderCreateDto(
  val tenderNumber: String? = null,
  val title: String,
  val description: String? = null,
  val category: String? = null,
  val estimatedValue: BigDecimal? = null,
  val submissionDeadline: LocalDate? = null,
  val items: List<TenderItemDto> = emptyList(),
)

data class TenderAwardDto(
  val vendorId: UUID? = null,
  val bidId: UUID? = null,
  val awardedAmount: BigDecimal? = null,
  val awardNotes: String? = null,
  val createRateContracts: Boolean? = null,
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
  val awardedBidId: UUID? = null,
  val awardedAt: Instant? = null,
  val items: List<TenderItemView> = emptyList(),
) {
  companion object {
    fun from(
      e: Tender,
      items: List<com.squamed.core.ops.domain.TenderItem> = emptyList(),
    ) = TenderView(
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
      e.awardedBidId,
      e.awardedAt,
      items.map(TenderItemView::from),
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

data class AutoScorecardDto(
  val periodStart: LocalDate,
  val periodEnd: LocalDate,
)

data class VendorPortalAccessDto(
  val vendorId: UUID,
  val contactEmail: String? = null,
  val expiresAt: Instant? = null,
  val notes: String? = null,
)

data class VendorPortalAccessView(
  val id: UUID?,
  val hospitalId: UUID,
  val vendorId: UUID,
  val vendorName: String? = null,
  val portalToken: String,
  val contactEmail: String?,
  val active: Boolean,
  val expiresAt: Instant?,
  val lastLoginAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(
      e: com.squamed.core.ops.domain.VendorPortalAccess,
      vendorName: String? = null,
    ) = VendorPortalAccessView(
      e.id,
      e.hospitalId,
      e.vendorId,
      vendorName,
      e.portalToken,
      e.contactEmail,
      e.active,
      e.expiresAt,
      e.lastLoginAt,
      e.notes,
    )
  }
}

data class VendorPortalSummaryView(
  val hospitalId: UUID,
  val vendorId: UUID,
  val vendorName: String,
  val openOrders: List<OrderView>,
  val receipts: List<ReceiptView>,
  val invoices: List<VendorInvoiceView>,
  val submissions: List<VendorPortalSubmissionView>,
)

data class VendorPortalSubmissionView(
  val id: UUID?,
  val hospitalId: UUID,
  val vendorId: UUID,
  val accessId: UUID?,
  val submissionType: String,
  val referenceId: UUID?,
  val referenceNumber: String?,
  val payload: String?,
  val status: String,
  val submittedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: com.squamed.core.ops.domain.VendorPortalSubmission) =
      VendorPortalSubmissionView(
        e.id,
        e.hospitalId,
        e.vendorId,
        e.accessId,
        e.submissionType,
        e.referenceId,
        e.referenceNumber,
        e.payload,
        e.status,
        e.submittedAt,
        e.notes,
      )
  }
}

data class VendorPortalInvoiceSubmitDto(
  val poId: UUID? = null,
  val grnId: UUID? = null,
  val invoiceNumber: String,
  val invoiceDate: LocalDate,
  val subtotal: BigDecimal = BigDecimal.ZERO,
  val taxAmount: BigDecimal = BigDecimal.ZERO,
  val totalAmount: BigDecimal,
  val supplierGstin: String? = null,
  val placeOfSupply: String? = null,
  val cgstAmount: BigDecimal? = null,
  val sgstAmount: BigDecimal? = null,
  val igstAmount: BigDecimal? = null,
  val cessAmount: BigDecimal? = null,
  val notes: String? = null,
  val lines: List<VendorInvoiceLineDto> = emptyList(),
)

data class VendorPortalBidSubmitDto(
  val tenderId: UUID,
  val bidAmount: BigDecimal,
  val technicalScore: BigDecimal? = null,
  val commercialScore: BigDecimal? = null,
  val notes: String? = null,
)

data class BinStockView(
  val id: UUID?,
  val hospitalId: UUID,
  val location: String,
  val itemCode: String,
  val itemName: String,
  val batchNumber: String?,
  val expiryDate: LocalDate?,
  val quantityOnHand: Int,
  val unitPrice: BigDecimal,
) {
  companion object {
    fun from(e: com.squamed.core.ops.domain.BinStock) =
      BinStockView(e.id, e.hospitalId, e.location, e.itemCode, e.itemName, e.batchNumber, e.expiryDate, e.quantityOnHand, e.unitPrice)
  }
}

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
