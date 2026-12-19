package com.squamed.core.scheduling.repository

import com.squamed.core.scheduling.domain.EquipmentBooking
import com.squamed.core.scheduling.domain.OtSchedule
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface OtScheduleRepository : JpaRepository<OtSchedule, UUID> {
  fun findByHospitalIdOrderByScheduledStartAtAsc(hospitalId: UUID): List<OtSchedule>

  fun findByHospitalIdAndStatusOrderByScheduledStartAtAsc(
    hospitalId: UUID,
    status: String,
  ): List<OtSchedule>

  fun findByHospitalIdAndTheatreAndStatusIn(
    hospitalId: UUID,
    theatre: String,
    statuses: Collection<String>,
  ): List<OtSchedule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): OtSchedule?
}

interface EquipmentBookingRepository : JpaRepository<EquipmentBooking, UUID> {
  fun findByHospitalIdOrderByBookedFromAsc(hospitalId: UUID): List<EquipmentBooking>

  fun findByHospitalIdAndStatusOrderByBookedFromAsc(
    hospitalId: UUID,
    status: String,
  ): List<EquipmentBooking>

  fun findByHospitalIdAndEquipmentNameAndStatusIn(
    hospitalId: UUID,
    equipmentName: String,
    statuses: Collection<String>,
  ): List<EquipmentBooking>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EquipmentBooking?
}
