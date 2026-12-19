package com.squamed.core.hr.service

import com.squamed.core.hr.domain.ProfessionalTaxSlab
import com.squamed.core.hr.domain.StatutorySetting
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.util.UUID

class HrStatutoryMathTest {
  @Test
  fun `professional tax picks state slab and gender exemption`() {
    val slabs =
      listOf(
        ProfessionalTaxSlab(state = "MAHARASHTRA", gender = "MALE", minAmount = BigDecimal("0"), maxAmount = BigDecimal("10000"), monthlyPt = BigDecimal("0")),
        ProfessionalTaxSlab(state = "MAHARASHTRA", gender = "MALE", minAmount = BigDecimal("10000.01"), maxAmount = null, monthlyPt = BigDecimal("200")),
        ProfessionalTaxSlab(state = "MAHARASHTRA", gender = "FEMALE", minAmount = BigDecimal("0"), maxAmount = null, monthlyPt = BigDecimal("0")),
      )
    val setting = StatutorySetting(hospitalId = UUID.randomUUID())
    assertEquals(0, HrStatutoryMath.ptFor(slabs, "MALE", BigDecimal("9000"), setting).compareTo(BigDecimal.ZERO))
    assertEquals(0, HrStatutoryMath.ptFor(slabs, "MALE", BigDecimal("30000"), setting).compareTo(BigDecimal("200")))
    assertEquals(0, HrStatutoryMath.ptFor(slabs, "FEMALE", BigDecimal("30000"), setting).compareTo(BigDecimal.ZERO))
  }

  @Test
  fun `section 194j uses ten percent with pan and twenty without pan`() {
    assertEquals(0, HrStatutoryMath.tds194j(BigDecimal("100000"), "ABCDE1234F", BigDecimal("10")).compareTo(BigDecimal("10000.00")))
    assertEquals(0, HrStatutoryMath.tds194j(BigDecimal("100000"), null, BigDecimal("10")).compareTo(BigDecimal("20000.00")))
  }
}
