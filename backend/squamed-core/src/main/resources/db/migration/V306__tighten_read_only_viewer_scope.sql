-- V306: READ_ONLY_VIEWER is a read-only clinical/audit seat, not an admin seat.
-- Remove sensitive admin/security/platform/HR/developer permissions so server-side authorization
-- matches the role cockpit and does not leak admin surfaces to a viewer.
DELETE FROM identity.role_permission rp
USING identity.role r, identity.permission p
WHERE rp.role_id = r.id
  AND rp.permission_id = p.id
  AND r.name = 'READ_ONLY_VIEWER'
  AND (
    p.domain IN ('identity', 'platform-ops', 'developer', 'marketplace', 'integrationhub', 'hospital-config', 'onboarding', 'hr', 'data-platform', 'ai', 'procurement')
    OR (p.domain = 'patient' AND p.action = 'merge')
    OR (p.domain = 'master-data' AND p.action <> 'read')
    OR (p.domain = 'workflow' AND p.resource <> 'handoff')
  );
