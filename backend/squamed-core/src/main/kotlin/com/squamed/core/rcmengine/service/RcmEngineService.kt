package com.squamed.core.rcmengine.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.rcmengine.api.RcmEngineDenialPredictionDto
import com.squamed.core.rcmengine.api.RcmEngineDenialPredictionRequest
import com.squamed.core.rcmengine.api.RcmEnginePayerRuleDto
import com.squamed.core.rcmengine.api.RcmEnginePayerRuleRequest
import com.squamed.core.rcmengine.api.RcmEnginePayerRuleSetDto
import com.squamed.core.rcmengine.api.RcmEnginePayerRuleSetRequest
import com.squamed.core.rcmengine.api.RcmEngineReconItemDto
import com.squamed.core.rcmengine.api.RcmEngineReconItemRequest
import com.squamed.core.rcmengine.api.RcmEngineReconStatusRequest
import com.squamed.core.rcmengine.api.RcmEngineScrubRunDto
import com.squamed.core.rcmengine.api.RcmEngineScrubRunRequest
import com.squamed.core.rcmengine.api.RcmEngineSettlementDto
import com.squamed.core.rcmengine.api.RcmEngineSettlementRequest
import com.squamed.core.rcmengine.api.RcmEngineSettlementStatusRequest
import com.squamed.core.rcmengine.api.RcmEngineStatusRequest
import com.squamed.core.rcmengine.domain.RcmEngineClaimScrubRun
import com.squamed.core.rcmengine.domain.RcmEngineDenialPrediction
import com.squamed.core.rcmengine.domain.RcmEnginePayerRule
import com.squamed.core.rcmengine.domain.RcmEnginePayerRuleSet
import com.squamed.core.rcmengine.domain.RcmEngineReconItem
import com.squamed.core.rcmengine.domain.RcmEngineSettlementRecord
import com.squamed.core.rcmengine.repository.RcmEngineClaimScrubRunRepository
import com.squamed.core.rcmengine.repository.RcmEngineDenialPredictionRepository
import com.squamed.core.rcmengine.repository.RcmEnginePayerRuleRepository
import com.squamed.core.rcmengine.repository.RcmEnginePayerRuleSetRepository
import com.squamed.core.rcmengine.repository.RcmEngineReconItemRepository
import com.squamed.core.rcmengine.repository.RcmEngineSettlementRecordRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.util.UUID

