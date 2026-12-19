package com.squamed.core.scheduling.api

import com.squamed.core.scheduling.domain.EquipmentBooking
import com.squamed.core.scheduling.domain.OtSchedule
import java.time.Instant
import java.util.UUID

data class OtScheduleCreateDto(
  val patientId: UUID,
  val surgeonId: UUID? = null,
  val anaesthetistId: UUID? = null,
  val theatre: String,
  val procedureName: String,
  val scheduledStartAt: Instant,
  val scheduledEndAt: Instant? = null,
  val priority: String? = null,
  val notes: String? = null,
)

data class OtScheduleStatusDto(
  val status: String,
)

data class OtScheduleView(
  val id: UUID?,
  val hospitalId: UUID,
  val patientId: UUID,
  val surgeonId: UUID?,
  val anaesthetistId: UUID?,
  val theatre: String,
  val procedureName: String,
  val scheduledStartAt: Instant?,
  val scheduledEndAt: Instant?,
  val status: String,
  val priority: String,
  val notes: String?,
) {
  companion object {
    fun from(e: OtSchedule) =
      OtScheduleView(
        e.id,
        e.hospitalId,
        e.patientId,
        e.surgeonId,
        e.anaesthetistId,
        e.theatre,
        e.procedureName,
        e.scheduledStartAt,
        e.scheduledEndAt,
        e.status,
        e.priority,
        e.notes,
      )
  }
}

data class EquipmentBookingCreateDto(
  val equipmentName: String,
  val equipmentCode: String? = null,
  val assetId: UUID? = null,
  val otScheduleId: UUID? = null,
  val patientId: UUID? = null,
  val bookedFrom: Instant,
  val bookedUntil: Instant? = null,
  val notes: String? = null,
)

data class EquipmentBookingStatusDto(
  val status: String,
)

data class EquipmentBookingView(
  val id: UUID?,
  val hospitalId: UUID,
  val equipmentName: String,
  val equipmentCode: String?,
  val assetId: UUID?,
  val otScheduleId: UUID?,
  val patientId: UUID?,
  val bookedFrom: Instant?,
  val bookedUntil: Instant?,
  val status: String,
  val notes: String?,
  val bookedBy: UUID?,
) {
  companion object {
    fun from(e: EquipmentBooking) =
      EquipmentBookingView(
        e.id,
        e.hospitalId,
        e.equipmentName,
        e.equipmentCode,
        e.assetId,
        e.otScheduleId,
        e.patientId,
        e.bookedFrom,
        e.bookedUntil,
        e.status,
        e.notes,
        e.bookedBy,
      )
  }
}
