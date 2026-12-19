-- V248: Permissions and role grants for specialty depth (M6-M13).
-- Idempotent: existing permissions are reused; IPC gets its own domain.

INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'ipc', 'read', 'ipc', 'Read HAI surveillance, isolation management and antibiotic stewardship records'
WHERE NOT EXISTS (
    SELECT 1 FROM identity.permission WHERE domain = 'ipc' AND action = 'read' AND resource = 'ipc'
);

INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'ipc', 'write', 'ipc', 'Record HAI surveillance, isolation precautions and antibiotic stewardship reviews'
WHERE NOT EXISTS (
    SELECT 1 FROM identity.permission WHERE domain = 'ipc' AND action = 'write' AND resource = 'ipc'
);

WITH grants(role_name, perm) AS (
    VALUES
        ('SYSTEM_ADMIN', 'ipc:read:ipc'),
        ('SYSTEM_ADMIN', 'ipc:write:ipc'),
        ('HOSPITAL_ADMIN', 'ipc:read:ipc'),
        ('HOSPITAL_ADMIN', 'ipc:write:ipc'),
        ('QMS_OFFICER', 'ipc:read:ipc'),
        ('QMS_OFFICER', 'ipc:write:ipc'),
        ('DOCTOR', 'ipc:read:ipc'),
        ('DOCTOR', 'ipc:write:ipc'),
        ('NURSE', 'ipc:read:ipc'),
        ('NURSE', 'ipc:write:ipc'),
        ('PHARMACIST', 'ipc:read:ipc'),
        ('PHARMACIST', 'ipc:write:ipc'),
        ('CMO', 'ipc:read:ipc'),
        ('READ_ONLY_VIEWER', 'ipc:read:ipc'),
        ('SYSTEM_ADMIN', 'bloodbank:read:bloodbank'),
        ('SYSTEM_ADMIN', 'bloodbank:write:bloodbank'),
        ('SYSTEM_ADMIN', 'emergency:read:emergency'),
        ('SYSTEM_ADMIN', 'emergency:write:emergency'),
        ('SYSTEM_ADMIN', 'maternity:read:maternity'),
        ('SYSTEM_ADMIN', 'maternity:write:maternity'),
        ('SYSTEM_ADMIN', 'dialysis:read:dialysis'),
        ('SYSTEM_ADMIN', 'dialysis:write:dialysis'),
        ('SYSTEM_ADMIN', 'oncology:read:oncology'),
        ('SYSTEM_ADMIN', 'oncology:write:oncology'),
        ('QMS_OFFICER', 'emergency:read:emergency'),
        ('QMS_OFFICER', 'bloodbank:read:bloodbank'),
        ('PHARMACIST', 'bloodbank:read:bloodbank')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
