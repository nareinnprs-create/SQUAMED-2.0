package com.squamed.core.rcmengine.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "payer_rule_set", schema = "rcmengine")
class RcmEnginePayerRuleSet(
  hospitalId: UUID,
  @Column(name = "payer_code", nullable = false, length = 40)
  var payerCode: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "DRAFT",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "payer_rule", schema = "rcmengine")
class RcmEnginePayerRule(
  hospitalId: UUID,
  @Column(name = "set_id")
  var setId: UUID? = null,
  @Column(name = "rule_code", nullable = false, length = 60)
  var ruleCode: String,
  @Column(name = "condition_summary", columnDefinition = "text")
  var conditionSummary: String? = null,
  @Column(name = "action", nullable = false, length = 20)
  var action: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "claim_scrub_run", schema = "rcmengine")
class RcmEngineClaimScrubRun(
  hospitalId: UUID,
  @Column(name = "claim_ref", nullable = false, length = 80)
  var claimRef: String,
  @Column(name = "payer_code", length = 40)
  var payerCode: String? = null,
  @Column(name = "score", precision = 5, scale = 2)
  var score: BigDecimal? = null,
  @Column(name = "findings_json", columnDefinition = "text")
  var findingsJson: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "COMPLETED",
  @Column(name = "ran_at", nullable = false)
  var ranAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "denial_prediction", schema = "rcmengine")
class RcmEngineDenialPrediction(
  hospitalId: UUID,
  @Column(name = "claim_ref", nullable = false, length = 80)
  var claimRef: String,
  @Column(name = "probability", nullable = false, precision = 5, scale = 2)
  var probability: BigDecimal,
  @Column(name = "risk_level", nullable = false, length = 20)
  var riskLevel: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PREDICTED",
  @Column(name = "predicted_at", nullable = false)
  var predictedAt: Instant = Instant.now(),
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "settlement_engine_record", schema = "rcmengine")
class RcmEngineSettlementRecord(
  hospitalId: UUID,
  @Column(name = "claim_ref", nullable = false, length = 80)
  var claimRef: String,
  @Column(name = "claimed_inr", nullable = false, precision = 14, scale = 2)
  var claimedInr: BigDecimal,
  @Column(name = "settled_inr", nullable = false, precision = 14, scale = 2)
  var settledInr: BigDecimal,
  @Column(name = "shortfall_inr", nullable = false, precision = 14, scale = 2)
  var shortfallInr: BigDecimal,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "reconciled_at")
  var reconciledAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "claim_recon_item", schema = "rcmengine")
class RcmEngineReconItem(
  hospitalId: UUID,
  @Column(name = "claim_ref", nullable = false, length = 80)
  var claimRef: String,
  @Column(name = "item_ref", length = 80)
  var itemRef: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "MATCHED",
  @Column(name = "variance_inr", nullable = false, precision = 14, scale = 2)
  var varianceInr: BigDecimal = BigDecimal.ZERO,
) : HospitalScopedEntity(hospitalId)
