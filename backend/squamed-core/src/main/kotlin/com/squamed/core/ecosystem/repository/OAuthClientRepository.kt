package com.squamed.core.ecosystem.repository

import com.squamed.core.ecosystem.domain.OAuthClient
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface OAuthClientRepository : JpaRepository<OAuthClient, UUID> {
  fun findByClientId(clientId: String): OAuthClient?

  fun findByAppIdOrderByCreatedAtDesc(appId: UUID): List<OAuthClient>
}
