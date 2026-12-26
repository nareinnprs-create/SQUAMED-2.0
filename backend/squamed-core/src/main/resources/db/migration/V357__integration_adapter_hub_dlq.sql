-- V357: Integration Adapter Hub, DLQ & Webhooks
-- Adapter configs, runs, DLQ messages, replay jobs, webhook subscriptions/deliveries,
-- API clients and certification records.
CREATE SCHEMA IF NOT EXISTS adapterhub;

CREATE TABLE IF NOT EXISTS adapterhub.adapter_config (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    adapter_code VARCHAR(40) NOT NULL,
    adapter_name VARCHAR(160) NOT NULL,
    category VARCHAR(20) NOT NULL CHECK (category IN ('ABDM', 'NHCX', 'ESANJEEVANI', 'IRP', 'DLT', 'WHATSAPP', 'PAYMENT', 'LIS', 'PACS', 'RIS', 'ERP', 'DEVICE', 'BIOMETRIC')),
    mode VARCHAR(20) NOT NULL DEFAULT 'SANDBOX',
    endpoint_url VARCHAR(300),
    credential_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE', 'DEGRADED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_adapterhub_adapter_code UNIQUE (hospital_id, adapter_code)
);

CREATE INDEX IF NOT EXISTS idx_adapterhub_adapter_hospital
    ON adapterhub.adapter_config (hospital_id, category, status);

