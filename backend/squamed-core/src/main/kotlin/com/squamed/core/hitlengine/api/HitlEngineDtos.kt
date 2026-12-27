package com.squamed.core.hitlengine.api

import com.squamed.core.hitlengine.domain.HitlEngineDelegationRule
import com.squamed.core.hitlengine.domain.HitlEngineRoutingAudit
import com.squamed.core.hitlengine.domain.HitlEngineRoutingRequest
import com.squamed.core.hitlengine.domain.HitlEngineRoutingRule
import com.squamed.core.hitlengine.domain.HitlEngineRoutingStep
import com.squamed.core.hitlengine.domain.HitlEngineSlaBreach
import java.time.Instant
import java.util.UUID

data class HitlEngineRuleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ruleCode: String,
  val domain: String,
  val triggerAction: String?,
  val approverRole: String,
  val escalationRole: String?,
  val slaMinutes: Int,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HitlEngineRoutingRule) =
      HitlEngineRuleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        ruleCode = entity.ruleCode,
        domain = entity.domain,
        triggerAction = entity.triggerAction,
        approverRole = entity.approverRole,
        escalationRole = entity.escalationRole,
        slaMinutes = entity.slaMinutes,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HitlEngineRuleRequest(
  val ruleCode: String? = null,
  val domain: String? = null,
  val triggerAction: String? = null,
  val approverRole: String? = null,
  val escalationRole: String? = null,
  val slaMinutes: Int? = null,
  val status: String? = null,
)

data class HitlEngineStatusRequest(
  val status: String? = null,
  val comment: String? = null,
  val escalatedToRole: String? = null,
)

data class HitlEngineRequestDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val ruleId: UUID?,
  val domain: String,
  val entityRef: String,
  val title: String,
  val status: String,
  val assignedRole: String?,
  val assignedUser: UUID?,
  val dueAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HitlEngineRoutingRequest) =
      HitlEngineRequestDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        ruleId = entity.ruleId,
        domain = entity.domain,
        entityRef = entity.entityRef,
        title = entity.title,
        status = entity.status,
        assignedRole = entity.assignedRole,
        assignedUser = entity.assignedUser,
        dueAt = entity.dueAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HitlEngineRequestCreateRequest(
  val ruleId: UUID? = null,
  val domain: String? = null,
  val entityRef: String? = null,
  val title: String? = null,
  val assignedRole: String? = null,
  val assignedUser: UUID? = null,
  val dueAt: Instant? = null,
)

data class HitlEngineStepDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val requestId: UUID?,
  val stepOrder: Int,
  val approverRole: String?,
  val approverUser: UUID?,
  val status: String,
  val decidedAt: Instant?,
  val comment: String?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HitlEngineRoutingStep) =
      HitlEngineStepDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        requestId = entity.requestId,
        stepOrder = entity.stepOrder,
        approverRole = entity.approverRole,
        approverUser = entity.approverUser,
        status = entity.status,
        decidedAt = entity.decidedAt,
        comment = entity.comment,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HitlEngineStepCreateRequest(
  val requestId: UUID? = null,
  val stepOrder: Int? = null,
  val approverRole: String? = null,
  val approverUser: UUID? = null,
)

data class HitlEngineDelegationDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val delegatorRole: String,
  val delegateRole: String,
  val domain: String?,
  val startsAt: Instant,
  val endsAt: Instant,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HitlEngineDelegationRule) =
      HitlEngineDelegationDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        delegatorRole = entity.delegatorRole,
        delegateRole = entity.delegateRole,
        domain = entity.domain,
        startsAt = entity.startsAt,
        endsAt = entity.endsAt,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HitlEngineDelegationCreateRequest(
  val delegatorRole: String? = null,
  val delegateRole: String? = null,
  val domain: String? = null,
  val startsAt: Instant? = null,
  val endsAt: Instant? = null,
)

data class HitlEngineBreachDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val requestId: UUID?,
  val breachedAt: Instant,
  val escalatedToRole: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: HitlEngineSlaBreach) =
      HitlEngineBreachDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        requestId = entity.requestId,
        breachedAt = entity.breachedAt,
        escalatedToRole = entity.escalatedToRole,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class HitlEngineBreachCreateRequest(
  val requestId: UUID? = null,
  val breachedAt: Instant? = null,
  val escalatedToRole: String? = null,
)

data class HitlEngineAuditDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val requestId: UUID?,
  val action: String,
  val actorId: UUID?,
  val notes: String?,
  val occurredAt: Instant,
  val createdAt: Instant?,
) {
  companion object {
    fun from(entity: HitlEngineRoutingAudit) =
      HitlEngineAuditDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        requestId = entity.requestId,
        action = entity.action,
        actorId = entity.actorId,
        notes = entity.notes,
        occurredAt = entity.occurredAt,
        createdAt = entity.createdAt,
      )
  }
}
