-- V445: SYSTEM_ADMIN and HOSPITAL_ADMIN hold every permission so the primary module set and legacy
-- operations hubs are reachable from the admin workspace. Additive and idempotent.
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM identity.role r
CROSS JOIN identity.permission p
WHERE r.name IN ('SYSTEM_ADMIN', 'HOSPITAL_ADMIN')
ON CONFLICT DO NOTHING;
