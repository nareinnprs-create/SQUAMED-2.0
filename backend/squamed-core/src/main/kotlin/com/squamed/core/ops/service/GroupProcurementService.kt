package com.squamed.core.ops.service

import com.squamed.core.common.time.Periods
import com.squamed.core.finance.service.GroupFinanceService
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.ops.repository.PurchaseOrderRepository
import com.squamed.core.ops.repository.PurchaseRequisitionRepository
import com.squamed.core.ops.repository.RequisitionLineRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.util.UUID

data class GroupSpendHospital(
  val hospitalId: UUID,
  val hospitalName: String,
  val currency: String,
  val purchaseOrders: Int,
  val totalQar: BigDecimal,
  val totalConverted: BigDecimal,
)

data class GroupSpendVendor(
  val vendorId: UUID?,
  val purchaseOrders: Int,
  val totalConverted: BigDecimal,
)

data class GroupSpendView(
  val groupId: UUID,
  val reportingCurrency: String,
  val from: LocalDate,
  val to: LocalDate,
  val hospitals: List<GroupSpendHospital>,
  val byVendor: List<GroupSpendVendor>,
  val totalConverted: BigDecimal,
)

data class ConsolidatedItem(
  val itemCode: String,
  val itemName: String,
  val quantity: Int,
  val hospitals: Int,
  val estimatedValueQar: BigDecimal,
)

data class GroupConsolidationView(
  val groupId: UUID,
  val requisitions: Int,
  val items: List<ConsolidatedItem>,
  val estimatedValueQar: BigDecimal,
)

/**
 * 08.06: procurement at group level. Each hospital buys on its own; the group needs to see what it
 * spends and what it is about to buy twice.
 *
 * Read-only on purpose: a group award workflow (tender, split, rebate) is a purchasing process, and
 * inventing one here would be a policy decision dressed up as code.
 */
@Service
class GroupProcurementService(
  private val hospitalRepository: HospitalRepository,
  private val requisitionRepository: PurchaseRequisitionRepository,
  private val lineRepository: RequisitionLineRepository,
  private val orderRepository: PurchaseOrderRepository,
  private val groupFinanceService: GroupFinanceService,
) {
  companion object {
    // A requisition in one of these states is still a commitment the group has not placed yet.
    private val OPEN = setOf("SUBMITTED", "APPROVED")
  }

  @Transactional(readOnly = true)
  fun spend(
    groupId: UUID,
    from: LocalDate,
    to: LocalDate,
    reportingCurrency: String,
  ): GroupSpendView {
    val currency = reportingCurrency.uppercase()
    val hospitals = hospitalRepository.findByGroupId(groupId)
    require(hospitals.isNotEmpty()) { "GROUP_HAS_NO_HOSPITALS" }

    // Each hospital's day window is its own: the group has several calendars, and a Doha hospital's
    // 1 December starts three hours before UTC's. The orders are read once and used for both the
    // per-hospital rows and the vendor totals.
    val perHospital =
      hospitals.map { hospital ->
        val (fromInstant, toInstant) = Periods.dayWindow(from, to, Periods.zoneOf(hospital.timezone))
        val orders =
          orderRepository
            .findByHospitalIdOrderByIssuedAtDesc(hospital.id!!)
            .filter { !it.issuedAt.isBefore(fromInstant) && it.issuedAt.isBefore(toInstant) }
        hospital to orders
      }

    val rows =
      perHospital.map { (hospital, orders) ->
        val totalQar = orders.fold(BigDecimal.ZERO) { acc, order -> acc + order.totalQar }
        GroupSpendHospital(
          hospitalId = hospital.id!!,
          hospitalName = hospital.name,
          currency = hospital.currency,
          purchaseOrders = orders.size,
          totalQar = totalQar,
          totalConverted = groupFinanceService.convert(totalQar, hospital.currency, currency, to),
        )
      }

    // Vendor totals come from the same orders, converted per hospital so the group total is not a sum
    // of different currencies.
    val byVendor =
      perHospital
        .flatMap { (hospital, orders) ->
          orders.map { order -> order.vendorId to groupFinanceService.convert(order.totalQar, hospital.currency, currency, to) }
        }.groupBy({ it.first }, { it.second })
        .map { (vendorId, amounts) ->
          GroupSpendVendor(
            vendorId = vendorId,
            purchaseOrders = amounts.size,
            totalConverted = amounts.fold(BigDecimal.ZERO) { acc, amount -> acc + amount },
          )
        }.sortedByDescending { it.totalConverted }

    return GroupSpendView(
      groupId = groupId,
      reportingCurrency = currency,
      from = from,
      to = to,
      hospitals = rows,
      byVendor = byVendor,
      totalConverted = rows.fold(BigDecimal.ZERO) { acc, row -> acc + row.totalConverted },
    )
  }

  @Transactional(readOnly = true)
  fun consolidation(groupId: UUID): GroupConsolidationView {
    val hospitals = hospitalRepository.findByGroupId(groupId)
    require(hospitals.isNotEmpty()) { "GROUP_HAS_NO_HOSPITALS" }

    val open = hospitals.flatMap { hospital -> requisitionRepository.findByHospitalIdOrderByCreatedAtDesc(hospital.id!!).filter { it.status in OPEN } }
    val lines = open.flatMap { requisition -> lineRepository.findByRequisitionId(requisition.id!!).map { requisition to it } }

    val items =
      lines
        .groupBy { it.second.itemCode }
        .map { (itemCode, entries) ->
          ConsolidatedItem(
            itemCode = itemCode,
            itemName = entries.first().second.itemName,
            quantity = entries.sumOf { it.second.quantity },
            hospitals = entries.map { it.first.hospitalId }.distinct().size,
            estimatedValueQar =
              entries
                .fold(BigDecimal.ZERO) { acc, entry ->
                  acc + entry.second.unitPriceQar.multiply(BigDecimal.valueOf(entry.second.quantity.toLong()))
                }.setScale(2, RoundingMode.HALF_UP),
          )
        }.sortedByDescending { it.estimatedValueQar }

    return GroupConsolidationView(
      groupId = groupId,
      requisitions = open.size,
      items = items,
      estimatedValueQar = items.fold(BigDecimal.ZERO) { acc, item -> acc + item.estimatedValueQar },
    )
  }
}
