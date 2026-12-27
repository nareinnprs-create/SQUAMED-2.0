-- V438: Cross-Entity Global Search Engine
-- Unified search index across patients, doctors, items, orders, claims, drugs and beds,
-- with query logging, saved searches, synonyms, freshness checks and suggestions.
CREATE SCHEMA IF NOT EXISTS searchengine;

CREATE TABLE IF NOT EXISTS searchengine.search_index (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id) ON DELETE CASCADE,
    entity_type VARCHAR(20) NOT NULL CHECK (entity_type IN ('PATIENT', 'DOCTOR', 'ITEM', 'ORDER', 'CLAIM', 'DRUG', 'BED')),
    entity_ref VARCHAR(160) NOT NULL,
    title VARCHAR(240) NOT NULL,
    subtitle VARCHAR(300),
    search_text TEXT,
    route_path VARCHAR(300),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    indexed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_searchengine_index_hospital_type
    ON searchengine.search_index (hospital_id, entity_type, status);
CREATE INDEX IF NOT EXISTS idx_searchengine_index_hospital_ref
    ON searchengine.search_index (hospital_id, entity_ref);

CREATE TABLE IF NOT EXISTS searchengine.search_query_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id) ON DELETE CASCADE,
    user_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    query_text VARCHAR(240) NOT NULL,
    entity_type VARCHAR(20) CHECK (entity_type IS NULL OR entity_type IN ('PATIENT', 'DOCTOR', 'ITEM', 'ORDER', 'CLAIM', 'DRUG', 'BED')),
    result_count INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'SEARCHED' CHECK (status IN ('SEARCHED')),
    searched_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_searchengine_query_log_hospital
    ON searchengine.search_query_log (hospital_id, searched_at DESC);
CREATE INDEX IF NOT EXISTS idx_searchengine_query_log_type
    ON searchengine.search_query_log (hospital_id, entity_type);

CREATE TABLE IF NOT EXISTS searchengine.saved_search (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id) ON DELETE CASCADE,
    user_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    name VARCHAR(160) NOT NULL,
    query_text VARCHAR(240) NOT NULL,
    entity_type VARCHAR(20) CHECK (entity_type IS NULL OR entity_type IN ('PATIENT', 'DOCTOR', 'ITEM', 'ORDER', 'CLAIM', 'DRUG', 'BED')),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_searchengine_saved_search_hospital
    ON searchengine.saved_search (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_searchengine_saved_search_user
    ON searchengine.saved_search (hospital_id, user_id);

CREATE TABLE IF NOT EXISTS searchengine.search_synonym (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id) ON DELETE CASCADE,
    term VARCHAR(120) NOT NULL,
    synonym VARCHAR(120) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_searchengine_synonym_hospital
    ON searchengine.search_synonym (hospital_id, term, status);

CREATE TABLE IF NOT EXISTS searchengine.search_freshness_check (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id) ON DELETE CASCADE,
    entity_type VARCHAR(20) NOT NULL CHECK (entity_type IN ('PATIENT', 'DOCTOR', 'ITEM', 'ORDER', 'CLAIM', 'DRUG', 'BED')),
    stale_count INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'FRESH' CHECK (status IN ('FRESH', 'STALE')),
    checked_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_searchengine_freshness_hospital
    ON searchengine.search_freshness_check (hospital_id, entity_type, checked_at DESC);

CREATE TABLE IF NOT EXISTS searchengine.search_suggestion (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id) ON DELETE CASCADE,
    prefix VARCHAR(120) NOT NULL,
    suggestion VARCHAR(240) NOT NULL,
    rank INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_searchengine_suggestion_hospital
    ON searchengine.search_suggestion (hospital_id, prefix, status, rank);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'searchengine', 'read', 'search', 'Read global search index, query log, saved searches, synonyms, freshness checks and suggestions'),
    (gen_random_uuid(), 'searchengine', 'write', 'search', 'Run searches and manage saved searches, synonyms and suggestions'),
    (gen_random_uuid(), 'searchengine', 'manage', 'index', 'Manage global search index entries and status')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'searchengine:read:search'),
        ('SYSTEM_ADMIN', 'searchengine:write:search'),
        ('SYSTEM_ADMIN', 'searchengine:manage:index'),
        ('HOSPITAL_ADMIN', 'searchengine:read:search'),
        ('HOSPITAL_ADMIN', 'searchengine:write:search'),
        ('HOSPITAL_ADMIN', 'searchengine:manage:index'),
        ('RECEPTIONIST', 'searchengine:read:search'),
        ('RECEPTIONIST', 'searchengine:write:search'),
        ('RECEPTIONIST', 'searchengine:manage:index'),
        ('FRONT_DESK', 'searchengine:read:search'),
        ('FRONT_DESK', 'searchengine:write:search'),
        ('FRONT_DESK', 'searchengine:manage:index'),
        ('PATIENT_EXPERIENCE_OFFICER', 'searchengine:read:search'),
        ('PATIENT_EXPERIENCE_OFFICER', 'searchengine:write:search'),
        ('PATIENT_EXPERIENCE_OFFICER', 'searchengine:manage:index'),
        ('DOCTOR', 'searchengine:read:search'),
        ('DOCTOR', 'searchengine:write:search'),
        ('DOCTOR', 'searchengine:manage:index'),
        ('NURSE', 'searchengine:read:search'),
        ('NURSE', 'searchengine:write:search'),
        ('NURSE', 'searchengine:manage:index'),
        ('DPO', 'searchengine:read:search'),
        ('DPO', 'searchengine:write:search'),
        ('DPO', 'searchengine:manage:index')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
