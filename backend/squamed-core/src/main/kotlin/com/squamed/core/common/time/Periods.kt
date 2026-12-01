package com.squamed.core.common.time

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Reporting windows. The period always comes from a **local** date (the caller's month or day), so its
 * boundaries must be local too: computing them in UTC silently dropped the first hours of a month for
 * every timezone ahead of UTC, and a report run just after local midnight counted nothing.
 *
 * "Local" is the hospital's zone, not the server's: a group spanning Doha and Singapore has two
 * Decembers, and a report that says "December" must mean the tenant's December. Callers without a
 * hospital fall back to the server zone.
 */
object Periods {
  /** `period` is `yyyy-MM`. */
  fun monthWindow(
    period: String,
    zone: ZoneId = ZoneId.systemDefault(),
  ): Pair<Instant, Instant> {
    val start = LocalDate.parse("$period-01")
    return start.atStartOfDay(zone).toInstant() to start.plusMonths(1).atStartOfDay(zone).toInstant()
  }

  /** Inclusive day range, expressed as a half-open instant window. */
  fun dayWindow(
    start: LocalDate,
    endInclusive: LocalDate,
    zone: ZoneId = ZoneId.systemDefault(),
  ): Pair<Instant, Instant> = start.atStartOfDay(zone).toInstant() to endInclusive.plusDays(1).atStartOfDay(zone).toInstant()

  /** A hospital's zone by name, falling back to the server zone when it is blank or unparseable. */
  fun zoneOf(name: String?): ZoneId =
    name
      ?.takeIf { it.isNotBlank() }
      ?.let { runCatching { ZoneId.of(it) }.getOrNull() }
      ?: ZoneId.systemDefault()
}
