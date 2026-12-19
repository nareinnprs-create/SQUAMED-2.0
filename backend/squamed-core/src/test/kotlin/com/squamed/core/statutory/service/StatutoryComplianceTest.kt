package com.squamed.core.statutory.service

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant

class StatutoryComplianceTest {
  @Test
  fun `bmw category maps to colour bin with black fallback`() {
    assertEquals("YELLOW", StatutoryService.defaultBinColor("yellow"))
    assertEquals("RED", StatutoryService.defaultBinColor("RED"))
    assertEquals("BLACK", StatutoryService.defaultBinColor("GENERAL"))
  }

  @Test
  fun `iso reporting week is formatted for IDSP`() {
    val week = StatutoryService.isoWeek(Instant.parse("2026-12-19T00:00:00Z"))
    assertTrue(Regex("^\\d{4}-W\\d{2}$").matches(week), "unexpected reporting week: $week")
  }

  @Test
  fun `csv escapes commas quotes and newlines`() {
    val csv = StatutoryFormats.csv(listOf("a", "b"), listOf(listOf("x,y", "he said \"hi\"\nnext")))
    assertEquals("a,b", csv.lineSequence().first())
    assertTrue(csv.contains("\"x,y\""))
    assertTrue(csv.contains("\"he said \"\"hi\"\"\nnext\""))
  }
}
