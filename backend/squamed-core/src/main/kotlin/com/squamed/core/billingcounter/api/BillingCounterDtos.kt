package com.squamed.core.billingcounter.api

import com.squamed.core.billingcounter.domain.BillingCounterBill
import com.squamed.core.billingcounter.domain.BillingCounterCashHandover
import com.squamed.core.billingcounter.domain.BillingCounterEstimate
import com.squamed.core.billingcounter.domain.BillingCounterPrint
import com.squamed.core.billingcounter.domain.BillingCounterRefundWaiverRequest
import com.squamed.core.billingcounter.domain.BillingCounterSplitPayment
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class BillingCounterBillDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val visitRef: String?,
  val grossInr: BigDecimal,
  val discountInr: BigDecimal,
  val netInr: BigDecimal,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: BillingCounterBill) =
      BillingCounterBillDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        visitRef = entity.visitRef,
        grossInr = entity.grossInr,
        discountInr = entity.discountInr,
        netInr = entity.netInr,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class BillingCounterBillRequest(
  val patientId: UUID? = null,
  val visitRef: String? = null,
  val grossInr: BigDecimal? = null,
  val discountInr: BigDecimal? = null,
  val status: String? = null,
)

data class BillingCounterSplitPaymentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val billId: UUID?,
  val cashInr: BigDecimal,
  val upiInr: BigDecimal,
  val cardInr: BigDecimal,
  val totalPaidInr: BigDecimal,
  val receiptRef: String?,
  val status: String,
  val paidAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: BillingCounterSplitPayment) =
      BillingCounterSplitPaymentDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        billId = entity.billId,
        cashInr = entity.cashInr,
        upiInr = entity.upiInr,
        cardInr = entity.cardInr,
        totalPaidInr = entity.totalPaidInr,
        receiptRef = entity.receiptRef,
        status = entity.status,
        paidAt = entity.paidAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class BillingCounterSplitPaymentRequest(
  val billId: UUID? = null,
  val cashInr: BigDecimal? = null,
  val upiInr: BigDecimal? = null,
  val cardInr: BigDecimal? = null,
  val receiptRef: String? = null,
  val status: String? = null,
)

data class BillingCounterEstimateDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val packageName: String?,
  val estimatedInr: BigDecimal,
  val status: String,
  val validUntil: LocalDate?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: BillingCounterEstimate) =
      BillingCounterEstimateDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        packageName = entity.packageName,
        estimatedInr = entity.estimatedInr,
        status = entity.status,
        validUntil = entity.validUntil,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class BillingCounterEstimateRequest(
  val patientId: UUID? = null,
  val packageName: String? = null,
  val estimatedInr: BigDecimal? = null,
  val status: String? = null,
  val validUntil: LocalDate? = null,
)

data class BillingCounterRefundWaiverDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val billId: UUID?,
  val patientId: UUID?,
  val requestType: String,
  val amountInr: BigDecimal,
  val reason: String?,
  val status: String,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: BillingCounterRefundWaiverRequest) =
      BillingCounterRefundWaiverDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        billId = entity.billId,
        patientId = entity.patientId,
        requestType = entity.requestType,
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

data class BillingCounterRefundWaiverRequestDto(
  val billId: UUID? = null,
  val patientId: UUID? = null,
  val requestType: String? = null,
  val amountInr: BigDecimal? = null,
  val reason: String? = null,
)

data class BillingCounterCashHandoverDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val cashierName: String,
  val shiftCode: String,
  val expectedCashInr: BigDecimal,
  val countedCashInr: BigDecimal?,
  val varianceInr: BigDecimal?,
  val status: String,
  val closedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: BillingCounterCashHandover) =
      BillingCounterCashHandoverDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        cashierName = entity.cashierName,
        shiftCode = entity.shiftCode,
        expectedCashInr = entity.expectedCashInr,
        countedCashInr = entity.countedCashInr,
        varianceInr = entity.varianceInr,
        status = entity.status,
        closedAt = entity.closedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class BillingCounterCashHandoverRequest(
  val cashierName: String? = null,
  val shiftCode: String? = null,
  val expectedCashInr: BigDecimal? = null,
  val countedCashInr: BigDecimal? = null,
  val status: String? = null,
)

data class BillingCounterPrintDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val billId: UUID?,
  val printType: String,
  val status: String,
  val printedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: BillingCounterPrint) =
      BillingCounterPrintDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        billId = entity.billId,
        printType = entity.printType,
        status = entity.status,
        printedAt = entity.printedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class BillingCounterPrintRequest(
  val billId: UUID? = null,
  val printType: String? = null,
  val status: String? = null,
)

data class BillingCounterStatusRequest(
  val status: String? = null,
)

data class BillingCounterRefundStatusRequest(
  val status: String? = null,
  val approvedBy: UUID? = null,
)

data class BillingCounterHandoverStatusRequest(
  val status: String? = null,
  val countedCashInr: BigDecimal? = null,
)

data class BillingCounterPrintStatusRequest(
  val status: String? = null,
  val printedAt: Instant? = null,
)
