package com.squamed.core.ecosystem.repository

import com.squamed.core.ecosystem.domain.AgentKnowledge
import com.squamed.core.ecosystem.domain.AgentMemory
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface AgentKnowledgeRepository : JpaRepository<AgentKnowledge, UUID> {
  fun findByAgentIdOrderByKnowledgeKeyAsc(agentId: UUID): List<AgentKnowledge>

  fun findByAgentIdAndKnowledgeKey(
    agentId: UUID,
    knowledgeKey: String,
  ): AgentKnowledge?

  fun countByAgentId(agentId: UUID): Long
}

interface AgentMemoryRepository : JpaRepository<AgentMemory, UUID> {
  fun findTop50ByAgentIdAndSessionKeyOrderByCreatedAtDesc(
    agentId: UUID,
    sessionKey: String,
  ): List<AgentMemory>

  fun findByAgentIdAndSessionKeyOrderByCreatedAtDesc(
    agentId: UUID,
    sessionKey: String,
  ): List<AgentMemory>
}
