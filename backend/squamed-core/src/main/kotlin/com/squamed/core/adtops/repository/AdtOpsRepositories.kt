package com.squamed.core.adtops.repository

import com.squamed.core.adtops.domain.AdtAdmission
import com.squamed.core.adtops.domain.AdtBedReservation
import com.squamed.core.adtops.domain.AdtBirthDeathRecord
import com.squamed.core.adtops.domain.AdtDischargePlan
import com.squamed.core.adtops.domain.AdtDischargeSummary
import com.squamed.core.adtops.domain.AdtTransferRequest
import com.squamed.core.adtops.domain.AdtTtoItem
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface AdtAdmissionRepository : JpaRepository<AdtAdmission, UUID> {
  fun findByHospitalIdOrderByAdmittedAtDesc(hospitalId: UUID): List<AdtAdmission>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AdtAdmission?
}

interface AdtBedReservationRepository : JpaRepository<AdtBedReservation, UUID> {
  fun findByHospitalIdOrderByStartsAtDesc(hospitalId: UUID): List<AdtBedReservation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AdtBedReservation?
}

interface AdtTransferRequestRepository : JpaRepository<AdtTransferRequest, UUID> {
  fun findByHospitalIdOrderByRequestedAtDesc(hospitalId: UUID): List<AdtTransferRequest>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AdtTransferRequest?
}

interface AdtDischargePlanRepository : JpaRepository<AdtDischargePlan, UUID> {
  fun findByHospitalIdOrderByPlannedDateDesc(hospitalId: UUID): List<AdtDischargePlan>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AdtDischargePlan?
}

interface AdtDischargeSummaryRepository : JpaRepository<AdtDischargeSummary, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AdtDischargeSummary>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AdtDischargeSummary?
}

interface AdtTtoItemRepository : JpaRepository<AdtTtoItem, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AdtTtoItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AdtTtoItem?
}

interface AdtBirthDeathRecordRepository : JpaRepository<AdtBirthDeathRecord, UUID> {
  fun findByHospitalIdOrderByEventAtDesc(hospitalId: UUID): List<AdtBirthDeathRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AdtBirthDeathRecord?
}
