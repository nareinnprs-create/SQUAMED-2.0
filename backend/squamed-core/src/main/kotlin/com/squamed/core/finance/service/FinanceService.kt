package com.squamed.core.finance.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.billing.repository.HospitalTaxProfileRepository
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.billing.repository.PaymentRepository
import com.squamed.core.billing.repository.RefundRepository
import com.squamed.core.billing.repository.TaxLineRepository
import com.squamed.core.common.time.Periods
import com.squamed.core.finance.domain.ApInvoice
import com.squamed.core.finance.domain.ApPayment
import com.squamed.core.finance.domain.BankAccount
import com.squamed.core.finance.domain.BankStatementLine
import com.squamed.core.finance.domain.Budget
import com.squamed.core.finance.domain.CostCentre
import com.squamed.core.finance.domain.DepreciationRun
import com.squamed.core.finance.domain.FixedAsset
import com.squamed.core.finance.domain.GlAccount
import com.squamed.core.finance.domain.GstReturn
import com.squamed.core.finance.domain.JournalEntry
import com.squamed.core.finance.domain.JournalLine
import com.squamed.core.finance.domain.PeriodClose
import com.squamed.core.finance.repository.ApInvoiceRepository
import com.squamed.core.finance.repository.ApPaymentRepository
import com.squamed.core.finance.repository.BankAccountRepository
import com.squamed.core.finance.repository.BankStatementLineRepository
import com.squamed.core.finance.repository.BudgetRepository
import com.squamed.core.finance.repository.CostCentreRepository
import com.squamed.core.finance.repository.DepreciationRunRepository
import com.squamed.core.finance.repository.FixedAssetRepository
import com.squamed.core.finance.repository.GlAccountRepository
import com.squamed.core.finance.repository.GstReturnRepository
import com.squamed.core.finance.repository.JournalEntryRepository
import com.squamed.core.finance.repository.JournalLineRepository
import com.squamed.core.finance.repository.PeriodCloseRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.UUID

data class JournalLineInput(
  val accountCode: String,
  val debit: BigDecimal,
  val credit: BigDecimal,
  val costCentre: String? = null,
  val description: String? = null,
)

