-- V243: every staff seat can read the drug/lab catalog needed by pharmacy, procurement and lab pickers.
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM identity.role r
JOIN identity.permission p ON p.domain = 'master-data' AND p.action = 'read' AND p.resource = 'catalog'
ON CONFLICT DO NOTHING;
