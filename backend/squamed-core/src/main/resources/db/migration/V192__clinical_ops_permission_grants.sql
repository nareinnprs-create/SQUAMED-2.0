-- V192: clinical ops remediation grants.
-- Front desk/reception can register ED arrivals; hospital admin can configure ED bays.
-- Rollback note: delete the matching identity.role_permission rows to revert.

INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM (
    VALUES
        ('RECEPTIONIST', 'emergency:write:emergency'),
        ('HOSPITAL_ADMIN', 'ops:write:ed')
) AS g(role_name, perm)
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
