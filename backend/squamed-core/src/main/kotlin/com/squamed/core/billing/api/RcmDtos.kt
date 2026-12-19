package com.squamed.core.billing.api

import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

data class PriceListRequest(
  val id: UUID? = null,
  val hospitalId: UUID? = null,
  val payerId: UUID? = null,
  val payerClass: String? = null,
  val scheme: String? = null,
  val name: String,
  val effectiveFrom: LocalDate? = null,
  val effectiveTo: LocalDate? = null,
  val isActive: Boolean = true,
)

data class PriceListItemRequest(
  val code: String,
  val name: String,
  val category: String? = null,
  val procedureCode: String? = null,
  val packageId: UUID? = null,
  val priceInr: BigDecimal,
  val hsnSac: String? = null,
  val taxCategory: String? = "EXEMPT_SERVICE",
  val isActive: Boolean = true,
)

data class DoctorShareRuleRequest(
  val doctorId: UUID,
  val doctorName: String? = null,
  val serviceCode: String? = null,
  val category: String? = null,
  val sharePct: BigDecimal,
  val tdsPct: BigDecimal = BigDecimal("10"),
  val isActive: Boolean = true,
)

data class DoctorPayoutRequest(
  val doctorId: UUID,
  val doctorName: String? = null,
  val period: String? = null,
  val invoiceId: UUID? = null,
  val chargeId: UUID? = null,
  val serviceCode: String? = null,
  val category: String? = null,
  val grossAmountInr: BigDecimal,
  val sharePct: BigDecimal? = null,
  val tdsPct: BigDecimal? = null,
  val note: String? = null,
)

data class SplitAllocationRequest(
  val payerType: String,
  val payerName: String? = null,
  val payerId: UUID? = null,
  val amountInr: BigDecimal? = null,
  val percentage: BigDecimal? = null,
  val note: String? = null,
)

data class SplitBillRequest(
  val allocations: List<SplitAllocationRequest> = emptyList(),
  val replace: Boolean = false,
)

data class FinalAuditApproveRequest(
  val note: String? = null,
)

data class RefundApprovalRuleRequest(
  val id: UUID? = null,
  val hospitalId: UUID? = null,
  val minAmountInr: BigDecimal,
  val maxAmountInr: BigDecimal? = null,
  val requiredPermission: String,
  val level: Int = 1,
  val isActive: Boolean = true,
)

data class CashierHandoverRequest(
  val hospitalId: UUID? = null,
  val cashupId: UUID? = null,
  val toCashierId: UUID,
  val cashHandedInr: BigDecimal,
  val denominations: Map<String, Any?>? = null,
  val note: String? = null,
)

data class CashierHandoverAckRequest(
  val status: String = "ACKNOWLEDGED",
  val note: String? = null,
)

data class EWayBillRequest(
  val hospitalId: UUID? = null,
  val invoiceId: UUID,
  val transporterName: String? = null,
  val transporterGstin: String? = null,
  val vehicleNo: String? = null,
  val distanceKm: Int? = null,
  val supplyType: String? = "OUTWARD",
  val ewayBillNo: String? = null,
  val documentDate: LocalDate? = null,
)

data class EWayBillCancelRequest(
  val reason: String,
)

data class ReconResolveRequest(
  val resolutionNote: String,
)

data class DepositRefundRequest(
  val reason: String? = null,
)

data class HsnSacRequest(
  val code: String,
  val description: String,
  val codeType: String,
  val gstRatePct: BigDecimal = BigDecimal.ZERO,
  val isExempt: Boolean = false,
)
