-- V402: ERP, GST/IRP & TDS Filing Adapters
CREATE SCHEMA IF NOT EXISTS erpadapter;

CREATE TABLE IF NOT EXISTS erpadapter.erp_connection (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    erp_name VARCHAR(20) NOT NULL CHECK (erp_name IN ('TALLY', 'ZOHO', 'SAP', 'ORACLE', 'CUSTOM')),
    endpoint_url VARCHAR(400),
    credential_ref VARCHAR(200),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_erpadapter_connection_hospital
    ON erpadapter.erp_connection (hospital_id, status, erp_name);

CREATE TABLE IF NOT EXISTS erpadapter.export_batch (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    connection_id UUID REFERENCES erpadapter.erp_connection(id) ON DELETE SET NULL,
    batch_code VARCHAR(80) NOT NULL,
    export_type VARCHAR(20) NOT NULL CHECK (export_type IN ('GL', 'AP', 'AR', 'INVENTORY')),
    payload_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'EXPORTED', 'FAILED')),
    exported_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_erpadapter_export_batch_hospital
    ON erpadapter.export_batch (hospital_id, status, export_type);
CREATE INDEX IF NOT EXISTS idx_erpadapter_export_batch_connection
    ON erpadapter.export_batch (hospital_id, connection_id);

CREATE TABLE IF NOT EXISTS erpadapter.gst_submission (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    invoice_ref VARCHAR(120) NOT NULL,
    hsn_sac VARCHAR(20),
    taxable_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (taxable_inr >= 0),
    gst_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (gst_inr >= 0),
    irn VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'SUBMITTED', 'ACCEPTED', 'FAILED')),
    submitted_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_erpadapter_gst_submission_hospital
    ON erpadapter.gst_submission (hospital_id, status, invoice_ref);

CREATE TABLE IF NOT EXISTS erpadapter.irp_attempt (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    gst_submission_id UUID REFERENCES erpadapter.gst_submission(id) ON DELETE SET NULL,
    attempt_no INT NOT NULL DEFAULT 1,
    response_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED')),
    attempted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_erpadapter_irp_attempt_hospital
    ON erpadapter.irp_attempt (hospital_id, status, attempted_at);
CREATE INDEX IF NOT EXISTS idx_erpadapter_irp_attempt_submission
    ON erpadapter.irp_attempt (hospital_id, gst_submission_id);

CREATE TABLE IF NOT EXISTS erpadapter.tds_submission (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    quarter VARCHAR(12) NOT NULL,
    deductee_count INT NOT NULL DEFAULT 0 CHECK (deductee_count >= 0),
    tds_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (tds_inr >= 0),
    challan_ref VARCHAR(120),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'FILED', 'REVISED')),
    filed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_erpadapter_tds_submission_hospital
    ON erpadapter.tds_submission (hospital_id, status, quarter);

CREATE TABLE IF NOT EXISTS erpadapter.filing_attempt (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    filing_type VARCHAR(20) NOT NULL,
    reference_ref VARCHAR(120),
    response_json TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED')),
    attempted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_erpadapter_filing_attempt_hospital
    ON erpadapter.filing_attempt (hospital_id, status, filing_type, attempted_at);

CREATE TABLE IF NOT EXISTS erpadapter.erp_reconciliation (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    connection_id UUID REFERENCES erpadapter.erp_connection(id) ON DELETE SET NULL,
    period VARCHAR(20) NOT NULL,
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

CREATE INDEX IF NOT EXISTS idx_erpadapter_reconciliation_hospital
    ON erpadapter.erp_reconciliation (hospital_id, status, period);
CREATE INDEX IF NOT EXISTS idx_erpadapter_reconciliation_connection
    ON erpadapter.erp_reconciliation (hospital_id, connection_id);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'erpadapter', 'read', 'erp', 'Read ERP connections, export batches, GST/IRP submissions, TDS submissions, filing attempts and reconciliations'),
    (gen_random_uuid(), 'erpadapter', 'write', 'erp', 'Manage ERP connections, export batches and reconciliations'),
    (gen_random_uuid(), 'erpadapter', 'file', 'tax', 'Submit GST/IRP submissions, file TDS and record filing attempts')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'erpadapter:read:erp'),
        ('SYSTEM_ADMIN', 'erpadapter:write:erp'),
        ('SYSTEM_ADMIN', 'erpadapter:file:tax'),
        ('HOSPITAL_ADMIN', 'erpadapter:read:erp'),
        ('HOSPITAL_ADMIN', 'erpadapter:write:erp'),
        ('HOSPITAL_ADMIN', 'erpadapter:file:tax'),
        ('FINANCE_MANAGER', 'erpadapter:read:erp'),
        ('FINANCE_MANAGER', 'erpadapter:write:erp'),
        ('FINANCE_MANAGER', 'erpadapter:file:tax'),
        ('CFO', 'erpadapter:read:erp'),
        ('CFO', 'erpadapter:file:tax')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
