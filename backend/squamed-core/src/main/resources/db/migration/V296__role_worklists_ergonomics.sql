-- V296: role-specific worklists, searchable picker sources and high-volume counter indexes.
-- Additive and idempotent. Rollback note: drop the worklist permission/grants and the indexes below.

INSERT INTO identity.permission (id, domain, action, resource, description)
SELECT gen_random_uuid(), 'worklist', 'read', 'worklist', 'Read role worklists, worklist summary and shared picker sources'
WHERE NOT EXISTS (
    SELECT 1 FROM identity.permission WHERE domain = 'worklist' AND action = 'read' AND resource = 'worklist'
);

-- Every staff seat gets the worklist shell permission; the individual worklist endpoints still
-- enforce the owning module's read right.
WITH staff(name) AS (
    VALUES
        ('SYSTEM_ADMIN'), ('HOSPITAL_ADMIN'), ('DEPARTMENT_ADMIN'),
        ('CEO'), ('CFO'), ('CMO'), ('COO'),
        ('GROUP_ADMIN'), ('GROUP_AUDITOR'),
        ('DOCTOR'), ('SURGEON'), ('ANAESTHESIOLOGIST'), ('NURSE'), ('THERAPIST'),
        ('PATHOLOGIST'), ('LAB_TECHNICIAN'), ('RADIOLOGIST'), ('RADIOLOGY_TECHNICIAN'),
        ('PHARMACIST'), ('MEDICAL_CODER'),
        ('RECEPTIONIST'), ('CONTACT_CENTRE_AGENT'), ('PATIENT_EXPERIENCE_OFFICER'),
        ('BILLING_STAFF'), ('BILLING_SUPERVISOR'), ('CASHIER'), ('FINANCE_MANAGER'),
        ('HR_ADMIN'), ('PROCUREMENT_OFFICER'), ('CSSD_TECHNICIAN'), ('QMS_OFFICER'),
        ('FACILITIES_OFFICER'), ('KITCHEN_STAFF'), ('READ_ONLY_VIEWER')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM staff s
JOIN identity.role r ON r.name = s.name
JOIN identity.permission p ON p.domain = 'worklist' AND p.action = 'read' AND p.resource = 'worklist'
ON CONFLICT DO NOTHING;

-- Read grants that make each role worklist and shared picker usable without widening write access.
WITH grants(role_name, perm) AS (
    VALUES
        ('RECEPTIONIST', 'reception:read:visit'),
        ('RECEPTIONIST', 'queue:read:queue'),
        ('RECEPTIONIST', 'surgery:read:surgery'),
        ('RECEPTIONIST', 'insurance:read:claim'),
        ('BILLING_STAFF', 'billing:read:invoice'),
        ('BILLING_STAFF', 'insurance:read:claim'),
        ('BILLING_SUPERVISOR', 'billing:read:invoice'),
        ('CASHIER', 'billing:read:invoice'),
        ('CASHIER', 'insurance:read:claim'),
        ('NURSE', 'nursing:read:nursing'),
        ('NURSE', 'ipd:read:admission'),
        ('NURSE', 'pharmacy:read:stock'),
        ('NURSE', 'laboratory:read:lab'),
        ('NURSE', 'radiology:read:worklist'),
        ('SURGEON', 'surgery:read:surgery'),
        ('ANAESTHESIOLOGIST', 'surgery:read:surgery'),
        ('PHARMACIST', 'pharmacy:read:stock'),
        ('MEDICAL_CODER', 'him:read:coding'),
        ('MEDICAL_CODER', 'patient:read:patient'),
        ('HOSPITAL_ADMIN', 'him:read:coding'),
        ('HOSPITAL_ADMIN', 'insurance:read:claim'),
        ('LAB_TECHNICIAN', 'laboratory:read:lab'),
        ('PATHOLOGIST', 'laboratory:read:lab'),
        ('RADIOLOGIST', 'radiology:read:worklist'),
        ('RADIOLOGY_TECHNICIAN', 'radiology:read:worklist'),
        ('READ_ONLY_VIEWER', 'reception:read:visit'),
        ('READ_ONLY_VIEWER', 'billing:read:invoice'),
        ('READ_ONLY_VIEWER', 'nursing:read:nursing'),
        ('READ_ONLY_VIEWER', 'surgery:read:surgery'),
        ('READ_ONLY_VIEWER', 'pharmacy:read:stock'),
        ('READ_ONLY_VIEWER', 'insurance:read:claim'),
        ('READ_ONLY_VIEWER', 'laboratory:read:lab'),
        ('READ_ONLY_VIEWER', 'radiology:read:worklist'),
        ('READ_ONLY_VIEWER', 'him:read:coding')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;

-- Worklist queue indexes (idempotent).
CREATE INDEX IF NOT EXISTS idx_visit_reg_hospital_started
    ON reception.visit_registration (hospital_id, registration_started_at);
CREATE INDEX IF NOT EXISTS idx_invoice_hospital_status_issued
    ON billing.invoice (hospital_id, status, issued_at);
CREATE INDEX IF NOT EXISTS idx_admission_hospital_status_admitted
    ON ipd.admission (hospital_id, status, admitted_at);
CREATE INDEX IF NOT EXISTS idx_surgery_schedule_hospital_start
    ON surgery.surgery_schedule (hospital_id, scheduled_start_at);
CREATE INDEX IF NOT EXISTS idx_dispensation_hospital_status_created
    ON pharmacy.dispensation (hospital_id, status, created_at);
CREATE INDEX IF NOT EXISTS idx_ipd_med_order_hospital_status_created
    ON pharmacy.ipd_medication_order (hospital_id, status, created_at);
CREATE INDEX IF NOT EXISTS idx_preauth_hospital_status_requested
    ON insurance.preauth (hospital_id, status, requested_at);
CREATE INDEX IF NOT EXISTS idx_claim_hospital_status_created
    ON insurance.claim (hospital_id, status, created_at);
CREATE INDEX IF NOT EXISTS idx_encounter_hospital_status_ended
    ON clinical.encounter (hospital_id, status, ended_at);
CREATE INDEX IF NOT EXISTS idx_lab_order_hospital_status_ordered
    ON laboratory.lab_order (hospital_id, status, ordered_at);
CREATE INDEX IF NOT EXISTS idx_rad_order_hospital_status_ordered
    ON radiology.rad_order (hospital_id, status, ordered_at);
