package com.squamed.core.insurance.service

import java.math.BigDecimal
import java.math.RoundingMode

/** Pure scheme/TPA settlement math: room-rent cap, sub-limit, deductible and co-pay. */
object SchemeSettlementCalculator {
  data class Terms(
    val coPayPct: BigDecimal = BigDecimal.ZERO,
    val deductibleInr: BigDecimal = BigDecimal.ZERO,
    val subLimitInr: BigDecimal? = null,
    val roomRentCapInr: BigDecimal? = null,
  )

  data class Result(
    val grossInr: BigDecimal,
    val payableInr: BigDecimal,
    val patientShareInr: BigDecimal,
    val roomRentExcessInr: BigDecimal,
    val subLimitExcessInr: BigDecimal,
    val deductibleAppliedInr: BigDecimal,
    val coPayInr: BigDecimal,
  )

  fun calculate(
    grossInr: BigDecimal,
    roomRentInr: BigDecimal,
    terms: Terms,
  ): Result {
    val gross = grossInr.coerceAtLeast(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
    var patientShare = BigDecimal.ZERO
    var eligible = gross

    // Room-rent cap: the amount above the cap is a patient liability.
    val roomExcess =
      if (terms.roomRentCapInr != null && roomRentInr > terms.roomRentCapInr) {
        roomRentInr.subtract(terms.roomRentCapInr).coerceAtLeast(BigDecimal.ZERO)
      } else {
        BigDecimal.ZERO
      }
    eligible = eligible.subtract(roomExcess).coerceAtLeast(BigDecimal.ZERO)
    patientShare = patientShare.add(roomExcess)

    // Sub-limit: the scheme pays no more than this for the episode/package.
    val subLimitExcess =
      if (terms.subLimitInr != null && eligible > terms.subLimitInr) {
        eligible.subtract(terms.subLimitInr).coerceAtLeast(BigDecimal.ZERO)
      } else {
        BigDecimal.ZERO
      }
    eligible = eligible.subtract(subLimitExcess).coerceAtLeast(BigDecimal.ZERO)
    patientShare = patientShare.add(subLimitExcess)

    // Deductible: patient pays first, then the scheme share.
    val deductible = terms.deductibleInr.coerceAtLeast(BigDecimal.ZERO).min(eligible)
    eligible = eligible.subtract(deductible)
    patientShare = patientShare.add(deductible)

    // Co-pay: percentage of the post-deductible eligible amount.
    val pct = terms.coPayPct.coerceIn(BigDecimal.ZERO, BigDecimal("100"))
    val coPay = eligible.multiply(pct).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
    val payable = eligible.subtract(coPay).coerceAtLeast(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
    patientShare = patientShare.add(coPay).setScale(2, RoundingMode.HALF_UP)
    return Result(
      grossInr = gross,
      payableInr = payable,
      patientShareInr = patientShare.min(gross).setScale(2, RoundingMode.HALF_UP),
      roomRentExcessInr = roomExcess.setScale(2, RoundingMode.HALF_UP),
      subLimitExcessInr = subLimitExcess.setScale(2, RoundingMode.HALF_UP),
      deductibleAppliedInr = deductible.setScale(2, RoundingMode.HALF_UP),
      coPayInr = coPay,
    )
  }
}
