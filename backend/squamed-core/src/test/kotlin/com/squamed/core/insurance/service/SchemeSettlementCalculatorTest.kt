package com.squamed.core.insurance.service

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class SchemeSettlementCalculatorTest {
  @Test
  fun `applies room rent cap, deductible and co-pay to payable amount`() {
    val result =
      SchemeSettlementCalculator.calculate(
        grossInr = BigDecimal("100000.00"),
        roomRentInr = BigDecimal("20000.00"),
        terms =
          SchemeSettlementCalculator.Terms(
            coPayPct = BigDecimal("10"),
            deductibleInr = BigDecimal("5000.00"),
            subLimitInr = BigDecimal("80000.00"),
            roomRentCapInr = BigDecimal("10000.00"),
          ),
      )
    // gross 100000 - room excess 10000 = 90000; sub-limit excess 10000 -> 80000;
    // deductible 5000 -> 75000; co-pay 10% = 7500 -> payable 67500.
    assertEquals(BigDecimal("67500.00"), result.payableInr)
    assertEquals(BigDecimal("32500.00"), result.patientShareInr)
    assertEquals(BigDecimal("10000.00"), result.roomRentExcessInr)
    assertEquals(BigDecimal("10000.00"), result.subLimitExcessInr)
    assertEquals(BigDecimal("5000.00"), result.deductibleAppliedInr)
    assertEquals(BigDecimal("7500.00"), result.coPayInr)
  }

  @Test
  fun `deductible cannot exceed eligible amount`() {
    val result =
      SchemeSettlementCalculator.calculate(
        grossInr = BigDecimal("2000.00"),
        roomRentInr = BigDecimal.ZERO,
        terms = SchemeSettlementCalculator.Terms(deductibleInr = BigDecimal("5000.00")),
      )
    assertEquals(BigDecimal("0.00"), result.payableInr)
    assertEquals(BigDecimal("2000.00"), result.patientShareInr)
  }
}
