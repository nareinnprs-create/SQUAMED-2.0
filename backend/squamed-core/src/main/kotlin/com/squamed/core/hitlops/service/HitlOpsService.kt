package com.squamed.core.hitlops.service

import com.squamed.core.events.DomainEvent
import com.squamed.core.events.DomainEventPublisher
import com.squamed.core.hitlops.api.HitlActionLogDto
import com.squamed.core.hitlops.api.HitlApprovalDelegationDto
import com.squamed.core.hitlops.api.HitlApprovalRequestDto
import com.squamed.core.hitlops.api.HitlApprovalRuleDto
import com.squamed.core.hitlops.api.HitlCreateRequest
import com.squamed.core.hitlops.api.HitlCreateRuleRequest
import com.squamed.core.hitlops.api.HitlDecisionRequest
import com.squamed.core.hitlops.api.HitlDelegateRequest
import com.squamed.core.hitlops.api.HitlEscalateRequest
import com.squamed.core.hitlops.domain.HitlApprovalActionLog
import com.squamed.core.hitlops.domain.HitlApprovalDelegation
import com.squamed.core.hitlops.domain.HitlApprovalRequest
import com.squamed.core.hitlops.domain.HitlApprovalRule
import com.squamed.core.hitlops.repository.HitlApprovalActionLogRepository
import com.squamed.core.hitlops.repository.HitlApprovalDelegationRepository
import com.squamed.core.hitlops.repository.HitlApprovalRequestRepository
import com.squamed.core.hitlops.repository.HitlApprovalRuleRepository
import com.squamed.core.hitlops.repository.HitlApprovalStepRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import java.util.UUID

