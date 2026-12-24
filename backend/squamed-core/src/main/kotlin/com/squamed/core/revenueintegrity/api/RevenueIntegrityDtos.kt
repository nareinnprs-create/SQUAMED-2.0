package com.squamed.core.revenueintegrity.api

import com.squamed.core.revenueintegrity.domain.DailyReconciliation
import com.squamed.core.revenueintegrity.domain.LeakageAlert
import com.squamed.core.revenueintegrity.domain.SchemeDeduction
import com.squamed.core.revenueintegrity.domain.WaiverRequest
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class OpenReconciliationRequest(
  val businessDate: LocalDate? = null,
)

data class CloseReconciliationRequest(
  val notes: String? = null,
)

data class WaiverCreateRequest(
  val patientId: UUID? = null,
  val invoiceId: UUID? = null,
  val amountInr: BigDecimal? = null,
  val reasonCategory: String? = null,
  val reason: String? = null,
)

data class WaiverDecisionRequest(
  val approvalNotes: String? = null,
)

data class LeakageStatusRequest(
  val status: String? = null,
  val notes: String? = null,
)

data class SchemeDeductionCreateRequest(
  val invoiceId: UUID? = null,
  val schemeCode: String? = null,
  val deductionType: String? = null,
  val amountInr: BigDecimal? = null,
  val reason: String? = null,
  val notes: String? = null,
)

data class SchemeDeductionAdjustRequest(
  val notes: String? = null,
)

data class DailyReconciliationView(
  val id: UUID?,
  val hospitalId: UUID,
  val businessDate: LocalDate,
  val status: String,
  val billedTotalInr: BigDecimal,
  val collectedTotalInr: BigDecimal,
  val stockConsumedValueInr: BigDecimal,
  val varianceInr: BigDecimal,
  val stockBillVarianceInr: BigDecimal,
  val cashVarianceInr: BigDecimal,
  val openedBy: UUID?,
  val openedAt: Instant?,
  val closedBy: UUID?,
  val closedAt: Instant?,
  val notes: String?,
  val computed: Boolean = false,
) {
  companion object {
    fun from(e: DailyReconciliation) =
      DailyReconciliationView(
        id = e.id,
        hospitalId = e.hospitalId,
        businessDate = e.businessDate,
        status = e.status,
        billedTotalInr = e.billedTotalInr,
        collectedTotalInr = e.collectedTotalInr,
        stockConsumedValueInr = e.stockConsumedValueInr,
        varianceInr = e.varianceInr,
        stockBillVarianceInr = e.stockBillVarianceInr,
        cashVarianceInr = e.cashVarianceInr,
        openedBy = e.openedBy,
        openedAt = e.openedAt,
        closedBy = e.closedBy,
        closedAt = e.closedAt,
        notes = e.notes,
      )
  }
}

data class WaiverRequestView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val invoiceId: UUID?,
  val amountInr: BigDecimal,
  val reasonCategory: String,
  val reason: String,
  val status: String,
  val requestedBy: UUID?,
  val requestedAt: Instant?,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val approvalNotes: String?,
) {
  companion object {
    fun from(e: WaiverRequest) =
      WaiverRequestView(
        id = e.id,
        hospitalId = e.hospitalId,
        patientId = e.patientId,
        invoiceId = e.invoiceId,
        amountInr = e.amountInr,
        reasonCategory = e.reasonCategory,
        reason = e.reason,
        status = e.status,
        requestedBy = e.requestedBy,
        requestedAt = e.requestedAt,
        approvedBy = e.approvedBy,
        approvedAt = e.approvedAt,
        approvalNotes = e.approvalNotes,
      )
  }
}

data class LeakageAlertView(
  val id: UUID?,
  val hospitalId: UUID,
  val alertType: String,
  val severity: String,
  val referenceType: String,
  val referenceId: UUID?,
  val patientId: UUID?,
  val amountInr: BigDecimal,
  val status: String,
  val detail: String?,
  val detectedAt: Instant?,
  val resolvedBy: UUID?,
  val resolvedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: LeakageAlert) =
      LeakageAlertView(
        id = e.id,
        hospitalId = e.hospitalId,
        alertType = e.alertType,
        severity = e.severity,
        referenceType = e.referenceType,
        referenceId = e.referenceId,
        patientId = e.patientId,
        amountInr = e.amountInr,
        status = e.status,
        detail = e.detail,
        detectedAt = e.detectedAt,
        resolvedBy = e.resolvedBy,
        resolvedAt = e.resolvedAt,
        notes = e.notes,
      )
  }
}

data class SchemeDeductionView(
  val id: UUID?,
  val hospitalId: UUID,
  val invoiceId: UUID,
  val schemeCode: String,
  val deductionType: String,
  val amountInr: BigDecimal,
  val reason: String?,
  val status: String,
  val recordedBy: UUID?,
  val recordedAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: SchemeDeduction) =
      SchemeDeductionView(
        id = e.id,
        hospitalId = e.hospitalId,
        invoiceId = e.invoiceId,
        schemeCode = e.schemeCode,
        deductionType = e.deductionType,
        amountInr = e.amountInr,
        reason = e.reason,
        status = e.status,
        recordedBy = e.recordedBy,
        recordedAt = e.recordedAt,
        notes = e.notes,
      )
  }
}

data class LeakageScanResultView(
  val createdCount: Int,
  val updatedCount: Int,
  val skippedCount: Int,
  val alerts: List<LeakageAlertView>,
  val notes: List<String> = emptyList(),
)

data class RevenueIntegritySummaryView(
  val businessDate: LocalDate,
  val reconciliationStatus: String,
  val billedTotalInr: BigDecimal,
  val collectedTotalInr: BigDecimal,
  val stockConsumedValueInr: BigDecimal,
  val varianceInr: BigDecimal,
  val stockBillVarianceInr: BigDecimal,
  val cashVarianceInr: BigDecimal,
  val openWaiverCount: Long,
  val openWaiverAmountInr: BigDecimal,
  val openLeakageCount: Long,
  val openLeakageBySeverity: Map<String, Long>,
  val openLeakageAmountInr: BigDecimal,
  val schemeDeductionTotalInr: BigDecimal,
)
