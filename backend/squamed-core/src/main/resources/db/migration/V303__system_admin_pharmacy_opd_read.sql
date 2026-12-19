-- V303: let SYSTEM_ADMIN read OPD pharmacy counter data (sales, returns, shifts).
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM identity.role r
JOIN identity.permission p
  ON p.domain = 'pharmacy' AND p.action = 'read' AND p.resource = 'opd_sale'
WHERE r.name = 'SYSTEM_ADMIN'
ON CONFLICT DO NOTHING;
