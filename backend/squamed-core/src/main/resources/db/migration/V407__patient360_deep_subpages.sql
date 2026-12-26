-- V407: Patient 360 Deep Subpages (section views, care gaps, summary cache, timeline events)
CREATE SCHEMA IF NOT EXISTS patient360plus;

CREATE TABLE IF NOT EXISTS patient360plus.patient_section_view (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID REFERENCES patient.patient_record(id),
    section_code VARCHAR(60) NOT NULL,
    last_viewed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    viewed_by UUID,
    status VARCHAR(20) NOT NULL DEFAULT 'VIEWED' CHECK (status IN ('VIEWED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patient360plus_section_view_hospital
    ON patient360plus.patient_section_view (hospital_id, section_code);
CREATE INDEX IF NOT EXISTS idx_patient360plus_section_view_patient
    ON patient360plus.patient_section_view (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patient360plus.patient_care_gap (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    gap_type VARCHAR(20) NOT NULL CHECK (gap_type IN ('SCREENING', 'FOLLOW_UP', 'MEDICATION', 'VACCINATION', 'BILLING')),
    description TEXT,
    due_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RESOLVED', 'WAIVED')),
    resolved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patient360plus_care_gap_hospital
    ON patient360plus.patient_care_gap (hospital_id, status, gap_type);
CREATE INDEX IF NOT EXISTS idx_patient360plus_care_gap_patient
    ON patient360plus.patient_care_gap (hospital_id, patient_id);

CREATE TABLE IF NOT EXISTS patient360plus.patient_summary_cache (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    summary_json TEXT,
    generated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    status VARCHAR(20) NOT NULL DEFAULT 'FRESH' CHECK (status IN ('FRESH', 'STALE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patient360plus_summary_cache_hospital
    ON patient360plus.patient_summary_cache (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_patient360plus_summary_cache_patient
    ON patient360plus.patient_summary_cache (hospital_id, patient_id, generated_at DESC);

CREATE TABLE IF NOT EXISTS patient360plus.patient_timeline_event (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    patient_id UUID NOT NULL REFERENCES patient.patient_record(id),
    event_type VARCHAR(60) NOT NULL,
    title VARCHAR(200) NOT NULL,
    detail TEXT,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'ARCHIVED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_patient360plus_timeline_event_hospital
    ON patient360plus.patient_timeline_event (hospital_id, status, event_type);
CREATE INDEX IF NOT EXISTS idx_patient360plus_timeline_event_patient
    ON patient360plus.patient_timeline_event (hospital_id, patient_id, occurred_at DESC);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'patient360plus', 'read', 'chart', 'Read patient 360 section views, care gaps, summary cache and timeline events'),
    (gen_random_uuid(), 'patient360plus', 'write', 'chart', 'Manage patient 360 section views, summary cache and timeline events'),
    (gen_random_uuid(), 'patient360plus', 'manage', 'gap', 'Manage and resolve patient 360 care gaps')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'patient360plus:read:chart'),
        ('SYSTEM_ADMIN', 'patient360plus:write:chart'),
        ('SYSTEM_ADMIN', 'patient360plus:manage:gap'),
        ('HOSPITAL_ADMIN', 'patient360plus:read:chart'),
        ('HOSPITAL_ADMIN', 'patient360plus:write:chart'),
        ('HOSPITAL_ADMIN', 'patient360plus:manage:gap'),
        ('RECEPTIONIST', 'patient360plus:read:chart'),
        ('RECEPTIONIST', 'patient360plus:write:chart'),
        ('RECEPTIONIST', 'patient360plus:manage:gap'),
        ('FRONT_DESK', 'patient360plus:read:chart'),
        ('FRONT_DESK', 'patient360plus:write:chart'),
        ('FRONT_DESK', 'patient360plus:manage:gap'),
        ('PATIENT_EXPERIENCE_OFFICER', 'patient360plus:read:chart'),
        ('PATIENT_EXPERIENCE_OFFICER', 'patient360plus:write:chart'),
        ('PATIENT_EXPERIENCE_OFFICER', 'patient360plus:manage:gap'),
        ('DOCTOR', 'patient360plus:read:chart'),
        ('DOCTOR', 'patient360plus:write:chart'),
        ('DOCTOR', 'patient360plus:manage:gap'),
        ('NURSE', 'patient360plus:read:chart'),
        ('NURSE', 'patient360plus:write:chart'),
        ('NURSE', 'patient360plus:manage:gap'),
        ('DPO', 'patient360plus:read:chart'),
        ('DPO', 'patient360plus:write:chart'),
        ('DPO', 'patient360plus:manage:gap')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
