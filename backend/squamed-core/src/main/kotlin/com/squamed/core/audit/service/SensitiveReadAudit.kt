package com.squamed.core.audit.service

import java.util.Locale

/**
 * Path policy for read auditing: GET/HEAD reads of sensitive clinical/financial APIs are recorded
 * (actor, hospital, path, entity id) without auditing health, docs or other noisy read paths.
 */
object SensitiveReadAudit {
  private val PREFIX_ENTITY =
    linkedMapOf(
      "patients" to "Patient",
      "encounters" to "Encounter",
      "lab" to "LabOrder",
      "laboratory" to "LabOrder",
      "radiology" to "RadiologyOrder",
      "pharmacy" to "Pharmacy",
      "billing" to "Billing",
      "insurance" to "Insurance",
      "admissions" to "Admission",
      "ipd" to "Admission",
      "nursing" to "Nursing",
      "portal" to "Portal",
      "emergency" to "Emergency",
      "surgery" to "Surgery",
      "icu" to "Icu",
    )

  private val UUID_SEGMENT =
    Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")

  fun isSensitiveRead(
    method: String?,
    path: String?,
  ): Boolean {
    if (method?.uppercase(Locale.ROOT) !in setOf("GET", "HEAD")) return false
    val first = firstSegment(path) ?: return false
    return PREFIX_ENTITY.containsKey(first.lowercase(Locale.ROOT))
  }

  fun entityType(path: String?): String? {
    val first = firstSegment(path)?.lowercase(Locale.ROOT) ?: return null
    return PREFIX_ENTITY[first]
  }

  fun entityId(path: String?): String? {
    if (path.isNullOrBlank()) return null
    return UUID_SEGMENT.find(path)?.value
  }

  private fun firstSegment(path: String?): String? {
    if (path.isNullOrBlank()) return null
    val clean = path.substringBefore('?').trim()
    val prefix = "/api/v1/"
    if (!clean.startsWith(prefix)) return null
    return clean.removePrefix(prefix).split('/').firstOrNull { it.isNotBlank() }
  }
}
