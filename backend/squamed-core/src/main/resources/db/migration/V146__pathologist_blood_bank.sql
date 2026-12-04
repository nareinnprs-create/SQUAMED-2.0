-- The pathologist verifies blood bank screening and crossmatch results, so the seat reads the bank.
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM identity.role r
JOIN identity.permission p
  ON p.domain = 'bloodbank' AND p.action = 'read' AND p.resource = 'bloodbank'
WHERE r.name = 'PATHOLOGIST'
ON CONFLICT DO NOTHING;
