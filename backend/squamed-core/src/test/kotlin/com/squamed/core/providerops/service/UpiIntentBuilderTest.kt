package com.squamed.core.providerops.service

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class UpiIntentBuilderTest {
  @Test
  fun `builds valid encoded UPI intent URI with amount note and ref`() {
    val uri =
      UpiIntentBuilder.build(
        vpa = "hospital@bank",
        payeeName = "Squamed Hospital",
        amountInr = BigDecimal("1250.5"),
        note = "Invoice INV 001",
        ref = "INV-001",
      )
    assertEquals(
      "upi://pay?pa=hospital%40bank&pn=Squamed%20Hospital&am=1250.50&cu=INR&tn=Invoice%20INV%20001&tr=INV-001",
      uri,
    )
    assertTrue(uri.startsWith("upi://pay?"))
  }

  @Test
  fun `uses explicit sandbox vpa fallback when blank`() {
    val uri = UpiIntentBuilder.build(vpa = " ", payeeName = "", amountInr = BigDecimal("10"))
    assertTrue(uri.contains("pa=sandbox%40upi"))
    assertTrue(uri.contains("am=10.00"))
  }
}
