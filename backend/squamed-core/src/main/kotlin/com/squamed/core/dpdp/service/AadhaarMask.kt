package com.squamed.core.dpdp.service

/** Masks Aadhaar identifier values to last 4 digits for read surfaces; registration lookups keep raw values. */
object AadhaarMask {
  private val AADHAAR_TYPES = setOf("AADHAAR", "AADHAR", "AADHAAR_NUMBER", "UID")

  fun isAadhaar(idType: String?): Boolean = idType?.trim()?.uppercase() in AADHAAR_TYPES

  fun mask(
    idType: String?,
    idValue: String?,
  ): String? {
    if (idValue == null) return null
    if (!isAadhaar(idType)) return idValue
    val digits = idValue.filter { it.isDigit() }
    if (digits.length <= 4) return "XXXX-XXXX-$digits"
    return "XXXX-XXXX-${digits.takeLast(4)}"
  }
}
