-- V428: Unified Rules & Calculation Engine
-- Rule sets, rule definitions, evaluations, version history, test cases and test results
-- across tariff, package, scheme, GST, dose, renal, paediatric, FEFO and reorder domains.
CREATE SCHEMA IF NOT EXISTS rulesengine;

CREATE TABLE IF NOT EXISTS rulesengine.rule_set (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    set_code VARCHAR(80) NOT NULL,
    name VARCHAR(160) NOT NULL,
    domain VARCHAR(20) NOT NULL CHECK (domain IN ('TARIFF', 'PACKAGE', 'SCHEME', 'GST', 'DOSE', 'RENAL', 'PAEDIATRIC', 'FEFO', 'REORDER')),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rulesengine_set_hospital
    ON rulesengine.rule_set (hospital_id, domain, status);
CREATE UNIQUE INDEX IF NOT EXISTS uq_rulesengine_set_code
    ON rulesengine.rule_set (hospital_id, set_code);

CREATE TABLE IF NOT EXISTS rulesengine.rule_definition (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    set_id UUID REFERENCES rulesengine.rule_set (id) ON DELETE SET NULL,
    rule_code VARCHAR(80) NOT NULL,
    condition_json TEXT,
    action_json TEXT,
    priority INT NOT NULL DEFAULT 100,
    version INT NOT NULL DEFAULT 1,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'ACTIVE', 'RETIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID
);

CREATE INDEX IF NOT EXISTS idx_rulesengine_rule_hospital
    ON rulesengine.rule_definition (hospital_id, set_id, status, priority);
CREATE INDEX IF NOT EXISTS idx_rulesengine_rule_code
    ON rulesengine.rule_definition (hospital_id, rule_code);

CREATE TABLE IF NOT EXISTS rulesengine.rule_evaluation (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    set_code VARCHAR(80) NOT NULL,
    input_json TEXT,
    output_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'EVALUATED' CHECK (status IN ('EVALUATED', 'FAILED')),
    evaluated_by UUID,
    evaluated_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rulesengine_evaluation_hospital
    ON rulesengine.rule_evaluation (hospital_id, set_code, status);
CREATE INDEX IF NOT EXISTS idx_rulesengine_evaluation_time
    ON rulesengine.rule_evaluation (hospital_id, evaluated_at);

CREATE TABLE IF NOT EXISTS rulesengine.rule_version_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    rule_id UUID REFERENCES rulesengine.rule_definition (id) ON DELETE SET NULL,
    version INT NOT NULL DEFAULT 1,
    snapshot_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED' CHECK (status IN ('PUBLISHED', 'SUPERSEDED')),
    published_by UUID,
    published_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID
);

CREATE INDEX IF NOT EXISTS idx_rulesengine_version_hospital
    ON rulesengine.rule_version_history (hospital_id, rule_id, status);

CREATE TABLE IF NOT EXISTS rulesengine.rule_test_case (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    set_id UUID REFERENCES rulesengine.rule_set (id) ON DELETE SET NULL,
    input_json TEXT,
    expected_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rulesengine_test_case_hospital
    ON rulesengine.rule_test_case (hospital_id, set_id, status);

CREATE TABLE IF NOT EXISTS rulesengine.rule_test_result (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital (id),
    case_id UUID REFERENCES rulesengine.rule_test_case (id) ON DELETE SET NULL,
    result VARCHAR(20) NOT NULL CHECK (result IN ('PASS', 'FAIL')),
    actual_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('COMPLETED')),
    ran_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_rulesengine_test_result_hospital
    ON rulesengine.rule_test_result (hospital_id, case_id, result);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'rulesengine', 'read', 'rule', 'Read rule sets, rules, evaluations, versions, test cases and test results'),
    (gen_random_uuid(), 'rulesengine', 'write', 'rule', 'Manage rule sets, rules, evaluations, test cases and test results'),
    (gen_random_uuid(), 'rulesengine', 'publish', 'rule', 'Publish and supersede rule versions')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'rulesengine:read:rule'),
        ('SYSTEM_ADMIN', 'rulesengine:write:rule'),
        ('SYSTEM_ADMIN', 'rulesengine:publish:rule'),
        ('HOSPITAL_ADMIN', 'rulesengine:read:rule'),
        ('HOSPITAL_ADMIN', 'rulesengine:write:rule'),
        ('HOSPITAL_ADMIN', 'rulesengine:publish:rule'),
        ('FINANCE_MANAGER', 'rulesengine:read:rule'),
        ('FINANCE_MANAGER', 'rulesengine:write:rule'),
        ('FINANCE_MANAGER', 'rulesengine:publish:rule'),
        ('DOCTOR', 'rulesengine:read:rule'),
        ('DOCTOR', 'rulesengine:write:rule'),
        ('NURSE', 'rulesengine:read:rule'),
        ('RECEPTIONIST', 'rulesengine:read:rule'),
        ('FRONT_DESK', 'rulesengine:read:rule'),
        ('DPO', 'rulesengine:read:rule')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
