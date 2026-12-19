package com.squamed.core.ai.repository

import com.squamed.core.ai.domain.AiCostBudget
import com.squamed.core.ai.domain.AiKillSwitch
import com.squamed.core.ai.domain.BedOccupancyForecast
import com.squamed.core.ai.domain.ClinicalValidation
import com.squamed.core.ai.domain.CodingSuggestion
import com.squamed.core.ai.domain.DenialPrediction
import com.squamed.core.ai.domain.HitlApproval
import com.squamed.core.ai.domain.InventoryForecast
import com.squamed.core.ai.domain.ModelCard
import com.squamed.core.ai.domain.NoShowPrediction
import com.squamed.core.ai.domain.RevenueLeakageFinding
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ModelCardRepository : JpaRepository<ModelCard, UUID> {
  fun findByHospitalIdOrderByModelKeyAscModelVersionDesc(hospitalId: UUID): List<ModelCard>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ModelCard?

  fun findByHospitalIdAndModelKeyAndModelVersion(
    hospitalId: UUID,
    modelKey: String,
    modelVersion: String,
  ): ModelCard?
}

interface HitlApprovalRepository : JpaRepository<HitlApproval, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<HitlApproval>

  fun findByHospitalIdAndStatusOrderByCreatedAtDesc(
    hospitalId: UUID,
    status: String,
  ): List<HitlApproval>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): HitlApproval?

  fun findFirstByHospitalIdAndSubjectTypeAndSubjectRefOrderByCreatedAtDesc(
    hospitalId: UUID,
    subjectType: String,
    subjectRef: String,
  ): HitlApproval?
}

interface ClinicalValidationRepository : JpaRepository<ClinicalValidation, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<ClinicalValidation>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): ClinicalValidation?
}

interface AiKillSwitchRepository : JpaRepository<AiKillSwitch, UUID> {
  fun findByHospitalId(hospitalId: UUID): AiKillSwitch?
}

interface AiCostBudgetRepository : JpaRepository<AiCostBudget, UUID> {
  fun findByHospitalIdOrderByCapabilityAsc(hospitalId: UUID): List<AiCostBudget>

  fun findByHospitalIdAndCapability(
    hospitalId: UUID,
    capability: String,
  ): AiCostBudget?
}

interface CodingSuggestionRepository : JpaRepository<CodingSuggestion, UUID> {
  fun findByHospitalIdOrderByCreatedAtDesc(hospitalId: UUID): List<CodingSuggestion>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): CodingSuggestion?
}

interface DenialPredictionRepository : JpaRepository<DenialPrediction, UUID> {
  fun findByHospitalIdOrderByRiskScoreDescPredictedAtDesc(hospitalId: UUID): List<DenialPrediction>
}

interface NoShowPredictionRepository : JpaRepository<NoShowPrediction, UUID> {
  fun findByHospitalIdOrderByRiskScoreDescPredictedAtDesc(hospitalId: UUID): List<NoShowPrediction>
}

interface BedOccupancyForecastRepository : JpaRepository<BedOccupancyForecast, UUID> {
  fun findTopByHospitalIdOrderByGeneratedAtDesc(hospitalId: UUID): BedOccupancyForecast?

  fun findByHospitalIdOrderByGeneratedAtDesc(hospitalId: UUID): List<BedOccupancyForecast>
}

interface InventoryForecastRepository : JpaRepository<InventoryForecast, UUID> {
  fun findByHospitalIdOrderByGeneratedAtDesc(hospitalId: UUID): List<InventoryForecast>
}

interface RevenueLeakageFindingRepository : JpaRepository<RevenueLeakageFinding, UUID> {
  fun findByHospitalIdOrderByDetectedAtDesc(hospitalId: UUID): List<RevenueLeakageFinding>

  fun findByHospitalIdAndStatusOrderByDetectedAtDesc(
    hospitalId: UUID,
    status: String,
  ): List<RevenueLeakageFinding>

  fun findByIdAndHospitalId(
    id: UUID,
    hospitalId: UUID,
  ): RevenueLeakageFinding?

  fun deleteByHospitalIdAndStatus(
    hospitalId: UUID,
    status: String,
  )
}
