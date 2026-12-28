package com.squamed.core.billing.service

import com.squamed.core.billing.domain.TariffItem

/**
 * Resolves performed clinical codes (lab test codes, radiology modality/body part, OT procedure
 * codes) onto the seeded tariff master codes (CHG-LAB-*, CHG-RAD-*, CHG-PROC-*).
 */
object TariffCodeResolver {
  private val labAliases =
    mapOf(
      "TROP-I" to "TROPI",
      "HS-CRP" to "CRP",
      "VIT-D" to "VITD",
      "VIT-B12" to "VITB12",
      "BETA-HCG" to "BETAHCG",
      "PT-INR" to "PTINR",
      "D-DIMER" to "DDIMER",
      "URINE-RE" to "URINE",
      "URINE-CS" to "UCULT",
      "BLOOD-CS" to "BCULT",
      "DENGUE-NS1" to "DENGUE",
      "MALARIA-ANTIGEN" to "MALARIA",
      "PAP-SMEAR" to "PAPSMEAR",
      "BIOPSY-HPE" to "BIOPSY",
    )

  private val modalityPrefixes =
    mapOf(
      "DX" to "XR",
      "DR" to "XR",
      "XR" to "XR",
      "X-RAY" to "XR",
      "US" to "USG",
      "USG" to "USG",
      "ULTRASOUND" to "USG",
      "CT" to "CT",
      "MR" to "MRI",
      "MRI" to "MRI",
      "MG" to "MAMMO",
      "MAMMO" to "MAMMO",
      "MAMMOGRAPHY" to "MAMMO",
      "PET" to "PETCT",
      "PETCT" to "PETCT",
      "PET-CT" to "PETCT",
      "DSA" to "DSA",
      "FL" to "FL",
      "FLUORO" to "FL",
      "FLUOROSCOPY" to "FL",
    )

  private val radiologyFallback =
    mapOf(
      "XR" to listOf("CHG-RAD-XR", "CHG-RAD-XR-CHEST", "RAD-XR-CHEST"),
      "USG" to listOf("CHG-RAD-USG", "CHG-RAD-USG-ABD", "RAD-USG-ABD"),
      "CT" to listOf("CHG-RAD-CT-HEAD", "CHG-RAD-CT-CHEST"),
      "MRI" to listOf("CHG-RAD-MRI-BRAIN", "CHG-RAD-MRI-SPINE"),
      "MAMMO" to listOf("CHG-RAD-MAMMO"),
      "PETCT" to listOf("CHG-RAD-PETCT"),
      "DSA" to listOf("CHG-RAD-DSA"),
      "FL" to listOf("CHG-RAD-BARIUM"),
    )

  fun resolve(
    code: String?,
    category: String?,
    name: String?,
    tariffs: List<TariffItem>,
  ): TariffItem? {
    val active = tariffs.filter { it.isActive }
    if (active.isEmpty()) return null
    val byCode = active.associateBy { it.code.trim().uppercase() }
    candidates(code, category, name).forEach { candidate -> byCode[candidate]?.let { return it } }
    val normalizedName = name?.trim()?.lowercase()
    if (!normalizedName.isNullOrEmpty()) {
      active.firstOrNull { it.name.trim().lowercase() == normalizedName }?.let { return it }
    }
    return null
  }

  fun candidates(
    code: String?,
    category: String?,
    name: String?,
  ): List<String> {
    val out = LinkedHashSet<String>()
    val raw = code?.trim()?.uppercase()?.takeIf { it.isNotEmpty() }
    val cat = category?.trim()?.uppercase().orEmpty()
    if (raw != null) {
      out.add(raw)
      if (raw.startsWith("DEMO-")) {
        val base = raw.removePrefix("DEMO-")
        addLabVariants(out, base)
        addProcedureCandidates(out, base)
      }
      if (raw.startsWith("IMG-")) {
        addRadiologyCandidates(out, raw, name)
      }
      if (raw.startsWith("LAB-")) {
        out.add("CHG-$raw")
        out.add("CHG-LAB-${raw.removePrefix("LAB-")}")
      }
      if (raw.startsWith("RAD-")) {
        out.add("CHG-$raw")
      }
      if (raw.startsWith("PROC-") || raw.startsWith("CHG-PROC-") || raw.startsWith("CHG-OT-")) {
        addProcedureCandidates(out, raw)
      }
      if (raw.startsWith("CHG-")) {
        out.add(raw.removePrefix("CHG-"))
      }
      if (cat in setOf("LAB", "LABORATORY", "LABS") || raw in labAliases.keys) {
        addLabVariants(out, raw.removePrefix("DEMO-").removePrefix("LAB-"))
      }
      if (cat in setOf("IMAGING", "RADIOLOGY", "RAD") || modalityPrefixes.containsKey(raw)) {
        addRadiologyCandidates(out, raw, name)
      }
      if (cat in setOf("PROCEDURE", "SURGERY", "OT")) {
        addProcedureCandidates(out, raw)
      }
    }
    when (cat) {
      "LAB", "LABORATORY", "LABS" -> {
        out.add("CHG-LAB-CBC")
        out.add("LAB-CBC")
      }

      "IMAGING", "RADIOLOGY", "RAD" -> {
        out.add("CHG-RAD-XR")
        out.add("RAD-XR-CHEST")
        out.add("CHG-RAD-USG")
        out.add("RAD-USG-ABD")
      }

      "PROCEDURE", "SURGERY", "OT" -> {
        out.add("CHG-PROC-OT")
        out.add("PROC-OT-MAJOR")
        out.add("CHG-OT-MAJOR")
      }

      "PHARMACY" -> {
        out.add("CHG-PHARM")
        out.add("PHARM-DISP")
      }
    }
    return out.toList()
  }

