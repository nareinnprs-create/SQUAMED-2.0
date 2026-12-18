-- V242: grants for the remaining write/read form gaps found in hosted verification.
-- Billing staff and cashiers issue refunds/credit notes; radiologists read marketplace listings for imaging-AI routes.
ALTER TABLE billing.e_invoice_submission
    ALTER COLUMN irn TYPE VARCHAR(128);

WITH grants(role_name, perm) AS (
    VALUES
        ('BILLING_STAFF', 'billing:approve:creditnote'),
        ('CASHIER', 'billing:approve:creditnote'),
        ('RADIOLOGIST', 'marketplace:read:listing'),
        ('RADIOLOGY_TECHNICIAN', 'marketplace:read:listing'),
        ('HOSPITAL_ADMIN', 'marketplace:read:listing')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
