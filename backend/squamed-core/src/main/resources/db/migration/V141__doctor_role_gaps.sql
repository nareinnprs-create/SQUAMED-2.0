-- The DOCTOR role could not open the Orders module: it holds patient, encounter, laboratory and radiology
-- reads but not `orders:read:order`, so the very list a doctor works from was hidden from them.
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM identity.role r
JOIN identity.permission p
  ON p.domain = 'orders' AND p.action = 'read' AND p.resource = 'order'
WHERE r.name = 'DOCTOR'
ON CONFLICT DO NOTHING;

-- A doctor also needs to see the queue their patients sit in, and the ward they may admit to.
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM identity.role r
JOIN identity.permission p
  ON (p.domain = 'queue' AND p.action = 'read' AND p.resource = 'queue')
  OR (p.domain = 'ipd' AND p.action = 'write' AND p.resource = 'admission')
WHERE r.name = 'DOCTOR'
ON CONFLICT DO NOTHING;
