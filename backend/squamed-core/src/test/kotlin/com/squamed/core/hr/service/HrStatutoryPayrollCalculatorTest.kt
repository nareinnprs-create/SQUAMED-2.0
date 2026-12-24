package com.squamed.core.hr.service

import com.squamed.core.hr.api.StatutoryPayrollCalculateDto
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class HrStatutoryPayrollCalculatorTest {
  private fun dto(
    basic: String,
    da: String = "0",
    hra: String = "0",
    allowances: String = "0",
    overtime: String = "0",
    bonus: String = "0",
    ptState: String = "MAHARASHTRA",
    pfApplicable: Boolean = true,
    esiApplicable: Boolean = true,
  ) = StatutoryPayrollCalculateDto(
    periodMonth = 12,
    periodYear = 2026,
    basicInr = BigDecimal(basic),
    daInr = BigDecimal(da),
    hraInr = BigDecimal(hra),
    allowancesInr = BigDecimal(allowances),
    overtimeInr = BigDecimal(overtime),
    bonusInr = BigDecimal(bonus),
    pfApplicable = pfApplicable,
    esiApplicable = esiApplicable,
    ptState = ptState,
  )

  @Test
  fun `esi applies at or below 21000 gross and pf is 12 percent of basic plus da`() {
    val calc = HrStatutoryPayrollCalculator.calculate(dto(basic = "15000", da = "2000", hra = "2000", ptState = "KARNATAKA"))
    assertEquals(0, calc.gross.compareTo(BigDecimal("19000.00")))
    assertEquals(0, calc.pfWages.compareTo(BigDecimal("17000.00")))
    assertEquals(0, calc.pfEmployee.compareTo(BigDecimal("2040.00")))
    assertEquals(0, calc.pfEmployer.compareTo(BigDecimal("2040.00")))
    assertEquals(0, calc.esiEmployee.compareTo(BigDecimal("142.50")))
    assertEquals(0, calc.esiEmployer.compareTo(BigDecimal("332.50")))
    assertEquals(0, calc.pt.compareTo(BigDecimal("200.00")))
    assertEquals(0, calc.gratuityProvision.compareTo(BigDecimal("817.70")))
    assertEquals(0, calc.netPay.compareTo(BigDecimal("16617.50")))
  }

  @Test
  fun `esi is nil above 21000 and tds follows new regime slabs`() {
    val low = HrStatutoryPayrollCalculator.calculate(dto(basic = "50000", da = "10000", hra = "20000", ptState = "DELHI"))
    assertEquals(0, low.esiEmployee.compareTo(BigDecimal.ZERO))
    assertEquals(0, low.esiEmployer.compareTo(BigDecimal.ZERO))
    assertEquals(0, low.pt.compareTo(BigDecimal.ZERO))
    // gross 80,000 - 6,250 - PF 7,200 = 66,550 monthly => 798,600 annual => 5% above 4L = 19,930 => 1,660.83/month
    assertEquals(0, low.tds.compareTo(BigDecimal("1660.83")))

    val high = HrStatutoryPayrollCalculator.calculate(dto(basic = "200000", ptState = "TAMIL_NADU"))
    assertEquals(0, high.pt.compareTo(BigDecimal("1090.00")))
    // gross 200,000 - 6,250 - PF 24,000 = 169,750 monthly => 2,037,000 annual => 2L + 25% of 37,000 = 209,250 => 17,437.50/month
    assertEquals(0, high.tds.compareTo(BigDecimal("17437.50")))
  }

  @Test
  fun `pf and esi can be disabled`() {
    val calc = HrStatutoryPayrollCalculator.calculate(dto(basic = "10000", pfApplicable = false, esiApplicable = false, ptState = "DELHI"))
    assertEquals(0, calc.pfEmployee.compareTo(BigDecimal.ZERO))
    assertEquals(0, calc.esiEmployee.compareTo(BigDecimal.ZERO))
    assertEquals(0, calc.gratuityProvision.compareTo(BigDecimal("481.00")))
    assertEquals(0, calc.netPay.compareTo(BigDecimal("10000.00")))
  }
}
