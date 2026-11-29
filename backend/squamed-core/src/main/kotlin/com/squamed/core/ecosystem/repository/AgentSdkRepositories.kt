package com.squamed.core.ecosystem.repository

import com.squamed.core.ecosystem.domain.AgentInvocation
import com.squamed.core.ecosystem.domain.ThirdPartyAgent
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ThirdPartyAgentRepository : JpaRepository<ThirdPartyAgent, UUID> {
  fun findByAppIdAndCode(
    appId: UUID,
    code: String,
  ): ThirdPartyAgent?

  fun findByCode(code: String): ThirdPartyAgent?

  fun findByAppIdOrderByCreatedAtDesc(appId: UUID): List<ThirdPartyAgent>

  fun findAllByOrderByCreatedAtDesc(): List<ThirdPartyAgent>
}

interface AgentInvocationRepository : JpaRepository<AgentInvocation, UUID> {
  fun findByAgentIdOrderByCreatedAtDesc(agentId: UUID): List<AgentInvocation>
}
