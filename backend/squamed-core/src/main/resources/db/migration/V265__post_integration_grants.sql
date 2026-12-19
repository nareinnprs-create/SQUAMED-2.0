-- V265: integration permission fixes found by the fresh-boot smoke pass.
-- Additive and idempotent.

WITH grants(role_name, perm) AS (
    VALUES
        ('SURGEON', 'scheduling:read:schedule'),
        ('ANAESTHESIOLOGIST', 'scheduling:read:schedule'),
        ('COO', 'scheduling:read:schedule'),
        ('CMO', 'scheduling:read:schedule'),
        ('NURSE', 'scheduling:read:schedule'),
        ('READ_ONLY_VIEWER', 'scheduling:read:schedule')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
