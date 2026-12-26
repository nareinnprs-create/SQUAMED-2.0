package com.squamed.core.enterpriseplus.repository

import com.squamed.core.enterpriseplus.domain.EntPlusBenchmarkMetric
import com.squamed.core.enterpriseplus.domain.EntPlusConfigDrift
import com.squamed.core.enterpriseplus.domain.EntPlusFranchiseBilling
import com.squamed.core.enterpriseplus.domain.EntPlusInterBranchTransfer
import com.squamed.core.enterpriseplus.domain.EntPlusMfaPolicy
import com.squamed.core.enterpriseplus.domain.EntPlusPamSession
import com.squamed.core.enterpriseplus.domain.EntPlusReleaseRing
import com.squamed.core.enterpriseplus.domain.EntPlusScimSync
import com.squamed.core.enterpriseplus.domain.EntPlusSharedService
import com.squamed.core.enterpriseplus.domain.EntPlusSsoConfig
import com.squamed.core.enterpriseplus.domain.EntPlusTransferPricingRule
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface EntPlusSharedServiceRepository : JpaRepository<EntPlusSharedService, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<EntPlusSharedService>

  fun findByGroupIdOrderByCreatedAtDesc(groupId: UUID): List<EntPlusSharedService>
}

interface EntPlusInterBranchTransferRepository : JpaRepository<EntPlusInterBranchTransfer, UUID> {
  fun findAllByOrderByRequestedAtDesc(): List<EntPlusInterBranchTransfer>

  fun findByGroupIdOrderByRequestedAtDesc(groupId: UUID): List<EntPlusInterBranchTransfer>
}

interface EntPlusTransferPricingRuleRepository : JpaRepository<EntPlusTransferPricingRule, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<EntPlusTransferPricingRule>

  fun findByGroupIdOrderByCreatedAtDesc(groupId: UUID): List<EntPlusTransferPricingRule>
}

interface EntPlusSsoConfigRepository : JpaRepository<EntPlusSsoConfig, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<EntPlusSsoConfig>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EntPlusSsoConfig?
}

interface EntPlusScimSyncRepository : JpaRepository<EntPlusScimSync, UUID> {
  fun findByHospitalIdOrderBySyncedAtDesc(hospitalId: UUID): List<EntPlusScimSync>
}

interface EntPlusMfaPolicyRepository : JpaRepository<EntPlusMfaPolicy, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<EntPlusMfaPolicy>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EntPlusMfaPolicy?
}

interface EntPlusPamSessionRepository : JpaRepository<EntPlusPamSession, UUID> {
  fun findByHospitalIdOrderByStartedAtDesc(hospitalId: UUID): List<EntPlusPamSession>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EntPlusPamSession?
}

interface EntPlusReleaseRingRepository : JpaRepository<EntPlusReleaseRing, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<EntPlusReleaseRing>

  fun findByGroupIdOrderByCreatedAtDesc(groupId: UUID): List<EntPlusReleaseRing>
}

interface EntPlusConfigDriftRepository : JpaRepository<EntPlusConfigDrift, UUID> {
  fun findByHospitalIdOrderByDetectedAtDesc(hospitalId: UUID): List<EntPlusConfigDrift>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): EntPlusConfigDrift?
}

interface EntPlusBenchmarkMetricRepository : JpaRepository<EntPlusBenchmarkMetric, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<EntPlusBenchmarkMetric>

  fun findByGroupIdOrderByCreatedAtDesc(groupId: UUID): List<EntPlusBenchmarkMetric>
}

interface EntPlusFranchiseBillingRepository : JpaRepository<EntPlusFranchiseBilling, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<EntPlusFranchiseBilling>

  fun findByGroupIdOrderByCreatedAtDesc(groupId: UUID): List<EntPlusFranchiseBilling>
}
