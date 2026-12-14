-- V161: H4.1/H4.2 group intelligence inputs.
-- The transfer optimiser and the benchmark board both need to know whether a hospital opted in to
-- sharing its numbers; without the flag, benchmarks stay empty rather than exposing a tenant.
-- Rollback note: additive only - drop hospital_config.hospital.benchmarks_opt_in.

ALTER TABLE hospital_config.hospital
    ADD COLUMN IF NOT EXISTS benchmarks_opt_in BOOLEAN NOT NULL DEFAULT FALSE;
