package com.squamed.core.rcmengine.repository

import com.squamed.core.rcmengine.domain.RcmEngineClaimScrubRun
import com.squamed.core.rcmengine.domain.RcmEngineDenialPrediction
import com.squamed.core.rcmengine.domain.RcmEnginePayerRule
import com.squamed.core.rcmengine.domain.RcmEnginePayerRuleSet
import com.squamed.core.rcmengine.domain.RcmEngineReconItem
import com.squamed.core.rcmengine.domain.RcmEngineSettlementRecord
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface RcmEnginePayerRuleSetRepository : JpaRepository<RcmEnginePayerRuleSet, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RcmEnginePayerRuleSet>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RcmEnginePayerRuleSet?
}

interface RcmEnginePayerRuleRepository : JpaRepository<RcmEnginePayerRule, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RcmEnginePayerRule>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RcmEnginePayerRule?
}

interface RcmEngineClaimScrubRunRepository : JpaRepository<RcmEngineClaimScrubRun, UUID> {
  fun findByHospitalIdOrderByRanAtDesc(hospitalId: UUID): List<RcmEngineClaimScrubRun>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RcmEngineClaimScrubRun?
}

interface RcmEngineDenialPredictionRepository : JpaRepository<RcmEngineDenialPrediction, UUID> {
  fun findByHospitalIdOrderByPredictedAtDesc(hospitalId: UUID): List<RcmEngineDenialPrediction>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RcmEngineDenialPrediction?
}

interface RcmEngineSettlementRecordRepository : JpaRepository<RcmEngineSettlementRecord, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RcmEngineSettlementRecord>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RcmEngineSettlementRecord?
}

interface RcmEngineReconItemRepository : JpaRepository<RcmEngineReconItem, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<RcmEngineReconItem>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RcmEngineReconItem?
}
