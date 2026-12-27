package com.squamed.core.consentengine.api

import com.squamed.core.consentengine.domain.ConsentEngineAccessDecision
import com.squamed.core.consentengine.domain.ConsentEngineBreachAction
import com.squamed.core.consentengine.domain.ConsentEngineBreachWorkflow
import com.squamed.core.consentengine.domain.ConsentEngineEvidenceCheck
import com.squamed.core.consentengine.domain.ConsentEngineFieldRedactionRule
import com.squamed.core.consentengine.domain.ConsentEnginePurposePolicy
import java.time.Instant
import java.util.UUID

data class ConsentEnginePurposePolicyDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val purposeCode: String,
  val name: String,
  val consentRequired: Boolean,
  val allowedRoles: String?,
  val retentionDays: Int?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConsentEnginePurposePolicy) =
      ConsentEnginePurposePolicyDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        purposeCode = entity.purposeCode,
        name = entity.name,
        consentRequired = entity.consentRequired,
        allowedRoles = entity.allowedRoles,
        retentionDays = entity.retentionDays,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConsentEnginePurposePolicyRequest(
  val purposeCode: String? = null,
  val name: String? = null,
  val consentRequired: Boolean? = null,
  val allowedRoles: String? = null,
  val retentionDays: Int? = null,
  val status: String? = null,
)

data class ConsentEngineAccessDecisionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val patientId: UUID?,
  val actorId: UUID?,
  val purposeCode: String,
  val resourceType: String,
  val decision: String,
  val reason: String?,
  val status: String,
  val decidedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConsentEngineAccessDecision) =
      ConsentEngineAccessDecisionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        patientId = entity.patientId,
        actorId = entity.actorId,
        purposeCode = entity.purposeCode,
        resourceType = entity.resourceType,
        decision = entity.decision,
        reason = entity.reason,
        status = entity.status,
        decidedAt = entity.decidedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConsentEngineAccessDecisionRequest(
  val patientId: UUID? = null,
  val actorId: UUID? = null,
  val purposeCode: String? = null,
  val resourceType: String? = null,
  val decision: String? = null,
  val reason: String? = null,
)

data class ConsentEngineEvaluateRequest(
  val patientId: UUID? = null,
  val actorId: UUID? = null,
  val purposeCode: String? = null,
  val resourceType: String? = null,
  val hasConsent: Boolean = false,
  val roleCode: String? = null,
)

data class ConsentEngineEvaluateResultDto(
  val decision: String,
  val reason: String?,
  val decisionId: UUID?,
  val purposeCode: String,
)

data class ConsentEngineRedactionRuleDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val purposeCode: String,
  val fieldPattern: String,
  val action: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConsentEngineFieldRedactionRule) =
      ConsentEngineRedactionRuleDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        purposeCode = entity.purposeCode,
        fieldPattern = entity.fieldPattern,
        action = entity.action,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConsentEngineRedactionRuleRequest(
  val purposeCode: String? = null,
  val fieldPattern: String? = null,
  val action: String? = null,
  val status: String? = null,
)

data class ConsentEngineEvidenceCheckDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val consentRef: String,
  val evidenceType: String,
  val result: String,
  val status: String,
  val checkedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConsentEngineEvidenceCheck) =
      ConsentEngineEvidenceCheckDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        consentRef = entity.consentRef,
        evidenceType = entity.evidenceType,
        result = entity.result,
        status = entity.status,
        checkedAt = entity.checkedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConsentEngineEvidenceCheckRequest(
  val consentRef: String? = null,
  val evidenceType: String? = null,
  val result: String? = null,
)

data class ConsentEngineBreachDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val incidentRef: String,
  val severity: String,
  val authorityNotified: Boolean,
  val status: String,
  val openedAt: Instant?,
  val closedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConsentEngineBreachWorkflow) =
      ConsentEngineBreachDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        incidentRef = entity.incidentRef,
        severity = entity.severity,
        authorityNotified = entity.authorityNotified,
        status = entity.status,
        openedAt = entity.openedAt,
        closedAt = entity.closedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConsentEngineBreachRequest(
  val incidentRef: String? = null,
  val severity: String? = null,
  val authorityNotified: Boolean? = null,
  val status: String? = null,
)

data class ConsentEngineBreachActionDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val breachId: UUID?,
  val actionType: String,
  val notes: String?,
  val status: String,
  val completedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: ConsentEngineBreachAction) =
      ConsentEngineBreachActionDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        breachId = entity.breachId,
        actionType = entity.actionType,
        notes = entity.notes,
        status = entity.status,
        completedAt = entity.completedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class ConsentEngineBreachActionRequest(
  val breachId: UUID? = null,
  val actionType: String? = null,
  val notes: String? = null,
  val status: String? = null,
)

data class ConsentEngineStatusRequest(
  val status: String? = null,
)
