package com.squamed.core.pharmacy.api

import com.squamed.core.pharmacy.domain.AutoReorderRule
import com.squamed.core.pharmacy.domain.ColdChainLog
import com.squamed.core.pharmacy.domain.IpdMedicationOrder
import com.squamed.core.pharmacy.domain.IvAdmixture
import com.squamed.core.pharmacy.domain.NdpsRegisterEntry
import com.squamed.core.pharmacy.domain.PrescriptionAudit
import com.squamed.core.pharmacy.domain.SubstitutionRule
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class IpdMedicationOrderCreateDto(
  val admissionId: UUID,
  val patientId: UUID,
  val drugId: UUID? = null,
  val drugName: String,
  val dose: String? = null,
  val route: String? = null,
  val frequency: String? = null,
  val quantity: Int = 1,
  val notes: String? = null,
  val ward: String? = null,
  val binCode: String? = null,
  val prescriptionNumber: String? = null,
  val prescriberName: String? = null,
  val prescriberRegNo: String? = null,
)

data class IpdMedicationOrderView(
  val id: UUID?,
  val hospitalId: UUID,
  val admissionId: UUID,
  val patientId: UUID,
  val drugId: UUID?,
  val drugName: String,
  val dose: String?,
  val route: String?,
  val frequency: String?,
  val quantity: Int,
  val status: String,
  val prescribedBy: UUID?,
  val verifiedBy: UUID?,
  val verifiedAt: Instant?,
  val dispensedBy: UUID?,
  val dispensedAt: Instant?,
  val notes: String?,
  val unitPrice: BigDecimal = BigDecimal.ZERO,
  val totalPrice: BigDecimal = BigDecimal.ZERO,
  val billed: Boolean = false,
  val chargeId: UUID? = null,
  val invoiceId: UUID? = null,
  val billedAt: Instant? = null,
  val ward: String? = null,
  val binCode: String? = null,
  val prescriptionNumber: String? = null,
  val prescriberName: String? = null,
  val prescriberRegNo: String? = null,
) {
  companion object {
    fun from(e: IpdMedicationOrder) =
      IpdMedicationOrderView(
        e.id,
        e.hospitalId,
        e.admissionId,
        e.patientId,
        e.drugId,
        e.drugName,
        e.dose,
        e.route,
        e.frequency,
        e.quantity,
        e.status,
        e.prescribedBy,
        e.verifiedBy,
        e.verifiedAt,
        e.dispensedBy,
        e.dispensedAt,
        e.notes,
        e.unitPrice,
        e.totalPrice,
        e.billed,
        e.chargeId,
        e.invoiceId,
        e.billedAt,
        e.ward,
        e.binCode,
        e.prescriptionNumber,
        e.prescriberName,
        e.prescriberRegNo,
      )
  }
}

data class IvAdmixtureCreateDto(
  val patientId: UUID,
  val admissionId: UUID? = null,
  val orderId: UUID? = null,
  val baseFluid: String,
  val volumeMl: Int = 100,
  val additives: String? = null,
  val diluent: String? = null,
  val rateMlHr: BigDecimal? = null,
  val beyondUseAt: Instant? = null,
  val notes: String? = null,
)

data class IvAdmixtureView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val admissionId: UUID?,
  val orderId: UUID?,
  val baseFluid: String,
  val volumeMl: Int,
  val additives: String?,
  val diluent: String?,
  val rateMlHr: BigDecimal?,
  val status: String,
  val preparedBy: UUID?,
  val preparedAt: Instant?,
  val checkedBy: UUID?,
  val checkedAt: Instant?,
  val beyondUseAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: IvAdmixture) =
      IvAdmixtureView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.admissionId,
        e.orderId,
        e.baseFluid,
        e.volumeMl,
        e.additives,
        e.diluent,
        e.rateMlHr,
        e.status,
        e.preparedBy,
        e.preparedAt,
        e.checkedBy,
        e.checkedAt,
        e.beyondUseAt,
        e.notes,
      )
  }
}

data class NdpsEntryCreateDto(
  val drugId: UUID? = null,
  val drugName: String,
  val batchNumber: String? = null,
  val transactionType: String,
  val quantity: Int,
  val patientId: UUID? = null,
  val prescriber: String? = null,
  val witnessName: String? = null,
  val referenceNumber: String? = null,
  val occurredAt: Instant? = null,
  val notes: String? = null,
)

data class NdpsRegisterView(
  val id: UUID?,
  val hospitalId: UUID,
  val drugId: UUID?,
  val drugName: String,
  val batchNumber: String?,
  val transactionType: String,
  val quantityIn: Int,
  val quantityOut: Int,
  val balanceAfter: Int,
  val patientId: UUID?,
  val prescriber: String?,
  val witnessName: String?,
  val referenceNumber: String?,
  val occurredAt: Instant?,
  val recordedBy: UUID?,
  val notes: String?,
) {
  companion object {
    fun from(e: NdpsRegisterEntry) =
      NdpsRegisterView(
        e.id,
        e.hospitalId,
        e.drugId,
        e.drugName,
        e.batchNumber,
        e.transactionType,
        e.quantityIn,
        e.quantityOut,
        e.balanceAfter,
        e.patientId,
        e.prescriber,
        e.witnessName,
        e.referenceNumber,
        e.occurredAt,
        e.recordedBy,
        e.notes,
      )
  }
}

data class ColdChainCreateDto(
  val location: String,
  val equipmentName: String? = null,
  val temperatureC: BigDecimal,
  val minC: BigDecimal? = null,
  val maxC: BigDecimal? = null,
  val humidityPct: BigDecimal? = null,
  val recordedAt: Instant? = null,
  val correctiveAction: String? = null,
  val notes: String? = null,
)

