package com.squamed.core.finance.api

import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

data class AccountingExportRequest(
  val hospitalId: UUID? = null,
  val provider: String,
  val period: String,
  val format: String? = null,
)

data class TdsRecordRequest(
  val hospitalId: UUID? = null,
  val section: String,
  val deducteeName: String,
  val deducteePan: String? = null,
  val deducteeType: String? = "VENDOR",
  val grossAmountInr: BigDecimal,
  val ratePct: BigDecimal = BigDecimal.ZERO,
  val tdsAmountInr: BigDecimal? = null,
  val period: String,
  val apInvoiceId: UUID? = null,
  val notes: String? = null,
)

data class TdsDepositRequest(
  val challanNo: String,
  val depositedOn: LocalDate? = null,
)

data class BankMatchRequest(
  val entryId: UUID,
)

data class BankStatementImportLineRequest(
  val statementDate: LocalDate,
  val amountInr: BigDecimal,
  val reference: String? = null,
)

data class BankStatementImportRequest(
  val importBatch: String? = null,
  val lines: List<BankStatementImportLineRequest> = emptyList(),
)

data class AdapterConfigRequest(
  val hospitalId: UUID? = null,
  val provider: String,
  val mode: String = "SANDBOX",
  val endpointUrl: String? = null,
  val clientId: String? = null,
  val companyCode: String? = null,
  val enabled: Boolean = true,
  val notes: String? = null,
)

data class AdapterPushRequest(
  val mode: String? = null,
)

data class StatutorySubmitRequest(
  val hospitalId: UUID? = null,
  val submissionType: String,
  val referenceType: String? = null,
  val referenceId: UUID? = null,
  val period: String? = null,
  val mode: String? = null,
  val payload: Map<String, Any?>? = null,
)

data class AssetDisposeRequest(
  val disposalDate: LocalDate,
  val proceedsInr: BigDecimal = BigDecimal.ZERO,
  val note: String? = null,
)
