package com.squamed.core.finext.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "gl_line", schema = "finext")
class FinExtGlLine(
  hospitalId: UUID,
  @Column(name = "journal_id")
  var journalId: UUID? = null,
  @Column(name = "account_code", nullable = false, length = 40)
  var accountCode: String,
  @Column(name = "debit_inr", nullable = false, precision = 14, scale = 2)
  var debitInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "credit_inr", nullable = false, precision = 14, scale = 2)
  var creditInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "narration", columnDefinition = "text")
  var narration: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "POSTED",
  @Column(name = "posted_at")
  var postedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "cost_center", schema = "finext")
class FinExtCostCenter(
  hospitalId: UUID,
  @Column(name = "cost_center_code", nullable = false, length = 60)
  var costCenterCode: String,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "department", length = 120)
  var department: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "budget_variance", schema = "finext")
class FinExtBudgetVariance(
  hospitalId: UUID,
  @Column(name = "cost_center_code", nullable = false, length = 60)
  var costCenterCode: String,
  @Column(name = "period", nullable = false, length = 20)
  var period: String,
  @Column(name = "budget_inr", nullable = false, precision = 14, scale = 2)
  var budgetInr: BigDecimal,
  @Column(name = "actual_inr", nullable = false, precision = 14, scale = 2)
  var actualInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "variance_inr", nullable = false, precision = 14, scale = 2)
  var varianceInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OPEN",
  @Column(name = "reviewed_by")
  var reviewedBy: UUID? = null,
  @Column(name = "reviewed_at")
  var reviewedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "depreciation_entry", schema = "finext")
class FinExtDepreciationEntry(
  hospitalId: UUID,
  @Column(name = "asset_code", nullable = false, length = 60)
  var assetCode: String,
  @Column(name = "period", nullable = false, length = 20)
  var period: String,
  @Column(name = "opening_inr", nullable = false, precision = 14, scale = 2)
  var openingInr: BigDecimal,
  @Column(name = "depreciation_inr", nullable = false, precision = 14, scale = 2)
  var depreciationInr: BigDecimal,
  @Column(name = "closing_inr", nullable = false, precision = 14, scale = 2)
  var closingInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "posted_by")
  var postedBy: UUID? = null,
  @Column(name = "posted_at")
  var postedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "bank_statement_line", schema = "finext")
class FinExtBankStatementLine(
  hospitalId: UUID,
  @Column(name = "bank_account", nullable = false, length = 120)
  var bankAccount: String,
  @Column(name = "txn_date", nullable = false)
  var txnDate: LocalDate,
  @Column(name = "amount_inr", nullable = false, precision = 14, scale = 2)
  var amountInr: BigDecimal,
  @Column(name = "reference_ref", length = 120)
  var referenceRef: String? = null,
  @Column(name = "match_status", nullable = false, length = 20)
  var matchStatus: String = "UNMATCHED",
  @Column(name = "matched_by")
  var matchedBy: UUID? = null,
  @Column(name = "matched_at")
  var matchedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "tax_filing", schema = "finext")
class FinExtTaxFiling(
  hospitalId: UUID,
  @Column(name = "filing_type", nullable = false, length = 10)
  var filingType: String,
  @Column(name = "period", nullable = false, length = 20)
  var period: String,
  @Column(name = "tax_inr", nullable = false, precision = 14, scale = 2)
  var taxInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "filed_at")
  var filedAt: Instant? = null,
  @Column(name = "reference_no", length = 120)
  var referenceNo: String? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "tds_return", schema = "finext")
class FinExtTdsReturn(
  hospitalId: UUID,
  @Column(name = "quarter", nullable = false, length = 20)
  var quarter: String,
  @Column(name = "deductee_count", nullable = false)
  var deducteeCount: Int = 0,
  @Column(name = "tds_inr", nullable = false, precision = 14, scale = 2)
  var tdsInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "filed_at")
  var filedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "mis_pack", schema = "finext")
class FinExtMisPack(
  hospitalId: UUID,
  @Column(name = "period", nullable = false, length = 20)
  var period: String,
  @Column(name = "pack_json", columnDefinition = "text")
  var packJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
  @Column(name = "published_by")
  var publishedBy: UUID? = null,
  @Column(name = "published_at")
  var publishedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)
