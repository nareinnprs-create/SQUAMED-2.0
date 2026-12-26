-- V395: Vendor Portal & Supply Depth - GeM/Tender/PO/GRN/ITC/Forecast
CREATE SCHEMA IF NOT EXISTS vendordepth;

CREATE TABLE IF NOT EXISTS vendordepth.vendor_portal_account (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    vendor_name VARCHAR(200) NOT NULL,
    gstin VARCHAR(20),
    drug_licence_no VARCHAR(80),
    email VARCHAR(160),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'SUSPENDED')),
    approved_by UUID REFERENCES identity.user(id),
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_vendordepth_vendor_hospital
    ON vendordepth.vendor_portal_account (hospital_id, status);

CREATE TABLE IF NOT EXISTS vendordepth.gem_tender (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    gem_ref VARCHAR(120) NOT NULL,
    title VARCHAR(300) NOT NULL,
    category VARCHAR(120),
    estimated_value_inr NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (estimated_value_inr >= 0),
    closing_date DATE,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'PUBLISHED', 'AWARDED', 'CANCELLED')),
    awarded_vendor VARCHAR(200),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_vendordepth_tender_hospital
    ON vendordepth.gem_tender (hospital_id, status, closing_date);

CREATE TABLE IF NOT EXISTS vendordepth.purchase_order (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    po_no VARCHAR(120) NOT NULL,
    vendor_name VARCHAR(200) NOT NULL,
    item_name VARCHAR(200) NOT NULL,
    quantity NUMERIC(12, 2) NOT NULL CHECK (quantity >= 0),
    rate_inr NUMERIC(14, 2) NOT NULL CHECK (rate_inr >= 0),
    total_inr NUMERIC(14, 2) NOT NULL CHECK (total_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'APPROVED', 'ISSUED', 'RECEIVED', 'CANCELLED')),
    approved_by UUID REFERENCES identity.user(id),
    approved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_vendordepth_po_hospital
    ON vendordepth.purchase_order (hospital_id, status);

CREATE TABLE IF NOT EXISTS vendordepth.goods_receipt_note (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    grn_no VARCHAR(120) NOT NULL,
    po_id UUID REFERENCES vendordepth.purchase_order(id) ON DELETE SET NULL,
    received_date DATE NOT NULL,
    accepted_qty NUMERIC(12, 2) NOT NULL CHECK (accepted_qty >= 0),
    rejected_qty NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (rejected_qty >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'RECEIVED' CHECK (status IN ('RECEIVED', 'VERIFIED', 'DISCREPANCY')),
    verified_by UUID REFERENCES identity.user(id),
    verified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_vendordepth_grn_hospital
    ON vendordepth.goods_receipt_note (hospital_id, status, received_date);
CREATE INDEX IF NOT EXISTS idx_vendordepth_grn_po
    ON vendordepth.goods_receipt_note (hospital_id, po_id);

CREATE TABLE IF NOT EXISTS vendordepth.purchase_return_note (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    grn_id UUID REFERENCES vendordepth.goods_receipt_note(id) ON DELETE SET NULL,
    item_name VARCHAR(200) NOT NULL,
    quantity NUMERIC(12, 2) NOT NULL CHECK (quantity > 0),
    credit_note_inr NUMERIC(14, 2) CHECK (credit_note_inr IS NULL OR credit_note_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' CHECK (status IN ('REQUESTED', 'APPROVED', 'CREDITED', 'REJECTED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_vendordepth_return_hospital
    ON vendordepth.purchase_return_note (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_vendordepth_return_grn
    ON vendordepth.purchase_return_note (hospital_id, grn_id);

CREATE TABLE IF NOT EXISTS vendordepth.itc_claim (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    period VARCHAR(40) NOT NULL,
    books_tax_inr NUMERIC(14, 2) NOT NULL CHECK (books_tax_inr >= 0),
    portal_tax_inr NUMERIC(14, 2) NOT NULL CHECK (portal_tax_inr >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'MATCHED', 'MISMATCH', 'RECONCILED')),
    reconciled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_vendordepth_itc_hospital
    ON vendordepth.itc_claim (hospital_id, status, period);

CREATE TABLE IF NOT EXISTS vendordepth.expiry_alert (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    item_name VARCHAR(200) NOT NULL,
    batch_no VARCHAR(80),
    expiry_date DATE NOT NULL,
    quantity NUMERIC(12, 2) NOT NULL CHECK (quantity >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'ACTIONED', 'DISCARDED')),
    actioned_by UUID REFERENCES identity.user(id),
    actioned_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_vendordepth_expiry_hospital
    ON vendordepth.expiry_alert (hospital_id, status, expiry_date);

CREATE TABLE IF NOT EXISTS vendordepth.stock_forecast (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    item_name VARCHAR(200) NOT NULL,
    period VARCHAR(40) NOT NULL,
    forecast_qty NUMERIC(12, 2) NOT NULL CHECK (forecast_qty >= 0),
    actual_qty NUMERIC(12, 2) CHECK (actual_qty IS NULL OR actual_qty >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'GENERATED' CHECK (status IN ('GENERATED', 'REVIEWED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_vendordepth_forecast_hospital
    ON vendordepth.stock_forecast (hospital_id, status, period);

CREATE TABLE IF NOT EXISTS vendordepth.cold_chain_excursion (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    location VARCHAR(200) NOT NULL,
    min_temp_c NUMERIC(5, 2) NOT NULL,
    max_temp_c NUMERIC(5, 2) NOT NULL,
    action_taken TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RESOLVED')),
    resolved_by UUID REFERENCES identity.user(id),
    resolved_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_vendordepth_cold_chain_hospital
    ON vendordepth.cold_chain_excursion (hospital_id, status);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'vendordepth', 'read', 'supply', 'Read vendor portal accounts, GeM tenders, purchase orders, GRNs, returns, ITC claims, expiry alerts, forecasts and cold chain excursions'),
    (gen_random_uuid(), 'vendordepth', 'write', 'supply', 'Manage GeM tenders, purchase orders, GRNs, returns, ITC claims, expiry alerts, forecasts and cold chain excursions'),
    (gen_random_uuid(), 'vendordepth', 'manage', 'vendor', 'Register, approve, reject and suspend vendor portal accounts')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'vendordepth:read:supply'),
        ('SYSTEM_ADMIN', 'vendordepth:write:supply'),
        ('SYSTEM_ADMIN', 'vendordepth:manage:vendor'),
        ('HOSPITAL_ADMIN', 'vendordepth:read:supply'),
        ('HOSPITAL_ADMIN', 'vendordepth:write:supply'),
        ('HOSPITAL_ADMIN', 'vendordepth:manage:vendor'),
        ('PROCUREMENT_OFFICER', 'vendordepth:read:supply'),
        ('PROCUREMENT_OFFICER', 'vendordepth:write:supply'),
        ('PROCUREMENT_OFFICER', 'vendordepth:manage:vendor'),
        ('PHARMACIST', 'vendordepth:read:supply'),
        ('PHARMACIST', 'vendordepth:write:supply'),
        ('FINANCE_MANAGER', 'vendordepth:read:supply'),
        ('FINANCE_MANAGER', 'vendordepth:write:supply'),
        ('CSSD_TECHNICIAN', 'vendordepth:read:supply'),
        ('CSSD_TECHNICIAN', 'vendordepth:write:supply')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
