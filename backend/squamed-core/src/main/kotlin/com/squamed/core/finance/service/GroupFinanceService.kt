package com.squamed.core.finance.service

import com.squamed.core.finance.domain.FxRate
import com.squamed.core.finance.domain.IntercompanyTransaction
import com.squamed.core.finance.repository.FxRateRepository
import com.squamed.core.finance.repository.IntercompanyTransactionRepository
import com.squamed.core.finance.repository.JournalLineRepository
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.util.UUID

data class FxRateView(
  val baseCurrency: String,
  val quoteCurrency: String,
  val rate: BigDecimal,
  val asOf: LocalDate,
  val source: String?,
)

data class IntercompanyView(
  val id: UUID?,
  val groupId: UUID,
  val fromHospitalId: UUID,
  val toHospitalId: UUID,
  val amount: BigDecimal,
  val currency: String,
  val description: String?,
  val status: String,
  val counterpartyAmount: BigDecimal?,
  val counterpartyConfirmedAt: java.time.Instant?,
  val matchStatus: String,
  val difference: BigDecimal?,
)

data class IntercompanyDiscrepancy(
  val id: UUID?,
  val fromHospitalId: UUID,
  val toHospitalId: UUID,
  val currency: String,
  val recorded: BigDecimal,
  val confirmed: BigDecimal,
  val difference: BigDecimal,
)

data class HospitalConsolidation(
  val hospitalId: UUID,
  val hospitalName: String,
  val currency: String,
  val fxRate: BigDecimal,
  val averageRate: BigDecimal,
  val revenue: BigDecimal,
  val expenses: BigDecimal,
  val intercompanyEliminated: BigDecimal,
  val receivables: BigDecimal,
  val payables: BigDecimal,
  val net: BigDecimal,
  val translationAdjustment: BigDecimal,
  val balanced: Boolean,
)

data class ConsolidationView(
  val groupId: UUID,
  val reportingCurrency: String,
  val from: LocalDate,
  val to: LocalDate,
  val hospitals: List<HospitalConsolidation>,
  val totalRevenue: BigDecimal,
  val totalExpenses: BigDecimal,
  val totalIntercompanyEliminated: BigDecimal,
  val totalReceivables: BigDecimal,
  val totalPayables: BigDecimal,
  val totalNet: BigDecimal,
  val totalTranslationReserve: BigDecimal,
  val intercompanyDiscrepancies: List<IntercompanyDiscrepancy>,
)

