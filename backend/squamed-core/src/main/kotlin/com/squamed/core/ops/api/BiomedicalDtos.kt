package com.squamed.core.ops.api

import com.squamed.core.ops.domain.AssetDowntime
import com.squamed.core.ops.domain.AssetPmSchedule
import com.squamed.core.ops.domain.SafetyCheck
import com.squamed.core.ops.domain.VendorSla
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class PmScheduleCreateDto(
  val assetId: UUID,
  val scheduleType: String? = null,
  val frequencyDays: Int = 90,
  val lastDoneOn: LocalDate? = null,
  val nextDueOn: LocalDate? = null,
  val vendorId: UUID? = null,
  val notes: String? = null,
)

data class PmScheduleCompleteDto(
  val doneOn: LocalDate? = null,
  val notes: String? = null,
  val vendorId: UUID? = null,
)

data class PmScheduleView(
  val id: UUID?,
  val hospitalId: UUID,
  val assetId: UUID,
  val scheduleType: String,
  val frequencyDays: Int,
  val lastDoneOn: LocalDate?,
  val nextDueOn: LocalDate,
  val vendorId: UUID?,
  val active: Boolean,
  val overdue: Boolean,
  val notes: String?,
) {
  companion object {
    fun from(
      e: AssetPmSchedule,
      today: LocalDate = LocalDate.now(),
    ) = PmScheduleView(
      e.id,
      e.hospitalId,
      e.assetId,
      e.scheduleType,
      e.frequencyDays,
      e.lastDoneOn,
      e.nextDueOn,
      e.vendorId,
      e.active,
      e.active && e.nextDueOn.isBefore(today),
      e.notes,
    )
  }
}

data class DowntimeCreateDto(
  val assetId: UUID,
  val workOrderId: UUID? = null,
  val reason: String,
  val impact: String? = null,
  val startedAt: Instant? = null,
  val notes: String? = null,
)

data class DowntimeEndDto(
  val endedAt: Instant? = null,
  val notes: String? = null,
)

data class AssetDowntimeView(
  val id: UUID?,
  val hospitalId: UUID,
  val assetId: UUID,
  val workOrderId: UUID?,
  val reason: String,
  val startedAt: Instant?,
  val endedAt: Instant?,
  val downtimeMinutes: Int?,
  val impact: String,
  val notes: String?,
) {
  companion object {
    fun from(e: AssetDowntime) =
      AssetDowntimeView(e.id, e.hospitalId, e.assetId, e.workOrderId, e.reason, e.startedAt, e.endedAt, e.downtimeMinutes, e.impact, e.notes)
  }
}

data class VendorSlaCreateDto(
  val vendorId: UUID,
  val contractRef: String? = null,
  val responseHours: Int = 4,
  val resolutionHours: Int = 24,
  val uptimeTargetPct: BigDecimal? = null,
  val penaltyPct: BigDecimal? = null,
  val startsOn: LocalDate? = null,
  val endsOn: LocalDate? = null,
  val notes: String? = null,
)

data class VendorSlaStatusDto(
  val status: String,
)

data class VendorSlaView(
  val id: UUID?,
  val hospitalId: UUID,
  val vendorId: UUID,
  val contractRef: String?,
  val responseHours: Int,
  val resolutionHours: Int,
  val uptimeTargetPct: BigDecimal,
  val penaltyPct: BigDecimal,
  val startsOn: LocalDate?,
  val endsOn: LocalDate?,
  val status: String,
  val notes: String?,
) {
  companion object {
    fun from(e: VendorSla) =
      VendorSlaView(
        e.id,
        e.hospitalId,
        e.vendorId,
        e.contractRef,
        e.responseHours,
        e.resolutionHours,
        e.uptimeTargetPct,
        e.penaltyPct,
        e.startsOn,
        e.endsOn,
        e.status,
        e.notes,
      )
  }
}

data class VendorSlaPerformanceView(
  val slaId: UUID?,
  val vendorId: UUID,
  val contractRef: String?,
  val pmSchedules: Int,
  val overdueSchedules: Int,
  val compliancePct: BigDecimal,
  val status: String,
)

data class SafetyCheckCreateDto(
  val checkType: String? = null,
  val location: String,
  val checklistItem: String,
  val frequency: String? = null,
  val dueOn: LocalDate? = null,
)

data class SafetyCheckPerformDto(
  val result: String,
  val resultNotes: String? = null,
  val certificateRef: String? = null,
  val performedOn: LocalDate? = null,
)

data class SafetyCheckView(
  val id: UUID?,
  val hospitalId: UUID,
  val checkType: String,
  val location: String,
  val checklistItem: String,
  val frequency: String,
  val dueOn: LocalDate?,
  val performedOn: LocalDate?,
  val status: String,
  val resultNotes: String?,
  val performedBy: UUID?,
  val certificateRef: String?,
) {
  companion object {
    fun from(
      e: SafetyCheck,
      today: LocalDate = LocalDate.now(),
    ): SafetyCheckView {
      val dueOn = e.dueOn
      val effectiveStatus = if (e.status == "PENDING" && dueOn != null && dueOn.isBefore(today)) "OVERDUE" else e.status
      return SafetyCheckView(
        e.id,
        e.hospitalId,
        e.checkType,
        e.location,
        e.checklistItem,
        e.frequency,
        e.dueOn,
        e.performedOn,
        effectiveStatus,
        e.resultNotes,
        e.performedBy,
        e.certificateRef,
      )
    }
  }
}
