-- V214: Specialty workflow cross-seat grants.
-- Clinicians working in these modules must be able to read the patient record for the name/DOB
-- shown on the board, and existing all-access admin grants must include the new permissions.

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'patient:read:patient'),
        ('HOSPITAL_ADMIN', 'patient:read:patient'),
        ('DOCTOR', 'patient:read:patient'),
        ('NURSE', 'patient:read:patient'),
        ('RECEPTIONIST', 'patient:read:patient'),
        ('READ_ONLY_VIEWER', 'patient:read:patient')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;

-- SYSTEM_ADMIN is all-access by policy (V25); keep that invariant for permissions added after V25.
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM identity.role r
CROSS JOIN identity.permission p
WHERE r.name = 'SYSTEM_ADMIN'
  AND p.domain IN ('maternity', 'paediatrics')
ON CONFLICT DO NOTHING;
