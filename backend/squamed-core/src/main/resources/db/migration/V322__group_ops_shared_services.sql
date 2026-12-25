-- V322: Multi-hospital group operations & shared services (ENT-01 / ENT-02 / ENT-03 / IND-23).
-- Inter-branch patient transfers, central contracts, shared-service requests and group benchmarks. Additive and idempotent.
-- Rollback note: drop schema groupops cascade and the groupops:*:* permissions/grants below.

CREATE SCHEMA IF NOT EXISTS groupops;

CREATE TABLE IF NOT EXISTS groupops.inter_branch_transfer (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_hospital_id  UUID NOT NULL,
    target_hospital_id  UUID NOT NULL,
    transfer_number     VARCHAR(60) NOT NULL,
    patient_id          UUID NOT NULL,
    reason              VARCHAR(600) NOT NULL,
    status              VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    requested_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    approved_at         TIMESTAMPTZ,
    completed_at        TIMESTAMPTZ,
    notes               VARCHAR(1000),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_inter_branch_transfer_number UNIQUE (transfer_number),
    CONSTRAINT chk_inter_branch_transfer_status
        CHECK (status IN ('REQUESTED', 'APPROVED', 'IN_TRANSIT', 'COMPLETED', 'CANCELLED'))
);
CREATE INDEX IF NOT EXISTS idx_inter_branch_transfer_lookup
    ON groupops.inter_branch_transfer (status, source_hospital_id, target_hospital_id);

CREATE TABLE IF NOT EXISTS groupops.central_contract (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id            UUID NOT NULL,
    contract_number     VARCHAR(80) NOT NULL,
    title               VARCHAR(255) NOT NULL,
    vendor_name         VARCHAR(200) NOT NULL,
    category            VARCHAR(120),
    value_inr           NUMERIC(14,2) NOT NULL DEFAULT 0,
    status              VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    valid_from          DATE,
    valid_until         DATE,
    notes               VARCHAR(600),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_central_contract_status
        CHECK (status IN ('DRAFT', 'ACTIVE', 'EXPIRED', 'CANCELLED'))
);
CREATE INDEX IF NOT EXISTS idx_central_contract_lookup
    ON groupops.central_contract (group_id, status);

CREATE TABLE IF NOT EXISTS groupops.shared_service_request (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id            UUID NOT NULL,
    hospital_id         UUID NOT NULL,
    service_type        VARCHAR(20) NOT NULL,
    title               VARCHAR(255) NOT NULL,
    requested_by        UUID,
    status              VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    requested_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at        TIMESTAMPTZ,
    notes               VARCHAR(600),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_shared_service_request_type
        CHECK (service_type IN ('FINANCE', 'HR', 'IT', 'PROCUREMENT', 'BIOMEDICAL', 'OTHER')),
    CONSTRAINT chk_shared_service_request_status
        CHECK (status IN ('OPEN', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'))
);
CREATE INDEX IF NOT EXISTS idx_shared_service_request_lookup
    ON groupops.shared_service_request (group_id, hospital_id, status);

CREATE TABLE IF NOT EXISTS groupops.group_benchmark (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id            UUID NOT NULL,
    hospital_id         UUID NOT NULL,
    metric_code         VARCHAR(80) NOT NULL,
    metric_name         VARCHAR(200) NOT NULL,
    period              VARCHAR(40) NOT NULL,
    value               NUMERIC(18,4) NOT NULL,
    unit                VARCHAR(40),
    notes               VARCHAR(600),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_group_benchmark UNIQUE (group_id, hospital_id, metric_code, period)
);
CREATE INDEX IF NOT EXISTS idx_group_benchmark_lookup
    ON groupops.group_benchmark (group_id, hospital_id, metric_code);

-- Permissions (domain:action:resource => groupops:read:ops, groupops:write:ops, groupops:approve:transfer).
INSERT INTO identity.permission (domain, action, resource, description)
VALUES
    ('groupops', 'read', 'ops', 'Read group transfers, central contracts, shared-service requests and benchmarks'),
    ('groupops', 'write', 'ops', 'Manage group transfers, central contracts, shared-service requests and benchmarks'),
    ('groupops', 'approve', 'transfer', 'Approve and progress inter-branch patient transfers')
ON CONFLICT (domain, action, resource) DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'groupops:read:ops'),
        ('SYSTEM_ADMIN', 'groupops:write:ops'),
        ('SYSTEM_ADMIN', 'groupops:approve:transfer'),
        ('HOSPITAL_ADMIN', 'groupops:read:ops'),
        ('HOSPITAL_ADMIN', 'groupops:write:ops'),
        ('HOSPITAL_ADMIN', 'groupops:approve:transfer'),
        ('GROUP_ADMIN', 'groupops:read:ops'),
        ('GROUP_ADMIN', 'groupops:write:ops'),
        ('GROUP_ADMIN', 'groupops:approve:transfer'),
        ('GROUP_AUDITOR', 'groupops:read:ops'),
        ('GROUP_AUDITOR', 'groupops:write:ops'),
        ('COO', 'groupops:read:ops'),
        ('COO', 'groupops:write:ops'),
        ('COO', 'groupops:approve:transfer'),
        ('CFO', 'groupops:read:ops'),
        ('CFO', 'groupops:write:ops'),
        ('FINANCE_MANAGER', 'groupops:read:ops'),
        ('FINANCE_MANAGER', 'groupops:write:ops')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
