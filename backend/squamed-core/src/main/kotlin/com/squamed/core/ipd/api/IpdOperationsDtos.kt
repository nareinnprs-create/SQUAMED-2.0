package com.squamed.core.ipd.api

import com.squamed.core.ipd.domain.BedHousekeeping
import com.squamed.core.ipd.domain.BedReservation
import com.squamed.core.ipd.domain.DischargeClearance
import java.time.Instant
import java.util.UUID

data class HousekeepingRequestDto(
  val bedId: UUID,
  val admissionId: UUID? = null,
  val priority: String? = null,
  val notes: String? = null,
  val assignedTo: UUID? = null,
)

data class HousekeepingActionDto(
  val notes: String? = null,
  val assignedTo: UUID? = null,
)

data class BedHousekeepingView(
  val id: UUID?,
  val hospitalId: UUID,
  val bedId: UUID,
  val admissionId: UUID?,
  val status: String,
  val priority: String,
  val assignedTo: UUID?,
  val notes: String?,
  val requestedAt: Instant?,
  val startedAt: Instant?,
  val completedAt: Instant?,
  val turnaroundMinutes: Int?,
) {
  companion object {
    fun from(e: BedHousekeeping) =
      BedHousekeepingView(
        e.id,
        e.hospitalId,
        e.bedId,
        e.admissionId,
        e.status,
        e.priority,
        e.assignedTo,
        e.notes,
        e.requestedAt,
        e.startedAt,
        e.completedAt,
        e.turnaroundMinutes,
      )
  }
}

data class ReservationCreateDto(
  val bedId: UUID,
  val patientId: UUID,
  val admissionId: UUID? = null,
  val reservedUntil: Instant? = null,
  val reason: String? = null,
)

data class ReservationFulfilDto(
  val admissionId: UUID? = null,
)

data class BedReservationView(
  val id: UUID?,
  val hospitalId: UUID,
  val bedId: UUID,
  val patientId: UUID,
  val admissionId: UUID?,
  val reservedFrom: Instant?,
  val reservedUntil: Instant?,
  val status: String,
  val reason: String?,
  val reservedBy: UUID?,
  val releasedAt: Instant?,
) {
  companion object {
    fun from(e: BedReservation) =
      BedReservationView(
        e.id,
        e.hospitalId,
        e.bedId,
        e.patientId,
        e.admissionId,
        e.reservedFrom,
        e.reservedUntil,
        e.status,
        e.reason,
        e.reservedBy,
        e.releasedAt,
      )
  }
}

data class ClearanceItemDto(
  val item: String,
  val cleared: Boolean,
  val notes: String? = null,
)

data class DischargeClearanceView(
  val id: UUID?,
  val hospitalId: UUID,
  val admissionId: UUID,
  val status: String,
  val pharmacyCleared: Boolean,
  val billingCleared: Boolean,
  val nursingCleared: Boolean,
  val dietCleared: Boolean,
  val recordsCleared: Boolean,
  val adminCleared: Boolean,
  val pendingItems: List<String>,
  val notes: String?,
  val clearedBy: UUID?,
  val clearedAt: Instant?,
) {
  companion object {
    fun from(e: DischargeClearance): DischargeClearanceView {
      val pending =
        buildList {
          if (!e.pharmacyCleared) add("pharmacy")
          if (!e.billingCleared) add("billing")
          if (!e.nursingCleared) add("nursing")
          if (!e.dietCleared) add("diet")
          if (!e.recordsCleared) add("records")
          if (!e.adminCleared) add("admin")
        }
      return DischargeClearanceView(
        e.id,
        e.hospitalId,
        e.admissionId,
        e.status,
        e.pharmacyCleared,
        e.billingCleared,
        e.nursingCleared,
        e.dietCleared,
        e.recordsCleared,
        e.adminCleared,
        pending,
        e.notes,
        e.clearedBy,
        e.clearedAt,
      )
    }
  }
}
