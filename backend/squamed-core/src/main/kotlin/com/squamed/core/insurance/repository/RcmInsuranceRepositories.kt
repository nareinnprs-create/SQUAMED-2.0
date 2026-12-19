package com.squamed.core.insurance.repository

import com.squamed.core.insurance.domain.ArFollowUp
import com.squamed.core.insurance.domain.ClaimScrubRun
import com.squamed.core.insurance.domain.RemittanceBatch
import com.squamed.core.insurance.domain.RemittanceLine
import com.squamed.core.insurance.domain.SettlementRecon
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ClaimScrubRunRepository : JpaRepository<ClaimScrubRun, UUID> {
  fun findFirstByClaimIdOrderByScrubbedAtDesc(claimId: UUID): ClaimScrubRun?

  fun findByClaimIdOrderByScrubbedAtDesc(claimId: UUID): List<ClaimScrubRun>

  fun findByHospitalIdOrderByScrubbedAtDesc(hospitalId: UUID): List<ClaimScrubRun>
}

interface ArFollowUpRepository : JpaRepository<ArFollowUp, UUID> {
  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ArFollowUp?

  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ArFollowUp>

  fun findByHospitalIdAndStatusOrderByNextFollowUpDateAsc(
    hospitalId: UUID,
    status: String,
  ): List<ArFollowUp>
}

interface RemittanceBatchRepository : JpaRepository<RemittanceBatch, UUID> {
  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RemittanceBatch?

  fun findByHospitalIdOrderByRemittanceDateDesc(hospitalId: UUID): List<RemittanceBatch>

  fun findByHospitalIdAndBatchNumber(
    hospitalId: UUID,
    batchNumber: String,
  ): RemittanceBatch?
}

interface RemittanceLineRepository : JpaRepository<RemittanceLine, UUID> {
  fun findByBatchIdOrderByCreatedAtAsc(batchId: UUID): List<RemittanceLine>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RemittanceLine?
}

interface SettlementReconRepository : JpaRepository<SettlementRecon, UUID> {
  fun findByHospitalIdOrderByPeriodEndDesc(hospitalId: UUID): List<SettlementRecon>
}
