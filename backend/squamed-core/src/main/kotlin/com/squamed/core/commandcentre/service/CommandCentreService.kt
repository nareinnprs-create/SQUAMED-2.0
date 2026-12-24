package com.squamed.core.commandcentre.service

import com.squamed.core.commandcentre.api.BedsSectionView
import com.squamed.core.commandcentre.api.BillingSectionView
import com.squamed.core.commandcentre.api.CommandCentreAlertView
import com.squamed.core.commandcentre.api.CommandCentreOverviewView
import com.squamed.core.commandcentre.api.EmergencySectionView
import com.squamed.core.commandcentre.api.HandoffsSectionView
import com.squamed.core.commandcentre.api.OtSectionView
import com.squamed.core.commandcentre.api.PharmacySectionView
import com.squamed.core.commandcentre.api.QualitySectionView
import com.squamed.core.commandcentre.api.WorklistsSectionView
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.sql.Date
import java.sql.Timestamp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import kotlin.math.round

/**
 * Hospital Command Centre / digital twin read model. Aggregates existing operational tables per
 * hospital with native SQL; every section is isolated so one missing/unavailable table yields a
 * zeroed section and a note instead of failing the whole overview.
 */
@Service
class CommandCentreService(
  private val jdbc: JdbcTemplate,
) {
  fun overview(hospitalId: UUID): CommandCentreOverviewView {
    val notes = mutableListOf<String>()
    val beds = section(notes, "beds", BedsSectionView(0, 0, 0, 0.0)) { bedsSection(hospitalId) }
    val emergency = section(notes, "emergency", EmergencySectionView(0, 0, 0)) { emergencySection(hospitalId) }
    val ot = section(notes, "ot", OtSectionView(0, 0, 0)) { otSection(hospitalId) }
    val handoffs = section(notes, "handoffs", HandoffsSectionView(0, 0, 0, emptyMap())) { handoffsSection(hospitalId) }
    val pharmacy =
      section(notes, "pharmacy", PharmacySectionView(0, 0, 0, BigDecimal.ZERO)) { pharmacySection(hospitalId) }
    val billing =
      section(notes, "billing", BillingSectionView(0, BigDecimal.ZERO, 0, BigDecimal.ZERO)) { billingSection(hospitalId) }
    val quality = section(notes, "quality", QualitySectionView(0, 0)) { qualitySection(hospitalId) }
    val worklists = section(notes, "worklists", WorklistsSectionView(0)) { worklistsSection(hospitalId) }
    return CommandCentreOverviewView(
      generatedAt = Instant.now(),
      hospitalId = hospitalId,
      beds = beds,
      emergency = emergency,
      ot = ot,
      handoffs = handoffs,
      pharmacy = pharmacy,
      billing = billing,
      quality = quality,
      worklists = worklists,
      alerts = deriveAlerts(beds, emergency, ot, handoffs, pharmacy, billing, quality),
      notes = notes,
    )
  }

  fun alerts(hospitalId: UUID): List<CommandCentreAlertView> = overview(hospitalId).alerts

  private fun <T> section(
    notes: MutableList<String>,
    name: String,
    fallback: T,
    block: () -> T,
  ): T =
    try {
      block()
    } catch (_: Exception) {
      notes += "$name unavailable"
      fallback
    }

  private fun bedsSection(hospitalId: UUID): BedsSectionView {
    val total = count("SELECT count(*) FROM hospital_config.bed WHERE hospital_id = ?", hospitalId)
    val occupied =
      count("SELECT count(*) FROM hospital_config.bed WHERE hospital_id = ? AND status = 'occupied'", hospitalId)
    val available =
      count("SELECT count(*) FROM hospital_config.bed WHERE hospital_id = ? AND status = 'available'", hospitalId)
    val pct = if (total > 0) round((occupied.toDouble() * 1000.0) / total) / 10.0 else 0.0
    return BedsSectionView(total = total, occupied = occupied, available = available, occupancyPct = pct)
  }

  private fun emergencySection(hospitalId: UUID): EmergencySectionView {
    val activeSql =
      """
      SELECT count(*) FROM emergency.emergency_registration
      WHERE hospital_id = ?
        AND status NOT IN ('discharged', 'admitted', 'brought_dead', 'doa', 'deceased')
      """.trimIndent()
    val triagePendingSql =
      """
      SELECT count(*) FROM emergency.emergency_registration
      WHERE hospital_id = ?
        AND status NOT IN ('discharged', 'admitted', 'brought_dead', 'doa', 'deceased')
        AND triage_esi IS NULL
      """.trimIndent()
    val criticalSql =
      """
      SELECT count(*) FROM emergency.emergency_registration
      WHERE hospital_id = ?
        AND status NOT IN ('discharged', 'admitted', 'brought_dead', 'doa', 'deceased')
        AND triage_esi IS NOT NULL AND triage_esi <= 2
      """.trimIndent()
    return EmergencySectionView(
      activeRegistrations = count(activeSql, hospitalId),
      triagePending = count(triagePendingSql, hospitalId),
      criticalEsi = count(criticalSql, hospitalId),
    )
  }

  private fun otSection(hospitalId: UUID): OtSectionView {
    val (from, to) = dayWindow()
    val base =
      "FROM surgery.surgery_schedule WHERE hospital_id = ? AND scheduled_start_at >= ? AND scheduled_start_at < ?"
    val todayCases = count("SELECT count(*) $base AND status <> 'cancelled'", hospitalId, from, to)
    val scheduled =
      count(
        "SELECT count(*) $base AND status IN ('scheduled', 'confirmed', 'checklist_done')",
        hospitalId,
        from,
        to,
      )
    val inProgress = count("SELECT count(*) $base AND status IN ('started', 'in_progress')", hospitalId, from, to)
    return OtSectionView(todayCases = todayCases, scheduled = scheduled, inProgress = inProgress)
  }

  private fun handoffsSection(hospitalId: UUID): HandoffsSectionView {
    val pending = count("SELECT count(*) FROM workflow.handoff_task WHERE hospital_id = ? AND status = 'PENDING'", hospitalId)
    val accepted =
      count("SELECT count(*) FROM workflow.handoff_task WHERE hospital_id = ? AND status = 'ACCEPTED'", hospitalId)
    val overdue =
      count(
        """
        SELECT count(*) FROM workflow.handoff_task
        WHERE hospital_id = ? AND status IN ('PENDING', 'ACCEPTED')
          AND sla_due_at IS NOT NULL AND sla_due_at < ?
        """.trimIndent(),
        hospitalId,
        Timestamp.from(Instant.now()),
      )
    val byDepartment =
      jdbc
        .query(
          """
          SELECT target_department, count(*) FROM workflow.handoff_task
          WHERE hospital_id = ? AND status IN ('PENDING', 'ACCEPTED')
          GROUP BY target_department
          ORDER BY count(*) DESC, target_department ASC
          """.trimIndent(),
          { rs, _ -> rs.getString(1) to rs.getLong(2) },
          hospitalId,
        ).toMap(LinkedHashMap())
    return HandoffsSectionView(
      pending = pending,
      accepted = accepted,
      overdue = overdue,
      byTargetDepartment = byDepartment,
    )
  }

  private fun pharmacySection(hospitalId: UUID): PharmacySectionView {
    val stockAlerts =
      count(
        """
        SELECT count(*) FROM pharmacy.pharmacy_stock
        WHERE hospital_id = ? AND is_active = TRUE AND quantity_on_hand <= reorder_level
        """.trimIndent(),
        hospitalId,
      )
    val today = LocalDate.now(ZoneOffset.UTC)
    val expiringSoon =
      count(
        """
        SELECT count(*) FROM pharmacy.pharmacy_stock
        WHERE hospital_id = ? AND is_active = TRUE AND quantity_on_hand > 0
          AND expiry_date IS NOT NULL AND expiry_date >= ? AND expiry_date <= ?
        """.trimIndent(),
        hospitalId,
        Date.valueOf(today),
        Date.valueOf(today.plusDays(30)),
      )
    val satelliteLocations = count("SELECT count(*) FROM pharmacy.stock_location WHERE is_active = TRUE")
    val satelliteStockValue =
      decimal(
        """
        SELECT coalesce(sum(quantity_on_hand * unit_price), 0) FROM pharmacy.pharmacy_stock
        WHERE hospital_id = ? AND is_active = TRUE
          AND location IS NOT NULL AND upper(location) <> 'MAIN'
        """.trimIndent(),
        hospitalId,
      )
    return PharmacySectionView(
      stockAlerts = stockAlerts,
      expiringSoon = expiringSoon,
      satelliteLocations = satelliteLocations,
      satelliteStockValue = satelliteStockValue,
    )
  }

  private fun billingSection(hospitalId: UUID): BillingSectionView {
    val (from, to) = dayWindow()
    val invoicesToday =
      count(
        """
        SELECT count(*) FROM billing.invoice
        WHERE hospital_id = ? AND issued_at >= ? AND issued_at < ? AND status <> 'cancelled'
        """.trimIndent(),
        hospitalId,
        from,
        to,
      )
    val collectedToday =
      decimal(
        """
        SELECT coalesce(sum(p.amount_qar), 0) FROM billing.payment p
        JOIN billing.invoice i ON i.id = p.invoice_id
        WHERE i.hospital_id = ? AND p.status = 'completed' AND p.received_at >= ? AND p.received_at < ?
        """.trimIndent(),
        hospitalId,
        from,
        to,
      )
    val outstandingStatuses = "('unpaid', 'issued', 'partially_paid', 'partial')"
    val outstandingInvoices =
      count(
        "SELECT count(*) FROM billing.invoice WHERE hospital_id = ? AND status IN $outstandingStatuses",
        hospitalId,
      )
    val unpaidAmount =
      decimal(
        "SELECT coalesce(sum(amount_due_qar), 0) FROM billing.invoice WHERE hospital_id = ? AND status IN $outstandingStatuses",
        hospitalId,
      )
    return BillingSectionView(
      invoicesToday = invoicesToday,
      collectedToday = collectedToday,
      outstandingInvoices = outstandingInvoices,
      unpaidAmount = unpaidAmount,
    )
  }

  private fun qualitySection(hospitalId: UUID): QualitySectionView =
    QualitySectionView(
      openIncidents = count("SELECT count(*) FROM qms.incident WHERE hospital_id = ? AND status <> 'CLOSED'", hospitalId),
      openCapa = count("SELECT count(*) FROM qms.capa WHERE hospital_id = ? AND status <> 'CLOSED'", hospitalId),
    )

  private fun worklistsSection(hospitalId: UUID): WorklistsSectionView {
    val (from, to) = dayWindow()
    val total =
      count(
        """
        SELECT
          (SELECT count(*) FROM billing.invoice WHERE hospital_id = ? AND status IN ('unpaid', 'issued', 'partially_paid', 'partial')) +
          (SELECT count(*) FROM ipd.admission WHERE hospital_id = ? AND status = 'admitted') +
          (SELECT count(*) FROM surgery.surgery_schedule WHERE hospital_id = ? AND scheduled_start_at >= ? AND scheduled_start_at < ? AND status <> 'cancelled') +
          (SELECT count(*) FROM pharmacy.dispensation WHERE hospital_id = ? AND status IN ('pending', 'prepared')) +
          (SELECT count(*) FROM pharmacy.ipd_medication_order WHERE hospital_id = ? AND status IN ('PRESCRIBED', 'VERIFIED')) +
          (SELECT count(*) FROM insurance.preauth WHERE hospital_id = ? AND status IN ('REQUESTED', 'QUERIED')) +
          (SELECT count(*) FROM insurance.claim WHERE hospital_id = ? AND status IN ('ASSEMBLED', 'SUBMITTED', 'DENIED', 'QUERIED')) +
          (SELECT count(*) FROM clinical.encounter e LEFT JOIN him.coding_assignment ca ON ca.encounter_id = e.id WHERE e.hospital_id = ? AND e.status = 'completed' AND ca.id IS NULL) +
          (SELECT count(*) FROM laboratory.lab_order WHERE hospital_id = ? AND status <> 'rejected' AND result_status <> 'released') +
          (SELECT count(*) FROM radiology.rad_order WHERE hospital_id = ? AND status NOT IN ('reported', 'signed', 'cancelled'))
        """.trimIndent(),
        hospitalId,
        hospitalId,
        hospitalId,
        from,
        to,
        hospitalId,
        hospitalId,
        hospitalId,
        hospitalId,
        hospitalId,
        hospitalId,
        hospitalId,
      )
    return WorklistsSectionView(total = total)
  }

  private fun count(
    sql: String,
    vararg args: Any?,
  ): Long = jdbc.queryForObject(sql, Long::class.java, *args) ?: 0L

  private fun decimal(
    sql: String,
    vararg args: Any?,
  ): BigDecimal = jdbc.queryForObject(sql, BigDecimal::class.java, *args) ?: BigDecimal.ZERO

  private fun dayWindow(): Pair<Timestamp, Timestamp> {
    val today = LocalDate.now(ZoneOffset.UTC)
    val from = Timestamp.from(today.atStartOfDay(ZoneOffset.UTC).toInstant())
    val to = Timestamp.from(today.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant())
    return from to to
  }

  companion object {
    private val SEVERITY_RANK = mapOf("critical" to 0, "warning" to 1, "info" to 2)

    internal fun rankAlerts(alerts: List<CommandCentreAlertView>): List<CommandCentreAlertView> =
      alerts.sortedWith(
        compareBy<CommandCentreAlertView>({ SEVERITY_RANK[it.severity] ?: 3 }, { -it.count }),
      )

    internal fun deriveAlerts(
      beds: BedsSectionView,
      emergency: EmergencySectionView,
      ot: OtSectionView,
      handoffs: HandoffsSectionView,
      pharmacy: PharmacySectionView,
      billing: BillingSectionView,
      quality: QualitySectionView,
    ): List<CommandCentreAlertView> {
      val alerts = mutableListOf<CommandCentreAlertView>()
      if (beds.total > 0 && beds.occupancyPct >= 90.0) {
        alerts +=
          CommandCentreAlertView(
            id = "beds-occupancy",
            severity = "critical",
            area = "beds",
            title = "Bed capacity critical",
            detail = "${beds.occupied} of ${beds.total} beds occupied (${beds.occupancyPct}%)",
            count = beds.occupied,
            link = "/ward",
          )
      } else if (beds.total > 0 && beds.occupancyPct >= 80.0) {
        alerts +=
          CommandCentreAlertView(
            id = "beds-occupancy",
            severity = "warning",
            area = "beds",
            title = "Bed occupancy high",
            detail = "${beds.occupied} of ${beds.total} beds occupied (${beds.occupancyPct}%)",
            count = beds.occupied,
            link = "/ward",
          )
      }
      if (emergency.criticalEsi > 0) {
        alerts +=
          CommandCentreAlertView(
            id = "ed-critical-esi",
            severity = "critical",
            area = "emergency",
            title = "Critical ESI patients in ED",
            detail = "${emergency.criticalEsi} ESI 1-2 patient(s) active in emergency",
            count = emergency.criticalEsi,
            link = "/emergency",
          )
      }
      if (emergency.triagePending > 0) {
        alerts +=
          CommandCentreAlertView(
            id = "ed-triage-pending",
            severity = "warning",
            area = "emergency",
            title = "Untriaged ED arrivals",
            detail = "${emergency.triagePending} active registration(s) awaiting triage",
            count = emergency.triagePending,
            link = "/emergency",
          )
      }
      if (handoffs.overdue > 0) {
        alerts +=
          CommandCentreAlertView(
            id = "handoffs-overdue",
            severity = "critical",
            area = "handoffs",
            title = "Overdue handoffs",
            detail = "${handoffs.overdue} handoff(s) past SLA due time",
            count = handoffs.overdue,
            link = "/handoffs",
          )
      }
      if (handoffs.pending > 0) {
        alerts +=
          CommandCentreAlertView(
            id = "handoffs-pending",
            severity = "warning",
            area = "handoffs",
            title = "Pending handoffs",
            detail = "${handoffs.pending} handoff(s) awaiting acceptance",
            count = handoffs.pending,
            link = "/handoffs",
          )
      }
      if (ot.inProgress > 0) {
        alerts +=
          CommandCentreAlertView(
            id = "ot-in-progress",
            severity = "info",
            area = "ot",
            title = "Surgeries in progress",
            detail = "${ot.inProgress} of ${ot.todayCases} case(s) in theatre today",
            count = ot.inProgress,
            link = "/surgery",
          )
      }
      if (pharmacy.stockAlerts > 0) {
        alerts +=
          CommandCentreAlertView(
            id = "pharmacy-low-stock",
            severity = "warning",
            area = "pharmacy",
            title = "Low stock alerts",
            detail = "${pharmacy.stockAlerts} stock line(s) at or below reorder level",
            count = pharmacy.stockAlerts,
            link = "/pharmacy",
          )
      }
      if (pharmacy.expiringSoon > 0) {
        alerts +=
          CommandCentreAlertView(
            id = "pharmacy-expiring",
            severity = "warning",
            area = "pharmacy",
            title = "Medicines expiring soon",
            detail = "${pharmacy.expiringSoon} batch(es) expiring within 30 days",
            count = pharmacy.expiringSoon,
            link = "/pharmacy",
          )
      }
      if (billing.outstandingInvoices > 0 && billing.unpaidAmount > BigDecimal.ZERO) {
        alerts +=
          CommandCentreAlertView(
            id = "billing-outstanding",
            severity = "warning",
            area = "billing",
            title = "Outstanding invoices",
            detail = "${billing.outstandingInvoices} invoice(s) with INR ${billing.unpaidAmount.toPlainString()} unpaid",
            count = billing.outstandingInvoices,
            link = "/billing",
          )
      }
      if (quality.openIncidents > 0) {
        alerts +=
          CommandCentreAlertView(
            id = "quality-incidents",
            severity = "warning",
            area = "quality",
            title = "Open quality incidents",
            detail = "${quality.openIncidents} incident(s) not yet closed",
            count = quality.openIncidents,
            link = "/quality",
          )
      }
      if (quality.openCapa > 0) {
        alerts +=
          CommandCentreAlertView(
            id = "quality-capa",
            severity = "info",
            area = "quality",
            title = "Open CAPA actions",
            detail = "${quality.openCapa} corrective/preventive action(s) open",
            count = quality.openCapa,
            link = "/quality",
          )
      }
      return rankAlerts(alerts)
    }
  }
}
