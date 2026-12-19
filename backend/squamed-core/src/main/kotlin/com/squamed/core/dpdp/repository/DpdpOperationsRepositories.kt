package com.squamed.core.dpdp.repository

import com.squamed.core.dpdp.service.DpdpBreachEvent
import com.squamed.core.dpdp.service.DpdpConsentManagerSync
import com.squamed.core.dpdp.service.DpdpRetentionRun
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface DpdpBreachEventRepository : JpaRepository<DpdpBreachEvent, UUID> {
  fun findByHospitalIdAndBreachIdOrderByOccurredAtAsc(
    hospitalId: UUID,
    breachId: UUID,
  ): List<DpdpBreachEvent>

  fun findByHospitalIdOrderByOccurredAtDesc(hospitalId: UUID): List<DpdpBreachEvent>
}

interface DpdpRetentionRunRepository : JpaRepository<DpdpRetentionRun, UUID> {
  fun findByHospitalIdOrderByRunAtDesc(hospitalId: UUID): List<DpdpRetentionRun>
}

interface DpdpConsentManagerSyncRepository : JpaRepository<DpdpConsentManagerSync, UUID> {
  fun findByHospitalIdOrderBySyncedAtDesc(hospitalId: UUID): List<DpdpConsentManagerSync>

  fun findByHospitalIdAndConsentIdOrderBySyncedAtDesc(
    hospitalId: UUID,
    consentId: UUID,
  ): List<DpdpConsentManagerSync>
}
