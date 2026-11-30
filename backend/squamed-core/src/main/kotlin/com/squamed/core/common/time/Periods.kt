package com.squamed.core.common.time

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Reporting windows. The period always comes from a **local** date (the caller's month or day), so its
 * boundaries must be local too: computing them in UTC silently dropped the first hours of a month for
 * every timezone ahead of UTC, and a report run just after local midnight counted nothing.
 *
 * Kept in one place because the same three-line window was copied into five services, and four of them
 * had the UTC version.
 */
object Periods {
  /** `period` is `yyyy-MM`. */
  fun monthWindow(period: String): Pair<Instant, Instant> {
    val start = LocalDate.parse("$period-01")
    return start.atStartOfDay(ZoneId.systemDefault()).toInstant() to
      start.plusMonths(1).atStartOfDay(ZoneId.systemDefault()).toInstant()
  }

  /** Inclusive day range, expressed as a half-open instant window. */
  fun dayWindow(
    start: LocalDate,
    endInclusive: LocalDate,
  ): Pair<Instant, Instant> =
    start.atStartOfDay(ZoneId.systemDefault()).toInstant() to
      endInclusive.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant()
}
