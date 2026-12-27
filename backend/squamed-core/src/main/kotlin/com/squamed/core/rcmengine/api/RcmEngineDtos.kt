package com.squamed.core.rcmengine.api

import com.squamed.core.rcmengine.domain.RcmEngineClaimScrubRun
import com.squamed.core.rcmengine.domain.RcmEngineDenialPrediction
import com.squamed.core.rcmengine.domain.RcmEnginePayerRule
import com.squamed.core.rcmengine.domain.RcmEnginePayerRuleSet
import com.squamed.core.rcmengine.domain.RcmEngineReconItem
import com.squamed.core.rcmengine.domain.RcmEngineSettlementRecord
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class RcmEnginePayerRuleSetDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val payerCode: String,
  val name: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RcmEnginePayerRuleSet) =
      RcmEnginePayerRuleSetDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        payerCode = entity.payerCode,
        name = entity.name,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RcmEnginePayerRuleSetRequest(
  val payerCode: String? = null,
  val name: String? = null,
  val status: String? = null,
)

data class RcmEnginePayerRuleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val setId: UUID?,
  val ruleCode: String,
  val conditionSummary: String?,
  val action: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RcmEnginePayerRule) =
      RcmEnginePayerRuleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        setId = entity.setId,
        ruleCode = entity.ruleCode,
        conditionSummary = entity.conditionSummary,
        action = entity.action,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RcmEnginePayerRuleRequest(
  val setId: UUID? = null,
  val ruleCode: String? = null,
  val conditionSummary: String? = null,
  val action: String? = null,
  val status: String? = null,
)

data class RcmEngineScrubRunDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val claimRef: String,
  val payerCode: String?,
  val score: BigDecimal?,
  val findingsJson: String?,
  val status: String,
  val ranAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RcmEngineClaimScrubRun) =
      RcmEngineScrubRunDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        claimRef = entity.claimRef,
        payerCode = entity.payerCode,
        score = entity.score,
        findingsJson = entity.findingsJson,
        status = entity.status,
        ranAt = entity.ranAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RcmEngineScrubRunRequest(
  val claimRef: String? = null,
  val payerCode: String? = null,
  val status: String? = null,
)

data class RcmEngineDenialPredictionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val claimRef: String,
  val probability: BigDecimal,
  val riskLevel: String,
  val status: String,
  val predictedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RcmEngineDenialPrediction) =
      RcmEngineDenialPredictionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        claimRef = entity.claimRef,
        probability = entity.probability,
        riskLevel = entity.riskLevel,
        status = entity.status,
        predictedAt = entity.predictedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RcmEngineDenialPredictionRequest(
  val claimRef: String? = null,
  val probability: BigDecimal? = null,
  val riskLevel: String? = null,
  val status: String? = null,
)

data class RcmEngineSettlementDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val claimRef: String,
  val claimedInr: BigDecimal,
  val settledInr: BigDecimal,
  val shortfallInr: BigDecimal,
  val status: String,
  val reconciledAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RcmEngineSettlementRecord) =
      RcmEngineSettlementDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        claimRef = entity.claimRef,
        claimedInr = entity.claimedInr,
        settledInr = entity.settledInr,
        shortfallInr = entity.shortfallInr,
        status = entity.status,
        reconciledAt = entity.reconciledAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RcmEngineSettlementRequest(
  val claimRef: String? = null,
  val claimedInr: BigDecimal? = null,
  val settledInr: BigDecimal? = null,
  val status: String? = null,
)

data class RcmEngineSettlementStatusRequest(
  val status: String? = null,
  val settledInr: BigDecimal? = null,
)

data class RcmEngineReconItemDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val claimRef: String,
  val itemRef: String?,
  val status: String,
  val varianceInr: BigDecimal,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: RcmEngineReconItem) =
      RcmEngineReconItemDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        claimRef = entity.claimRef,
        itemRef = entity.itemRef,
        status = entity.status,
        varianceInr = entity.varianceInr,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class RcmEngineReconItemRequest(
  val claimRef: String? = null,
  val itemRef: String? = null,
  val status: String? = null,
  val varianceInr: BigDecimal? = null,
)

data class RcmEngineReconStatusRequest(
  val status: String? = null,
  val varianceInr: BigDecimal? = null,
)

data class RcmEngineStatusRequest(
  val status: String? = null,
)
