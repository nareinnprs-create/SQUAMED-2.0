-- Group consolidation was readable only by the hospital administrator and platform admin; the group
-- seats and the finance leadership are exactly who must read it.
WITH grants(role_name, perm) AS (
  VALUES
    ('CEO', 'finance:read:consolidation'),
    ('CFO', 'finance:read:consolidation'),
    ('COO', 'finance:read:consolidation'),
    ('GROUP_ADMIN', 'finance:read:consolidation'),
    ('GROUP_AUDITOR', 'finance:read:consolidation'),
    ('FINANCE_MANAGER', 'finance:read:consolidation'),
    ('CFO', 'finance:manage:consolidation'),
    ('FINANCE_MANAGER', 'finance:manage:consolidation'),
    ('GROUP_ADMIN', 'finance:manage:consolidation')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
