package com.squamed.core.commandcentre.service

import com.squamed.core.commandcentre.api.BedsSectionView
import com.squamed.core.commandcentre.api.BillingSectionView
import com.squamed.core.commandcentre.api.CommandCentreAlertView
import com.squamed.core.commandcentre.api.EmergencySectionView
import com.squamed.core.commandcentre.api.HandoffsSectionView
import com.squamed.core.commandcentre.api.OtSectionView
import com.squamed.core.commandcentre.api.PharmacySectionView
import com.squamed.core.commandcentre.api.QualitySectionView
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class CommandCentreServiceTest {
  @Test
  fun `alerts rank critical before warning before info then by count`() {
    val ranked =
      CommandCentreService.rankAlerts(
        listOf(
          CommandCentreAlertView("i1", "info", "ot", "Info", "detail", 5, "/surgery"),
          CommandCentreAlertView("w1", "warning", "pharmacy", "Warn small", "detail", 2, "/pharmacy"),
          CommandCentreAlertView("c1", "critical", "beds", "Crit small", "detail", 1, "/ward"),
          CommandCentreAlertView("w2", "warning", "handoffs", "Warn big", "detail", 9, "/handoffs"),
          CommandCentreAlertView("c2", "critical", "emergency", "Crit big", "detail", 4, "/emergency"),
        ),
      )
    assertEquals(listOf("c2", "c1", "w2", "w1", "i1"), ranked.map { it.id })
  }

  @Test
  fun `deriveAlerts raises thresholds and omits clean sections`() {
    val alerts =
      CommandCentreService.deriveAlerts(
        beds = BedsSectionView(total = 100, occupied = 92, available = 8, occupancyPct = 92.0),
        emergency = EmergencySectionView(activeRegistrations = 6, triagePending = 3, criticalEsi = 1),
        ot = OtSectionView(todayCases = 4, scheduled = 3, inProgress = 1),
        handoffs = HandoffsSectionView(pending = 5, accepted = 2, overdue = 1, byTargetDepartment = emptyMap()),
        pharmacy = PharmacySectionView(0, 0, 11, BigDecimal.ZERO),
        billing = BillingSectionView(0, BigDecimal.ZERO, 2, BigDecimal("1500.50")),
        quality = QualitySectionView(openIncidents = 0, openCapa = 2),
      )

    assertEquals("critical", alerts.first().severity)
    assertTrue(alerts.any { it.id == "beds-occupancy" && it.severity == "critical" })
    assertTrue(alerts.any { it.id == "ed-critical-esi" && it.severity == "critical" })
    assertTrue(alerts.any { it.id == "ed-triage-pending" && it.severity == "warning" })
    assertTrue(alerts.any { it.id == "handoffs-overdue" && it.severity == "critical" })
    assertTrue(alerts.any { it.id == "billing-outstanding" && it.detail.contains("1500.50") })
    assertTrue(alerts.any { it.id == "quality-capa" && it.severity == "info" })
    assertTrue(alerts.none { it.id == "pharmacy-low-stock" })
    assertTrue(alerts.none { it.id == "quality-incidents" })
    val ranks = alerts.map { mapOf("critical" to 0, "warning" to 1, "info" to 2).getValue(it.severity) }
    assertEquals(ranks.sorted(), ranks)
  }

  @Test
  fun `clean hospital produces no alerts`() {
    val alerts =
      CommandCentreService.deriveAlerts(
        beds = BedsSectionView(10, 2, 8, 20.0),
        emergency = EmergencySectionView(0, 0, 0),
        ot = OtSectionView(0, 0, 0),
        handoffs = HandoffsSectionView(0, 0, 0, emptyMap()),
        pharmacy = PharmacySectionView(0, 0, 11, BigDecimal.ZERO),
        billing = BillingSectionView(0, BigDecimal.ZERO, 0, BigDecimal.ZERO),
        quality = QualitySectionView(0, 0),
      )
    assertTrue(alerts.isEmpty())
  }
}
