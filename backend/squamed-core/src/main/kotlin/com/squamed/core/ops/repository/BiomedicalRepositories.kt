package com.squamed.core.ops.repository

import com.squamed.core.ops.domain.AssetDowntime
import com.squamed.core.ops.domain.AssetPmSchedule
import com.squamed.core.ops.domain.SafetyCheck
import com.squamed.core.ops.domain.VendorSla
import org.springframework.data.jpa.repository.JpaRepository
import java.time.LocalDate
import java.util.UUID

interface AssetPmScheduleRepository : JpaRepository<AssetPmSchedule, UUID> {
  fun findByHospitalIdOrderByNextDueOnAsc(hospitalId: UUID): List<AssetPmSchedule>

  fun findByHospitalIdAndNextDueOnLessThanEqualOrderByNextDueOnAsc(
    hospitalId: UUID,
    date: LocalDate,
  ): List<AssetPmSchedule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AssetPmSchedule?

  fun findByHospitalIdAndVendorId(
    hospitalId: UUID,
    vendorId: UUID,
  ): List<AssetPmSchedule>
}

interface AssetDowntimeRepository : JpaRepository<AssetDowntime, UUID> {
  fun findByHospitalIdOrderByStartedAtDesc(hospitalId: UUID): List<AssetDowntime>

  fun findByHospitalIdAndEndedAtIsNullOrderByStartedAtDesc(hospitalId: UUID): List<AssetDowntime>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AssetDowntime?
}

interface VendorSlaRepository : JpaRepository<VendorSla, UUID> {
  fun findByHospitalIdOrderByVendorIdAsc(hospitalId: UUID): List<VendorSla>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): VendorSla?

  fun findByHospitalIdAndVendorId(
    hospitalId: UUID,
    vendorId: UUID,
  ): List<VendorSla>
}

interface SafetyCheckRepository : JpaRepository<SafetyCheck, UUID> {
  fun findByHospitalIdOrderByDueOnAsc(hospitalId: UUID): List<SafetyCheck>

  fun findByHospitalIdAndStatusOrderByDueOnAsc(
    hospitalId: UUID,
    status: String,
  ): List<SafetyCheck>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SafetyCheck?
}