CREATE TABLE IF NOT EXISTS adapterhub.adapter_run (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    adapter_id UUID REFERENCES adapterhub.adapter_config(id) ON DELETE SET NULL,
    direction VARCHAR(20) NOT NULL CHECK (direction IN ('INBOUND', 'OUTBOUND')),
    request_ref VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'SUCCESS' CHECK (status IN ('SUCCESS', 'FAILED', 'RETRYING')),
    attempt INT NOT NULL DEFAULT 1 CHECK (attempt >= 1),
    latency_ms INT CHECK (latency_ms IS NULL OR latency_ms >= 0),
    error_message TEXT,
    ran_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_adapterhub_run_hospital
    ON adapterhub.adapter_run (hospital_id, status, ran_at DESC);
CREATE INDEX IF NOT EXISTS idx_adapterhub_run_adapter
    ON adapterhub.adapter_run (hospital_id, adapter_id);

CREATE TABLE IF NOT EXISTS adapterhub.dlq_message (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    adapter_code VARCHAR(40) NOT NULL,
    payload TEXT,
    error_reason TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RETRYING', 'RESOLVED', 'IGNORED')),
    retry_count INT NOT NULL DEFAULT 0 CHECK (retry_count >= 0),
    next_retry_at TIMESTAMPTZ,
    resolved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_adapterhub_dlq_hospital
    ON adapterhub.dlq_message (hospital_id, status, adapter_code);

CREATE TABLE IF NOT EXISTS adapterhub.replay_job (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    dlq_message_id UUID REFERENCES adapterhub.dlq_message(id) ON DELETE SET NULL,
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

CREATE INDEX IF NOT EXISTS idx_adapterhub_replay_hospital
    ON adapterhub.replay_job (hospital_id, status, requested_at DESC);

CREATE TABLE IF NOT EXISTS adapterhub.webhook_subscription (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    event_type VARCHAR(120) NOT NULL,
    callback_url VARCHAR(300) NOT NULL,
    secret_ref VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'PAUSED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_adapterhub_webhook_hospital
    ON adapterhub.webhook_subscription (hospital_id, status, event_type);

CREATE TABLE IF NOT EXISTS adapterhub.webhook_delivery (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    subscription_id UUID REFERENCES adapterhub.webhook_subscription(id) ON DELETE SET NULL,
    event_id VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'DELIVERED', 'FAILED')),
    attempts INT NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    delivered_at TIMESTAMPTZ,
    last_error TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_adapterhub_delivery_hospital
    ON adapterhub.webhook_delivery (hospital_id, status, subscription_id);

CREATE TABLE IF NOT EXISTS adapterhub.api_client (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    client_name VARCHAR(160) NOT NULL,
    client_id VARCHAR(120) NOT NULL,
    scopes VARCHAR(600),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'REVOKED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_adapterhub_client_hospital
    ON adapterhub.api_client (hospital_id, status);

CREATE TABLE IF NOT EXISTS adapterhub.certification_record (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    adapter_code VARCHAR(40) NOT NULL,
    certification_type VARCHAR(80) NOT NULL,
    certificate_ref VARCHAR(160),
    valid_until DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'CERTIFIED', 'EXPIRED')),
    verified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_adapterhub_cert_hospital
    ON adapterhub.certification_record (hospital_id, status, adapter_code);

INSERT INTO adapterhub.adapter_config (hospital_id, adapter_code, adapter_name, category, mode, credential_status, status)
VALUES
    ('d0000000-0000-4000-8000-000000000001', 'ADAPTER_ABDM', 'ABDM / ABHA Adapter', 'ABDM', 'SANDBOX', 'PENDING', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'ADAPTER_NHCX', 'NHCX Claims Adapter', 'NHCX', 'SANDBOX', 'PENDING', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'ADAPTER_ESANJEEVANI', 'eSanjeevani Teleconsult Adapter', 'ESANJEEVANI', 'SANDBOX', 'PENDING', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'ADAPTER_IRP', 'Insurance Repository (IRP) Adapter', 'IRP', 'SANDBOX', 'PENDING', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'ADAPTER_DLT', 'DLT SMS Template Adapter', 'DLT', 'SANDBOX', 'PENDING', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'ADAPTER_WHATSAPP', 'WhatsApp Business Adapter', 'WHATSAPP', 'SANDBOX', 'PENDING', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'ADAPTER_PAYMENT', 'Payment Gateway Adapter', 'PAYMENT', 'SANDBOX', 'PENDING', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'ADAPTER_LIS', 'LIS Analyzer Adapter', 'LIS', 'SANDBOX', 'PENDING', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'ADAPTER_PACS', 'PACS Imaging Adapter', 'PACS', 'SANDBOX', 'PENDING', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'ADAPTER_ERP', 'ERP Finance Adapter', 'ERP', 'SANDBOX', 'PENDING', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'ADAPTER_DEVICE', 'Medical Device Gateway Adapter', 'DEVICE', 'SANDBOX', 'PENDING', 'ACTIVE'),
    ('d0000000-0000-4000-8000-000000000001', 'ADAPTER_BIOMETRIC', 'Biometric Authentication Adapter', 'BIOMETRIC', 'SANDBOX', 'PENDING', 'ACTIVE')
ON CONFLICT (hospital_id, adapter_code) DO NOTHING;

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'adapterhub', 'read', 'hub', 'Read integration adapters, runs, DLQ, replays, webhooks, API clients and certifications'),
    (gen_random_uuid(), 'adapterhub', 'write', 'hub', 'Manage integration adapters, runs, DLQ, webhooks, API clients and certifications'),
    (gen_random_uuid(), 'adapterhub', 'manage', 'replay', 'Queue and manage DLQ replay jobs')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'adapterhub:read:hub'),
        ('SYSTEM_ADMIN', 'adapterhub:write:hub'),
        ('SYSTEM_ADMIN', 'adapterhub:manage:replay'),
        ('HOSPITAL_ADMIN', 'adapterhub:read:hub'),
        ('HOSPITAL_ADMIN', 'adapterhub:write:hub'),
        ('HOSPITAL_ADMIN', 'adapterhub:manage:replay'),
        ('DEPARTMENT_ADMIN', 'adapterhub:read:hub'),
        ('DEPARTMENT_ADMIN', 'adapterhub:write:hub'),
        ('DEPARTMENT_ADMIN', 'adapterhub:manage:replay'),
        ('DOCTOR', 'adapterhub:read:hub'),
        ('NURSE', 'adapterhub:read:hub'),
        ('FINANCE_MANAGER', 'adapterhub:read:hub'),
        ('FINANCE_MANAGER', 'adapterhub:write:hub'),
        ('IT_ADMIN', 'adapterhub:read:hub'),
        ('IT_ADMIN', 'adapterhub:write:hub'),
        ('IT_ADMIN', 'adapterhub:manage:replay')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
