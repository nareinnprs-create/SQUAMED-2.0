package com.squamed.core.vendordepth.api

import com.squamed.core.vendordepth.domain.VendorDepthColdChainExcursion
import com.squamed.core.vendordepth.domain.VendorDepthExpiryAlert
import com.squamed.core.vendordepth.domain.VendorDepthGemTender
import com.squamed.core.vendordepth.domain.VendorDepthGoodsReceiptNote
import com.squamed.core.vendordepth.domain.VendorDepthItcClaim
import com.squamed.core.vendordepth.domain.VendorDepthPurchaseOrder
import com.squamed.core.vendordepth.domain.VendorDepthPurchaseReturnNote
import com.squamed.core.vendordepth.domain.VendorDepthStockForecast
import com.squamed.core.vendordepth.domain.VendorDepthVendorPortalAccount
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class VendorDepthVendorDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val vendorName: String,
  val gstin: String?,
  val drugLicenceNo: String?,
  val email: String?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: VendorDepthVendorPortalAccount) =
      VendorDepthVendorDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        vendorName = entity.vendorName,
        gstin = entity.gstin,
        drugLicenceNo = entity.drugLicenceNo,
        email = entity.email,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class VendorDepthVendorRequest(
  val vendorName: String? = null,
  val gstin: String? = null,
  val drugLicenceNo: String? = null,
  val email: String? = null,
)

data class VendorDepthVendorStatusRequest(
  val status: String? = null,
  val approvedBy: UUID? = null,
)

data class VendorDepthTenderDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val gemRef: String,
  val title: String,
  val category: String?,
  val estimatedValueInr: BigDecimal,
  val closingDate: LocalDate?,
  val status: String,
  val awardedVendor: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: VendorDepthGemTender) =
      VendorDepthTenderDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        gemRef = entity.gemRef,
        title = entity.title,
        category = entity.category,
        estimatedValueInr = entity.estimatedValueInr,
        closingDate = entity.closingDate,
        status = entity.status,
        awardedVendor = entity.awardedVendor,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class VendorDepthTenderRequest(
  val gemRef: String? = null,
  val title: String? = null,
  val category: String? = null,
  val estimatedValueInr: BigDecimal? = null,
  val closingDate: LocalDate? = null,
)

data class VendorDepthTenderStatusRequest(
  val status: String? = null,
  val awardedVendor: String? = null,
)

data class VendorDepthPurchaseOrderDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val poNo: String,
  val vendorName: String,
  val itemName: String,
  val quantity: BigDecimal,
  val rateInr: BigDecimal,
  val totalInr: BigDecimal,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: VendorDepthPurchaseOrder) =
      VendorDepthPurchaseOrderDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        poNo = entity.poNo,
        vendorName = entity.vendorName,
        itemName = entity.itemName,
        quantity = entity.quantity,
        rateInr = entity.rateInr,
        totalInr = entity.totalInr,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class VendorDepthPurchaseOrderRequest(
  val poNo: String? = null,
  val vendorName: String? = null,
  val itemName: String? = null,
  val quantity: BigDecimal? = null,
  val rateInr: BigDecimal? = null,
  val totalInr: BigDecimal? = null,
)

data class VendorDepthPurchaseOrderStatusRequest(
  val status: String? = null,
  val approvedBy: UUID? = null,
)

data class VendorDepthGrnDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val grnNo: String,
  val poId: UUID?,
  val receivedDate: LocalDate,
  val acceptedQty: BigDecimal,
  val rejectedQty: BigDecimal,
  val status: String,
  val verifiedBy: UUID?,
  val verifiedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: VendorDepthGoodsReceiptNote) =
      VendorDepthGrnDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        grnNo = entity.grnNo,
        poId = entity.poId,
        receivedDate = entity.receivedDate,
        acceptedQty = entity.acceptedQty,
        rejectedQty = entity.rejectedQty,
        status = entity.status,
        verifiedBy = entity.verifiedBy,
        verifiedAt = entity.verifiedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class VendorDepthGrnRequest(
  val grnNo: String? = null,
  val poId: UUID? = null,
  val receivedDate: LocalDate? = null,
  val acceptedQty: BigDecimal? = null,
  val rejectedQty: BigDecimal? = null,
)