@Service
class FinanceService(
  private val accountRepository: GlAccountRepository,
  private val costCentreRepository: CostCentreRepository,
  private val entryRepository: JournalEntryRepository,
  private val hospitalRepository: com.squamed.core.hospitalconfig.repository.HospitalRepository,
  private val lineRepository: JournalLineRepository,
  private val apInvoiceRepository: ApInvoiceRepository,
  private val apPaymentRepository: ApPaymentRepository,
  private val bankAccountRepository: BankAccountRepository,
  private val statementLineRepository: BankStatementLineRepository,
  private val assetRepository: FixedAssetRepository,
  private val depreciationRepository: DepreciationRunRepository,
  private val budgetRepository: BudgetRepository,
  private val closeRepository: PeriodCloseRepository,
  private val gstRepository: GstReturnRepository,
  private val invoiceRepository: InvoiceRepository,
  private val paymentRepository: PaymentRepository,
  private val refundRepository: RefundRepository,
  private val taxLineRepository: TaxLineRepository,
  private val taxProfileRepository: HospitalTaxProfileRepository,
  private val objectMapper: ObjectMapper,
) {
  companion object {
    const val AR = "1100"
    const val CASH = "1000"
    const val AP = "2000"
    const val GST = "2100"
    const val REVENUE = "4000"
    const val SUPPLIES = "5100"
    const val DEPRECIATION = "5200"
    const val ACCUM_DEPRECIATION = "1590"

    private val CHART =
      listOf(
        Triple(CASH, "Cash & bank", "ASSET"),
        Triple(AR, "Accounts receivable", "ASSET"),
        Triple("1200", "Inventory", "ASSET"),
        Triple("1500", "Fixed assets", "ASSET"),
        Triple(ACCUM_DEPRECIATION, "Accumulated depreciation", "ASSET"),
        Triple(AP, "Accounts payable", "LIABILITY"),
        Triple(GST, "GST payable", "LIABILITY"),
        Triple("3000", "Equity", "EQUITY"),
        Triple(REVENUE, "Patient revenue", "REVENUE"),
        Triple("5000", "Salaries", "EXPENSE"),
        Triple(SUPPLIES, "Supplies", "EXPENSE"),
        Triple(DEPRECIATION, "Depreciation", "EXPENSE"),
        Triple("5300", "Other operating expense", "EXPENSE"),
      )

    private val PERIOD = Regex("^\\d{4}-(0[1-9]|1[0-2])$")
    private val MONEY = BigDecimal("0.01")
  }

  // -- chart / masters ------------------------------------------------------

  @Transactional
  fun ensureChart(hospitalId: UUID): List<GlAccount> {
    val existing = accountRepository.findByHospitalIdOrderByCodeAsc(hospitalId)
    if (existing.isNotEmpty()) return existing
    return CHART
      .map { (code, name, type) ->
        accountRepository.save(GlAccount(hospitalId = hospitalId, code = code, name = name, type = type))
      }.sortedBy { it.code }
  }

  @Transactional(readOnly = true)
  fun accounts(hospitalId: UUID): List<GlAccount> = accountRepository.findByHospitalIdOrderByCodeAsc(hospitalId)

  @Transactional
  fun createCostCentre(
    hospitalId: UUID,
    code: String,
    name: String,
    actorId: UUID?,
  ): CostCentre {
    if (code.isBlank() || name.isBlank()) throw IllegalArgumentException("COST_CENTRE_FIELDS_REQUIRED")
    if (costCentreRepository.findByHospitalIdAndCode(hospitalId, code.trim().uppercase()) != null) {
      throw IllegalArgumentException("COST_CENTRE_EXISTS")
    }
    return costCentreRepository.save(
      CostCentre(hospitalId = hospitalId, code = code.trim().uppercase(), name = name.trim()).also { it.createdBy = actorId },
    )
  }

  @Transactional(readOnly = true)
  fun costCentres(hospitalId: UUID): List<CostCentre> = costCentreRepository.findByHospitalIdOrderByCodeAsc(hospitalId)

  // -- journal posting ------------------------------------------------------

  @Transactional
  fun postJournal(
    hospitalId: UUID,
    entryDate: LocalDate,
    sourceType: String,
    sourceId: UUID,
    description: String,
    lines: List<JournalLineInput>,
    actorId: UUID?,
  ): JournalEntry? {
    if (entryRepository.findByHospitalIdAndSourceTypeAndSourceId(hospitalId, sourceType, sourceId) != null) return null
    if (lines.isEmpty()) throw IllegalArgumentException("JOURNAL_LINES_REQUIRED")
    val debit = lines.fold(BigDecimal.ZERO) { acc, line -> acc + line.debit }
    val credit = lines.fold(BigDecimal.ZERO) { acc, line -> acc + line.credit }
    if (debit.setScale(2, RoundingMode.HALF_UP) != credit.setScale(2, RoundingMode.HALF_UP)) {
      throw IllegalArgumentException("JOURNAL_UNBALANCED")
    }
    val latest = entryRepository.findTopByOrderByEntryNoDesc()
    val next =
      latest
        ?.entryNo
        ?.removePrefix("JE-")
        ?.toIntOrNull()
        ?.plus(1) ?: 1
    val entry =
      entryRepository.save(
        JournalEntry(
          hospitalId = hospitalId,
          entryNo = String.format("JE-%06d", next),
          entryDate = entryDate,
          sourceType = sourceType,
          sourceId = sourceId,
          description = description,
          postedBy = actorId,
          currency = hospitalRepository.findById(hospitalId).map { it.currency }.orElse("INR"),
        ).also { it.createdBy = actorId },
      )
    val entryId = entry.id ?: throw IllegalStateException("JOURNAL_ENTRY_ID_MISSING")
    lines.forEach { line ->
      lineRepository.save(
        JournalLine(
          hospitalId = hospitalId,
          entryId = entryId,
          accountCode = line.accountCode,
          debitInr = line.debit.setScale(2, RoundingMode.HALF_UP),
          creditInr = line.credit.setScale(2, RoundingMode.HALF_UP),
          costCentre = line.costCentre,
          description = line.description,
        ).also { it.createdBy = actorId },
      )
    }
    return entry
  }

  // Pulls the operational billing ledger into double-entry postings, idempotently per source row.
  @Transactional
  fun postOperations(
    hospitalId: UUID,
    period: String,
    actorId: UUID?,
  ): Map<String, Any?> {
    val (start, end) = periodRange(period)
    ensureChart(hospitalId)
    val (fromInstant, toInstant) = Periods.dayWindow(start, end, Periods.zoneOf(zoneOf(hospitalId)))
    var posted = 0

    invoiceRepository
      .findAllForHospital(hospitalId)
      .filter { it.status != "cancelled" && !it.issuedAt.isBefore(fromInstant) && it.issuedAt.isBefore(toInstant) }
      .forEach { invoice ->
        val revenue = invoice.totalInr - invoice.taxInr
        val lines =
          buildList {
            add(JournalLineInput(AR, invoice.totalInr, BigDecimal.ZERO, description = "Invoice ${invoice.invoiceNumber}"))
            add(JournalLineInput(REVENUE, BigDecimal.ZERO, revenue, description = "Invoice ${invoice.invoiceNumber}"))
            if (invoice.taxInr.signum() > 0) {
              add(JournalLineInput(GST, BigDecimal.ZERO, invoice.taxInr, description = "GST ${invoice.invoiceNumber}"))
            }
          }
        if (postJournal(
            hospitalId,
            invoice.issuedAt.atZone(ZoneId.systemDefault()).toLocalDate(),
            "INVOICE",
            checkNotNull(invoice.id),
            "Invoice ${invoice.invoiceNumber}",
            lines,
            actorId,
          ) !=
          null
        ) {
          posted++
        }
      }

    paymentRepository.findAllForPeriod(hospitalId, fromInstant, toInstant).forEach { payment ->
      val lines =
        listOf(
          JournalLineInput(CASH, payment.amountInr, BigDecimal.ZERO, description = "Payment ${payment.reference ?: ""}".trim()),
          JournalLineInput(AR, BigDecimal.ZERO, payment.amountInr, description = "Payment ${payment.reference ?: ""}".trim()),
        )
      if (postJournal(
          hospitalId,
          payment.receivedAt.atZone(ZoneId.systemDefault()).toLocalDate(),
          "PAYMENT",
          checkNotNull(payment.id),
          "Payment ${payment.method}",
          lines,
          actorId,
        ) !=
        null
      ) {
        posted++
      }
    }

    refundRepository
      .findAllForHospital(hospitalId)
      .filter { it.status == "issued" && !it.issuedAt.isBefore(fromInstant) && it.issuedAt.isBefore(toInstant) }
      .forEach { refund ->
        val lines =
          listOf(
            JournalLineInput(AR, refund.amountInr, BigDecimal.ZERO, description = "Refund ${refund.id}"),
            JournalLineInput(CASH, BigDecimal.ZERO, refund.amountInr, description = "Refund ${refund.id}"),
          )
        if (postJournal(
            hospitalId,
            refund.issuedAt.atZone(ZoneId.systemDefault()).toLocalDate(),
            "REFUND",
            checkNotNull(refund.id),
            "Refund",
            lines,
            actorId,
          ) !=
          null
        ) {
          posted++
        }
      }

    apInvoiceRepository
      .findByHospitalIdOrderByInvoiceDateDesc(hospitalId)
      .filter { !it.invoiceDate.isBefore(start) && !it.invoiceDate.isAfter(end) }
      .forEach { invoice ->
        val lines =
          listOf(
            JournalLineInput(SUPPLIES, invoice.amountInr, BigDecimal.ZERO, invoice.costCentre, "AP ${invoice.number}"),
            JournalLineInput(AP, BigDecimal.ZERO, invoice.amountInr, invoice.costCentre, "AP ${invoice.number}"),
          )
        if (postJournal(hospitalId, invoice.invoiceDate, "AP_INVOICE", checkNotNull(invoice.id), "AP invoice ${invoice.number}", lines, actorId) !=
          null
        ) {
          posted++
        }
      }

    apPaymentRepository.findByHospitalIdAndPaidOnBetween(hospitalId, start, end).forEach { payment ->
      val lines =
        listOf(
          JournalLineInput(AP, payment.amountInr, BigDecimal.ZERO, description = "AP payment ${payment.apInvoiceId}"),
          JournalLineInput(CASH, BigDecimal.ZERO, payment.amountInr, description = "AP payment ${payment.apInvoiceId}"),
        )
      if (postJournal(hospitalId, payment.paidOn, "AP_PAYMENT", checkNotNull(payment.id), "AP payment", lines, actorId) != null) posted++
    }

    return mapOf("period" to period, "posted" to posted)
  }

  // -- AP -------------------------------------------------------------------

  @Transactional
  fun createApInvoice(
    hospitalId: UUID,
    vendorName: String,
    number: String,
    invoiceDate: LocalDate,
    dueDate: LocalDate?,
    amount: BigDecimal,
    costCentre: String?,
    actorId: UUID?,
    vendorGstin: String? = null,
    taxableValueInr: BigDecimal = BigDecimal.ZERO,
    taxInr: BigDecimal = BigDecimal.ZERO,
  ): ApInvoice {
    if (vendorName.isBlank() || number.isBlank()) throw IllegalArgumentException("AP_FIELDS_REQUIRED")
    if (amount.signum() <= 0) throw IllegalArgumentException("AP_AMOUNT_INVALID")
    if (taxableValueInr.signum() < 0 || taxInr.signum() < 0) throw IllegalArgumentException("AP_GST_INVALID")
    if (apInvoiceRepository.findByHospitalIdAndNumber(hospitalId, number.trim()) != null) throw IllegalArgumentException("AP_INVOICE_EXISTS")
    val tax = taxInr.setScale(2, RoundingMode.HALF_UP)
    val taxable = if (taxableValueInr.signum() > 0) taxableValueInr.setScale(2, RoundingMode.HALF_UP) else amount.subtract(tax).coerceAtLeast(BigDecimal.ZERO)
    return apInvoiceRepository.save(
      ApInvoice(
        hospitalId = hospitalId,
        vendorName = vendorName.trim(),
        number = number.trim(),
        invoiceDate = invoiceDate,
        dueDate = dueDate,
        amountInr = amount,
        costCentre = costCentre,
        vendorGstin = vendorGstin?.trim()?.ifBlank { null },
        taxableValueInr = taxable,
        taxInr = tax,
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional
  fun payApInvoice(
    id: UUID,
    hospitalId: UUID,
    amount: BigDecimal,
    paidOn: LocalDate,
    method: String,
    actorId: UUID?,
  ): ApInvoice {
    if (amount.signum() <= 0) throw IllegalArgumentException("AP_AMOUNT_INVALID")
    if (method.isBlank()) throw IllegalArgumentException("AP_METHOD_REQUIRED")
    val invoice = apInvoiceRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("AP_INVOICE_NOT_FOUND")
    if (invoice.status == "PAID") throw IllegalStateException("AP_ALREADY_PAID")
    if (invoice.paidInr + amount > invoice.amountInr) throw IllegalArgumentException("AP_OVERPAY")
    apPaymentRepository.save(
      ApPayment(
        hospitalId = hospitalId,
        apInvoiceId = id,
        amountInr = amount,
        paidOn = paidOn,
        method = method.trim(),
      ).also { it.createdBy = actorId },
    )
    invoice.paidInr = invoice.paidInr + amount
    invoice.status = if (invoice.paidInr.compareTo(invoice.amountInr) == 0) "PAID" else "PARTIAL"
    invoice.updatedBy = actorId
    return apInvoiceRepository.save(invoice)
  }

  @Transactional(readOnly = true)
  fun apInvoices(hospitalId: UUID): List<ApInvoice> = apInvoiceRepository.findByHospitalIdOrderByInvoiceDateDesc(hospitalId)

  // -- bank reconciliation --------------------------------------------------

  @Transactional
  fun createBankAccount(
    hospitalId: UUID,
    code: String,
    name: String,
    openingBalance: BigDecimal,
    actorId: UUID?,
  ): BankAccount {
    if (code.isBlank() || name.isBlank()) throw IllegalArgumentException("BANK_FIELDS_REQUIRED")
    if (bankAccountRepository.findByHospitalIdAndCode(hospitalId, code.trim().uppercase()) != null) throw IllegalArgumentException("BANK_ACCOUNT_EXISTS")
    return bankAccountRepository.save(
      BankAccount(
        hospitalId = hospitalId,
        code = code.trim().uppercase(),
        name = name.trim(),
        openingBalance = openingBalance,
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional(readOnly = true)
  fun bankAccounts(hospitalId: UUID): List<BankAccount> = bankAccountRepository.findByHospitalIdOrderByCodeAsc(hospitalId)

  @Transactional
  fun importStatementLine(
    hospitalId: UUID,
    bankAccountId: UUID,
    statementDate: LocalDate,
    amount: BigDecimal,
    reference: String?,
    actorId: UUID?,
  ): BankStatementLine {
    val account = bankAccountRepository.findByIdAndHospitalId(bankAccountId, hospitalId) ?: throw IllegalArgumentException("BANK_ACCOUNT_NOT_FOUND")
    return statementLineRepository.save(
      BankStatementLine(
        hospitalId = hospitalId,
        bankAccountId = checkNotNull(account.id),
        statementDate = statementDate,
        amountInr = amount,
        reference = reference?.trim(),
      ).also { it.createdBy = actorId },
    )
  }

  @Transactional
  fun autoMatchBank(hospitalId: UUID): Map<String, Any?> {
    val unmatched = statementLineRepository.findByHospitalIdAndStatusOrderByStatementDateAsc(hospitalId, "UNMATCHED")
    if (unmatched.isEmpty()) return mapOf("matched" to 0, "remaining" to 0)
    val min = unmatched.minOf { it.statementDate }.minusDays(3)
    val max = unmatched.maxOf { it.statementDate }.plusDays(3)
    val cashLines =
      lineRepository
        .findForPeriod(hospitalId, min, max)
        .filter { it.accountCode == CASH }
    val entryDate = entryRepository.findByHospitalIdAndEntryDateBetween(hospitalId, min, max).associateBy { it.id }
    val used = mutableSetOf<UUID>()
    var matched = 0
    unmatched.forEach { line ->
      val hit =
        cashLines.firstOrNull { cash ->
          val entry = entryDate[cash.entryId] ?: return@firstOrNull false
          val net = cash.debitInr - cash.creditInr
          cash.entryId !in used &&
            net.abs().compareTo(line.amountInr.abs()) == 0 &&
            !entry.entryDate.isBefore(line.statementDate.minusDays(3)) &&
            !entry.entryDate.isAfter(line.statementDate.plusDays(3))
        }
      if (hit != null) {
        used += hit.entryId
        line.status = "MATCHED"
        line.matchedEntryId = hit.entryId
        statementLineRepository.save(line)
        matched++
      }
    }
    return mapOf("matched" to matched, "remaining" to unmatched.size - matched)
  }

  @Transactional
  fun importStatementLines(
    hospitalId: UUID,
    bankAccountId: UUID,
    lines: List<com.squamed.core.finance.api.BankStatementImportLineRequest>,
    importBatch: String?,
    actorId: UUID?,
  ): Map<String, Any?> {
    if (lines.isEmpty()) throw IllegalArgumentException("BANK_STATEMENT_LINES_REQUIRED")
    val account = bankAccountRepository.findByIdAndHospitalId(bankAccountId, hospitalId) ?: throw IllegalArgumentException("BANK_ACCOUNT_NOT_FOUND")
    val batch = importBatch?.trim()?.ifBlank { null }?.take(60) ?: "IMP-${UUID.randomUUID().toString().take(8).uppercase()}"
    val saved =
      lines.map { line ->
        statementLineRepository.save(
          BankStatementLine(
            hospitalId = hospitalId,
            bankAccountId = checkNotNull(account.id),
            statementDate = line.statementDate,
            amountInr = line.amountInr,
            reference = line.reference?.trim()?.ifBlank { null },
            importBatch = batch,
          ).also { it.createdBy = actorId },
        )
      }
    return mapOf("importBatch" to batch, "imported" to saved.size, "bankAccountId" to bankAccountId)
  }

  @Transactional(readOnly = true)
  fun statementLines(
    hospitalId: UUID,
    bankAccountId: UUID?,
  ): List<BankStatementLine> =
    if (bankAccountId == null) {
      statementLineRepository.findByHospitalIdAndStatusOrderByStatementDateAsc(hospitalId, "UNMATCHED")
    } else {
      statementLineRepository.findByHospitalIdAndBankAccountIdOrderByStatementDateAsc(hospitalId, bankAccountId)
    }

  @Transactional
  fun matchStatementLine(
    hospitalId: UUID,
    lineId: UUID,
    entryId: UUID,
    actorId: UUID?,
  ): BankStatementLine {
    val line =
      statementLineRepository.findByIdAndHospitalId(lineId, hospitalId)
        ?: throw IllegalArgumentException("BANK_STATEMENT_LINE_NOT_FOUND")
    val entry = entryRepository.findById(entryId).orElseThrow { IllegalArgumentException("JOURNAL_ENTRY_NOT_FOUND") }
    if (entry.hospitalId != hospitalId) throw IllegalArgumentException("JOURNAL_ENTRY_NOT_FOUND")
    line.matchedEntryId = entry.id
    line.status = "MATCHED"
    line.matchedAt = Instant.now()
    line.matchedBy = actorId
    line.updatedBy = actorId
    return statementLineRepository.save(line)
  }

  @Transactional
  fun unmatchStatementLine(
    hospitalId: UUID,
    lineId: UUID,
    actorId: UUID?,
  ): BankStatementLine {
    val line =
      statementLineRepository.findByIdAndHospitalId(lineId, hospitalId)
        ?: throw IllegalArgumentException("BANK_STATEMENT_LINE_NOT_FOUND")
    line.matchedEntryId = null
    line.status = "UNMATCHED"
    line.matchedAt = null
    line.matchedBy = null
    line.updatedBy = actorId
    return statementLineRepository.save(line)
  }

  @Transactional(readOnly = true)
  fun bankReconciliationSummary(
    hospitalId: UUID,
    bankAccountId: UUID?,
  ): Map<String, Any?> {
    val accounts =
      bankAccountRepository
        .findByHospitalIdOrderByCodeAsc(hospitalId)
        .filter { bankAccountId == null || it.id == bankAccountId }
    val rows =
      accounts.map { account ->
        val lines = statementLineRepository.findByHospitalIdAndBankAccountIdOrderByStatementDateAsc(hospitalId, account.id!!)
        val matched = lines.filter { it.status == "MATCHED" }
        val unmatched = lines.filter { it.status != "MATCHED" }
        mapOf(
          "bankAccountId" to account.id,
          "code" to account.code,
          "name" to account.name,
          "openingBalanceInr" to account.openingBalance.setScale(2, RoundingMode.HALF_UP),
          "statementBalanceInr" to
            lines.fold(account.openingBalance) { acc, line -> acc + line.amountInr }.setScale(2, RoundingMode.HALF_UP),
          "matchedCount" to matched.size,
          "unmatchedCount" to unmatched.size,
          "matchedTotalInr" to matched.fold(BigDecimal.ZERO) { acc, line -> acc + line.amountInr }.setScale(2, RoundingMode.HALF_UP),
          "unmatchedTotalInr" to unmatched.fold(BigDecimal.ZERO) { acc, line -> acc + line.amountInr }.setScale(2, RoundingMode.HALF_UP),
        )
      }
    val matchedEntries =
      statementLineRepository
        .findByHospitalIdOrderByStatementDateAsc(hospitalId)
        .mapNotNull { it.matchedEntryId }
        .toSet()
    val statementDates =
      statementLineRepository.findByHospitalIdOrderByStatementDateAsc(hospitalId).map { it.statementDate }
    val unmatchedEntries =
      if (statementDates.isEmpty()) {
        emptyList<Map<String, Any?>>()
      } else {
        val min = statementDates.minOrNull()!!.minusDays(30)
        val max = statementDates.maxOrNull()!!.plusDays(30)
        val cashLines = lineRepository.findForPeriod(hospitalId, min, max).filter { it.accountCode == CASH && it.entryId !in matchedEntries }
        val entries = entryRepository.findByHospitalIdAndEntryDateBetween(hospitalId, min, max).associateBy { it.id }
        cashLines
          .mapNotNull { line ->
            val entry = entries[line.entryId] ?: return@mapNotNull null
            mapOf(
              "entryId" to entry.id,
              "entryNo" to entry.entryNo,
              "entryDate" to entry.entryDate,
              "description" to entry.description,
              "netAmountInr" to line.debitInr.subtract(line.creditInr).setScale(2, RoundingMode.HALF_UP),
            )
          }.sortedByDescending { it["entryDate"].toString() }
      }
    return mapOf(
      "accounts" to rows,
      "totalUnmatched" to rows.sumOf { (it["unmatchedCount"] as Int) },
      "unmatchedEntries" to unmatchedEntries,
    )
  }

  @Transactional(readOnly = true)
  fun listBudgets(
    hospitalId: UUID,
    period: String?,
  ): List<Budget> {
    val resolved = period?.trim()?.ifBlank { null } ?: LocalDate.now().let { String.format("%04d-%02d", it.year, it.monthValue) }
    periodRange(resolved)
    return budgetRepository.findByHospitalIdAndPeriodOrderByAccountCodeAsc(hospitalId, resolved)
  }

  // -- budgets --------------------------------------------------------------

  @Transactional
  fun upsertBudget(
    hospitalId: UUID,
    accountCode: String,
    period: String,
    amount: BigDecimal,
    costCentre: String,
    actorId: UUID?,
  ): Budget {
    periodRange(period)
    if (amount.signum() < 0) throw IllegalArgumentException("BUDGET_AMOUNT_INVALID")
    ensureChart(hospitalId)
    accountRepository.findByHospitalIdAndCode(hospitalId, accountCode) ?: throw IllegalArgumentException("GL_ACCOUNT_NOT_FOUND")
    val row =
      budgetRepository.findByHospitalIdAndAccountCodeAndPeriodAndCostCentre(hospitalId, accountCode, period, costCentre)
        ?: Budget(hospitalId = hospitalId, accountCode = accountCode, period = period, amountInr = amount, costCentre = costCentre)
          .also { it.createdBy = actorId }
    row.amountInr = amount
    row.updatedBy = actorId
    return budgetRepository.save(row)
  }

  @Transactional(readOnly = true)
  fun budgetVsActual(
    hospitalId: UUID,
    period: String,
  ): Map<String, Any?> {
    val (start, end) = periodRange(period)
    val budgets = budgetRepository.findByHospitalIdAndPeriodOrderByAccountCodeAsc(hospitalId, period)
    val accounts = accountRepository.findByHospitalIdOrderByCodeAsc(hospitalId).associateBy { it.code }
    val lines = lineRepository.findForPeriod(hospitalId, start, end)
    val rows =
      budgets.map { budget ->
        val account = accounts[budget.accountCode]
        val actual =
          lines.filter { it.accountCode == budget.accountCode }.fold(BigDecimal.ZERO) { acc, line ->
            val net =
              if (account?.type == "REVENUE") line.creditInr - line.debitInr else line.debitInr - line.creditInr
            acc + net
          }
        mapOf(
          "accountCode" to budget.accountCode,
          "accountName" to (account?.name ?: budget.accountCode),
          "type" to (account?.type ?: "UNKNOWN"),
          "budget" to budget.amountInr.setScale(2, RoundingMode.HALF_UP),
          "actual" to actual.setScale(2, RoundingMode.HALF_UP),
          "variance" to (budget.amountInr - actual).setScale(2, RoundingMode.HALF_UP),
        )
      }
    return mapOf("period" to period, "rows" to rows)
  }

  // -- fixed assets ---------------------------------------------------------

  @Transactional
  fun createAsset(
    hospitalId: UUID,
    code: String,
    name: String,
    category: String,
    cost: BigDecimal,
    usefulLifeMonths: Int,
    acquiredOn: LocalDate,
    actorId: UUID?,
    costCentre: String? = null,
  ): FixedAsset {
    if (code.isBlank() || name.isBlank()) throw IllegalArgumentException("ASSET_FIELDS_REQUIRED")
    if (cost.signum() <= 0 || usefulLifeMonths <= 0) throw IllegalArgumentException("ASSET_VALUES_INVALID")
    if (assetRepository.findByHospitalIdAndCode(hospitalId, code.trim().uppercase()) != null) throw IllegalArgumentException("ASSET_EXISTS")
    ensureChart(hospitalId)
    val asset =
      assetRepository.save(
        FixedAsset(
          hospitalId = hospitalId,
          code = code.trim().uppercase(),
          name = name.trim(),
          category = category.trim().ifBlank { "equipment" },
          costInr = cost,
          usefulLifeMonths = usefulLifeMonths,
          acquiredOn = acquiredOn,
          costCentre = costCentre?.trim()?.ifBlank { null },
        ).also { it.createdBy = actorId },
      )
    postJournal(
      hospitalId,
      acquiredOn,
      "FIXED_ASSET",
      checkNotNull(asset.id),
      "Asset acquisition ${asset.code}",
      listOf(
        JournalLineInput("1500", cost, BigDecimal.ZERO, description = "Asset ${asset.code}"),
        JournalLineInput(AP, BigDecimal.ZERO, cost, description = "Asset ${asset.code}"),
      ),
      actorId,
    )
    return asset
  }

  @Transactional(readOnly = true)
  fun assets(hospitalId: UUID): List<FixedAsset> = assetRepository.findByHospitalIdOrderByCodeAsc(hospitalId)

  @Transactional
  fun disposeAsset(
    hospitalId: UUID,
    assetId: UUID,
    disposalDate: LocalDate,
    proceeds: BigDecimal,
    note: String?,
    actorId: UUID?,
  ): FixedAsset {
    val asset = assetRepository.findByIdAndHospitalId(assetId, hospitalId) ?: throw IllegalArgumentException("ASSET_NOT_FOUND")
    if (asset.status != "ACTIVE") throw IllegalStateException("ASSET_ALREADY_DISPOSED")
    if (disposalDate.isBefore(asset.acquiredOn)) throw IllegalArgumentException("ASSET_DISPOSAL_DATE_INVALID")
    if (proceeds.signum() < 0) throw IllegalArgumentException("ASSET_DISPOSAL_PROCEEDS_INVALID")
    ensureChart(hospitalId)
    val bookValue = asset.costInr.subtract(asset.accumulatedDepreciation).setScale(2, RoundingMode.HALF_UP)
    val gain = proceeds.subtract(bookValue).setScale(2, RoundingMode.HALF_UP)
    val lines =
      buildList {
        if (proceeds.signum() > 0) add(JournalLineInput(CASH, proceeds, BigDecimal.ZERO, asset.costCentre, "Asset disposal ${asset.code}"))
        if (asset.accumulatedDepreciation.signum() > 0) {
          add(JournalLineInput(ACCUM_DEPRECIATION, asset.accumulatedDepreciation, BigDecimal.ZERO, asset.costCentre, "Asset disposal ${asset.code}"))
        }
        add(JournalLineInput("1500", BigDecimal.ZERO, asset.costInr, asset.costCentre, "Asset disposal ${asset.code}"))
        if (gain.signum() >= 0) {
          if (gain.signum() > 0) add(JournalLineInput(REVENUE, BigDecimal.ZERO, gain, asset.costCentre, "Gain on asset disposal ${asset.code}"))
        } else {
          add(JournalLineInput("5300", gain.abs(), BigDecimal.ZERO, asset.costCentre, "Loss on asset disposal ${asset.code}"))
        }
      }
    asset.status = "DISPOSED"
    asset.disposalDate = disposalDate
    asset.disposalProceedsInr = proceeds.setScale(2, RoundingMode.HALF_UP)
    asset.disposalNote = note?.trim()?.ifBlank { null }?.take(400)
    asset.disposedAt = Instant.now()
    asset.disposedBy = actorId
    asset.updatedBy = actorId
    val saved = assetRepository.save(asset)
    postJournal(hospitalId, disposalDate, "ASSET_DISPOSAL", checkNotNull(saved.id), "Asset disposal ${saved.code}", lines, actorId)
    return saved
  }

  @Transactional
  fun runDepreciation(
    hospitalId: UUID,
    period: String,
    actorId: UUID?,
  ): DepreciationRun {
    val (_, end) = periodRange(period)
    depreciationRepository.findByHospitalIdAndPeriod(hospitalId, period)?.let { return it }
    ensureChart(hospitalId)
    val assets = assetRepository.findByHospitalIdOrderByCodeAsc(hospitalId).filter { it.status == "ACTIVE" && !it.acquiredOn.isAfter(end) }
    val charges =
      assets.mapNotNull { asset ->
        val monthly = asset.costInr.divide(BigDecimal.valueOf(asset.usefulLifeMonths.toLong()), 2, RoundingMode.HALF_UP)
        val remaining = asset.costInr - asset.accumulatedDepreciation
        val charge = monthly.min(remaining)
        if (charge.signum() <= 0) null else asset to charge
      }
    val total = charges.fold(BigDecimal.ZERO) { acc, (_, charge) -> acc + charge }
    val run =
      depreciationRepository.save(
        DepreciationRun(
          hospitalId = hospitalId,
          period = period,
          totalInr = total.setScale(2, RoundingMode.HALF_UP),
          postedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    if (total.signum() > 0) {
      postJournal(
        hospitalId,
        end,
        "DEPRECIATION",
        checkNotNull(run.id),
        "Depreciation $period",
        listOf(
          JournalLineInput(DEPRECIATION, total, BigDecimal.ZERO, description = "Depreciation $period"),
          JournalLineInput(ACCUM_DEPRECIATION, BigDecimal.ZERO, total, description = "Depreciation $period"),
        ),
        actorId,
      )
      charges.forEach { (asset, charge) ->
        asset.accumulatedDepreciation = asset.accumulatedDepreciation + charge
        asset.updatedBy = actorId
        assetRepository.save(asset)
      }
    }
    return run
  }

  @Transactional(readOnly = true)
  fun depreciationRuns(hospitalId: UUID): List<DepreciationRun> = depreciationRepository.findByHospitalIdOrderByPeriodDesc(hospitalId)

  // -- reports --------------------------------------------------------------

  @Transactional(readOnly = true)
  fun arAging(hospitalId: UUID): Map<String, Any?> {
    val today = LocalDate.now()
    val open =
      invoiceRepository
        .findAllForHospital(hospitalId)
        .filter { it.status != "cancelled" && it.amountDueInr.signum() > 0 }
    val buckets = mapOf("current" to 0, "days30" to 0, "days60" to 0, "days90" to 0).toMutableMap()
    var total = BigDecimal.ZERO
    open.forEach { invoice ->
      val age =
        java.time.temporal.ChronoUnit.DAYS
          .between(invoice.issuedAt.atZone(ZoneId.systemDefault()).toLocalDate(), today)
      val key =
        when {
          age < 30 -> "current"
          age < 60 -> "days30"
          age < 90 -> "days60"
          else -> "days90"
        }
      buckets[key] = buckets.getValue(key) + 1
      total += invoice.amountDueInr
    }
    return mapOf(
      "totalDue" to total.setScale(2, RoundingMode.HALF_UP),
      "openInvoices" to open.size,
      "buckets" to buckets,
    )
  }

  @Transactional(readOnly = true)
  fun forecast(
    hospitalId: UUID,
    period: String,
  ): Map<String, Any?> {
    periodRange(period)
    val pnl = profitAndLoss(hospitalId, period)
    val revenue = pnl["revenue"] as BigDecimal
    val expense = pnl["expense"] as BigDecimal
    val months =
      (1..3).map { offset ->
        mapOf(
          "period" to
            LocalDate
              .parse("$period-01")
              .plusMonths(offset.toLong())
              .toString()
              .substring(0, 7),
          "revenue" to revenue,
          "expense" to expense,
          "net" to (revenue - expense),
        )
      }
    return mapOf(
      "basisPeriod" to period,
      "method" to "flat_run_rate",
      "months" to months,
    )
  }

  @Transactional(readOnly = true)
  fun trialBalance(
    hospitalId: UUID,
    period: String,
  ): Map<String, Any?> {
    val (start, end) = periodRange(period)
    val lines = lineRepository.findForPeriod(hospitalId, start, end)
    val accounts = accountRepository.findByHospitalIdOrderByCodeAsc(hospitalId).associateBy { it.code }
    val rows =
      lines
        .groupBy { it.accountCode }
        .toSortedMap()
        .map { (code, accountLines) ->
          val debit = accountLines.fold(BigDecimal.ZERO) { acc, line -> acc + line.debitInr }
          val credit = accountLines.fold(BigDecimal.ZERO) { acc, line -> acc + line.creditInr }
          mapOf(
            "accountCode" to code,
            "accountName" to (accounts[code]?.name ?: code),
            "type" to (accounts[code]?.type ?: "UNKNOWN"),
            "debit" to debit.setScale(2, RoundingMode.HALF_UP),
            "credit" to credit.setScale(2, RoundingMode.HALF_UP),
            "balance" to (debit - credit).setScale(2, RoundingMode.HALF_UP),
          )
        }
    val totalDebit = rows.fold(BigDecimal.ZERO) { acc, row -> acc + (row["debit"] as BigDecimal) }
    val totalCredit = rows.fold(BigDecimal.ZERO) { acc, row -> acc + (row["credit"] as BigDecimal) }
    return mapOf(
      "period" to period,
      "rows" to rows,
      "totalDebit" to totalDebit.setScale(2, RoundingMode.HALF_UP),
      "totalCredit" to totalCredit.setScale(2, RoundingMode.HALF_UP),
      "balanced" to ((totalDebit - totalCredit).abs().compareTo(MONEY) <= 0),
    )
  }

  @Transactional(readOnly = true)
  fun profitAndLoss(
    hospitalId: UUID,
    period: String,
  ): Map<String, Any?> {
    val (start, end) = periodRange(period)
    val lines = lineRepository.findForPeriod(hospitalId, start, end)
    val accounts = accountRepository.findByHospitalIdOrderByCodeAsc(hospitalId).associateBy { it.code }
    val revenue =
      lines
        .filter { accounts[it.accountCode]?.type == "REVENUE" }
        .fold(BigDecimal.ZERO) { acc, line -> acc + line.creditInr - line.debitInr }
    val expense =
      lines
        .filter { accounts[it.accountCode]?.type == "EXPENSE" }
        .fold(BigDecimal.ZERO) { acc, line -> acc + line.debitInr - line.creditInr }
    return mapOf(
      "period" to period,
      "revenue" to revenue.setScale(2, RoundingMode.HALF_UP),
      "expense" to expense.setScale(2, RoundingMode.HALF_UP),
      "net" to (revenue - expense).setScale(2, RoundingMode.HALF_UP),
    )
  }

  @Transactional(readOnly = true)
  fun balanceSheet(
    hospitalId: UUID,
    period: String,
  ): Map<String, Any?> {
    val (start, end) = periodRange(period)
    val lines = lineRepository.findForPeriod(hospitalId, start, end)
    val accounts = accountRepository.findByHospitalIdOrderByCodeAsc(hospitalId).associateBy { it.code }

    fun total(type: String): BigDecimal =
      lines
        .filter { accounts[it.accountCode]?.type == type }
        .fold(BigDecimal.ZERO) { acc, line ->
          val net = if (type == "ASSET") line.debitInr - line.creditInr else line.creditInr - line.debitInr
          acc + net
        }
    val assets = total("ASSET")
    val liabilities = total("LIABILITY")
    val equity = total("EQUITY")
    val revenue =
      lines
        .filter { accounts[it.accountCode]?.type == "REVENUE" }
        .fold(BigDecimal.ZERO) { acc, line -> acc + line.creditInr - line.debitInr }
    val expense =
      lines
        .filter { accounts[it.accountCode]?.type == "EXPENSE" }
        .fold(BigDecimal.ZERO) { acc, line -> acc + line.debitInr - line.creditInr }
    val earnings = revenue - expense
    val funding = liabilities + equity + earnings
    return mapOf(
      "period" to period,
      "assets" to assets.setScale(2, RoundingMode.HALF_UP),
      "liabilities" to liabilities.setScale(2, RoundingMode.HALF_UP),
      "equity" to equity.setScale(2, RoundingMode.HALF_UP),
      "currentEarnings" to earnings.setScale(2, RoundingMode.HALF_UP),
      "liabilitiesAndEquity" to funding.setScale(2, RoundingMode.HALF_UP),
      "balanced" to ((assets - funding).abs().compareTo(MONEY) <= 0),
    )
  }

  // -- GST pack -------------------------------------------------------------

  @Transactional(readOnly = true)
  fun gstSummary(
    hospitalId: UUID,
    period: String,
  ): Map<String, Any?> {
    val (start, end) = periodRange(period)
    val (fromInstant, toInstant) = Periods.dayWindow(start, end, Periods.zoneOf(zoneOf(hospitalId)))
    val taxLines = taxLineRepository.findForInvoicePeriod(hospitalId, fromInstant, toInstant)
    val taxable = taxLines.fold(BigDecimal.ZERO) { acc, line -> acc + line.taxableInr }
    val tax = taxLines.fold(BigDecimal.ZERO) { acc, line -> acc + line.taxInr }
    val outwardRows =
      taxLines
        .groupBy { Triple(it.hsnCode, it.taxCategory, it.ratePct) }
        .map { (key, group) ->
          mapOf(
            "hsnCode" to key.first,
            "taxCategory" to key.second,
            "ratePct" to key.third,
            "taxableValue" to group.fold(BigDecimal.ZERO) { acc, line -> acc + line.taxableInr }.setScale(2, RoundingMode.HALF_UP),
            "tax" to group.fold(BigDecimal.ZERO) { acc, line -> acc + line.taxInr }.setScale(2, RoundingMode.HALF_UP),
          )
        }
    val inwardInvoices =
      apInvoiceRepository
        .findByHospitalIdOrderByInvoiceDateDesc(hospitalId)
        .filter { !it.invoiceDate.isBefore(start) && !it.invoiceDate.isAfter(end) && (it.taxInr.signum() > 0 || it.taxableValueInr.signum() > 0) }
    val inwardRows =
      inwardInvoices.map {
        mapOf(
          "invoiceNumber" to it.number,
          "vendorName" to it.vendorName,
          "vendorGstin" to it.vendorGstin,
          "taxableValue" to it.taxableValueInr.setScale(2, RoundingMode.HALF_UP),
          "tax" to it.taxInr.setScale(2, RoundingMode.HALF_UP),
        )
      }
    val inwardTaxable = inwardInvoices.fold(BigDecimal.ZERO) { acc, row -> acc + row.taxableValueInr }
    val inwardTax = inwardInvoices.fold(BigDecimal.ZERO) { acc, row -> acc + row.taxInr }
    return mapOf(
      "period" to period,
      "gstin" to taxProfileRepository.findByHospitalId(hospitalId)?.gstin,
      "outward" to outwardRows,
      "inward" to inwardRows,
      "totals" to
        mapOf(
          "outwardTaxable" to taxable.setScale(2, RoundingMode.HALF_UP),
          "outwardTax" to tax.setScale(2, RoundingMode.HALF_UP),
          "inwardTaxable" to inwardTaxable.setScale(2, RoundingMode.HALF_UP),
          "inwardTax" to inwardTax.setScale(2, RoundingMode.HALF_UP),
          "netTax" to tax.subtract(inwardTax).setScale(2, RoundingMode.HALF_UP),
        ),
    )
  }

  @Transactional
  fun generateGstReturn(
    hospitalId: UUID,
    period: String,
    actorId: UUID?,
  ): GstReturn {
    val existing = gstRepository.findByHospitalIdAndPeriod(hospitalId, period)
    if (existing?.status == "FILED") throw IllegalStateException("GST_RETURN_FILED")
    val summary = gstSummary(hospitalId, period)
    val totals = summary["totals"] as Map<*, *>
    val taxable = totals["outwardTaxable"] as BigDecimal
    val tax = totals["outwardTax"] as BigDecimal
    val half = tax.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP)
    val payload =
      objectMapper.valueToTree<com.fasterxml.jackson.databind.JsonNode>(
        mapOf(
          "period" to period,
          "gstin" to summary["gstin"],
          "rows" to summary["outward"],
          "outward" to summary["outward"],
          "inward" to summary["inward"],
          "totals" to summary["totals"],
        ),
      )
    val row = existing ?: GstReturn(hospitalId = hospitalId, period = period).also { it.createdBy = actorId }
    row.taxableValue = taxable.setScale(2, RoundingMode.HALF_UP)
    row.cgstInr = half
    row.sgstInr = half
    row.igstInr = BigDecimal.ZERO
    row.totalTaxInr = tax.setScale(2, RoundingMode.HALF_UP)
    row.payload = payload
    row.generatedAt = Instant.now()
    row.updatedBy = actorId
    return gstRepository.save(row)
  }

  @Transactional(readOnly = true)
  fun journalEntries(
    hospitalId: UUID,
    period: String?,
  ): List<Map<String, Any?>> {
    val entries =
      if (period.isNullOrBlank()) {
        val today = LocalDate.now()
        entryRepository.findByHospitalIdAndEntryDateBetween(hospitalId, today.withDayOfYear(1), today)
      } else {
        val (start, end) = periodRange(period)
        entryRepository.findByHospitalIdAndEntryDateBetween(hospitalId, start, end)
      }
    return entries
      .sortedByDescending { it.entryDate }
      .map { entry ->
        mapOf(
          "id" to entry.id,
          "entryNo" to entry.entryNo,
          "entryDate" to entry.entryDate,
          "sourceType" to entry.sourceType,
          "description" to entry.description,
          "status" to entry.status,
          "currency" to entry.currency,
          "postedAt" to entry.postedAt,
          "lines" to
            lineRepository.findByEntryIdOrderByIdAsc(entry.id!!).map { line ->
              mapOf(
                "accountCode" to line.accountCode,
                "debitInr" to line.debitInr,
                "creditInr" to line.creditInr,
                "costCentre" to line.costCentre,
                "description" to line.description,
              )
            },
        )
      }
  }

  @Transactional
  fun fileGstReturn(
    hospitalId: UUID,
    period: String,
    actorId: UUID?,
  ): GstReturn {
    val row = generateGstReturn(hospitalId, period, actorId)
    if (row.status == "FILED") throw IllegalStateException("GST_RETURN_ALREADY_FILED")
    row.status = "FILED"
    row.filedAt = Instant.now()
    row.updatedBy = actorId
    return gstRepository.save(row)
  }

  @Transactional(readOnly = true)
  fun gstReturns(hospitalId: UUID): List<GstReturn> = gstRepository.findByHospitalIdOrderByPeriodDesc(hospitalId)

  // -- month close ----------------------------------------------------------

  @Transactional
  fun closePeriod(
    hospitalId: UUID,
    period: String,
    actorId: UUID?,
  ): PeriodClose {
    val (start, end) = periodRange(period)
    if (closeRepository.findByHospitalIdAndPeriod(hospitalId, period) != null) throw IllegalStateException("PERIOD_ALREADY_CLOSED")
    postOperations(hospitalId, period, actorId)
    runDepreciation(hospitalId, period, actorId)
    val trial = trialBalance(hospitalId, period)
    if (trial["balanced"] != true) throw IllegalStateException("TRIAL_BALANCE_UNBALANCED")

    val (fromInstant, toInstant) = Periods.dayWindow(start, end, Periods.zoneOf(zoneOf(hospitalId)))
    val invoices =
      invoiceRepository
        .findAllForHospital(hospitalId)
        .filter { it.status != "cancelled" && !it.issuedAt.isBefore(fromInstant) && it.issuedAt.isBefore(toInstant) }
    val operationalRevenue = invoices.fold(BigDecimal.ZERO) { acc, invoice -> acc + invoice.totalInr - invoice.taxInr }
    val operationalTax = invoices.fold(BigDecimal.ZERO) { acc, invoice -> acc + invoice.taxInr }

    val lines = lineRepository.findForPeriod(hospitalId, start, end)
    val glRevenue =
      lines.filter { it.accountCode == REVENUE }.fold(BigDecimal.ZERO) { acc, line -> acc + line.creditInr - line.debitInr }
    val glTax =
      lines.filter { it.accountCode == GST }.fold(BigDecimal.ZERO) { acc, line -> acc + line.creditInr - line.debitInr }
    val variance =
      (operationalRevenue - glRevenue).abs().max((operationalTax - glTax).abs()).setScale(2, RoundingMode.HALF_UP)
    if (variance.compareTo(MONEY) > 0) throw IllegalStateException("FINANCE_CLOSE_VARIANCE")

    val close =
      PeriodClose(
        hospitalId = hospitalId,
        period = period,
        operationalTotal = (operationalRevenue + operationalTax).setScale(2, RoundingMode.HALF_UP),
        glTotal = (glRevenue + glTax).setScale(2, RoundingMode.HALF_UP),
        varianceInr = variance,
        trialBalance = objectMapper.valueToTree(trial),
        closedBy = actorId,
      ).also { it.createdBy = actorId }
    return closeRepository.save(close)
  }

  @Transactional(readOnly = true)
  fun closes(hospitalId: UUID): List<PeriodClose> = closeRepository.findByHospitalIdOrderByPeriodDesc(hospitalId)

  private fun zoneOf(hospitalId: UUID): String? = hospitalRepository.findById(hospitalId).map { it.timezone }.orElse(null)

  private fun periodRange(period: String): Pair<LocalDate, LocalDate> {
    if (!PERIOD.matches(period)) throw IllegalArgumentException("FINANCE_PERIOD_INVALID")
    val start = LocalDate.parse("$period-01")
    return start to start.plusMonths(1).minusDays(1)
  }
}
