package com.squamed.core.billing.service

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.math.BigDecimal

class DepositAndPackageRulesTest {
  @Test
  fun `deposit application only consumes invoice due and keeps excess available`() {
    val result = DepositMath.apply(BigDecimal("1000.00"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal("400.00"))
    assertEquals(BigDecimal("400.00"), result.appliedInr)
    assertEquals(BigDecimal("600.00"), result.remainingInr)
    assertEquals("held", result.status)

    val full = DepositMath.apply(BigDecimal("1000.00"), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal("1500.00"))
    assertEquals(BigDecimal("1000.00"), full.appliedInr)
    assertEquals(BigDecimal("0.00"), full.remainingInr)
    assertEquals("applied", full.status)
  }

  @Test
  fun `deposit refund rejects invalid and excess amounts`() {
    assertThrows<IllegalArgumentException> { DepositMath.validateRefund(BigDecimal.ZERO, BigDecimal("100.00")) }
    assertThrows<IllegalArgumentException> { DepositMath.validateRefund(BigDecimal("100.01"), BigDecimal("100.00")) }
    DepositMath.validateRefund(BigDecimal("100.00"), BigDecimal("100.00"))
  }

  @Test
  fun `package classifier nets included, excludes excluded and blocks deviations`() {
    assertEquals(
      PackageBillingRules.Disposition.INCLUDED,
      PackageBillingRules.classify("Room rent", "ROOM-DELUXE", "room", "Room rent, nursing", "Implants"),
    )
    assertEquals(
      PackageBillingRules.Disposition.EXCLUDED,
      PackageBillingRules.classify("Implant", "IMP-1", "implant", "Room rent", "Implants"),
    )
    assertEquals(
      PackageBillingRules.Disposition.DEVIATION,
      PackageBillingRules.classify("MRI scan", "MRI", "imaging", "Room rent", "Implants"),
    )
    assertEquals(
      PackageBillingRules.Disposition.ALLOWED,
      PackageBillingRules.classify("MRI scan", "MRI", "imaging", "Room rent", "Implants", deviationAllowed = true),
    )
    assertEquals(
      PackageBillingRules.Disposition.ALLOWED,
      PackageBillingRules.classify("Package: CABG", "PACKAGE-CABG", "package", "Room rent", "Implants"),
    )
  }
}
