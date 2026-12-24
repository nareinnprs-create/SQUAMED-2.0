package com.squamed.core.hr.service

import com.squamed.core.hr.api.StatutoryPayrollCalculateDto
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Simplified Indian statutory payroll estimate (IND-18), documented intentionally as an estimate:
 * - PF: 12% employee + 12% employer on basic + DA, uncapped (no Rs 15,000 statutory ceiling).
 * - ESI: 0.75% employee + 1.75% employer on gross when gross <= Rs 21,000, otherwise nil.
 * - PT: simple state slab map (below); other states default to nil.
 * - TDS: new-regime annualised slab on (gross - 75,000/12 standard deduction - PF employee);
 *   monthly TDS = annual tax / 12. No 87A rebate, cess, HRA exemption or other chapter VI-A deductions.
 * - Gratuity provision: 4.81% of basic + DA.
 */
object HrStatutoryPayrollCalculator {
  private val HUNDRED = BigDecimal("100")
  private val ZERO = BigDecimal("0.00")
  private val TWELVE = BigDecimal("12")
  private val STANDARD_DEDUCTION_MONTHLY = BigDecimal("75000").divide(TWELVE, 2, RoundingMode.HALF_UP)

  data class Calculation(
    val gross: BigDecimal,
    val pfWages: BigDecimal,
    val pfEmployee: BigDecimal,
    val pfEmployer: BigDecimal,
    val esiEmployee: BigDecimal,
    val esiEmployer: BigDecimal,
    val pt: BigDecimal,
    val tds: BigDecimal,
    val gratuityProvision: BigDecimal,
    val bonus: BigDecimal,
    val netPay: BigDecimal,
    val notes: String,
  )

  fun scale2(value: BigDecimal): BigDecimal = value.setScale(2, RoundingMode.HALF_UP)

  fun validatePeriod(
    periodMonth: Int,
    periodYear: Int,
  ) {
    if (periodMonth !in 1..12) throw IllegalArgumentException("PERIOD_MONTH_INVALID")
    if (periodYear !in 2000..2100) throw IllegalArgumentException("PERIOD_YEAR_INVALID")
  }

  fun calculate(dto: StatutoryPayrollCalculateDto): Calculation {
    validatePeriod(dto.periodMonth, dto.periodYear)
    val basic = amount(dto.basicInr)
    val da = amount(dto.daInr)
    val hra = amount(dto.hraInr)
    val allowances = amount(dto.allowancesInr)
    val overtime = amount(dto.overtimeInr)
    val bonus = amount(dto.bonusInr)
    val regime = (dto.regime ?: "NEW").trim().uppercase().ifEmpty { "NEW" }
    if (regime != "NEW" && regime != "OLD") throw IllegalArgumentException("TDS_REGIME_INVALID")

    val gross = scale2(basic + da + hra + allowances + overtime + bonus)
    val pfWages = scale2(basic + da)
    val pfApplicable = dto.pfApplicable ?: true
    val pfEmployee = if (pfApplicable && pfWages.signum() > 0) percent(pfWages, "12") else ZERO
    val pfEmployer = if (pfApplicable && pfWages.signum() > 0) percent(pfWages, "12") else ZERO

    val esiApplicable = dto.esiApplicable ?: true
    val esiEmployee = if (esiApplicable && gross.signum() > 0 && gross <= BigDecimal("21000")) percent(gross, "0.75") else ZERO
    val esiEmployer = if (esiApplicable && gross.signum() > 0 && gross <= BigDecimal("21000")) percent(gross, "1.75") else ZERO

    val pt = professionalTax(dto.ptState, gross)
    val tds = tdsMonthlyEstimate(gross, pfEmployee)
    val gratuity = percent(pfWages, "4.81")
    val netPay = scale2(gross - pfEmployee - esiEmployee - pt - tds)
    val notes =
      "Simple statutory estimate: PF 12%+12% of basic+DA uncapped; ESI 0.75%+1.75% if gross<=21000; " +
        "PT simple state slab; TDS new-regime annualised slab with Rs 75000 standard deduction; gratuity 4.81% of basic+DA." +
        if (regime == "OLD") " OLD regime requested; TDS still uses the simplified new-regime slab." else ""

    return Calculation(
      gross = gross,
      pfWages = pfWages,
      pfEmployee = pfEmployee,
      pfEmployer = pfEmployer,
      esiEmployee = esiEmployee,
      esiEmployer = esiEmployer,
      pt = pt,
      tds = tds,
      gratuityProvision = gratuity,
      bonus = bonus,
      netPay = netPay,
      notes = notes,
    )
  }

