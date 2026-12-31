package com.squamed.core.billing.service

/** Pure package inclusions/exclusions classifier for package-linked admission charges. */
object PackageBillingRules {
  enum class Disposition {
    ALLOWED,
    INCLUDED,
    EXCLUDED,
    DEVIATION,
  }

  fun classify(
    chargeName: String?,
    chargeCode: String?,
    category: String?,
    inclusions: String?,
    exclusions: String?,
    deviationApproved: Boolean = false,
    deviationAllowed: Boolean = false,
  ): Disposition {
    val name = chargeName.orEmpty()
    val code = chargeCode.orEmpty()
    val cat = category.orEmpty()
    val normalizedCategory = cat.trim().lowercase()
    // The package header charge itself is always billable on the package line.
    if (normalizedCategory == "package" || code.uppercase().startsWith("PACKAGE-")) return Disposition.ALLOWED
    val inclusionTokens = tokens(inclusions)
    val exclusionTokens = tokens(exclusions)
    if (inclusionTokens.isEmpty() && exclusionTokens.isEmpty()) return Disposition.ALLOWED
    val haystack = listOf(name, code, cat).joinToString(" ").lowercase()
    if (exclusionTokens.any { matches(haystack, it) }) return Disposition.EXCLUDED
    if (inclusionTokens.any { matches(haystack, it) }) return Disposition.INCLUDED
    if (deviationApproved || deviationAllowed) return Disposition.ALLOWED
    return Disposition.DEVIATION
  }

  private fun matches(
    haystack: String,
    token: String,
  ): Boolean =
    haystack.contains(token) ||
      (token.endsWith("s") && token.length > 2 && haystack.contains(token.dropLast(1))) ||
      haystack.contains(token + "s")

  private fun tokens(raw: String?): List<String> =
    raw
      .orEmpty()
      .split(',', ';', '\n')
      .map { it.trim().lowercase() }
      .filter { it.length >= 2 }

  fun normalizeList(raw: String?): List<String> = tokens(raw)
}