data class ColdChainView(
  val id: UUID?,
  val hospitalId: UUID,
  val location: String,
  val equipmentName: String?,
  val temperatureC: BigDecimal,
  val minC: BigDecimal,
  val maxC: BigDecimal,
  val humidityPct: BigDecimal?,
  val status: String,
  val recordedAt: Instant?,
  val recordedBy: UUID?,
  val correctiveAction: String?,
  val notes: String?,
) {
  companion object {
    fun from(e: ColdChainLog) =
      ColdChainView(
        e.id,
        e.hospitalId,
        e.location,
        e.equipmentName,
        e.temperatureC,
        e.minC,
        e.maxC,
        e.humidityPct,
        e.status,
        e.recordedAt,
        e.recordedBy,
        e.correctiveAction,
        e.notes,
      )
  }
}

data class AutoReorderRuleDto(
  val drugId: UUID? = null,
  val drugName: String,
  val stockId: UUID? = null,
  val thresholdQty: Int,
  val reorderQty: Int,
  val enabled: Boolean? = null,
  val leadDays: Int? = null,
  val notes: String? = null,
)

data class AutoReorderRuleView(
  val id: UUID?,
  val hospitalId: UUID,
  val drugId: UUID?,
  val drugName: String,
  val stockId: UUID?,
  val thresholdQty: Int,
  val reorderQty: Int,
  val enabled: Boolean,
  val leadDays: Int,
  val lastTriggeredAt: Instant?,
  val notes: String?,
) {
  companion object {
    fun from(e: AutoReorderRule) =
      AutoReorderRuleView(
        e.id,
        e.hospitalId,
        e.drugId,
        e.drugName,
        e.stockId,
        e.thresholdQty,
        e.reorderQty,
        e.enabled,
        e.leadDays,
        e.lastTriggeredAt,
        e.notes,
      )
  }
}

data class SubstitutionRuleDto(
  val fromDrugId: UUID? = null,
  val fromDrugName: String,
  val toDrugId: UUID? = null,
  val toDrugName: String,
  val reason: String? = null,
  val notes: String? = null,
)

data class SubstitutionRuleView(
  val id: UUID?,
  val hospitalId: UUID,
  val fromDrugId: UUID?,
  val fromDrugName: String,
  val toDrugId: UUID?,
  val toDrugName: String,
  val reason: String?,
  val approved: Boolean,
  val approvedBy: UUID?,
  val approvedAt: Instant?,
  val active: Boolean,
  val notes: String?,
) {
  companion object {
    fun from(e: SubstitutionRule) =
      SubstitutionRuleView(
        e.id,
        e.hospitalId,
        e.fromDrugId,
        e.fromDrugName,
        e.toDrugId,
        e.toDrugName,
        e.reason,
        e.approved,
        e.approvedBy,
        e.approvedAt,
        e.active,
        e.notes,
      )
  }
}

data class PrescriptionAuditCreateDto(
  val prescriptionId: UUID? = null,
  val dispensationId: UUID? = null,
  val patientId: UUID? = null,
  val auditType: String? = null,
  val severity: String? = null,
  val finding: String,
  val recommendation: String? = null,
)

data class PrescriptionAuditResolveDto(
  val resolutionNotes: String,
  val status: String? = null,
)

data class PrescriptionAuditView(
  val id: UUID?,
  val hospitalId: UUID,
  val prescriptionId: UUID?,
  val dispensationId: UUID?,
  val patientId: UUID?,
  val auditType: String,
  val severity: String,
  val finding: String,
  val recommendation: String?,
  val status: String,
  val auditorId: UUID?,
  val auditedAt: Instant?,
  val resolvedAt: Instant?,
  val resolutionNotes: String?,
) {
  companion object {
    fun from(e: PrescriptionAudit) =
      PrescriptionAuditView(
        e.id,
        e.hospitalId,
        e.prescriptionId,
        e.dispensationId,
        e.patientId,
        e.auditType,
        e.severity,
        e.finding,
        e.recommendation,
        e.status,
        e.auditorId,
        e.auditedAt,
        e.resolvedAt,
        e.resolutionNotes,
      )
  }
}

// ---- E6 analytics views ----
data class ConsumptionRowView(
  val drugName: String,
  val period: String,
  val quantity: Int,
  val dispensedCount: Int,
  val totalValue: BigDecimal,
)

data class ExpiryRiskRowView(
  val stockId: UUID?,
  val drugName: String,
  val batchNumber: String?,
  val expiryDate: LocalDate?,
  val quantityOnHand: Int,
  val unitPrice: BigDecimal,
  val valueAtRisk: BigDecimal,
  val daysToExpiry: Long?,
  val risk: String,
)

data class ExpiryRiskSummaryView(
  val expiredCount: Int,
  val nearExpiryCount: Int,
  val totalValueAtRisk: BigDecimal,
  val rows: List<ExpiryRiskRowView>,
)

data class AutoReorderSuggestionView(
  val stockId: UUID?,
  val drugId: UUID?,
  val drugName: String,
  val quantityOnHand: Int,
  val reorderLevel: Int,
  val thresholdQty: Int,
  val suggestedQty: Int,
  val estimatedCost: BigDecimal,
  val urgency: String,
  val expiryDate: LocalDate?,
)

data class VendorPerformanceAnalyticsView(
  val vendorId: UUID?,
  val vendorName: String,
  val orders: Int,
  val received: Int,
  val totalSpend: BigDecimal,
  val avgLeadDays: Double?,
  val invoiceCount: Int,
  val mismatchedInvoices: Int,
  val avgScorecardScore: Double?,
  val grade: String,
)
