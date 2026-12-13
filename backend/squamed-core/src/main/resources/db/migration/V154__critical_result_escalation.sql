-- V154: H2.4 timed critical-result escalation.
-- The SLA level is computed on read; this column records the level already escalated so the job
-- pushes each step exactly once (open -> dept head -> CMO).
-- Rollback note: additive only - drop laboratory.critical_result.escalated_level.

ALTER TABLE laboratory.critical_result
    ADD COLUMN IF NOT EXISTS escalated_level INTEGER NOT NULL DEFAULT 0;
