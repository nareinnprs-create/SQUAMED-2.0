package com.squamed.core.integrationhub.service

import com.squamed.core.integrationhub.config.IntegrationCatalog
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ResidencyServiceTest {
  @Test
  fun recognisesIndiaRegions() {
    assertTrue(ResidencyService.isIndiaRegion("ap-south-1"))
    assertTrue(ResidencyService.isIndiaRegion("Mumbai"))
    assertTrue(ResidencyService.isIndiaRegion("in-west-1"))
    assertFalse(ResidencyService.isIndiaRegion("ap-northeast-2"))
    assertFalse(ResidencyService.isIndiaRegion(""))
  }

  @Test
  fun verdictDistinguishesPassPartialFail() {
    val ok = ResidencyCheck("REGION", true, "ok")
    val bad = ResidencyCheck("REGION", false, "outside India")
    val nonBlocking = ResidencyCheck("TELEMETRY", false, "external", blocking = false)
    assertEquals("PASS", ResidencyService.verdictFor(listOf(ok), emptyList()))
    assertEquals("PARTIAL", ResidencyService.verdictFor(listOf(ok), listOf("hosting constraint")))
    assertEquals("PARTIAL", ResidencyService.verdictFor(listOf(ok, nonBlocking), emptyList()))
    assertEquals("FAIL", ResidencyService.verdictFor(listOf(ok, bad), listOf("constraint")))
  }

  @Test
  fun catalogCoversRequiredIndiaIntegrations() {
    val required = setOf("ABDM", "ABHA", "HFR", "HPR", "NHCX", "ESANJEEVANI", "IRP", "UPI", "SMS", "WHATSAPP", "EMAIL", "PACS", "LIS")
    required.forEach { code -> assertNotNull(IntegrationCatalog.find(code), "missing $code") }
    IntegrationCatalog.specs.forEach { spec ->
      assertTrue(spec.samplePayload.isNotEmpty(), "empty payload for ${spec.code}")
      assertTrue(spec.envVars.isNotEmpty(), "no env vars for ${spec.code}")
    }
  }
}
