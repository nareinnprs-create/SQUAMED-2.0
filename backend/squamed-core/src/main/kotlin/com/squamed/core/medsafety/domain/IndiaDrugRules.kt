package com.squamed.core.medsafety.domain

/** Pure India drug-safety classification rules shared by prescribing, dispensing and nursing hooks. */
object IndiaDrugRules {
  val HIGH_ALERT_TOKENS =
    listOf(
      "insulin",
      "heparin",
      "warfarin",
      "morphine",
      "potassium",
      "digoxin",
      "methotrexate",
      "magnesium",
      "sodium chloride",
      "concentrated",
      "adrenaline",
      "noradrenaline",
      "epinephrine",
      "norepinephrine",
      "amiodarone",
      "phenytoin",
      "lithium",
      "oxycodone",
      "fentanyl",
      "midazolam",
      "propofol",
      "atracurium",
      "vecuronium",
      "rocuronium",
    )

  val CHEMO_TOKENS =
    listOf(
      "cisplatin",
      "carboplatin",
      "oxaliplatin",
      "doxorubicin",
      "epirubicin",
      "daunorubicin",
      "cyclophosphamide",
      "ifosfamide",
      "paclitaxel",
      "docetaxel",
      "vincristine",
      "vinblastine",
      "vinorelbine",
      "methotrexate",
      "rituximab",
      "trastuzumab",
      "fluorouracil",
      "5-fluorouracil",
      "capecitabine",
      "gemcitabine",
      "pemetrexed",
      "etoposide",
      "irinotecan",
      "bleomycin",
      "dacarbazine",
      "temozolomide",
      "cytarabine",
      "asparaginase",
      "bortezomib",
      "lenalidomide",
      "thalidomide",
      "imatinib",
      "tamoxifen",
      "letrozole",
      "anastrozole",
      "melphalan",
      "chlorambucil",
      "hydroxyurea",
    )

  val RESTRICTED_ANTIBIOTIC_TOKENS =
    listOf(
      "meropenem",
      "imipenem",
      "ertapenem",
      "doripenem",
      "colistin",
      "polymyxin",
      "vancomycin",
      "teicoplanin",
      "linezolid",
      "daptomycin",
      "tigecycline",
      "piperacillin",
      "tazobactam",
      "cefepime",
      "ceftazidime",
      "ceftaroline",
      "ceftolozane",
      "aztreonam",
      "amikacin",
      "clindamycin",
      "fosfomycin",
    )

  val ANTIBIOTIC_TOKENS =
    listOf(
      "amoxicillin",
      "ampicillin",
      "penicillin",
      "benzylpenicillin",
      "cloxacillin",
      "cephalexin",
      "cefazolin",
      "cefuroxime",
      "cefixime",
      "cefpodoxime",
      "ceftriaxone",
      "cefotaxime",
      "azithromycin",
      "clarithromycin",
      "erythromycin",
      "doxycycline",
      "tetracycline",
      "ciprofloxacin",
      "levofloxacin",
      "ofloxacin",
      "moxifloxacin",
      "norfloxacin",
      "metronidazole",
      "tinidazole",
      "cotrimoxazole",
      "trimethoprim",
      "sulfamethoxazole",
      "nitrofurantoin",
      "gentamicin",
      "tobramycin",
      "streptomycin",
      "rifampicin",
      "isoniazid",
      "pyrazinamide",
      "ethambutol",
      "clavulanate",
      "clavulanic",
      "sulbactam",
      "antibiotic",
    )

  fun containsAny(
    text: String?,
    tokens: List<String>,
  ): Boolean {
    val haystack = text?.trim()?.lowercase() ?: return false
    if (haystack.isEmpty()) return false
    return tokens.any { haystack.contains(it) }
  }

  fun isHighAlert(text: String?): Boolean = containsAny(text, HIGH_ALERT_TOKENS)

  fun isChemo(text: String?): Boolean = containsAny(text, CHEMO_TOKENS)

  fun isRestrictedAntibiotic(text: String?): Boolean = containsAny(text, RESTRICTED_ANTIBIOTIC_TOKENS)

  fun isAntibiotic(
    text: String?,
    flaggedAntibiotic: Boolean = false,
  ): Boolean = flaggedAntibiotic || containsAny(text, ANTIBIOTIC_TOKENS) || containsAny(text, RESTRICTED_ANTIBIOTIC_TOKENS)

  /** Normalises Indian drug schedule notation (H, H1, X, OTC). */
  fun scheduleClass(schedule: String?): String {
    val raw = schedule?.trim()?.uppercase()?.replace(" ", "") ?: return "OTC"
    return when {
      raw.isEmpty() -> "OTC"
      raw == "H1" || raw == "SCHEDULEH1" || raw == "SCHH1" -> "H1"
      raw == "X" || raw == "SCHEDULEX" || raw == "SCHX" -> "X"
      raw == "H" || raw == "SCHEDULEH" || raw == "SCHH" -> "H"
      else -> raw.take(10)
    }
  }

  fun scheduleNotation(scheduleClass: String?): String? =
    when (scheduleClass?.trim()?.uppercase()) {
      "H" -> "Schedule H - prescription drug; not to be sold without the prescription of a Registered Medical Practitioner."
      "H1" -> "Schedule H1 - prescription drug; sale requires a separate register and prescription of a Registered Medical Practitioner."
      "X" -> "Schedule X - prescription drug; sale requires a licence and prescription of a Registered Medical Practitioner."
      else -> null
    }
}
