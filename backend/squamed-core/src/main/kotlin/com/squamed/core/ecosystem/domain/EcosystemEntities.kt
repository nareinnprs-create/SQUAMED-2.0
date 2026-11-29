package com.squamed.core.ecosystem.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

// 08.01: an external developer. Platform-level, not hospital-scoped: the app decides which tenant
// its credentials may touch.
@Entity
@Table(name = "developer_account", schema = "ecosystem")
class DeveloperAccount(
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "email", nullable = false, length = 200)
  var email: String,
  @Column(name = "organization", length = 200)
  var organization: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : BaseEntity()

@Entity
@Table(name = "app_registration", schema = "ecosystem")
class AppRegistration(
  @Column(name = "developer_id", nullable = false)
  var developerId: UUID,
  @Column(name = "hospital_id")
  var hospitalId: UUID? = null,
  @Column(name = "name", nullable = false, length = 160)
  var name: String,
  @Column(name = "description", length = 400)
  var description: String? = null,
  @Column(name = "scopes", nullable = false, columnDefinition = "TEXT")
  var scopes: String,
  @Column(name = "redirect_uris", columnDefinition = "TEXT")
  var redirectUris: String? = null,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : BaseEntity()

@Entity
@Table(name = "api_credential", schema = "ecosystem")
class ApiCredential(
  @Column(name = "app_id", nullable = false)
  var appId: UUID,
  @Column(name = "key_prefix", nullable = false, length = 24)
  var keyPrefix: String,
  @Column(name = "secret_hash", nullable = false, length = 100)
  var secretHash: String,
  @Column(name = "scopes", nullable = false, columnDefinition = "TEXT")
  var scopes: String,
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
  @Column(name = "expires_at")
  var expiresAt: Instant? = null,
  @Column(name = "last_used_at")
  var lastUsedAt: Instant? = null,
  @Column(name = "revoked_at")
  var revokedAt: Instant? = null,
) : BaseEntity()
