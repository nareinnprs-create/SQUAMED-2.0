-- RBAC tightening found while proving every seat can do its job:
--  * kitchen staff could read the whole patient registry and ask the clinical assistant questions;
--  * a doctor could register patients (registration is the front desk's job);
--  * a hospital administrator could book theatre cases;
--  * a hospital administrator could not create staff or departments in its own hospital.
--
-- The two grants added here are tenant-scoped by the caller's hospital on the API side
-- (AuthService.register forces the caller's hospital and refuses system roles; the department
-- endpoint is behind the tenant interceptor).

-- Kitchen: keep the diet work, drop the clinical surface.
DELETE FROM identity.role_permission rp
USING identity.role r, identity.permission p
WHERE rp.role_id = r.id
  AND rp.permission_id = p.id
  AND r.name = 'KITCHEN_STAFF'
  AND (
    (p.domain = 'patient' AND p.action = 'read' AND p.resource = 'patient')
    OR (p.domain = 'ipd' AND p.action = 'read' AND p.resource = 'admission')
    OR (p.domain = 'ai' AND p.action = 'chat' AND p.resource = 'agent')
  );

-- Registration belongs to reception; a doctor still reads and updates the record.
DELETE FROM identity.role_permission rp
USING identity.role r, identity.permission p
WHERE rp.role_id = r.id
  AND rp.permission_id = p.id
  AND r.name = 'DOCTOR'
  AND p.domain = 'patient' AND p.action = 'write' AND p.resource = 'patient';

-- Theatre scheduling is the surgeon's; the administrator keeps read access.
DELETE FROM identity.role_permission rp
USING identity.role r, identity.permission p
WHERE rp.role_id = r.id
  AND rp.permission_id = p.id
  AND r.name = 'HOSPITAL_ADMIN'
  AND p.domain = 'surgery' AND p.action = 'write' AND p.resource = 'surgery';

-- A hospital administrator runs its own staff and departments.
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM identity.role r, identity.permission p
WHERE r.name = 'HOSPITAL_ADMIN'
  AND (
    (p.domain = 'identity' AND p.action = 'write' AND p.resource = 'user')
    OR (p.domain = 'hospital-config' AND p.action = 'write' AND p.resource = 'department')
  )
  AND NOT EXISTS (
    SELECT 1 FROM identity.role_permission rp
    WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );
