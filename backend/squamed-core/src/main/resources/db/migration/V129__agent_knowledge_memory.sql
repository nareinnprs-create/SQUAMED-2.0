-- V129: agent knowledge and memory (chunk-08 section 08.02)
-- Knowledge is the grounded material an agent may use; memory is its per-conversation history. Both
-- are bounded on purpose: an agent that can grow either without limit is a storage and privacy
-- problem with a friendly name.
-- Rollback note: additive only - drop the two tables.

CREATE TABLE IF NOT EXISTS ecosystem.agent_knowledge (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    agent_id       UUID NOT NULL REFERENCES ecosystem.third_party_agent (id) ON DELETE CASCADE,
    knowledge_key  VARCHAR(120) NOT NULL,
    content        TEXT NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_agent_knowledge_key ON ecosystem.agent_knowledge (agent_id, knowledge_key);

CREATE TABLE IF NOT EXISTS ecosystem.agent_memory (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    agent_id     UUID NOT NULL REFERENCES ecosystem.third_party_agent (id) ON DELETE CASCADE,
    session_key  VARCHAR(120) NOT NULL,
    role         VARCHAR(20) NOT NULL,
    content      VARCHAR(4000) NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by   UUID,
    updated_by   UUID,
    version      BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_agent_memory_session ON ecosystem.agent_memory (agent_id, session_key, created_at DESC);
