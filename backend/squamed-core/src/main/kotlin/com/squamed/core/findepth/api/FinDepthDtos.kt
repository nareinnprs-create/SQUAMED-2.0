package com.squamed.core.findepth.api

import com.squamed.core.findepth.domain.FinDepthApInvoice
import com.squamed.core.findepth.domain.FinDepthArInvoice
import com.squamed.core.findepth.domain.FinDepthBankReconciliation
import com.squamed.core.findepth.domain.FinDepthBudgetLine
import com.squamed.core.findepth.domain.FinDepthFixedAsset
import com.squamed.core.findepth.domain.FinDepthGlAccount
import com.squamed.core.findepth.domain.FinDepthGlJournal
import com.squamed.core.findepth.domain.FinDepthMisReport
import com.squamed.core.findepth.domain.FinDepthPeriodClose
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class FinDepthGlAccountDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val accountCode: String,
  val accountName: String,
  val accountType: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FinDepthGlAccount) =
      FinDepthGlAccountDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        accountCode = entity.accountCode,
        accountName = entity.accountName,
        accountType = entity.accountType,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FinDepthGlAccountRequest(
  val accountCode: String? = null,
  val accountName: String? = null,
  val accountType: String? = null,
)

data class FinDepthGlAccountStatusRequest(
  val status: String? = null,
)

data class FinDepthGlJournalDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val journalNo: String,
  val journalDate: LocalDate,
  val narration: String?,
  val totalDebitInr: BigDecimal,
  val totalCreditInr: BigDecimal,
  val status: String,
  val postedBy: UUID?,
  val postedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FinDepthGlJournal) =
      FinDepthGlJournalDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        journalNo = entity.journalNo,
        journalDate = entity.journalDate,
        narration = entity.narration,
        totalDebitInr = entity.totalDebitInr,
        totalCreditInr = entity.totalCreditInr,
        status = entity.status,
        postedBy = entity.postedBy,
        postedAt = entity.postedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FinDepthGlJournalRequest(
  val journalNo: String? = null,
  val journalDate: LocalDate? = null,
  val narration: String? = null,
  val totalDebitInr: BigDecimal? = null,
  val totalCreditInr: BigDecimal? = null,
)

data class FinDepthGlJournalStatusRequest(
  val status: String? = null,
  val postedBy: UUID? = null,
)

data class FinDepthApInvoiceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val vendorName: String,
  val invoiceNo: String,
  val invoiceDate: LocalDate,
  val amountInr: BigDecimal,
  val gstInr: BigDecimal,
  val status: String,
  val paidAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FinDepthApInvoice) =
      FinDepthApInvoiceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        vendorName = entity.vendorName,
        invoiceNo = entity.invoiceNo,
        invoiceDate = entity.invoiceDate,
        amountInr = entity.amountInr,
        gstInr = entity.gstInr,
        status = entity.status,
        paidAt = entity.paidAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FinDepthApInvoiceRequest(
  val vendorName: String? = null,
  val invoiceNo: String? = null,
  val invoiceDate: LocalDate? = null,
  val amountInr: BigDecimal? = null,
  val gstInr: BigDecimal? = null,
)

data class FinDepthApInvoiceStatusRequest(
  val status: String? = null,
  val paidAt: Instant? = null,
)

data class FinDepthArInvoiceDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val customerName: String,
  val invoiceNo: String,
  val invoiceDate: LocalDate,
  val amountInr: BigDecimal,
  val status: String,
  val receivedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FinDepthArInvoice) =
      FinDepthArInvoiceDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        customerName = entity.customerName,
        invoiceNo = entity.invoiceNo,
        invoiceDate = entity.invoiceDate,
        amountInr = entity.amountInr,
        status = entity.status,
        receivedAt = entity.receivedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FinDepthArInvoiceRequest(
  val customerName: String? = null,
  val invoiceNo: String? = null,
  val invoiceDate: LocalDate? = null,
  val amountInr: BigDecimal? = null,
)

data class FinDepthArInvoiceStatusRequest(
  val status: String? = null,
  val receivedAt: Instant? = null,
)

data class FinDepthBudgetLineDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val costCenter: String,
  val period: String,
  val budgetInr: BigDecimal,
  val actualInr: BigDecimal,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FinDepthBudgetLine) =
      FinDepthBudgetLineDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        costCenter = entity.costCenter,
        period = entity.period,
        budgetInr = entity.budgetInr,
        actualInr = entity.actualInr,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FinDepthBudgetLineRequest(
  val costCenter: String? = null,
  val period: String? = null,
  val budgetInr: BigDecimal? = null,
  val actualInr: BigDecimal? = null,
)

data class FinDepthBudgetLineStatusRequest(
  val status: String? = null,
)

data class FinDepthFixedAssetDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val assetCode: String,
  val assetName: String,
  val category: String?,
  val purchaseDate: LocalDate,
  val costInr: BigDecimal,
  val depreciationInr: BigDecimal,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FinDepthFixedAsset) =
      FinDepthFixedAssetDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        assetCode = entity.assetCode,
        assetName = entity.assetName,
        category = entity.category,
        purchaseDate = entity.purchaseDate,
        costInr = entity.costInr,
        depreciationInr = entity.depreciationInr,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FinDepthFixedAssetRequest(
  val assetCode: String? = null,
  val assetName: String? = null,
  val category: String? = null,
  val purchaseDate: LocalDate? = null,
  val costInr: BigDecimal? = null,
  val depreciationInr: BigDecimal? = null,
)

data class FinDepthFixedAssetStatusRequest(
  val status: String? = null,
)

data class FinDepthBankReconDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val bankAccount: String,
  val period: String,
  val bankBalanceInr: BigDecimal,
  val bookBalanceInr: BigDecimal,
  val varianceInr: BigDecimal,
  val status: String,
  val reconciledBy: UUID?,
  val reconciledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FinDepthBankReconciliation) =
      FinDepthBankReconDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        bankAccount = entity.bankAccount,
        period = entity.period,
        bankBalanceInr = entity.bankBalanceInr,
        bookBalanceInr = entity.bookBalanceInr,
        varianceInr = entity.varianceInr,
        status = entity.status,
        reconciledBy = entity.reconciledBy,
        reconciledAt = entity.reconciledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FinDepthBankReconRequest(
  val bankAccount: String? = null,
  val period: String? = null,
  val bankBalanceInr: BigDecimal? = null,
  val bookBalanceInr: BigDecimal? = null,
)

data class FinDepthBankReconStatusRequest(
  val status: String? = null,
  val reconciledBy: UUID? = null,
)

data class FinDepthPeriodCloseDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val period: String,
  val status: String,
  val closedBy: UUID?,
  val closedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FinDepthPeriodClose) =
      FinDepthPeriodCloseDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        period = entity.period,
        status = entity.status,
        closedBy = entity.closedBy,
        closedAt = entity.closedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FinDepthPeriodCloseRequest(
  val period: String? = null,
)

data class FinDepthPeriodCloseStatusRequest(
  val status: String? = null,
  val closedBy: UUID? = null,
)

data class FinDepthMisReportDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val reportCode: String,
  val period: String,
  val payload: String?,
  val status: String,
  val publishedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: FinDepthMisReport) =
      FinDepthMisReportDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        reportCode = entity.reportCode,
        period = entity.period,
        payload = entity.payload,
        status = entity.status,
        publishedAt = entity.publishedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class FinDepthMisReportRequest(
  val reportCode: String? = null,
  val period: String? = null,
  val payload: String? = null,
)

data class FinDepthMisReportStatusRequest(
  val status: String? = null,
  val publishedAt: Instant? = null,
)
