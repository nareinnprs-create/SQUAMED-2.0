-- V406: Locales Plus & Accessibility Content
-- Locale registry, translation bundles, WCAG 2.2 rules/fixes, low-literacy assets and
-- per-user language preferences.
CREATE SCHEMA IF NOT EXISTS localeplus;

CREATE TABLE IF NOT EXISTS localeplus.locale_registry (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    locale_code VARCHAR(12) NOT NULL,
    language_name VARCHAR(100) NOT NULL,
    native_name VARCHAR(100) NOT NULL,
    rtl BOOLEAN NOT NULL DEFAULT FALSE,
    coverage_pct NUMERIC(5, 2) NOT NULL DEFAULT 0 CHECK (coverage_pct >= 0 AND coverage_pct <= 100),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_localeplus_locale_registry UNIQUE (hospital_id, locale_code)
);

CREATE INDEX IF NOT EXISTS idx_localeplus_locale_hospital
    ON localeplus.locale_registry (hospital_id, status, locale_code);

CREATE TABLE IF NOT EXISTS localeplus.translation_bundle (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    locale_code VARCHAR(12) NOT NULL,
    namespace VARCHAR(120) NOT NULL,
    bundle_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_localeplus_bundle_hospital
    ON localeplus.translation_bundle (hospital_id, locale_code, status);
CREATE INDEX IF NOT EXISTS idx_localeplus_bundle_namespace
    ON localeplus.translation_bundle (hospital_id, namespace);

CREATE TABLE IF NOT EXISTS localeplus.a11y_rule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    rule_code VARCHAR(60) NOT NULL,
    standard VARCHAR(30) NOT NULL DEFAULT 'WCAG_2_2',
    description TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_localeplus_a11y_rule_hospital
    ON localeplus.a11y_rule (hospital_id, status, rule_code);

CREATE TABLE IF NOT EXISTS localeplus.a11y_fix (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    page_ref VARCHAR(200) NOT NULL,
    issue TEXT,
    fix_summary TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'FIXED', 'VERIFIED')),
    fixed_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    fixed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_localeplus_a11y_fix_hospital
    ON localeplus.a11y_fix (hospital_id, status, page_ref);

CREATE TABLE IF NOT EXISTS localeplus.low_literacy_asset (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    topic VARCHAR(160) NOT NULL,
    locale_code VARCHAR(12) NOT NULL,
    icon_mode BOOLEAN NOT NULL DEFAULT TRUE,
    audio_ref VARCHAR(240),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_localeplus_low_literacy_hospital
    ON localeplus.low_literacy_asset (hospital_id, locale_code, status);

CREATE TABLE IF NOT EXISTS localeplus.language_preference (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    user_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    locale_code VARCHAR(12) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_localeplus_language_pref_hospital
    ON localeplus.language_preference (hospital_id, status, locale_code);
CREATE INDEX IF NOT EXISTS idx_localeplus_language_pref_user
    ON localeplus.language_preference (hospital_id, user_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'localeplus', 'read', 'locale', 'Read locale registry, translation bundles, accessibility content and language preferences'),
    (gen_random_uuid(), 'localeplus', 'write', 'locale', 'Manage locale registry, accessibility rules/fixes, low-literacy assets and language preferences'),
    (gen_random_uuid(), 'localeplus', 'manage', 'bundle', 'Publish translation bundles and manage locale activation')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'localeplus:read:locale'),
        ('SYSTEM_ADMIN', 'localeplus:write:locale'),
        ('SYSTEM_ADMIN', 'localeplus:manage:bundle'),
        ('HOSPITAL_ADMIN', 'localeplus:read:locale'),
        ('HOSPITAL_ADMIN', 'localeplus:write:locale'),
        ('HOSPITAL_ADMIN', 'localeplus:manage:bundle'),
        ('RECEPTIONIST', 'localeplus:read:locale'),
        ('RECEPTIONIST', 'localeplus:write:locale'),
        ('FRONT_DESK', 'localeplus:read:locale'),
        ('FRONT_DESK', 'localeplus:write:locale'),
        ('PATIENT_EXPERIENCE_OFFICER', 'localeplus:read:locale'),
        ('PATIENT_EXPERIENCE_OFFICER', 'localeplus:write:locale'),
        ('PATIENT_EXPERIENCE_OFFICER', 'localeplus:manage:bundle'),
        ('DOCTOR', 'localeplus:read:locale'),
        ('NURSE', 'localeplus:read:locale'),
        ('DPO', 'localeplus:read:locale'),
        ('DPO', 'localeplus:write:locale')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;

INSERT INTO localeplus.locale_registry
    (hospital_id, locale_code, language_name, native_name, rtl, coverage_pct, status)
VALUES
    ('d0000000-0000-4000-8000-000000000001', 'en', 'English', 'English', FALSE, 100, 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'hi', 'Hindi', 'हिन्दी', FALSE, 100, 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'ta', 'Tamil', 'தமிழ்', FALSE, 100, 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'mr', 'Marathi', 'मराठी', FALSE, 100, 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'bn', 'Bengali', 'বাংলা', FALSE, 100, 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'te', 'Telugu', 'తెలుగు', FALSE, 100, 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'kn', 'Kannada', 'ಕನ್ನಡ', FALSE, 100, 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'ml', 'Malayalam', 'മലയാളം', FALSE, 100, 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'gu', 'Gujarati', 'ગુજરાતી', FALSE, 100, 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'pa', 'Punjabi', 'ਪੰਜਾਬੀ', FALSE, 90, 'DRAFT'),
    ('d0000000-0000-4000-8000-000000000001', 'or', 'Odia', 'ଓଡ଼ିଆ', FALSE, 90, 'DRAFT'),
    ('d0000000-0000-4000-8000-000000000001', 'as', 'Assamese', 'অসমীয়া', FALSE, 90, 'DRAFT'),
    ('d0000000-0000-4000-8000-000000000001', 'ur', 'Urdu', 'اردو', TRUE, 90, 'DRAFT'),
    ('d0000000-0000-4000-8000-000000000001', 'ks', 'Kashmiri', 'کٲشُر', TRUE, 90, 'DRAFT'),
    ('d0000000-0000-4000-8000-000000000001', 'sd', 'Sindhi', 'سنڌي', TRUE, 90, 'DRAFT'),
    ('d0000000-0000-4000-8000-000000000001', 'kok', 'Konkani', 'कोंकणी', FALSE, 90, 'DRAFT'),
    ('d0000000-0000-4000-8000-000000000001', 'mai', 'Maithili', 'मैथिली', FALSE, 90, 'DRAFT'),
    ('d0000000-0000-4000-8000-000000000001', 'sat', 'Santali', 'ᱥᱟᱱᱛᱟᱲᱤ', FALSE, 90, 'DRAFT')
ON CONFLICT (hospital_id, locale_code) DO NOTHING;
