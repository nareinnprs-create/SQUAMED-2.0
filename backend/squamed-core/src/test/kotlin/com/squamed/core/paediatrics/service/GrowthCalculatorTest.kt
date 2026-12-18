package com.squamed.core.paediatrics.service

import com.squamed.core.paediatrics.api.ImmunisationRecordView
import com.squamed.core.paediatrics.domain.ImmunisationRecord
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class GrowthCalculatorTest {
  @Test
  fun `calculates age in months from date of birth`() {
    val months = GrowthCalculator.ageMonthsAt(LocalDate.of(2024, 6, 15), LocalDate.of(2026, 12, 19))
    assertEquals(30, months)
  }

  @Test
  fun `computes bmi and growth status for a toddler`() {
    val result = GrowthCalculator.calculate(24, 12.2, 87.8)
    assertNotNull(result.bmi)
    assertEquals(15.8, result.bmi!!, 0.1)
    assertEquals("normal", result.growthStatus)
    assertTrue(result.bmiPercentile!! in 40.0..60.0)
  }

  @Test
  fun `flags underweight toddler by weight for age`() {
    val result = GrowthCalculator.calculate(12, 6.0, 72.0)
    assertEquals("underweight", result.growthStatus)
    assertTrue(result.weightForAgePercentile!! < 3.0)
  }

  @Test
  fun `immunisation status tracks due overdue and administered`() {
    val today = LocalDate.of(2026, 12, 19)
    val overdue =
      ImmunisationRecord(
        hospitalId = java.util.UUID.randomUUID(),
        patientId = java.util.UUID.randomUUID(),
        vaccineCode = "MR",
        vaccineName = "Measles-rubella",
        dueDate = today.minusDays(10),
      )
    val due =
      ImmunisationRecord(
        hospitalId = java.util.UUID.randomUUID(),
        patientId = java.util.UUID.randomUUID(),
        vaccineCode = "DPT",
        vaccineName = "DPT booster",
        dueDate = today.plusDays(3),
      )
    val upcoming =
      ImmunisationRecord(
        hospitalId = java.util.UUID.randomUUID(),
        patientId = java.util.UUID.randomUUID(),
        vaccineCode = "TD",
        vaccineName = "Td",
        dueDate = today.plusDays(60),
      )
    val administered =
      ImmunisationRecord(
        hospitalId = java.util.UUID.randomUUID(),
        patientId = java.util.UUID.randomUUID(),
        vaccineCode = "MR",
        vaccineName = "Measles-rubella",
        dueDate = today.minusDays(10),
        administeredDate = today,
        status = "administered",
      )

    assertEquals("overdue", ImmunisationRecordView.from(overdue, today).status)
    assertEquals("due", ImmunisationRecordView.from(due, today).status)
    assertEquals("upcoming", ImmunisationRecordView.from(upcoming, today).status)
    assertEquals("administered", ImmunisationRecordView.from(administered, today).status)
  }
}
