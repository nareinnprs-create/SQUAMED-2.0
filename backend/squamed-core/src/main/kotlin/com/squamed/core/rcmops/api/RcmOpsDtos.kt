package com.squamed.core.rcmops.api

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class SchemeProgramView(
  val code: String,
  val name: String,
  val authority: String?,
  val packageCode: String?,
  val packageName: String?,
  val ceilingInr: BigDecimal?,
  val preauthRequired: Boolean,
  val isActive: Boolean,
  val sortOrder: Int,
)

data class PreauthCreateRequest(
  val patientId: UUID,
  val encounterId: UUID? = null,
  val schemeCode: String,
  val packageCode: String? = null,
  val diagnosis: String? = null,
  val estimatedCostInr: BigDecimal? = null,
)

data class PreauthStatusRequest(
  val status: String,
  val referenceNumber: String? = null,
  val approvedAmountInr: BigDecimal? = null,
  val queryNotes: String? = null,
  val decisionNotes: String? = null,
)

data class PreauthView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val encounterId: UUID?,
  val schemeCode: String,
  val packageCode: String?,
  val diagnosis: String?,
  val estimatedCostInr: BigDecimal?,
  val status: String,
  val referenceNumber: String?,
  val submittedAt: Instant?,
  val decidedAt: Instant?,
  val queryNotes: String?,
  val decisionNotes: String?,
  val approvedAmountInr: BigDecimal?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
)

data class ClaimCreateRequest(
  val patientId: UUID,
  val encounterId: UUID? = null,
  val invoiceId: UUID? = null,
  val schemeCode: String,
  val claimAmountInr: BigDecimal,
  val claimNumber: String? = null,
)

data class ClaimStatusRequest(
  val status: String,
  val approvedAmountInr: BigDecimal? = null,
  val denialReason: String? = null,
  val shortfallInr: BigDecimal? = null,
  val notes: String? = null,
)

data class ClaimSettleRequest(
  val settledAmount: BigDecimal? = null,
)

data class ClaimView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val encounterId: UUID?,
  val invoiceId: UUID?,
  val schemeCode: String,
  val claimNumber: String,
  val claimAmountInr: BigDecimal,
  val approvedAmountInr: BigDecimal?,
  val status: String,
  val submittedAt: Instant?,
  val settledAt: Instant?,
  val denialReason: String?,
  val shortfallInr: BigDecimal?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
)

data class AppealCreateRequest(
  val claimId: UUID,
  val reasonCode: String,
  val reason: String,
)

data class AppealDecisionRequest(
  val status: String,
  val recoveredAmountInr: BigDecimal? = null,
  val notes: String? = null,
)

data class AppealView(
  val id: UUID?,
  val hospitalId: UUID,
  val claimId: UUID,
  val appealNumber: String,
  val reasonCode: String,
  val reason: String,
  val status: String,
  val filedAt: Instant?,
  val decidedAt: Instant?,
  val recoveredAmountInr: BigDecimal?,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
)

data class ArCreateRequest(
  val claimId: UUID? = null,
  val invoiceId: UUID? = null,
  val payerName: String,
  val outstandingInr: BigDecimal,
  val agingBucket: String? = null,
  val nextActionDate: LocalDate? = null,
  val notes: String? = null,
)

data class ArStatusRequest(
  val status: String,
  val notes: String? = null,
  val nextActionDate: LocalDate? = null,
)

data class ArFollowupView(
  val id: UUID?,
  val hospitalId: UUID,
  val claimId: UUID?,
  val invoiceId: UUID?,
  val payerName: String,
  val outstandingInr: BigDecimal,
  val agingBucket: String,
  val nextActionDate: LocalDate?,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
)

data class RcmOpsSummaryView(
  val pendingPreauths: Int,
  val submittedClaims: Int,
  val deniedAmountInr: BigDecimal,
  val arOutstandingByBucket: Map<String, BigDecimal>,
  val collectionRate: BigDecimal,
  val arOutstandingTotalInr: BigDecimal,
)
