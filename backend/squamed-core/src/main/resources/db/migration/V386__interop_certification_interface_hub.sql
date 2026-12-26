-- V386: Interop Certification & Interface Inventory Hub
-- Interface inventory, credential references, certification checklists/tests,
-- adapter certifications, message replays, reconciliation records and rate limits.
CREATE SCHEMA IF NOT EXISTS interopcert;

CREATE TABLE IF NOT EXISTS interopcert.interface_inventory (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    interface_code VARCHAR(80) NOT NULL,
    interface_name VARCHAR(160) NOT NULL,
    protocol VARCHAR(20) NOT NULL CHECK (protocol IN ('FHIR', 'HL7V2', 'DICOM', 'API', 'SFTP')),
    direction VARCHAR(20) NOT NULL CHECK (direction IN ('INBOUND', 'OUTBOUND', 'BIDIRECTIONAL')),
    owner VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'PLANNED' CHECK (status IN ('PLANNED', 'ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_interopcert_interface_code UNIQUE (hospital_id, interface_code)
);

CREATE INDEX IF NOT EXISTS idx_interopcert_interface_hospital
    ON interopcert.interface_inventory (hospital_id, status, protocol);

CREATE TABLE IF NOT EXISTS interopcert.credential_reference (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    interface_id UUID REFERENCES interopcert.interface_inventory(id) ON DELETE SET NULL,
    credential_type VARCHAR(20) NOT NULL CHECK (credential_type IN ('API_KEY', 'OAUTH', 'SFTP', 'CLIENT_CERT')),
    vault_ref VARCHAR(200),
    expires_at TIMESTAMPTZ,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'EXPIRING', 'EXPIRED', 'REVOKED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_interopcert_credential_hospital
    ON interopcert.credential_reference (hospital_id, status, credential_type);
CREATE INDEX IF NOT EXISTS idx_interopcert_credential_interface
    ON interopcert.credential_reference (hospital_id, interface_id);

CREATE TABLE IF NOT EXISTS interopcert.certification_checklist (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    interface_id UUID REFERENCES interopcert.interface_inventory(id) ON DELETE SET NULL,
    checklist_item VARCHAR(240) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'VERIFIED', 'FAILED')),
    verified_by UUID,
    verified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_interopcert_checklist_hospital
    ON interopcert.certification_checklist (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_interopcert_checklist_interface
    ON interopcert.certification_checklist (hospital_id, interface_id);

CREATE TABLE IF NOT EXISTS interopcert.certification_test (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    interface_id UUID REFERENCES interopcert.interface_inventory(id) ON DELETE SET NULL,
    test_name VARCHAR(200) NOT NULL,
    environment VARCHAR(20) NOT NULL CHECK (environment IN ('SANDBOX', 'UAT', 'PROD')),
    result VARCHAR(10) NOT NULL CHECK (result IN ('PASS', 'FAIL')),
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED' CHECK (status IN ('COMPLETED', 'FAILED')),
    executed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    evidence_ref VARCHAR(240),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_interopcert_test_hospital
    ON interopcert.certification_test (hospital_id, environment, result, status);
CREATE INDEX IF NOT EXISTS idx_interopcert_test_interface
    ON interopcert.certification_test (hospital_id, interface_id);

CREATE TABLE IF NOT EXISTS interopcert.adapter_certification (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    interface_code VARCHAR(80) NOT NULL,
    certification_type VARCHAR(80) NOT NULL,
    certificate_ref VARCHAR(240),
    valid_until DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'CERTIFIED', 'EXPIRED')),
    certified_by UUID,
    certified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_interopcert_certification_hospital
    ON interopcert.adapter_certification (hospital_id, status, interface_code);

CREATE TABLE IF NOT EXISTS interopcert.message_replay (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    interface_code VARCHAR(80) NOT NULL,
    message_ref VARCHAR(200) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'RUNNING', 'COMPLETED', 'FAILED')),
    requested_by UUID,
    requested_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_interopcert_replay_hospital
    ON interopcert.message_replay (hospital_id, status, interface_code);

CREATE TABLE IF NOT EXISTS interopcert.reconciliation_record (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    interface_code VARCHAR(80) NOT NULL,
    period VARCHAR(40) NOT NULL,
    sent_count INT NOT NULL DEFAULT 0 CHECK (sent_count >= 0),
    received_count INT NOT NULL DEFAULT 0 CHECK (received_count >= 0),
    mismatch_count INT NOT NULL DEFAULT 0 CHECK (mismatch_count >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'MATCHED', 'MISMATCH', 'RECONCILED')),
    reconciled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_interopcert_reconciliation_hospital
    ON interopcert.reconciliation_record (hospital_id, status, interface_code);

CREATE TABLE IF NOT EXISTS interopcert.rate_limit_policy (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    interface_code VARCHAR(80) NOT NULL,
    limit_per_minute INT NOT NULL CHECK (limit_per_minute > 0),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_interopcert_rate_limit_hospital
    ON interopcert.rate_limit_policy (hospital_id, status, interface_code);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'interopcert', 'read', 'cert', 'Read interface inventory, credentials, checklists, tests, certifications, replays, reconciliations and rate limits'),
    (gen_random_uuid(), 'interopcert', 'write', 'cert', 'Manage interface inventory, checklists, tests, certifications, replays, reconciliations and rate limits'),
    (gen_random_uuid(), 'interopcert', 'manage', 'credential', 'Manage interface credential references and vault bindings')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'interopcert:read:cert'),
        ('SYSTEM_ADMIN', 'interopcert:write:cert'),
        ('SYSTEM_ADMIN', 'interopcert:manage:credential'),
        ('HOSPITAL_ADMIN', 'interopcert:read:cert'),
        ('HOSPITAL_ADMIN', 'interopcert:write:cert'),
        ('HOSPITAL_ADMIN', 'interopcert:manage:credential'),
        ('IT_ADMIN', 'interopcert:read:cert'),
        ('IT_ADMIN', 'interopcert:write:cert'),
        ('IT_ADMIN', 'interopcert:manage:credential'),
        ('CISO', 'interopcert:read:cert'),
        ('DPO', 'interopcert:read:cert')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
