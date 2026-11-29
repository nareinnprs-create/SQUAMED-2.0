-- V125: marketplace search, version upgrade and country-module gating (chunk-08 section 08.03)
-- A listing may exist in several versions; an install records which one it runs, so an upgrade is a
-- deliberate act rather than a silent swap. A COUNTRY_MODULE listing declares its country and can
-- only be installed at a hospital in that country.
-- Rollback note: additive only - drop the two columns.

ALTER TABLE ecosystem.marketplace_listing
    ADD COLUMN IF NOT EXISTS country_code VARCHAR(10);

ALTER TABLE ecosystem.listing_install
    ADD COLUMN IF NOT EXISTS installed_version VARCHAR(20);
