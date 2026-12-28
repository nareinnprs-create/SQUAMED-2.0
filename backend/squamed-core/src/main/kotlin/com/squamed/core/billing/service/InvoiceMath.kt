package com.squamed.core.billing.service

import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode

/** GST classification rules shared by charge capture, invoicing and printing. */
object GstRules {
  const val EXEMPT_SERVICE = "EXEMPT_SERVICE"
  const val GOODS_GST_5 = "GOODS_GST_5"
  const val GOODS_GST_12 = "GOODS_GST_12"
  const val ROOM_RENT = "ROOM_RENT"
  const val ROOM_RENT_GST_5 = "ROOM_RENT_GST_5"

  val roomRentGstThreshold: BigDecimal = BigDecimal("5000")
  private val roomCategories = setOf("ROOM", "ROOM_RENT", "BED", "ACCOMMODATION")
  private val roomCodePrefixes = listOf("CHG-BED-", "BED-", "CHG-ROOM", "ROOM-")

  fun isRoomCategory(category: String?): Boolean = category?.trim()?.uppercase() in roomCategories

  fun isRoomTariff(
    category: String?,
    chargeCode: String?,
  ): Boolean {
    if (isRoomCategory(category)) return true
    val code = chargeCode?.trim()?.uppercase() ?: return false
    return roomCodePrefixes.any { code.startsWith(it) }
  }

  fun defaultTaxCategory(
    category: String?,
    unitPrice: BigDecimal? = null,
  ): String =
    when (category?.trim()?.uppercase()) {
      "PHARMACY", "GOODS" -> {
        GOODS_GST_5
      }

      "DEVICE", "DEVICES" -> {
        GOODS_GST_12
      }

      "ROOM", "ROOM_RENT", "BED", "ACCOMMODATION" -> {
        if (unitPrice != null && unitPrice > roomRentGstThreshold) ROOM_RENT_GST_5 else EXEMPT_SERVICE
      }

      else -> {
        EXEMPT_SERVICE
      }
    }

  /** Validates an explicit category and applies the > Rs 5,000/day room-rent GST rule. */
  fun normalizeTaxCategory(
    raw: String?,
    category: String?,
    unitPrice: BigDecimal?,
  ): String {
    val value = raw?.trim()?.uppercase()?.ifBlank { null } ?: return defaultTaxCategory(category, unitPrice)
    return when (value) {
      ROOM_RENT -> if (unitPrice != null && unitPrice > roomRentGstThreshold) ROOM_RENT_GST_5 else EXEMPT_SERVICE
      ROOM_RENT_GST_5 -> ROOM_RENT_GST_5
      EXEMPT_SERVICE, GOODS_GST_5, GOODS_GST_12 -> value
      else -> throw IllegalArgumentException("TAX_CATEGORY_INVALID")
    }
  }

  /**
   * Effective category at invoice time: room tariffs over the threshold attract 5% even if the
   * captured charge carried the legacy exempt default.
   */
  fun effectiveTaxCategoryForCharge(
    storedTaxCategory: String?,
    category: String?,
    unitPrice: BigDecimal,
    chargeCode: String? = null,
  ): String {
    val stored = storedTaxCategory?.trim()?.uppercase()
    if (stored == ROOM_RENT_GST_5) return ROOM_RENT_GST_5
    if (stored == ROOM_RENT) return if (unitPrice > roomRentGstThreshold) ROOM_RENT_GST_5 else EXEMPT_SERVICE
    if (isRoomTariff(category, chargeCode) && stored != GOODS_GST_5 && stored != GOODS_GST_12) {
      return if (unitPrice > roomRentGstThreshold) ROOM_RENT_GST_5 else EXEMPT_SERVICE
    }
    return if (stored == GOODS_GST_5 || stored == GOODS_GST_12) stored else EXEMPT_SERVICE
  }

  fun taxRatePct(taxCategory: String): BigDecimal =
    when (taxCategory) {
      GOODS_GST_5, ROOM_RENT_GST_5 -> BigDecimal("5")
      GOODS_GST_12 -> BigDecimal("12")
      else -> BigDecimal.ZERO
    }

