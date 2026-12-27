-- V414: Accessibility & Inclusive UX - Toolbar, Hotkeys, Audit Fixes
-- Per-user accessibility preferences, audit issues, keyboard shortcuts, focus order,
-- screen reader labels and contrast themes.
CREATE SCHEMA IF NOT EXISTS a11yops;

CREATE TABLE IF NOT EXISTS a11yops.a11y_preference (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    user_id UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    font_scale NUMERIC(4, 2) NOT NULL DEFAULT 1.0 CHECK (font_scale > 0),
    high_contrast BOOLEAN NOT NULL DEFAULT FALSE,
    reduce_motion BOOLEAN NOT NULL DEFAULT FALSE,
    keyboard_only BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_a11yops_preference_hospital
    ON a11yops.a11y_preference (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_a11yops_preference_user
    ON a11yops.a11y_preference (hospital_id, user_id);

CREATE TABLE IF NOT EXISTS a11yops.a11y_issue (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    page_ref VARCHAR(200) NOT NULL,
    rule_code VARCHAR(60) NOT NULL,
    severity VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    description TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'FIXED', 'VERIFIED')),
    fixed_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    fixed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_a11yops_issue_hospital
    ON a11yops.a11y_issue (hospital_id, status, severity);
CREATE INDEX IF NOT EXISTS idx_a11yops_issue_page
    ON a11yops.a11y_issue (hospital_id, page_ref);

CREATE TABLE IF NOT EXISTS a11yops.keyboard_shortcut (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    shortcut_code VARCHAR(80) NOT NULL,
    keys VARCHAR(80) NOT NULL,
    action_label VARCHAR(160) NOT NULL,
    route_path VARCHAR(200),
    role_scope VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_a11yops_keyboard_shortcut UNIQUE (hospital_id, shortcut_code)
);

CREATE INDEX IF NOT EXISTS idx_a11yops_shortcut_hospital
    ON a11yops.keyboard_shortcut (hospital_id, status);

CREATE TABLE IF NOT EXISTS a11yops.focus_order_rule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    page_ref VARCHAR(200) NOT NULL,
    selector VARCHAR(300) NOT NULL,
    order_index INT NOT NULL CHECK (order_index >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_a11yops_focus_rule_hospital
    ON a11yops.focus_order_rule (hospital_id, page_ref, status);

CREATE TABLE IF NOT EXISTS a11yops.screen_reader_label (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    page_ref VARCHAR(200) NOT NULL,
    element_selector VARCHAR(300) NOT NULL,
    aria_label VARCHAR(300) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_a11yops_sr_label_hospital
    ON a11yops.screen_reader_label (hospital_id, page_ref, status);

CREATE TABLE IF NOT EXISTS a11yops.contrast_theme (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    theme_code VARCHAR(80) NOT NULL,
    foreground VARCHAR(20) NOT NULL,
    background VARCHAR(20) NOT NULL,
    ratio NUMERIC(4, 2),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_a11yops_contrast_theme UNIQUE (hospital_id, theme_code)
);

CREATE INDEX IF NOT EXISTS idx_a11yops_contrast_theme_hospital
    ON a11yops.contrast_theme (hospital_id, status);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'a11yops', 'read', 'a11y', 'Read accessibility preferences, issues, shortcuts, focus rules, screen reader labels and contrast themes'),
    (gen_random_uuid(), 'a11yops', 'write', 'a11y', 'Manage accessibility preferences, issues, shortcuts, focus rules, screen reader labels and contrast themes'),
    (gen_random_uuid(), 'a11yops', 'manage', 'audit', 'Manage and verify accessibility audit issues')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'a11yops:read:a11y'),
        ('SYSTEM_ADMIN', 'a11yops:write:a11y'),
        ('SYSTEM_ADMIN', 'a11yops:manage:audit'),
        ('HOSPITAL_ADMIN', 'a11yops:read:a11y'),
        ('HOSPITAL_ADMIN', 'a11yops:write:a11y'),
        ('HOSPITAL_ADMIN', 'a11yops:manage:audit'),
        ('RECEPTIONIST', 'a11yops:read:a11y'),
        ('RECEPTIONIST', 'a11yops:write:a11y'),
        ('RECEPTIONIST', 'a11yops:manage:audit'),
        ('FRONT_DESK', 'a11yops:read:a11y'),
        ('FRONT_DESK', 'a11yops:write:a11y'),
        ('FRONT_DESK', 'a11yops:manage:audit'),
        ('PATIENT_EXPERIENCE_OFFICER', 'a11yops:read:a11y'),
        ('PATIENT_EXPERIENCE_OFFICER', 'a11yops:write:a11y'),
        ('PATIENT_EXPERIENCE_OFFICER', 'a11yops:manage:audit'),
        ('DOCTOR', 'a11yops:read:a11y'),
        ('DOCTOR', 'a11yops:write:a11y'),
        ('DOCTOR', 'a11yops:manage:audit'),
        ('NURSE', 'a11yops:read:a11y'),
        ('NURSE', 'a11yops:write:a11y'),
        ('NURSE', 'a11yops:manage:audit'),
        ('DPO', 'a11yops:read:a11y'),
        ('DPO', 'a11yops:write:a11y'),
        ('DPO', 'a11yops:manage:audit')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
