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
