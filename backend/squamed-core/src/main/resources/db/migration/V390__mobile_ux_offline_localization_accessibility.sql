-- V390: Mobile UX, Offline Sync, Localization & Accessibility
-- PWA config, push tokens, mobile sessions, offline sync batches/conflicts,
-- locale packs, translations, accessibility audits, low-literacy content and deep links.
CREATE SCHEMA IF NOT EXISTS mobileux;

CREATE TABLE IF NOT EXISTS mobileux.pwa_config (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    app_name VARCHAR(160) NOT NULL,
    theme_color VARCHAR(20),
    manifest_url VARCHAR(300),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_mobileux_pwa_config_hospital
    ON mobileux.pwa_config (hospital_id, status);

CREATE TABLE IF NOT EXISTS mobileux.push_token (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    user_id UUID,
    platform VARCHAR(20) NOT NULL CHECK (platform IN ('ANDROID', 'IOS', 'WEB')),
    token_ref VARCHAR(240),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'REVOKED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_mobileux_push_token_hospital
    ON mobileux.push_token (hospital_id, status, platform);
CREATE INDEX IF NOT EXISTS idx_mobileux_push_token_user
    ON mobileux.push_token (hospital_id, user_id);

CREATE TABLE IF NOT EXISTS mobileux.mobile_session (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    user_id UUID,
    device_info VARCHAR(240),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ENDED')),
    started_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ended_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_mobileux_mobile_session_hospital
    ON mobileux.mobile_session (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_mobileux_mobile_session_user
    ON mobileux.mobile_session (hospital_id, user_id);

CREATE TABLE IF NOT EXISTS mobileux.offline_sync_batch (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    user_id UUID,
    device_id VARCHAR(120),
    record_count INT NOT NULL DEFAULT 0 CHECK (record_count >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'COMPLETED', 'FAILED')),
    synced_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_mobileux_sync_batch_hospital
    ON mobileux.offline_sync_batch (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_mobileux_sync_batch_device
    ON mobileux.offline_sync_batch (hospital_id, device_id);

CREATE TABLE IF NOT EXISTS mobileux.offline_conflict (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    batch_id UUID REFERENCES mobileux.offline_sync_batch(id) ON DELETE SET NULL,
    entity_ref VARCHAR(200) NOT NULL,
    resolution VARCHAR(300),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RESOLVED')),
    resolved_by UUID,
    resolved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_mobileux_conflict_hospital
    ON mobileux.offline_conflict (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_mobileux_conflict_batch
    ON mobileux.offline_conflict (hospital_id, batch_id);

CREATE TABLE IF NOT EXISTS mobileux.locale_pack (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    locale_code VARCHAR(12) NOT NULL,
    language_name VARCHAR(100) NOT NULL,
    coverage_pct NUMERIC(5, 2) NOT NULL DEFAULT 0 CHECK (coverage_pct >= 0 AND coverage_pct <= 100),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_mobileux_locale_pack_hospital
    ON mobileux.locale_pack (hospital_id, status, locale_code);

CREATE TABLE IF NOT EXISTS mobileux.translation_entry (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    locale_code VARCHAR(12) NOT NULL,
    phrase_key VARCHAR(200) NOT NULL,
    translated_text TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_mobileux_translation_hospital
    ON mobileux.translation_entry (hospital_id, locale_code, status);
CREATE INDEX IF NOT EXISTS idx_mobileux_translation_phrase
    ON mobileux.translation_entry (hospital_id, phrase_key);

CREATE TABLE IF NOT EXISTS mobileux.accessibility_audit (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    standard VARCHAR(20) NOT NULL DEFAULT 'WCAG_2_2' CHECK (standard IN ('WCAG_2_2')),
    page_ref VARCHAR(200),
    violations INT NOT NULL DEFAULT 0 CHECK (violations >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'PASS', 'FAIL')),
    audited_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_mobileux_a11y_audit_hospital
    ON mobileux.accessibility_audit (hospital_id, status, standard);

CREATE TABLE IF NOT EXISTS mobileux.low_literacy_content (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    topic VARCHAR(200) NOT NULL,
    language_code VARCHAR(12) NOT NULL,
    icon_mode BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_mobileux_low_literacy_hospital
    ON mobileux.low_literacy_content (hospital_id, status, language_code);

CREATE TABLE IF NOT EXISTS mobileux.deep_link (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    link_code VARCHAR(80) NOT NULL,
    target_path VARCHAR(300) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_mobileux_deep_link_hospital
    ON mobileux.deep_link (hospital_id, status, link_code);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'mobileux', 'read', 'ux', 'Read mobile UX PWA configs, push tokens, sessions, offline sync, conflicts, locale packs, translations, accessibility audits, low-literacy content and deep links'),
    (gen_random_uuid(), 'mobileux', 'write', 'ux', 'Manage mobile UX PWA configs, push tokens, sessions, offline sync, conflicts, accessibility audits, low-literacy content and deep links'),
    (gen_random_uuid(), 'mobileux', 'manage', 'locale', 'Manage locale packs and translation entries')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'mobileux:read:ux'),
        ('SYSTEM_ADMIN', 'mobileux:write:ux'),
        ('SYSTEM_ADMIN', 'mobileux:manage:locale'),
        ('HOSPITAL_ADMIN', 'mobileux:read:ux'),
        ('HOSPITAL_ADMIN', 'mobileux:write:ux'),
        ('HOSPITAL_ADMIN', 'mobileux:manage:locale'),
        ('RECEPTIONIST', 'mobileux:read:ux'),
        ('RECEPTIONIST', 'mobileux:write:ux'),
        ('RECEPTIONIST', 'mobileux:manage:locale'),
        ('FRONT_DESK', 'mobileux:read:ux'),
        ('FRONT_DESK', 'mobileux:write:ux'),
        ('FRONT_DESK', 'mobileux:manage:locale'),
        ('PATIENT_EXPERIENCE_OFFICER', 'mobileux:read:ux'),
        ('PATIENT_EXPERIENCE_OFFICER', 'mobileux:write:ux'),
        ('PATIENT_EXPERIENCE_OFFICER', 'mobileux:manage:locale'),
        ('DOCTOR', 'mobileux:read:ux'),
        ('DOCTOR', 'mobileux:write:ux'),
        ('DOCTOR', 'mobileux:manage:locale'),
        ('NURSE', 'mobileux:read:ux'),
        ('NURSE', 'mobileux:write:ux'),
        ('NURSE', 'mobileux:manage:locale'),
        ('DPO', 'mobileux:read:ux'),
        ('DPO', 'mobileux:write:ux'),
        ('DPO', 'mobileux:manage:locale')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
