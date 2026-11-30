package com.squamed.core.common.time

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneId

/**
 * Defect found by running the suite across local midnight: reporting windows came from a local date but
 * were bounded in UTC, so the first hours of a local month fell into the previous UTC month and the
 * reports counted nothing. The same three lines had been copied into five services.
 */
class PeriodsTest {
  @Test
  fun `a month window follows the local month`() {
    val (from, to) = Periods.monthWindow("2026-12")
    val start = LocalDate.parse("2026-12-01").atStartOfDay(ZoneId.systemDefault()).toInstant()
    assertEquals(start, from)
    assertEquals(start.atZone(ZoneId.systemDefault()).plusMonths(1).toInstant(), to)
  }

  @Test
  fun `an event at 00-52 local on the first counts in that month`() {
    val (from, to) = Periods.monthWindow("2026-12")
    val event =
      LocalDate
        .parse("2026-12-01")
        .atStartOfDay(ZoneId.systemDefault())
        .plusMinutes(52)
        .toInstant()
    assertFalse(event.isBefore(from))
    assertTrue(event.isBefore(to))
  }

  @Test
  fun `consecutive months meet without a gap or an overlap`() {
    val (novFrom, novTo) = Periods.monthWindow("2026-11")
    val (decFrom, _) = Periods.monthWindow("2026-12")
    assertTrue(novFrom.isBefore(novTo))
    assertEquals(novTo, decFrom)
  }

  @Test
  fun `a day window is half-open and inclusive of its last day`() {
    val (from, to) = Periods.dayWindow(LocalDate.parse("2026-12-01"), LocalDate.parse("2026-12-03"))
    val firstMoment = LocalDate.parse("2026-12-01").atStartOfDay(ZoneId.systemDefault()).toInstant()
    val afterLast = LocalDate.parse("2026-12-04").atStartOfDay(ZoneId.systemDefault()).toInstant()
    assertEquals(firstMoment, from)
    assertEquals(afterLast, to)
  }
}
