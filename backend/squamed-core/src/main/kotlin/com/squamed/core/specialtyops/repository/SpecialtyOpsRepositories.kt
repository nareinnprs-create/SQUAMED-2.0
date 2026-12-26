package com.squamed.core.specialtyops.repository

import com.squamed.core.specialtyops.domain.SpecialtyChronicCarePlan
import com.squamed.core.specialtyops.domain.SpecialtyClinic
import com.squamed.core.specialtyops.domain.SpecialtyProtocol
import com.squamed.core.specialtyops.domain.SpecialtyReferral
import com.squamed.core.specialtyops.domain.SpecialtyRegistryEntry
import com.squamed.core.specialtyops.domain.SpecialtyVisit
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface SpecialtyClinicRepository : JpaRepository<SpecialtyClinic, UUID> {
  fun findByHospitalIdOrderByCodeAsc(hospitalId: UUID): List<SpecialtyClinic>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SpecialtyClinic?

  fun findByHospitalIdAndCode(
    hospitalId: UUID,
    code: String,
  ): SpecialtyClinic?
}

interface SpecialtyReferralRepository : JpaRepository<SpecialtyReferral, UUID> {
  fun findByHospitalIdOrderByReferredAtDesc(hospitalId: UUID): List<SpecialtyReferral>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SpecialtyReferral?
}

interface SpecialtyProtocolRepository : JpaRepository<SpecialtyProtocol, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SpecialtyProtocol>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SpecialtyProtocol?
}

interface SpecialtyVisitRepository : JpaRepository<SpecialtyVisit, UUID> {
  fun findByHospitalIdOrderByVisitDateDesc(hospitalId: UUID): List<SpecialtyVisit>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SpecialtyVisit?
}

interface SpecialtyChronicCarePlanRepository : JpaRepository<SpecialtyChronicCarePlan, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<SpecialtyChronicCarePlan>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SpecialtyChronicCarePlan?
}

interface SpecialtyRegistryEntryRepository : JpaRepository<SpecialtyRegistryEntry, UUID> {
  fun findByHospitalIdOrderByEnrollmentDateDesc(hospitalId: UUID): List<SpecialtyRegistryEntry>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SpecialtyRegistryEntry?
}
