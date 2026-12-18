-- V204: catalog read grants for pharmacy/lab/radiology pickers.
-- These seats use master-data catalog lists (drugs, lab tests, imaging procedures) in their own
-- screens; read-only catalog access keeps their forms free of raw UUID entry.
-- Rollback note: delete the granted role_permission rows to revert.

WITH grants(role_name, perm) AS (
    VALUES
        ('PHARMACIST', 'master-data:read:catalog'),
        ('LAB_TECHNICIAN', 'master-data:read:catalog'),
        ('PATHOLOGIST', 'master-data:read:catalog'),
        ('RADIOLOGIST', 'master-data:read:catalog'),
        ('RADIOLOGY_TECHNICIAN', 'master-data:read:catalog')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
