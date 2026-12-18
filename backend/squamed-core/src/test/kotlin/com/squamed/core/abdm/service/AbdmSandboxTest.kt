package com.squamed.core.abdm.service

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AbdmSandboxTest {
  @Test
  fun `abha number accepts hyphenated and plain 14 digit forms and normalizes`() {
    assertEquals("12-3456-7890-1234", AbdmAbhaService.normalizeAbhaNumber("12345678901234"))
    assertEquals("12-3456-7890-1234", AbdmAbhaService.normalizeAbhaNumber("12-3456-7890-1234"))
    assertThrows(IllegalArgumentException::class.java) { AbdmAbhaService.normalizeAbhaNumber("12345") }
  }

  @Test
  fun `abha address must look like an address`() {
    assertEquals("asha.rao@abdm", AbdmAbhaService.validateAbhaAddress(" asha.rao@abdm "))
    assertThrows(IllegalArgumentException::class.java) { AbdmAbhaService.validateAbhaAddress("not-an-address") }
  }

  @Test
  fun `status defaults to sandbox and never exposes the client secret`() {
    val config = AbdmConfig(mode = "sandbox", baseUrl = "", clientId = "", clientSecret = "super-secret", hipId = "HIP-1", defaultHiuUrl = "")
    val status = config.status()
    assertEquals("SANDBOX", status["mode"])
    assertFalse(config.isLive())
    assertTrue(status.values.none { it?.toString()?.contains("super-secret") == true })
  }

  @Test
  fun `live mode needs base url and client credentials`() {
    val missing = AbdmConfig(mode = "live", baseUrl = "", clientId = "id", clientSecret = "secret", hipId = "", defaultHiuUrl = "")
    assertFalse(missing.isLive())
    assertThrows(IllegalStateException::class.java) { missing.requireLiveReady() }
    val ready = AbdmConfig(mode = "live", baseUrl = "https://sandbox.abdm.gov.in", clientId = "id", clientSecret = "secret", hipId = "", defaultHiuUrl = "")
    assertTrue(ready.isLive())
  }
}