  private fun addLabVariants(
    out: MutableSet<String>,
    rawBase: String,
  ) {
    val base = rawBase.trim().trim('-')
    if (base.isEmpty()) return
    val aliased = labAliases[base]
    val variants = listOfNotNull(base, aliased).distinct()
    variants.forEach { variant ->
      out.add("CHG-LAB-$variant")
      out.add("LAB-$variant")
    }
    out.add("CHG-$base")
  }

  private fun addProcedureCandidates(
    out: MutableSet<String>,
    raw: String,
  ) {
    val stripped = raw.removePrefix("CHG-PROC-").removePrefix("CHG-").removePrefix("PROC-")
    if (raw != "CHG-OT-MAJOR" && raw != "CHG-OT-MINOR") {
      out.add("CHG-$raw")
    }
    out.add("CHG-PROC-$raw")
    out.add("PROC-$raw")
    out.add("CHG-PROC-$stripped")
    out.add("PROC-$stripped")
    if (stripped.contains("OT")) {
      out.add("CHG-PROC-OT")
      out.add("CHG-OT-MAJOR")
      out.add("PROC-OT-MAJOR")
    }
  }

  private fun addRadiologyCandidates(
    out: MutableSet<String>,
    raw: String,
    name: String?,
  ) {
    if (raw.startsWith("IMG-")) {
      val rest = raw.removePrefix("IMG-")
      out.add("CHG-RAD-$rest")
      out.add("RAD-$rest")
      val prefix = rest.substringBefore('-')
      val mapped = modalityPrefixes[prefix] ?: prefix
      radiologyFallback[mapped]?.forEach { out.add(it) }
      when {
        rest.startsWith("PET") -> radiologyFallback["PETCT"]?.forEach { out.add(it) }
        rest.startsWith("DSA") -> radiologyFallback["DSA"]?.forEach { out.add(it) }
        rest.startsWith("BARIUM") -> radiologyFallback["FL"]?.forEach { out.add(it) }
        rest.startsWith("MAMMO") -> radiologyFallback["MAMMO"]?.forEach { out.add(it) }
      }
      val bodyPart = normalizeBodyPart(name, mapped)
      if (bodyPart != null) {
        out.add("CHG-RAD-$mapped-$bodyPart")
        out.add("RAD-$mapped-$bodyPart")
      }
      return
    }
    val modality = modalityPrefixes[raw] ?: return
    val bodyPart = normalizeBodyPart(name, modality)
    if (bodyPart != null) {
      out.add("CHG-RAD-$modality-$bodyPart")
      out.add("RAD-$modality-$bodyPart")
    }
    out.add("CHG-RAD-$modality")
    out.add("RAD-$modality")
    radiologyFallback[modality]?.forEach { out.add(it) }
  }

  private fun normalizeBodyPart(
    name: String?,
    modality: String,
  ): String? {
    val raw =
      name
        ?.trim()
        ?.uppercase()
        ?.replace(Regex("[^A-Z0-9]+"), "-")
        ?.trim('-')
        ?.takeIf { it.isNotEmpty() }
        ?: return null
    val cleaned = raw.removePrefix("RIGHT-").removePrefix("LEFT-").removePrefix("BILATERAL-")
    return when {
      cleaned.contains("CHEST") -> "CHEST"
      cleaned.contains("ABDOMEN") || cleaned.contains("ABD") -> "ABD"
      cleaned.contains("BRAIN") -> if (modality == "MRI") "BRAIN" else "HEAD"
      cleaned.contains("HEAD") -> "HEAD"
      cleaned.contains("KNEE") -> "KNEE"
      cleaned.contains("SPINE") || cleaned.contains("LUMBAR") || cleaned.contains("CERVICAL") -> "SPINE"
      cleaned.contains("THYROID") -> "THYROID"
      cleaned.contains("OBSTETRIC") || cleaned == "OBS" -> "OBS"
      cleaned.contains("CORONARY") || cleaned.contains("HEART") -> "CORONARY"
      cleaned.contains("HIP") -> "HIP"
      cleaned.contains("PELVIS") -> "PELVIS"
      cleaned.contains("SHOULDER") -> "SHOULDER"
      cleaned.contains("WRIST") -> "WRIST"
      cleaned.contains("ANKLE") -> "ANKLE"
      else -> cleaned
    }
  }
}
