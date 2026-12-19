package com.squamed.core.abdm.repository

import com.squamed.core.abdm.domain.AbdmCareContextLink
import com.squamed.core.abdm.domain.AbdmConsentExchange
import com.squamed.core.abdm.domain.AbdmFacilityOnboarding
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface AbdmFacilityOnboardingRepository : JpaRepository<AbdmFacilityOnboarding, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AbdmFacilityOnboarding>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AbdmFacilityOnboarding?
}

interface AbdmCareContextLinkRepository : JpaRepository<AbdmCareContextLink, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<AbdmCareContextLink>

  fun findByHospitalIdAndPatientIdOrderByCreatedAtDesc(
    hospitalId: UUID,
    patientId: UUID,
  ): List<AbdmCareContextLink>

  fun findByHospitalIdAndCareContextId(
    hospitalId: UUID,
    careContextId: String,
  ): AbdmCareContextLink?

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AbdmCareContextLink?
}

interface AbdmConsentExchangeRepository : JpaRepository<AbdmConsentExchange, UUID> {
  fun findByHospitalIdOrderByOccurredAtDesc(hospitalId: UUID): List<AbdmConsentExchange>

  fun findByHospitalIdAndArtefactIdOrderByOccurredAtDesc(
    hospitalId: UUID,
    artefactId: UUID,
  ): List<AbdmConsentExchange>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): AbdmConsentExchange?
}
