package com.squamed.core.platformops.service

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class AlertEvaluationServiceTest {
  @Test
  fun comparisonsMatchRuleSemantics() {
    val ten = BigDecimal("10")
    val five = BigDecimal("5")
    assertTrue(AlertEvaluationService.matches(ten, five, "GT"))
    assertFalse(AlertEvaluationService.matches(five, five, "GT"))
    assertTrue(AlertEvaluationService.matches(five, five, "GTE"))
    assertTrue(AlertEvaluationService.matches(five, ten, "LT"))
    assertTrue(AlertEvaluationService.matches(five, five, "LTE"))
    assertFalse(AlertEvaluationService.matches(ten, five, "UNKNOWN"))
  }
}
