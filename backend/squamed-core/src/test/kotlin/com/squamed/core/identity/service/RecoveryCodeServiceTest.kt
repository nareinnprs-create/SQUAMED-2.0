package com.squamed.core.identity.service

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RecoveryCodeServiceTest {
  @Test
  fun generatesTenUniqueWellFormedCodes() {
    val codes = RecoveryCodeService.generateCodes()
    assertEquals(10, codes.size)
    assertEquals(10, codes.toSet().size)
    codes.forEach { code ->
      assertTrue(Regex("^[A-Z0-9]{4}-[A-Z0-9]{4}$").matches(code), "bad code: $code")
    }
  }

  @Test
  fun normalizesAndHashesCodesDeterministically() {
    val raw = " abcd-2345 "
    assertEquals("ABCD-2345", RecoveryCodeService.normalize(raw))
    assertEquals(RecoveryCodeService.hash("ABCD-2345"), RecoveryCodeService.hash("abcd-2345"))
    assertNotEquals(RecoveryCodeService.hash("ABCD-2345"), RecoveryCodeService.hash("ABCD-2346"))
  }
}
