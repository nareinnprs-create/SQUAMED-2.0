package com.squamed.core.credentialing.api

import com.squamed.core.credentialing.domain.CredentialingEnforcementLog
import com.squamed.core.credentialing.domain.CredentialingPolicy
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class CredentialingPolicyDto(
  val enforceScheduling: Boolean? = null,
  val enforcePrescribing: Boolean? = null,
  val enforceOtBooking: Boolean? = null,
  val strictMode: Boolean? = null,
  val graceDays: Int? = null,
)

data class CredentialingPolicyView(
  val id: UUID?,
  val hospitalId: UUID,
  val enforceScheduling: Boolean,
  val enforcePrescribing: Boolean,
  val enforceOtBooking: Boolean,
  val strictMode: Boolean,
  val graceDays: Int,
) {
  companion object {
    fun from(e: CredentialingPolicy) =
      CredentialingPolicyView(
        e.id,
        e.hospitalId,
        e.enforceScheduling,
        e.enforcePrescribing,
        e.enforceOtBooking,
        e.strictMode,
        e.graceDays,
      )
  }
}

data class CredentialingCheckView(
  val allowed: Boolean,
  val action: String,
  val subjectUserId: UUID?,
  val employeeId: UUID?,
  val reason: String,
  val privilegeId: UUID?,
  val credentialId: UUID?,
  val policyEnforced: Boolean,
  val evaluatedAt: Instant,
)

data class CredentialingAssertDto(
  val userId: UUID? = null,
  val action: String,
  val contextRef: String? = null,
)

data class CredentialingPrivilegeExtendDto(
  val expiresOn: LocalDate,
  val notes: String? = null,
)

data class CredentialingEnforcementLogView(
  val id: UUID?,
  val hospitalId: UUID,
  val actorUserId: UUID?,
  val subjectUserId: UUID?,
  val employeeId: UUID?,
  val action: String,
  val endpoint: String?,
  val allowed: Boolean,
  val reason: String,
  val privilegeId: UUID?,
  val credentialId: UUID?,
  val contextRef: String?,
  val occurredAt: Instant,
) {
  companion object {
    fun from(e: CredentialingEnforcementLog) =
      CredentialingEnforcementLogView(
        e.id,
        e.hospitalId,
        e.actorUserId,
        e.subjectUserId,
        e.employeeId,
        e.action,
        e.endpoint,
        e.allowed,
        e.reason,
        e.privilegeId,
        e.credentialId,
        e.contextRef,
        e.occurredAt,
      )
  }
}
