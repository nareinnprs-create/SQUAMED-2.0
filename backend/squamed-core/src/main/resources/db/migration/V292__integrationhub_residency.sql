-- V292: G2 India integration hub registry/probes and G3 India data residency controls.
-- Additive and idempotent. Rollback note: drop schema integration_hub cascade and permissions.

CREATE SCHEMA IF NOT EXISTS integration_hub;

CREATE TABLE IF NOT EXISTS integration_hub.ih_integration (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID,
    code                  VARCHAR(60) NOT NULL,
    name                  VARCHAR(200) NOT NULL,
    category              VARCHAR(60) NOT NULL,
    provider              VARCHAR(120) NOT NULL,
    mode                  VARCHAR(20) NOT NULL DEFAULT 'SANDBOX',
    enabled               BOOLEAN NOT NULL DEFAULT TRUE,
    base_url              VARCHAR(500),
    config                JSONB NOT NULL DEFAULT '{}'::jsonb,
    secret_ref            VARCHAR(200),
    health_path           VARCHAR(200),
    last_probe_at         TIMESTAMPTZ,
    last_probe_ok         BOOLEAN,
    last_probe_latency_ms INTEGER,
    last_error            TEXT,
    notes                 TEXT,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_ih_integration_scope_code
    ON integration_hub.ih_integration (COALESCE(hospital_id, '00000000-0000-0000-0000-000000000000'::uuid), code);

CREATE TABLE IF NOT EXISTS integration_hub.ih_probe_log (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id     UUID,
    integration_code VARCHAR(60) NOT NULL,
    mode            VARCHAR(20) NOT NULL,
    status          VARCHAR(30) NOT NULL,
    http_status     INTEGER,
    latency_ms      INTEGER,
    detail          TEXT,
    probed_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    probed_by       UUID,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ih_probe_log_code ON integration_hub.ih_probe_log (integration_code, probed_at DESC);

CREATE TABLE IF NOT EXISTS integration_hub.ih_residency_policy (
    id                    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id           UUID,
    jurisdiction          VARCHAR(20) NOT NULL DEFAULT 'IN',
    region                VARCHAR(60) NOT NULL DEFAULT 'ap-south-1',
    deployment_mode       VARCHAR(40) NOT NULL DEFAULT 'CLOUD',
    cross_border_allowed  BOOLEAN NOT NULL DEFAULT FALSE,
    retention_days        INTEGER NOT NULL DEFAULT 3650,
    encryption_at_rest    VARCHAR(60) NOT NULL DEFAULT 'AES-256',
    key_reference         VARCHAR(200),
    backup_region         VARCHAR(60),
    status                VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    notes                 TEXT,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by            UUID,
    updated_by            UUID,
    version               BIGINT NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_ih_residency_policy_scope
    ON integration_hub.ih_residency_policy (COALESCE(hospital_id, '00000000-0000-0000-0000-000000000000'::uuid));

CREATE TABLE IF NOT EXISTS integration_hub.ih_data_route (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id    UUID,
    data_class     VARCHAR(80) NOT NULL,
    destination    VARCHAR(160) NOT NULL,
    region         VARCHAR(60) NOT NULL DEFAULT 'ap-south-1',
    provider       VARCHAR(120),
    allowed        BOOLEAN NOT NULL DEFAULT TRUE,
    encryption     VARCHAR(60) NOT NULL DEFAULT 'TLS1.3+AES-256',
    notes          TEXT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by     UUID,
    updated_by     UUID,
    version        BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ih_data_route_scope ON integration_hub.ih_data_route (hospital_id, data_class);

INSERT INTO integration_hub.ih_residency_policy
    (hospital_id, jurisdiction, region, deployment_mode, cross_border_allowed, retention_days, encryption_at_rest, backup_region, status, notes)
SELECT NULL, 'IN', 'ap-south-1', 'CLOUD', FALSE, 3650, 'AES-256', 'ap-south-1', 'ACTIVE',
       'India-first policy. Cloudflare has no India region; strict residency requires Neon Mumbai/on-prem deployment.'
WHERE NOT EXISTS (SELECT 1 FROM integration_hub.ih_residency_policy WHERE hospital_id IS NULL);

WITH routes(data_class, destination, region, provider, allowed, notes) AS (
    VALUES
        ('CLINICAL',   'squamed-postgres', 'ap-south-1', 'Postgres/Neon Mumbai', TRUE,  'Patient and clinical records stay in-region'),
        ('IDENTITY',   'squamed-postgres', 'ap-south-1', 'Postgres/Neon Mumbai', TRUE,  'Identity, SSO and session data stay in-region'),
        ('AUDIT',      'squamed-audit-worm', 'ap-south-1', 'S3-compatible object lock', TRUE, '10-year WORM audit archive'),
        ('BILLING',    'squamed-postgres', 'ap-south-1', 'Postgres/Neon Mumbai', TRUE,  'Invoices, GST and payment references'),
        ('DOCUMENTS',  'squamed-object-storage', 'ap-south-1', 'S3-compatible storage', TRUE, 'Patient documents and reports'),
        ('ANALYTICS',  'squamed-warehouse', 'ap-south-1', 'Postgres analytics staging', TRUE, 'De-identified reporting warehouse'),
        ('AI_EXTERNAL','external-ai-provider', 'global', 'Third-party model', FALSE, 'Disabled unless sovereign override with explicit consent'),
        ('TELEMETRY',  'otlp-collector', 'ap-south-1', 'Self-hosted collector', TRUE, 'No PII in traces/metrics; collector pinned in-region')
)
INSERT INTO integration_hub.ih_data_route (hospital_id, data_class, destination, region, provider, allowed, notes)
SELECT NULL, r.data_class, r.destination, r.region, r.provider, r.allowed, r.notes
FROM routes r
WHERE NOT EXISTS (
    SELECT 1 FROM integration_hub.ih_data_route d
    WHERE d.hospital_id IS NULL AND d.data_class = r.data_class
);

WITH specs(code, name, category, provider, mode, health_path, notes) AS (
    VALUES
        ('ABDM',         'ABDM Gateway (HIP/HIU)',        'GOVERNMENT', 'National Health Authority', 'SANDBOX', '/v0.5/health', 'ABDM sandbox/live gateway; requires HIP/HIU credentials'),
        ('ABHA',         'ABHA (Ayushman Bharat Health Account)', 'GOVERNMENT', 'National Health Authority', 'SANDBOX', '/v0.5/health', 'ABHA verify/link adapter; sandbox fallback'),
        ('HFR',          'Health Facility Registry (HFR)', 'GOVERNMENT', 'National Health Authority', 'SANDBOX', '/api/v1/health', 'Facility registry lookup and sync'),
        ('HPR',          'Healthcare Professionals Registry (HPR)', 'GOVERNMENT', 'National Health Authority', 'SANDBOX', '/api/v1/health', 'Practitioner registration lookup'),
        ('NHCX',         'NHCX Claims Exchange',          'INSURANCE',  'National Health Authority', 'SANDBOX', '/api/v1/health', 'Claim bundle exchange adapter'),
        ('ESANJEEVANI',  'eSanjeevani Teleconsultation',   'TELEMEDICINE', 'Ministry of Health & Family Welfare', 'SANDBOX', '/api/v1/health', 'Referral and teleconsultation adapter'),
        ('IRP',          'IRP / GSTN e-Invoice',           'TAX',        'GSTN / GSP', 'SANDBOX', '/api/v1/health', 'IRP submission hook; GSP credentials required for live'),
        ('UPI',          'UPI / PSP Collections',          'PAYMENTS',   'NPCI / PSP', 'SANDBOX', '/api/v1/health', 'UPI collect and status adapter'),
        ('SMS',          'SMS Gateway (DLT/Twilio/HTTP)',  'MESSAGING',  'Telecom/DLT', 'SANDBOX', '/', 'DLT-registered sender and template headers required'),
        ('WHATSAPP',     'WhatsApp Cloud API',             'MESSAGING',  'Meta / BSP', 'SANDBOX', '/', 'WABA sender and template approval required'),
        ('EMAIL',        'SMTP Email',                     'MESSAGING',  'SMTP provider', 'SANDBOX', '/', 'SMTP host/credentials required for live'),
        ('PACS',         'PACS / DICOMweb',                'IMAGING',    'Orthanc/DICOM', 'SANDBOX', '/system', 'DICOM study store and worklist adapter'),
        ('LIS',          'Laboratory Information System (HL7 MLLP)', 'LAB', 'LIS/HL7', 'SANDBOX', NULL, 'MLLP host:port analyzer/lab interface')
)
INSERT INTO integration_hub.ih_integration
    (hospital_id, code, name, category, provider, mode, enabled, health_path, notes)
SELECT NULL, s.code, s.name, s.category, s.provider, s.mode, TRUE, s.health_path, s.notes
FROM specs s
WHERE NOT EXISTS (
    SELECT 1 FROM integration_hub.ih_integration i
    WHERE i.hospital_id IS NULL AND i.code = s.code
);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'integrationhub', 'read',    'integration', 'Read India integration hub registry, health and payloads'),
    (gen_random_uuid(), 'integrationhub', 'manage',  'integration', 'Configure India integration adapters'),
    (gen_random_uuid(), 'integrationhub', 'probe',   'integration', 'Run integration adapter health probes'),
    (gen_random_uuid(), 'integrationhub', 'read',    'residency',   'Read India data residency status, policies and data routes'),
    (gen_random_uuid(), 'integrationhub', 'manage',  'residency',   'Manage India data residency policy and data routes')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM identity.role r
JOIN identity.permission p ON p.domain = 'integrationhub'
WHERE r.name IN ('SYSTEM_ADMIN', 'HOSPITAL_ADMIN')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM identity.role r
JOIN identity.permission p ON p.domain = 'integrationhub' AND p.action = 'read'
WHERE r.name IN ('READ_ONLY_VIEWER', 'CMO', 'QMS_OFFICER', 'GROUP_AUDITOR', 'COO')
ON CONFLICT DO NOTHING;
