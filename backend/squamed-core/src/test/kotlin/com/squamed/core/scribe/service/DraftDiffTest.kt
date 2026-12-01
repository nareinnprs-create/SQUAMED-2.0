package com.squamed.core.scribe.service

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * 05.02: the critical-field gate could not count anything because a correction recorded only "N characters
 * changed". These are the rules that make it countable, and they are deliberately narrow: a dose or a
 * measurement moving is critical; reworded prose is not.
 */
class DraftDiffTest {
  private val draft =
    """
    SOAP NOTE - AI DRAFT (unverified, for clinician review)

    CHIEF COMPLAINT: chest pain

    SUBJECTIVE
    Patient reports chest pain since morning.

    OBJECTIVE
    BP 140/90 mmHg, temperature 37.2 C.

    ASSESSMENT
    Assessment pending clinician sign-off.

    PLAN
    - Investigations: as ordered
    - Medications: reconcile before discharge
    """.trimIndent()

  @Test
  fun `identical drafts have no changed section`() {
    assertEquals(emptyList<String>(), DraftDiff.changedSections(draft, draft))
    assertFalse(DraftDiff.touchesClinicalMeasure(draft, draft))
  }

  @Test
  fun `a changed section is named`() {
    val edited = draft.replace("BP 140/90 mmHg, temperature 37.2 C.", "BP 140/90 mmHg, temperature 38.4 C.")
    assertEquals(listOf("OBJECTIVE"), DraftDiff.changedSections(draft, edited))
  }

  @Test
  fun `a corrected measurement is critical`() {
    val edited = draft.replace("BP 140/90 mmHg", "BP 160/95 mmHg")
    assertTrue(DraftDiff.touchesClinicalMeasure(draft, edited))
  }

  @Test
  fun `a corrected dose is critical`() {
    val withDose = draft.replace("- Medications: reconcile before discharge", "- Medications: amoxicillin 500 mg TDS")
    val corrected = withDose.replace("500 mg", "250 mg")
    assertEquals(listOf("PLAN"), DraftDiff.changedSections(withDose, corrected))
    assertTrue(DraftDiff.touchesClinicalMeasure(withDose, corrected))
  }

  @Test
  fun `reworded prose with the same numbers is not critical`() {
    val edited = draft.replace("Patient reports chest pain since morning.", "Chest pain, onset this morning.")
    assertEquals(listOf("SUBJECTIVE"), DraftDiff.changedSections(draft, edited))
    assertFalse(DraftDiff.touchesClinicalMeasure(draft, edited))
  }

  @Test
  fun `added prose without numbers is not critical`() {
    val edited = draft.replace("Patient reports chest pain since morning.", "Patient reports chest pain since morning. Denies radiation.")
    assertFalse(DraftDiff.touchesClinicalMeasure(draft, edited))
  }

  @Test
  fun `the chief complaint is a field of its own`() {
    val edited = draft.replace("CHIEF COMPLAINT: chest pain", "CHIEF COMPLAINT: shortness of breath")
    assertEquals(listOf("CHIEF COMPLAINT"), DraftDiff.changedSections(draft, edited))
    assertFalse(DraftDiff.touchesClinicalMeasure(draft, edited))
  }
}
