package com.squamed.core.statutory.service

/** PCPNDT Form F rules for ultrasound (USG) radiology orders. */
object PcpndtFormFRules {
  private val ULTRASOUND_MODALITIES = setOf("USG", "US", "ULTRASOUND", "ULTRASONOGRAPHY", "SONOGRAPHY")
  private val ULTRASOUND_TEXT =
    Regex("(?i)\\b(usg|ultrasound|ultrasonography|sonography|sonologist|obstetric|foetal|fetal|doppler)\\b")

  fun requiresFormF(
    modality: String?,
    procedureName: String?,
  ): Boolean =
    modality?.trim()?.uppercase() in ULTRASOUND_MODALITIES ||
      ULTRASOUND_TEXT.containsMatchIn(procedureName.orEmpty())

  fun normalizeFormType(
    requested: String?,
    requiresFormF: Boolean,
  ): String {
    val formType = requested?.trim()?.uppercase()?.ifEmpty { null } ?: "FORM_F"
    if (requiresFormF && formType != "FORM_F") throw IllegalArgumentException("PCPNDT_FORM_F_REQUIRED")
    return formType
  }
}
