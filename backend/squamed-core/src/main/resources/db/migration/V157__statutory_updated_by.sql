-- V157: the statutory tables inherit BaseEntity, which maps updated_by as well as created_by.
-- ddl-auto=validate refuses to boot without it, so this is the column that keeps the module honest.
-- Rollback note: additive only - drop the five updated_by columns.

ALTER TABLE statutory.mlc_case ADD COLUMN IF NOT EXISTS updated_by UUID;
ALTER TABLE statutory.birth_register ADD COLUMN IF NOT EXISTS updated_by UUID;
ALTER TABLE statutory.death_register ADD COLUMN IF NOT EXISTS updated_by UUID;
ALTER TABLE statutory.bmw_log ADD COLUMN IF NOT EXISTS updated_by UUID;
ALTER TABLE statutory.idsp_notification ADD COLUMN IF NOT EXISTS updated_by UUID;
