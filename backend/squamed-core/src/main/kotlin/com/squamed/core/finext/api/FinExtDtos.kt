package com.squamed.core.finext.api

import com.squamed.core.finext.domain.FinExtBankStatementLine
import com.squamed.core.finext.domain.FinExtBudgetVariance
import com.squamed.core.finext.domain.FinExtCostCenter
import com.squamed.core.finext.domain.FinExtDepreciationEntry
import com.squamed.core.finext.domain.FinExtGlLine
import com.squamed.core.finext.domain.FinExtMisPack
import com.squamed.core.finext.domain.FinExtTaxFiling
import com.squamed.core.finext.domain.FinExtTdsReturn
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class FinExtGlLineDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val journalId: UUID?,
  val accountCode: String,
  val debitInr: BigDecimal,
  val creditInr: BigDecimal,
  val narration: String?,
  val status: String,
  val postedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FinExtGlLine) =
      FinExtGlLineDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        journalId = entity.journalId,
        accountCode = entity.accountCode,
        debitInr = entity.debitInr,
        creditInr = entity.creditInr,
        narration = entity.narration,
        status = entity.status,
        postedAt = entity.postedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FinExtGlLineRequest(
  val journalId: UUID? = null,
  val accountCode: String? = null,
  val debitInr: BigDecimal? = null,
  val creditInr: BigDecimal? = null,
  val narration: String? = null,
)

data class FinExtGlLineStatusRequest(
  val status: String? = null,
)

data class FinExtCostCenterDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val costCenterCode: String,
  val name: String,
  val department: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FinExtCostCenter) =
      FinExtCostCenterDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        costCenterCode = entity.costCenterCode,
        name = entity.name,
        department = entity.department,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FinExtCostCenterRequest(
  val costCenterCode: String? = null,
  val name: String? = null,
  val department: String? = null,
)

data class FinExtCostCenterStatusRequest(
  val status: String? = null,
)

data class FinExtBudgetVarianceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val costCenterCode: String,
  val period: String,
  val budgetInr: BigDecimal,
  val actualInr: BigDecimal,
  val varianceInr: BigDecimal,
  val status: String,
  val reviewedBy: UUID?,
  val reviewedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FinExtBudgetVariance) =
      FinExtBudgetVarianceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        costCenterCode = entity.costCenterCode,
        period = entity.period,
        budgetInr = entity.budgetInr,
        actualInr = entity.actualInr,
        varianceInr = entity.varianceInr,
        status = entity.status,
        reviewedBy = entity.reviewedBy,
        reviewedAt = entity.reviewedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FinExtBudgetVarianceRequest(
  val costCenterCode: String? = null,
  val period: String? = null,
  val budgetInr: BigDecimal? = null,
  val actualInr: BigDecimal? = null,
)

data class FinExtBudgetVarianceStatusRequest(
  val status: String? = null,
)

data class FinExtDepreciationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val assetCode: String,
  val period: String,
  val openingInr: BigDecimal,
  val depreciationInr: BigDecimal,
  val closingInr: BigDecimal,
  val status: String,
  val postedBy: UUID?,
  val postedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FinExtDepreciationEntry) =
      FinExtDepreciationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        assetCode = entity.assetCode,
        period = entity.period,
        openingInr = entity.openingInr,
        depreciationInr = entity.depreciationInr,
        closingInr = entity.closingInr,
        status = entity.status,
        postedBy = entity.postedBy,
        postedAt = entity.postedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FinExtDepreciationRequest(
  val assetCode: String? = null,
  val period: String? = null,
  val openingInr: BigDecimal? = null,
  val depreciationInr: BigDecimal? = null,
  val closingInr: BigDecimal? = null,
)

data class FinExtDepreciationStatusRequest(
  val status: String? = null,
)

data class FinExtBankLineDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val bankAccount: String,
  val txnDate: LocalDate,
  val amountInr: BigDecimal,
  val referenceRef: String?,
  val matchStatus: String,
  val matchedBy: UUID?,
  val matchedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FinExtBankStatementLine) =
      FinExtBankLineDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        bankAccount = entity.bankAccount,
        txnDate = entity.txnDate,
        amountInr = entity.amountInr,
        referenceRef = entity.referenceRef,
        matchStatus = entity.matchStatus,
        matchedBy = entity.matchedBy,
        matchedAt = entity.matchedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FinExtBankLineRequest(
  val bankAccount: String? = null,
  val txnDate: LocalDate? = null,
  val amountInr: BigDecimal? = null,
  val referenceRef: String? = null,
)

data class FinExtBankLineStatusRequest(
  val status: String? = null,
)

data class FinExtTaxFilingDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val filingType: String,
  val period: String,
  val taxInr: BigDecimal,
  val status: String,
  val filedAt: Instant?,
  val referenceNo: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FinExtTaxFiling) =
      FinExtTaxFilingDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        filingType = entity.filingType,
        period = entity.period,
        taxInr = entity.taxInr,
        status = entity.status,
        filedAt = entity.filedAt,
        referenceNo = entity.referenceNo,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FinExtTaxFilingRequest(
  val filingType: String? = null,
  val period: String? = null,
  val taxInr: BigDecimal? = null,
)

data class FinExtTaxFilingStatusRequest(
  val status: String? = null,
  val referenceNo: String? = null,
)

data class FinExtTdsReturnDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val quarter: String,
  val deducteeCount: Int,
  val tdsInr: BigDecimal,
  val status: String,
  val filedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FinExtTdsReturn) =
      FinExtTdsReturnDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        quarter = entity.quarter,
        deducteeCount = entity.deducteeCount,
        tdsInr = entity.tdsInr,
        status = entity.status,
        filedAt = entity.filedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FinExtTdsReturnRequest(
  val quarter: String? = null,
  val deducteeCount: Int? = null,
  val tdsInr: BigDecimal? = null,
)

data class FinExtTdsReturnStatusRequest(
  val status: String? = null,
)

data class FinExtMisPackDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val period: String,
  val packJson: String?,
  val status: String,
  val publishedBy: UUID?,
  val publishedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FinExtMisPack) =
      FinExtMisPackDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        period = entity.period,
        packJson = entity.packJson,
        status = entity.status,
        publishedBy = entity.publishedBy,
        publishedAt = entity.publishedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FinExtMisPackRequest(
  val period: String? = null,
  val packJson: String? = null,
)

data class FinExtMisPackStatusRequest(
  val status: String? = null,
  val packJson: String? = null,
)
