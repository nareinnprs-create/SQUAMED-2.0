package com.squamed.core.ai.service

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class IndianAiTemplatesTest {
  @Test
  fun normalisesIndianLocalesAndFallsBackToEnglish() {
    assertEquals("hi", IndianLanguages.normalize("hi-IN"))
    assertEquals("ta", IndianLanguages.normalize("ta_IN"))
    assertEquals("en", IndianLanguages.normalize("fr"))
    assertEquals("en", IndianLanguages.normalize(null))
    assertTrue(IndianLanguages.label("hi", "title").contains("डिस्चार्ज"))
    assertTrue(IndianLanguages.label("ta", "title").contains("வெளியேற்ற"))
    assertEquals("DISCHARGE SUMMARY", IndianLanguages.label("unknown", "title"))
  }

  @Test
  fun redactsIndianDirectIdentifiersBeforeProviderDispatch() {
    val redactor = PromptRedactor()
    val result = redactor.redact("Aadhaar 1234 5678 9012, ABHA 12-3456-7890-1234, PAN ABCDE1234F, mobile +91 9876543210")
    assertTrue(result.redacted)
    assertTrue(result.hits >= 4)
    assertFalse(result.text.contains("1234 5678 9012"))
    assertFalse(result.text.contains("ABCDE1234F"))
    assertFalse(result.text.contains("9876543210"))
  }
}
