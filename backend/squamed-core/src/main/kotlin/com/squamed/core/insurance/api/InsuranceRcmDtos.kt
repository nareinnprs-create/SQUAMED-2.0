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

data class DenialFollowUpRequest(
  val nextFollowUpDate: LocalDate? = null,
  val promisedAmountInr: BigDecimal? = null,
  val promisedDate: LocalDate? = null,
  val notes: String? = null,
  val ownerId: UUID? = null,
)

data class SchemeRuleRequest(
  val id: UUID? = null,
  val hospitalId: UUID? = null,
  val schemeCode: String,
  val stateCode: String? = null,
  val packageCode: String? = null,
  val packageId: UUID? = null,
  val rateCeilingInr: BigDecimal? = null,
  val effectiveFrom: LocalDate? = null,
  val effectiveTo: LocalDate? = null,
  val isActive: Boolean = true,
  val notes: String? = null,
  val coPayPct: BigDecimal? = null,
  val deductibleInr: BigDecimal? = null,
  val subLimitInr: BigDecimal? = null,
  val roomRentCapInr: BigDecimal? = null,
)

data class SchemeRuleView(
  val id: UUID?,
  val hospitalId: UUID,
  val schemeCode: String,
  val stateCode: String?,
  val packageCode: String?,
  val packageId: UUID?,
  val rateCeilingInr: BigDecimal?,
  val effectiveFrom: LocalDate?,
  val effectiveTo: LocalDate?,
  val isActive: Boolean,
  val notes: String?,
  val coPayPct: BigDecimal = BigDecimal.ZERO,
  val deductibleInr: BigDecimal = BigDecimal.ZERO,
  val subLimitInr: BigDecimal? = null,
  val roomRentCapInr: BigDecimal? = null,
)

data class AdmissionClaimAssembleRequest(
  val policyId: UUID,
  val invoiceId: UUID? = null,
)

data class PortalSubmitRequest(
  val submissionType: String = "CLAIM",
  val schemeCode: String? = null,
  val stateCode: String? = null,
  val claimId: UUID? = null,
  val preauthId: UUID? = null,
  val admissionId: UUID? = null,
  val mode: String? = null,
  val note: String? = null,
)

data class PortalSubmissionView(
  val id: UUID?,
  val hospitalId: UUID,
  val schemeCode: String,
  val stateCode: String?,
  val submissionType: String,
  val preauthId: UUID?,
  val claimId: UUID?,
  val admissionId: UUID?,
  val mode: String,
  val status: String,
  val portalReference: String?,
  val requestPayload: com.fasterxml.jackson.databind.JsonNode?,
  val responsePayload: com.fasterxml.jackson.databind.JsonNode?,
  val errorMessage: String?,
  val submittedBy: UUID?,
  val submittedAt: java.time.Instant,
)
