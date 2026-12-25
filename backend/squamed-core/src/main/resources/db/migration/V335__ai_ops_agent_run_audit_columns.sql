-- V335: align aiops.ops_agent_run with BaseEntity audit columns.
ALTER TABLE aiops.ops_agent_run
    ADD COLUMN IF NOT EXISTS created_by UUID,
    ADD COLUMN IF NOT EXISTS updated_by UUID;
