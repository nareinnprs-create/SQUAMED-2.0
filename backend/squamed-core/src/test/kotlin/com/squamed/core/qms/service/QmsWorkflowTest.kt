package com.squamed.core.qms.service

import com.squamed.core.qms.api.IncidentCapaDto
import com.squamed.core.qms.api.IncidentCloseDto
import com.squamed.core.qms.api.IncidentCreateDto
import com.squamed.core.qms.domain.Capa
import com.squamed.core.qms.domain.QmsIncident
import com.squamed.core.qms.domain.QmsIndicator
import com.squamed.core.qms.repository.CapaRepository
import com.squamed.core.qms.repository.QmsIncidentRepository
import com.squamed.core.qms.repository.QmsIndicatorRepository
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.util.UUID

class QmsWorkflowTest {
  private val hospitalId = UUID.randomUUID()
  private val actorId = UUID.randomUUID()

  @Test
  fun `incident can be reported, linked to a CAPA and closed`() {
    val incidentRepository = mockk<QmsIncidentRepository>(relaxed = true)
    val capaRepository = mockk<CapaRepository>(relaxed = true)
    val service = QmsIncidentService(incidentRepository, capaRepository)
    every { incidentRepository.save(any()) } answers { firstArg<QmsIncident>().also { if (it.id == null) it.id = UUID.randomUUID() } }
    every { capaRepository.findByHospitalIdAndCode(hospitalId, any()) } returns null
    every { capaRepository.save(any()) } answers { firstArg<Capa>().also { it.id = UUID.randomUUID() } }

    val incident = service.create(hospitalId, IncidentCreateDto(title = "Fall in ward", severity = "high"), actorId)
    assertEquals("HIGH", incident.severity)
    assertEquals("OPEN", incident.status)
    assertNotNull(incident.id)

    every { incidentRepository.findByIdAndHospitalId(incident.id!!, hospitalId) } returns incident
    val capa = service.createCapa(incident.id!!, hospitalId, IncidentCapaDto(correctiveAction = "Staff retraining"), actorId)
    assertEquals("CAPA-" + incident.code.removePrefix("INC-"), capa.code)
    assertEquals(incident.id, capa.incidentId)
    assertEquals(capa.id, incident.capaId)
    assertEquals("CAPA_INITIATED", incident.status)

    assertThrows(IllegalArgumentException::class.java) {
      service.close(incident.id!!, hospitalId, IncidentCloseDto(), actorId)
    }
    val closed = service.close(incident.id!!, hospitalId, IncidentCloseDto(rootCause = "Wet floor"), actorId)
    assertEquals("CLOSED", closed.status)
    assertNotNull(closed.closedAt)
  }

  @Test
  fun `indicator dashboard computes variance and achievement`() {
    val indicatorRepository = mockk<QmsIndicatorRepository>()
    val service = QmsIndicatorDashboardService(indicatorRepository)
    every { indicatorRepository.findByHospitalIdOrderByCodeAsc(hospitalId) } returns
      listOf(
        QmsIndicator(
          hospitalId = hospitalId,
          code = "HAND_HYGIENE",
          name = "Hand hygiene compliance",
          target = BigDecimal("90"),
          actual = BigDecimal("81"),
          period = "2026-12",
          status = "OFF_TRACK",
        ),
        QmsIndicator(
          hospitalId = hospitalId,
          code = "TAT",
          name = "TAT within target",
          target = BigDecimal("80"),
          actual = BigDecimal("88"),
          period = "2026-12",
          status = "ON_TRACK",
        ),
      )

    val dashboard = service.dashboard(hospitalId)
    assertEquals(2, dashboard["total"])
    assertEquals(1, dashboard["onTrack"])
    assertEquals(1, dashboard["offTrack"])
    @Suppress("UNCHECKED_CAST")
    val rows = dashboard["rows"] as List<Map<String, Any?>>
    assertEquals(BigDecimal("90.0"), rows[0]["achievementPct"])
    assertEquals(BigDecimal("-9"), rows[0]["variance"])
  }
}
