package com.squamed.core.abacengine.domain

import com.squamed.core.common.domain.HospitalScopedEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "abac_policy", schema = "abacengine")
class AbacEnginePolicy(
  hospitalId: UUID,
  @Column(name = "policy_code", nullable = false, length = 80)
  var policyCode: String,
  @Column(name = "role_code", nullable = false, length = 80)
  var roleCode: String,
  @Column(name = "resource_type", nullable = false, length = 120)
  var resourceType: String,
  @Column(name = "department_scope", length = 120)
  var departmentScope: String? = null,
  @Column(name = "location_scope", length = 120)
  var locationScope: String? = null,
  @Column(name = "encounter_scope", length = 120)
  var encounterScope: String? = null,
  @Column(name = "action", nullable = false, length = 20)
  var action: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "scope_assignment", schema = "abacengine")
class AbacEngineScopeAssignment(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "role_code", length = 80)
  var roleCode: String? = null,
  @Column(name = "department", length = 120)
  var department: String? = null,
  @Column(name = "location", length = 120)
  var location: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "access_check_log", schema = "abacengine")
class AbacEngineAccessCheckLog(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "role_code", length = 80)
  var roleCode: String? = null,
  @Column(name = "resource_type", nullable = false, length = 120)
  var resourceType: String,
  @Column(name = "resource_id", length = 160)
  var resourceId: String? = null,
  @Column(name = "department", length = 120)
  var department: String? = null,
  @Column(name = "location", length = 120)
  var location: String? = null,
  @Column(name = "encounter_id")
  var encounterId: UUID? = null,
  @Column(name = "decision", nullable = false, length = 20)
  var decision: String,
  @Column(name = "reason", columnDefinition = "text")
  var reason: String? = null,
  @Column(name = "checked_at", nullable = false)
  var checkedAt: Instant = Instant.now(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "LOGGED",
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "break_glass_grant", schema = "abacengine")
class AbacEngineBreakGlassGrant(
  hospitalId: UUID,
  @Column(name = "user_id")
  var userId: UUID? = null,
  @Column(name = "patient_id")
  var patientId: UUID? = null,
  @Column(name = "reason", columnDefinition = "text")
  var reason: String? = null,
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "REQUESTED",
  @Column(name = "expires_at")
  var expiresAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "break_glass_review", schema = "abacengine")
class AbacEngineBreakGlassReview(
  hospitalId: UUID,
  @Column(name = "grant_id", nullable = false)
  var grantId: UUID,
  @Column(name = "reviewer_id")
  var reviewerId: UUID? = null,
  @Column(name = "outcome", length = 40)
  var outcome: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "reviewed_at")
  var reviewedAt: Instant? = null,
) : HospitalScopedEntity(hospitalId)

@Entity
@Table(name = "session_policy", schema = "abacengine")
class AbacEngineSessionPolicy(
  hospitalId: UUID,
  @Column(name = "role_code", nullable = false, length = 80)
  var roleCode: String,
  @Column(name = "max_idle_minutes", nullable = false)
  var maxIdleMinutes: Int = 30,
  @Column(name = "mfa_required", nullable = false)
  var mfaRequired: Boolean = false,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : HospitalScopedEntity(hospitalId)