@Service
class RcmEngineService(
  private val ruleSetRepository: RcmEnginePayerRuleSetRepository,
  private val payerRuleRepository: RcmEnginePayerRuleRepository,
  private val scrubRunRepository: RcmEngineClaimScrubRunRepository,
  private val denialPredictionRepository: RcmEngineDenialPredictionRepository,
  private val settlementRepository: RcmEngineSettlementRecordRepository,
  private val reconItemRepository: RcmEngineReconItemRepository,
  private val domainEventPublisher: DomainEventPublisher,
  private val objectMapper: ObjectMapper,
) {
  companion object {
    val RULE_SET_STATUSES = setOf("DRAFT", "ACTIVE", "RETIRED")
    val PAYER_RULE_ACTIONS = setOf("WARN", "REJECT", "ADJUST")
    val PAYER_RULE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val SCRUB_STATUSES = setOf("COMPLETED", "FAILED")
    val DENIAL_RISK_LEVELS = setOf("LOW", "MEDIUM", "HIGH")
    val DENIAL_STATUSES = setOf("PREDICTED", "REVIEWED")
    val SETTLEMENT_STATUSES = setOf("PENDING", "PARTIAL", "SETTLED")
    val RECON_STATUSES = setOf("MATCHED", "MISMATCH")
    private val ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
  }

  // --- Payer rule sets -----------------------------------------------------
  @Transactional(readOnly = true)
  fun payerRuleSets(
    hospitalId: UUID,
    status: String?,
    payerCode: String?,
  ): List<RcmEnginePayerRuleSetDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RULE_SET_STATUSES) { "RCMENGINE_RULE_SET_STATUS_INVALID" }
    val payer = payerCode?.trim()?.uppercase()?.ifEmpty { null }
    return ruleSetRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { payer == null || it.payerCode.equals(payer, ignoreCase = true) }
      .map { RcmEnginePayerRuleSetDto.from(it) }
  }

  @Transactional
  fun createPayerRuleSet(
    hospitalId: UUID,
    req: RcmEnginePayerRuleSetRequest,
  ): RcmEnginePayerRuleSetDto {
    val payerCode =
      req.payerCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(payerCode.isNotEmpty() && payerCode.length <= 40) { "RCMENGINE_RULE_SET_PAYER_INVALID" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 200) { "RCMENGINE_RULE_SET_NAME_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "DRAFT"
    require(status in RULE_SET_STATUSES) { "RCMENGINE_RULE_SET_STATUS_INVALID" }
    val saved =
      ruleSetRepository.save(
        RcmEnginePayerRuleSet(
          hospitalId = hospitalId,
          payerCode = payerCode,
          name = name,
          status = status,
        ),
      )
    return RcmEnginePayerRuleSetDto.from(saved)
  }

  @Transactional
  fun updatePayerRuleSetStatus(
    id: UUID,
    hospitalId: UUID,
    req: RcmEngineStatusRequest,
  ): RcmEnginePayerRuleSetDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RULE_SET_STATUSES) { "RCMENGINE_RULE_SET_STATUS_INVALID" }
    val ruleSet =
      ruleSetRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RCMENGINE_RULE_SET_NOT_FOUND")
    ruleSet.status = status
    return RcmEnginePayerRuleSetDto.from(ruleSetRepository.save(ruleSet))
  }

  // --- Payer rules ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun payerRules(
    hospitalId: UUID,
    status: String?,
    setId: UUID?,
    action: String?,
  ): List<RcmEnginePayerRuleDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in PAYER_RULE_STATUSES) { "RCMENGINE_PAYER_RULE_STATUS_INVALID" }
    val act = action?.trim()?.uppercase()?.ifEmpty { null }
    if (act != null) require(act in PAYER_RULE_ACTIONS) { "RCMENGINE_PAYER_RULE_ACTION_INVALID" }
    return payerRuleRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { setId == null || it.setId == setId }
      .filter { act == null || it.action == act }
      .map { RcmEnginePayerRuleDto.from(it) }
  }

  @Transactional
  fun createPayerRule(
    hospitalId: UUID,
    req: RcmEnginePayerRuleRequest,
  ): RcmEnginePayerRuleDto {
    val ruleCode =
      req.ruleCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(ruleCode.isNotEmpty() && ruleCode.length <= 60) { "RCMENGINE_PAYER_RULE_CODE_INVALID" }
    val action =
      req.action
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(action in PAYER_RULE_ACTIONS) { "RCMENGINE_PAYER_RULE_ACTION_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in PAYER_RULE_STATUSES) { "RCMENGINE_PAYER_RULE_STATUS_INVALID" }
    req.setId?.let { setId ->
      ruleSetRepository.findByIdAndHospitalId(setId, hospitalId)
        ?: throw IllegalArgumentException("RCMENGINE_RULE_SET_NOT_FOUND")
    }
    val saved =
      payerRuleRepository.save(
        RcmEnginePayerRule(
          hospitalId = hospitalId,
          setId = req.setId,
          ruleCode = ruleCode,
          conditionSummary = req.conditionSummary?.trim()?.ifEmpty { null },
          action = action,
          status = status,
        ),
      )
    return RcmEnginePayerRuleDto.from(saved)
  }

  @Transactional
  fun updatePayerRuleStatus(
    id: UUID,
    hospitalId: UUID,
    req: RcmEngineStatusRequest,
  ): RcmEnginePayerRuleDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in PAYER_RULE_STATUSES) { "RCMENGINE_PAYER_RULE_STATUS_INVALID" }
    val rule =
      payerRuleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RCMENGINE_PAYER_RULE_NOT_FOUND")
    rule.status = status
    return RcmEnginePayerRuleDto.from(payerRuleRepository.save(rule))
  }

  // --- Scrub runs ----------------------------------------------------------
  @Transactional(readOnly = true)
  fun scrubRuns(
    hospitalId: UUID,
    status: String?,
    claimRef: String?,
  ): List<RcmEngineScrubRunDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in SCRUB_STATUSES) { "RCMENGINE_SCRUB_STATUS_INVALID" }
    val ref = claimRef?.trim()?.ifEmpty { null }
    return scrubRunRepository
      .findByHospitalIdOrderByRanAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { ref == null || it.claimRef.equals(ref, ignoreCase = true) }
      .map { RcmEngineScrubRunDto.from(it) }
  }

  @Transactional
  fun createScrubRun(
    hospitalId: UUID,
    req: RcmEngineScrubRunRequest,
  ): RcmEngineScrubRunDto {
    val claimRef = req.claimRef?.trim().orEmpty()
    require(claimRef.isNotEmpty() && claimRef.length <= 80) { "RCMENGINE_CLAIM_REF_INVALID" }
    val payerCode =
      req.payerCode
        ?.trim()
        ?.uppercase()
        ?.take(40)
        ?.ifEmpty { null }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "COMPLETED"
    require(status in SCRUB_STATUSES) { "RCMENGINE_SCRUB_STATUS_INVALID" }
    val now = Instant.now()
    if (status == "FAILED") {
      val saved =
        scrubRunRepository.save(
          RcmEngineClaimScrubRun(
            hospitalId = hospitalId,
            claimRef = claimRef,
            payerCode = payerCode,
            score = null,
            findingsJson = null,
            status = "FAILED",
            ranAt = now,
          ),
        )
      publishScrubFailed(saved)
      return RcmEngineScrubRunDto.from(saved)
    }

    val activeRules = activeRulesFor(hospitalId, payerCode)
    var score = 100
    for (rule in activeRules) {
      score -=
        when (rule.action) {
          "REJECT" -> 25
          "ADJUST" -> 10
          else -> 5
        }
    }
    val bounded = score.coerceIn(0, 100)
    val riskLevel = riskFromScore(bounded)
    val findings =
      mapOf(
        "activeRuleCount" to activeRules.size,
        "riskLevel" to riskLevel,
        "items" to
          activeRules.map {
            mapOf(
              "ruleCode" to it.ruleCode,
              "action" to it.action,
              "conditionSummary" to it.conditionSummary,
            )
          },
      )
    val saved =
      scrubRunRepository.save(
        RcmEngineClaimScrubRun(
          hospitalId = hospitalId,
          claimRef = claimRef,
          payerCode = payerCode,
          score = BigDecimal.valueOf(bounded.toLong()).setScale(2, RoundingMode.HALF_UP),
          findingsJson = objectMapper.writeValueAsString(findings),
          status = "COMPLETED",
          ranAt = now,
        ),
      )
    return RcmEngineScrubRunDto.from(saved)
  }

  private fun activeRulesFor(
    hospitalId: UUID,
    payerCode: String?,
  ): List<RcmEnginePayerRule> {
    val setsById = ruleSetRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).associateBy { it.id }
    return payerRuleRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { it.status == "ACTIVE" }
      .filter { rule ->
        payerCode == null ||
          rule.setId == null ||
          setsById[rule.setId]?.payerCode.equals(payerCode, ignoreCase = true)
      }.sortedBy { it.ruleCode }
  }

  private fun riskFromScore(score: Int): String =
    when {
      score >= 80 -> "LOW"
      score >= 50 -> "MEDIUM"
      else -> "HIGH"
    }

  private fun publishScrubFailed(run: RcmEngineClaimScrubRun) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "rcmengine.scrub_failed",
        occurredAt = Instant.now(),
        source = "rcmengine",
        entityType = "claim_scrub_run",
        entityId = run.id,
        hospitalId = run.hospitalId,
        payload =
          mapOf(
            "scrubRunId" to run.id,
            "claimRef" to run.claimRef,
            "payerCode" to run.payerCode,
            "status" to run.status,
          ),
      ),
    )
  }

  // --- Denial predictions --------------------------------------------------
  @Transactional(readOnly = true)
  fun denialPredictions(
    hospitalId: UUID,
    status: String?,
    riskLevel: String?,
    claimRef: String?,
  ): List<RcmEngineDenialPredictionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DENIAL_STATUSES) { "RCMENGINE_DENIAL_STATUS_INVALID" }
    val risk = riskLevel?.trim()?.uppercase()?.ifEmpty { null }
    if (risk != null) require(risk in DENIAL_RISK_LEVELS) { "RCMENGINE_DENIAL_RISK_INVALID" }
    val ref = claimRef?.trim()?.ifEmpty { null }
    return denialPredictionRepository
      .findByHospitalIdOrderByPredictedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { risk == null || it.riskLevel == risk }
      .filter { ref == null || it.claimRef.equals(ref, ignoreCase = true) }
      .map { RcmEngineDenialPredictionDto.from(it) }
  }

  @Transactional
  fun createDenialPrediction(
    hospitalId: UUID,
    req: RcmEngineDenialPredictionRequest,
  ): RcmEngineDenialPredictionDto {
    val claimRef = req.claimRef?.trim().orEmpty()
    require(claimRef.isNotEmpty() && claimRef.length <= 80) { "RCMENGINE_CLAIM_REF_INVALID" }
    val probability =
      (req.probability ?: throw IllegalArgumentException("RCMENGINE_DENIAL_PROBABILITY_REQUIRED"))
        .setScale(2, RoundingMode.HALF_UP)
    require(probability >= BigDecimal.ZERO && probability <= BigDecimal(100)) { "RCMENGINE_DENIAL_PROBABILITY_INVALID" }
    val riskLevel =
      req.riskLevel
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null }
        ?: when {
          probability >= BigDecimal(70) -> "HIGH"
          probability >= BigDecimal(40) -> "MEDIUM"
          else -> "LOW"
        }
    require(riskLevel in DENIAL_RISK_LEVELS) { "RCMENGINE_DENIAL_RISK_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PREDICTED"
    require(status in DENIAL_STATUSES) { "RCMENGINE_DENIAL_STATUS_INVALID" }
    val saved =
      denialPredictionRepository.save(
        RcmEngineDenialPrediction(
          hospitalId = hospitalId,
          claimRef = claimRef,
          probability = probability,
          riskLevel = riskLevel,
          status = status,
          predictedAt = Instant.now(),
        ),
      )
    return RcmEngineDenialPredictionDto.from(saved)
  }

  @Transactional
  fun updateDenialPredictionStatus(
    id: UUID,
    hospitalId: UUID,
    req: RcmEngineStatusRequest,
  ): RcmEngineDenialPredictionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in DENIAL_STATUSES) { "RCMENGINE_DENIAL_STATUS_INVALID" }
    val prediction =
      denialPredictionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RCMENGINE_DENIAL_NOT_FOUND")
    prediction.status = status
    return RcmEngineDenialPredictionDto.from(denialPredictionRepository.save(prediction))
  }

  // --- Settlements ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun settlements(
    hospitalId: UUID,
    status: String?,
    claimRef: String?,
  ): List<RcmEngineSettlementDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in SETTLEMENT_STATUSES) { "RCMENGINE_SETTLEMENT_STATUS_INVALID" }
    val ref = claimRef?.trim()?.ifEmpty { null }
    return settlementRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { ref == null || it.claimRef.equals(ref, ignoreCase = true) }
      .map { RcmEngineSettlementDto.from(it) }
  }

  @Transactional
  fun createSettlement(
    hospitalId: UUID,
    req: RcmEngineSettlementRequest,
  ): RcmEngineSettlementDto {
    val claimRef = req.claimRef?.trim().orEmpty()
    require(claimRef.isNotEmpty() && claimRef.length <= 80) { "RCMENGINE_CLAIM_REF_INVALID" }
    val claimed =
      (req.claimedInr ?: throw IllegalArgumentException("RCMENGINE_CLAIMED_AMOUNT_REQUIRED"))
        .setScale(2, RoundingMode.HALF_UP)
    val settled =
      (req.settledInr ?: throw IllegalArgumentException("RCMENGINE_SETTLED_AMOUNT_REQUIRED"))
        .setScale(2, RoundingMode.HALF_UP)
    require(claimed >= BigDecimal.ZERO) { "RCMENGINE_CLAIMED_AMOUNT_INVALID" }
    require(settled >= BigDecimal.ZERO) { "RCMENGINE_SETTLED_AMOUNT_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PENDING"
    require(status in SETTLEMENT_STATUSES) { "RCMENGINE_SETTLEMENT_STATUS_INVALID" }
    val now = Instant.now()
    val saved =
      settlementRepository.save(
        RcmEngineSettlementRecord(
          hospitalId = hospitalId,
          claimRef = claimRef,
          claimedInr = claimed,
          settledInr = settled,
          shortfallInr = shortfall(claimed, settled),
          status = status,
          reconciledAt = if (status == "SETTLED") now else null,
        ),
      )
    if (status == "SETTLED") publishSettlementCompleted(saved)
    return RcmEngineSettlementDto.from(saved)
  }

  @Transactional
  fun updateSettlementStatus(
    id: UUID,
    hospitalId: UUID,
    req: RcmEngineSettlementStatusRequest,
  ): RcmEngineSettlementDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in SETTLEMENT_STATUSES) { "RCMENGINE_SETTLEMENT_STATUS_INVALID" }
    val record =
      settlementRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RCMENGINE_SETTLEMENT_NOT_FOUND")
    val wasSettled = record.status == "SETTLED"
    req.settledInr?.let { value ->
      val settled = value.setScale(2, RoundingMode.HALF_UP)
      require(settled >= BigDecimal.ZERO) { "RCMENGINE_SETTLED_AMOUNT_INVALID" }
      record.settledInr = settled
      record.shortfallInr = shortfall(record.claimedInr, settled)
    }
    record.status = status
    record.reconciledAt = if (status == "SETTLED") record.reconciledAt ?: Instant.now() else null
    val saved = settlementRepository.save(record)
    if (status == "SETTLED" && !wasSettled) publishSettlementCompleted(saved)
    return RcmEngineSettlementDto.from(saved)
  }

  private fun shortfall(
    claimed: BigDecimal,
    settled: BigDecimal,
  ): BigDecimal = claimed.subtract(settled).max(ZERO).setScale(2, RoundingMode.HALF_UP)

  private fun publishSettlementCompleted(record: RcmEngineSettlementRecord) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "rcmengine.settlement_completed",
        occurredAt = Instant.now(),
        source = "rcmengine",
        entityType = "settlement_engine_record",
        entityId = record.id,
        hospitalId = record.hospitalId,
        payload =
          mapOf(
            "settlementId" to record.id,
            "claimRef" to record.claimRef,
            "claimedInr" to record.claimedInr,
            "settledInr" to record.settledInr,
            "shortfallInr" to record.shortfallInr,
            "status" to record.status,
          ),
      ),
    )
  }

  // --- Reconciliation ------------------------------------------------------
  @Transactional(readOnly = true)
  fun reconciliation(
    hospitalId: UUID,
    status: String?,
    claimRef: String?,
  ): List<RcmEngineReconItemDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RECON_STATUSES) { "RCMENGINE_RECON_STATUS_INVALID" }
    val ref = claimRef?.trim()?.ifEmpty { null }
    return reconItemRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { ref == null || it.claimRef.equals(ref, ignoreCase = true) }
      .map { RcmEngineReconItemDto.from(it) }
  }

  @Transactional
  fun createReconItem(
    hospitalId: UUID,
    req: RcmEngineReconItemRequest,
  ): RcmEngineReconItemDto {
    val claimRef = req.claimRef?.trim().orEmpty()
    require(claimRef.isNotEmpty() && claimRef.length <= 80) { "RCMENGINE_CLAIM_REF_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "MATCHED"
    require(status in RECON_STATUSES) { "RCMENGINE_RECON_STATUS_INVALID" }
    val saved =
      reconItemRepository.save(
        RcmEngineReconItem(
          hospitalId = hospitalId,
          claimRef = claimRef,
          itemRef =
            req.itemRef
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          status = status,
          varianceInr = (req.varianceInr ?: ZERO).setScale(2, RoundingMode.HALF_UP),
        ),
      )
    return RcmEngineReconItemDto.from(saved)
  }

  @Transactional
  fun updateReconStatus(
    id: UUID,
    hospitalId: UUID,
    req: RcmEngineReconStatusRequest,
  ): RcmEngineReconItemDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RECON_STATUSES) { "RCMENGINE_RECON_STATUS_INVALID" }
    val item =
      reconItemRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("RCMENGINE_RECON_NOT_FOUND")
    item.status = status
    req.varianceInr?.let { item.varianceInr = it.setScale(2, RoundingMode.HALF_UP) }
    return RcmEngineReconItemDto.from(reconItemRepository.save(item))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val ruleSets = ruleSetRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val rules = payerRuleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val scrubs = scrubRunRepository.findByHospitalIdOrderByRanAtDesc(hospitalId)
    val denials = denialPredictionRepository.findByHospitalIdOrderByPredictedAtDesc(hospitalId)
    val settlements = settlementRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val recon = reconItemRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "ruleSets" to ruleSets.size,
      "activeRuleSets" to ruleSets.count { it.status == "ACTIVE" },
      "payerRules" to rules.size,
      "activePayerRules" to rules.count { it.status == "ACTIVE" },
      "scrubRuns" to scrubs.size,
      "failedScrubRuns" to scrubs.count { it.status == "FAILED" },
      "denialPredictions" to denials.size,
      "highRiskDenials" to denials.count { it.riskLevel == "HIGH" },
      "settlements" to settlements.size,
      "settledSettlements" to settlements.count { it.status == "SETTLED" },
      "pendingSettlements" to settlements.count { it.status == "PENDING" },
      "reconItems" to recon.size,
      "mismatchedRecon" to recon.count { it.status == "MISMATCH" },
      "totalShortfallInr" to settlements.fold(ZERO) { acc, row -> acc.add(row.shortfallInr) }.setScale(2, RoundingMode.HALF_UP),
    )
  }
}
