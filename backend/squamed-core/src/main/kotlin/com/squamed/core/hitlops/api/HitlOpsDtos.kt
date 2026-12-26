package com.squamed.core.hitlops.api

import com.fasterxml.jackson.databind.JsonNode
import com.squamed.core.hitlops.domain.HitlApprovalActionLog
import com.squamed.core.hitlops.domain.HitlApprovalDelegation
import com.squamed.core.hitlops.domain.HitlApprovalRequest
import com.squamed.core.hitlops.domain.HitlApprovalRule
import com.squamed.core.hitlops.domain.HitlApprovalStep
import java.time.Instant
import java.util.UUID

data class HitlApprovalStepDto(
  val id: UUID?,
  val requestId: UUID,
  val stepOrder: Int,
  val reviewerRole: String?,
  val reviewerUserId: UUID?,
  val status: String,
  val decidedAt: Instant?,
  val comment: String?,
) {
  companion object {
    fun from(entity: HitlApprovalStep) =
      HitlApprovalStepDto(
        id = entity.id,
        requestId = entity.requestId,
        stepOrder = entity.stepOrder,
        reviewerRole = entity.reviewerRole,
        reviewerUserId = entity.reviewerUserId,
        status = entity.status,
        decidedAt = entity.decidedAt,
        comment = entity.comment,
      )
  }
}

data class HitlApprovalRequestDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val domain: String,
  val entityType: String,
  val entityId: UUID?,
  val title: String,
  val summary: String?,
  val payload: JsonNode?,
  val requestedBy: UUID?,
  val requestedAt: Instant?,
  val assigneeRole: String?,
  val assigneeUserId: UUID?,
  val priority: String,
  val status: String,
  val dueAt: Instant?,
  val decidedBy: UUID?,
  val decidedAt: Instant?,
  val decisionReason: String?,
  val escalatedTo: UUID?,
  val escalatedAt: Instant?,
  val slaMinutes: Int?,
  val steps: List<HitlApprovalStepDto> = emptyList(),
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(
      entity: HitlApprovalRequest,
      steps: List<HitlApprovalStep> = emptyList(),
    ) = HitlApprovalRequestDto(
      id = entity.id,
      hospitalId = entity.hospitalId,
      domain = entity.domain,
      entityType = entity.entityType,
      entityId = entity.entityId,
      title = entity.title,
      summary = entity.summary,
      payload = entity.payload,
      requestedBy = entity.requestedBy,
      requestedAt = entity.requestedAt,
      assigneeRole = entity.assigneeRole,
      assigneeUserId = entity.assigneeUserId,
      priority = entity.priority,
      status = entity.status,
      dueAt = entity.dueAt,
      decidedBy = entity.decidedBy,
      decidedAt = entity.decidedAt,
      decisionReason = entity.decisionReason,
      escalatedTo = entity.escalatedTo,
      escalatedAt = entity.escalatedAt,
      slaMinutes = entity.slaMinutes,
      steps = steps.map { HitlApprovalStepDto.from(it) },
      createdAt = entity.createdAt,
      updatedAt = entity.updatedAt,
    )
  }
}

data class HitlCreateRequest(
  val domain: String? = null,
  val entityType: String? = null,
  val entityId: UUID? = null,
  val title: String? = null,
  val summary: String? = null,
  val payload: JsonNode? = null,
  val requestedBy: UUID? = null,
  val assigneeRole: String? = null,
  val assigneeUserId: UUID? = null,
  val priority: String? = null,
  val slaMinutes: Int? = null,
)

data class HitlDecisionRequest(
  val comment: String? = null,
  val decidedBy: UUID? = null,
)

data class HitlEscalateRequest(
  val escalatedTo: UUID? = null,
  val comment: String? = null,
  val actorId: UUID? = null,
)

data class HitlDelegateRequest(
  val delegatorUserId: UUID? = null,
  val delegateUserId: UUID? = null,
  val roleCode: String? = null,
  val startsAt: Instant? = null,
  val endsAt: Instant? = null,
)

data class HitlApprovalRuleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val domain: String,
  val ruleName: String,
  val conditionSummary: String?,
  val approverRole: String,
  val escalationRole: String?,
  val slaMinutes: Int,
  val active: Boolean,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HitlApprovalRule) =
      HitlApprovalRuleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        domain = entity.domain,
        ruleName = entity.ruleName,
        conditionSummary = entity.conditionSummary,
        approverRole = entity.approverRole,
        escalationRole = entity.escalationRole,
        slaMinutes = entity.slaMinutes,
        active = entity.active,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HitlCreateRuleRequest(
  val domain: String? = null,
  val ruleName: String? = null,
  val conditionSummary: String? = null,
  val approverRole: String? = null,
  val escalationRole: String? = null,
  val slaMinutes: Int? = null,
  val active: Boolean? = null,
)

data class HitlApprovalDelegationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val delegatorUserId: UUID?,
  val delegateUserId: UUID?,
  val roleCode: String?,
  val startsAt: Instant?,
  val endsAt: Instant?,
  val active: Boolean,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HitlApprovalDelegation) =
      HitlApprovalDelegationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        delegatorUserId = entity.delegatorUserId,
        delegateUserId = entity.delegateUserId,
        roleCode = entity.roleCode,
        startsAt = entity.startsAt,
        endsAt = entity.endsAt,
        active = entity.active,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HitlActionLogDto(
  val id: UUID?,
  val requestId: UUID,
  val action: String,
  val actorId: UUID?,
  val comment: String?,
  val occurredAt: Instant?,
) {
  companion object {
    fun from(entity: HitlApprovalActionLog) =
      HitlActionLogDto(
        id = entity.id,
        requestId = entity.requestId,
        action = entity.action,
        actorId = entity.actorId,
        comment = entity.comment,
        occurredAt = entity.occurredAt,
      )
  }
}
