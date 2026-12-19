package com.squamed.core.worklists.api

import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

/**
 * One row on a role worklist. Every worklist returns the same shape so the web shell can render
 * a keyboard-first table, a mobile rounding card and an offline cache with one component.
 */
data class WorklistItemView(
  val id: String,
  val kind: String,
  val title: String,
  val subtitle: String? = null,
  val detail: String? = null,
  val patientId: UUID? = null,
  val patientName: String? = null,
  val mrn: String? = null,
  val status: String? = null,
  val priority: String? = null,
  val reference: String? = null,
  val token: String? = null,
  val location: String? = null,
  val amountInr: BigDecimal? = null,
  val amountDueInr: BigDecimal? = null,
  val dueAt: Instant? = null,
  val createdAt: Instant? = null,
  val deepLink: String? = null,
)

data class WorklistSummaryItem(
  val kind: String,
  val label: String,
  val count: Long,
  val href: String,
  val permission: String,
)

data class WorklistSummaryView(
  val generatedAt: Instant,
  val worklists: List<WorklistSummaryItem>,
)

data class PickerOptionView(
  val id: UUID,
  val label: String,
  val subtitle: String? = null,
)
