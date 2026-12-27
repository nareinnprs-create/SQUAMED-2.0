package com.squamed.core.hitlengine.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.hitlengine.api.HitlEngineAuditDto
import com.squamed.core.hitlengine.api.HitlEngineBreachCreateRequest
import com.squamed.core.hitlengine.api.HitlEngineBreachDto
import com.squamed.core.hitlengine.api.HitlEngineDelegationCreateRequest
import com.squamed.core.hitlengine.api.HitlEngineDelegationDto
import com.squamed.core.hitlengine.api.HitlEngineRequestCreateRequest
import com.squamed.core.hitlengine.api.HitlEngineRequestDto
import com.squamed.core.hitlengine.api.HitlEngineRuleDto
import com.squamed.core.hitlengine.api.HitlEngineRuleRequest
import com.squamed.core.hitlengine.api.HitlEngineStatusRequest
import com.squamed.core.hitlengine.api.HitlEngineStepCreateRequest
import com.squamed.core.hitlengine.api.HitlEngineStepDto
import com.squamed.core.hitlengine.domain.HitlEngineDelegationRule
import com.squamed.core.hitlengine.domain.HitlEngineRoutingAudit
import com.squamed.core.hitlengine.domain.HitlEngineRoutingRequest
import com.squamed.core.hitlengine.domain.HitlEngineRoutingRule
import com.squamed.core.hitlengine.domain.HitlEngineRoutingStep
import com.squamed.core.hitlengine.domain.HitlEngineSlaBreach
import com.squamed.core.hitlengine.repository.HitlEngineDelegationRuleRepository
import com.squamed.core.hitlengine.repository.HitlEngineRoutingAuditRepository
import com.squamed.core.hitlengine.repository.HitlEngineRoutingRequestRepository
import com.squamed.core.hitlengine.repository.HitlEngineRoutingRuleRepository
import com.squamed.core.hitlengine.repository.HitlEngineRoutingStepRepository
import com.squamed.core.hitlengine.repository.HitlEngineSlaBreachRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

