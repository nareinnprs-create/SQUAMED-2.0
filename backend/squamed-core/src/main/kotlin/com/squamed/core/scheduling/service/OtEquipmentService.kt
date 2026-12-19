package com.squamed.core.scheduling.service

import com.squamed.core.scheduling.api.EquipmentBookingCreateDto
import com.squamed.core.scheduling.api.EquipmentBookingView
import com.squamed.core.scheduling.api.OtScheduleCreateDto
import com.squamed.core.scheduling.api.OtScheduleView
import com.squamed.core.scheduling.domain.EquipmentBooking
import com.squamed.core.scheduling.domain.OtSchedule
import com.squamed.core.scheduling.repository.EquipmentBookingRepository
import com.squamed.core.scheduling.repository.OtScheduleRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.util.UUID

@Service
class OtEquipmentService(
  private val otScheduleRepository: OtScheduleRepository,
  private val equipmentBookingRepository: EquipmentBookingRepository,
) {
  @Transactional(readOnly = true)
  fun otSchedules(
    hospitalId: UUID,
    status: String?,
  ): List<OtScheduleView> =
    (
      if (status.isNullOrBlank()) {
        otScheduleRepository.findByHospitalIdOrderByScheduledStartAtAsc(
          hospitalId,
        )
      } else {
        otScheduleRepository.findByHospitalIdAndStatusOrderByScheduledStartAtAsc(hospitalId, status.uppercase())
      }
    ).map(OtScheduleView::from)

  @Transactional
  fun createOtSchedule(
    hospitalId: UUID,
    dto: OtScheduleCreateDto,
    actorId: UUID?,
  ): OtScheduleView {
    val theatre = dto.theatre.trim()
    val procedure = dto.procedureName.trim()
    if (theatre.isEmpty() || procedure.isEmpty()) throw IllegalArgumentException("OT_SCHEDULE_FIELDS_REQUIRED")
    val start = dto.scheduledStartAt
    val end = dto.scheduledEndAt ?: start.plus(Duration.ofHours(1))
    if (!end.isAfter(start)) throw IllegalArgumentException("OT_TIME_RANGE_INVALID")
    val conflict =
      otScheduleRepository
        .findByHospitalIdAndTheatreAndStatusIn(hospitalId, theatre, listOf("SCHEDULED", "IN_PROGRESS"))
        .any { existing ->
          val existingEnd = existing.scheduledEndAt ?: existing.scheduledStartAt.plus(Duration.ofHours(1))
          start.isBefore(existingEnd) && end.isAfter(existing.scheduledStartAt)
        }
    if (conflict) throw IllegalStateException("OT_THEATRE_CONFLICT")
    val saved =
      otScheduleRepository.save(
        OtSchedule(
          hospitalId = hospitalId,
          patientId = dto.patientId,
          surgeonId = dto.surgeonId,
          anaesthetistId = dto.anaesthetistId,
          theatre = theatre,
          procedureName = procedure,
          scheduledStartAt = start,
          scheduledEndAt = end,
          priority =
            dto.priority
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null } ?: "ELECTIVE",
          notes = dto.notes,
        ).also { it.createdBy = actorId },
      )
    return OtScheduleView.from(saved)
  }

  @Transactional
  fun updateOtStatus(
    id: UUID,
    hospitalId: UUID,
    status: String,
    actorId: UUID?,
  ): OtScheduleView {
    val schedule = otScheduleRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("OT_SCHEDULE_NOT_FOUND")
    val next = status.trim().uppercase()
    val allowed =
      when (schedule.status) {
        "SCHEDULED" -> setOf("IN_PROGRESS", "CANCELLED")
        "IN_PROGRESS" -> setOf("COMPLETED", "CANCELLED")
        else -> emptySet()
      }
    if (next !in allowed) throw IllegalStateException("OT_STATUS_TRANSITION_INVALID")
    schedule.status = next
    schedule.updatedBy = actorId
    return OtScheduleView.from(otScheduleRepository.save(schedule))
  }

  @Transactional(readOnly = true)
  fun equipmentBookings(
    hospitalId: UUID,
    status: String?,
  ): List<EquipmentBookingView> =
    (
      if (status.isNullOrBlank()) {
        equipmentBookingRepository.findByHospitalIdOrderByBookedFromAsc(
          hospitalId,
        )
      } else {
        equipmentBookingRepository.findByHospitalIdAndStatusOrderByBookedFromAsc(hospitalId, status.uppercase())
      }
    ).map(EquipmentBookingView::from)

  @Transactional
  fun createEquipmentBooking(
    hospitalId: UUID,
    dto: EquipmentBookingCreateDto,
    actorId: UUID?,
  ): EquipmentBookingView {
    val name = dto.equipmentName.trim()
    if (name.isEmpty()) throw IllegalArgumentException("EQUIPMENT_NAME_REQUIRED")
    val start = dto.bookedFrom
    val end = dto.bookedUntil ?: start.plus(Duration.ofHours(1))
    if (!end.isAfter(start)) throw IllegalArgumentException("EQUIPMENT_TIME_RANGE_INVALID")
    dto.otScheduleId?.let { otId ->
      otScheduleRepository.findByIdAndHospitalId(otId, hospitalId) ?: throw IllegalArgumentException("OT_SCHEDULE_NOT_FOUND")
    }
    val conflict =
      equipmentBookingRepository
        .findByHospitalIdAndEquipmentNameAndStatusIn(hospitalId, name, listOf("BOOKED", "IN_USE"))
        .any { existing ->
          val existingEnd = existing.bookedUntil ?: existing.bookedFrom.plus(Duration.ofHours(1))
          start.isBefore(existingEnd) && end.isAfter(existing.bookedFrom)
        }
    if (conflict) throw IllegalStateException("EQUIPMENT_ALREADY_BOOKED")
    val saved =
      equipmentBookingRepository.save(
        EquipmentBooking(
          hospitalId = hospitalId,
          equipmentName = name,
          equipmentCode = dto.equipmentCode?.trim()?.ifEmpty { null },
          assetId = dto.assetId,
          otScheduleId = dto.otScheduleId,
          patientId = dto.patientId,
          bookedFrom = start,
          bookedUntil = end,
          notes = dto.notes,
          bookedBy = actorId,
        ).also { it.createdBy = actorId },
      )
    return EquipmentBookingView.from(saved)
  }

  @Transactional
  fun updateEquipmentStatus(
    id: UUID,
    hospitalId: UUID,
    status: String,
    actorId: UUID?,
  ): EquipmentBookingView {
    val booking = equipmentBookingRepository.findByIdAndHospitalId(id, hospitalId) ?: throw IllegalArgumentException("EQUIPMENT_BOOKING_NOT_FOUND")
    val next = status.trim().uppercase()
    val allowed =
      when (booking.status) {
        "BOOKED" -> setOf("IN_USE", "CANCELLED")
        "IN_USE" -> setOf("RETURNED")
        else -> emptySet()
      }
    if (next !in allowed) throw IllegalStateException("EQUIPMENT_STATUS_TRANSITION_INVALID")
    booking.status = next
    booking.updatedBy = actorId
    return EquipmentBookingView.from(equipmentBookingRepository.save(booking))
  }
}
