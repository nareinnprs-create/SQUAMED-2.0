package com.squamed.core.receptionqueue.service

import com.squamed.core.receptionqueue.domain.OpdFeeRule
import com.squamed.core.receptionqueue.domain.VisitRegistration
import com.squamed.core.receptionqueue.repository.OpdFeeRuleRepository
import com.squamed.core.receptionqueue.repository.VisitRegistrationRepository
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

class OpdFeeServiceTest {
  private val ruleRepository = mockk<OpdFeeRuleRepository>()
  private val visitRepository = mockk<VisitRegistrationRepository>()
  private lateinit var service: OpdFeeService

  private val hospitalId = UUID.randomUUID()
  private val patientId = UUID.randomUUID()
  private val departmentId = UUID.randomUUID()
  private val doctorId = UUID.randomUUID()
  private val now = Instant.parse("2026-12-19T09:00:00Z")

  @BeforeEach
  fun setUp() {
    service = OpdFeeService(ruleRepository, visitRepository)
  }

  @Test
  fun `new case charges doctor rule consultation and case paper fee`() {
    every { visitRepository.findByPatientId(hospitalId, patientId) } returns emptyList()
    val rule =
      OpdFeeRule(
        hospitalId = hospitalId,
        departmentId = departmentId,
        doctorId = doctorId,
        caseType = "new_case",
        consultationFeeInr = BigDecimal("500.00"),
        casePaperFeeInr = BigDecimal("50.00"),
      )
    every { ruleRepository.findByHospitalIdAndActiveTrue(hospitalId) } returns listOf(rule)

    val quote =
      service.quote(
        patientId = patientId,
        hospitalId = hospitalId,
        departmentId = departmentId,
        doctorId = doctorId,
        visitType = "outpatient",
        requestedCaseType = "new_case",
        now = now,
      )

    assertEquals("new_case", quote.caseType)
    assertEquals(BigDecimal("550.00"), quote.totalFeeInr)
    assertFalse(quote.feeWaived)
  }

  @Test
  fun `follow-up within free window is waived and linked to prior visit`() {
    val prior =
      VisitRegistration(
        hospitalId = hospitalId,
        patientId = patientId,
        visitNumber = "VN-2026-0001",
        departmentId = departmentId,
        doctorId = doctorId,
        registrationStartedAt = now.minusSeconds(3 * 86_400),
      ).also {
        it.id = UUID.randomUUID()
        it.createdAt = now.minusSeconds(3 * 86_400)
      }
    every { visitRepository.findByPatientId(hospitalId, patientId) } returns listOf(prior)
    every { ruleRepository.findByHospitalIdAndActiveTrue(hospitalId) } returns emptyList()

    val quote =
      service.quote(
        patientId = patientId,
        hospitalId = hospitalId,
        departmentId = departmentId,
        doctorId = doctorId,
        visitType = "follow-up",
        requestedCaseType = null,
        now = now,
      )

    assertEquals("follow_up", quote.caseType)
    assertTrue(quote.feeWaived)
    assertEquals(BigDecimal.ZERO, quote.totalFeeInr)
    assertEquals(prior.id, quote.followUpOf)
  }

  @Test
  fun `old case auto-detected outside free window charges old case rule`() {
    val prior =
      VisitRegistration(
        hospitalId = hospitalId,
        patientId = patientId,
        visitNumber = "VN-2026-0002",
        departmentId = departmentId,
        doctorId = doctorId,
        registrationStartedAt = now.minusSeconds(15 * 86_400),
      ).also {
        it.id = UUID.randomUUID()
        it.createdAt = now.minusSeconds(15 * 86_400)
      }
    val rule =
      OpdFeeRule(
        hospitalId = hospitalId,
        departmentId = departmentId,
        caseType = "old_case",
        consultationFeeInr = BigDecimal("200.00"),
        casePaperFeeInr = BigDecimal("0.00"),
        freeFollowUpDays = 7,
      )
    every { visitRepository.findByPatientId(hospitalId, patientId) } returns listOf(prior)
    every { ruleRepository.findByHospitalIdAndActiveTrue(hospitalId) } returns listOf(rule)

    val quote =
      service.quote(
        patientId = patientId,
        hospitalId = hospitalId,
        departmentId = departmentId,
        doctorId = null,
        visitType = "outpatient",
        requestedCaseType = null,
        now = now,
      )

    assertEquals("old_case", quote.caseType)
    assertFalse(quote.feeWaived)
    assertEquals(BigDecimal("200.00"), quote.totalFeeInr)
    assertEquals(prior.id, quote.followUpOf)
  }
}
