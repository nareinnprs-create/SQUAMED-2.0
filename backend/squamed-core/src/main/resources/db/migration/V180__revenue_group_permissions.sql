-- V180: permissions needed by the completed revenue/group flows.
-- GROUP_ADMIN needs patient search and consent capture to share a record with consent from /group.
-- BILLING_SUPERVISOR runs the claim desk alongside BILLING_STAFF.
-- CFO posts AP/journals and files GST returns.
WITH grants(role_name, perm) AS (
    VALUES
        ('GROUP_ADMIN', 'patient:read:patient'),
        ('GROUP_ADMIN', 'consent:manage:consent'),
        ('BILLING_SUPERVISOR', 'insurance:manage:claim'),
        ('CFO', 'finance:write:finance')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
