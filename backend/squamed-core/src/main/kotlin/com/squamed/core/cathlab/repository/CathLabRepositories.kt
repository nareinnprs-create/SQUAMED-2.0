package com.squamed.core.cathlab.repository

import com.squamed.core.cathlab.domain.CathCase
import com.squamed.core.cathlab.domain.CathConsumableUse
import com.squamed.core.cathlab.domain.CathProtocol
import com.squamed.core.cathlab.domain.ContrastConsent
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface CathProtocolRepository : JpaRepository<CathProtocol, String> {
  @Query("select p from CathProtocol p where p.isActive = true order by p.sortOrder asc, p.name asc")
  fun findActive(): List<CathProtocol>
}

interface CathCaseRepository : JpaRepository<CathCase, UUID> {
  @Query(
    "select c from CathCase c where (:hid is null or c.hospitalId = :hid) and (:status is null or c.status = :status) and (:patientId is null or c.patientId = :patientId) order by c.createdAt desc",
  )
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("status") status: String?,
    @Param("patientId") patientId: UUID?,
  ): List<CathCase>

  fun findTopByHospitalIdAndCaseNumberStartingWithOrderByCaseNumberDesc(
    hospitalId: UUID,
    prefix: String,
  ): CathCase?
}

interface CathLabContrastConsentRepository : JpaRepository<ContrastConsent, UUID> {
  @Query(
    "select c from CathLabContrastConsent c where (:hid is null or c.hospitalId = :hid) and (:patientId is null or c.patientId = :patientId) and (:caseId is null or c.cathCaseId = :caseId) order by c.createdAt desc",
  )
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("patientId") patientId: UUID?,
    @Param("caseId") caseId: UUID?,
  ): List<ContrastConsent>
}

interface CathConsumableUseRepository : JpaRepository<CathConsumableUse, UUID> {
  @Query(
    "select u from CathConsumableUse u where (:hid is null or u.hospitalId = :hid) and (:caseId is null or u.cathCaseId = :caseId) order by u.usedAt desc, u.createdAt desc",
  )
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("caseId") caseId: UUID?,
  ): List<CathConsumableUse>
}
