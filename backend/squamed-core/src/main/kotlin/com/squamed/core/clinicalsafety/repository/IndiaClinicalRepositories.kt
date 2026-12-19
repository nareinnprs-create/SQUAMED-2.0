package com.squamed.core.clinicalsafety.repository

import com.squamed.core.clinicalsafety.domain.AgeEstimation
import com.squamed.core.clinicalsafety.domain.ClinicalOutcomeIndicator
import com.squamed.core.clinicalsafety.domain.DamaConsent
import com.squamed.core.clinicalsafety.domain.DeathSummary
import com.squamed.core.clinicalsafety.domain.OutcomeRegistryEvent
import com.squamed.core.clinicalsafety.domain.ReferralPacket
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.LocalDate
import java.util.UUID

interface AgeEstimationRepository : JpaRepository<AgeEstimation, UUID> {
  @Query(
    "select a from AgeEstimation a where a.patientId = :patientId and (:hid is null or a.hospitalId = :hid) order by a.recordedAt desc",
  )
  fun listForPatient(
    @Param("patientId") patientId: UUID,
    @Param("hid") hid: UUID?,
  ): List<AgeEstimation>
}

interface DeathSummaryRepository : JpaRepository<DeathSummary, UUID> {
  @Query(
    "select d from DeathSummary d where d.patientId = :patientId and (:hid is null or d.hospitalId = :hid) order by d.recordedAt desc",
  )
  fun listForPatient(
    @Param("patientId") patientId: UUID,
    @Param("hid") hid: UUID?,
  ): List<DeathSummary>

  @Query(
    "select d from DeathSummary d where (:hid is null or d.hospitalId = :hid) order by d.recordedAt desc",
  )
  fun listForHospital(
    @Param("hid") hid: UUID?,
  ): List<DeathSummary>
}

interface DamaConsentRepository : JpaRepository<DamaConsent, UUID> {
  @Query(
    "select d from DamaConsent d where d.patientId = :patientId and (:hid is null or d.hospitalId = :hid) order by d.recordedAt desc",
  )
  fun listForPatient(
    @Param("patientId") patientId: UUID,
    @Param("hid") hid: UUID?,
  ): List<DamaConsent>
}

interface ReferralPacketRepository : JpaRepository<ReferralPacket, UUID> {
  @Query(
    "select p from ReferralPacket p where p.encounterId = :encounterId and (:hid is null or p.hospitalId = :hid) order by p.createdAt desc",
  )
  fun listForEncounter(
    @Param("encounterId") encounterId: UUID,
    @Param("hid") hid: UUID?,
  ): List<ReferralPacket>
}

interface OutcomeRegistryEventRepository : JpaRepository<OutcomeRegistryEvent, UUID> {
  fun findByHospitalIdOrderByEventDateDescReportedAtDesc(hospitalId: UUID): List<OutcomeRegistryEvent>

  fun findAllByOrderByEventDateDescReportedAtDesc(): List<OutcomeRegistryEvent>
}

interface ClinicalOutcomeIndicatorRepository : JpaRepository<ClinicalOutcomeIndicator, UUID> {
  fun findByIsActiveTrueOrderBySortOrderAscCodeAsc(): List<ClinicalOutcomeIndicator>
}
