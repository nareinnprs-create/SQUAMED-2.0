-- V387: Resilience Operations - Backup, DR, Chaos, Load, SLO and Tenant Isolation
CREATE SCHEMA IF NOT EXISTS resilops;

CREATE TABLE IF NOT EXISTS resilops.backup_run (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    backup_ref VARCHAR(160) NOT NULL,
    backup_type VARCHAR(20) NOT NULL CHECK (backup_type IN ('FULL', 'INCREMENTAL')),
    size_mb NUMERIC(12, 2),
    immutability_until TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('COMPLETED', 'FAILED')),
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_resilops_backup_run_hospital
    ON resilops.backup_run (hospital_id, status, backup_type);

CREATE TABLE IF NOT EXISTS resilops.restore_test (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    backup_id UUID REFERENCES resilops.backup_run(id),
    rpo_minutes INT,
    rto_minutes INT,
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'COMPLETED', 'FAILED')),
    executed_at TIMESTAMPTZ,
    evidence_ref VARCHAR(200),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_resilops_restore_test_hospital
    ON resilops.restore_test (hospital_id, status);

CREATE TABLE IF NOT EXISTS resilops.dr_plan (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    plan_name VARCHAR(200) NOT NULL,
    region VARCHAR(80),
    rpo_minutes INT NOT NULL,
    rto_minutes INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'APPROVED', 'RETIRED')),
    approved_by UUID REFERENCES identity.user(id),
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_resilops_dr_plan_hospital
    ON resilops.dr_plan (hospital_id, status);

CREATE TABLE IF NOT EXISTS resilops.dr_drill (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    dr_plan_id UUID REFERENCES resilops.dr_plan(id),
    drill_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'COMPLETED', 'FAILED')),
    result VARCHAR(200),
    evidence_ref VARCHAR(200),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_resilops_dr_drill_hospital
    ON resilops.dr_drill (hospital_id, status, drill_date);

CREATE TABLE IF NOT EXISTS resilops.chaos_experiment (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    experiment_name VARCHAR(200) NOT NULL,
    target_component VARCHAR(160) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'COMPLETED', 'FAILED')),
    result VARCHAR(200),
    executed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_resilops_chaos_hospital
    ON resilops.chaos_experiment (hospital_id, status);

CREATE TABLE IF NOT EXISTS resilops.load_test_run (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    scenario VARCHAR(200) NOT NULL,
    virtual_users INT NOT NULL,
    p95_ms INT,
    error_pct NUMERIC(6, 2),
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'RUNNING', 'PASSED', 'FAILED')),
    executed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_resilops_load_test_hospital
    ON resilops.load_test_run (hospital_id, status);

CREATE TABLE IF NOT EXISTS resilops.tenant_isolation_test (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    test_name VARCHAR(200) NOT NULL,
    result VARCHAR(20) NOT NULL DEFAULT 'PASS' CHECK (result IN ('PASS', 'FAIL')),
    details TEXT,
    executed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_resilops_tenant_test_hospital
    ON resilops.tenant_isolation_test (hospital_id, result);

CREATE TABLE IF NOT EXISTS resilops.slo_definition (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    slo_code VARCHAR(80) NOT NULL,
    name VARCHAR(200) NOT NULL,
    target_pct NUMERIC(5, 2) NOT NULL,
    window_days INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_resilops_slo_definition_hospital
    ON resilops.slo_definition (hospital_id, status, slo_code);

CREATE TABLE IF NOT EXISTS resilops.slo_measurement (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    slo_id UUID REFERENCES resilops.slo_definition(id),
    period VARCHAR(40) NOT NULL,
    actual_pct NUMERIC(5, 2) NOT NULL,
    error_budget_remaining_pct NUMERIC(5, 2),
    status VARCHAR(20) NOT NULL DEFAULT 'MEASURED' CHECK (status IN ('MEASURED', 'BREACHED')),
    measured_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_resilops_slo_measurement_hospital
    ON resilops.slo_measurement (hospital_id, status, period);

CREATE TABLE IF NOT EXISTS resilops.incident_runbook (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    runbook_code VARCHAR(80) NOT NULL,
    title VARCHAR(200) NOT NULL,
    steps TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'APPROVED')),
    approved_by UUID REFERENCES identity.user(id),
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_resilops_runbook_hospital
    ON resilops.incident_runbook (hospital_id, status, runbook_code);

CREATE TABLE IF NOT EXISTS resilops.status_page_component (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    component_name VARCHAR(160) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPERATIONAL' CHECK (status IN ('OPERATIONAL', 'DEGRADED', 'OUTAGE')),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_resilops_status_component_hospital
    ON resilops.status_page_component (hospital_id, status);

CREATE TABLE IF NOT EXISTS resilops.breach_drill (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    drill_date DATE NOT NULL,
    authority VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'COMPLETED')),
    evidence_ref VARCHAR(200),
    executed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_resilops_breach_drill_hospital
    ON resilops.breach_drill (hospital_id, status, drill_date);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'resilops', 'read', 'resilience', 'Read resilience operations backups, DR, chaos, load, tenant isolation, SLOs, runbooks, status page and breach drills'),
    (gen_random_uuid(), 'resilops', 'write', 'resilience', 'Manage resilience operations backups, restore tests, chaos, load tests, tenant tests, SLOs, status components and breach drills'),
    (gen_random_uuid(), 'resilops', 'manage', 'dr', 'Manage DR plans, DR drills and incident runbooks')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'resilops:read:resilience'),
        ('SYSTEM_ADMIN', 'resilops:write:resilience'),
        ('SYSTEM_ADMIN', 'resilops:manage:dr'),
        ('HOSPITAL_ADMIN', 'resilops:read:resilience'),
        ('HOSPITAL_ADMIN', 'resilops:write:resilience'),
        ('HOSPITAL_ADMIN', 'resilops:manage:dr'),
        ('IT_ADMIN', 'resilops:read:resilience'),
        ('IT_ADMIN', 'resilops:write:resilience'),
        ('IT_ADMIN', 'resilops:manage:dr'),
        ('CISO', 'resilops:read:resilience'),
        ('CISO', 'resilops:write:resilience'),
        ('CISO', 'resilops:manage:dr'),
        ('SECURITY_OFFICER', 'resilops:read:resilience'),
        ('SECURITY_OFFICER', 'resilops:write:resilience'),
        ('SECURITY_OFFICER', 'resilops:manage:dr'),
        ('DPO', 'resilops:read:resilience'),
        ('DPO', 'resilops:write:resilience'),
        ('DPO', 'resilops:manage:dr'),
        ('QUALITY_HEAD', 'resilops:read:resilience'),
        ('QMS_OFFICER', 'resilops:read:resilience')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
