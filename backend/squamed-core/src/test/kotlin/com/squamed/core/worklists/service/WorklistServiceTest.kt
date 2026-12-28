package com.squamed.core.worklists.service

import com.squamed.core.identity.security.SquamedPermissionEvaluator
import com.squamed.core.identity.security.SquamedPrincipal
import io.mockk.every
import io.mockk.mockk
import jakarta.persistence.EntityManager
import jakarta.persistence.Query
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.test.util.ReflectionTestUtils
import java.sql.Timestamp
import java.time.Instant
import java.util.UUID

class WorklistServiceTest {
  private val entityManager = mockk<EntityManager>(relaxed = true)
  private val query = mockk<Query>(relaxed = true)
  private val service = WorklistService()
  private val hospitalId = UUID.randomUUID()
  private val doctorId = UUID.randomUUID()
  private val patientId = UUID.randomUUID()

  @BeforeEach
  fun setUp() {
    ReflectionTestUtils.setField(service, "entityManager", entityManager)
    every { entityManager.createNativeQuery(any<String>()) } returns query
  }

  @Test
  fun `doctor OPD worklist maps encounter context and links to consult`() {
    val encounterId = UUID.randomUUID()
    val startedAt = Timestamp.from(Instant.parse("2026-12-27T04:00:00Z"))
    every { query.resultList } returns
      listOf(
        arrayOf<Any?>(
          encounterId,
          patientId,
          "MRN-7",
          "Asha Rao",
          "outpatient",
          "in-progress",
          "Fever",
          "3 days",
          startedAt,
          "V-1001",
          "checked-in",
        ),
      )

    val rows = service.doctorOpd(hospitalId, doctorId)

    assertEquals(1, rows.size)
    val row = rows.single()
    assertEquals("doctor-opd", row.kind)
    assertEquals("Asha Rao", row.title)
    assertEquals("MRN-7", row.mrn)
    assertEquals(patientId, row.patientId)
    assertEquals("in-progress", row.status)
    assertEquals("V-1001", row.reference)
    assertEquals("/consult", row.deepLink)
    assertEquals("Visit: V-1001 | outpatient | Fever", row.subtitle)
  }

  @Test
  fun `doctor role defaults summary ordering to doctor OPD`() {
    val principal = SquamedPrincipal(doctorId, UUID.randomUUID(), hospitalId, "jti")
    val evaluator = mockk<SquamedPermissionEvaluator>()
    every { evaluator.check(any(), any()) } returns true
    every { evaluator.hasRole(principal, any()) } answers {
      firstArg<SquamedPrincipal>()
      secondArg<String>() == "DOCTOR"
    }
    every { query.singleResult } returns 0L

    val summary = service.summary(hospitalId, principal, evaluator)

    assertEquals("doctor-opd", summary.worklists.first().kind)
    assertEquals("/worklists?tab=doctor-opd", summary.worklists.first().href)
  }
}