@Service
class HitlEngineService(
  private val ruleRepository: HitlEngineRoutingRuleRepository,
  private val requestRepository: HitlEngineRoutingRequestRepository,
  private val stepRepository: HitlEngineRoutingStepRepository,
  private val delegationRepository: HitlEngineDelegationRuleRepository,
  private val breachRepository: HitlEngineSlaBreachRepository,
  private val auditRepository: HitlEngineRoutingAuditRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val RULE_STATUSES = setOf("ACTIVE", "INACTIVE")
    val REQUEST_STATUSES = setOf("PENDING", "APPROVED", "REJECTED", "ESCALATED")
    val STEP_STATUSES = setOf("PENDING", "APPROVED", "REJECTED")
    val DELEGATION_STATUSES = setOf("ACTIVE", "INACTIVE")
    val BREACH_STATUSES = setOf("OPEN", "ESCALATED", "RESOLVED")
  }

  // --- Rules ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun rules(
    hospitalId: UUID,
    status: String?,
    domain: String?,
  ): List<HitlEngineRuleDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in RULE_STATUSES) { "HITLENGINE_RULE_STATUS_INVALID" }
    val dom = domain?.trim()?.uppercase()?.ifEmpty { null }
    return ruleRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { dom == null || it.domain == dom }
      .map { HitlEngineRuleDto.from(it) }
  }

  @Transactional
  fun createRule(
    hospitalId: UUID,
    req: HitlEngineRuleRequest,
    actorId: UUID?,
  ): HitlEngineRuleDto {
    val ruleCode = req.ruleCode?.trim().orEmpty()
    require(ruleCode.isNotEmpty() && ruleCode.length <= 60) { "HITLENGINE_RULE_CODE_INVALID" }
    val domain =
      req.domain
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(domain.isNotEmpty() && domain.length <= 60) { "HITLENGINE_RULE_DOMAIN_INVALID" }
    val approverRole =
      req.approverRole
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(approverRole.isNotEmpty() && approverRole.length <= 60) { "HITLENGINE_RULE_APPROVER_ROLE_INVALID" }
    val slaMinutes = req.slaMinutes ?: 60
    require(slaMinutes > 0) { "HITLENGINE_RULE_SLA_INVALID" }
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "ACTIVE"
    require(status in RULE_STATUSES) { "HITLENGINE_RULE_STATUS_INVALID" }
    val existing = ruleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    require(existing.none { it.ruleCode.equals(ruleCode, ignoreCase = true) }) { "HITLENGINE_RULE_CODE_DUPLICATE" }
    val saved =
      ruleRepository.save(
        HitlEngineRoutingRule(
          hospitalId = hospitalId,
          ruleCode = ruleCode,
          domain = domain,
          triggerAction =
            req.triggerAction
              ?.trim()
              ?.take(80)
              ?.ifEmpty { null },
          approverRole = approverRole,
          escalationRole =
            req.escalationRole
              ?.trim()
              ?.uppercase()
              ?.take(60)
              ?.ifEmpty { null },
          slaMinutes = slaMinutes,
          status = status,
        ),
      )
    recordAudit(hospitalId, null, "RULE_CREATED", actorId, "Rule ${saved.ruleCode} created")
    return HitlEngineRuleDto.from(saved)
  }

  @Transactional
  fun updateRuleStatus(
    id: UUID,
    hospitalId: UUID,
    req: HitlEngineStatusRequest,
  ): HitlEngineRuleDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in RULE_STATUSES) { "HITLENGINE_RULE_STATUS_INVALID" }
    val rule =
      ruleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HITLENGINE_RULE_NOT_FOUND")
    rule.status = status
    return HitlEngineRuleDto.from(ruleRepository.save(rule))
  }

  // --- Requests ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun requests(
    hospitalId: UUID,
    status: String?,
    domain: String?,
  ): List<HitlEngineRequestDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in REQUEST_STATUSES) { "HITLENGINE_REQUEST_STATUS_INVALID" }
    val dom = domain?.trim()?.uppercase()?.ifEmpty { null }
    return requestRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { dom == null || it.domain == dom }
      .map { HitlEngineRequestDto.from(it) }
  }

  @Transactional
  fun createRequest(
    hospitalId: UUID,
    req: HitlEngineRequestCreateRequest,
    actorId: UUID?,
  ): HitlEngineRequestDto {
    val rule =
      req.ruleId?.let {
        ruleRepository.findByIdAndHospitalId(it, hospitalId)
          ?: throw IllegalArgumentException("HITLENGINE_RULE_NOT_FOUND")
      }
    if (rule != null) require(rule.status == "ACTIVE") { "HITLENGINE_RULE_INACTIVE" }
    val domain =
      (
        req.domain
          ?.trim()
          ?.uppercase()
          ?.ifEmpty { null } ?: rule?.domain
      ).orEmpty()
    require(domain.isNotEmpty() && domain.length <= 60) { "HITLENGINE_REQUEST_DOMAIN_INVALID" }
    val entityRef = req.entityRef?.trim().orEmpty()
    require(entityRef.isNotEmpty() && entityRef.length <= 160) { "HITLENGINE_REQUEST_ENTITY_REF_INVALID" }
    val title = req.title?.trim().orEmpty()
    require(title.isNotEmpty() && title.length <= 200) { "HITLENGINE_REQUEST_TITLE_INVALID" }
    val now = Instant.now()
    val dueAt =
      if (rule != null) {
        now.plus(rule.slaMinutes.toLong(), ChronoUnit.MINUTES)
      } else {
        req.dueAt
      }
    val assignedRole =
      req.assignedRole
        ?.trim()
        ?.uppercase()
        ?.take(60)
        ?.ifEmpty { null }
        ?: rule?.approverRole
    val saved =
      requestRepository.save(
        HitlEngineRoutingRequest(
          hospitalId = hospitalId,
          ruleId = rule?.id,
          domain = domain,
          entityRef = entityRef,
          title = title,
          status = "PENDING",
          assignedRole = assignedRole,
          assignedUser = req.assignedUser,
          dueAt = dueAt,
        ),
      )
    recordAudit(hospitalId, saved.id, "REQUEST_CREATED", actorId, "Request created for $entityRef")
    return HitlEngineRequestDto.from(saved)
  }

  @Transactional
  fun updateRequestStatus(
    id: UUID,
    hospitalId: UUID,
    req: HitlEngineStatusRequest,
    actorId: UUID?,
  ): HitlEngineRequestDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in REQUEST_STATUSES) { "HITLENGINE_REQUEST_STATUS_INVALID" }
    val request =
      requestRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HITLENGINE_REQUEST_NOT_FOUND")
    val now = Instant.now()
    request.status = status
    val saved = requestRepository.save(request)
    if (status == "APPROVED" || status == "REJECTED") {
      val steps = stepRepository.findByHospitalIdAndRequestIdOrderByStepOrderAsc(hospitalId, id)
      val pending = steps.firstOrNull { it.status == "PENDING" }
      val step =
        pending
          ?: HitlEngineRoutingStep(
            hospitalId = hospitalId,
            requestId = id,
            stepOrder = (steps.maxOfOrNull { it.stepOrder } ?: 0) + 1,
            approverRole = saved.assignedRole,
            approverUser = saved.assignedUser,
          )
      step.status = status
      step.decidedAt = now
      req.comment
        ?.trim()
        ?.ifEmpty { null }
        ?.let { step.comment = it }
      stepRepository.save(step)
      recordAudit(hospitalId, id, "REQUEST_$status", actorId, req.comment)
      if (status == "APPROVED") publishRequestEvent("hitlengine.approved", "hitl_approved", saved)
    } else {
      recordAudit(hospitalId, id, "REQUEST_$status", actorId, req.comment)
    }
    return HitlEngineRequestDto.from(saved)
  }

  private fun publishRequestEvent(
    eventType: String,
    entityType: String,
    request: HitlEngineRoutingRequest,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "hitlengine",
        entityType = entityType,
        entityId = request.id,
        hospitalId = request.hospitalId,
        payload =
          mapOf(
            "requestId" to request.id,
            "ruleId" to request.ruleId,
            "domain" to request.domain,
            "entityRef" to request.entityRef,
            "title" to request.title,
            "status" to request.status,
            "assignedRole" to request.assignedRole,
            "location" to "HITL_ENGINE",
          ),
      ),
    )
  }

  // --- Steps ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun steps(
    hospitalId: UUID,
    requestId: UUID?,
    status: String?,
  ): List<HitlEngineStepDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in STEP_STATUSES) { "HITLENGINE_STEP_STATUS_INVALID" }
    return stepRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { requestId == null || it.requestId == requestId }
      .filter { st == null || it.status == st }
      .map { HitlEngineStepDto.from(it) }
  }

  @Transactional
  fun createStep(
    hospitalId: UUID,
    req: HitlEngineStepCreateRequest,
    actorId: UUID?,
  ): HitlEngineStepDto {
    val requestId =
      req.requestId?.let {
        requestRepository.findByIdAndHospitalId(it, hospitalId)
          ?: throw IllegalArgumentException("HITLENGINE_REQUEST_NOT_FOUND")
        it
      }
    val stepOrder = req.stepOrder ?: 1
    require(stepOrder >= 1) { "HITLENGINE_STEP_ORDER_INVALID" }
    val saved =
      stepRepository.save(
        HitlEngineRoutingStep(
          hospitalId = hospitalId,
          requestId = requestId,
          stepOrder = stepOrder,
          approverRole =
            req.approverRole
              ?.trim()
              ?.uppercase()
              ?.take(60)
              ?.ifEmpty { null },
          approverUser = req.approverUser,
          status = "PENDING",
        ),
      )
    recordAudit(hospitalId, requestId, "STEP_CREATED", actorId, "Step $stepOrder created")
    return HitlEngineStepDto.from(saved)
  }

  @Transactional
  fun updateStepStatus(
    id: UUID,
    hospitalId: UUID,
    req: HitlEngineStatusRequest,
    actorId: UUID?,
  ): HitlEngineStepDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in STEP_STATUSES) { "HITLENGINE_STEP_STATUS_INVALID" }
    val step =
      stepRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HITLENGINE_STEP_NOT_FOUND")
    val now = Instant.now()
    step.status = status
    step.decidedAt = if (status == "PENDING") null else now
    req.comment
      ?.trim()
      ?.ifEmpty { null }
      ?.let { step.comment = it }
    val saved = stepRepository.save(step)
    if (status != "PENDING") {
      recordAudit(hospitalId, saved.requestId, "STEP_$status", actorId, req.comment)
    }
    return HitlEngineStepDto.from(saved)
  }

  // --- Delegations ---------------------------------------------------------
  @Transactional(readOnly = true)
  fun delegations(
    hospitalId: UUID,
    status: String?,
  ): List<HitlEngineDelegationDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in DELEGATION_STATUSES) { "HITLENGINE_DELEGATION_STATUS_INVALID" }
    return delegationRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { HitlEngineDelegationDto.from(it) }
  }

  @Transactional
  fun createDelegation(
    hospitalId: UUID,
    req: HitlEngineDelegationCreateRequest,
  ): HitlEngineDelegationDto {
    val delegatorRole =
      req.delegatorRole
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(delegatorRole.isNotEmpty() && delegatorRole.length <= 60) { "HITLENGINE_DELEGATION_DELEGATOR_INVALID" }
    val delegateRole =
      req.delegateRole
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(delegateRole.isNotEmpty() && delegateRole.length <= 60) { "HITLENGINE_DELEGATION_DELEGATE_INVALID" }
    require(delegatorRole != delegateRole) { "HITLENGINE_DELEGATION_SAME_ROLE" }
    val startsAt = req.startsAt ?: throw IllegalArgumentException("HITLENGINE_DELEGATION_STARTS_REQUIRED")
    val endsAt = req.endsAt ?: throw IllegalArgumentException("HITLENGINE_DELEGATION_ENDS_REQUIRED")
    require(endsAt.isAfter(startsAt)) { "HITLENGINE_DELEGATION_WINDOW_INVALID" }
    val saved =
      delegationRepository.save(
        HitlEngineDelegationRule(
          hospitalId = hospitalId,
          delegatorRole = delegatorRole,
          delegateRole = delegateRole,
          domain =
            req.domain
              ?.trim()
              ?.uppercase()
              ?.take(60)
              ?.ifEmpty { null },
          startsAt = startsAt,
          endsAt = endsAt,
          status = "ACTIVE",
        ),
      )
    return HitlEngineDelegationDto.from(saved)
  }

  @Transactional
  fun updateDelegationStatus(
    id: UUID,
    hospitalId: UUID,
    req: HitlEngineStatusRequest,
  ): HitlEngineDelegationDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in DELEGATION_STATUSES) { "HITLENGINE_DELEGATION_STATUS_INVALID" }
    val delegation =
      delegationRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HITLENGINE_DELEGATION_NOT_FOUND")
    delegation.status = status
    return HitlEngineDelegationDto.from(delegationRepository.save(delegation))
  }

  // --- Breaches ------------------------------------------------------------
  @Transactional(readOnly = true)
  fun breaches(
    hospitalId: UUID,
    status: String?,
  ): List<HitlEngineBreachDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in BREACH_STATUSES) { "HITLENGINE_BREACH_STATUS_INVALID" }
    return breachRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .map { HitlEngineBreachDto.from(it) }
  }

  @Transactional
  fun createBreach(
    hospitalId: UUID,
    req: HitlEngineBreachCreateRequest,
    actorId: UUID?,
  ): HitlEngineBreachDto {
    val request =
      req.requestId?.let {
        requestRepository.findByIdAndHospitalId(it, hospitalId)
          ?: throw IllegalArgumentException("HITLENGINE_REQUEST_NOT_FOUND")
      }
    val breachedAt = req.breachedAt ?: Instant.now()
    val saved =
      breachRepository.save(
        HitlEngineSlaBreach(
          hospitalId = hospitalId,
          requestId = request?.id,
          breachedAt = breachedAt,
          escalatedToRole =
            req.escalatedToRole
              ?.trim()
              ?.uppercase()
              ?.take(60)
              ?.ifEmpty { null },
          status = "OPEN",
        ),
      )
    recordAudit(hospitalId, request?.id, "BREACH_OPENED", actorId, "SLA breach recorded")
    return HitlEngineBreachDto.from(saved)
  }

  @Transactional
  fun updateBreachStatus(
    id: UUID,
    hospitalId: UUID,
    req: HitlEngineStatusRequest,
    actorId: UUID?,
  ): HitlEngineBreachDto {
    val status =
      req.status
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(status in BREACH_STATUSES) { "HITLENGINE_BREACH_STATUS_INVALID" }
    val breach =
      breachRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HITLENGINE_BREACH_NOT_FOUND")
    breach.status = status
    req.escalatedToRole
      ?.trim()
      ?.uppercase()
      ?.take(60)
      ?.ifEmpty { null }
      ?.let { breach.escalatedToRole = it }
    val saved = breachRepository.save(breach)
    val request = saved.requestId?.let { requestRepository.findByIdAndHospitalId(it, hospitalId) }
    if (status == "ESCALATED") {
      if (request != null && request.status == "PENDING") {
        request.status = "ESCALATED"
        if (breach.escalatedToRole != null) request.assignedRole = breach.escalatedToRole
        requestRepository.save(request)
      }
      recordAudit(hospitalId, saved.requestId, "BREACH_ESCALATED", actorId, req.comment)
      if (request != null) publishRequestEvent("hitlengine.escalated", "hitl_escalated", request)
    } else if (status == "RESOLVED") {
      recordAudit(hospitalId, saved.requestId, "BREACH_RESOLVED", actorId, req.comment)
    } else {
      recordAudit(hospitalId, saved.requestId, "BREACH_$status", actorId, req.comment)
    }
    return HitlEngineBreachDto.from(saved)
  }

  // --- Audit ---------------------------------------------------------------
  @Transactional(readOnly = true)
  fun audit(
    hospitalId: UUID,
    requestId: UUID?,
  ): List<HitlEngineAuditDto> =
    auditRepository
      .findByHospitalIdOrderByOccurredAtDesc(hospitalId)
      .filter { requestId == null || it.requestId == requestId }
      .map { HitlEngineAuditDto.from(it) }

  // --- Summary -------------------------------------------------------------
  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val rules = ruleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val requests = requestRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val steps = stepRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val delegations = delegationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val breaches = breachRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    return mapOf(
      "activeRules" to rules.count { it.status == "ACTIVE" },
      "pendingRequests" to requests.count { it.status == "PENDING" },
      "approvedRequests" to requests.count { it.status == "APPROVED" },
      "escalatedRequests" to requests.count { it.status == "ESCALATED" },
      "pendingSteps" to steps.count { it.status == "PENDING" },
      "activeDelegations" to delegations.count { it.status == "ACTIVE" },
      "openBreaches" to breaches.count { it.status == "OPEN" || it.status == "ESCALATED" },
    )
  }

  // --- Helpers -------------------------------------------------------------
  private fun recordAudit(
    hospitalId: UUID,
    requestId: UUID?,
    action: String,
    actorId: UUID?,
    notes: String?,
  ) {
    auditRepository.save(
      HitlEngineRoutingAudit(
        hospitalId = hospitalId,
        requestId = requestId,
        action = action,
        actorId = actorId,
        notes = notes?.trim()?.ifEmpty { null },
        occurredAt = Instant.now(),
      ),
    )
  }
}
