-- V352: Supply Chain Compliance Plus.
-- Vendor qualification, tenders, rate contracts, GRNs, purchase returns,
-- cold-chain logs, implant consignments and ITC reconciliation. Additive and idempotent.
-- Rollback note: drop schema supplyplus cascade and the supplyplus:*:* permissions/grants below.
CREATE SCHEMA IF NOT EXISTS supplyplus;

CREATE TABLE IF NOT EXISTS supplyplus.vendor_qualification (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    vendor_name VARCHAR(200) NOT NULL,
    gstin VARCHAR(20),
    drug_licence_no VARCHAR(120),
    licence_valid_until DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'VERIFIED', 'REJECTED', 'EXPIRED')),
    verified_by UUID,
    verified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_supplyplus_vendor_hospital
    ON supplyplus.vendor_qualification (hospital_id, status);

CREATE TABLE IF NOT EXISTS supplyplus.tender_record (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    tender_no VARCHAR(80) NOT NULL,
    title VARCHAR(255) NOT NULL,
    category VARCHAR(120),
    estimated_value_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (estimated_value_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED', 'EVALUATED', 'AWARDED', 'CANCELLED')),
    closing_date DATE,
    awarded_vendor VARCHAR(200),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_supplyplus_tender_hospital
    ON supplyplus.tender_record (hospital_id, status);

CREATE TABLE IF NOT EXISTS supplyplus.rate_contract (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    vendor_name VARCHAR(200) NOT NULL,
    item_name VARCHAR(200) NOT NULL,
    rate_inr NUMERIC(14, 2) NOT NULL CHECK (rate_inr >= 0),
    valid_from DATE NOT NULL,
    valid_until DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'EXPIRED', 'TERMINATED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_supplyplus_rate_contract_dates CHECK (valid_until >= valid_from)
);

CREATE INDEX IF NOT EXISTS idx_supplyplus_rate_contract_hospital
    ON supplyplus.rate_contract (hospital_id, status);

CREATE TABLE IF NOT EXISTS supplyplus.grn_record (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    grn_no VARCHAR(80) NOT NULL,
    po_no VARCHAR(80),
    vendor_name VARCHAR(200) NOT NULL,
    received_date DATE NOT NULL,
    total_value_inr NUMERIC(14, 2) NOT NULL CHECK (total_value_inr >= 0),
    gst_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (gst_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'RECEIVED' CHECK (status IN ('RECEIVED', 'VERIFIED', 'DISCREPANCY')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_supplyplus_grn_hospital
    ON supplyplus.grn_record (hospital_id, status);

CREATE TABLE IF NOT EXISTS supplyplus.purchase_return (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    grn_id UUID REFERENCES supplyplus.grn_record (id) ON DELETE SET NULL,
    item_name VARCHAR(200) NOT NULL,
    quantity NUMERIC(12, 2) NOT NULL CHECK (quantity > 0),
    reason VARCHAR(600),
    credit_note_inr NUMERIC(14, 2) CHECK (credit_note_inr IS NULL OR credit_note_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'APPROVED', 'CREDITED', 'REJECTED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_supplyplus_return_hospital
    ON supplyplus.purchase_return (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_supplyplus_return_grn
    ON supplyplus.purchase_return (hospital_id, grn_id);

CREATE TABLE IF NOT EXISTS supplyplus.cold_chain_log (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    location VARCHAR(160) NOT NULL,
    min_temp_c NUMERIC(5, 2) NOT NULL,
    max_temp_c NUMERIC(5, 2) NOT NULL,
    recorded_at TIMESTAMPTZ NOT NULL,
    excursion BOOLEAN NOT NULL DEFAULT FALSE,
    action_taken TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'OK' CHECK (status IN ('OK', 'EXCURSION', 'RESOLVED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT chk_supplyplus_cold_chain_range CHECK (max_temp_c >= min_temp_c)
);

CREATE INDEX IF NOT EXISTS idx_supplyplus_cold_chain_hospital
    ON supplyplus.cold_chain_log (hospital_id, status, recorded_at);

CREATE TABLE IF NOT EXISTS supplyplus.implant_consignment (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    vendor_name VARCHAR(200) NOT NULL,
    item_name VARCHAR(200) NOT NULL,
    batch_no VARCHAR(100),
    quantity INT NOT NULL CHECK (quantity > 0),
    consumed_qty INT NOT NULL DEFAULT 0 CHECK (consumed_qty >= 0 AND consumed_qty <= quantity),
    status VARCHAR(20) NOT NULL DEFAULT 'CONSIGNED' CHECK (status IN ('CONSIGNED', 'PARTIAL', 'SETTLED', 'RETURNED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_supplyplus_consignment_hospital
    ON supplyplus.implant_consignment (hospital_id, status);

CREATE TABLE IF NOT EXISTS supplyplus.itc_reconciliation (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL,
    period VARCHAR(20) NOT NULL,
    books_tax_inr NUMERIC(14, 2) NOT NULL CHECK (books_tax_inr >= 0),
    portal_tax_inr NUMERIC(14, 2) NOT NULL CHECK (portal_tax_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'MATCHED', 'MISMATCH', 'RECONCILED')),
    mismatch_inr NUMERIC(14, 2),
    reconciled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_supplyplus_itc_hospital
    ON supplyplus.itc_reconciliation (hospital_id, status, period);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'supplyplus', 'read', 'case', 'Read supply chain compliance vendors, tenders, rate contracts, GRNs, returns, cold chain, consignments and ITC'),
    (gen_random_uuid(), 'supplyplus', 'write', 'case', 'Manage supply chain compliance tenders, rate contracts, GRNs, returns, cold chain, consignments and ITC'),
    (gen_random_uuid(), 'supplyplus', 'manage', 'vendor', 'Verify and manage vendor qualification records')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'supplyplus:read:case'),
        ('SYSTEM_ADMIN', 'supplyplus:write:case'),
        ('SYSTEM_ADMIN', 'supplyplus:manage:vendor'),
        ('HOSPITAL_ADMIN', 'supplyplus:read:case'),
        ('HOSPITAL_ADMIN', 'supplyplus:write:case'),
        ('HOSPITAL_ADMIN', 'supplyplus:manage:vendor'),
        ('PHARMACIST', 'supplyplus:read:case'),
        ('PHARMACIST', 'supplyplus:write:case'),
        ('PHARMACIST', 'supplyplus:manage:vendor')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
