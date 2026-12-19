package com.squamed.core.credentialing.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "policy", schema = "credentialing")
class CredentialingPolicy(
  @Column(name = "hospital_id", nullable = false, unique = true)
  var hospitalId: UUID,
  @Column(name = "enforce_scheduling", nullable = false)
  var enforceScheduling: Boolean = true,
  @Column(name = "enforce_prescribing", nullable = false)
  var enforcePrescribing: Boolean = true,
  @Column(name = "enforce_ot_booking", nullable = false)
  var enforceOtBooking: Boolean = true,
  @Column(name = "strict_mode", nullable = false)
  var strictMode: Boolean = false,
  @Column(name = "grace_days", nullable = false)
  var graceDays: Int = 0,
) : BaseEntity()

@Entity
@Table(name = "enforcement_log", schema = "credentialing")
class CredentialingEnforcementLog(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "actor_user_id")
  var actorUserId: UUID? = null,
  @Column(name = "subject_user_id")
  var subjectUserId: UUID? = null,
  @Column(name = "employee_id")
  var employeeId: UUID? = null,
  @Column(name = "action", nullable = false, length = 40)
  var action: String,
  @Column(name = "endpoint", length = 240)
  var endpoint: String? = null,
  @Column(name = "allowed", nullable = false)
  var allowed: Boolean,
  @Column(name = "reason", nullable = false, length = 120)
  var reason: String,
  @Column(name = "privilege_id")
  var privilegeId: UUID? = null,
  @Column(name = "credential_id")
  var credentialId: UUID? = null,
  @Column(name = "context_ref", length = 200)
  var contextRef: String? = null,
  @Column(name = "occurred_at", nullable = false)
  var occurredAt: Instant = Instant.now(),
) : BaseEntity()
