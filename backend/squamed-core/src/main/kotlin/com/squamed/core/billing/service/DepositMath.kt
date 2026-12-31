package com.squamed.core.billing.service

import java.math.BigDecimal
import java.math.RoundingMode

/** Pure money rules for held deposits: partial application, refundable balance and status. */
object DepositMath {
  data class Application(
    val appliedInr: BigDecimal,
    val remainingInr: BigDecimal,
    val status: String,
  )

  fun available(
    amountInr: BigDecimal,
    appliedInr: BigDecimal,
    refundedInr: BigDecimal,
  ): BigDecimal =
    amountInr
      .subtract(appliedInr)
      .subtract(refundedInr)
      .coerceAtLeast(BigDecimal.ZERO)
      .setScale(2, RoundingMode.HALF_UP)

  /** Apply at most the invoice due; excess stays available on the deposit. */
  fun apply(
    amountInr: BigDecimal,
    alreadyAppliedInr: BigDecimal,
    refundedInr: BigDecimal,
    invoiceDueInr: BigDecimal,
  ): Application {
    val available = available(amountInr, alreadyAppliedInr, refundedInr)
    val due = invoiceDueInr.coerceAtLeast(BigDecimal.ZERO)
    val applied = available.min(due).setScale(2, RoundingMode.HALF_UP)
    val remaining = available.subtract(applied).coerceAtLeast(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
    return Application(
      appliedInr = applied,
      remainingInr = remaining,
      status = if (remaining.signum() == 0) "applied" else "held",
    )
  }

  fun validateRefund(
    amountInr: BigDecimal,
    availableInr: BigDecimal,
  ) {
    if (amountInr.signum() <= 0) throw IllegalArgumentException("REFUND_AMOUNT_INVALID")
    if (amountInr > availableInr) throw IllegalArgumentException("REFUND_EXCEEDS_DEPOSIT")
  }
}
