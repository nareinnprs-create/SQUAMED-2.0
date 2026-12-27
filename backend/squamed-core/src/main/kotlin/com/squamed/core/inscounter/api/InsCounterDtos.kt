package com.squamed.core.inscounter.api

import com.squamed.core.inscounter.domain.InsCounterChecklistItem
import com.squamed.core.inscounter.domain.InsCounterClaim
import com.squamed.core.inscounter.domain.InsCounterDenial
import com.squamed.core.inscounter.domain.InsCounterPreauth
import com.squamed.core.inscounter.domain.InsCounterSchemeCase
import com.squamed.core.inscounter.domain.InsCounterSettlement
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class InsCounterCaseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val payerCode: String,
  val schemePackage: String?,
  val estimatedAmountInr: BigDecimal,
  val status: String,
  val openedBy: UUID?,
  val openedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: InsCounterSchemeCase) =
      InsCounterCaseDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        payerCode = entity.payerCode,
        schemePackage = entity.schemePackage,
        estimatedAmountInr = entity.estimatedAmountInr,
        status = entity.status,
        openedBy = entity.openedBy,
        openedAt = entity.openedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class InsCounterCaseRequest(
  val patientId: UUID? = null,
  val payerCode: String? = null,
  val schemePackage: String? = null,
  val estimatedAmountInr: BigDecimal? = null,
  val openedBy: UUID? = null,
)

data class InsCounterCaseStatusRequest(
  val status: String? = null,
  val schemePackage: String? = null,
  val payerCode: String? = null,
)

data class InsCounterChecklistDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val caseId: UUID?,
  val documentName: String,
  val mandatory: Boolean,
  val status: String,
  val verifiedBy: UUID?,
  val verifiedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: InsCounterChecklistItem) =
      InsCounterChecklistDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        caseId = entity.caseId,
        documentName = entity.documentName,
        mandatory = entity.mandatory,
        status = entity.status,
        verifiedBy = entity.verifiedBy,
        verifiedAt = entity.verifiedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class InsCounterChecklistRequest(
  val caseId: UUID? = null,
  val documentName: String? = null,
  val mandatory: Boolean? = null,
)

data class InsCounterChecklistStatusRequest(
  val status: String? = null,
  val verifiedBy: UUID? = null,
)

data class InsCounterPreauthDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val caseId: UUID?,
  val patientId: UUID?,
  val referenceNo: String?,
  val requestedAmountInr: BigDecimal,
  val approvedAmountInr: BigDecimal?,
  val status: String,
  val submittedAt: Instant?,
  val decidedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: InsCounterPreauth) =
      InsCounterPreauthDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        caseId = entity.caseId,
        patientId = entity.patientId,
        referenceNo = entity.referenceNo,
        requestedAmountInr = entity.requestedAmountInr,
        approvedAmountInr = entity.approvedAmountInr,
        status = entity.status,
        submittedAt = entity.submittedAt,
        decidedAt = entity.decidedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class InsCounterPreauthRequest(
  val caseId: UUID? = null,
  val patientId: UUID? = null,
  val referenceNo: String? = null,
  val requestedAmountInr: BigDecimal? = null,
  val approvedAmountInr: BigDecimal? = null,
  val status: String? = null,
)

data class InsCounterPreauthStatusRequest(
  val status: String? = null,
  val approvedAmountInr: BigDecimal? = null,
)

data class InsCounterClaimDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val caseId: UUID?,
  val preauthId: UUID?,
  val claimNo: String?,
  val claimedInr: BigDecimal,
  val settledInr: BigDecimal?,
  val status: String,
  val submittedAt: Instant?,
  val settledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: InsCounterClaim) =
      InsCounterClaimDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        caseId = entity.caseId,
        preauthId = entity.preauthId,
        claimNo = entity.claimNo,
        claimedInr = entity.claimedInr,
        settledInr = entity.settledInr,
        status = entity.status,
        submittedAt = entity.submittedAt,
        settledAt = entity.settledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class InsCounterClaimRequest(
  val caseId: UUID? = null,
  val preauthId: UUID? = null,
  val claimNo: String? = null,
  val claimedInr: BigDecimal? = null,
  val settledInr: BigDecimal? = null,
  val status: String? = null,
)

data class InsCounterClaimStatusRequest(
  val status: String? = null,
  val settledInr: BigDecimal? = null,
)

data class InsCounterDenialDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val claimId: UUID?,
  val denialCode: String?,
  val reason: String?,
  val status: String,
  val appealNotes: String?,
  val resolvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: InsCounterDenial) =
      InsCounterDenialDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        claimId = entity.claimId,
        denialCode = entity.denialCode,
        reason = entity.reason,
        status = entity.status,
        appealNotes = entity.appealNotes,
        resolvedAt = entity.resolvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class InsCounterDenialRequest(
  val claimId: UUID? = null,
  val denialCode: String? = null,
  val reason: String? = null,
  val status: String? = null,
)

data class InsCounterDenialStatusRequest(
  val status: String? = null,
  val appealNotes: String? = null,
)

data class InsCounterSettlementDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val claimId: UUID?,
  val settlementRef: String?,
  val settledInr: BigDecimal,
  val tdsInr: BigDecimal,
  val status: String,
  val reconciledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: InsCounterSettlement) =
      InsCounterSettlementDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        claimId = entity.claimId,
        settlementRef = entity.settlementRef,
        settledInr = entity.settledInr,
        tdsInr = entity.tdsInr,
        status = entity.status,
        reconciledAt = entity.reconciledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class InsCounterSettlementRequest(
  val claimId: UUID? = null,
  val settlementRef: String? = null,
  val settledInr: BigDecimal? = null,
  val tdsInr: BigDecimal? = null,
  val status: String? = null,
)

data class InsCounterSettlementStatusRequest(
  val status: String? = null,
  val tdsInr: BigDecimal? = null,
)
