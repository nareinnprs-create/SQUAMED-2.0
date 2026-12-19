package com.squamed.core.medsafety

import com.squamed.core.medsafety.domain.IndiaDrugRules
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class IndiaDrugRulesTest {
  @Test
  fun classifiesHighAlertChemoAndRestrictedAntibiotics() {
    assertTrue(IndiaDrugRules.isHighAlert("Injection Insulin Glargine"))
    assertTrue(IndiaDrugRules.isChemo("Inj Doxorubicin 50 mg"))
    assertFalse(IndiaDrugRules.isChemo("Paracetamol 650 mg"))
    assertTrue(IndiaDrugRules.isRestrictedAntibiotic("Inj Meropenem 1 g"))
    assertTrue(IndiaDrugRules.isAntibiotic("Dolo", flaggedAntibiotic = false).not())
    assertTrue(IndiaDrugRules.isAntibiotic("Amoxicillin Clavulanate 625 mg"))
    assertEquals("H1", IndiaDrugRules.scheduleClass("Schedule H1"))
    assertEquals("H", IndiaDrugRules.scheduleClass("h"))
    assertEquals("OTC", IndiaDrugRules.scheduleClass(null))
    assertTrue(IndiaDrugRules.scheduleNotation("H")!!.contains("Schedule H"))
  }
}
