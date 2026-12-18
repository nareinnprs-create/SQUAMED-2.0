package com.squamed.core.dialysis.repository

import com.squamed.core.dialysis.domain.DialysisComplication
import com.squamed.core.dialysis.domain.DialysisConsumable
import com.squamed.core.dialysis.domain.DialysisPatientProfile
import com.squamed.core.dialysis.domain.DialysisPrescription
import com.squamed.core.dialysis.domain.DialysisSession
import com.squamed.core.dialysis.domain.DialysisSessionMedication
import com.squamed.core.dialysis.domain.DialysisSessionVitals
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface DialysisPatientProfileRepository : JpaRepository<DialysisPatientProfile, UUID> {
  fun findByHospitalIdAndPatientId(
    hospitalId: UUID,
    patientId: UUID,
  ): DialysisPatientProfile?

  @Query("select p from DialysisPatientProfile p where (:hid is null or p.hospitalId = :hid) and (:patientId is null or p.patientId = :patientId)")
  fun search(
    @Param("hid") hospitalId: UUID?,
    @Param("patientId") patientId: UUID?,
  ): List<DialysisPatientProfile>
}

interface DialysisSessionRepository : JpaRepository<DialysisSession, UUID> {
  @Query("select s from DialysisSession s where (:hid is null or s.hospitalId = :hid)")
  fun findAllForHospital(
    @Param("hid") hospitalId: UUID?,
  ): List<DialysisSession>
}

interface DialysisSessionVitalsRepository : JpaRepository<DialysisSessionVitals, UUID> {
  fun findBySessionIdOrderByRecordedAtAsc(sessionId: UUID): List<DialysisSessionVitals>

  fun existsBySessionIdAndPhase(
    sessionId: UUID,
    phase: String,
  ): Boolean
}

interface DialysisPrescriptionRepository : JpaRepository<DialysisPrescription, UUID> {
  fun findFirstBySessionIdOrderByCreatedAtDesc(sessionId: UUID): DialysisPrescription?
}

interface DialysisSessionMedicationRepository : JpaRepository<DialysisSessionMedication, UUID> {
  fun findBySessionIdOrderByGivenAtAsc(sessionId: UUID): List<DialysisSessionMedication>
}

interface DialysisComplicationRepository : JpaRepository<DialysisComplication, UUID> {
  fun findBySessionIdOrderByOccurredAtDesc(sessionId: UUID): List<DialysisComplication>
}

interface DialysisConsumableRepository : JpaRepository<DialysisConsumable, UUID> {
  fun findBySessionIdOrderByRecordedAtDesc(sessionId: UUID): List<DialysisConsumable>
}