@Service
class HitlOpsService(
  private val requestRepository: HitlApprovalRequestRepository,
  private val stepRepository: HitlApprovalStepRepository,
  private val ruleRepository: HitlApprovalRuleRepository,
  private val delegationRepository: HitlApprovalDelegationRepository,
  private val actionLogRepository: HitlApprovalActionLogRepository,
  private val domainEventPublisher: DomainEventPublisher,
) {
  companion object {
    val STATUSES = setOf("PENDING", "APPROVED", "REJECTED", "CANCELLED")
    val PRIORITIES = setOf("LOW", "MEDIUM", "HIGH", "CRITICAL")
  }

  @Transactional(readOnly = true)
  fun requests(
    hospitalId: UUID,
    status: String?,
    domain: String?,
    assigneeRole: String?,
    priority: String?,
  ): List<HitlApprovalRequestDto> {
    val st = status?.trim()?.uppercase()?.ifEmpty { null }
    if (st != null) require(st in STATUSES) { "HITLOPS_STATUS_INVALID" }
    val dom = domain?.trim()?.lowercase()?.ifEmpty { null }
    val role = assigneeRole?.trim()?.uppercase()?.ifEmpty { null }
    val pri = priority?.trim()?.uppercase()?.ifEmpty { null }
    if (pri != null) require(pri in PRIORITIES) { "HITLOPS_PRIORITY_INVALID" }
    return requestRepository
      .findByHospitalIdOrderByCreatedAtDesc(hospitalId)
      .filter { st == null || it.status == st }
      .filter { dom == null || it.domain.equals(dom, ignoreCase = true) }
      .filter { role == null || it.assigneeRole.equals(role, ignoreCase = true) }
      .filter { pri == null || it.priority == pri }
      .map { HitlApprovalRequestDto.from(it) }
  }

  @Transactional
  fun createRequest(
    hospitalId: UUID,
    req: HitlCreateRequest,
  ): HitlApprovalRequestDto {
    val domain =
      req.domain
        ?.trim()
        ?.lowercase()
        .orEmpty()
    require(domain.isNotEmpty() && domain.length <= 80) { "HITLOPS_DOMAIN_REQUIRED" }
    val entityType = req.entityType?.trim().orEmpty()
    require(entityType.isNotEmpty() && entityType.length <= 80) { "HITLOPS_ENTITY_TYPE_REQUIRED" }
    val title = req.title?.trim().orEmpty()
    require(title.isNotEmpty() && title.length <= 240) { "HITLOPS_TITLE_INVALID" }
    val priority =
      req.priority
        ?.trim()
        ?.uppercase()
        ?.ifEmpty { null } ?: "MEDIUM"
    require(priority in PRIORITIES) { "HITLOPS_PRIORITY_INVALID" }
    req.slaMinutes?.let { require(it > 0) { "HITLOPS_SLA_INVALID" } }
    val now = Instant.now()
    val saved =
      requestRepository.save(
        HitlApprovalRequest(
          hospitalId = hospitalId,
          domain = domain,
          entityType = entityType,
          entityId = req.entityId,
          title = title,
          summary = req.summary?.trim()?.ifEmpty { null },
          payload = req.payload,
          requestedBy = req.requestedBy,
          requestedAt = now,
          assigneeRole =
            req.assigneeRole
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null },
          assigneeUserId = req.assigneeUserId,
          priority = priority,
          status = "PENDING",
          dueAt = req.slaMinutes?.let { now.plus(Duration.ofMinutes(it.toLong())) },
          slaMinutes = req.slaMinutes,
        ),
      )
    logAction(saved.id!!, "CREATED", req.requestedBy, req.summary)
    publishEvent("hitlops.request_created", saved, "CREATED")
    return HitlApprovalRequestDto.from(saved)
  }

  @Transactional(readOnly = true)
  fun getRequest(
    id: UUID,
    hospitalId: UUID,
  ): HitlApprovalRequestDto {
    val request = findRequest(id, hospitalId)
    return HitlApprovalRequestDto.from(request, stepRepository.findByRequestIdOrderByStepOrderAsc(id))
  }

  @Transactional
  fun approve(
    id: UUID,
    hospitalId: UUID,
    req: HitlDecisionRequest,
  ): HitlApprovalRequestDto = decide(id, hospitalId, "APPROVED", req)

  @Transactional
  fun reject(
    id: UUID,
    hospitalId: UUID,
    req: HitlDecisionRequest,
  ): HitlApprovalRequestDto = decide(id, hospitalId, "REJECTED", req)

  private fun decide(
    id: UUID,
    hospitalId: UUID,
    decision: String,
    req: HitlDecisionRequest,
  ): HitlApprovalRequestDto {
    val request = findRequest(id, hospitalId)
    require(request.status == "PENDING") { "HITLOPS_REQUEST_NOT_PENDING" }
    val now = Instant.now()
    request.status = decision
    request.decidedBy = req.decidedBy
    request.decidedAt = now
    request.decisionReason = req.comment?.trim()?.ifEmpty { null }
    val saved = requestRepository.save(request)
    logAction(saved.id!!, decision, req.decidedBy, saved.decisionReason)
    publishEvent("hitlops.request_decided", saved, decision)
    return HitlApprovalRequestDto.from(saved)
  }

  @Transactional
  fun escalate(
    id: UUID,
    hospitalId: UUID,
    req: HitlEscalateRequest,
  ): HitlApprovalRequestDto {
    val request = findRequest(id, hospitalId)
    require(request.status == "PENDING") { "HITLOPS_REQUEST_NOT_PENDING" }
    val escalatedTo = req.escalatedTo ?: throw IllegalArgumentException("HITLOPS_ESCALATE_TARGET_REQUIRED")
    request.escalatedTo = escalatedTo
    request.escalatedAt = Instant.now()
    val saved = requestRepository.save(request)
    logAction(saved.id!!, "ESCALATED", req.actorId, req.comment?.trim()?.ifEmpty { null })
    publishEvent("hitlops.request_escalated", saved, "ESCALATED")
    return HitlApprovalRequestDto.from(saved)
  }

  @Transactional
  fun delegate(
    id: UUID,
    hospitalId: UUID,
    req: HitlDelegateRequest,
  ): HitlApprovalDelegationDto {
    val request = findRequest(id, hospitalId)
    val startsAt = req.startsAt ?: throw IllegalArgumentException("HITLOPS_DELEGATION_TIMES_INVALID")
    val endsAt = req.endsAt ?: throw IllegalArgumentException("HITLOPS_DELEGATION_TIMES_INVALID")
    require(endsAt.isAfter(startsAt)) { "HITLOPS_DELEGATION_TIMES_INVALID" }
    val saved =
      delegationRepository.save(
        HitlApprovalDelegation(
          hospitalId = hospitalId,
          delegatorUserId = req.delegatorUserId ?: request.requestedBy,
          delegateUserId = req.delegateUserId,
          roleCode =
            req.roleCode
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null },
          startsAt = startsAt,
          endsAt = endsAt,
          active = true,
        ),
      )
    logAction(request.id!!, "DELEGATED", req.delegatorUserId, req.roleCode)
    return HitlApprovalDelegationDto.from(saved)
  }

  @Transactional(readOnly = true)
  fun rules(hospitalId: UUID): List<HitlApprovalRuleDto> = ruleRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).map { HitlApprovalRuleDto.from(it) }

  @Transactional
  fun createRule(
    hospitalId: UUID,
    req: HitlCreateRuleRequest,
  ): HitlApprovalRuleDto {
    val domain =
      req.domain
        ?.trim()
        ?.lowercase()
        .orEmpty()
    require(domain.isNotEmpty() && domain.length <= 80) { "HITLOPS_DOMAIN_REQUIRED" }
    val ruleName = req.ruleName?.trim().orEmpty()
    require(ruleName.isNotEmpty() && ruleName.length <= 160) { "HITLOPS_RULE_NAME_INVALID" }
    val approverRole =
      req.approverRole
        ?.trim()
        ?.uppercase()
        .orEmpty()
    require(approverRole.isNotEmpty() && approverRole.length <= 80) { "HITLOPS_APPROVER_ROLE_REQUIRED" }
    val slaMinutes = req.slaMinutes ?: 60
    require(slaMinutes > 0) { "HITLOPS_RULE_SLA_INVALID" }
    val saved =
      ruleRepository.save(
        HitlApprovalRule(
          hospitalId = hospitalId,
          domain = domain,
          ruleName = ruleName,
          conditionSummary = req.conditionSummary?.trim()?.ifEmpty { null },
          approverRole = approverRole,
          escalationRole =
            req.escalationRole
              ?.trim()
              ?.uppercase()
              ?.ifEmpty { null },
          slaMinutes = slaMinutes,
          active = req.active ?: true,
        ),
      )
    return HitlApprovalRuleDto.from(saved)
  }

  @Transactional
  fun toggleRule(
    id: UUID,
    hospitalId: UUID,
  ): HitlApprovalRuleDto {
    val rule =
      ruleRepository.findByIdAndHospitalId(id, hospitalId)
        ?: throw IllegalArgumentException("HITLOPS_RULE_NOT_FOUND")
    rule.active = !rule.active
    return HitlApprovalRuleDto.from(ruleRepository.save(rule))
  }

  @Transactional(readOnly = true)
  fun delegations(hospitalId: UUID): List<HitlApprovalDelegationDto> =
    delegationRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).map { HitlApprovalDelegationDto.from(it) }

  @Transactional(readOnly = true)
  fun audit(
    hospitalId: UUID,
    requestId: UUID?,
  ): List<HitlActionLogDto> {
    if (requestId != null) {
      findRequest(requestId, hospitalId)
      return actionLogRepository.findByRequestIdOrderByOccurredAtDesc(requestId).map { HitlActionLogDto.from(it) }
    }
    val ids = requestRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId).mapNotNull { it.id }
    if (ids.isEmpty()) return emptyList()
    return actionLogRepository.findByRequestIdInOrderByOccurredAtDesc(ids).map { HitlActionLogDto.from(it) }
  }

  @Transactional(readOnly = true)
  fun summary(hospitalId: UUID): Map<String, Any?> {
    val requests = requestRepository.findByHospitalIdOrderByCreatedAtDesc(hospitalId)
    val now = Instant.now()
    return mapOf(
      "pending" to requests.count { it.status == "PENDING" },
      "approved" to requests.count { it.status == "APPROVED" },
      "rejected" to requests.count { it.status == "REJECTED" },
      "escalated" to requests.count { it.escalatedAt != null },
      "overdue" to requests.count { it.status == "PENDING" && it.dueAt != null && it.dueAt!!.isBefore(now) },
    )
  }

  private fun findRequest(
    id: UUID,
    hospitalId: UUID,
  ): HitlApprovalRequest =
    requestRepository.findByIdAndHospitalId(id, hospitalId)
      ?: throw IllegalArgumentException("HITLOPS_REQUEST_NOT_FOUND")

  private fun logAction(
    requestId: UUID,
    action: String,
    actorId: UUID?,
    comment: String?,
  ) {
    actionLogRepository.save(
      HitlApprovalActionLog(
        requestId = requestId,
        action = action,
        actorId = actorId,
        comment = comment,
        occurredAt = Instant.now(),
      ),
    )
  }

  private fun publishEvent(
    eventType: String,
    request: HitlApprovalRequest,
    action: String,
  ) {
    domainEventPublisher.publish(
      DomainEvent(
        eventId = UUID.randomUUID(),
        eventType = eventType,
        occurredAt = Instant.now(),
        source = "hitlops",
        entityType = "approval_request",
        entityId = request.id,
        hospitalId = request.hospitalId,
        payload =
          mapOf(
            "requestId" to request.id,
            "domain" to request.domain,
            "entityType" to request.entityType,
            "entityId" to request.entityId,
            "title" to request.title,
            "priority" to request.priority,
            "status" to request.status,
            "action" to action,
            "location" to "HITL_APPROVALS",
          ),
      ),
    )
  }
}
