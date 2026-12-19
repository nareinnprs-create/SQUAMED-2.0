package com.squamed.core.insurance.api

import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

data class DenialAssignRequest(
  val assignedTo: UUID? = null,
  val priority: String? = null,
  val dueDate: LocalDate? = null,
  val notes: String? = null,
)

data class DenialResolveRequest(
  val resolutionNote: String,
)

data class ArFollowUpRequest(
  val hospitalId: UUID? = null,
  val claimId: UUID? = null,
  val invoiceId: UUID? = null,
  val payerId: UUID? = null,
  val ownerId: UUID? = null,
  val nextFollowUpDate: LocalDate? = null,
  val promisedAmountInr: BigDecimal? = null,
  val notes: String? = null,
)

data class ArFollowUpActivityRequest(
  val status: String,
  val note: String? = null,
  val nextFollowUpDate: LocalDate? = null,
  val promisedAmountInr: BigDecimal? = null,
  val ownerId: UUID? = null,
)

data class RemittanceLineRequest(
  val claimId: UUID? = null,
  val claimNumber: String? = null,
  val invoiceId: UUID? = null,
  val billedAmountInr: BigDecimal = BigDecimal.ZERO,
  val allowedAmountInr: BigDecimal = BigDecimal.ZERO,
  val paidAmountInr: BigDecimal = BigDecimal.ZERO,
  val patientResponsibilityInr: BigDecimal = BigDecimal.ZERO,
  val denialCode: String? = null,
  val denialReason: String? = null,
)

data class RemittanceCreateRequest(
  val hospitalId: UUID? = null,
  val payerId: UUID? = null,
  val batchNumber: String? = null,
  val remittanceDate: LocalDate? = null,
  val sourceReference: String? = null,
  val notes: String? = null,
  val lines: List<RemittanceLineRequest> = emptyList(),
)

data class SettlementReconRequest(
  val hospitalId: UUID? = null,
  val payerId: UUID? = null,
  val periodStart: LocalDate,
  val periodEnd: LocalDate,
  val notes: String? = null,
)
