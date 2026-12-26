-- V392: Clinical Content Library - Guidelines, Order Packs, Templates, Education
CREATE SCHEMA IF NOT EXISTS clincontent;

CREATE TABLE IF NOT EXISTS clincontent.clinical_guideline (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    guideline_code VARCHAR(80) NOT NULL,
    title VARCHAR(240) NOT NULL,
    source_authority VARCHAR(160),
    specialty VARCHAR(120),
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    summary TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    approved_by UUID,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clincontent_guideline_hospital
    ON clincontent.clinical_guideline (hospital_id, status, specialty);
CREATE UNIQUE INDEX IF NOT EXISTS uq_clincontent_guideline_code
    ON clincontent.clinical_guideline (hospital_id, guideline_code);

CREATE TABLE IF NOT EXISTS clincontent.order_pack (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    pack_code VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    specialty VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clincontent_order_pack_hospital
    ON clincontent.order_pack (hospital_id, status);
CREATE UNIQUE INDEX IF NOT EXISTS uq_clincontent_order_pack_code
    ON clincontent.order_pack (hospital_id, pack_code);

CREATE TABLE IF NOT EXISTS clincontent.order_pack_item (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    pack_id UUID REFERENCES clincontent.order_pack (id) ON DELETE SET NULL,
    order_type VARCHAR(40) NOT NULL,
    item_name VARCHAR(200) NOT NULL,
    dose VARCHAR(120),
    route VARCHAR(80),
    frequency VARCHAR(80),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clincontent_pack_item_hospital
    ON clincontent.order_pack_item (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_clincontent_pack_item_pack
    ON clincontent.order_pack_item (pack_id);

CREATE TABLE IF NOT EXISTS clincontent.note_template_library (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    template_code VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    specialty VARCHAR(120),
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    body TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clincontent_note_template_hospital
    ON clincontent.note_template_library (hospital_id, status, specialty);

CREATE TABLE IF NOT EXISTS clincontent.discharge_template (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    template_code VARCHAR(80) NOT NULL,
    title VARCHAR(240) NOT NULL,
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    body TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clincontent_discharge_template_hospital
    ON clincontent.discharge_template (hospital_id, status);

CREATE TABLE IF NOT EXISTS clincontent.patient_education_asset (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    asset_code VARCHAR(80) NOT NULL,
    title VARCHAR(240) NOT NULL,
    language_code VARCHAR(12) NOT NULL DEFAULT 'en',
    content TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clincontent_education_asset_hospital
    ON clincontent.patient_education_asset (hospital_id, status);

CREATE TABLE IF NOT EXISTS clincontent.content_translation (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    content_type VARCHAR(40) NOT NULL,
    content_code VARCHAR(80) NOT NULL,
    locale_code VARCHAR(12) NOT NULL,
    translated_text TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clincontent_translation_hospital
    ON clincontent.content_translation (hospital_id, status, locale_code);
CREATE INDEX IF NOT EXISTS idx_clincontent_translation_content
    ON clincontent.content_translation (hospital_id, content_type, content_code);

CREATE TABLE IF NOT EXISTS clincontent.content_approval (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    content_type VARCHAR(40) NOT NULL,
    content_code VARCHAR(80) NOT NULL,
    content_version VARCHAR(40),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    approved_by UUID,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_clincontent_approval_hospital
    ON clincontent.content_approval (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_clincontent_approval_content
    ON clincontent.content_approval (hospital_id, content_type, content_code);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'clincontent', 'read', 'content', 'Read clinical guidelines, order packs, templates, education assets, translations and approvals'),
    (gen_random_uuid(), 'clincontent', 'write', 'content', 'Create and manage clinical guidelines, order packs, templates, education assets and translations'),
    (gen_random_uuid(), 'clincontent', 'approve', 'content', 'Approve or reject clinical content')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'clincontent:read:content'),
        ('SYSTEM_ADMIN', 'clincontent:write:content'),
        ('SYSTEM_ADMIN', 'clincontent:approve:content'),
        ('HOSPITAL_ADMIN', 'clincontent:read:content'),
        ('HOSPITAL_ADMIN', 'clincontent:write:content'),
        ('HOSPITAL_ADMIN', 'clincontent:approve:content'),
        ('RECEPTIONIST', 'clincontent:read:content'),
        ('RECEPTIONIST', 'clincontent:write:content'),
        ('FRONT_DESK', 'clincontent:read:content'),
        ('FRONT_DESK', 'clincontent:write:content'),
        ('PATIENT_EXPERIENCE_OFFICER', 'clincontent:read:content'),
        ('PATIENT_EXPERIENCE_OFFICER', 'clincontent:write:content'),
        ('DOCTOR', 'clincontent:read:content'),
        ('DOCTOR', 'clincontent:write:content'),
        ('DOCTOR', 'clincontent:approve:content'),
        ('NURSE', 'clincontent:read:content'),
        ('NURSE', 'clincontent:write:content'),
        ('DPO', 'clincontent:read:content'),
        ('DPO', 'clincontent:approve:content')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;