  fun defaultHsn(taxCategory: String): String =
    when (taxCategory) {
      GOODS_GST_5 -> "3004"
      GOODS_GST_12 -> "9018"
      ROOM_RENT_GST_5 -> "9963"
      else -> "9993"
    }

  fun hsnFor(
    taxCategory: String,
    category: String?,
    storedHsn: String?,
    chargeCode: String? = null,
  ): String {
    val hsn = storedHsn?.trim()?.takeIf { it.isNotEmpty() }
    if (hsn != null) return hsn
    return if (isRoomTariff(category, chargeCode)) "9963" else defaultHsn(taxCategory)
  }
}

/** Result of pricing lines + discount + GST for one invoice. */
data class InvoiceTaxLineResult(
  val hsnCode: String,
  val taxCategory: String,
  val taxableInr: BigDecimal,
  val ratePct: BigDecimal,
  val taxInr: BigDecimal,
  val isExempt: Boolean,
)

data class InvoiceMathResult(
  val subtotalInr: BigDecimal,
  val discountInr: BigDecimal,
  val lineDiscounts: List<BigDecimal>,
  val lineTaxableAmounts: List<BigDecimal>,
  val taxLines: List<InvoiceTaxLineResult>,
  val taxInr: BigDecimal,
  val totalInr: BigDecimal,
)

/** Pure invoice math: proportional discount allocation, then GST on discounted taxable value. */
object InvoiceMath {
  private val hundred = BigDecimal("100")
  private val onePaise = BigDecimal("0.01")

  data class TaxableLine(
    val lineTotal: BigDecimal,
    val taxCategory: String,
    val hsnCode: String,
  )

  fun allocateDiscount(
    lineTotals: List<BigDecimal>,
    discount: BigDecimal,
  ): List<BigDecimal> {
    if (lineTotals.isEmpty()) return emptyList()
    val normalized = discount.setScale(2, RoundingMode.HALF_UP)
    if (normalized.signum() < 0) throw IllegalArgumentException("DISCOUNT_INVALID")
    val subtotal = lineTotals.fold(BigDecimal.ZERO) { acc, total -> acc.add(total) }
    if (normalized > subtotal) throw IllegalArgumentException("DISCOUNT_EXCEEDS_SUBTOTAL")
    if (normalized.signum() == 0) return lineTotals.map { BigDecimal.ZERO.setScale(2) }
    val exact =
      lineTotals.map { total ->
        if (subtotal.signum() == 0) {
          BigDecimal.ZERO
        } else {
          normalized.multiply(total).divide(subtotal, 8, RoundingMode.DOWN)
        }
      }
    val allocated = exact.map { it.setScale(2, RoundingMode.DOWN) }.toMutableList()
    var remainder = normalized.subtract(allocated.fold(BigDecimal.ZERO) { acc, value -> acc.add(value) })
    val priority =
      exact.indices.sortedWith(
        compareByDescending<Int> { exact[it].subtract(exact[it].setScale(2, RoundingMode.DOWN)) }
          .thenByDescending { lineTotals[it] }
          .thenBy { it },
      )
    var cursor = 0
    while (remainder.signum() > 0 && priority.isNotEmpty()) {
      val index = priority[cursor % priority.size]
      allocated[index] = allocated[index].add(onePaise)
      remainder = remainder.subtract(onePaise)
      cursor++
    }
    return allocated
  }

