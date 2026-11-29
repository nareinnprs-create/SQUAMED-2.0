package com.squamed.core.ecosystem.service

import com.squamed.core.ecosystem.domain.AgentKnowledge
import com.squamed.core.ecosystem.domain.AgentMemory
import com.squamed.core.ecosystem.repository.AgentKnowledgeRepository
import com.squamed.core.ecosystem.repository.AgentMemoryRepository
import com.squamed.core.ecosystem.repository.ThirdPartyAgentRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

data class KnowledgeView(
  val key: String,
  val content: String,
)

data class MemoryView(
  val role: String,
  val content: String,
  val at: Instant?,
)

/**
 * 08.02: knowledge and memory for a third-party agent. Both are bounded on purpose - an agent that
 * can grow either without limit is a storage and privacy problem with a friendly name.
 */
@Service
class AgentContextService(
  private val agentRepository: ThirdPartyAgentRepository,
  private val knowledgeRepository: AgentKnowledgeRepository,
  private val memoryRepository: AgentMemoryRepository,
) {
  companion object {
    private const val MAX_KNOWLEDGE_ENTRIES = 200
    private const val MAX_KNOWLEDGE_BYTES = 20_000
    private const val MAX_MEMORY_TURNS = 50
    private val ROLES = setOf("user", "assistant", "system")
  }

  fun knowledge(agentId: UUID): List<KnowledgeView> =
    knowledgeRepository.findByAgentIdOrderByKnowledgeKeyAsc(agentId).map {
      KnowledgeView(it.knowledgeKey, it.content)
    }

  @Transactional
  fun putKnowledge(
    agentId: UUID,
    key: String,
    content: String,
    actorId: UUID?,
  ): KnowledgeView {
    val agent = agentRepository.findById(agentId).orElseThrow { IllegalArgumentException("AGENT_NOT_FOUND") }
    require(agent.status == "ACTIVE") { "AGENT_NOT_ACTIVE" }
    require(key.isNotBlank()) { "AGENT_KNOWLEDGE_KEY_REQUIRED" }
    require(content.isNotBlank()) { "AGENT_KNOWLEDGE_CONTENT_REQUIRED" }
    require(content.length <= MAX_KNOWLEDGE_BYTES) { "AGENT_KNOWLEDGE_TOO_LARGE" }
    val existing = knowledgeRepository.findByAgentIdAndKnowledgeKey(agentId, key)
    if (existing == null) {
      require(knowledgeRepository.countByAgentId(agentId) < MAX_KNOWLEDGE_ENTRIES) { "AGENT_KNOWLEDGE_LIMIT_REACHED" }
    }
    val entry = existing ?: AgentKnowledge(agentId = agentId, knowledgeKey = key, content = content).also { it.createdBy = actorId }
    entry.content = content
    entry.updatedBy = actorId
    knowledgeRepository.save(entry)
    return KnowledgeView(key, content)
  }

  fun memory(
    agentCode: String,
    sessionKey: String,
  ): List<MemoryView> {
    val agent = agentRepository.findByCode(agentCode) ?: throw IllegalArgumentException("AGENT_NOT_FOUND")
    return memoryRepository
      .findTop50ByAgentIdAndSessionKeyOrderByCreatedAtDesc(agent.id!!, sessionKey)
      .sortedBy { it.createdAt }
      .map { MemoryView(it.role, it.content, it.createdAt) }
  }

  @Transactional
  fun appendMemory(
    agentCode: String,
    sessionKey: String,
    role: String,
    content: String,
    actorId: UUID?,
  ): MemoryView {
    val agent = agentRepository.findByCode(agentCode) ?: throw IllegalArgumentException("AGENT_NOT_FOUND")
    require(agent.status == "ACTIVE") { "AGENT_NOT_ACTIVE" }
    val normalisedRole = role.lowercase()
    require(normalisedRole in ROLES) { "AGENT_MEMORY_ROLE_INVALID" }
    require(sessionKey.isNotBlank()) { "AGENT_MEMORY_SESSION_REQUIRED" }
    require(content.isNotBlank() && content.length <= 4000) { "AGENT_MEMORY_CONTENT_INVALID" }
    val saved =
      memoryRepository.save(
        AgentMemory(agentId = agent.id!!, sessionKey = sessionKey, role = normalisedRole, content = content).also {
          it.createdBy = actorId
        },
      )
    // Keep the window bounded: drop everything older than the newest MAX_MEMORY_TURNS for this session.
    val all = memoryRepository.findByAgentIdAndSessionKeyOrderByCreatedAtDesc(agent.id!!, sessionKey)
    all.drop(MAX_MEMORY_TURNS).forEach { memoryRepository.delete(it) }
    return MemoryView(saved.role, saved.content, saved.createdAt)
  }
}
