package com.squamed.core.payerops.api

import com.squamed.core.payerops.domain.PayerOpsClaimSubmission
import com.squamed.core.payerops.domain.PayerOpsDenialRecord
import com.squamed.core.payerops.domain.PayerOpsPayerScheme
import com.squamed.core.payerops.domain.PayerOpsPreauthRequest
import com.squamed.core.payerops.domain.PayerOpsPriceEstimate
import com.squamed.core.payerops.domain.PayerOpsSchemePackage
import com.squamed.core.payerops.domain.PayerOpsSettlementRecord
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class PayerOpsSchemeDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val payerCode: String,
  val payerName: String,
  val payerType: String,
  val empanelmentNo: String?,
  val active: Boolean,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PayerOpsPayerScheme) =
      PayerOpsSchemeDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        payerCode = entity.payerCode,
        payerName = entity.payerName,
        payerType = entity.payerType,
        empanelmentNo = entity.empanelmentNo,
        active = entity.active,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PayerOpsSchemeRequest(
  val payerCode: String? = null,
  val payerName: String? = null,
  val payerType: String? = null,
  val empanelmentNo: String? = null,
)

data class PayerOpsActiveRequest(
  val active: Boolean? = null,
  val status: String? = null,
)

data class PayerOpsPackageDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val payerSchemeId: UUID?,
  val packageCode: String,
  val packageName: String,
  val ceilingAmountInr: BigDecimal?,
  val packageRateInr: BigDecimal?,
  val preauthRequired: Boolean,
  val active: Boolean,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PayerOpsSchemePackage) =
      PayerOpsPackageDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        payerSchemeId = entity.payerSchemeId,
        packageCode = entity.packageCode,
        packageName = entity.packageName,
        ceilingAmountInr = entity.ceilingAmountInr,
        packageRateInr = entity.packageRateInr,
        preauthRequired = entity.preauthRequired,
        active = entity.active,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PayerOpsPackageRequest(
  val payerSchemeId: UUID? = null,
  val packageCode: String? = null,
  val packageName: String? = null,
  val ceilingAmountInr: BigDecimal? = null,
  val packageRateInr: BigDecimal? = null,
  val preauthRequired: Boolean? = null,
)

data class PayerOpsPreauthDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val payerSchemeId: UUID?,
  val packageId: UUID?,
  val diagnosis: String?,
  val estimatedCostInr: BigDecimal,
  val status: String,
  val referenceNo: String?,
  val submittedAt: Instant?,
  val decidedAt: Instant?,
  val approvedAmountInr: BigDecimal?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PayerOpsPreauthRequest) =
      PayerOpsPreauthDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        payerSchemeId = entity.payerSchemeId,
        packageId = entity.packageId,
        diagnosis = entity.diagnosis,
        estimatedCostInr = entity.estimatedCostInr,
        status = entity.status,
        referenceNo = entity.referenceNo,
        submittedAt = entity.submittedAt,
        decidedAt = entity.decidedAt,
        approvedAmountInr = entity.approvedAmountInr,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PayerOpsPreauthRequest(
  val patientId: UUID? = null,
  val payerSchemeId: UUID? = null,
  val packageId: UUID? = null,
  val diagnosis: String? = null,
  val estimatedCostInr: BigDecimal? = null,
)

data class PayerOpsPreauthStatusRequest(
  val status: String? = null,
  val approvedAmountInr: BigDecimal? = null,
  val referenceNo: String? = null,
)

data class PayerOpsClaimDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID,
  val payerSchemeId: UUID?,
  val preauthId: UUID?,
  val claimNo: String?,
  val claimedAmountInr: BigDecimal,
  val status: String,
  val submittedAt: Instant?,
  val settledAmountInr: BigDecimal?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PayerOpsClaimSubmission) =
      PayerOpsClaimDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        payerSchemeId = entity.payerSchemeId,
        preauthId = entity.preauthId,
        claimNo = entity.claimNo,
        claimedAmountInr = entity.claimedAmountInr,
        status = entity.status,
        submittedAt = entity.submittedAt,
        settledAmountInr = entity.settledAmountInr,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PayerOpsClaimRequest(
  val patientId: UUID? = null,
  val payerSchemeId: UUID? = null,
  val preauthId: UUID? = null,
  val claimNo: String? = null,
  val claimedAmountInr: BigDecimal? = null,
)

data class PayerOpsClaimStatusRequest(
  val status: String? = null,
  val settledAmountInr: BigDecimal? = null,
  val claimNo: String? = null,
)

data class PayerOpsDenialDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val claimId: UUID?,
  val denialCode: String,
  val denialReason: String?,
  val deniedAmountInr: BigDecimal,
  val status: String,
  val appealNotes: String?,
  val resolvedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PayerOpsDenialRecord) =
      PayerOpsDenialDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        claimId = entity.claimId,
        denialCode = entity.denialCode,
        denialReason = entity.denialReason,
        deniedAmountInr = entity.deniedAmountInr,
        status = entity.status,
        appealNotes = entity.appealNotes,
        resolvedAt = entity.resolvedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PayerOpsDenialRequest(
  val claimId: UUID? = null,
  val denialCode: String? = null,
  val denialReason: String? = null,
  val deniedAmountInr: BigDecimal? = null,
)

data class PayerOpsDenialStatusRequest(
  val status: String? = null,
  val appealNotes: String? = null,
)

data class PayerOpsSettlementDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val claimId: UUID?,
  val settlementRef: String?,
  val settledAmountInr: BigDecimal,
  val tdsInr: BigDecimal,
  val status: String,
  val settledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PayerOpsSettlementRecord) =
      PayerOpsSettlementDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        claimId = entity.claimId,
        settlementRef = entity.settlementRef,
        settledAmountInr = entity.settledAmountInr,
        tdsInr = entity.tdsInr,
        status = entity.status,
        settledAt = entity.settledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PayerOpsSettlementRequest(
  val claimId: UUID? = null,
  val settlementRef: String? = null,
  val settledAmountInr: BigDecimal? = null,
  val tdsInr: BigDecimal? = null,
)

data class PayerOpsSettlementStatusRequest(
  val status: String? = null,
  val settledAmountInr: BigDecimal? = null,
  val tdsInr: BigDecimal? = null,
  val settlementRef: String? = null,
)

data class PayerOpsPriceEstimateDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val packageId: UUID?,
  val estimateAmountInr: BigDecimal,
  val validUntil: LocalDate?,
  val status: String,
  val notes: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: PayerOpsPriceEstimate) =
      PayerOpsPriceEstimateDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        packageId = entity.packageId,
        estimateAmountInr = entity.estimateAmountInr,
        validUntil = entity.validUntil,
        status = entity.status,
        notes = entity.notes,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class PayerOpsPriceEstimateRequest(
  val patientId: UUID? = null,
  val packageId: UUID? = null,
  val estimateAmountInr: BigDecimal? = null,
  val validUntil: LocalDate? = null,
  val notes: String? = null,
)

data class PayerOpsPriceEstimateStatusRequest(
  val status: String? = null,
)
