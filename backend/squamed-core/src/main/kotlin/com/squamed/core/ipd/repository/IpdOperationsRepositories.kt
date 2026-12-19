package com.squamed.core.ipd.repository

import com.squamed.core.ipd.domain.BedHousekeeping
import com.squamed.core.ipd.domain.BedReservation
import com.squamed.core.ipd.domain.DischargeClearance
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface BedHousekeepingRepository : JpaRepository<BedHousekeeping, UUID> {
  fun findByHospitalIdOrderByRequestedAtDesc(hospitalId: UUID): List<BedHousekeeping>

  fun findByHospitalIdAndStatusOrderByRequestedAtAsc(
    hospitalId: UUID,
    status: String,
  ): List<BedHousekeeping>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BedHousekeeping?

  fun findFirstByBedIdAndStatusInOrderByRequestedAtDesc(
    bedId: UUID,
    statuses: Collection<String>,
  ): BedHousekeeping?
}

interface BedReservationRepository : JpaRepository<BedReservation, UUID> {
  fun findByHospitalIdOrderByReservedFromDesc(hospitalId: UUID): List<BedReservation>

  fun findByHospitalIdAndStatusOrderByReservedFromDesc(
    hospitalId: UUID,
    status: String,
  ): List<BedReservation>

  fun findByHospitalIdAndBedIdAndStatus(
    hospitalId: UUID,
    bedId: UUID,
    status: String,
  ): List<BedReservation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): BedReservation?
}

interface DischargeClearanceRepository : JpaRepository<DischargeClearance, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<DischargeClearance>

  fun findByHospitalIdAndStatusOrderByCreatedAtDesc(
    hospitalId: UUID,
    status: String,
  ): List<DischargeClearance>

  fun findByAdmissionId(admissionId: UUID): DischargeClearance?

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): DischargeClearance?
}
