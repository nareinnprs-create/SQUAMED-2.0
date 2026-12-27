package com.squamed.core.abacengine.api

import com.squamed.core.abacengine.domain.AbacEngineAccessCheckLog
import com.squamed.core.abacengine.domain.AbacEngineBreakGlassGrant
import com.squamed.core.abacengine.domain.AbacEngineBreakGlassReview
import com.squamed.core.abacengine.domain.AbacEnginePolicy
import com.squamed.core.abacengine.domain.AbacEngineScopeAssignment
import com.squamed.core.abacengine.domain.AbacEngineSessionPolicy
import java.time.Instant
import java.util.UUID

data class AbacEnginePolicyDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val policyCode: String,
  val roleCode: String,
  val resourceType: String,
  val departmentScope: String?,
  val locationScope: String?,
  val encounterScope: String?,
  val action: String,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AbacEnginePolicy) =
      AbacEnginePolicyDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        policyCode = entity.policyCode,
        roleCode = entity.roleCode,
        resourceType = entity.resourceType,
        departmentScope = entity.departmentScope,
        locationScope = entity.locationScope,
        encounterScope = entity.encounterScope,
        action = entity.action,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AbacEnginePolicyRequest(
  val policyCode: String? = null,
  val roleCode: String? = null,
  val resourceType: String? = null,
  val departmentScope: String? = null,
  val locationScope: String? = null,
  val encounterScope: String? = null,
  val action: String? = null,
  val status: String? = null,
)

data class AbacEnginePolicyStatusRequest(
  val status: String? = null,
)

data class AbacEngineScopeAssignmentDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val roleCode: String?,
  val department: String?,
  val location: String?,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AbacEngineScopeAssignment) =
      AbacEngineScopeAssignmentDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        roleCode = entity.roleCode,
        department = entity.department,
        location = entity.location,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AbacEngineScopeAssignmentRequest(
  val userId: UUID? = null,
  val roleCode: String? = null,
  val department: String? = null,
  val location: String? = null,
)

data class AbacEngineScopeAssignmentStatusRequest(
  val status: String? = null,
)

data class AbacEngineAccessCheckDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val roleCode: String?,
  val resourceType: String,
  val resourceId: String?,
  val department: String?,
  val location: String?,
  val encounterId: UUID?,
  val decision: String,
  val reason: String?,
  val checkedAt: Instant?,
  val status: String,
) {
  companion object {
    fun from(entity: AbacEngineAccessCheckLog) =
      AbacEngineAccessCheckDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        roleCode = entity.roleCode,
        resourceType = entity.resourceType,
        resourceId = entity.resourceId,
        department = entity.department,
        location = entity.location,
        encounterId = entity.encounterId,
        decision = entity.decision,
        reason = entity.reason,
        checkedAt = entity.checkedAt,
        status = entity.status,
      )
  }
}

data class AbacEngineEvaluateRequest(
  val userId: UUID? = null,
  val roleCode: String? = null,
  val resourceType: String? = null,
  val resourceId: String? = null,
  val department: String? = null,
  val location: String? = null,
  val encounterId: UUID? = null,
)

data class AbacEngineBreakGlassGrantDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val userId: UUID?,
  val patientId: UUID?,
  val reason: String?,
  val approvedBy: UUID?,
  val status: String,
  val expiresAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AbacEngineBreakGlassGrant) =
      AbacEngineBreakGlassGrantDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        userId = entity.userId,
        patientId = entity.patientId,
        reason = entity.reason,
        approvedBy = entity.approvedBy,
        status = entity.status,
        expiresAt = entity.expiresAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AbacEngineBreakGlassRequest(
  val userId: UUID? = null,
  val patientId: UUID? = null,
  val reason: String? = null,
)

data class AbacEngineBreakGlassStatusRequest(
  val status: String? = null,
  val approvedBy: UUID? = null,
  val reason: String? = null,
)

data class AbacEngineBreakGlassReviewDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val grantId: UUID,
  val reviewerId: UUID?,
  val outcome: String?,
  val status: String,
  val reviewedAt: Instant?,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AbacEngineBreakGlassReview) =
      AbacEngineBreakGlassReviewDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        grantId = entity.grantId,
        reviewerId = entity.reviewerId,
        outcome = entity.outcome,
        status = entity.status,
        reviewedAt = entity.reviewedAt,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AbacEngineBreakGlassReviewRequest(
  val grantId: UUID? = null,
  val reviewerId: UUID? = null,
  val outcome: String? = null,
)

data class AbacEngineBreakGlassReviewStatusRequest(
  val status: String? = null,
  val outcome: String? = null,
  val reviewerId: UUID? = null,
)

data class AbacEngineSessionPolicyDto(
  val id: UUID?,
  val hospitalId: UUID?,
  val roleCode: String,
  val maxIdleMinutes: Int,
  val mfaRequired: Boolean,
  val status: String,
  val createdAt: Instant?,
  val updatedAt: Instant?,
) {
  companion object {
    fun from(entity: AbacEngineSessionPolicy) =
      AbacEngineSessionPolicyDto(
        id = entity.id,
        hospitalId = entity.hospitalId,
        roleCode = entity.roleCode,
        maxIdleMinutes = entity.maxIdleMinutes,
        mfaRequired = entity.mfaRequired,
        status = entity.status,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt,
      )
  }
}

data class AbacEngineSessionPolicyRequest(
  val roleCode: String? = null,
  val maxIdleMinutes: Int? = null,
  val mfaRequired: Boolean? = null,
)

data class AbacEngineSessionPolicyStatusRequest(
  val status: String? = null,
)
