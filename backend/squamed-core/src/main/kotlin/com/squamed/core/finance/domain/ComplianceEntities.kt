package com.squamed.core.finance.domain

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// M19: accounting integration export record (Tally / Zoho / SAP).
@Entity
@Table(name = "accounting_export", schema = "finance")
class AccountingExport(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "provider", nullable = false, length = 20)
  var provider: String,
  @Column(name = "period", nullable = false, length = 7)
  var period: String,
  @Column(name = "format", nullable = false, length = 20)
  var format: String = "JSON",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "GENERATED",
  @Column(name = "record_count", nullable = false)
  var recordCount: Int = 0,
  @Column(name = "total_debit_qar", nullable = false, precision = 14, scale = 2)
  var totalDebitInr: BigDecimal = BigDecimal.ZERO,
  @Column(name = "total_credit_qar", nullable = false, precision = 14, scale = 2)
  var totalCreditInr: BigDecimal = BigDecimal.ZERO,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "payload", columnDefinition = "jsonb", nullable = false)
  var payload: JsonNode,
  @Column(name = "generated_by")
  var generatedBy: UUID? = null,
  @Column(name = "generated_at", nullable = false)
  var generatedAt: Instant = Instant.now(),
  @Column(name = "exported_at")
  var exportedAt: Instant? = null,
  @Column(name = "submission_mode", length = 20)
  var submissionMode: String? = null,
  @Column(name = "external_reference", length = 120)
  var externalReference: String? = null,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "response_payload", columnDefinition = "jsonb")
  var responsePayload: JsonNode? = null,
  @Column(name = "error_message", length = 400)
  var errorMessage: String? = null,
  @Column(name = "attempted_at")
  var attemptedAt: Instant? = null,
) : BaseEntity()

// M19/H4: TDS deduction record.
@Entity
@Table(name = "tds_record", schema = "finance")
class TdsRecord(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "section", nullable = false, length = 20)
  var section: String,
  @Column(name = "deductee_name", nullable = false, length = 200)
  var deducteeName: String,
  @Column(name = "deductee_pan", length = 20)
  var deducteePan: String? = null,
  @Column(name = "deductee_type", nullable = false, length = 20)
  var deducteeType: String = "VENDOR",
  @Column(name = "gross_amount_qar", nullable = false, precision = 14, scale = 2)
  var grossAmountInr: BigDecimal,
  @Column(name = "rate_pct", nullable = false, precision = 5, scale = 2)
  var ratePct: BigDecimal = BigDecimal.ZERO,
  @Column(name = "tds_amount_qar", nullable = false, precision = 14, scale = 2)
  var tdsAmountInr: BigDecimal,
  @Column(name = "period", nullable = false, length = 7)
  var period: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "RECORDED",
  @Column(name = "challan_no", length = 60)
  var challanNo: String? = null,
  @Column(name = "deposited_on")
  var depositedOn: LocalDate? = null,
  @Column(name = "ap_invoice_id")
  var apInvoiceId: UUID? = null,
  @Column(name = "notes", length = 400)
  var notes: String? = null,
) : BaseEntity()
