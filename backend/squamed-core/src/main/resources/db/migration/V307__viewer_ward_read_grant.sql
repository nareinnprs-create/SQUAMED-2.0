-- V307: read-only viewer ward pages need the ward master list for ward-stock read-only tabs.
-- Grant only the read permission; the hospital-config module stays hidden from the viewer cockpit.
WITH grants(role_name, perm) AS (
    VALUES ('READ_ONLY_VIEWER', 'hospital-config:read:ward')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
