-- The demo roster creates a radiography seat, but no migration ever defined RADIOLOGY_TECHNICIAN:
-- it existed only in rows the integration suite left behind, so a fresh database silently registered
-- that user with no role at all.
INSERT INTO identity.role (name, display_name, description, is_system)
VALUES ('RADIOLOGY_TECHNICIAN', 'Radiology Technician', 'Performs imaging studies and manages the worklist', TRUE)
ON CONFLICT (name) DO NOTHING;

INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM identity.role r
JOIN identity.permission p
  ON (p.domain || ':' || p.action || ':' || p.resource) IN (
    'report:read:report',
    'notification:read:notification',
    'communication:read:message',
    'task:manage:task',
    'ai:chat:agent',
    'patient:read:patient',
    'encounter:read:encounter',
    'imaging:read:imaging',
    'imaging:write:imaging',
    'radiology:read:worklist',
    'radiology:order:study'
  )
WHERE r.name = 'RADIOLOGY_TECHNICIAN'
ON CONFLICT DO NOTHING;
