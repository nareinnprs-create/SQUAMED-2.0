package com.squamed.core.findepth.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "gl_account", schema = "findepth")
class FinDepthGlAccount(
  hospitalId: UUID,
  @Column(name = "account_code", nullable = false, length = 40)
  var accountCode: String,
  @Column(name = "account_name", nullable = false, length = 160)
  var accountName: String,
  @Column(name = "account_type", nullable = false, length = 20)
  var accountType: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "gl_journal", schema = "findepth")
class FinDepthGlJournal(
  hospitalId: UUID,
  @Column(name = "journal_no", nullable = false, length = 60)
  var journalNo: String,
  @Column(name = "journal_date", nullable = false)
  var journalDate: LocalDate,
  @Column(name = "narration", columnDefinition = "text")
  var narration: String? = null,
  @Column(name = "total_debit_inr", nullable = false, precision = 14, scale = 2)
  var totalDebitInr: BigDecimal,
  @Column(name = "total_credit_inr", nullable = false, precision = 14, scale = 2)
  var totalCreditInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "posted_by")
  var postedBy: UUID? = null,
  @Column(name = "posted_at")
  var postedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ap_invoice", schema = "findepth")
class FinDepthApInvoice(
  hospitalId: UUID,
  @Column(name = "vendor_name", nullable = false, length = 160)
  var vendorName: String,
  @Column(name = "invoice_no", nullable = false, length = 60)
  var invoiceNo: String,
  @Column(name = "invoice_date", nullable = false)
  var invoiceDate: LocalDate,
  @Column(name = "amount_inr", nullable = false, precision = 14, scale = 2)
  var amountInr: BigDecimal,
  @Column(name = "gst_inr", nullable = false, precision = 14, scale = 2)
  var gstInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "paid_at")
  var paidAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "ar_invoice", schema = "findepth")
class FinDepthArInvoice(
  hospitalId: UUID,
  @Column(name = "customer_name", nullable = false, length = 160)
  var customerName: String,
  @Column(name = "invoice_no", nullable = false, length = 60)
  var invoiceNo: String,
  @Column(name = "invoice_date", nullable = false)
  var invoiceDate: LocalDate,
  @Column(name = "amount_inr", nullable = false, precision = 14, scale = 2)
  var amountInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "received_at")
  var receivedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "budget_line", schema = "findepth")
class FinDepthBudgetLine(
  hospitalId: UUID,
  @Column(name = "cost_center", nullable = false, length = 120)
  var costCenter: String,
  @Column(name = "period", nullable = false, length = 20)
  var period: String,
  @Column(name = "budget_inr", nullable = false, precision = 14, scale = 2)
  var budgetInr: BigDecimal,
  @Column(name = "actual_inr", nullable = false, precision = 14, scale = 2)
  var actualInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "fixed_asset", schema = "findepth")
class FinDepthFixedAsset(
  hospitalId: UUID,
  @Column(name = "asset_code", nullable = false, length = 60)
  var assetCode: String,
  @Column(name = "asset_name", nullable = false, length = 160)
  var assetName: String,
  @Column(name = "category", length = 80)
  var category: String? = null,
  @Column(name = "purchase_date", nullable = false)
  var purchaseDate: LocalDate,
  @Column(name = "cost_inr", nullable = false, precision = 14, scale = 2)
  var costInr: BigDecimal,
  @Column(name = "depreciation_inr", nullable = false, precision = 14, scale = 2)
  var depreciationInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "bank_reconciliation", schema = "findepth")
class FinDepthBankReconciliation(
  hospitalId: UUID,
  @Column(name = "bank_account", nullable = false, length = 120)
  var bankAccount: String,
  @Column(name = "period", nullable = false, length = 20)
  var period: String,
  @Column(name = "bank_balance_inr", nullable = false, precision = 14, scale = 2)
  var bankBalanceInr: BigDecimal,
  @Column(name = "book_balance_inr", nullable = false, precision = 14, scale = 2)
  var bookBalanceInr: BigDecimal,
  @Column(name = "variance_inr", nullable = false, precision = 14, scale = 2)
  var varianceInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "reconciled_by")
  var reconciledBy: UUID? = null,
  @Column(name = "reconciled_at")
  var reconciledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "period_close", schema = "findepth")
class FinDepthPeriodClose(
  hospitalId: UUID,
  @Column(name = "period", nullable = false, length = 20)
  var period: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "closed_by")
  var closedBy: UUID? = null,
  @Column(name = "closed_at")
  var closedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "mis_report", schema = "findepth")
class FinDepthMisReport(
  hospitalId: UUID,
  @Column(name = "report_code", nullable = false, length = 60)
  var reportCode: String,
  @Column(name = "period", nullable = false, length = 20)
  var period: String,
  @Column(name = "payload", columnDefinition = "text")
  var payload: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "published_at")
  var publishedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
