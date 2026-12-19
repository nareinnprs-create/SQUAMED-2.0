package com.squamed.core.finance.service

import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.billing.repository.PaymentRepository
import com.squamed.core.billing.repository.RefundRepository
import com.squamed.core.common.time.Periods
import com.squamed.core.finance.repository.CostCentreRepository
import com.squamed.core.finance.repository.GlAccountRepository
import com.squamed.core.finance.repository.JournalLineRepository
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

@Service
class FinanceReportingService(
  private val financeService: FinanceService,
  private val glAccountRepository: GlAccountRepository,
  private val costCentreRepository: CostCentreRepository,
  private val journalLineRepository: JournalLineRepository,
  private val invoiceRepository: InvoiceRepository,
  private val paymentRepository: PaymentRepository,
  private val refundRepository: RefundRepository,
  private val hospitalRepository: HospitalRepository,
) {
  private val fyRegex = Regex("^(\\d{4})(?:-(\\d{2,4}))?$")

  private fun fiscalYear(fy: String): Triple<String, LocalDate, LocalDate> {
    val raw = fy.trim()
    val match = fyRegex.matchEntire(raw) ?: throw IllegalArgumentException("FINANCE_FY_INVALID")
    val startYear = match.groupValues[1].toInt()
    val endYear = startYear + 1
    val supplied = match.groupValues[2]
    if (supplied.isNotEmpty()) {
      val suppliedEnd = if (supplied.length == 2) 2000 + supplied.toInt() else supplied.toInt()
      if (suppliedEnd != endYear) throw IllegalArgumentException("FINANCE_FY_INVALID")
    }
    val label = String.format("%d-%02d", startYear, endYear % 100)
    return Triple(label, LocalDate.of(startYear, 4, 1), LocalDate.of(endYear, 3, 31))
  }

  private fun zoneOf(hospitalId: UUID): ZoneId = Periods.zoneOf(hospitalRepository.findById(hospitalId).map { it.timezone }.orElse(null))

  @Transactional(readOnly = true)
  fun fiscalYearReport(
    hospitalId: UUID,
    fy: String,
  ): Map<String, Any?> {
    val (label, start, end) = fiscalYear(fy)
    val monthly = mutableListOf<Map<String, Any?>>()
    var revenue = BigDecimal.ZERO
    var expense = BigDecimal.ZERO
    var month = start.withDayOfMonth(1)
    while (!month.isAfter(end)) {
      val period = String.format("%04d-%02d", month.year, month.monthValue)
      val pnl = financeService.profitAndLoss(hospitalId, period)
      val rev = pnl["revenue"] as BigDecimal
      val exp = pnl["expense"] as BigDecimal
      val net = pnl["net"] as BigDecimal
      revenue = revenue.add(rev)
      expense = expense.add(exp)
      monthly +=
        mapOf(
          "period" to period,
          "revenueInr" to rev,
          "expenseInr" to exp,
          "netInr" to net,
        )
      month = month.plusMonths(1)
    }
    val lastPeriod = String.format("%04d-%02d", end.year, end.monthValue)
    val balanceSheet = financeService.balanceSheet(hospitalId, lastPeriod)
    return mapOf(
      "fy" to label,
      "startDate" to start.toString(),
      "endDate" to end.toString(),
      "revenueInr" to revenue.setScale(2, RoundingMode.HALF_UP),
      "expenseInr" to expense.setScale(2, RoundingMode.HALF_UP),
      "netInr" to revenue.subtract(expense).setScale(2, RoundingMode.HALF_UP),
      "monthly" to monthly,
      "balanceSheet" to balanceSheet,
    )
  }

  @Transactional(readOnly = true)
  fun costCentrePnl(
    hospitalId: UUID,
    period: String,
  ): Map<String, Any?> {
    val start = LocalDate.parse("$period-01")
    val end = start.plusMonths(1).minusDays(1)
    val lines = journalLineRepository.findForPeriod(hospitalId, start, end)
    val accounts = glAccountRepository.findByHospitalIdOrderByCodeAsc(hospitalId).associateBy { it.code }
    val centres = costCentreRepository.findByHospitalIdOrderByCodeAsc(hospitalId).associateBy { it.code.uppercase() }
    val grouped =
      lines.groupBy {
        it.costCentre
          ?.trim()
          ?.uppercase()
          ?.ifBlank { null } ?: "UNALLOCATED"
      }
    val rows =
      grouped
        .map { (centre, centreLines) ->
          val revenue =
            centreLines
              .filter { accounts[it.accountCode]?.type == "REVENUE" }
              .fold(BigDecimal.ZERO) { acc, line -> acc + line.creditInr - line.debitInr }
          val expense =
            centreLines
              .filter { accounts[it.accountCode]?.type == "EXPENSE" }
              .fold(BigDecimal.ZERO) { acc, line -> acc + line.debitInr - line.creditInr }
          mapOf(
            "costCentre" to centre,
            "costCentreName" to (centres[centre]?.name ?: if (centre == "UNALLOCATED") "Unallocated" else centre),
            "revenueInr" to revenue.setScale(2, RoundingMode.HALF_UP),
            "expenseInr" to expense.setScale(2, RoundingMode.HALF_UP),
            "netInr" to revenue.subtract(expense).setScale(2, RoundingMode.HALF_UP),
            "lineCount" to centreLines.size,
          )
        }.sortedByDescending { it["revenueInr"] as BigDecimal }
    val totalRevenue = rows.fold(BigDecimal.ZERO) { acc, row -> acc + (row["revenueInr"] as BigDecimal) }
    val totalExpense = rows.fold(BigDecimal.ZERO) { acc, row -> acc + (row["expenseInr"] as BigDecimal) }
    return mapOf(
      "period" to period,
      "rows" to rows,
      "totalRevenueInr" to totalRevenue.setScale(2, RoundingMode.HALF_UP),
      "totalExpenseInr" to totalExpense.setScale(2, RoundingMode.HALF_UP),
      "netInr" to totalRevenue.subtract(totalExpense).setScale(2, RoundingMode.HALF_UP),
    )
  }

  @Transactional(readOnly = true)
  fun payerMargin(
    hospitalId: UUID,
    period: String,
  ): Map<String, Any?> {
    val start = LocalDate.parse("$period-01")
    val end = start.plusMonths(1).minusDays(1)
    val zone = zoneOf(hospitalId)
    val (fromInstant, toInstant) = Periods.dayWindow(start, end, zone)
    val invoices =
      invoiceRepository
        .findAllForHospital(hospitalId)
        .filter { it.status != "cancelled" && !it.issuedAt.isBefore(fromInstant) && it.issuedAt.isBefore(toInstant) }
    val totalRevenueAll =
      invoices.fold(BigDecimal.ZERO) { acc, invoice -> acc + invoice.totalInr.subtract(invoice.taxInr) }
    val pnl = financeService.profitAndLoss(hospitalId, period)
    val totalExpense = pnl["expense"] as BigDecimal
    val rows =
      invoices
        .groupBy { (it.payerClass ?: "general").lowercase() }
        .map { (payerClass, group) ->
          val billed = group.fold(BigDecimal.ZERO) { acc, invoice -> acc + invoice.totalInr }
          val tax = group.fold(BigDecimal.ZERO) { acc, invoice -> acc + invoice.taxInr }
          val revenue = billed.subtract(tax)
          val collected =
            group.fold(BigDecimal.ZERO) { acc, invoice ->
              val payments =
                invoice.id
                  ?.let { paymentRepository.findByInvoiceId(it) }
                  ?.filter { it.status != "failed" }
                  ?.fold(BigDecimal.ZERO) { sum, p -> sum + p.amountInr } ?: BigDecimal.ZERO
              val refunds =
                invoice.id
                  ?.let { refundRepository.findByInvoiceId(it) }
                  ?.filter { it.status == "issued" }
                  ?.fold(BigDecimal.ZERO) { sum, r -> sum + r.amountInr } ?: BigDecimal.ZERO
              acc + payments - refunds
            }
          val outstanding = group.fold(BigDecimal.ZERO) { acc, invoice -> acc + invoice.amountDueInr }
          val costAllocated =
            if (totalRevenueAll.signum() > 0) {
              totalExpense.multiply(revenue).divide(totalRevenueAll, 2, RoundingMode.HALF_UP)
            } else {
              BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
            }
          val margin = revenue.subtract(costAllocated)
          val marginPct =
            if (revenue.signum() > 0) {
              margin.multiply(BigDecimal("100")).divide(revenue, 2, RoundingMode.HALF_UP)
            } else {
              BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
            }
          mapOf(
            "payerClass" to payerClass,
            "invoiceCount" to group.size,
            "billedInr" to billed.setScale(2, RoundingMode.HALF_UP),
            "taxInr" to tax.setScale(2, RoundingMode.HALF_UP),
            "revenueInr" to revenue.setScale(2, RoundingMode.HALF_UP),
            "collectedInr" to collected.setScale(2, RoundingMode.HALF_UP),
            "outstandingInr" to outstanding.setScale(2, RoundingMode.HALF_UP),
            "costAllocatedInr" to costAllocated.setScale(2, RoundingMode.HALF_UP),
            "marginInr" to margin.setScale(2, RoundingMode.HALF_UP),
            "marginPct" to marginPct,
          )
        }.sortedByDescending { it["revenueInr"] as BigDecimal }
    val totalRevenue = rows.fold(BigDecimal.ZERO) { acc, row -> acc + (row["revenueInr"] as BigDecimal) }
    val totalCollected = rows.fold(BigDecimal.ZERO) { acc, row -> acc + (row["collectedInr"] as BigDecimal) }
    val totalOutstanding = rows.fold(BigDecimal.ZERO) { acc, row -> acc + (row["outstandingInr"] as BigDecimal) }
    val totalMargin = rows.fold(BigDecimal.ZERO) { acc, row -> acc + (row["marginInr"] as BigDecimal) }
    return mapOf(
      "period" to period,
      "rows" to rows,
      "totalRevenueInr" to totalRevenue.setScale(2, RoundingMode.HALF_UP),
      "totalCollectedInr" to totalCollected.setScale(2, RoundingMode.HALF_UP),
      "totalOutstandingInr" to totalOutstanding.setScale(2, RoundingMode.HALF_UP),
      "totalExpenseInr" to totalExpense.setScale(2, RoundingMode.HALF_UP),
      "totalMarginInr" to totalMargin.setScale(2, RoundingMode.HALF_UP),
      "method" to "Operating expense allocated by payer revenue share",
    )
  }
}
