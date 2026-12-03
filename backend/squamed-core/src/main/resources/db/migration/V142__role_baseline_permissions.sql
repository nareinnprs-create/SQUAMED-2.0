-- Every role was seeded with only the permissions of its own domain: a CEO held `bi:read:bi` and
-- nothing else, so the dashboard answered "your role does not include this area", and a cashier
-- held nothing at all. This gives every seat the reads its job actually needs, and nothing more.
--
-- Two blocks: the baseline every staff member holds (their own dashboard, their tasks, their
-- notifications, messages, and the assistant), then the per-role additions.

-- 1. Baseline for every staff role. PATIENT, AI_AGENT and KIOSK are not staff seats.
WITH base(perm) AS (
  VALUES
    ('report:read:report'),
    ('notification:read:notification'),
    ('communication:read:message'),
    ('task:manage:task'),
    ('ai:chat:agent')
),
staff(name) AS (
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
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM staff s
JOIN identity.role r ON r.name = s.name
JOIN base b ON true
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = b.perm
ON CONFLICT DO NOTHING;

-- 2. Per-role additions.
WITH grants(role_name, perm) AS (
  VALUES
    -- Executives read the hospital, not one department.
    ('CEO', 'bi:read:bi'), ('CEO', 'audit:read:audit'), ('CEO', 'finance:read:finance'),
    ('CEO', 'group:read:group'), ('CEO', 'hospital-config:read:hospital'), ('CEO', 'master-data:read:catalog'),
    ('CEO', 'patient:read:patient'),
    ('CFO', 'bi:read:bi'), ('CFO', 'finance:read:finance'), ('CFO', 'finance:close:finance'),
    ('CFO', 'billing:read:invoice'), ('CFO', 'audit:read:audit'), ('CFO', 'group:read:group'),
    ('CMO', 'bi:read:bi'), ('CMO', 'audit:read:audit'), ('CMO', 'qms:read:qms'),
    ('CMO', 'laboratory:read:lab'), ('CMO', 'radiology:read:worklist'), ('CMO', 'pharmacy:read:stock'),
    ('CMO', 'encounter:read:encounter'), ('CMO', 'patient:read:patient'),
    ('COO', 'bi:read:bi'), ('COO', 'ops:read:ops'), ('COO', 'audit:read:audit'), ('COO', 'qms:read:qms'),
    ('COO', 'hospital-config:read:hospital'), ('COO', 'finance:read:finance'),
    ('GROUP_ADMIN', 'bi:read:bi'), ('GROUP_ADMIN', 'audit:read:audit'), ('GROUP_ADMIN', 'finance:read:finance'),
    ('GROUP_ADMIN', 'hospital-config:read:hospital'),
    ('GROUP_AUDITOR', 'bi:read:bi'), ('GROUP_AUDITOR', 'audit:read:audit'), ('GROUP_AUDITOR', 'finance:read:finance'),
    ('GROUP_AUDITOR', 'billing:read:invoice'),

    -- Clinical roles read the chart they work from.
    ('SURGEON', 'patient:read:patient'), ('SURGEON', 'encounter:read:encounter'), ('SURGEON', 'clinical:write:note'),
    ('SURGEON', 'clinical:write:prescription'), ('SURGEON', 'orders:read:order'), ('SURGEON', 'orders:write:order'),
    ('SURGEON', 'ipd:read:admission'), ('SURGEON', 'ipd:write:admission'), ('SURGEON', 'laboratory:read:lab'),
    ('SURGEON', 'imaging:read:imaging'), ('SURGEON', 'medsafety:check:medication'), ('SURGEON', 'medsafety:override:medication'),
    ('SURGEON', 'consent:manage:consent'), ('SURGEON', 'queue:read:queue'),
    ('ANAESTHESIOLOGIST', 'patient:read:patient'), ('ANAESTHESIOLOGIST', 'encounter:read:encounter'),
    ('ANAESTHESIOLOGIST', 'clinical:write:note'), ('ANAESTHESIOLOGIST', 'clinical:read:vital'),
    ('ANAESTHESIOLOGIST', 'clinical:write:vital'), ('ANAESTHESIOLOGIST', 'orders:read:order'),
    ('ANAESTHESIOLOGIST', 'ipd:read:admission'), ('ANAESTHESIOLOGIST', 'icu:read:icu'),
    ('ANAESTHESIOLOGIST', 'laboratory:read:lab'), ('ANAESTHESIOLOGIST', 'imaging:read:imaging'),
    ('ANAESTHESIOLOGIST', 'medsafety:check:medication'), ('ANAESTHESIOLOGIST', 'medsafety:override:medication'),
    ('ANAESTHESIOLOGIST', 'surgery:read:surgery'),
    ('NURSE', 'queue:read:queue'), ('NURSE', 'orders:read:order'), ('NURSE', 'clinical:read:note'),
    ('NURSE', 'clinical:read:vital'), ('NURSE', 'clinical:write:vital'),
    ('PATHOLOGIST', 'patient:read:patient'), ('PATHOLOGIST', 'encounter:read:encounter'),
    ('PATHOLOGIST', 'laboratory:release:result'), ('PATHOLOGIST', 'laboratory:write:result'),
    ('LAB_TECHNICIAN', 'patient:read:patient'), ('LAB_TECHNICIAN', 'encounter:read:encounter'),
    ('LAB_TECHNICIAN', 'laboratory:collect:lab'), ('LAB_TECHNICIAN', 'laboratory:write:result'),
    ('RADIOLOGIST', 'patient:read:patient'), ('RADIOLOGIST', 'encounter:read:encounter'),
    ('RADIOLOGIST', 'orders:read:order'), ('RADIOLOGIST', 'imaging:read:imaging'),
    ('RADIOLOGY_TECHNICIAN', 'patient:read:patient'), ('RADIOLOGY_TECHNICIAN', 'encounter:read:encounter'),
    ('RADIOLOGY_TECHNICIAN', 'radiology:read:worklist'), ('RADIOLOGY_TECHNICIAN', 'radiology:order:study'),
    ('PHARMACIST', 'patient:read:patient'), ('PHARMACIST', 'orders:read:order'),
    ('PHARMACIST', 'medsafety:check:medication'), ('PHARMACIST', 'medsafety:override:medication'),
    ('THERAPIST', 'patient:read:patient'), ('THERAPIST', 'encounter:read:encounter'),
    ('THERAPIST', 'scheduling:read:appointment'), ('THERAPIST', 'clinical:read:note'),
    ('MEDICAL_CODER', 'patient:read:patient'), ('MEDICAL_CODER', 'encounter:read:encounter'),
    ('MEDICAL_CODER', 'clinical:read:note'), ('MEDICAL_CODER', 'orders:read:order'),

    -- Front office and money.
    ('RECEPTIONIST', 'patient:read:patient'), ('RECEPTIONIST', 'patient:write:patient'),
    ('RECEPTIONIST', 'queue:read:queue'), ('RECEPTIONIST', 'scheduling:read:schedule'),
    ('RECEPTIONIST', 'scheduling:write:schedule'), ('RECEPTIONIST', 'billing:read:invoice'),
    ('CONTACT_CENTRE_AGENT', 'patient:read:patient'), ('CONTACT_CENTRE_AGENT', 'scheduling:read:appointment'),
    ('CONTACT_CENTRE_AGENT', 'scheduling:write:appointment'), ('CONTACT_CENTRE_AGENT', 'reception:read:visit'),
    ('PATIENT_EXPERIENCE_OFFICER', 'patient:read:patient'), ('PATIENT_EXPERIENCE_OFFICER', 'communication:manage:channel'),
    ('BILLING_STAFF', 'patient:read:patient'), ('BILLING_STAFF', 'encounter:read:encounter'),
    ('BILLING_STAFF', 'billing:collect:payment'),
    ('BILLING_SUPERVISOR', 'patient:read:patient'), ('BILLING_SUPERVISOR', 'encounter:read:encounter'),
    ('BILLING_SUPERVISOR', 'billing:collect:payment'), ('BILLING_SUPERVISOR', 'billing:approve:creditnote'),
    ('BILLING_SUPERVISOR', 'billing:approve:discount'), ('BILLING_SUPERVISOR', 'audit:read:audit'),
    ('CASHIER', 'patient:read:patient'), ('CASHIER', 'billing:read:invoice'), ('CASHIER', 'billing:collect:payment'),
    ('FINANCE_MANAGER', 'billing:read:invoice'), ('FINANCE_MANAGER', 'audit:read:audit'), ('FINANCE_MANAGER', 'group:read:group'),

    -- Back office.
    ('HOSPITAL_ADMIN', 'scheduling:read:schedule'), ('HOSPITAL_ADMIN', 'scheduling:write:schedule'),
    ('HOSPITAL_ADMIN', 'patient:read:patient'), ('HOSPITAL_ADMIN', 'patient:write:patient'),
    ('HR_ADMIN', 'identity:read:user'),
    ('PROCUREMENT_OFFICER', 'master-data:read:catalog'), ('PROCUREMENT_OFFICER', 'finance:read:finance'),
    ('CSSD_TECHNICIAN', 'surgery:read:surgery'), ('CSSD_TECHNICIAN', 'hospital-config:read:ward'),
    ('QMS_OFFICER', 'audit:read:audit'), ('QMS_OFFICER', 'patient:read:patient'), ('QMS_OFFICER', 'resilience:read:degraded'),
    ('FACILITIES_OFFICER', 'hospital-config:read:hospital'), ('FACILITIES_OFFICER', 'hospital-config:read:bed'),
    ('FACILITIES_OFFICER', 'resilience:read:degraded'),
    ('KITCHEN_STAFF', 'patient:read:patient'), ('KITCHEN_STAFF', 'ipd:read:admission'),
    ('DEPARTMENT_ADMIN', 'patient:read:patient'), ('DEPARTMENT_ADMIN', 'identity:read:user'),
    ('DEPARTMENT_ADMIN', 'hr:read:hr'), ('DEPARTMENT_ADMIN', 'hospital-config:read:department'),
    ('DEPARTMENT_ADMIN', 'hospital-config:read:ward'),

    -- Read-only seat: reads every clinical surface, writes nothing.
    ('READ_ONLY_VIEWER', 'patient:read:patient'), ('READ_ONLY_VIEWER', 'encounter:read:encounter'),
    ('READ_ONLY_VIEWER', 'laboratory:read:lab'), ('READ_ONLY_VIEWER', 'imaging:read:imaging'),
    ('READ_ONLY_VIEWER', 'billing:read:invoice'), ('READ_ONLY_VIEWER', 'ipd:read:admission'),

    -- Service accounts.
    ('AI_AGENT', 'ai:read:agent'), ('AI_AGENT', 'ai:manage:agent'),
    ('AI_AGENT', 'agent-sdk:read:agent'), ('AI_AGENT', 'agent-sdk:manage:agent'),
    ('AI_AGENT', 'task:manage:task'), ('AI_AGENT', 'notification:read:notification'),
    ('KIOSK', 'notification:read:notification')
)
INSERT INTO identity.role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;