data class VendorDepthGrnStatusRequest(
  val status: String? = null,
  val verifiedBy: UUID? = null,
)

data class VendorDepthReturnDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val grnId: UUID?,
  val itemName: String,
  val quantity: BigDecimal,
  val creditNoteInr: BigDecimal?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: VendorDepthPurchaseReturnNote) =
      VendorDepthReturnDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        grnId = entity.grnId,
        itemName = entity.itemName,
        quantity = entity.quantity,
        creditNoteInr = entity.creditNoteInr,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class VendorDepthReturnRequest(
  val grnId: UUID? = null,
  val itemName: String? = null,
  val quantity: BigDecimal? = null,
  val creditNoteInr: BigDecimal? = null,
)

data class VendorDepthReturnStatusRequest(
  val status: String? = null,
  val creditNoteInr: BigDecimal? = null,
)

data class VendorDepthItcDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val period: String,
  val booksTaxInr: BigDecimal,
  val portalTaxInr: BigDecimal,
  val status: String,
  val reconciledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: VendorDepthItcClaim) =
      VendorDepthItcDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        period = entity.period,
        booksTaxInr = entity.booksTaxInr,
        portalTaxInr = entity.portalTaxInr,
        status = entity.status,
        reconciledAt = entity.reconciledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class VendorDepthItcRequest(
  val period: String? = null,
  val booksTaxInr: BigDecimal? = null,
  val portalTaxInr: BigDecimal? = null,
)

data class VendorDepthItcStatusRequest(
  val status: String? = null,
  val reconciledAt: Instant? = null,
)

data class VendorDepthExpiryDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val itemName: String,
  val batchNo: String?,
  val expiryDate: LocalDate,
  val quantity: BigDecimal,
  val status: String,
  val actionedBy: UUID?,
  val actionedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: VendorDepthExpiryAlert) =
      VendorDepthExpiryDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        itemName = entity.itemName,
        batchNo = entity.batchNo,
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

data class VendorDepthExpiryRequest(
  val itemName: String? = null,
  val batchNo: String? = null,
  val expiryDate: LocalDate? = null,
  val quantity: BigDecimal? = null,
)

data class VendorDepthExpiryStatusRequest(
  val status: String? = null,
  val actionedBy: UUID? = null,
)

data class VendorDepthForecastDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val itemName: String,
  val period: String,
  val forecastQty: BigDecimal,
  val actualQty: BigDecimal?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: VendorDepthStockForecast) =
      VendorDepthForecastDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        itemName = entity.itemName,
        period = entity.period,
        forecastQty = entity.forecastQty,
        actualQty = entity.actualQty,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class VendorDepthForecastRequest(
  val itemName: String? = null,
  val period: String? = null,
  val forecastQty: BigDecimal? = null,
  val actualQty: BigDecimal? = null,
)

data class VendorDepthForecastStatusRequest(
  val status: String? = null,
  val actualQty: BigDecimal? = null,
)

data class VendorDepthColdChainDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val location: String,
  val minTempC: BigDecimal,
  val maxTempC: BigDecimal,
  val actionTaken: String?,
  val status: String,
  val resolvedBy: UUID?,
  val resolvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: VendorDepthColdChainExcursion) =
      VendorDepthColdChainDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        location = entity.location,
        minTempC = entity.minTempC,
        maxTempC = entity.maxTempC,
        actionTaken = entity.actionTaken,
        status = entity.status,
        resolvedBy = entity.resolvedBy,
        resolvedAt = entity.resolvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class VendorDepthColdChainRequest(
  val location: String? = null,
  val minTempC: BigDecimal? = null,
  val maxTempC: BigDecimal? = null,
  val actionTaken: String? = null,
)

data class VendorDepthColdChainStatusRequest(
  val status: String? = null,
  val actionTaken: String? = null,
  val resolvedBy: UUID? = null,
)
