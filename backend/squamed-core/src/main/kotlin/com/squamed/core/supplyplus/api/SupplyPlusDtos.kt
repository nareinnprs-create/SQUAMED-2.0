package com.squamed.core.supplyplus.api

import com.squamed.core.supplyplus.domain.SupplyPlusColdChainLog
import com.squamed.core.supplyplus.domain.SupplyPlusGrnRecord
import com.squamed.core.supplyplus.domain.SupplyPlusImplantConsignment
import com.squamed.core.supplyplus.domain.SupplyPlusItcReconciliation
import com.squamed.core.supplyplus.domain.SupplyPlusPurchaseReturn
import com.squamed.core.supplyplus.domain.SupplyPlusRateContract
import com.squamed.core.supplyplus.domain.SupplyPlusTenderRecord
import com.squamed.core.supplyplus.domain.SupplyPlusVendorQualification
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class VendorQualificationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val vendorName: String,
  val gstin: String?,
  val drugLicenceNo: String?,
  val licenceValidUntil: LocalDate?,
  val status: String,
  val verifiedBy: UUID?,
  val verifiedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SupplyPlusVendorQualification) =
      VendorQualificationDto(
        id = e.id,
        hospitalId = e.hospitalId,
        vendorName = e.vendorName,
        gstin = e.gstin,
        drugLicenceNo = e.drugLicenceNo,
        licenceValidUntil = e.licenceValidUntil,
        status = e.status,
        verifiedBy = e.verifiedBy,
        verifiedAt = e.verifiedAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class VendorQualificationRequest(
  val vendorName: String? = null,
  val gstin: String? = null,
  val drugLicenceNo: String? = null,
  val licenceValidUntil: LocalDate? = null,
)

data class VendorStatusRequest(
  val status: String? = null,
  val gstin: String? = null,
  val drugLicenceNo: String? = null,
  val licenceValidUntil: LocalDate? = null,
)

data class TenderRecordDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val tenderNo: String,
  val title: String,
  val category: String?,
  val estimatedValueInr: BigDecimal,
  val status: String,
  val closingDate: LocalDate?,
  val awardedVendor: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SupplyPlusTenderRecord) =
      TenderRecordDto(
        id = e.id,
        hospitalId = e.hospitalId,
        tenderNo = e.tenderNo,
        title = e.title,
        category = e.category,
        estimatedValueInr = e.estimatedValueInr,
        status = e.status,
        closingDate = e.closingDate,
        awardedVendor = e.awardedVendor,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class TenderRecordRequest(
  val tenderNo: String? = null,
  val title: String? = null,
  val category: String? = null,
  val estimatedValueInr: BigDecimal? = null,
  val closingDate: LocalDate? = null,
  val awardedVendor: String? = null,
)

data class TenderStatusRequest(
  val status: String? = null,
  val awardedVendor: String? = null,
)

data class RateContractDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val vendorName: String,
  val itemName: String,
  val rateInr: BigDecimal,
  val validFrom: LocalDate,
  val validUntil: LocalDate,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SupplyPlusRateContract) =
      RateContractDto(
        id = e.id,
        hospitalId = e.hospitalId,
        vendorName = e.vendorName,
        itemName = e.itemName,
        rateInr = e.rateInr,
        validFrom = e.validFrom,
        validUntil = e.validUntil,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class RateContractRequest(
  val vendorName: String? = null,
  val itemName: String? = null,
  val rateInr: BigDecimal? = null,
  val validFrom: LocalDate? = null,
  val validUntil: LocalDate? = null,
)

data class RateContractStatusRequest(
  val status: String? = null,
)

data class GrnRecordDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val grnNo: String,
  val poNo: String?,
  val vendorName: String,
  val receivedDate: LocalDate,
  val totalValueInr: BigDecimal,
  val gstInr: BigDecimal,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SupplyPlusGrnRecord) =
      GrnRecordDto(
        id = e.id,
        hospitalId = e.hospitalId,
        grnNo = e.grnNo,
        poNo = e.poNo,
        vendorName = e.vendorName,
        receivedDate = e.receivedDate,
        totalValueInr = e.totalValueInr,
        gstInr = e.gstInr,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class GrnRecordRequest(
  val grnNo: String? = null,
  val poNo: String? = null,
  val vendorName: String? = null,
  val receivedDate: LocalDate? = null,
  val totalValueInr: BigDecimal? = null,
  val gstInr: BigDecimal? = null,
)

data class GrnStatusRequest(
  val status: String? = null,
)

data class PurchaseReturnDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val grnId: UUID?,
  val itemName: String,
  val quantity: BigDecimal,
  val reason: String?,
  val creditNoteInr: BigDecimal?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SupplyPlusPurchaseReturn) =
      PurchaseReturnDto(
        id = e.id,
        hospitalId = e.hospitalId,
        grnId = e.grnId,
        itemName = e.itemName,
        quantity = e.quantity,
        reason = e.reason,
        creditNoteInr = e.creditNoteInr,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class PurchaseReturnRequest(
  val grnId: UUID? = null,
  val itemName: String? = null,
  val quantity: BigDecimal? = null,
  val reason: String? = null,
  val creditNoteInr: BigDecimal? = null,
)

data class PurchaseReturnStatusRequest(
  val status: String? = null,
  val creditNoteInr: BigDecimal? = null,
)

data class ColdChainLogDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val location: String,
  val minTempC: BigDecimal,
  val maxTempC: BigDecimal,
  val recordedAt: Instant,
  val excursion: Boolean,
  val actionTaken: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SupplyPlusColdChainLog) =
      ColdChainLogDto(
        id = e.id,
        hospitalId = e.hospitalId,
        location = e.location,
        minTempC = e.minTempC,
        maxTempC = e.maxTempC,
        recordedAt = e.recordedAt,
        excursion = e.excursion,
        actionTaken = e.actionTaken,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class ColdChainLogRequest(
  val location: String? = null,
  val minTempC: BigDecimal? = null,
  val maxTempC: BigDecimal? = null,
  val recordedAt: Instant? = null,
  val excursion: Boolean? = null,
  val actionTaken: String? = null,
)

data class ColdChainStatusRequest(
  val status: String? = null,
  val actionTaken: String? = null,
)

data class ImplantConsignmentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val vendorName: String,
  val itemName: String,
  val batchNo: String?,
  val quantity: Int,
  val consumedQty: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SupplyPlusImplantConsignment) =
      ImplantConsignmentDto(
        id = e.id,
        hospitalId = e.hospitalId,
        vendorName = e.vendorName,
        itemName = e.itemName,
        batchNo = e.batchNo,
        quantity = e.quantity,
        consumedQty = e.consumedQty,
        status = e.status,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class ImplantConsignmentRequest(
  val vendorName: String? = null,
  val itemName: String? = null,
  val batchNo: String? = null,
  val quantity: Int? = null,
)

data class ConsignmentStatusRequest(
  val status: String? = null,
  val consumedQty: Int? = null,
)

data class ItcReconciliationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val period: String,
  val booksTaxInr: BigDecimal,
  val portalTaxInr: BigDecimal,
  val status: String,
  val mismatchInr: BigDecimal?,
  val reconciledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: SupplyPlusItcReconciliation) =
      ItcReconciliationDto(
        id = e.id,
        hospitalId = e.hospitalId,
        period = e.period,
        booksTaxInr = e.booksTaxInr,
        portalTaxInr = e.portalTaxInr,
        status = e.status,
        mismatchInr = e.mismatchInr,
        reconciledAt = e.reconciledAt,
        createdAt = e.createdAt,
        updatedAt = e.updatedAt,
      )
  }
}

data class ItcReconciliationRequest(
  val period: String? = null,
  val booksTaxInr: BigDecimal? = null,
  val portalTaxInr: BigDecimal? = null,
)

data class ItcStatusRequest(
  val status: String? = null,
)
