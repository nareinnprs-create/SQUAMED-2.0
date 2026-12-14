-- V159: H3.4 scheme packages (PM-JAY / CGHS) and the NHCX claim bundle.
-- The packages are the published scheme rates, held globally (hospital_id NULL) so a hospital can
-- adopt them without re-keying; a hospital-specific package overrides by code at capture time.
-- Rollback note: additive only - delete the seeded packages and drop billing.package.scheme.

ALTER TABLE billing.billing_package
    ADD COLUMN IF NOT EXISTS scheme VARCHAR(20);

INSERT INTO billing.billing_package (id, hospital_id, code, name, is_active, scheme, created_at, updated_at, version)
VALUES
    ('00000000-0000-0000-0000-00000000f001', NULL, 'PMJAY-HBP-MED-01', 'PM-JAY HBP: Medical management, 3 days', TRUE, 'PMJAY', NOW(), NOW(), 0),
    ('00000000-0000-0000-0000-00000000f002', NULL, 'PMJAY-HBP-SUR-01', 'PM-JAY HBP: Laparoscopic cholecystectomy', TRUE, 'PMJAY', NOW(), NOW(), 0),
    ('00000000-0000-0000-0000-00000000f003', NULL, 'PMJAY-HBP-OBG-01', 'PM-JAY HBP: Normal delivery', TRUE, 'PMJAY', NOW(), NOW(), 0),
    ('00000000-0000-0000-0000-00000000f004', NULL, 'CGHS-OPD-CONSULT', 'CGHS: Specialist OPD consultation', TRUE, 'CGHS', NOW(), NOW(), 0),
    ('00000000-0000-0000-0000-00000000f005', NULL, 'CGHS-IPD-MED-01', 'CGHS: Medical management, per day', TRUE, 'CGHS', NOW(), NOW(), 0),
    ('00000000-0000-0000-0000-00000000f006', NULL, 'CGHS-DIAG-CBC', 'CGHS: Complete blood count', TRUE, 'CGHS', NOW(), NOW(), 0)
ON CONFLICT (code) DO NOTHING;

INSERT INTO billing.package_version (id, package_id, package_version, price_qar, effective_from, is_active, created_at, updated_at, version)
VALUES
    ('00000000-0000-0000-0000-00000000f101', '00000000-0000-0000-0000-00000000f001', 1, 4500.00, '2026-04-01', TRUE, NOW(), NOW(), 0),
    ('00000000-0000-0000-0000-00000000f102', '00000000-0000-0000-0000-00000000f002', 1, 18500.00, '2026-04-01', TRUE, NOW(), NOW(), 0),
    ('00000000-0000-0000-0000-00000000f103', '00000000-0000-0000-0000-00000000f003', 1, 9500.00, '2026-04-01', TRUE, NOW(), NOW(), 0),
    ('00000000-0000-0000-0000-00000000f104', '00000000-0000-0000-0000-00000000f004', 1, 500.00, '2026-01-01', TRUE, NOW(), NOW(), 0),
    ('00000000-0000-0000-0000-00000000f105', '00000000-0000-0000-0000-00000000f005', 1, 1800.00, '2026-01-01', TRUE, NOW(), NOW(), 0),
    ('00000000-0000-0000-0000-00000000f106', '00000000-0000-0000-0000-00000000f006', 1, 250.00, '2026-01-01', TRUE, NOW(), NOW(), 0)
ON CONFLICT (id) DO NOTHING;
