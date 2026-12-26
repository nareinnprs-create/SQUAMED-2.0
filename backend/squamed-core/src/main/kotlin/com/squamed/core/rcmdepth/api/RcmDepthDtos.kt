package com.squamed.core.rcmdepth.api

import com.squamed.core.rcmdepth.domain.RcmDepthCashierShift
import com.squamed.core.rcmdepth.domain.RcmDepthCostAllocation
import com.squamed.core.rcmdepth.domain.RcmDepthDailyReconciliation
import com.squamed.core.rcmdepth.domain.RcmDepthDoctorPayout
import com.squamed.core.rcmdepth.domain.RcmDepthGstInvoiceExport
import com.squamed.core.rcmdepth.domain.RcmDepthPatientEstimate
import com.squamed.core.rcmdepth.domain.RcmDepthRefundRequest
import com.squamed.core.rcmdepth.domain.RcmDepthWaiverRequest
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class RcmDepthEstimateDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val packageName: String?,
  val estimatedAmountInr: BigDecimal,
  val status: String,
  val validUntil: LocalDate?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RcmDepthPatientEstimate) =
      RcmDepthEstimateDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        packageName = entity.packageName,
        estimatedAmountInr = entity.estimatedAmountInr,
        status = entity.status,
        validUntil = entity.validUntil,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RcmDepthEstimateRequest(
  val patientId: UUID? = null,
  val packageName: String? = null,
  val estimatedAmountInr: BigDecimal? = null,
  val validUntil: LocalDate? = null,
)

data class RcmDepthEstimateStatusRequest(
  val status: String? = null,
)

data class RcmDepthCashierShiftDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val cashierName: String,
  val shiftCode: String,
  val openingCashInr: BigDecimal,
  val closingCashInr: BigDecimal?,
  val status: String,
  val openedAt: Instant?,
  val closedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RcmDepthCashierShift) =
      RcmDepthCashierShiftDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        cashierName = entity.cashierName,
        shiftCode = entity.shiftCode,
        openingCashInr = entity.openingCashInr,
        closingCashInr = entity.closingCashInr,
        status = entity.status,
        openedAt = entity.openedAt,
        closedAt = entity.closedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RcmDepthCashierShiftRequest(
  val cashierName: String? = null,
  val shiftCode: String? = null,
  val openingCashInr: BigDecimal? = null,
)

data class RcmDepthCashierShiftStatusRequest(
  val status: String? = null,
  val closingCashInr: BigDecimal? = null,
)

data class RcmDepthRefundDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val invoiceRef: String?,
  val amountInr: BigDecimal,
  val reason: String?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RcmDepthRefundRequest) =
      RcmDepthRefundDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        invoiceRef = entity.invoiceRef,
        amountInr = entity.amountInr,
        reason = entity.reason,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RcmDepthRefundRequestDto(
  val patientId: UUID? = null,
  val invoiceRef: String? = null,
  val amountInr: BigDecimal? = null,
  val reason: String? = null,
)

data class RcmDepthApprovalStatusRequest(
  val status: String? = null,
  val approvedBy: UUID? = null,
)

data class RcmDepthWaiverDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val invoiceRef: String?,
  val amountInr: BigDecimal,
  val category: String,
  val reason: String?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RcmDepthWaiverRequest) =
      RcmDepthWaiverDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        invoiceRef = entity.invoiceRef,
        amountInr = entity.amountInr,
        category = entity.category,
        reason = entity.reason,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RcmDepthWaiverRequestDto(
  val patientId: UUID? = null,
  val invoiceRef: String? = null,
  val amountInr: BigDecimal? = null,
  val category: String? = null,
  val reason: String? = null,
)

data class RcmDepthGstExportDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val invoiceRef: String,
  val hsnSac: String?,
  val taxableInr: BigDecimal,
  val gstInr: BigDecimal,
  val irn: String?,
  val status: String,
  val exportedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RcmDepthGstInvoiceExport) =
      RcmDepthGstExportDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        invoiceRef = entity.invoiceRef,
        hsnSac = entity.hsnSac,
        taxableInr = entity.taxableInr,
        gstInr = entity.gstInr,
        irn = entity.irn,
        status = entity.status,
        exportedAt = entity.exportedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RcmDepthGstExportRequest(
  val invoiceRef: String? = null,
  val hsnSac: String? = null,
  val taxableInr: BigDecimal? = null,
  val gstInr: BigDecimal? = null,
)

data class RcmDepthGstExportStatusRequest(
  val status: String? = null,
  val irn: String? = null,
)

data class RcmDepthDoctorPayoutDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val doctorName: String,
  val period: String,
  val grossInr: BigDecimal,
  val tdsInr: BigDecimal,
  val netInr: BigDecimal,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RcmDepthDoctorPayout) =
      RcmDepthDoctorPayoutDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        doctorName = entity.doctorName,
        period = entity.period,
        grossInr = entity.grossInr,
        tdsInr = entity.tdsInr,
        netInr = entity.netInr,
        status = entity.status,
        approvedBy = entity.approvedBy,
        approvedAt = entity.approvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RcmDepthDoctorPayoutRequest(
  val doctorName: String? = null,
  val period: String? = null,
  val grossInr: BigDecimal? = null,
  val tdsInr: BigDecimal? = null,
  val netInr: BigDecimal? = null,
)

data class RcmDepthCostAllocationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val costCenter: String,
  val period: String,
  val totalCostInr: BigDecimal,
  val allocationBasis: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RcmDepthCostAllocation) =
      RcmDepthCostAllocationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        costCenter = entity.costCenter,
        period = entity.period,
        totalCostInr = entity.totalCostInr,
        allocationBasis = entity.allocationBasis,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RcmDepthCostAllocationRequest(
  val costCenter: String? = null,
  val period: String? = null,
  val totalCostInr: BigDecimal? = null,
  val allocationBasis: String? = null,
)

data class RcmDepthReconciliationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val businessDate: LocalDate,
  val cashCollectedInr: BigDecimal,
  val stockValueInr: BigDecimal,
  val billedInr: BigDecimal,
  val varianceInr: BigDecimal,
  val status: String,
  val closedBy: UUID?,
  val closedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RcmDepthDailyReconciliation) =
      RcmDepthReconciliationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        businessDate = entity.businessDate,
        cashCollectedInr = entity.cashCollectedInr,
        stockValueInr = entity.stockValueInr,
        billedInr = entity.billedInr,
        varianceInr = entity.varianceInr,
        status = entity.status,
        closedBy = entity.closedBy,
        closedAt = entity.closedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RcmDepthReconciliationRequest(
  val businessDate: LocalDate? = null,
  val cashCollectedInr: BigDecimal? = null,
  val stockValueInr: BigDecimal? = null,
  val billedInr: BigDecimal? = null,
  val varianceInr: BigDecimal? = null,
)

data class RcmDepthReconciliationStatusRequest(
  val status: String? = null,
  val closedBy: UUID? = null,
)

data class RcmDepthStatusRequest(
  val status: String? = null,
)
