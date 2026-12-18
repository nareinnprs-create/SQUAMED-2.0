-- V213: Paediatrics module permissions and role grants.

INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'paediatrics', 'read', 'paediatrics', 'Read paediatric OPD, growth, immunisation, admission and newborn follow-up records'
WHERE NOT EXISTS (
    SELECT 1 FROM identity.permission WHERE domain = 'paediatrics' AND action = 'read' AND resource = 'paediatrics'
);

INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'paediatrics', 'write', 'paediatrics', 'Record paediatric visits, administer vaccines, manage paediatric admissions and newborn follow-ups'
WHERE NOT EXISTS (
    SELECT 1 FROM identity.permission WHERE domain = 'paediatrics' AND action = 'write' AND resource = 'paediatrics'
);

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'paediatrics:read:paediatrics'),
        ('SYSTEM_ADMIN', 'paediatrics:write:paediatrics'),
        ('HOSPITAL_ADMIN', 'paediatrics:read:paediatrics'),
        ('HOSPITAL_ADMIN', 'paediatrics:write:paediatrics'),
        ('DEPARTMENT_ADMIN', 'paediatrics:read:paediatrics'),
        ('DOCTOR', 'paediatrics:read:paediatrics'),
        ('DOCTOR', 'paediatrics:write:paediatrics'),
        ('NURSE', 'paediatrics:read:paediatrics'),
        ('NURSE', 'paediatrics:write:paediatrics'),
        ('READ_ONLY_VIEWER', 'paediatrics:read:paediatrics'),
        ('RECEPTIONIST', 'paediatrics:read:paediatrics')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
