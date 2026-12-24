package com.squamed.core.supplycompliance.api

import com.squamed.core.supplycompliance.domain.ColdChainExcursion
import com.squamed.core.supplycompliance.domain.ConsignmentImplant
import com.squamed.core.supplycompliance.domain.GemTender
import com.squamed.core.supplycompliance.domain.TenderBid
import com.squamed.core.supplycompliance.domain.VendorLicence
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class VendorLicenceCreateDto(
  val vendorId: UUID? = null,
  val vendorName: String? = null,
  val licenceType: String? = null,
  val licenceNumber: String? = null,
  val issuingAuthority: String? = null,
  val validFrom: LocalDate? = null,
  val validUntil: LocalDate? = null,
  val documentReference: String? = null,
  val notes: String? = null,
)

data class VendorLicenceStatusDto(
  val status: String? = null,
)

data class VendorLicenceView(
  val id: UUID?,
  val hospitalId: UUID,
  val vendorId: UUID?,
  val vendorName: String,
  val licenceType: String,
  val licenceNumber: String,
  val issuingAuthority: String?,
  val validFrom: LocalDate?,
  val validUntil: LocalDate?,
  val status: String,
  val documentReference: String?,
  val verifiedBy: UUID?,
  val verifiedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: VendorLicence) =
      VendorLicenceView(
        e.id,
        e.hospitalId,
        e.vendorId,
        e.vendorName,
        e.licenceType,
        e.licenceNumber,
        e.issuingAuthority,
        e.validFrom,
        e.validUntil,
        e.status,
        e.documentReference,
        e.verifiedBy,
        e.verifiedAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class GemTenderCreateDto(
  val tenderNumber: String? = null,
  val title: String? = null,
  val department: String? = null,
  val itemCategory: String? = null,
  val estimatedValueInr: BigDecimal? = null,
  val status: String? = null,
  val publishedAt: Instant? = null,
  val closingAt: Instant? = null,
  val notes: String? = null,
)

data class TenderStatusDto(
  val status: String? = null,
  val notes: String? = null,
)

data class TenderBidCreateDto(
  val vendorName: String? = null,
  val bidAmountInr: BigDecimal? = null,
  val gstin: String? = null,
  val drugLicenceNumber: String? = null,
  val technicalScore: BigDecimal? = null,
  val status: String? = null,
  val submittedAt: Instant? = null,
  val notes: String? = null,
)

data class AwardTenderDto(
  val bidId: UUID? = null,
)

data class TenderBidView(
  val id: UUID?,
  val hospitalId: UUID,
  val tenderId: UUID,
  val vendorName: String,
  val bidAmountInr: BigDecimal,
  val gstin: String?,
  val drugLicenceNumber: String?,
  val technicalScore: BigDecimal?,
  val status: String,
  val submittedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: TenderBid) =
      TenderBidView(
        e.id,
        e.hospitalId,
        e.tenderId,
        e.vendorName,
        e.bidAmountInr,
        e.gstin,
        e.drugLicenceNumber,
        e.technicalScore,
        e.status,
        e.submittedAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class GemTenderView(
  val id: UUID?,
  val hospitalId: UUID,
  val tenderNumber: String,
  val title: String,
  val department: String?,
  val itemCategory: String?,
  val estimatedValueInr: BigDecimal,
  val status: String,
  val publishedAt: Instant?,
  val closingAt: Instant?,
  val awardedVendorName: String?,
  val awardedValueInr: BigDecimal?,
  val awardedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
  val bids: List<TenderBidView> = emptyList(),
) {
  companion object {
    fun from(
      e: GemTender,
      bids: List<TenderBid> = emptyList(),
    ) = GemTenderView(
      e.id,
      e.hospitalId,
      e.tenderNumber,
      e.title,
      e.department,
      e.itemCategory,
      e.estimatedValueInr,
      e.status,
      e.publishedAt,
      e.closingAt,
      e.awardedVendorName,
      e.awardedValueInr,
      e.awardedAt,
      e.notes,
      e.createdAt,
      e.updatedAt,
      bids.map(TenderBidView::from),
    )
  }
}

data class ColdChainCreateDto(
  val locationCode: String? = null,
  val equipmentName: String? = null,
  val itemName: String? = null,
  val batchNumber: String? = null,
  val minTempC: BigDecimal? = null,
  val maxTempC: BigDecimal? = null,
  val observedTempC: BigDecimal? = null,
  val startedAt: Instant? = null,
  val endedAt: Instant? = null,
  val durationMinutes: Int? = null,
  val actionTaken: String? = null,
  val notes: String? = null,
)

data class ColdChainCloseDto(
  val actionTaken: String? = null,
  val notes: String? = null,
)

data class ColdChainExcursionView(
  val id: UUID?,
  val hospitalId: UUID,
  val locationCode: String,
  val equipmentName: String,
  val itemName: String,
  val batchNumber: String?,
  val minTempC: BigDecimal?,
  val maxTempC: BigDecimal?,
  val observedTempC: BigDecimal,
  val startedAt: Instant?,
  val endedAt: Instant?,
  val durationMinutes: Int?,
  val status: String,
  val actionTaken: String?,
  val reportedBy: UUID?,
  val closedAt: Instant?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ColdChainExcursion) =
      ColdChainExcursionView(
        e.id,
        e.hospitalId,
        e.locationCode,
        e.equipmentName,
        e.itemName,
        e.batchNumber,
        e.minTempC,
        e.maxTempC,
        e.observedTempC,
        e.startedAt,
        e.endedAt,
        e.durationMinutes,
        e.status,
        e.actionTaken,
        e.reportedBy,
        e.closedAt,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class ConsignmentImplantCreateDto(
  val vendorId: UUID? = null,
  val vendorName: String? = null,
  val itemCode: String? = null,
  val itemName: String? = null,
  val batchNumber: String? = null,
  val serialNumber: String? = null,
  val unitPriceInr: BigDecimal? = null,
  val gstRate: BigDecimal? = null,
  val receivedAt: Instant? = null,
  val notes: String? = null,
)

data class ImplantIssueDto(
  val patientId: UUID? = null,
  val encounterId: UUID? = null,
)

data class ConsignmentImplantView(
  val id: UUID?,
  val hospitalId: UUID,
  val vendorId: UUID?,
  val vendorName: String?,
  val itemCode: String,
  val itemName: String,
  val batchNumber: String?,
  val serialNumber: String?,
  val patientId: UUID?,
  val encounterId: UUID?,
  val status: String,
  val receivedAt: Instant?,
  val issuedAt: Instant?,
  val billed: Boolean,
  val chargeId: UUID?,
  val unitPriceInr: BigDecimal,
  val gstRate: BigDecimal,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(e: ConsignmentImplant) =
      ConsignmentImplantView(
        e.id,
        e.hospitalId,
        e.vendorId,
        e.vendorName,
        e.itemCode,
        e.itemName,
        e.batchNumber,
        e.serialNumber,
        e.patientId,
        e.encounterId,
        e.status,
        e.receivedAt,
        e.issuedAt,
        e.billed,
        e.chargeId,
        e.unitPriceInr,
        e.gstRate,
        e.notes,
        e.createdAt,
        e.updatedAt,
      )
  }
}

data class ComplianceSummaryView(
  val validLicences: Int,
  val expiringLicences: Int,
  val expiredLicences: Int,
  val openTenders: Int,
  val openColdChainExcursions: Int,
  val unbilledIssuedImplantsValueInr: BigDecimal,
)
