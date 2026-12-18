package com.squamed.core.bi.service

import com.squamed.core.bi.domain.KpiSnapshot
import com.squamed.core.bi.domain.MartSync
import com.squamed.core.bi.repository.KpiSnapshotRepository
import com.squamed.core.bi.repository.MartSyncRepository
import com.squamed.core.billing.repository.InvoiceRepository
import com.squamed.core.common.time.Periods
import com.squamed.core.events.EventOutboxRepository
import com.squamed.core.group.service.GroupIntelligenceService
import com.squamed.core.hospitalconfig.repository.BedRepository
import com.squamed.core.hospitalconfig.repository.HospitalRepository
import com.squamed.core.ipd.repository.AdmissionRepository
import com.squamed.core.laboratory.repository.LabOrderRepository
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class KpiDefinition(
  val code: String,
  val name: String,
  val unit: String,
)

// 06.06 BI: SQL-backed KPI snapshots, role command centres, board pack and exports.
// The ClickHouse event mart is optional; Postgres bi.kpi_snapshot is the system of record for sync.
@Service
class BiService(
  private val martRepository: MartSyncRepository,
  private val snapshotRepository: KpiSnapshotRepository,
  private val hospitalRepository: HospitalRepository,
  private val outboxRepository: EventOutboxRepository,
  private val admissionRepository: AdmissionRepository,
  private val invoiceRepository: InvoiceRepository,
  private val labOrderRepository: LabOrderRepository,
  private val bedRepository: BedRepository,
  private val groupIntelligenceService: GroupIntelligenceService,
) {
  companion object {
    val KPI_DICTIONARY =
      listOf(
        KpiDefinition("ADMISSIONS", "Admissions in period", "count"),
        KpiDefinition("REVENUE_INR", "Invoiced revenue in period", "INR"),
        KpiDefinition("LAB_ORDERS", "Lab orders in period", "count"),
        KpiDefinition("BED_OCCUPANCY_PCT", "Bed occupancy", "%"),
      )

    private val ROLES =
      mapOf(
        "CEO" to listOf("ADMISSIONS", "REVENUE_INR", "LAB_ORDERS", "BED_OCCUPANCY_PCT"),
        "COO" to listOf("ADMISSIONS", "LAB_ORDERS", "BED_OCCUPANCY_PCT"),
        "CFO" to listOf("REVENUE_INR"),
        "CMO" to listOf("ADMISSIONS", "LAB_ORDERS", "BED_OCCUPANCY_PCT"),
        "NURSING" to listOf("ADMISSIONS", "BED_OCCUPANCY_PCT"),
        "FACILITIES" to listOf("ADMISSIONS", "BED_OCCUPANCY_PCT"),
      )

    private val PERIOD = Regex("^\\d{4}-(0[1-9]|1[0-2])$")
  }

  /** SQL-backed sync: compute live operational KPIs and persist the period snapshot in Postgres. */
  @Transactional
  fun sync(
    hospitalId: UUID,
    actorId: UUID?,
  ): Map<String, Any?> {
    val mart = martRepository.findByHospitalId(hospitalId) ?: MartSync(hospitalId = hospitalId).also { it.createdBy = actorId }
    val cursor = mart.lastEventAt ?: Instant.EPOCH
    val events = outboxRepository.findSentForHospitalAfter(hospitalId, cursor)
    val period = LocalDate.now(Periods.zoneOf(zoneOf(hospitalId))).toString().substring(0, 7)
    val values = operationalKpis(hospitalId, period)
    val generatedAt = Instant.now()
    val existingByMetric =
      snapshotRepository
        .findByHospitalIdAndPeriodOrderByMetricAsc(hospitalId, period)
        .associateBy { it.metric }
    snapshotRepository.saveAll(
      values.map { (metric, value) ->
        val row =
          existingByMetric[metric]
            ?: KpiSnapshot(
              hospitalId = hospitalId,
              period = period,
              metric = metric,
              value = value,
            ).also { it.createdBy = actorId }
        row.value = value
        row.generatedAt = generatedAt
        row.updatedBy = actorId
        row
      },
    )
    mart.lastEventAt = events.maxOfOrNull { it.occurredAt } ?: mart.lastEventAt
    mart.lastSyncedAt = generatedAt
    mart.eventsSynced = mart.eventsSynced + events.size
    mart.status = "OK"
    mart.updatedBy = actorId
    martRepository.save(mart)
    return mapOf(
      "hospitalId" to hospitalId,
      "eventsSynced" to events.size,
      "period" to period,
      "kpis" to values,
      "syncedAt" to mart.lastSyncedAt,
      "status" to "OK",
      "storage" to "SQL",
    )
  }

  @Transactional(readOnly = true)
  fun kpis(
    hospitalId: UUID,
    period: String,
  ): Map<String, Any?> {
    requirePeriod(period)
    val values = kpiValues(hospitalId, period)
    return mapOf(
      "period" to period,
      "kpis" to
        KPI_DICTIONARY.map {
          mapOf(
            "code" to it.code,
            "name" to it.name,
            "unit" to it.unit,
            "value" to (values[it.code] ?: BigDecimal.ZERO),
          )
        },
    )
  }

  @Transactional(readOnly = true)
  fun dashboard(
    hospitalId: UUID,
    role: String,
    period: String,
  ): Map<String, Any?> {
    requirePeriod(period)
    val codes = ROLES[role.trim().uppercase()] ?: throw IllegalArgumentException("BI_ROLE_INVALID")
    val values = kpiValues(hospitalId, period)
    return mapOf(
      "role" to role.trim().uppercase(),
      "period" to period,
      "metrics" to
        codes.map { code ->
          val definition = KPI_DICTIONARY.first { it.code == code }
          mapOf(
            "code" to code,
            "name" to definition.name,
            "unit" to definition.unit,
            "value" to (values[code] ?: BigDecimal.ZERO),
          )
        },
    )
  }

  @Transactional(readOnly = true)
  fun exportCsv(
    hospitalId: UUID,
    period: String,
  ): String {
    requirePeriod(period)
    val values = kpiValues(hospitalId, period)
    return buildString {
      appendLine("metric,name,value,unit")
      KPI_DICTIONARY.forEach {
        appendLine("${it.code},${it.name},${values[it.code] ?: BigDecimal.ZERO},${it.unit}")
      }
    }
  }

  @Transactional(readOnly = true)
  fun reconcile(
    hospitalId: UUID,
    period: String,
  ): Map<String, Any?> {
    requirePeriod(period)
    val martValues = snapshotKpis(hospitalId, period)
    val live = operationalKpis(hospitalId, period)
    if (martValues.isEmpty()) {
      return mapOf(
        "period" to period,
        "mart" to emptyMap<String, BigDecimal>(),
        "live" to live,
        "mismatches" to emptyList<String>(),
        "reconciled" to true,
        "note" to "No SQL snapshot yet - live SQL figures only",
      )
    }
    val mismatches =
      live.mapNotNull { (metric, value) ->
        val martValue = martValues[metric] ?: BigDecimal.ZERO
        if ((martValue - value).abs() > BigDecimal("0.01")) "$metric: mart=$martValue live=$value" else null
      }
    return mapOf(
      "period" to period,
      "mart" to martValues,
      "live" to live,
      "mismatches" to mismatches,
      "reconciled" to mismatches.isEmpty(),
      "note" to "SQL KPI snapshot vs live operational figures",
    )
  }

  /** Printable management board pack: KPIs, role command centres, reconciliation and group benchmarks. */
  @Transactional(readOnly = true)
  fun boardPackHtml(
    hospitalId: UUID,
    period: String,
  ): String {
    requirePeriod(period)
    val hospital = hospitalRepository.findById(hospitalId).orElse(null)
    val hospitalName = hospital?.name ?: "Hospital"
    val values = kpiValues(hospitalId, period)
    val reconciliation = reconcile(hospitalId, period)
    val mismatches = (reconciliation["mismatches"] as? List<*>) ?: emptyList<Any>()
    val roleSections =
      ROLES.entries.joinToString("\n") { (role, codes) ->
        val rows =
          codes.joinToString("\n") { code ->
            val definition = KPI_DICTIONARY.first { it.code == code }
            "<tr><td>${escape(definition.name)}</td><td>${escape((values[code] ?: BigDecimal.ZERO).toPlainString())} ${escape(definition.unit)}</td></tr>"
          }
        "<h3>${escape(role)}</h3><table><tr><th>Metric</th><th>Value</th></tr>$rows</table>"
      }
    val kpiRows =
      KPI_DICTIONARY.joinToString("\n") { definition ->
        "<tr><td>${escape(
          definition.code,
        )}</td><td>${escape(
          definition.name,
        )}</td><td>${escape((values[definition.code] ?: BigDecimal.ZERO).toPlainString())}</td><td>${escape(definition.unit)}</td></tr>"
      }
    val groupSection =
      hospital?.groupId?.let { groupId ->
        val intelligence = runCatching { groupIntelligenceService.intelligence(groupId) }.getOrNull()
        val benchmarks = runCatching { groupIntelligenceService.benchmarks(groupId, "OCCUPANCY") }.getOrNull()
        if (intelligence == null) {
          ""
        } else {
          val hospitalRows =
            intelligence.hospitals.joinToString("\n") { h ->
              "<tr><td>${escape(
                h.name,
              )}</td><td>${h.bedsFree}/${h.bedsTotal}</td><td>${h.occupancyPct}</td><td>${h.edWaiting}</td><td>${h.admissions}</td><td>${h.transferScore}</td></tr>"
            }
          val benchmarkRows =
            benchmarks?.rows?.joinToString("\n") { row ->
              "<tr><td>${escape(row.label)}</td><td>${escape(row.metric)}</td><td>${row.value}</td><td>${row.rank}</td></tr>"
            } ?: ""
          """
          <h2>Group intelligence</h2>
          <table>
            <tr><th>Hospital</th><th>Beds free</th><th>Occupancy %</th><th>ED waiting</th><th>Inpatients</th><th>Transfer score</th></tr>
            $hospitalRows
          </table>
          <h3>Benchmarks (opt-in, anonymised)</h3>
          <table>
            <tr><th>Peer</th><th>Metric</th><th>Value</th><th>Rank</th></tr>
            $benchmarkRows
          </table>
          """.trimIndent()
        }
      } ?: ""
    return """
      <!doctype html>
      <html lang="en">
      <head>
        <meta charset="utf-8" />
        <title>Management Board Pack - ${escape(hospitalName)} - ${escape(period)}</title>
        <style>
          body { font-family: Arial, Helvetica, sans-serif; color: #111; margin: 28px; }
          h1 { font-size: 22px; margin: 0 0 4px; }
          h2 { font-size: 17px; margin: 24px 0 8px; }
          h3 { font-size: 14px; margin: 16px 0 6px; }
          .muted { color: #555; margin: 0 0 16px; }
          table { width: 100%; border-collapse: collapse; margin: 8px 0 16px; }
          th, td { border: 1px solid #bbb; padding: 6px 8px; text-align: left; font-size: 13px; }
          th { background: #f2f2f2; }
          @media print { body { margin: 12mm; } }
        </style>
      </head>
      <body>
        <h1>Management Board Pack</h1>
        <p class="muted">${escape(hospitalName)} &middot; Period ${escape(period)} &middot; Generated ${escape(Instant.now().toString())}</p>
        <h2>Key performance indicators</h2>
        <table>
          <tr><th>Code</th><th>Metric</th><th>Value</th><th>Unit</th></tr>
          $kpiRows
        </table>
        <h2>Role command centres</h2>
        $roleSections
        <h2>Reconciliation</h2>
        <p>${if (mismatches.isEmpty()) "Reconciled: snapshot matches live operational figures." else "Mismatches: ${escape(mismatches.joinToString("; "))}"}</p>
        <p class="muted">${escape(reconciliation["note"]?.toString() ?: "")}</p>
        $groupSection
        <script>window.onload = function () { window.print(); };</script>
      </body>
      </html>
      """.trimIndent()
  }

  /** Group capacity and benchmark data for the caller's hospital, if it belongs to a group. */
  @Transactional(readOnly = true)
  fun groupOverview(hospitalId: UUID): Map<String, Any?> {
    val hospital = hospitalRepository.findById(hospitalId).orElse(null)
    val groupId = hospital?.groupId ?: return mapOf("available" to false, "reason" to "HOSPITAL_NOT_IN_GROUP")
    val intelligence = groupIntelligenceService.intelligence(groupId)
    val benchmarks =
      listOf("OCCUPANCY", "ED_WAIT", "FREE_BEDS").associateWith { metric ->
        val board = groupIntelligenceService.benchmarks(groupId, metric)
        mapOf("metric" to board.metric, "optedIn" to board.optedIn, "rows" to board.rows)
      }
    return mapOf(
      "available" to true,
      "groupId" to groupId,
      "hospitalId" to hospitalId,
      "hospitals" to intelligence.hospitals,
      "totals" to intelligence.totals,
      "benchmarks" to benchmarks,
    )
  }

  // Nightly snapshot: refresh every hospital's KPIs after the day rolls.
  @Scheduled(cron = "0 0 2 * * *")
  fun nightlySync() {
    hospitalRepository.findAll().forEach { hospital ->
      hospital.id?.let { id ->
        runCatching { sync(id, null) }
      }
    }
  }

  /** Prefer the stored SQL snapshot; fall back to live figures when no snapshot exists yet. */
  private fun kpiValues(
    hospitalId: UUID,
    period: String,
  ): Map<String, BigDecimal> {
    val snapshot = snapshotKpis(hospitalId, period)
    val live = operationalKpis(hospitalId, period)
    if (snapshot.isEmpty()) return live
    return live.mapValues { (code, liveValue) -> snapshot[code] ?: liveValue }
  }

  private fun snapshotKpis(
    hospitalId: UUID,
    period: String,
  ): Map<String, BigDecimal> =
    snapshotRepository
      .findByHospitalIdAndPeriodOrderByMetricAsc(hospitalId, period)
      .associate { it.metric to it.value }

  private fun operationalKpis(
    hospitalId: UUID,
    period: String,
  ): Map<String, BigDecimal> {
    val (from, to) = Periods.monthWindow(period, Periods.zoneOf(zoneOf(hospitalId)))
    val admissions =
      admissionRepository
        .findAllByHospital(hospitalId)
        .count {
          val admittedAt = it.admittedAt
          admittedAt != null && !admittedAt.isBefore(from) && admittedAt.isBefore(to)
        }
    val revenue =
      invoiceRepository
        .findAllForHospital(hospitalId)
        .filter { !it.status.equals("cancelled", ignoreCase = true) && !it.issuedAt.isBefore(from) && it.issuedAt.isBefore(to) }
        .fold(BigDecimal.ZERO) { acc, invoice -> acc + invoice.totalInr }
    val labOrders =
      labOrderRepository
        .findAllForHospital(hospitalId)
        .count {
          val orderedAt = it.orderedAt
          orderedAt != null && !orderedAt.isBefore(from) && orderedAt.isBefore(to)
        }
    val beds = bedRepository.findByHospitalId(hospitalId)
    val occupied = beds.count { it.status.equals("occupied", ignoreCase = true) }
    val occupancy =
      if (beds.isEmpty()) {
        BigDecimal.ZERO
      } else {
        BigDecimal.valueOf(occupied.toLong() * 100).divide(BigDecimal.valueOf(beds.size.toLong()), 2, RoundingMode.HALF_UP)
      }
    return mapOf(
      "ADMISSIONS" to BigDecimal.valueOf(admissions.toLong()),
      "REVENUE_INR" to revenue.setScale(2, RoundingMode.HALF_UP),
      "LAB_ORDERS" to BigDecimal.valueOf(labOrders.toLong()),
      "BED_OCCUPANCY_PCT" to occupancy.setScale(2, RoundingMode.HALF_UP),
    )
  }

  private fun zoneOf(hospitalId: UUID): String? = hospitalRepository.findById(hospitalId).map { it.timezone }.orElse(null)

  private fun requirePeriod(period: String) {
    if (!PERIOD.matches(period)) throw IllegalArgumentException("BI_PERIOD_INVALID")
  }

  private fun escape(value: String?): String =
    (value ?: "")
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;")
}
