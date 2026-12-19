package com.squamed.core.insurance.repository

import com.squamed.core.insurance.domain.ArFollowUp
import com.squamed.core.insurance.domain.ClaimScrubRun
import com.squamed.core.insurance.domain.PortalSubmission
import com.squamed.core.insurance.domain.RemittanceBatch
import com.squamed.core.insurance.domain.RemittanceLine
import com.squamed.core.insurance.domain.SchemeRule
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

interface SchemeRuleRepository : JpaRepository<SchemeRule, UUID> {
  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): SchemeRule?

  fun findByHospitalIdOrderBySchemeCodeAscStateCodeAscPackageCodeAsc(hospitalId: UUID): List<SchemeRule>

  fun findByHospitalIdAndSchemeCodeOrderByStateCodeAscPackageCodeAsc(
    hospitalId: UUID,
    schemeCode: String,
  ): List<SchemeRule>
}

interface PortalSubmissionRepository : JpaRepository<PortalSubmission, UUID> {
  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): PortalSubmission?

  fun findByHospitalIdOrderBySubmittedAtDesc(hospitalId: UUID): List<PortalSubmission>

  fun findByHospitalIdAndClaimIdOrderBySubmittedAtDesc(
    hospitalId: UUID,
    claimId: UUID,
  ): List<PortalSubmission>

  fun findByHospitalIdAndPreauthIdOrderBySubmittedAtDesc(
    hospitalId: UUID,
    preauthId: UUID,
  ): List<PortalSubmission>
}
