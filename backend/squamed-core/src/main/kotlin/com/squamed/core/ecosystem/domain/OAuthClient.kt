package com.squamed.core.ecosystem.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.util.UUID

// 08.01: the credential pair a backend uses to mint short-lived tokens instead of holding a key.
@Entity
@Table(name = "oauth_client", schema = "ecosystem")
class OAuthClient(
  @Column(name = "app_id", nullable = false)
  var appId: UUID,
  @Column(name = "client_id", nullable = false, length = 60)
  var clientId: String,
  @Column(name = "client_secret_hash", nullable = false, length = 100)
  var clientSecretHash: String,
  @Column(name = "redirect_uris", columnDefinition = "TEXT")
  var redirectUris: String? = null,
  @Column(name = "grant_types", nullable = false, length = 120)
  var grantTypes: String = "client_credentials",
  @Column(name = "status", nullable = false, length = 20)
  var status: String = "ACTIVE",
) : BaseEntity()

// 08.01: a single-use authorization code. Only its SHA-256 is stored: the code is 256 bits of random
// and lives five minutes, so a slow hash buys nothing and would make lookup a table scan.
@Entity
@Table(name = "oauth_code", schema = "ecosystem")
class OAuthCode(
  @Column(name = "client_id", nullable = false)
  var clientId: UUID,
  @Column(name = "app_id", nullable = false)
  var appId: UUID,
  @Column(name = "user_id", nullable = false)
  var userId: UUID,
  @Column(name = "code_hash", nullable = false, length = 64)
  var codeHash: String,
  @Column(name = "redirect_uri", nullable = false, columnDefinition = "TEXT")
  var redirectUri: String,
  @Column(name = "scopes", nullable = false, columnDefinition = "TEXT")
  var scopes: String,
  @Column(name = "expires_at", nullable = false)
  var expiresAt: java.time.Instant,
  @Column(name = "used_at")
  var usedAt: java.time.Instant? = null,
) : BaseEntity()
