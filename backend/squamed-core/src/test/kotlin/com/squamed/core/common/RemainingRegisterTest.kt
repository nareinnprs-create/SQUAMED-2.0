package com.squamed.core.common

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * The remaining-work register is a promise: every section that is not COMPLETE is in it, every row has an
 * owner and a runnable acceptance check, and nothing is skipped by grouping. This test is what keeps that
 * promise honest when sections are closed and the register is edited.
 *
 * Update the expected set here and the register together - a section that changes status must be visible
 * in both, or this fails.
 */
class RemainingRegisterTest {
  private val register = File("../../reports/REMAINING.md").readText()

  /** The 23 sections behind the board's 67 COMPLETE: 21 SECTION REVIEW + 1 IN PROGRESS + 1 PLANNED. */
  private val notComplete =
    setOf(
      "01.10",
      "01.12",
      "02.09",
      "03.04",
      "04.04",
      "04.09",
      "05.02",
      "05.05",
      "05.08",
      "06.02",
      "06.07",
      "06.09",
      "07.06",
      "07.10",
      "07.11",
      "08.01",
      "08.02",
      "08.03",
      "08.04",
      "08.05",
      "08.06",
      "08.07",
      "08.08",
    )

  private val rows: List<List<String>> =
    register
      .lines()
      .filter { it.startsWith("| R-") }
      .map { line ->
        line
          .trim()
          .trim('|')
          .split('|')
          .map { it.trim() }
      }

  @Test
  fun `the register declares exactly the sections that are not complete`() {
    val declared =
      Regex("<!-- sections-not-complete: ([^>]+) -->")
        .find(register)
        ?.groupValues
        ?.get(1)
        ?.split(',')
        ?.map { it.trim() }
        ?.toSet()
    assertEquals(notComplete, declared, "the declared list and the expected set must match")
  }

  @Test
  fun `every section that is not complete has at least one row`() {
    // Sections are named in the headings, not in the rows: one heading may cover more than one section.
    val mentioned =
      register
        .lines()
        .filter { it.startsWith("## ") }
        .flatMap { line -> Regex("""\d{2}\.\d{2}""").findAll(line).map { it.value }.toList() }
        .toSet()
    val missing = notComplete.filterNot { it in mentioned }
    assertTrue(missing.isEmpty(), "sections with no row in the register: $missing")
  }

  @Test
  fun `every row has an id, an owner and an acceptance check`() {
    assertTrue(rows.isNotEmpty(), "the register has no rows")
    rows.forEach { cells ->
      assertEquals(5, cells.size, "row ${cells.firstOrNull()} does not have 5 columns: $cells")
      val (id, item, cls, owner, acceptance) = listOf(cells[0], cells[1], cells[2], cells[3], cells[4])
      assertTrue(id.startsWith("R-"), "bad id: $id")
      assertTrue(item.length > 10, "row $id has no item")
      assertTrue(cls in setOf("E", "H", "D", "I", "P"), "row $id has an unknown class: $cls")
      assertTrue(owner.length > 2, "row $id has no owner")
      assertTrue(acceptance.length > 15, "row $id has no runnable acceptance check")
    }
  }

  @Test
  fun `row ids are unique`() {
    val ids = rows.map { it[0] }
    assertEquals(ids.size, ids.toSet().size, "duplicate ids in the register")
  }
}
