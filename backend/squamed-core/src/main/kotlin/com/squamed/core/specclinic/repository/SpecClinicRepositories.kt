package com.squamed.core.specclinic.repository

import com.squamed.core.specclinic.domain.SpecClinicFollowup
import com.squamed.core.specclinic.domain.SpecClinicPage
import com.squamed.core.specclinic.domain.SpecClinicProcedure
import com.squamed.core.specclinic.domain.SpecClinicRegistry
import com.squamed.core.specclinic.domain.SpecClinicScore
import com.squamed.core.specclinic.domain.SpecClinicScreening
import com.squamed.core.specclinic.domain.SpecClinicVisit
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface SpecClinicVisitRepository : JpaRepository<SpecClinicVisit, UUID> {
  fun findByHospitalIdOrderByVisitDateDesc(hospitalId: UUID): List<SpecClinicVisit>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SpecClinicVisit?
}

interface SpecClinicScoreRepository : JpaRepository<SpecClinicScore, UUID> {
  fun findByHospitalIdOrderByRecordedAtDesc(hospitalId: UUID): List<SpecClinicScore>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SpecClinicScore?
}

interface SpecClinicScreeningRepository : JpaRepository<SpecClinicScreening, UUID> {
  fun findByHospitalIdOrderByScreenedAtDesc(hospitalId: UUID): List<SpecClinicScreening>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SpecClinicScreening?
}

interface SpecClinicProcedureRepository : JpaRepository<SpecClinicProcedure, UUID> {
  fun findByHospitalIdOrderByProcedureDateDesc(hospitalId: UUID): List<SpecClinicProcedure>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SpecClinicProcedure?
}

interface SpecClinicFollowupRepository : JpaRepository<SpecClinicFollowup, UUID> {
  fun findByHospitalIdOrderByDueDateAsc(hospitalId: UUID): List<SpecClinicFollowup>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SpecClinicFollowup?
}

interface SpecClinicRegistryRepository : JpaRepository<SpecClinicRegistry, UUID> {
  fun findByHospitalIdOrderByEnrolledOnDesc(hospitalId: UUID): List<SpecClinicRegistry>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SpecClinicRegistry?
}

interface SpecClinicPageRepository : JpaRepository<SpecClinicPage, UUID> {
  fun findByHospitalIdOrderBySpecialtyCodeAsc(hospitalId: UUID): List<SpecClinicPage>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SpecClinicPage?

  fun findByHospitalIdAndSpecialtyCode(
    hospitalId: UUID,
    specialtyCode: String,
  ): SpecClinicPage?
}
