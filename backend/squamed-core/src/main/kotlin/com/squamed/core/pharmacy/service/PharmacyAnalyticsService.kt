package com.squamed.core.pharmacy.service

import com.squamed.core.masterdata.repository.VendorRepository
import com.squamed.core.ops.repository.GoodsReceiptRepository
import com.squamed.core.ops.repository.PurchaseOrderRepository
import com.squamed.core.ops.repository.VendorInvoiceRepository
import com.squamed.core.ops.repository.VendorScorecardRepository
import com.squamed.core.pharmacy.api.AutoReorderSuggestionView
import com.squamed.core.pharmacy.api.ConsumptionRowView
import com.squamed.core.pharmacy.api.ExpiryRiskRowView
import com.squamed.core.pharmacy.api.ExpiryRiskSummaryView
import com.squamed.core.pharmacy.api.VendorPerformanceAnalyticsView
import com.squamed.core.pharmacy.repository.AutoReorderRuleRepository
import com.squamed.core.pharmacy.repository.DispensationRepository
import com.squamed.core.pharmacy.repository.PharmacyStockRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.util.UUID

@Service
class PharmacyAnalyticsService(
  private val dispensationRepository: DispensationRepository,
  private val stockRepository: PharmacyStockRepository,
  private val autoReorderRuleRepository: AutoReorderRuleRepository,
  private val vendorRepository: VendorRepository,
  private val purchaseOrderRepository: PurchaseOrderRepository,
  private val goodsReceiptRepository: GoodsReceiptRepository,
  private val vendorInvoiceRepository: VendorInvoiceRepository,
  private val vendorScorecardRepository: VendorScorecardRepository,
) {
  @Transactional(readOnly = true)
  fun consumption(
    hospitalId: UUID,
    from: LocalDate?,
    to: LocalDate?,
  ): List<ConsumptionRowView> {
    val start = from ?: LocalDate.now().minusMonths(6)
    val end = to ?: LocalDate.now()
    return dispensationRepository
      .findAllForHospital(hospitalId)
      .filter { it.status != "cancelled" && it.status != "pending" }
      .filter { d ->
        val day = (d.dispensedAt ?: d.createdAt)?.atZone(ZoneOffset.UTC)?.toLocalDate() ?: return@filter false
        !day.isBefore(start) && !day.isAfter(end)
      }.groupBy { d ->
        val instant = d.dispensedAt ?: d.createdAt
        val period = instant?.atZone(ZoneOffset.UTC)?.let { "%04d-%02d".format(it.year, it.monthValue) } ?: "UNKNOWN"
        d.drugName to period
      }.map { (key, rows) ->
        val netQty = rows.sumOf { (it.quantity - it.returnedQuantity).coerceAtLeast(0) }
        val value =
          rows.fold(BigDecimal.ZERO) { acc, d ->
            acc.add(d.unitPrice.multiply(BigDecimal.valueOf((d.quantity - d.returnedQuantity).coerceAtLeast(0).toLong())))
          }
        ConsumptionRowView(key.first, key.second, netQty, rows.size, value.setScale(2, RoundingMode.HALF_UP))
      }.sortedWith(compareByDescending<ConsumptionRowView> { it.period }.thenBy { it.drugName })
  }

  @Transactional(readOnly = true)
  fun expiryRisk(
    hospitalId: UUID,
    windowDays: Long = 90,
  ): ExpiryRiskSummaryView {
    val today = LocalDate.now()
    val cutoff = today.plusDays(windowDays.coerceIn(1, 365))
    val rows =
      stockRepository
        .findAllForHospital(hospitalId)
        .filter { it.isActive && it.expiryDate != null && !it.expiryDate!!.isAfter(cutoff) }
        .map { stock ->
          val days = ChronoUnit.DAYS.between(today, stock.expiryDate)
          val risk =
            when {
              days < 0 -> "EXPIRED"
              days <= 30 -> "CRITICAL"
              else -> "WATCH"
            }
          val value = stock.unitPrice.multiply(BigDecimal.valueOf(stock.quantityOnHand.toLong())).setScale(2, RoundingMode.HALF_UP)
          ExpiryRiskRowView(stock.id, stock.drugName, stock.batchNumber, stock.expiryDate, stock.quantityOnHand, stock.unitPrice, value, days, risk)
        }.sortedBy { it.expiryDate }
    val expired = rows.count { it.risk == "EXPIRED" }
    val near = rows.size - expired
    val total = rows.fold(BigDecimal.ZERO) { acc, r -> acc.add(r.valueAtRisk) }.setScale(2, RoundingMode.HALF_UP)
    return ExpiryRiskSummaryView(expired, near, total, rows)
  }

  @Transactional(readOnly = true)
  fun autoReorderSuggestions(hospitalId: UUID): List<AutoReorderSuggestionView> {
    val rules = autoReorderRuleRepository.findByHospitalIdAndEnabledTrue(hospitalId)
    val today = LocalDate.now()
    return stockRepository
      .findAllForHospital(hospitalId)
      .filter { it.isActive }
      .mapNotNull { stock ->
        val rule =
          rules.firstOrNull {
            (it.stockId != null && it.stockId == stock.id) ||
              (it.drugId != null && it.drugId == stock.drugId) ||
              it.drugName.equals(stock.drugName, ignoreCase = true)
          }
        val threshold = maxOf(stock.reorderLevel, rule?.thresholdQty ?: stock.reorderLevel)
        if (stock.quantityOnHand > threshold) return@mapNotNull null
        val suggested =
          if (rule != null) {
            maxOf(rule.reorderQty, threshold * 2 - stock.quantityOnHand)
          } else {
            maxOf(threshold * 2 - stock.quantityOnHand, stock.reorderLevel)
          }
        val urgency =
          when {
            stock.quantityOnHand <= 0 -> "CRITICAL"
            stock.expiryDate != null && !stock.expiryDate!!.isAfter(today.plusDays(30)) -> "EXPIRING"
            stock.quantityOnHand * 2 <= threshold -> "HIGH"
            else -> "MEDIUM"
          }
        val cost = stock.unitPrice.multiply(BigDecimal.valueOf(suggested.toLong())).setScale(2, RoundingMode.HALF_UP)
        AutoReorderSuggestionView(
          stock.id,
          stock.drugId,
          stock.drugName,
          stock.quantityOnHand,
          stock.reorderLevel,
          threshold,
          suggested,
          cost,
          urgency,
          stock.expiryDate,
        )
      }.sortedWith(compareBy({ urgencyRank(it.urgency) }, { it.drugName }))
  }

  private fun urgencyRank(urgency: String): Int =
    when (urgency) {
      "CRITICAL" -> 0
      "EXPIRING" -> 1
      "HIGH" -> 2
      else -> 3
    }

  @Transactional(readOnly = true)
  fun vendorPerformance(hospitalId: UUID): List<VendorPerformanceAnalyticsView> {
    val vendors = vendorRepository.findByHospitalIdOrderByNameAsc(hospitalId)
    val orders = purchaseOrderRepository.findByHospitalIdOrderByIssuedAtDesc(hospitalId)
    val receipts = goodsReceiptRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val invoices = vendorInvoiceRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val scorecards = vendorScorecardRepository.findByHospitalIdOrderByPeriodEndDesc(hospitalId)
    return vendors.map { vendor ->
      val vendorOrders = orders.filter { it.vendorId == vendor.id }
      val orderIds = vendorOrders.mapNotNull { it.id }.toSet()
      val vendorReceipts = receipts.filter { receipt -> receipt.poId?.let { it in orderIds } == true }
      val receivedCount = vendorOrders.count { it.status == "RECEIVED" }
      val leadDays =
        vendorOrders.mapNotNull { order ->
          vendorReceipts.firstOrNull { it.poId == order.id }?.let { receipt ->
            receipt.createdAt?.let { Duration.between(order.issuedAt, it).toDays().toDouble() }
          }
        }
      val vendorInvoices = invoices.filter { it.vendorId == vendor.id }
      val mismatched = vendorInvoices.count { it.matchStatus == "MISMATCH" }
      val scores = scorecards.filter { it.vendorId == vendor.id }.map { it.overallScore }
      val avgScore =
        if (scores.isEmpty()) {
          null
        } else {
          scores
            .fold(
              BigDecimal.ZERO,
            ) { a, b -> a.add(b) }
            .divide(BigDecimal.valueOf(scores.size.toLong()), 2, RoundingMode.HALF_UP)
        }
      val grade =
        when {
          avgScore == null -> "UNRATED"
          avgScore >= BigDecimal("4.5") -> "A"
          avgScore >= BigDecimal("4.0") -> "B"
          avgScore >= BigDecimal("3.0") -> "C"
          else -> "D"
        }
      VendorPerformanceAnalyticsView(
        vendorId = vendor.id,
        vendorName = vendor.name,
        orders = vendorOrders.size,
        received = receivedCount,
        totalSpend = vendorOrders.fold(BigDecimal.ZERO) { acc, o -> acc.add(o.totalInr) },
        avgLeadDays = if (leadDays.isEmpty()) null else leadDays.average(),
        invoiceCount = vendorInvoices.size,
        mismatchedInvoices = mismatched,
        avgScorecardScore = avgScore?.toDouble(),
        grade = grade,
      )
    }
  }
}
