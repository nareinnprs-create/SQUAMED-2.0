package com.squamed.core.consentengine.service

import com.squamed.core.consentengine.api.ConsentEngineAccessDecisionDto
import com.squamed.core.consentengine.api.ConsentEngineAccessDecisionRequest
import com.squamed.core.consentengine.api.ConsentEngineBreachActionDto
import com.squamed.core.consentengine.api.ConsentEngineBreachActionRequest
import com.squamed.core.consentengine.api.ConsentEngineBreachDto
import com.squamed.core.consentengine.api.ConsentEngineBreachRequest
import com.squamed.core.consentengine.api.ConsentEngineEvaluateRequest
import com.squamed.core.consentengine.api.ConsentEngineEvaluateResultDto
import com.squamed.core.consentengine.api.ConsentEngineEvidenceCheckDto
import com.squamed.core.consentengine.api.ConsentEngineEvidenceCheckRequest
import com.squamed.core.consentengine.api.ConsentEnginePurposePolicyDto
import com.squamed.core.consentengine.api.ConsentEnginePurposePolicyRequest
import com.squamed.core.consentengine.api.ConsentEngineRedactionRuleDto
import com.squamed.core.consentengine.api.ConsentEngineRedactionRuleRequest
import com.squamed.core.consentengine.api.ConsentEngineStatusRequest
import com.squamed.core.consentengine.domain.ConsentEngineAccessDecision
import com.squamed.core.consentengine.domain.ConsentEngineBreachAction
import com.squamed.core.consentengine.domain.ConsentEngineBreachWorkflow
import com.squamed.core.consentengine.domain.ConsentEngineEvidenceCheck
import com.squamed.core.consentengine.domain.ConsentEngineFieldRedactionRule
import com.squamed.core.consentengine.domain.ConsentEnginePurposePolicy
import com.squamed.core.consentengine.repository.ConsentEngineAccessDecisionRepository
import com.squamed.core.consentengine.repository.ConsentEngineBreachActionRepository
import com.squamed.core.consentengine.repository.ConsentEngineBreachWorkflowRepository
import com.squamed.core.consentengine.repository.ConsentEngineEvidenceCheckRepository
import com.squamed.core.consentengine.repository.ConsentEngineFieldRedactionRuleRepository
import com.squamed.core.consentengine.repository.ConsentEnginePurposePolicyRepository
import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class ConsentEngineService(
  private val purposePolicyRepository: ConsentEnginePurposePolicyRepository,
  private val accessDecisionRepository: ConsentEngineAccessDecisionRepository,
  private val redactionRuleRepository: ConsentEngineFieldRedactionRuleRepository,
  private val evidenceCheckRepository: ConsentEngineEvidenceCheckRepository,
  private val breachWorkflowRepository: ConsentEngineBreachWorkflowRepository,
  private val breachActionRepository: ConsentEngineBreachActionRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val POLICY_STATUSES = setOf("ACTIVE", "INACTIVE")
    val DECISIONS = setOf("ALLOW", "DENY")
    val REDACTION_ACTIONS = setOf("MASK", "REDACT")
    val EVIDENCE_RESULTS = setOf("VERIFIED", "FAILED")
    val BREACH_STATUSES = setOf("OPEN", "NOTIFIED", "CLOSED")
    val ACTION_STATUSES = setOf("PENDING", "COMPLETED")
  }

  // --- Purpose policies ----------------------------------------------------
  @Transactional(readOnly = true)
  fun purposePolicies(
    hospitalId: UUID,
    status: String?,
  ): List<ConsentEnginePurposePolicyDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in POLICY_STATUSES) { "CONSENTENGINE_POLICY_STATUS_INVALID" }
    return purposePolicyRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ConsentEnginePurposePolicyDto.from(it) }
  }

  @Transactional
  fun createPurposePolicy(
    hospitalId: UUID,
    req: ConsentEnginePurposePolicyRequest,
  ): ConsentEnginePurposePolicyDto {
    val purposeCode =
      req.purposeCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(purposeCode.isNotEmpty() && purposeCode.length <= 60) { "CONSENTENGINE_PURPOSE_CODE_REQUIRED" }
    val name = req.name?.trim().orEmpty()
    require(name.isNotEmpty() && name.length <= 160) { "CONSENTENGINE_PURPOSE_NAME_REQUIRED" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in POLICY_STATUSES) { "CONSENTENGINE_POLICY_STATUS_INVALID" }
    val retentionDays = req.retentionDays
    require(retentionDays == null || retentionDays >= 0) { "CONSENTENGINE_RETENTION_DAYS_INVALID" }
    val allowedRoles =
      req.allowedRoles
        ?.split(',')
        ?.map { it.trim().uppercase() }
        ?.filter { it.isNotEmpty() }
        ?.joinToString(",")
        ?.take(600)
        ?.ifEmpty { null }
    val saved =
      purposePolicyRepository.save(
        ConsentEnginePurposePolicy(
          hospitalId = hospitalId,
          purposeCode = purposeCode,
          name = name,
          consentRequired = req.consentRequired ?: true,
          allowedRoles = allowedRoles,
          retentionDays = retentionDays,
          status = status,
        ),
      )
    return ConsentEnginePurposePolicyDto.from(saved)
  }

  @Transactional
  fun updatePurposePolicyStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConsentEngineStatusRequest,
  ): ConsentEnginePurposePolicyDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in POLICY_STATUSES) { "CONSENTENGINE_POLICY_STATUS_INVALID" }
    val policy =
      purposePolicyRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONSENTENGINE_POLICY_NOT_FOUND")
    policy.status = status
    return ConsentEnginePurposePolicyDto.from(purposePolicyRepository.save(policy))
  }

  // --- Access decisions ----------------------------------------------------
  @Transactional(readOnly = true)
  fun accessDecisions(
    hospitalId: UUID,
    decision: String?,
    patientId: UUID?,
  ): List<ConsentEngineAccessDecisionDto> {
    val d = decision?.trim()?.uppercase()?.ifEmpty { null }
    if (d != null) require(d in DECISIONS) { "CONSENTENGINE_DECISION_INVALID" }
    return accessDecisionRepository
      .findByHospitalIdOrderByDecidedAtDesc(hospitalId)
      .filter { d == null || it.decision == d }
      .filter { patientId == null || it.patientId == patientId }
      .map { ConsentEngineAccessDecisionDto.from(it) }
  }

  @Transactional
  fun createAccessDecision(
    hospitalId: UUID,
    req: ConsentEngineAccessDecisionRequest,
  ): ConsentEngineAccessDecisionDto {
    val purposeCode =
      req.purposeCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(purposeCode.isNotEmpty() && purposeCode.length <= 60) { "CONSENTENGINE_PURPOSE_CODE_REQUIRED" }
    val resourceType = req.resourceType?.trim().orEmpty()
    require(resourceType.isNotEmpty() && resourceType.length <= 80) { "CONSENTENGINE_RESOURCE_TYPE_REQUIRED" }
    val decision =
      req.decision
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(decision in DECISIONS) { "CONSENTENGINE_DECISION_INVALID" }
    val saved =
      accessDecisionRepository.save(
        ConsentEngineAccessDecision(
          hospitalId = hospitalId,
          patientId = req.patientId,
          actorId = req.actorId,
          purposeCode = purposeCode,
          resourceType = resourceType,
          decision = decision,
          reason = req.reason?.trim()?.ifEmpty { null },
          status = "LOGGED",
          decidedAt = Instant.now(),
        ),
      )
    if (decision == "DENY") publishAccessDenied(saved)
    return ConsentEngineAccessDecisionDto.from(saved)
  }

  @Transactional
  fun evaluate(
    hospitalId: UUID,
    req: ConsentEngineEvaluateRequest,
  ): ConsentEngineEvaluateResultDto {
    val purposeCode =
      req.purposeCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(purposeCode.isNotEmpty() && purposeCode.length <= 60) { "CONSENTENGINE_PURPOSE_CODE_REQUIRED" }
    val resourceType = req.resourceType?.trim().orEmpty()
    require(resourceType.isNotEmpty() && resourceType.length <= 80) { "CONSENTENGINE_RESOURCE_TYPE_REQUIRED" }
    val roleCode =
      req.roleCode
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null }
    val policy =
      purposePolicyRepository
        .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
        .firstOrNull { it.purposeCode.equals(purposeCode, ignoreCase = true) }
    val denialReason =
      when {
        policy == null -> "PURPOSE_POLICY_NOT_FOUND"
        policy.status != "ACTIVE" -> "PURPOSE_POLICY_INACTIVE"
        policy.consentRequired && !req.hasConsent -> "CONSENT_REQUIRED"
        !roleAllowed(policy.allowedRoles, roleCode) -> "ROLE_NOT_ALLOWED"
        else -> null
      }
    val decision = if (denialReason == null) "ALLOW" else "DENY"
    val saved =
      accessDecisionRepository.save(
        ConsentEngineAccessDecision(
          hospitalId = hospitalId,
          patientId = req.patientId,
          actorId = req.actorId,
          purposeCode = purposeCode,
          resourceType = resourceType,
          decision = decision,
          reason = denialReason,
          status = "LOGGED",
          decidedAt = Instant.now(),
        ),
      )
    if (decision == "DENY") publishAccessDenied(saved)
    return ConsentEngineEvaluateResultDto(
      decision = decision,
      reason = denialReason,
      decisionId = saved.id,
      purposeCode = purposeCode,
    )
  }

  private fun roleAllowed(
    allowedRoles: String?,
    roleCode: String?,
  ): Boolean {
    val roles =
      allowedRoles
        ?.split(',')
        ?.map { it.trim().uppercase() }
        ?.filter { it.isNotEmpty() }
        .orEmpty()
    if (roles.isEmpty()) return true
    return roleCode != null && roleCode in roles
  }

  private fun publishAccessDenied(decision: ConsentEngineAccessDecision) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "consentengine.access_denied",
        occurredAt = Instant.now(),
        source = "consentengine",
        entityType = "access_decision",
        entityId = decision.id,
        hospitalId = decision.hospitalId,
        payload =
          mapOf(
            "decisionId" to decision.id,
            "patientId" to decision.patientId,
            "actorId" to decision.actorId,
            "purposeCode" to decision.purposeCode,
            "resourceType" to decision.resourceType,
            "reason" to decision.reason,
            "decision" to decision.decision,
          ),
      ),
    )
  }

  // --- Redaction rules -----------------------------------------------------
  @Transactional(readOnly = true)
  fun redactionRules(
    hospitalId: UUID,
    status: String?,
    purposeCode: String?,
  ): List<ConsentEngineRedactionRuleDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in POLICY_STATUSES) { "CONSENTENGINE_REDACTION_STATUS_INVALID" }
    val pc = purposeCode?.trim()?.uppercase()?.ifEmpty { null }
    return redactionRuleRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { pc == null || it.purposeCode.equals(pc, ignoreCase = true) }
      .map { ConsentEngineRedactionRuleDto.from(it) }
  }

  @Transactional
  fun createRedactionRule(
    hospitalId: UUID,
    req: ConsentEngineRedactionRuleRequest,
  ): ConsentEngineRedactionRuleDto {
    val purposeCode =
      req.purposeCode
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(purposeCode.isNotEmpty() && purposeCode.length <= 60) { "CONSENTENGINE_PURPOSE_CODE_REQUIRED" }
    val fieldPattern = req.fieldPattern?.trim().orEmpty()
    require(fieldPattern.isNotEmpty() && fieldPattern.length <= 160) { "CONSENTENGINE_FIELD_PATTERN_REQUIRED" }
    val action =
      req.action
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(action in REDACTION_ACTIONS) { "CONSENTENGINE_REDACTION_ACTION_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in POLICY_STATUSES) { "CONSENTENGINE_REDACTION_STATUS_INVALID" }
    val saved =
      redactionRuleRepository.save(
        ConsentEngineFieldRedactionRule(
          hospitalId = hospitalId,
          purposeCode = purposeCode,
          fieldPattern = fieldPattern,
          action = action,
          status = status,
        ),
      )
    return ConsentEngineRedactionRuleDto.from(saved)
  }

  @Transactional
  fun updateRedactionRuleStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConsentEngineStatusRequest,
  ): ConsentEngineRedactionRuleDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in POLICY_STATUSES) { "CONSENTENGINE_REDACTION_STATUS_INVALID" }
    val rule =
      redactionRuleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONSENTENGINE_REDACTION_NOT_FOUND")
    rule.status = status
    return ConsentEngineRedactionRuleDto.from(redactionRuleRepository.save(rule))
  }

  // --- Evidence checks -----------------------------------------------------
  @Transactional(readOnly = true)
  fun evidenceChecks(
    hospitalId: UUID,
    result: String?,
  ): List<ConsentEngineEvidenceCheckDto> {
    val r = result?.trim()?.uppercase()?.ifEmpty { null }
    if (r != null) require(r in EVIDENCE_RESULTS) { "CONSENTENGINE_EVIDENCE_RESULT_INVALID" }
    return evidenceCheckRepository
      .findByHospitalIdOrderByCheckedAtDesc(hospitalId)
      .filter { r == null || it.result == r }
      .map { ConsentEngineEvidenceCheckDto.from(it) }
  }

  @Transactional
  fun createEvidenceCheck(
    hospitalId: UUID,
    req: ConsentEngineEvidenceCheckRequest,
  ): ConsentEngineEvidenceCheckDto {
    val consentRef = req.consentRef?.trim().orEmpty()
    require(consentRef.isNotEmpty() && consentRef.length <= 120) { "CONSENTENGINE_CONSENT_REF_REQUIRED" }
    val evidenceType =
      req.evidenceType
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(evidenceType.isNotEmpty() && evidenceType.length <= 60) { "CONSENTENGINE_EVIDENCE_TYPE_REQUIRED" }
    val result =
      req.result
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(result in EVIDENCE_RESULTS) { "CONSENTENGINE_EVIDENCE_RESULT_INVALID" }
    val saved =
      evidenceCheckRepository.save(
        ConsentEngineEvidenceCheck(
          hospitalId = hospitalId,
          consentRef = consentRef,
          evidenceType = evidenceType,
          result = result,
          status = "COMPLETED",
          checkedAt = Instant.now(),
        ),
      )
    return ConsentEngineEvidenceCheckDto.from(saved)
  }

  // --- Breach workflow -----------------------------------------------------
  @Transactional(readOnly = true)
  fun breaches(
    hospitalId: UUID,
    status: String?,
  ): List<ConsentEngineBreachDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in BREACH_STATUSES) { "CONSENTENGINE_BREACH_STATUS_INVALID" }
    return breachWorkflowRepository
      .findByHospitalIdOrderByOpenedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { ConsentEngineBreachDto.from(it) }
  }

  @Transactional
  fun createBreach(
    hospitalId: UUID,
    req: ConsentEngineBreachRequest,
  ): ConsentEngineBreachDto {
    val incidentRef = req.incidentRef?.trim().orEmpty()
    require(incidentRef.isNotEmpty() && incidentRef.length <= 120) { "CONSENTENGINE_INCIDENT_REF_REQUIRED" }
    val severity =
      req.severity
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(severity.isNotEmpty() && severity.length <= 20) { "CONSENTENGINE_SEVERITY_REQUIRED" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "OPEN"
    require(status in BREACH_STATUSES) { "CONSENTENGINE_BREACH_STATUS_INVALID" }
    val now = Instant.now()
    val saved =
      breachWorkflowRepository.save(
        ConsentEngineBreachWorkflow(
          hospitalId = hospitalId,
          incidentRef = incidentRef,
          severity = severity,
          authorityNotified = req.authorityNotified ?: (status == "NOTIFIED" || status == "CLOSED"),
          status = status,
          openedAt = now,
          closedAt = if (status == "CLOSED") now else null,
        ),
      )
    if (status == "NOTIFIED") publishBreachNotified(saved)
    return ConsentEngineBreachDto.from(saved)
  }

  @Transactional
  fun updateBreachStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConsentEngineStatusRequest,
  ): ConsentEngineBreachDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in BREACH_STATUSES) { "CONSENTENGINE_BREACH_STATUS_INVALID" }
    val breach =
      breachWorkflowRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONSENTENGINE_BREACH_NOT_FOUND")
    val wasNotified = breach.status == "NOTIFIED"
    breach.status = status
    if (status == "NOTIFIED" || status == "CLOSED") breach.authorityNotified = true
    if (status == "CLOSED") {
      if (breach.closedAt == null) breach.closedAt = Instant.now()
    } else {
      breach.closedAt = null
    }
    val saved = breachWorkflowRepository.save(breach)
    if (status == "NOTIFIED" && !wasNotified) publishBreachNotified(saved)
    return ConsentEngineBreachDto.from(saved)
  }

  private fun publishBreachNotified(breach: ConsentEngineBreachWorkflow) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = "consentengine.breach_notified",
        occurredAt = Instant.now(),
        source = "consentengine",
        entityType = "breach_workflow",
        entityId = breach.id,
        hospitalId = breach.hospitalId,
        payload =
          mapOf(
            "breachId" to breach.id,
            "incidentRef" to breach.incidentRef,
            "severity" to breach.severity,
            "status" to breach.status,
            "authorityNotified" to breach.authorityNotified,
          ),
      ),
    )
  }

  // --- Breach actions ------------------------------------------------------
  @Transactional(readOnly = true)
  fun breachActions(
    hospitalId: UUID,
    status: String?,
    breachId: UUID?,
  ): List<ConsentEngineBreachActionDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in ACTION_STATUSES) { "CONSENTENGINE_ACTION_STATUS_INVALID" }
    return breachActionRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { breachId == null || it.breachId == breachId }
      .map { ConsentEngineBreachActionDto.from(it) }
  }

  @Transactional
  fun createBreachAction(
    hospitalId: UUID,
    req: ConsentEngineBreachActionRequest,
  ): ConsentEngineBreachActionDto {
    val actionType = req.actionType?.trim().orEmpty()
    require(actionType.isNotEmpty() && actionType.length <= 80) { "CONSENTENGINE_ACTION_TYPE_REQUIRED" }
    req.breachId?.let { breachId ->
      breachWorkflowRepository.findByIdAndHospitalId(breachId, hospitalId)
        ?: throw IllegalArgumentException("CONSENTENGINE_BREACH_NOT_FOUND")
    }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "PENDING"
    require(status in ACTION_STATUSES) { "CONSENTENGINE_ACTION_STATUS_INVALID" }
    val saved =
      breachActionRepository.save(
        ConsentEngineBreachAction(
          hospitalId = hospitalId,
          breachId = req.breachId,
          actionType = actionType,
          notes = req.notes?.trim()?.ifEmpty { null },
          status = status,
          completedAt = if (status == "COMPLETED") Instant.now() else null,
        ),
      )
    return ConsentEngineBreachActionDto.from(saved)
  }

  @Transactional
  fun updateBreachActionStatus(
    id: UUID,
    hospitalId: UUID,
    req: ConsentEngineStatusRequest,
  ): ConsentEngineBreachActionDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in ACTION_STATUSES) { "CONSENTENGINE_ACTION_STATUS_INVALID" }
    val action =
      breachActionRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("CONSENTENGINE_BREACH_ACTION_NOT_FOUND")
    action.status = status
    action.completedAt = if (status == "COMPLETED") (action.completedAt ?: Instant.now()) else null
    return ConsentEngineBreachActionDto.from(breachActionRepository.save(action))
  }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val policies = purposePolicyRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val decisions = accessDecisionRepository.findByHospitalIdOrderByDecidedAtDesc(hospitalId)
    val rules = redactionRuleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val evidence = evidenceCheckRepository.findByHospitalIdOrderByCheckedAtDesc(hospitalId)
    val breaches = breachWorkflowRepository.findByHospitalIdOrderByOpenedAtDesc(hospitalId)
    val actions = breachActionRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activePurposePolicies" to policies.count { it.status == "ACTIVE" },
      "allowDecisions" to decisions.count { it.decision == "ALLOW" },
      "denyDecisions" to decisions.count { it.decision == "DENY" },
      "activeRedactionRules" to rules.count { it.status == "ACTIVE" },
      "verifiedEvidence" to evidence.count { it.result == "VERIFIED" },
      "openBreaches" to breaches.count { it.status != "CLOSED" },
      "pendingBreachActions" to actions.count { it.status == "PENDING" },
    )
  }
}
