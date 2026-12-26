package com.squamed.core.paedplus.repository

import com.squamed.core.paedplus.domain.PaedPlusAefiReport
import com.squamed.core.paedplus.domain.PaedPlusGrowthMeasurement
import com.squamed.core.paedplus.domain.PaedPlusImnciCase
import com.squamed.core.paedplus.domain.PaedPlusOrsZincRecord
import com.squamed.core.paedplus.domain.PaedPlusPaediatricDoseOrder
import com.squamed.core.paedplus.domain.PaedPlusPicuAdmission
import com.squamed.core.paedplus.domain.PaedPlusSamMamCase
import com.squamed.core.paedplus.domain.PaedPlusSchoolHealthScreening
import com.squamed.core.paedplus.domain.PaedPlusUipSchedule
import com.squamed.core.paedplus.domain.PaedPlusVitaminADeworming
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface PaedPlusPicuAdmissionRepository : JpaRepository<PaedPlusPicuAdmission, UUID> {
  fun findByHospitalIdOrderByAdmittedAtDesc(hospitalId: UUID): List<PaedPlusPicuAdmission>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PaedPlusPicuAdmission?
}

interface PaedPlusImnciCaseRepository : JpaRepository<PaedPlusImnciCase, UUID> {
  fun findByHospitalIdOrderByAssessedAtDesc(hospitalId: UUID): List<PaedPlusImnciCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PaedPlusImnciCase?
}

interface PaedPlusSamMamCaseRepository : JpaRepository<PaedPlusSamMamCase, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PaedPlusSamMamCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PaedPlusSamMamCase?
}

interface PaedPlusOrsZincRecordRepository : JpaRepository<PaedPlusOrsZincRecord, UUID> {
  fun findByHospitalIdOrderByRecordedAtDesc(hospitalId: UUID): List<PaedPlusOrsZincRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PaedPlusOrsZincRecord?
}

interface PaedPlusVitaminADewormingRepository : JpaRepository<PaedPlusVitaminADeworming, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PaedPlusVitaminADeworming>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PaedPlusVitaminADeworming?
}

interface PaedPlusUipScheduleRepository : JpaRepository<PaedPlusUipSchedule, UUID> {
  fun findByHospitalIdOrderByDueDateAsc(hospitalId: UUID): List<PaedPlusUipSchedule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PaedPlusUipSchedule?
}

interface PaedPlusAefiReportRepository : JpaRepository<PaedPlusAefiReport, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PaedPlusAefiReport>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PaedPlusAefiReport?
}

interface PaedPlusGrowthMeasurementRepository : JpaRepository<PaedPlusGrowthMeasurement, UUID> {
  fun findByHospitalIdOrderByRecordedAtDesc(hospitalId: UUID): List<PaedPlusGrowthMeasurement>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PaedPlusGrowthMeasurement?
}

interface PaedPlusPaediatricDoseOrderRepository : JpaRepository<PaedPlusPaediatricDoseOrder, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<PaedPlusPaediatricDoseOrder>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PaedPlusPaediatricDoseOrder?
}

interface PaedPlusSchoolHealthScreeningRepository : JpaRepository<PaedPlusSchoolHealthScreening, UUID> {
  fun findByHospitalIdOrderByScreenedAtDesc(hospitalId: UUID): List<PaedPlusSchoolHealthScreening>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PaedPlusSchoolHealthScreening?
}
