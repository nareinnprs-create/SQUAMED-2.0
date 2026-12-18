-- V228: patient portal self-service profile and consent management permission.
-- PATIENT already holds portal:read:self, portal:book:self and portal:pay:self from V93.
-- Rollback note: delete the role_permission rows and the permission row.

INSERT INTO identity.permission (id, domain, action, resource, description)
VALUES (gen_random_uuid(), 'portal', 'update', 'self', 'Update own portal profile and manage own consents')
ON CONFLICT DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM identity.role r
JOIN identity.permission p ON p.domain = 'portal' AND p.action = 'update' AND p.resource = 'self'
WHERE r.name IN ('PATIENT', 'SYSTEM_ADMIN', 'HOSPITAL_ADMIN')
ON CONFLICT DO NOTHING;
