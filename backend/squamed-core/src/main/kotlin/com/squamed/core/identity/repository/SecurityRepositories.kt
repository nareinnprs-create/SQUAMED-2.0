package com.squamed.core.identity.repository

import com.squamed.core.identity.domain.IdentityBreakGlassAccess
import com.squamed.core.identity.domain.IdentitySecurityPolicy
import com.squamed.core.identity.domain.MfaRecoveryCode
import com.squamed.core.identity.domain.ScimGroup
import com.squamed.core.identity.domain.ScimProvisionLog
import com.squamed.core.identity.domain.ScimToken
import com.squamed.core.identity.domain.SsoConfig
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface SsoConfigRepository : JpaRepository<SsoConfig, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<SsoConfig>
}

interface ScimTokenRepository : JpaRepository<ScimToken, UUID> {
  fun findByTokenHash(tokenHash: String): ScimToken?

  fun findAllByOrderByCreatedAtDesc(): List<ScimToken>
}

interface ScimGroupRepository : JpaRepository<ScimGroup, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<ScimGroup>
}

interface ScimProvisionLogRepository : JpaRepository<ScimProvisionLog, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<ScimProvisionLog>
}

interface MfaRecoveryCodeRepository : JpaRepository<MfaRecoveryCode, UUID> {
  fun findByUserIdAndUsedAtIsNull(userId: UUID): List<MfaRecoveryCode>

  fun findByUserId(userId: UUID): List<MfaRecoveryCode>
}

interface IdentitySecurityPolicyRepository : JpaRepository<IdentitySecurityPolicy, UUID> {
  fun findAllByOrderByCreatedAtDesc(): List<IdentitySecurityPolicy>
}

interface IdentityBreakGlassAccessRepository : JpaRepository<IdentityBreakGlassAccess, UUID> {
  fun findAllByOrderByRequestedAtDesc(): List<IdentityBreakGlassAccess>
}