  fun calculate(
    lines: List<TaxableLine>,
    discount: BigDecimal,
  ): InvoiceMathResult {
    val totals = lines.map { it.lineTotal.setScale(2, RoundingMode.HALF_UP) }
    val subtotal = totals.fold(BigDecimal.ZERO) { acc, value -> acc.add(value) }.setScale(2, RoundingMode.HALF_UP)
    val normalizedDiscount = discount.setScale(2, RoundingMode.HALF_UP)
    if (normalizedDiscount.signum() < 0) throw IllegalArgumentException("DISCOUNT_INVALID")
    if (normalizedDiscount > subtotal) throw IllegalArgumentException("DISCOUNT_EXCEEDS_SUBTOTAL")
    val lineDiscounts = allocateDiscount(totals, normalizedDiscount)
    val lineTaxables =
      totals.mapIndexed { index, total ->
        total.subtract(lineDiscounts[index]).setScale(2, RoundingMode.HALF_UP)
      }
    val groups = lines.indices.groupBy { lines[it].hsnCode to lines[it].taxCategory }
    val taxLines =
      groups.map { (key, indices) ->
        val taxable =
          indices
            .fold(BigDecimal.ZERO) { acc, index -> acc.add(lineTaxables[index]) }
            .setScale(2, RoundingMode.HALF_UP)
        val rate = GstRules.taxRatePct(key.second)
        InvoiceTaxLineResult(
          hsnCode = key.first,
          taxCategory = key.second,
          taxableInr = taxable,
          ratePct = rate,
          taxInr = taxable.multiply(rate).divide(hundred, 2, RoundingMode.HALF_UP),
          isExempt = rate.signum() == 0,
        )
      }
    val tax = taxLines.fold(BigDecimal.ZERO) { acc, line -> acc.add(line.taxInr) }.setScale(2, RoundingMode.HALF_UP)
    val total = subtotal.subtract(normalizedDiscount).add(tax).coerceAtLeast(BigDecimal.ZERO)
    return InvoiceMathResult(
      subtotalInr = subtotal,
      discountInr = normalizedDiscount,
      lineDiscounts = lineDiscounts,
      lineTaxableAmounts = lineTaxables,
      taxLines = taxLines,
      taxInr = tax,
      totalInr = total,
    )
  }
}

/** Indian-numbering amount in words for invoice footers. */
object AmountInWords {
  private val ones =
    arrayOf(
      "",
      "One",
      "Two",
      "Three",
      "Four",
      "Five",
      "Six",
      "Seven",
      "Eight",
      "Nine",
      "Ten",
      "Eleven",
      "Twelve",
      "Thirteen",
      "Fourteen",
      "Fifteen",
      "Sixteen",
      "Seventeen",
      "Eighteen",
      "Nineteen",
    )
  private val tens =
    arrayOf("", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety")

  private fun twoDigits(value: Int): String =
    when {
      value < 20 -> ones[value]
      value % 10 == 0 -> tens[value / 10]
      else -> "${tens[value / 10]} ${ones[value % 10]}"
    }

  private fun threeDigits(value: Int): String {
    val hundred = value / 100
    val rest = value % 100
    val parts = mutableListOf<String>()
    if (hundred > 0) parts.add("${ones[hundred]} Hundred")
    if (rest > 0) parts.add(twoDigits(rest))
    return parts.joinToString(" ")
  }

  private fun wholeWords(value: BigInteger): String {
    if (value.signum() == 0) return "Zero"
    var remaining = value
    val crore = BigInteger.valueOf(10_000_000)
    val lakh = BigInteger.valueOf(100_000)
    val thousand = BigInteger.valueOf(1000)
    val parts = mutableListOf<String>()
    val crores = remaining.divide(crore)
    remaining = remaining.mod(crore)
    if (crores.signum() > 0) parts.add("${wholeWords(crores)} Crore")
    val lakhs = remaining.divide(lakh).toInt()
    remaining = remaining.mod(lakh)
    if (lakhs > 0) parts.add("${twoDigits(lakhs)} Lakh")
    val thousands = remaining.divide(thousand).toInt()
    remaining = remaining.mod(thousand)
    if (thousands > 0) parts.add("${twoDigits(thousands)} Thousand")
    val hundreds = remaining.toInt()
    if (hundreds > 0) parts.add(threeDigits(hundreds))
    return parts.joinToString(" ")
  }

  fun rupees(amount: BigDecimal): String {
    val normalized = amount.setScale(2, RoundingMode.HALF_UP)
    val negative = normalized.signum() < 0
    val absolute = normalized.abs()
    val whole = absolute.toBigInteger()
    val paise =
      absolute
        .subtract(BigDecimal(whole))
        .movePointRight(2)
        .setScale(0, RoundingMode.HALF_UP)
        .toInt()
    val prefix = if (negative) "Minus " else ""
    val paisePart = if (paise > 0) " and ${twoDigits(paise)} Paise" else ""
    return "${prefix}Rupees ${wholeWords(whole)}$paisePart Only"
  }
}
