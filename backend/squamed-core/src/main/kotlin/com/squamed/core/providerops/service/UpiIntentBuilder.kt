package com.squamed.core.providerops.service

import java.math.BigDecimal
import java.math.RoundingMode
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/** Builds a valid NPCI UPI deep-link intent URI for a payment QR. */
object UpiIntentBuilder {
  const val SANDBOX_VPA = "sandbox@upi"

  fun build(
    vpa: String,
    payeeName: String,
    amountInr: BigDecimal,
    note: String? = null,
    ref: String? = null,
  ): String {
    val cleanVpa = vpa.trim().ifEmpty { SANDBOX_VPA }
    val params =
      buildList {
        add("pa=" + encode(cleanVpa))
        add("pn=" + encode(payeeName.trim().ifEmpty { "Hospital" }))
        add("am=" + amountInr.setScale(2, RoundingMode.HALF_UP).toPlainString())
        add("cu=INR")
        if (!note.isNullOrBlank()) add("tn=" + encode(note.trim()))
        if (!ref.isNullOrBlank()) add("tr=" + encode(ref.trim()))
      }
    return "upi://pay?" + params.joinToString("&")
  }

  private fun encode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20")
}
