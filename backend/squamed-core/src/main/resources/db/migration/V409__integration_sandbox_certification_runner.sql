-- V409: Integration Sandbox Certification Runner
CREATE SCHEMA IF NOT EXISTS sandboxrun;

CREATE TABLE IF NOT EXISTS sandboxrun.sandbox_endpoint (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    endpoint_code VARCHAR(60) NOT NULL,
    name VARCHAR(160) NOT NULL,
    base_url VARCHAR(400),
    auth_ref VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_sandboxrun_endpoint_hospital
    ON sandboxrun.sandbox_endpoint (hospital_id, status);
CREATE UNIQUE INDEX IF NOT EXISTS uq_sandboxrun_endpoint_code
    ON sandboxrun.sandbox_endpoint (hospital_id, endpoint_code);

CREATE TABLE IF NOT EXISTS sandboxrun.sandbox_test_case (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    case_code VARCHAR(60) NOT NULL,
    name VARCHAR(160) NOT NULL,
    endpoint_id UUID REFERENCES sandboxrun.sandbox_endpoint (id),
    method VARCHAR(10) NOT NULL DEFAULT 'GET',
    path VARCHAR(400),
    request_body TEXT,
    expected_status INT,
    assertions_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_sandboxrun_case_hospital
    ON sandboxrun.sandbox_test_case (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_sandboxrun_case_endpoint
    ON sandboxrun.sandbox_test_case (hospital_id, endpoint_id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_sandboxrun_case_code
    ON sandboxrun.sandbox_test_case (hospital_id, case_code);

CREATE TABLE IF NOT EXISTS sandboxrun.sandbox_test_run (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    case_id UUID REFERENCES sandboxrun.sandbox_test_case (id),
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'RUNNING', 'PASSED', 'FAILED')),
    actual_status INT,
    response_body TEXT,
    duration_ms INT,
    started_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_sandboxrun_run_hospital
    ON sandboxrun.sandbox_test_run (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_sandboxrun_run_case
    ON sandboxrun.sandbox_test_run (hospital_id, case_id);

CREATE TABLE IF NOT EXISTS sandboxrun.sandbox_evidence (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    run_id UUID REFERENCES sandboxrun.sandbox_test_run (id),
    evidence_ref VARCHAR(200),
    status VARCHAR(20) NOT NULL DEFAULT 'ATTACHED' CHECK (status IN ('ATTACHED', 'VERIFIED')),
    attached_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_sandboxrun_evidence_hospital
    ON sandboxrun.sandbox_evidence (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_sandboxrun_evidence_run
    ON sandboxrun.sandbox_evidence (hospital_id, run_id);

CREATE TABLE IF NOT EXISTS sandboxrun.sandbox_schedule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    suite_code VARCHAR(60) NOT NULL,
    cron_expr VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    last_run_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_sandboxrun_schedule_hospital
    ON sandboxrun.sandbox_schedule (hospital_id, status, suite_code);

CREATE TABLE IF NOT EXISTS sandboxrun.sandbox_certificate (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    suite_code VARCHAR(60) NOT NULL,
    certificate_ref VARCHAR(200),
    valid_until DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'CERTIFIED', 'EXPIRED')),
    issued_by UUID,
    issued_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_sandboxrun_certificate_hospital
    ON sandboxrun.sandbox_certificate (hospital_id, status, suite_code);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'sandboxrun', 'read', 'sandbox', 'Read integration sandbox endpoints, cases, runs, evidence, schedules, certificates and summary'),
    (gen_random_uuid(), 'sandboxrun', 'write', 'sandbox', 'Manage integration sandbox endpoints, cases, evidence, schedules and certificates'),
    (gen_random_uuid(), 'sandboxrun', 'execute', 'test', 'Create and execute integration sandbox test runs')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'sandboxrun:read:sandbox'),
        ('SYSTEM_ADMIN', 'sandboxrun:write:sandbox'),
        ('SYSTEM_ADMIN', 'sandboxrun:execute:test'),
        ('HOSPITAL_ADMIN', 'sandboxrun:read:sandbox'),
        ('HOSPITAL_ADMIN', 'sandboxrun:write:sandbox'),
        ('HOSPITAL_ADMIN', 'sandboxrun:execute:test'),
        ('RECEPTIONIST', 'sandboxrun:read:sandbox'),
        ('RECEPTIONIST', 'sandboxrun:write:sandbox'),
        ('RECEPTIONIST', 'sandboxrun:execute:test'),
        ('FRONT_DESK', 'sandboxrun:read:sandbox'),
        ('FRONT_DESK', 'sandboxrun:write:sandbox'),
        ('FRONT_DESK', 'sandboxrun:execute:test'),
        ('PATIENT_EXPERIENCE_OFFICER', 'sandboxrun:read:sandbox'),
        ('PATIENT_EXPERIENCE_OFFICER', 'sandboxrun:write:sandbox'),
        ('PATIENT_EXPERIENCE_OFFICER', 'sandboxrun:execute:test'),
        ('DOCTOR', 'sandboxrun:read:sandbox'),
        ('DOCTOR', 'sandboxrun:write:sandbox'),
        ('DOCTOR', 'sandboxrun:execute:test'),
        ('NURSE', 'sandboxrun:read:sandbox'),
        ('NURSE', 'sandboxrun:write:sandbox'),
        ('NURSE', 'sandboxrun:execute:test'),
        ('DPO', 'sandboxrun:read:sandbox'),
        ('DPO', 'sandboxrun:write:sandbox'),
        ('DPO', 'sandboxrun:execute:test')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
