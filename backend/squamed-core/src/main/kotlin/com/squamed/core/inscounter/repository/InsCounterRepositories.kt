package com.squamed.core.inscounter.repository

import com.squamed.core.inscounter.domain.InsCounterChecklistItem
import com.squamed.core.inscounter.domain.InsCounterClaim
import com.squamed.core.inscounter.domain.InsCounterDenial
import com.squamed.core.inscounter.domain.InsCounterPreauth
import com.squamed.core.inscounter.domain.InsCounterSchemeCase
import com.squamed.core.inscounter.domain.InsCounterSettlement
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface InsCounterSchemeCaseRepository : JpaRepository<InsCounterSchemeCase, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<InsCounterSchemeCase>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): InsCounterSchemeCase?
}

interface InsCounterChecklistRepository : JpaRepository<InsCounterChecklistItem, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<InsCounterChecklistItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): InsCounterChecklistItem?
}

interface InsCounterPreauthRepository : JpaRepository<InsCounterPreauth, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<InsCounterPreauth>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): InsCounterPreauth?
}

interface InsCounterClaimRepository : JpaRepository<InsCounterClaim, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<InsCounterClaim>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): InsCounterClaim?
}

interface InsCounterDenialRepository : JpaRepository<InsCounterDenial, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<InsCounterDenial>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): InsCounterDenial?
}

interface InsCounterSettlementRepository : JpaRepository<InsCounterSettlement, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<InsCounterSettlement>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): InsCounterSettlement?
}
