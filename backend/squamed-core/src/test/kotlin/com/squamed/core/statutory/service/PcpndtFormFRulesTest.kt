package com.squamed.core.statutory.service

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class PcpndtFormFRulesTest {
  @Test
  fun `ultrasound orders require Form F`() {
    assertTrue(PcpndtFormFRules.requiresFormF("USG", "Obstetric scan"))
    assertTrue(PcpndtFormFRules.requiresFormF("ULTRASOUND", null))
    assertTrue(PcpndtFormFRules.requiresFormF("CR", "USG abdomen"))
    assertFalse(PcpndtFormFRules.requiresFormF("CR", "Chest X-ray"))
    assertEquals("FORM_F", PcpndtFormFRules.normalizeFormType(null, requiresFormF = true))
    assertThrows<IllegalArgumentException> { PcpndtFormFRules.normalizeFormType("FORM_C", requiresFormF = true) }
  }
}
