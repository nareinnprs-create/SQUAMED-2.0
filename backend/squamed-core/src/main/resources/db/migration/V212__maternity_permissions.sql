-- V212: Maternity module permissions and role grants.
-- Maternity writes are a clinical act: doctors, nurses and hospital administration record them.
-- Read-only viewer, reception and anaesthesia read the board.

INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'maternity', 'read', 'maternity', 'Read antenatal, labour, postnatal, delivery and NICU records'
WHERE NOT EXISTS (
    SELECT 1 FROM identity.permission WHERE domain = 'maternity' AND action = 'read' AND resource = 'maternity'
);

INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'maternity', 'write', 'maternity', 'Register ANC, chart labour/NICU and record deliveries, newborns, postnatal care and discharges'
WHERE NOT EXISTS (
    SELECT 1 FROM identity.permission WHERE domain = 'maternity' AND action = 'write' AND resource = 'maternity'
);

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'maternity:read:maternity'),
        ('SYSTEM_ADMIN', 'maternity:write:maternity'),
        ('HOSPITAL_ADMIN', 'maternity:read:maternity'),
        ('HOSPITAL_ADMIN', 'maternity:write:maternity'),
        ('DEPARTMENT_ADMIN', 'maternity:read:maternity'),
        ('DOCTOR', 'maternity:read:maternity'),
        ('DOCTOR', 'maternity:write:maternity'),
        ('NURSE', 'maternity:read:maternity'),
        ('NURSE', 'maternity:write:maternity'),
        ('READ_ONLY_VIEWER', 'maternity:read:maternity'),
        ('RECEPTIONIST', 'maternity:read:maternity'),
        ('ANAESTHESIOLOGIST', 'maternity:read:maternity')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
