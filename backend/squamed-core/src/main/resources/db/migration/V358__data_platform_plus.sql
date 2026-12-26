-- V358: Data Platform Plus - Lineage, Quality, Population Health, Research
CREATE SCHEMA IF NOT EXISTS dataplus;

CREATE TABLE IF NOT EXISTS dataplus.data_lineage (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    source_entity VARCHAR(160) NOT NULL,
    target_entity VARCHAR(160) NOT NULL,
    transform_rule TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'DEPRECATED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dataplus_lineage_hospital
    ON dataplus.data_lineage (hospital_id, status);

CREATE TABLE IF NOT EXISTS dataplus.dq_rule (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    rule_code VARCHAR(80) NOT NULL,
    dataset VARCHAR(120) NOT NULL,
    rule_sql TEXT,
    severity VARCHAR(20) NOT NULL DEFAULT 'MEDIUM' CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dataplus_dq_rule_hospital
    ON dataplus.dq_rule (hospital_id, active, dataset);

CREATE TABLE IF NOT EXISTS dataplus.dq_run (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    rule_id UUID REFERENCES dataplus.dq_rule(id) ON DELETE SET NULL,
    dataset VARCHAR(120) NOT NULL,
    passed_rows INT NOT NULL DEFAULT 0 CHECK (passed_rows >= 0),
    failed_rows INT NOT NULL DEFAULT 0 CHECK (failed_rows >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'PASS' CHECK (status IN ('PASS', 'WARN', 'FAIL')),
    ran_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dataplus_dq_run_hospital
    ON dataplus.dq_run (hospital_id, status, ran_at DESC);
CREATE INDEX IF NOT EXISTS idx_dataplus_dq_run_rule
    ON dataplus.dq_run (hospital_id, rule_id);

CREATE TABLE IF NOT EXISTS dataplus.population_metric (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    metric_code VARCHAR(80) NOT NULL,
    district VARCHAR(120),
    period VARCHAR(40) NOT NULL,
    value NUMERIC(14, 2) NOT NULL,
    unit VARCHAR(40),
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED' CHECK (status IN ('DRAFT', 'PUBLISHED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dataplus_pop_metric_hospital
    ON dataplus.population_metric (hospital_id, status, period);
CREATE INDEX IF NOT EXISTS idx_dataplus_pop_metric_code
    ON dataplus.population_metric (hospital_id, metric_code);

CREATE TABLE IF NOT EXISTS dataplus.research_extract (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    study_code VARCHAR(80) NOT NULL,
    title VARCHAR(240) NOT NULL,
    consent_required BOOLEAN NOT NULL DEFAULT TRUE,
    deidentified BOOLEAN NOT NULL DEFAULT TRUE,
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'APPROVED', 'REJECTED', 'COMPLETED')),
    approved_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dataplus_research_hospital
    ON dataplus.research_extract (hospital_id, status);

CREATE TABLE IF NOT EXISTS dataplus.registry_export (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    registry_code VARCHAR(80) NOT NULL,
    period VARCHAR(40) NOT NULL,
    row_count INT NOT NULL DEFAULT 0 CHECK (row_count >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'SUBMITTED', 'ACCEPTED')),
    exported_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dataplus_registry_hospital
    ON dataplus.registry_export (hospital_id, status, period);

CREATE TABLE IF NOT EXISTS dataplus.empi_match_candidate (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    left_patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    right_patient_id UUID REFERENCES patient.patient_record(id) ON DELETE SET NULL,
    match_score NUMERIC(5, 2) NOT NULL CHECK (match_score >= 0 AND match_score <= 100),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'MATCHED', 'REJECTED')),
    reviewed_by UUID REFERENCES identity.user(id) ON DELETE SET NULL,
    reviewed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dataplus_empi_hospital
    ON dataplus.empi_match_candidate (hospital_id, status);

CREATE TABLE IF NOT EXISTS dataplus.tenant_isolation_check (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    check_name VARCHAR(160) NOT NULL,
    result VARCHAR(20) NOT NULL DEFAULT 'PASS' CHECK (result IN ('PASS', 'FAIL')),
    details TEXT,
    checked_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_dataplus_tenant_check_hospital
    ON dataplus.tenant_isolation_check (hospital_id, result, checked_at DESC);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'dataplus', 'read', 'data', 'Read data lineage, DQ rules/runs, population metrics, research, registry, EMPI and tenant checks'),
    (gen_random_uuid(), 'dataplus', 'write', 'data', 'Manage data lineage, DQ rules/runs, population metrics, registry, EMPI and tenant checks'),
    (gen_random_uuid(), 'dataplus', 'manage', 'research', 'Approve and manage research extracts')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'dataplus:read:data'),
        ('SYSTEM_ADMIN', 'dataplus:write:data'),
        ('SYSTEM_ADMIN', 'dataplus:manage:research'),
        ('HOSPITAL_ADMIN', 'dataplus:read:data'),
        ('HOSPITAL_ADMIN', 'dataplus:write:data'),
        ('HOSPITAL_ADMIN', 'dataplus:manage:research'),
        ('DPO', 'dataplus:read:data'),
        ('DPO', 'dataplus:write:data'),
        ('DPO', 'dataplus:manage:research'),
        ('DOCTOR', 'dataplus:read:data'),
        ('DOCTOR', 'dataplus:manage:research'),
        ('NURSE', 'dataplus:read:data'),
        ('READ_ONLY_VIEWER', 'dataplus:read:data')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
