package com.squamed.core.scribe.service

/**
 * 05.02: what a clinician actually changed in an AI draft. "N characters changed" cannot tell a corrected
 * dose from a reworded sentence, so the critical-field gate had nothing to count.
 *
 * The draft is the SOAP note the pipeline writes, with fixed section headers. Comparing those sections is
 * the only field structure the text has - and it is enough to say "the OBJECTIVE changed" and "a dose or a
 * measurement moved".
 */
object DraftDiff {
  private val SECTIONS = listOf("CHIEF COMPLAINT", "SUBJECTIVE", "OBJECTIVE", "ASSESSMENT", "PLAN")

  /** A dose or a measurement: a number with a clinical unit next to it. */
  private val CLINICAL_MEASURE =
    Regex("""\b\d+(?:\.\d+)?\s*(?:mg|mcg|g|kg|ml|l|units?|mmol|meq|bpm|mmhg|°c|degrees|c|%)\b""", RegexOption.IGNORE_CASE)

  /** Sections whose body differs between the two drafts, in draft order. */
  fun changedSections(
    before: String,
    after: String,
  ): List<String> {
    val old = split(before)
    val new = split(after)
    return SECTIONS.filter { section -> (old[section] ?: "").trim() != (new[section] ?: "").trim() }
  }

  /**
   * True when a section that changed contains a clinical measure that is not in the other version - i.e.
   * a number the clinician had to correct. Rewording, punctuation and added prose are not critical.
   */
  fun touchesClinicalMeasure(
    before: String,
    after: String,
  ): Boolean {
    val old = split(before)
    val new = split(after)
    return changedSections(before, after).any { section ->
      measures(old[section] ?: "") != measures(new[section] ?: "")
    }
  }

  private fun measures(text: String): List<String> =
    CLINICAL_MEASURE
      .findAll(text)
      .map { it.value.lowercase().replace(Regex("\\s+"), " ") }
      .sorted()
      .toList()

  private fun split(draft: String): Map<String, String> {
    val result = mutableMapOf<String, String>()
    var current: String? = null
    val body = StringBuilder()
    draft.lines().forEach { line ->
      val trimmed = line.trim()
      // A header is either the bare word or "HEADER: value" (the chief complaint is written inline).
      val header = SECTIONS.firstOrNull { trimmed == it || trimmed.startsWith("$it:") }
      if (header != null) {
        current?.let { result[it] = body.toString() }
        current = header
        body.clear()
        body.appendLine(trimmed.removePrefix(header).removePrefix(":").trim())
      } else if (current != null) {
        body.appendLine(line)
      }
    }
    current?.let { result[it] = body.toString() }
    return result
  }
}
