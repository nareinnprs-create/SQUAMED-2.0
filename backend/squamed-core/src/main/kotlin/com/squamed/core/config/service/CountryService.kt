package com.squamed.core.config.service

import com.squamed.core.config.domain.CountryProfile
import com.squamed.core.config.domain.GstSlab
import com.squamed.core.config.domain.GstState
import com.squamed.core.config.repository.CountryProfileRepository
import com.squamed.core.config.repository.GstSlabRepository
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.math.RoundingMode

data class CountryView(
  val code: String,
  val name: String,
  val currency: String,
  val idScheme: String,
  val taxModel: String,
  val phonePattern: String?,
  val locale: String,
)

data class GstSlabView(
  val slabCode: String,
  val ratePercent: BigDecimal,
  val description: String?,
)

data class GstQuote(
  val slabCode: String,
  val ratePercent: BigDecimal,
  val taxableAmount: BigDecimal,
  val intraState: Boolean,
  val cgst: BigDecimal,
  val sgst: BigDecimal,
  val igst: BigDecimal,
  val totalTax: BigDecimal,
  val totalAmount: BigDecimal,
  // 08.05: what the two inputs resolved to, so a caller can see the match rather than guess it.
  val supplierStateCode: String,
  val placeOfSupplyCode: String,
)

/**
 * 08.05: India as the second country. GST is the part of the country pack that is law rather than
 * content: the slab is data, and the intra-state split (CGST + SGST) versus inter-state IGST is a
 * rule, so it is encoded and tested rather than left to each invoice caller.
 *
 * The claim adapters (PM-JAY / CGHS) and the India drug master are content from the payer and the
 * regulator; this service does not invent them.
 */
@Service
class CountryService(
  private val countryRepository: CountryProfileRepository,
  private val gstSlabRepository: GstSlabRepository,
  private val gstStateRepository: com.squamed.core.config.repository.GstStateRepository,
) {
  companion object {
    private const val INDIA = "IN"
    private val MONEY = 2
    private val ABHA = Regex("^[0-9]{2}-?[0-9]{4}-?[0-9]{4}-?[0-9]{4}$")
  }

  fun countries(): List<CountryView> = countryRepository.findByActiveTrueOrderByCodeAsc().map(::view)

  fun country(code: String): CountryView = view(findCountry(code))

  fun gstSlabs(): List<GstSlabView> = gstSlabRepository.findByCountryCodeOrderByRatePercentAsc(INDIA).map(::view)

  /**
   * Intra-state supply splits the slab into CGST + SGST at half the rate each; inter-state supply
   * charges the full rate as IGST. One of the two is always zero.
   */
  fun gstQuote(
    slabCode: String,
    taxableAmount: BigDecimal,
    supplierState: String,
    placeOfSupply: String,
  ): GstQuote {
    require(taxableAmount.signum() >= 0) { "GST_AMOUNT_INVALID" }
    require(supplierState.isNotBlank() && placeOfSupply.isNotBlank()) { "GST_STATE_REQUIRED" }
    // 08.05: resolve both sides to an official state code first. Comparing free text made "KA" and
    // "Karnataka" different states, and a typo chose IGST over CGST+SGST without anyone noticing.
    val supplier = resolveState(supplierState)
    val supply = resolveState(placeOfSupply)
    val slab =
      gstSlabRepository.findByCountryCodeAndSlabCode(INDIA, slabCode.uppercase())
        ?: throw IllegalArgumentException("GST_SLAB_NOT_FOUND: $slabCode")
    val intraState = supplier.code == supply.code
    val rate = slab.ratePercent
    val half = rate.divide(BigDecimal.valueOf(2), 4, RoundingMode.HALF_UP)
    val cgst = if (intraState) taxableAmount.multiply(half).divide(BigDecimal.valueOf(100), MONEY, RoundingMode.HALF_UP) else BigDecimal.ZERO.setScale(MONEY)
    val sgst = cgst
    val igst = if (intraState) BigDecimal.ZERO.setScale(MONEY) else taxableAmount.multiply(rate).divide(BigDecimal.valueOf(100), MONEY, RoundingMode.HALF_UP)
    val totalTax = cgst + sgst + igst
    return GstQuote(
      slabCode = slab.slabCode,
      ratePercent = rate,
      taxableAmount = taxableAmount.setScale(MONEY, RoundingMode.HALF_UP),
      intraState = intraState,
      supplierStateCode = supplier.code,
      placeOfSupplyCode = supply.code,
      cgst = cgst,
      sgst = sgst,
      igst = igst,
      totalTax = totalTax,
      totalAmount = taxableAmount.setScale(MONEY, RoundingMode.HALF_UP) + totalTax,
    )
  }

  /** ABHA is 14 digits, optionally hyphenated 2-4-4-4. Format only: the registry is external. */
  fun validateAbha(abha: String): Boolean = ABHA.matches(abha.trim())

  private fun findCountry(code: String): CountryProfile =
    countryRepository.findByCodeIgnoreCase(code) ?: throw IllegalArgumentException("COUNTRY_NOT_FOUND: $code")

  private fun view(country: CountryProfile): CountryView =
    CountryView(
      code = country.code,
      name = country.name,
      currency = country.currency,
      idScheme = country.idScheme,
      taxModel = country.taxModel,
      phonePattern = country.phonePattern,
      locale = country.locale,
    )

  private fun resolveState(input: String): GstState {
    val trimmed = input.trim()
    val byCode = if (trimmed.length == 2 && trimmed.all { it.isDigit() }) gstStateRepository.findByCountryCodeAndCode(INDIA, trimmed) else null
    return byCode
      ?: gstStateRepository.findByCountryCodeAndNameIgnoreCase(INDIA, trimmed)
      ?: throw IllegalArgumentException("GST_STATE_UNKNOWN: $trimmed")
  }

  private fun view(slab: GstSlab): GstSlabView = GstSlabView(slab.slabCode, slab.ratePercent, slab.description)
}