  private fun amount(value: BigDecimal?): BigDecimal {
    val scaled = scale2(value ?: BigDecimal.ZERO)
    if (scaled.signum() < 0) throw IllegalArgumentException("AMOUNT_NEGATIVE")
    return scaled
  }

  private fun percent(
    amount: BigDecimal,
    ratePct: String,
  ): BigDecimal = scale2(amount.multiply(BigDecimal(ratePct)).divide(HUNDRED, 4, RoundingMode.HALF_UP))

  /**
   * Simple monthly PT slabs (single gender-neutral slab per state):
   * MAHARASHTRA: <=10,000 nil, <=15,000 Rs 150, above Rs 200.
   * KARNATAKA: <=15,000 nil, above Rs 200.
   * TAMIL_NADU: <=21,000 nil, <=30,000 Rs 60, <=45,000 Rs 150, <=60,000 Rs 300, above Rs 1,090.
   * WEST_BENGAL: <=10,000 nil, <=15,000 Rs 110, <=25,000 Rs 130, above Rs 150.
   * DELHI: nil (no professional tax). Any other state/default: nil.
   */
  fun professionalTax(
    ptState: String?,
    gross: BigDecimal,
  ): BigDecimal {
    val state = ptState?.trim()?.uppercase()?.ifEmpty { null } ?: "DEFAULT"
    val amount =
      when (state) {
        "MAHARASHTRA" -> {
          when {
            gross <= BigDecimal("10000") -> BigDecimal("0")
            gross <= BigDecimal("15000") -> BigDecimal("150")
            else -> BigDecimal("200")
          }
        }

        "KARNATAKA" -> {
          if (gross <= BigDecimal("15000")) BigDecimal("0") else BigDecimal("200")
        }

        "TAMIL_NADU" -> {
          when {
            gross <= BigDecimal("21000") -> BigDecimal("0")
            gross <= BigDecimal("30000") -> BigDecimal("60")
            gross <= BigDecimal("45000") -> BigDecimal("150")
            gross <= BigDecimal("60000") -> BigDecimal("300")
            else -> BigDecimal("1090")
          }
        }

        "WEST_BENGAL" -> {
          when {
            gross <= BigDecimal("10000") -> BigDecimal("0")
            gross <= BigDecimal("15000") -> BigDecimal("110")
            gross <= BigDecimal("25000") -> BigDecimal("130")
            else -> BigDecimal("150")
          }
        }

        "DELHI" -> {
          BigDecimal("0")
        }

        else -> {
          BigDecimal("0")
        }
      }
    return scale2(amount)
  }

  /** New-regime annualised slab: 0 up to 4L, 5% 4-8L, 10% 8-12L, 15% 12-16L, 20% 16-20L, 25% 20-24L, 30% above. */
  fun tdsMonthlyEstimate(
    gross: BigDecimal,
    pfEmployee: BigDecimal,
  ): BigDecimal {
    val monthlyTaxable = gross.subtract(STANDARD_DEDUCTION_MONTHLY).subtract(pfEmployee)
    val annualTaxable = monthlyTaxable.max(BigDecimal.ZERO).multiply(TWELVE)
    val annualTax =
      when {
        annualTaxable <= BigDecimal("400000") -> BigDecimal.ZERO
        annualTaxable <= BigDecimal("800000") -> percent(annualTaxable.subtract(BigDecimal("400000")), "5")
        annualTaxable <= BigDecimal("1200000") -> BigDecimal("20000").add(percent(annualTaxable.subtract(BigDecimal("800000")), "10"))
        annualTaxable <= BigDecimal("1600000") -> BigDecimal("60000").add(percent(annualTaxable.subtract(BigDecimal("1200000")), "15"))
        annualTaxable <= BigDecimal("2000000") -> BigDecimal("120000").add(percent(annualTaxable.subtract(BigDecimal("1600000")), "20"))
        annualTaxable <= BigDecimal("2400000") -> BigDecimal("200000").add(percent(annualTaxable.subtract(BigDecimal("2000000")), "25"))
        else -> BigDecimal("300000").add(percent(annualTaxable.subtract(BigDecimal("2400000")), "30"))
      }
    return scale2(annualTax.divide(TWELVE, 4, RoundingMode.HALF_UP))
  }
}
