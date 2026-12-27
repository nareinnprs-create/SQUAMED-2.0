-- V431: Inventory FEFO, Reorder & Stock-Billing Reconciliation Engine
CREATE SCHEMA IF NOT EXISTS inventoryengine;

CREATE TABLE IF NOT EXISTS inventoryengine.stock_item (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    item_code VARCHAR(60) NOT NULL,
    item_name VARCHAR(200) NOT NULL,
    location VARCHAR(120) NOT NULL,
    batch_no VARCHAR(80),
    expiry_date DATE,
    quantity NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (quantity >= 0),
    reorder_level NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (reorder_level >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('ACTIVE', 'QUARANTINED', 'EXPIRED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_inventoryengine_stock_item_hospital
    ON inventoryengine.stock_item (hospital_id, status, item_code);
CREATE INDEX IF NOT EXISTS idx_inventoryengine_stock_item_expiry
    ON inventoryengine.stock_item (hospital_id, item_code, expiry_date);

CREATE TABLE IF NOT EXISTS inventoryengine.fefo_allocation_run (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    request_ref VARCHAR(120) NOT NULL,
    item_code VARCHAR(60) NOT NULL,
    requested_qty NUMERIC(12, 2) NOT NULL CHECK (requested_qty > 0),
    allocated_qty NUMERIC(12, 2) NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'COMPLETED'
        CHECK (status IN ('COMPLETED', 'FAILED')),
    ran_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_inventoryengine_fefo_run_hospital
    ON inventoryengine.fefo_allocation_run (hospital_id, status, ran_at);
CREATE INDEX IF NOT EXISTS idx_inventoryengine_fefo_run_item
    ON inventoryengine.fefo_allocation_run (hospital_id, item_code);

CREATE TABLE IF NOT EXISTS inventoryengine.fefo_allocation_line (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    run_id UUID REFERENCES inventoryengine.fefo_allocation_run(id) ON DELETE SET NULL,
    stock_item_id UUID REFERENCES inventoryengine.stock_item(id) ON DELETE SET NULL,
    batch_no VARCHAR(80),
    expiry_date DATE,
    qty NUMERIC(12, 2) NOT NULL CHECK (qty >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'ALLOCATED'
        CHECK (status IN ('ALLOCATED', 'SHORT')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_inventoryengine_fefo_line_hospital
    ON inventoryengine.fefo_allocation_line (hospital_id, status);
CREATE INDEX IF NOT EXISTS idx_inventoryengine_fefo_line_run
    ON inventoryengine.fefo_allocation_line (hospital_id, run_id);
CREATE INDEX IF NOT EXISTS idx_inventoryengine_fefo_line_item
    ON inventoryengine.fefo_allocation_line (hospital_id, stock_item_id);

CREATE TABLE IF NOT EXISTS inventoryengine.reorder_suggestion (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    item_code VARCHAR(60) NOT NULL,
    location VARCHAR(120) NOT NULL,
    current_qty NUMERIC(12, 2) NOT NULL DEFAULT 0,
    reorder_level NUMERIC(12, 2) NOT NULL DEFAULT 0,
    suggested_qty NUMERIC(12, 2) NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN'
        CHECK (status IN ('OPEN', 'ORDERED', 'IGNORED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_inventoryengine_reorder_hospital
    ON inventoryengine.reorder_suggestion (hospital_id, status, item_code);
CREATE INDEX IF NOT EXISTS idx_inventoryengine_reorder_location
    ON inventoryengine.reorder_suggestion (hospital_id, location);

CREATE TABLE IF NOT EXISTS inventoryengine.expiry_quarantine (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    stock_item_id UUID REFERENCES inventoryengine.stock_item(id) ON DELETE SET NULL,
    item_code VARCHAR(60) NOT NULL,
    expiry_date DATE NOT NULL,
    quantity NUMERIC(12, 2) NOT NULL CHECK (quantity >= 0),
    status VARCHAR(20) NOT NULL DEFAULT 'QUARANTINED'
        CHECK (status IN ('QUARANTINED', 'DISCARDED', 'RELEASED')),
    actioned_by UUID,
    actioned_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_inventoryengine_quarantine_hospital
    ON inventoryengine.expiry_quarantine (hospital_id, status, expiry_date);
CREATE INDEX IF NOT EXISTS idx_inventoryengine_quarantine_item
    ON inventoryengine.expiry_quarantine (hospital_id, item_code);

CREATE TABLE IF NOT EXISTS inventoryengine.stock_billing_recon (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id UUID NOT NULL REFERENCES hospital_config.hospital(id),
    business_date DATE NOT NULL,
    stock_issued_value_inr NUMERIC(14, 2) NOT NULL DEFAULT 0,
    billed_value_inr NUMERIC(14, 2) NOT NULL DEFAULT 0,
    variance_inr NUMERIC(14, 2) NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN'
        CHECK (status IN ('OPEN', 'RECONCILED', 'VARIANCE')),
    reconciled_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    updated_by UUID,
    version BIGINT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_inventoryengine_recon_hospital
    ON inventoryengine.stock_billing_recon (hospital_id, status, business_date);

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'inventoryengine', 'read', 'inventory', 'Read inventory stock items, FEFO runs/lines, reorder suggestions, expiry quarantine and stock-billing reconciliation'),
    (gen_random_uuid(), 'inventoryengine', 'write', 'inventory', 'Manage inventory stock items, FEFO allocation, expiry quarantine and stock-billing reconciliation'),
    (gen_random_uuid(), 'inventoryengine', 'manage', 'reorder', 'Manage inventory reorder suggestions and ordering actions')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'inventoryengine:read:inventory'),
        ('SYSTEM_ADMIN', 'inventoryengine:write:inventory'),
        ('SYSTEM_ADMIN', 'inventoryengine:manage:reorder'),
        ('HOSPITAL_ADMIN', 'inventoryengine:read:inventory'),
        ('HOSPITAL_ADMIN', 'inventoryengine:write:inventory'),
        ('HOSPITAL_ADMIN', 'inventoryengine:manage:reorder'),
        ('PHARMACIST', 'inventoryengine:read:inventory'),
        ('PHARMACIST', 'inventoryengine:write:inventory'),
        ('PHARMACIST', 'inventoryengine:manage:reorder'),
        ('PROCUREMENT_OFFICER', 'inventoryengine:read:inventory'),
        ('PROCUREMENT_OFFICER', 'inventoryengine:write:inventory'),
        ('PROCUREMENT_OFFICER', 'inventoryengine:manage:reorder'),
        ('NURSE', 'inventoryengine:read:inventory'),
        ('NURSE', 'inventoryengine:write:inventory'),
        ('BILLING_STAFF', 'inventoryengine:read:inventory'),
        ('BILLING_STAFF', 'inventoryengine:write:inventory'),
        ('FINANCE_MANAGER', 'inventoryengine:read:inventory'),
        ('FINANCE_MANAGER', 'inventoryengine:manage:reorder'),
        ('READ_ONLY_VIEWER', 'inventoryengine:read:inventory')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
