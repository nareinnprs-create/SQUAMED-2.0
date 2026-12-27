-- V437: Print, PDF & Report Engine - templates, print jobs, statutory library,
-- scheduled reports, report runs and MIS exports.
CREATE SCHEMA IF NOT EXISTS printengine;

CREATE TABLE IF NOT EXISTS printengine.print_template (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    template_code VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    print_type VARCHAR(20) NOT NULL CHECK (print_type IN ('INVOICE', 'RECEIPT', 'DISCHARGE', 'CONSENT', 'STATUTORY', 'LABEL', 'REPORT')),
    paper_size VARCHAR(20) NOT NULL DEFAULT 'A4',
    body_html TEXT,
    version BIGINT NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID
);

CREATE INDEX IF NOT EXISTS idx_printengine_template_hospital
    ON printengine.print_template (hospital_id, status, print_type);
CREATE UNIQUE INDEX IF NOT EXISTS uq_printengine_template_code
    ON printengine.print_template (hospital_id, template_code);

CREATE TABLE IF NOT EXISTS printengine.print_job (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    template_code VARCHAR(80) NOT NULL,
    reference_ref VARCHAR(160),
    payload_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'PRINTED', 'FAILED')),
    requested_by UUID,
    requested_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    file_ref VARCHAR(200),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_printengine_job_hospital
    ON printengine.print_job (hospital_id, status, template_code);
CREATE INDEX IF NOT EXISTS idx_printengine_job_requested
    ON printengine.print_job (hospital_id, requested_at DESC);

CREATE TABLE IF NOT EXISTS printengine.statutory_print_library (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    print_code VARCHAR(40) NOT NULL CHECK (print_code IN ('MLC', 'PCPNDT_FORM_F', 'PCPNDT_FORM_III', 'BMW', 'NDPS', 'AERB', 'BIRTH_DEATH', 'IDSP', 'NABH')),
    title VARCHAR(200) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_printengine_statutory_hospital
    ON printengine.statutory_print_library (hospital_id, status, print_code);

CREATE TABLE IF NOT EXISTS printengine.scheduled_report (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    report_code VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    cron_expr VARCHAR(100),
    format VARCHAR(20) NOT NULL DEFAULT 'PDF',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    last_run_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_printengine_scheduled_report_hospital
    ON printengine.scheduled_report (hospital_id, status, report_code);

CREATE TABLE IF NOT EXISTS printengine.report_run (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    scheduled_report_id UUID REFERENCES printengine.scheduled_report (id) ON DELETE SET NULL,
    period VARCHAR(40) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'COMPLETED', 'FAILED')),
    output_ref VARCHAR(200),
    ran_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_printengine_report_run_hospital
    ON printengine.report_run (hospital_id, status, period);
CREATE INDEX IF NOT EXISTS idx_printengine_report_run_scheduled
    ON printengine.report_run (scheduled_report_id);

CREATE TABLE IF NOT EXISTS printengine.mis_export (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    period VARCHAR(40) NOT NULL,
    payload_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'GENERATED' CHECK (status IN ('GENERATED', 'PUBLISHED')),
    generated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_printengine_mis_export_hospital
    ON printengine.mis_export (hospital_id, status, period);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'printengine', 'read', 'print', 'Read print templates, jobs, statutory library, scheduled reports, report runs and MIS exports'),
    (gen_random_uuid(), 'printengine', 'write', 'print', 'Create and progress print jobs, statutory entries, scheduled reports, report runs and MIS exports'),
    (gen_random_uuid(), 'printengine', 'manage', 'template', 'Manage print templates and their lifecycle status')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'printengine:read:print'),
        ('SYSTEM_ADMIN', 'printengine:write:print'),
        ('SYSTEM_ADMIN', 'printengine:manage:template'),
        ('HOSPITAL_ADMIN', 'printengine:read:print'),
        ('HOSPITAL_ADMIN', 'printengine:write:print'),
        ('HOSPITAL_ADMIN', 'printengine:manage:template'),
        ('RECEPTIONIST', 'printengine:read:print'),
        ('RECEPTIONIST', 'printengine:write:print'),
        ('FRONT_DESK', 'printengine:read:print'),
        ('FRONT_DESK', 'printengine:write:print'),
        ('DOCTOR', 'printengine:read:print'),
        ('DOCTOR', 'printengine:write:print'),
        ('NURSE', 'printengine:read:print'),
        ('NURSE', 'printengine:write:print'),
        ('MRD_OFFICER', 'printengine:read:print'),
        ('MRD_OFFICER', 'printengine:write:print'),
        ('MRD_OFFICER', 'printengine:manage:template'),
        ('BILLING_OFFICER', 'printengine:read:print'),
        ('BILLING_OFFICER', 'printengine:write:print')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
