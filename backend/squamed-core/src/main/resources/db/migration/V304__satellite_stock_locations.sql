-- V304: satellite pharmacy stock locations under the main pharmacy (ED/department sub-stores)
-- plus permissions for satellite stock transfer and dispensing. Additive and idempotent.
-- Rollback note: drop table pharmacy.stock_location and delete the added permission/grants.

CREATE TABLE IF NOT EXISTS pharmacy.stock_location (
    code        VARCHAR(40) PRIMARY KEY,
    name        VARCHAR(150) NOT NULL,
    department  VARCHAR(120),
    parent_code VARCHAR(40),
    is_active   BOOLEAN NOT NULL DEFAULT TRUE,
    sort_order  INTEGER NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO pharmacy.stock_location (code, name, department, parent_code, is_active, sort_order)
VALUES
    ('MAIN', 'Main Pharmacy', 'Pharmacy', NULL, TRUE, 0),
    ('EMERGENCY', 'Emergency Pharmacy', 'Emergency', 'MAIN', TRUE, 1),
    ('OT', 'OT / Implants', 'Surgery', 'MAIN', TRUE, 2),
    ('ICU', 'ICU', 'Critical Care', 'MAIN', TRUE, 3),
    ('DIALYSIS', 'Dialysis', 'Nephrology', 'MAIN', TRUE, 4),
    ('ONCOLOGY_DAYCARE', 'Oncology Day-care / Chemo', 'Oncology', 'MAIN', TRUE, 5),
    ('CATH_LAB', 'Cath Lab', 'Cardiology', 'MAIN', TRUE, 6),
    ('LABOUR_ROOM', 'L&D', 'Obstetrics', 'MAIN', TRUE, 7),
    ('NICU', 'NICU', 'Neonatology', 'MAIN', TRUE, 8),
    ('WARD', 'Wards / Unit-dose', 'Inpatient', 'MAIN', TRUE, 9),
    ('CSSD', 'CSSD / Sterile Consumables', 'CSSD', 'MAIN', TRUE, 10)
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES
    (gen_random_uuid(), 'pharmacy', 'manage', 'satellite', 'Manage satellite pharmacy stock locations'),
    (gen_random_uuid(), 'pharmacy', 'transfer', 'satellite', 'Transfer pharmacy stock between satellite locations'),
    (gen_random_uuid(), 'pharmacy', 'dispense', 'satellite', 'Dispense satellite pharmacy stock and bill patients')
ON CONFLICT DO NOTHING;

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'pharmacy:manage:satellite'),
        ('SYSTEM_ADMIN', 'pharmacy:transfer:satellite'),
        ('SYSTEM_ADMIN', 'pharmacy:dispense:satellite'),
        ('HOSPITAL_ADMIN', 'pharmacy:manage:satellite'),
        ('HOSPITAL_ADMIN', 'pharmacy:transfer:satellite'),
        ('HOSPITAL_ADMIN', 'pharmacy:dispense:satellite'),
        ('PHARMACIST', 'pharmacy:manage:satellite'),
        ('PHARMACIST', 'pharmacy:transfer:satellite'),
        ('PHARMACIST', 'pharmacy:dispense:satellite')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
