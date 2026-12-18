-- V166: the app shell reads GET /entitlements for every signed-in seat to know which modules the
-- hospital's plan includes. V113 granted entitlement:read:plan only to SYSTEM_ADMIN/HOSPITAL_ADMIN,
-- so every other seat got a 403 on every page load. Read access is per-hospital and harmless.

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL
FROM identity.role r
JOIN identity.permission p ON p.domain = 'entitlement' AND p.action = 'read' AND p.resource = 'plan'
ON CONFLICT DO NOTHING;
