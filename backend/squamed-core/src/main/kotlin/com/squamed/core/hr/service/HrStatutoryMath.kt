package com.squamed.core.hr.service

import com.squamed.core.hr.domain.ProfessionalTaxSlab
import com.squamed.core.hr.domain.StatutorySetting
import java.math.BigDecimal
import java.math.RoundingMode

object HrStatutoryMath {
  fun scale2(value: BigDecimal): BigDecimal = value.setScale(2, RoundingMode.HALF_UP)

  fun ptFor(
    slabs: List<ProfessionalTaxSlab>,
    gender: String?,
    gross: BigDecimal,
    setting: StatutorySetting,
  ): BigDecimal {
    if (slabs.isNotEmpty()) {
      val normalized =
        gender
          ?.trim()
          ?.uppercase()
          ?.takeIf { it == "MALE" || it == "FEMALE" } ?: "ALL"
      val preferred = if (normalized == "ALL") emptyList() else slabs.filter { it.gender.equals(normalized, ignoreCase = true) }
      val allGender = slabs.filter { it.gender.equals("ALL", ignoreCase = true) }
      val applicable = preferred.ifEmpty { allGender }.ifEmpty { slabs }
      val slab =
        applicable.firstOrNull { slab ->
          gross >= slab.minAmount && (slab.maxAmount == null || gross <= slab.maxAmount)
        }
      if (slab != null) return scale2(slab.monthlyPt)
      return BigDecimal("0.00")
    }
    return if (gross >= setting.ptThreshold) scale2(setting.ptAmount) else BigDecimal("0.00")
  }

  /** Section 194J: 10% (or the consultant's agreed rate) with PAN; 20% without PAN. */
  fun tds194j(
    amount: BigDecimal,
    pan: String?,
    ratePct: BigDecimal?,
  ): BigDecimal {
    if (amount.signum() <= 0) return BigDecimal("0.00")
    val rate = if (pan.isNullOrBlank()) BigDecimal("20") else (ratePct ?: BigDecimal("10"))
    return scale2(amount.multiply(rate).divide(BigDecimal("100"), 4, RoundingMode.HALF_UP))
  }

  fun csv(value: Any?): String = "\"" + (value?.toString() ?: "").replace("\"", "\"\"") + "\""

  fun csvRow(vararg values: Any?): String = values.joinToString(",") { csv(it) }
}