// 08.06: group consolidation. Each hospital's ledger is converted into the reporting currency and
// intercompany balances are eliminated, so the group total is not revenue the group earned from
// itself. A missing FX rate is an error, never an assumed 1:1.
@Service
class GroupFinanceService(
  private val fxRateRepository: FxRateRepository,
  private val intercompanyRepository: IntercompanyTransactionRepository,
  private val journalLineRepository: JournalLineRepository,
  private val invoiceRepository: com.squamed.core.billing.repository.InvoiceRepository,
  private val apInvoiceRepository: com.squamed.core.finance.repository.ApInvoiceRepository,
  private val hospitalRepository: HospitalRepository,
) {
  companion object {
    private const val REVENUE_PREFIX = "4"
    private const val EXPENSE_PREFIX = "5"
    private val MONEY_SCALE = 2
  }

  fun rates(): List<FxRateView> = fxRateRepository.findAllByOrderByAsOfDesc().map(::view)

  @Transactional
  fun setRate(
    baseCurrency: String,
    quoteCurrency: String,
    rate: BigDecimal,
    asOf: LocalDate,
    source: String?,
    actorId: UUID?,
  ): FxRateView {
    val base = baseCurrency.uppercase()
    val quote = quoteCurrency.uppercase()
    require(base != quote) { "FX_PAIR_INVALID" }
    require(rate.signum() > 0) { "FX_RATE_INVALID" }
    val existing = fxRateRepository.findByBaseCurrencyAndQuoteCurrencyAndAsOf(base, quote, asOf)
    val entity =
      existing ?: FxRate(baseCurrency = base, quoteCurrency = quote, rate = rate, asOf = asOf, source = source).also {
        it.createdBy = actorId
      }
    entity.rate = rate
    entity.source = source
    entity.updatedBy = actorId
    return view(fxRateRepository.save(entity))
  }

  fun convert(
    amount: BigDecimal,
    from: String,
    to: String,
    on: LocalDate,
  ): BigDecimal {
    if (from.equals(to, ignoreCase = true)) return amount.setScale(MONEY_SCALE, RoundingMode.HALF_UP)
    val direct = fxRateRepository.findFirstByBaseCurrencyAndQuoteCurrencyAndAsOfLessThanEqualOrderByAsOfDesc(from.uppercase(), to.uppercase(), on)
    if (direct != null) return amount.multiply(direct.rate).setScale(MONEY_SCALE, RoundingMode.HALF_UP)
    val inverse = fxRateRepository.findFirstByBaseCurrencyAndQuoteCurrencyAndAsOfLessThanEqualOrderByAsOfDesc(to.uppercase(), from.uppercase(), on)
    require(inverse != null) { "FX_RATE_NOT_FOUND: ${from.uppercase()}->${to.uppercase()}" }
    return amount.divide(inverse.rate, MONEY_SCALE, RoundingMode.HALF_UP)
  }

  fun intercompany(groupId: UUID): List<IntercompanyView> = intercompanyRepository.findByGroupIdOrderByCreatedAtDesc(groupId).map(::view)

  /**
   * 08.06: intercompany matching. Each hospital books its own side; the counterparty confirms the
   * amount it actually booked. `status` stays POSTED (the ledger fact); the match state is derived
   * from the confirmation, so consolidation keeps seeing the transaction.
   */
  @Transactional
  fun confirmIntercompany(
    groupId: UUID,
    transactionId: UUID,
    confirmedAmount: BigDecimal,
    actorHospitalId: UUID?,
    actorId: UUID?,
  ): IntercompanyView {
    val tx =
      intercompanyRepository.findById(transactionId).orElseThrow { IllegalArgumentException("INTERCOMPANY_NOT_FOUND") }
    require(tx.groupId == groupId) { "INTERCOMPANY_NOT_IN_GROUP" }
    require(actorHospitalId != null && (actorHospitalId == tx.fromHospitalId || actorHospitalId == tx.toHospitalId)) {
      "INTERCOMPANY_CONFIRM_NOT_A_PARTY"
    }
    require(confirmedAmount.signum() >= 0) { "INTERCOMPANY_AMOUNT_INVALID" }
    tx.counterpartyAmount = confirmedAmount.setScale(2, RoundingMode.HALF_UP)
    tx.counterpartyConfirmedAt = java.time.Instant.now()
    tx.counterpartyConfirmedBy = actorId
    return view(intercompanyRepository.save(tx))
  }

  /** What both sides agree on. Unconfirmed transactions are eliminated in full, as before. */
  private fun eliminable(tx: IntercompanyTransaction): BigDecimal = tx.counterpartyAmount?.let { if (it < tx.amount) it else tx.amount } ?: tx.amount

  @Transactional
  fun recordIntercompany(
    groupId: UUID,
    fromHospitalId: UUID,
    toHospitalId: UUID,
    amount: BigDecimal,
    currency: String,
    description: String?,
    actorId: UUID?,
  ): IntercompanyView {
    require(fromHospitalId != toHospitalId) { "INTERCOMPANY_SAME_HOSPITAL" }
    require(amount.signum() > 0) { "INTERCOMPANY_AMOUNT_INVALID" }
    val from = hospitalRepository.findById(fromHospitalId).orElseThrow { IllegalArgumentException("HOSPITAL_NOT_FOUND") }
    val to = hospitalRepository.findById(toHospitalId).orElseThrow { IllegalArgumentException("HOSPITAL_NOT_FOUND") }
    require(from.groupId == groupId && to.groupId == groupId) { "INTERCOMPANY_NOT_IN_GROUP" }
    val saved =
      intercompanyRepository.save(
        IntercompanyTransaction(
          groupId = groupId,
          fromHospitalId = fromHospitalId,
          toHospitalId = toHospitalId,
          amount = amount,
          currency = currency.uppercase(),
          description = description,
        ).also { it.createdBy = actorId },
      )
    return view(saved)
  }

  @Transactional(readOnly = true)
  fun consolidate(
    groupId: UUID,
    from: LocalDate,
    to: LocalDate,
    reportingCurrency: String,
  ): ConsolidationView {
    val currency = reportingCurrency.uppercase()
    val hospitals = hospitalRepository.findByGroupId(groupId)
    require(hospitals.isNotEmpty()) { "GROUP_HAS_NO_HOSPITALS" }
    val intercompany = intercompanyRepository.findByGroupIdAndStatus(groupId, "POSTED")

    val rows =
      hospitals.map { hospital ->
        val lines = journalLineRepository.findForPeriod(hospital.id!!, from, to)
        val revenue = lines.filter { it.accountCode.startsWith(REVENUE_PREFIX) }.fold(BigDecimal.ZERO) { acc, line -> acc + line.creditQar - line.debitQar }
        val expenses = lines.filter { it.accountCode.startsWith(EXPENSE_PREFIX) }.fold(BigDecimal.ZERO) { acc, line -> acc + line.debitQar - line.creditQar }
        val debits = lines.fold(BigDecimal.ZERO) { acc, line -> acc + line.debitQar }
        val credits = lines.fold(BigDecimal.ZERO) { acc, line -> acc + line.creditQar }
        val fx = rateFor(hospital.currency, currency, to)
        // Elimination is side-specific: the seller's intercompany amount is revenue the group earned
        // from itself, and the buyer's is expense it paid to itself. Removing both from each side
        // would subtract twice and invent a negative expense.
        val eliminatedRevenue =
          intercompany
            .filter { it.fromHospitalId == hospital.id }
            .fold(BigDecimal.ZERO) { acc, tx -> acc + convert(eliminable(tx), tx.currency, hospital.currency, to) }
        val eliminatedExpense =
          intercompany
            .filter { it.toHospitalId == hospital.id }
            .fold(BigDecimal.ZERO) { acc, tx -> acc + convert(eliminable(tx), tx.currency, hospital.currency, to) }
        val revenueConverted = (revenue - eliminatedRevenue).multiply(averageRateFor(hospital.currency, currency, from, to)).setScale(2, RoundingMode.HALF_UP)
        // 08.06: the balance-sheet side. An unpaid invoice is a receivable; an unpaid AP invoice is a
        // payable. Intercompany balances are eliminated on the same side-specific rule.
        val receivables =
          invoiceRepository.findByHospitalId(hospital.id!!).filter { it.amountDueQar.signum() > 0 }.fold(BigDecimal.ZERO) { acc, invoice ->
            acc + convert(invoice.amountDueQar, invoice.currency, currency, to)
          }
        val payables =
          apInvoiceRepository.findByHospitalIdOrderByInvoiceDateDesc(hospital.id!!).fold(BigDecimal.ZERO) { acc, invoice ->
            val outstanding = invoice.amountQar - invoice.paidQar
            if (outstanding.signum() > 0) acc + convert(outstanding, hospital.currency, currency, to) else acc
          }
        val expensesConverted = (expenses - eliminatedExpense).multiply(averageRateFor(hospital.currency, currency, from, to)).setScale(2, RoundingMode.HALF_UP)
        val eliminated = eliminatedRevenue + eliminatedExpense
        // The reserve is the difference between translating this period's result at the average rate and
        // at the closing rate. It is reported, not posted: booking it is an accounting policy.
        val resultLocal = (revenue - eliminatedRevenue) - (expenses - eliminatedExpense)
        val translationAdjustment =
          resultLocal
            .multiply(rateFor(hospital.currency, currency, to) - averageRateFor(hospital.currency, currency, from, to))
            .setScale(2, RoundingMode.HALF_UP)
        HospitalConsolidation(
          hospitalId = hospital.id!!,
          hospitalName = hospital.name,
          currency = hospital.currency,
          fxRate = fx,
          averageRate = averageRateFor(hospital.currency, currency, from, to),
          revenue = revenueConverted,
          expenses = expensesConverted,
          intercompanyEliminated = convert(eliminated, hospital.currency, currency, to),
          net = revenueConverted - expensesConverted,
          translationAdjustment = translationAdjustment,
          receivables = receivables - convert(eliminatedRevenue, hospital.currency, currency, to),
          payables = payables - convert(eliminatedExpense, hospital.currency, currency, to),
          balanced = debits.compareTo(credits) == 0,
        )
      }

    return ConsolidationView(
      groupId = groupId,
      reportingCurrency = currency,
      from = from,
      to = to,
      hospitals = rows,
      totalRevenue = rows.fold(BigDecimal.ZERO) { acc, row -> acc + row.revenue },
      totalExpenses = rows.fold(BigDecimal.ZERO) { acc, row -> acc + row.expenses },
      totalIntercompanyEliminated = rows.fold(BigDecimal.ZERO) { acc, row -> acc + row.intercompanyEliminated },
      totalReceivables = rows.fold(BigDecimal.ZERO) { acc, row -> acc + row.receivables },
      totalPayables = rows.fold(BigDecimal.ZERO) { acc, row -> acc + row.payables },
      totalNet = rows.fold(BigDecimal.ZERO) { acc, row -> acc + row.net },
      totalTranslationReserve = rows.fold(BigDecimal.ZERO) { acc, row -> acc + row.translationAdjustment },
      // 08.06: what the two sides did not agree on. These amounts are deliberately *not* eliminated,
      // so they stay visible instead of silently cancelling the group's own profit.
      intercompanyDiscrepancies =
        intercompany
          .filter { it.counterpartyAmount != null && it.amount.compareTo(it.counterpartyAmount!!) != 0 }
          .map {
            IntercompanyDiscrepancy(
              id = it.id,
              fromHospitalId = it.fromHospitalId,
              toHospitalId = it.toHospitalId,
              currency = it.currency,
              recorded = it.amount,
              confirmed = it.counterpartyAmount!!,
              difference = it.amount - it.counterpartyAmount!!,
            )
          },
    )
  }

  private fun rateFor(
    from: String,
    to: String,
    on: LocalDate,
  ): BigDecimal {
    if (from.equals(to, ignoreCase = true)) return BigDecimal.ONE
    return rateAt(from, to, on) ?: throw IllegalArgumentException("FX_RATE_NOT_FOUND: ${from.uppercase()}->${to.uppercase()}")
  }

  /** The closing rate at full precision: `convert` rounds money, and a rate is not money. */
  private fun rateAt(
    from: String,
    to: String,
    on: LocalDate,
  ): BigDecimal? {
    val direct =
      fxRateRepository.findFirstByBaseCurrencyAndQuoteCurrencyAndAsOfLessThanEqualOrderByAsOfDesc(
        from.uppercase(),
        to.uppercase(),
        on,
      )
    if (direct != null) return direct.rate
    val inverse =
      fxRateRepository.findFirstByBaseCurrencyAndQuoteCurrencyAndAsOfLessThanEqualOrderByAsOfDesc(
        to.uppercase(),
        from.uppercase(),
        on,
      )
    return inverse?.let { BigDecimal.ONE.divide(it.rate, 8, RoundingMode.HALF_UP) }
  }

  /**
   * 08.06: IAS 21 translates income and expenses at the period's **average** rate, not the closing one.
   * The average is taken over the rates recorded inside the period; with none, the closing rate stands in
   * rather than inventing a number.
   */
  private fun averageRateFor(
    from: String,
    to: String,
    start: LocalDate,
    end: LocalDate,
  ): BigDecimal {
    if (from.equals(to, ignoreCase = true)) return BigDecimal.ONE
    val direct = fxRateRepository.findByBaseCurrencyAndQuoteCurrencyAndAsOfBetween(from.uppercase(), to.uppercase(), start, end)
    if (direct.isNotEmpty()) return average(direct.map { it.rate })
    val inverse = fxRateRepository.findByBaseCurrencyAndQuoteCurrencyAndAsOfBetween(to.uppercase(), from.uppercase(), start, end)
    if (inverse.isNotEmpty()) return BigDecimal.ONE.divide(average(inverse.map { it.rate }), 8, RoundingMode.HALF_UP)
    return rateFor(from, to, end)
  }

  private fun average(rates: List<BigDecimal>): BigDecimal =
    rates.fold(BigDecimal.ZERO) { acc, rate -> acc + rate }.divide(BigDecimal.valueOf(rates.size.toLong()), 8, RoundingMode.HALF_UP)

  private fun view(rate: FxRate): FxRateView = FxRateView(rate.baseCurrency, rate.quoteCurrency, rate.rate, rate.asOf, rate.source)

  private fun view(tx: IntercompanyTransaction): IntercompanyView {
    val confirmed = tx.counterpartyAmount
    val difference = confirmed?.let { tx.amount - it }
    val matchStatus =
      when {
        confirmed == null -> "UNCONFIRMED"
        difference != null && difference.signum() == 0 -> "MATCHED"
        else -> "DISCREPANCY"
      }
    return IntercompanyView(
      tx.id,
      tx.groupId,
      tx.fromHospitalId,
      tx.toHospitalId,
      tx.amount,
      tx.currency,
      tx.description,
      tx.status,
      confirmed,
      tx.counterpartyConfirmedAt,
      matchStatus,
      difference,
    )
  }
}
