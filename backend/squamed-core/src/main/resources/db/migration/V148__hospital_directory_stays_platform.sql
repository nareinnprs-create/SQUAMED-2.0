-- GET /hospital-config/hospitals is the platform-wide directory (every tenant). A hospital or group seat
-- must read its own hospital by id instead, so this read stays with the platform administrator until
-- the page is tenant-scoped.
DELETE FROM identity.role_permission rp
USING identity.role r, identity.permission p
WHERE rp.role_id = r.id
  AND rp.permission_id = p.id
  AND p.domain = 'hospital-config' AND p.action = 'read' AND p.resource = 'hospital'
  AND r.name IN ('CEO', 'COO', 'FACILITIES_OFFICER', 'GROUP_ADMIN');
