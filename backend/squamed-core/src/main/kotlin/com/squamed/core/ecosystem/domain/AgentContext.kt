package com.squamed.core.ecosystem.domain

import com.squamed.core.common.domain.BaseEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.util.UUID

// 08.02: the grounded material an agent may use, keyed so a document can be replaced by name.
@Entity
@Table(name = "agent_knowledge", schema = "ecosystem")
class AgentKnowledge(
  @Column(name = "agent_id", nullable = false)
  var agentId: UUID,
  @Column(name = "knowledge_key", nullable = false, length = 120)
  var knowledgeKey: String,
  @Column(name = "content", nullable = false, columnDefinition = "TEXT")
  var content: String,
) : BaseEntity()

// 08.02: per-conversation history. Bounded to the last N turns by the service, not by trust.
@Entity
@Table(name = "agent_memory", schema = "ecosystem")
class AgentMemory(
  @Column(name = "agent_id", nullable = false)
  var agentId: UUID,
  @Column(name = "session_key", nullable = false, length = 120)
  var sessionKey: String,
  @Column(name = "role", nullable = false, length = 20)
  var role: String,
  @Column(name = "content", nullable = false, length = 4000)
  var content: String,
) : BaseEntity()
