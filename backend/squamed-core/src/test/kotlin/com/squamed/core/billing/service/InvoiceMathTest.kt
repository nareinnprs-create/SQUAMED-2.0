package com.squamed.core.billing.service

import com.squamed.core.billing.domain.TariffItem
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class InvoiceMathTest {
  private fun bd(value: String): BigDecimal = BigDecimal(value)

  @Test
  fun `discount is allocated across lines and GST is charged on discounted taxable value`() {
    val lines =
      listOf(
        InvoiceMath.TaxableLine(bd("1000.00"), GstRules.GOODS_GST_5, "3004"),
        InvoiceMath.TaxableLine(bd("500.00"), GstRules.GOODS_GST_5, "3004"),
      )
    val result = InvoiceMath.calculate(lines, bd("300.00"))
    assertEquals(0, result.subtotalInr.compareTo(bd("1500.00")))
    assertEquals(0, result.lineDiscounts[0].compareTo(bd("200.00")))
    assertEquals(0, result.lineDiscounts[1].compareTo(bd("100.00")))
    assertEquals(
      0,
      result.taxLines
        .single()
        .taxableInr
        .compareTo(bd("1200.00")),
    )
    assertEquals(
      0,
      result.taxLines
        .single()
        .taxInr
        .compareTo(bd("60.00")),
    )
    assertEquals(0, result.taxInr.compareTo(bd("60.00")))
    assertEquals(0, result.totalInr.compareTo(bd("1260.00")))
  }

  @Test
  fun `discount allocation rounding sums exactly to the discount`() {
    val lines =
      listOf(
        InvoiceMath.TaxableLine(bd("100.00"), GstRules.EXEMPT_SERVICE, "9993"),
        InvoiceMath.TaxableLine(bd("100.00"), GstRules.EXEMPT_SERVICE, "9993"),
        InvoiceMath.TaxableLine(bd("100.00"), GstRules.EXEMPT_SERVICE, "9993"),
      )
    val result = InvoiceMath.calculate(lines, bd("100.00"))
    assertEquals(0, result.lineDiscounts.fold(BigDecimal.ZERO) { a, b -> a.add(b) }.compareTo(bd("100.00")))
    assertEquals(0, result.lineTaxableAmounts.fold(BigDecimal.ZERO) { a, b -> a.add(b) }.compareTo(bd("200.00")))
    assertEquals(0, result.totalInr.compareTo(bd("200.00")))
  }

  @Test
  fun `exempt services stay zero rated while goods tax uses post discount taxable`() {
    val lines =
      listOf(
        InvoiceMath.TaxableLine(bd("500.00"), GstRules.EXEMPT_SERVICE, "9993"),
        InvoiceMath.TaxableLine(bd("1000.00"), GstRules.GOODS_GST_5, "3004"),
      )
    val result = InvoiceMath.calculate(lines, bd("150.00"))
    val exempt = result.taxLines.first { it.taxCategory == GstRules.EXEMPT_SERVICE }
    val goods = result.taxLines.first { it.taxCategory == GstRules.GOODS_GST_5 }
    assertEquals(0, exempt.taxableInr.compareTo(bd("450.00")))
    assertEquals(0, exempt.taxInr.compareTo(BigDecimal.ZERO))
    assertEquals(0, goods.taxableInr.compareTo(bd("900.00")))
    assertEquals(0, goods.taxInr.compareTo(bd("45.00")))
    assertEquals(0, result.totalInr.compareTo(bd("1395.00")))
  }

  @Test
  fun `room rent attracts GST only above five thousand per day`() {
    assertEquals(GstRules.EXEMPT_SERVICE, GstRules.normalizeTaxCategory(null, "room", bd("5000.00")))
    assertEquals(GstRules.ROOM_RENT_GST_5, GstRules.normalizeTaxCategory(null, "room", bd("5001.00")))
    assertEquals(GstRules.ROOM_RENT_GST_5, GstRules.normalizeTaxCategory("ROOM_RENT", "room", bd("7500.00")))
    assertEquals(GstRules.EXEMPT_SERVICE, GstRules.normalizeTaxCategory("ROOM_RENT", "room", bd("4000.00")))
    // Legacy captured room charge stored as EXEMPT_SERVICE is still classified by tariff price.
    assertEquals(
      GstRules.ROOM_RENT_GST_5,
      GstRules.effectiveTaxCategoryForCharge(GstRules.EXEMPT_SERVICE, "room", bd("7500.00")),
    )
    assertEquals(
      GstRules.EXEMPT_SERVICE,
      GstRules.effectiveTaxCategoryForCharge(GstRules.EXEMPT_SERVICE, "room", bd("5000.00")),
    )
    assertEquals(
      GstRules.ROOM_RENT_GST_5,
      GstRules.effectiveTaxCategoryForCharge(GstRules.EXEMPT_SERVICE, null, bd("7500.00"), "CHG-BED-ICU"),
    )
    assertEquals("9963", GstRules.hsnFor(GstRules.EXEMPT_SERVICE, null, null, "CHG-BED-GEN"))
    assertEquals(0, GstRules.taxRatePct(GstRules.ROOM_RENT_GST_5).compareTo(bd("5")))
    assertEquals("9963", GstRules.defaultHsn(GstRules.ROOM_RENT_GST_5))
  }

  @Test
  fun `discount above subtotal is rejected`() {
    val lines = listOf(InvoiceMath.TaxableLine(bd("100.00"), GstRules.EXEMPT_SERVICE, "9993"))
    try {
      InvoiceMath.calculate(lines, bd("101.00"))
      throw AssertionError("expected DISCOUNT_EXCEEDS_SUBTOTAL")
    } catch (ex: IllegalArgumentException) {
      assertEquals("DISCOUNT_EXCEEDS_SUBTOTAL", ex.message)
    }
  }

  @Test
  fun `amount in words uses Indian numbering and paise`() {
    assertEquals("Rupees One Thousand Two Hundred Sixty and Fifty Paise Only", AmountInWords.rupees(bd("1260.50")))
    assertEquals("Rupees One Lakh Twenty-Five Thousand Only", AmountInWords.rupees(bd("125000")))
    assertEquals("Rupees Zero Only", AmountInWords.rupees(BigDecimal.ZERO))
  }

  @Test
  fun `tariff resolver maps lab demo and radiology modality codes to seeded tariffs`() {
    val tariffs =
      listOf(
        tariff("CHG-LAB-CBC", "Complete Blood Count", "laboratory", "300.00"),
        tariff("CHG-LAB-HB", "Haemoglobin", "laboratory", "120.00"),
        tariff("CHG-RAD-XR-CHEST", "X-ray Chest PA", "radiology", "500.00"),
        tariff("CHG-RAD-USG-ABD", "Ultrasound Abdomen", "radiology", "1400.00"),
        tariff("CHG-RAD-CT-HEAD", "CT Scan Brain Plain", "radiology", "4500.00"),
        tariff("CHG-PROC-OT", "Operation Theatre Charges", "procedure", "8500.00"),
        tariff("CHG-PROC-APPEND", "Laparoscopic Appendectomy", "procedure", "45000.00"),
      )
    assertEquals("CHG-LAB-CBC", TariffCodeResolver.resolve("DEMO-CBC", "LAB", "Complete Blood Count (CBC)", tariffs)?.code)
    assertEquals("CHG-LAB-HB", TariffCodeResolver.resolve("HB", "LAB", "Haemoglobin", tariffs)?.code)
    assertEquals("CHG-RAD-XR-CHEST", TariffCodeResolver.resolve("IMG-XR-CHEST", "IMAGING", "X-ray Chest PA", tariffs)?.code)
    assertEquals("CHG-RAD-XR-CHEST", TariffCodeResolver.resolve("DX", "IMAGING", "CHEST", tariffs)?.code)
    assertEquals("CHG-RAD-USG-ABD", TariffCodeResolver.resolve("US", "IMAGING", "Abdomen and Pelvis", tariffs)?.code)
    assertEquals("CHG-RAD-CT-HEAD", TariffCodeResolver.resolve("CT", "IMAGING", "HEAD", tariffs)?.code)
    assertEquals("CHG-PROC-APPEND", TariffCodeResolver.resolve("CHG-PROC-APPEND", "PROCEDURE", "Laparoscopic Appendectomy", tariffs)?.code)
    assertEquals("CHG-PROC-OT", TariffCodeResolver.resolve("Sutures", "PROCEDURE", "Sutures", tariffs)?.code)
    assertNull(TariffCodeResolver.resolve("UNKNOWN", "SERVICE", "Unknown", tariffs))
  }

  private fun tariff(
    code: String,
    name: String,
    category: String,
    price: String,
  ): TariffItem =
    TariffItem(
      code = code,
      name = name,
      category = category,
      priceInr = BigDecimal(price),
      hsnCode = "9993",
    )
}
