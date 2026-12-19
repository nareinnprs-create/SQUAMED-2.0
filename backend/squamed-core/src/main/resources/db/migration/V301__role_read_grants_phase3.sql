-- V301: cross-role read grants found by the final Indian-hospital UI sweep.
-- Additive and idempotent.

-- Appointment readers also need the OPD options/session calendar for booking screens.
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM identity.role r
JOIN identity.role_permission rp ON rp.role_id = r.id
JOIN identity.permission ap ON ap.id = rp.permission_id
  AND ap.domain = 'scheduling' AND ap.action = 'read' AND ap.resource = 'appointment'
JOIN identity.permission p ON p.domain = 'scheduling' AND p.action = 'read' AND p.resource = 'opd'
ON CONFLICT DO NOTHING;

-- TPA desk needs to read admission payer/package/preauth context for cashless claims.
WITH grants(role_name, perm) AS (
    VALUES
        ('TPA_INSURANCE_DESK', 'ipd:read:rcm')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
