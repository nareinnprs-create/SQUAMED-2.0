-- V277: surgical consumables/implants stock-to-OT-to-billing chain + permissions and role grants
-- for the Indian pharmacy/stores/procurement audit. Additive and idempotent.
-- Rollback note: drop schema supplychain and delete the new identity.permission rows to revert.

CREATE SCHEMA IF NOT EXISTS supplychain;

CREATE TABLE IF NOT EXISTS supplychain.consumable_stock (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id      UUID NOT NULL,
    item_code        VARCHAR(60) NOT NULL,
    item_name        VARCHAR(200) NOT NULL,
    category         VARCHAR(30) NOT NULL DEFAULT 'CONSUMABLE',
    batch_number     VARCHAR(100),
    serial_number    VARCHAR(120),
    lot_number       VARCHAR(120),
    catalog_number   VARCHAR(120),
    manufacturer     VARCHAR(200),
    expiry_date      DATE,
    quantity_on_hand INTEGER NOT NULL DEFAULT 0,
    unit_price       NUMERIC(12,2) NOT NULL DEFAULT 0,
    gst_rate         NUMERIC(5,2) NOT NULL DEFAULT 5.00,
    hsn_code         VARCHAR(12),
    barcode          VARCHAR(100),
    location         VARCHAR(120),
    vendor_id        UUID,
    is_implant       BOOLEAN NOT NULL DEFAULT FALSE,
    active           BOOLEAN NOT NULL DEFAULT TRUE,
    notes            VARCHAR(600),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by       UUID,
    updated_by       UUID,
    version          BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_consumable_stock_hospital ON supplychain.consumable_stock (hospital_id, item_code);
CREATE INDEX IF NOT EXISTS idx_consumable_stock_barcode ON supplychain.consumable_stock (hospital_id, barcode);

CREATE TABLE IF NOT EXISTS supplychain.ot_issue (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    issue_number        VARCHAR(60) NOT NULL,
    surgery_schedule_id UUID NOT NULL,
    patient_id          UUID,
    admission_id        UUID,
    theatre             VARCHAR(120),
    issued_by           UUID,
    issued_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status              VARCHAR(20) NOT NULL DEFAULT 'ISSUED',
    notes               VARCHAR(600),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ot_issue_hospital ON supplychain.ot_issue (hospital_id, surgery_schedule_id);

CREATE TABLE IF NOT EXISTS supplychain.ot_issue_line (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    issue_id        UUID NOT NULL,
    consumable_id   UUID NOT NULL,
    item_code       VARCHAR(60) NOT NULL,
    item_name       VARCHAR(200) NOT NULL,
    category        VARCHAR(30) NOT NULL DEFAULT 'CONSUMABLE',
    batch_number    VARCHAR(100),
    serial_number   VARCHAR(120),
    lot_number      VARCHAR(120),
    catalog_number  VARCHAR(120),
    manufacturer    VARCHAR(200),
    expiry_date     DATE,
    quantity        INTEGER NOT NULL,
    unit_price      NUMERIC(12,2) NOT NULL DEFAULT 0,
    gst_rate        NUMERIC(5,2) NOT NULL DEFAULT 5.00,
    hsn_code        VARCHAR(12),
    is_implant      BOOLEAN NOT NULL DEFAULT FALSE,
    billed          BOOLEAN NOT NULL DEFAULT FALSE,
    charge_id       UUID,
    invoice_id      UUID,
    billed_at       TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by      UUID,
    updated_by      UUID,
    version         BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_ot_issue_line_issue ON supplychain.ot_issue_line (issue_id);

CREATE TABLE IF NOT EXISTS supplychain.implant_trace (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hospital_id         UUID NOT NULL,
    consumable_id       UUID,
    issue_line_id       UUID,
    surgery_schedule_id UUID NOT NULL,
    patient_id          UUID,
    implant_name        VARCHAR(255) NOT NULL,
    item_code           VARCHAR(60),
    serial_number       VARCHAR(120),
    lot_number          VARCHAR(120),
    catalog_number      VARCHAR(120),
    manufacturer        VARCHAR(200),
    expiry_date         DATE,
    quantity            INTEGER NOT NULL DEFAULT 1,
    implanted_by        UUID,
    implanted_at        TIMESTAMPTZ,
    charge_id           UUID,
    invoice_id          UUID,
    billing_status      VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    notes               VARCHAR(600),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by          UUID,
    updated_by          UUID,
    version             BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX IF NOT EXISTS idx_implant_trace_hospital ON supplychain.implant_trace (hospital_id, surgery_schedule_id);
CREATE INDEX IF NOT EXISTS idx_implant_trace_patient ON supplychain.implant_trace (patient_id);

-- ---------------- Permissions ----------------
INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'pharmacy', 'manage', 'regulatory', 'Manage drug licences, recalls, expiry returns and distributor credit terms'),
    (gen_random_uuid(), 'pharmacy', 'write', 'opd_sale', 'Create OPD pharmacy sales, returns and counter shifts'),
    (gen_random_uuid(), 'pharmacy', 'read', 'opd_sale', 'Read OPD pharmacy sales, returns and counter shifts'),
    (gen_random_uuid(), 'pharmacy', 'approve', 'substitution', 'Doctor approval for Jan Aushadhi / generic drug substitution'),
    (gen_random_uuid(), 'supplychain', 'read', 'consumable', 'Read surgical consumables, implants and OT issues'),
    (gen_random_uuid(), 'supplychain', 'write', 'consumable', 'Manage surgical consumables, implants and OT issue/billing'),
    (gen_random_uuid(), 'ops', 'manage', 'gst_itc', 'Reconcile GST purchase invoices and claim/reverse ITC'),
    (gen_random_uuid(), 'ops', 'manage', 'vendor_portal', 'Manage vendor portal access and automated scorecards')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'pharmacy:manage:regulatory'),
        ('HOSPITAL_ADMIN', 'pharmacy:manage:regulatory'),
        ('PHARMACIST', 'pharmacy:manage:regulatory'),
        ('PHARMACIST', 'pharmacy:write:opd_sale'),
        ('PHARMACIST', 'pharmacy:read:opd_sale'),
        ('CASHIER', 'pharmacy:write:opd_sale'),
        ('CASHIER', 'pharmacy:read:opd_sale'),
        ('CASHIER', 'pharmacy:read:stock'),
        ('BILLING_STAFF', 'pharmacy:read:opd_sale'),
        ('HOSPITAL_ADMIN', 'pharmacy:read:opd_sale'),
        ('DOCTOR', 'pharmacy:read:opd_sale'),
        ('NURSE', 'pharmacy:read:opd_sale'),
        ('READ_ONLY_VIEWER', 'pharmacy:read:opd_sale'),
        ('SYSTEM_ADMIN', 'pharmacy:approve:substitution'),
        ('HOSPITAL_ADMIN', 'pharmacy:approve:substitution'),
        ('DOCTOR', 'pharmacy:approve:substitution'),
        ('SURGEON', 'pharmacy:approve:substitution'),
        ('ANAESTHESIOLOGIST', 'pharmacy:approve:substitution'),

        ('SYSTEM_ADMIN', 'supplychain:read:consumable'),
        ('SYSTEM_ADMIN', 'supplychain:write:consumable'),
        ('HOSPITAL_ADMIN', 'supplychain:read:consumable'),
        ('HOSPITAL_ADMIN', 'supplychain:write:consumable'),
        ('PHARMACIST', 'supplychain:read:consumable'),
        ('PHARMACIST', 'supplychain:write:consumable'),
        ('PROCUREMENT_OFFICER', 'supplychain:read:consumable'),
        ('PROCUREMENT_OFFICER', 'supplychain:write:consumable'),
        ('SURGEON', 'supplychain:read:consumable'),
        ('SURGEON', 'supplychain:write:consumable'),
        ('ANAESTHESIOLOGIST', 'supplychain:read:consumable'),
        ('NURSE', 'supplychain:read:consumable'),
        ('NURSE', 'supplychain:write:consumable'),
        ('CSSD_TECHNICIAN', 'supplychain:read:consumable'),
        ('BILLING_STAFF', 'supplychain:read:consumable'),
        ('READ_ONLY_VIEWER', 'supplychain:read:consumable'),

        ('SYSTEM_ADMIN', 'ops:manage:gst_itc'),
        ('HOSPITAL_ADMIN', 'ops:manage:gst_itc'),
        ('PROCUREMENT_OFFICER', 'ops:manage:gst_itc'),
        ('FINANCE_MANAGER', 'ops:manage:gst_itc'),
        ('CFO', 'ops:manage:gst_itc'),
        ('BILLING_STAFF', 'ops:manage:gst_itc'),

        ('SYSTEM_ADMIN', 'ops:manage:vendor_portal'),
        ('HOSPITAL_ADMIN', 'ops:manage:vendor_portal'),
        ('PROCUREMENT_OFFICER', 'ops:manage:vendor_portal'),

        ('PHARMACIST', 'ops:read:ops'),
        ('PHARMACIST', 'ops:write:procurement'),
        ('PHARMACIST', 'ops:write:cssd'),
        ('SURGEON', 'ops:write:cssd'),
        ('ANAESTHESIOLOGIST', 'ops:write:cssd'),
        ('NURSE', 'ops:read:ops'),
        ('HOSPITAL_ADMIN', 'ops:read:ops'),
        ('HOSPITAL_ADMIN', 'ops:write:procurement'),
        ('HOSPITAL_ADMIN', 'ops:write:cssd'),
        ('FINANCE_MANAGER', 'ops:read:ops'),
        ('FINANCE_MANAGER', 'ops:write:procurement'),
        ('BILLING_STAFF', 'ops:read:ops'),
        ('BILLING_STAFF', 'ops:write:procurement'),
        ('CASHIER', 'billing:read:invoice'),
        ('CASHIER', 'billing:collect:payment')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
