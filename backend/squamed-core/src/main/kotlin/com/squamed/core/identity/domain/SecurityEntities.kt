package com.squamed.core.identity.domain

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.JsonNodeFactory
import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "sso_config", schema = "identity")
class SsoConfig(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "code", nullable = false, length = 80)
  var code: String,
  @Column(name = "name", nullable = false, length = 200)
  var name: String,
  @Column(name = "provider_type", nullable = false, length = 20)
  var providerType: String,
  @Column(name = "enabled", nullable = false)
  var enabled: Boolean = true,
  @Column(name = "mode", nullable = false, length = 20)
  var mode: String = "SANDBOX",
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "config", columnDefinition = "jsonb", nullable = false)
  var config: JsonNode = JsonNodeFactory.instance.objectNode(),
  @Column(name = "default_role", length = 100)
  var defaultRole: String? = null,
  @Column(name = "last_tested_at")
  var lastTestedAt: Instant? = null,
  @Column(name = "last_test_ok")
  var lastTestOk: Boolean? = null,
  @Column(name = "last_test_detail")
  var lastTestDetail: String? = null,
) : BaseEntity()

@Entity
@Table(name = "scim_token", schema = "identity")
class ScimToken(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "token_prefix", nullable = false, length = 40)
  var tokenPrefix: String,
  @Column(name = "token_hash", nullable = false, length = 128)
  var tokenHash: String,
  @Column(name = "default_role", length = 100)
  var defaultRole: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "last_used_at")
  var lastUsedAt: Instant? = null,
  @Column(name = "expires_at")
  var expiresAt: Instant? = null,
  @Column(name = "revoked_at")
  var revokedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "scim_group", schema = "identity")
class ScimGroup(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "external_id", length = 200)
  var externalId: String? = null,
  @Column(name = "display_name", nullable = false, length = 200)
  var displayName: String,
  @Column(name = "role_name", nullable = false, length = 100)
  var roleName: String,
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "members", columnDefinition = "jsonb", nullable = false)
  var members: JsonNode = JsonNodeFactory.instance.arrayNode(),
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : BaseEntity()

@Entity
@Table(name = "scim_provision_log", schema = "identity")
class ScimProvisionLog(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "action", nullable = false, length = 40)
  var action: String,
  @Column(name = "resource_type", nullable = false, length = 40)
  var resourceType: String,
  @Column(name = "external_id", length = 200)
  var externalId: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "OK",
  @Column(name = "detail")
  var detail: String? = null,
) : BaseEntity()

@Entity
@Table(name = "mfa_recovery_code", schema = "identity")
class MfaRecoveryCode(
  @Column(name = "user_id", nullable = false)
  var userId: UUID,
  @Column(name = "code_hash", nullable = false, length = 128)
  var codeHash: String,
  @Column(name = "used_at")
  var usedAt: Instant? = null,
) : BaseEntity()

@Entity
@Table(name = "security_policy", schema = "identity")
class IdentitySecurityPolicy(
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "mfa_required_all", nullable = false)
  var mfaRequiredAll: Boolean = false,
  @Column(name = "mfa_required_roles", nullable = false)
  var mfaRequiredRoles: String = "",
  @Column(name = "session_idle_minutes", nullable = false)
  var sessionIdleMinutes: Int = 480,
  @Column(name = "max_active_sessions", nullable = false)
  var maxActiveSessions: Int = 10,
  @Column(name = "break_glass_max_minutes", nullable = false)
  var breakGlassMaxMinutes: Int = 120,
  @Column(name = "notes")
  var notes: String? = null,
) : BaseEntity()

@Entity
@Table(name = "break_glass_access", schema = "identity")
class IdentityBreakGlassAccess(
  @Column(name = "hospital_id", nullable = false)
  var hospitalId: UUID,
  @Column(name = "user_id", nullable = false)
  var userId: UUID,
  @Column(name = "reason", nullable = false)
  var reason: String,
  @Column(name = "scope", nullable = false, length = 400)
  var scope: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "PENDING",
  @Column(name = "requested_at", nullable = false)
  var requestedAt: Instant = Instant.now(),
  @Column(name = "approved_by")
  var approvedBy: UUID? = null,
  @Column(name = "approved_at")
  var approvedAt: Instant? = null,
  @Column(name = "expires_at", nullable = false)
  var expiresAt: Instant,
  @Column(name = "revoked_at")
  var revokedAt: Instant? = null,
  @Column(name = "session_id")
  var sessionId: UUID? = null,
  @Column(name = "redeemed_at")
  var redeemedAt: Instant? = null,
  @Column(name = "decision_note")
  var decisionNote: String? = null,
) : BaseEntity()
