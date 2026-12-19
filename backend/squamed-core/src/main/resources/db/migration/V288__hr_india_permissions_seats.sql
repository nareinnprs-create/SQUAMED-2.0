-- V288: Indian hospital role permissions/grants, default organogram seats and credentialing policies.
-- Additive and idempotent.

INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'credentialing', 'read', 'credentialing', 'Read credentialing policy, checks and enforcement audit log'
WHERE NOT EXISTS (
    SELECT 1 FROM identity.permission WHERE domain = 'credentialing' AND action = 'read' AND resource = 'credentialing'
);

INSERT INTO identity.permission (domain, action, resource, description)
SELECT 'credentialing', 'write', 'credentialing', 'Manage credentialing policy and extend clinical privileges'
WHERE NOT EXISTS (
    SELECT 1 FROM identity.permission WHERE domain = 'credentialing' AND action = 'write' AND resource = 'credentialing'
);

-- Baseline grants for every new role (and DPO/NABH_COORDINATOR which were added after V254).
WITH new_roles(name) AS (
  VALUES
    ('TPA_INSURANCE_DESK'), ('MRD_OFFICER'), ('RMO'), ('RESIDENT_DOCTOR'), ('VISITING_CONSULTANT'),
    ('ADMISSION_DISCHARGE_DESK'), ('PHARMACY_ASSISTANT'), ('PHLEBOTOMIST'), ('OT_TECHNICIAN'),
    ('BIOMEDICAL_ENGINEER'), ('SECURITY_OFFICER'), ('AMBULANCE_EMT'), ('HOUSEKEEPING_SUPERVISOR'),
    ('INFECTION_CONTROL_NURSE'), ('TRANSPLANT_COORDINATOR'), ('BLOOD_BANK_TECHNICIAN'),
    ('DPO'), ('NABH_COORDINATOR')
),
base(perm) AS (
  VALUES
    ('entitlement:read:plan'),
    ('notification:read:notification'),
    ('communication:read:message'),
    ('task:manage:task'),
    ('ai:chat:agent'),
    ('hr:read:self'),
    ('hr:write:self'),
    ('identity:read:user'),
    ('hospital-config:read:department'),
    ('hospital-config:read:ward'),
    ('master-data:read:catalog'),
    ('hr:read:hr')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM new_roles n
JOIN identity.role r ON r.name = n.name
CROSS JOIN base b
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = b.perm
ON CONFLICT DO NOTHING;

-- Role-specific Indian hospital seat permissions.
WITH grants(role_name, perm) AS (
  VALUES
    -- TPA / insurance desk
    ('TPA_INSURANCE_DESK', 'patient:read:patient'),
    ('TPA_INSURANCE_DESK', 'insurance:read:claim'),
    ('TPA_INSURANCE_DESK', 'insurance:manage:claim'),
    ('TPA_INSURANCE_DESK', 'insurance:manage:rcm'),
    ('TPA_INSURANCE_DESK', 'billing:read:invoice'),
    ('TPA_INSURANCE_DESK', 'scheduling:read:appointment'),
    ('TPA_INSURANCE_DESK', 'ipd:read:admission'),

    -- Medical records officer
    ('MRD_OFFICER', 'patient:read:patient'),
    ('MRD_OFFICER', 'encounter:read:encounter'),
    ('MRD_OFFICER', 'clinical:read:note'),
    ('MRD_OFFICER', 'him:read:coding'),
    ('MRD_OFFICER', 'him:code:encounter'),
    ('MRD_OFFICER', 'him:query:clinician'),
    ('MRD_OFFICER', 'him:answer:query'),
    ('MRD_OFFICER', 'him:audit:coding'),
    ('MRD_OFFICER', 'ipd:read:admission'),
    ('MRD_OFFICER', 'consent:manage:consent'),

    -- RMO / duty doctor
    ('RMO', 'patient:read:patient'),
    ('RMO', 'patient:write:patient'),
    ('RMO', 'encounter:read:encounter'),
    ('RMO', 'encounter:write:encounter'),
    ('RMO', 'clinical:read:note'),
    ('RMO', 'clinical:write:note'),
    ('RMO', 'clinical:read:vital'),
    ('RMO', 'clinical:write:vital'),
    ('RMO', 'clinical:write:prescription'),
    ('RMO', 'clinical:write:diagnosis'),
    ('RMO', 'orders:read:order'),
    ('RMO', 'orders:write:order'),
    ('RMO', 'medsafety:check:medication'),
    ('RMO', 'medsafety:override:medication'),
    ('RMO', 'laboratory:read:lab'),
    ('RMO', 'imaging:read:imaging'),
    ('RMO', 'ipd:read:admission'),
    ('RMO', 'ipd:request:admission'),
    ('RMO', 'emergency:read:emergency'),
    ('RMO', 'emergency:write:emergency'),
    ('RMO', 'scheduling:read:appointment'),
    ('RMO', 'scheduling:read:schedule'),
    ('RMO', 'credentialing:read:credentialing'),

    -- Resident / junior doctor
    ('RESIDENT_DOCTOR', 'patient:read:patient'),
    ('RESIDENT_DOCTOR', 'encounter:read:encounter'),
    ('RESIDENT_DOCTOR', 'encounter:write:encounter'),
    ('RESIDENT_DOCTOR', 'clinical:read:note'),
    ('RESIDENT_DOCTOR', 'clinical:write:note'),
    ('RESIDENT_DOCTOR', 'clinical:read:vital'),
    ('RESIDENT_DOCTOR', 'clinical:write:vital'),
    ('RESIDENT_DOCTOR', 'clinical:write:prescription'),
    ('RESIDENT_DOCTOR', 'clinical:write:diagnosis'),
    ('RESIDENT_DOCTOR', 'orders:read:order'),
    ('RESIDENT_DOCTOR', 'medsafety:check:medication'),
    ('RESIDENT_DOCTOR', 'laboratory:read:lab'),
    ('RESIDENT_DOCTOR', 'imaging:read:imaging'),
    ('RESIDENT_DOCTOR', 'ipd:read:admission'),
    ('RESIDENT_DOCTOR', 'ipd:request:admission'),
    ('RESIDENT_DOCTOR', 'scheduling:read:schedule'),
    ('RESIDENT_DOCTOR', 'credentialing:read:credentialing'),

    -- Visiting consultant
    ('VISITING_CONSULTANT', 'patient:read:patient'),
    ('VISITING_CONSULTANT', 'patient:write:patient'),
    ('VISITING_CONSULTANT', 'encounter:read:encounter'),
    ('VISITING_CONSULTANT', 'encounter:write:encounter'),
    ('VISITING_CONSULTANT', 'clinical:read:note'),
    ('VISITING_CONSULTANT', 'clinical:write:note'),
    ('VISITING_CONSULTANT', 'clinical:write:prescription'),
    ('VISITING_CONSULTANT', 'clinical:write:diagnosis'),
    ('VISITING_CONSULTANT', 'orders:read:order'),
    ('VISITING_CONSULTANT', 'orders:write:order'),
    ('VISITING_CONSULTANT', 'medsafety:check:medication'),
    ('VISITING_CONSULTANT', 'laboratory:read:lab'),
    ('VISITING_CONSULTANT', 'imaging:read:imaging'),
    ('VISITING_CONSULTANT', 'ipd:read:admission'),
    ('VISITING_CONSULTANT', 'scheduling:read:appointment'),
    ('VISITING_CONSULTANT', 'scheduling:read:schedule'),
    ('VISITING_CONSULTANT', 'scheduling:read:opd'),
    ('VISITING_CONSULTANT', 'credentialing:read:credentialing'),

    -- Admission / discharge desk
    ('ADMISSION_DISCHARGE_DESK', 'patient:read:patient'),
    ('ADMISSION_DISCHARGE_DESK', 'patient:write:patient'),
    ('ADMISSION_DISCHARGE_DESK', 'ipd:read:admission'),
    ('ADMISSION_DISCHARGE_DESK', 'ipd:write:admission'),
    ('ADMISSION_DISCHARGE_DESK', 'hospital-config:read:bed'),
    ('ADMISSION_DISCHARGE_DESK', 'reception:read:visit'),
    ('ADMISSION_DISCHARGE_DESK', 'reception:write:visit'),
    ('ADMISSION_DISCHARGE_DESK', 'scheduling:read:appointment'),
    ('ADMISSION_DISCHARGE_DESK', 'billing:read:invoice'),
    ('ADMISSION_DISCHARGE_DESK', 'consent:manage:consent'),

    -- Pharmacy assistant
    ('PHARMACY_ASSISTANT', 'patient:read:patient'),
    ('PHARMACY_ASSISTANT', 'orders:read:order'),
    ('PHARMACY_ASSISTANT', 'pharmacy:read:stock'),
    ('PHARMACY_ASSISTANT', 'pharmacy:write:stock'),
    ('PHARMACY_ASSISTANT', 'pharmacy:dispense:prescription'),
    ('PHARMACY_ASSISTANT', 'master-data:read:catalog'),

    -- Phlebotomist
    ('PHLEBOTOMIST', 'patient:read:patient'),
    ('PHLEBOTOMIST', 'encounter:read:encounter'),
    ('PHLEBOTOMIST', 'orders:read:order'),
    ('PHLEBOTOMIST', 'laboratory:read:lab'),
    ('PHLEBOTOMIST', 'laboratory:collect:lab'),

    -- OT technician
    ('OT_TECHNICIAN', 'patient:read:patient'),
    ('OT_TECHNICIAN', 'surgery:read:surgery'),
    ('OT_TECHNICIAN', 'surgery:write:surgery'),
    ('OT_TECHNICIAN', 'hospital-config:read:ward'),
    ('OT_TECHNICIAN', 'ops:read:ops'),
    ('OT_TECHNICIAN', 'ops:write:cssd'),

    -- Biomedical engineer
    ('BIOMEDICAL_ENGINEER', 'ops:read:ops'),
    ('BIOMEDICAL_ENGINEER', 'ops:write:facilities'),
    ('BIOMEDICAL_ENGINEER', 'hospital-config:read:hospital'),
    ('BIOMEDICAL_ENGINEER', 'hospital-config:read:ward'),
    ('BIOMEDICAL_ENGINEER', 'master-data:read:catalog'),

    -- Security officer
    ('SECURITY_OFFICER', 'reception:read:visit'),
    ('SECURITY_OFFICER', 'patient:read:patient'),
    ('SECURITY_OFFICER', 'emergency:read:emergency'),
    ('SECURITY_OFFICER', 'hospital-config:read:ward'),

    -- Ambulance EMT
    ('AMBULANCE_EMT', 'patient:read:patient'),
    ('AMBULANCE_EMT', 'emergency:read:emergency'),
    ('AMBULANCE_EMT', 'emergency:write:emergency'),
    ('AMBULANCE_EMT', 'ipd:read:admission'),

    -- Housekeeping supervisor
    ('HOUSEKEEPING_SUPERVISOR', 'ops:read:ops'),
    ('HOUSEKEEPING_SUPERVISOR', 'ipd:read:admission'),
    ('HOUSEKEEPING_SUPERVISOR', 'hospital-config:read:bed'),
    ('HOUSEKEEPING_SUPERVISOR', 'hospital-config:read:ward'),

    -- Infection control nurse
    ('INFECTION_CONTROL_NURSE', 'patient:read:patient'),
    ('INFECTION_CONTROL_NURSE', 'encounter:read:encounter'),
    ('INFECTION_CONTROL_NURSE', 'ipc:read:ipc'),
    ('INFECTION_CONTROL_NURSE', 'ipc:write:ipc'),
    ('INFECTION_CONTROL_NURSE', 'qms:read:qms'),
    ('INFECTION_CONTROL_NURSE', 'qms:write:qms'),
    ('INFECTION_CONTROL_NURSE', 'nursing:read:nursing'),
    ('INFECTION_CONTROL_NURSE', 'audit:read:audit'),

    -- Transplant coordinator
    ('TRANSPLANT_COORDINATOR', 'patient:read:patient'),
    ('TRANSPLANT_COORDINATOR', 'encounter:read:encounter'),
    ('TRANSPLANT_COORDINATOR', 'ipd:read:admission'),
    ('TRANSPLANT_COORDINATOR', 'surgery:read:surgery'),
    ('TRANSPLANT_COORDINATOR', 'laboratory:read:lab'),
    ('TRANSPLANT_COORDINATOR', 'bloodbank:read:bloodbank'),
    ('TRANSPLANT_COORDINATOR', 'consent:manage:consent'),
    ('TRANSPLANT_COORDINATOR', 'qms:read:qms'),

    -- Blood bank technician
    ('BLOOD_BANK_TECHNICIAN', 'patient:read:patient'),
    ('BLOOD_BANK_TECHNICIAN', 'bloodbank:read:bloodbank'),
    ('BLOOD_BANK_TECHNICIAN', 'bloodbank:write:bloodbank'),
    ('BLOOD_BANK_TECHNICIAN', 'laboratory:read:lab'),
    ('BLOOD_BANK_TECHNICIAN', 'orders:read:order'),

    -- Credentialing permissions for existing governance/clinical roles
    ('SYSTEM_ADMIN', 'credentialing:read:credentialing'),
    ('SYSTEM_ADMIN', 'credentialing:write:credentialing'),
    ('HOSPITAL_ADMIN', 'credentialing:read:credentialing'),
    ('HOSPITAL_ADMIN', 'credentialing:write:credentialing'),
    ('HR_ADMIN', 'credentialing:read:credentialing'),
    ('HR_ADMIN', 'credentialing:write:credentialing'),
    ('CMO', 'credentialing:read:credentialing'),
    ('CMO', 'credentialing:write:credentialing'),
    ('DOCTOR', 'credentialing:read:credentialing'),
    ('SURGEON', 'credentialing:read:credentialing'),
    ('ANAESTHESIOLOGIST', 'credentialing:read:credentialing'),
    ('QMS_OFFICER', 'credentialing:read:credentialing')
)
INSERT INTO identity.role_permission (role_id, permission_id, constraints)
SELECT r.id, p.id, NULL::jsonb
FROM grants g
JOIN identity.role r ON r.name = g.role_name
JOIN identity.permission p ON p.domain || ':' || p.action || ':' || p.resource = g.perm
ON CONFLICT DO NOTHING;

-- Default organogram template for every hospital. Idempotent by (hospital_id, code).
WITH template(code, title, department, cadre, role_name, reports_to_code, level_no, employment_type, headcount, nabh_required, critical_role) AS (
  VALUES
    ('HOSP_CEO', 'Chief Executive Officer', 'Executive', 'EXECUTIVE', 'CEO', NULL, 1, 'FULL_TIME', 1, TRUE, TRUE),
    ('CMO', 'Chief Medical Officer', 'Medical Administration', 'CLINICAL', 'CMO', 'HOSP_CEO', 2, 'FULL_TIME', 1, TRUE, TRUE),
    ('COO', 'Chief Operating Officer', 'Operations', 'ADMIN', 'COO', 'HOSP_CEO', 2, 'FULL_TIME', 1, TRUE, TRUE),
    ('CFO', 'Chief Financial Officer', 'Finance', 'ADMIN', 'CFO', 'HOSP_CEO', 2, 'FULL_TIME', 1, TRUE, TRUE),
    ('HR_HEAD', 'HR Manager', 'Human Resources', 'ADMIN', 'HR_ADMIN', 'HOSP_CEO', 2, 'FULL_TIME', 1, TRUE, TRUE),
    ('NURSING_SUPERINTENDENT', 'Nursing Superintendent', 'Nursing', 'NURSING', 'NURSE', 'CMO', 2, 'FULL_TIME', 1, TRUE, TRUE),
    ('QUALITY_HEAD', 'Quality Manager', 'Quality', 'QUALITY', 'QMS_OFFICER', 'CMO', 2, 'FULL_TIME', 1, TRUE, TRUE),
    ('NABH_COORDINATOR', 'NABH Coordinator', 'Quality', 'QUALITY', 'NABH_COORDINATOR', 'QUALITY_HEAD', 3, 'FULL_TIME', 1, TRUE, TRUE),
    ('DPO', 'Data Protection Officer', 'Compliance', 'QUALITY', 'DPO', 'HOSP_CEO', 2, 'FULL_TIME', 1, TRUE, TRUE),
    ('INFECTION_CONTROL_NURSE', 'Infection Control Nurse', 'Infection Control', 'NURSING', 'INFECTION_CONTROL_NURSE', 'QUALITY_HEAD', 3, 'FULL_TIME', 2, TRUE, TRUE),
    ('MRD_OFFICER', 'Medical Records Officer', 'Medical Records', 'ADMIN', 'MRD_OFFICER', 'COO', 3, 'FULL_TIME', 2, TRUE, FALSE),
    ('TPA_INSURANCE_DESK', 'TPA & Insurance Desk', 'Insurance', 'ADMIN', 'TPA_INSURANCE_DESK', 'CFO', 3, 'FULL_TIME', 2, FALSE, FALSE),
    ('ADMISSION_DISCHARGE_DESK', 'Admission & Discharge Desk', 'Front Office', 'ADMIN', 'ADMISSION_DISCHARGE_DESK', 'COO', 3, 'FULL_TIME', 3, FALSE, FALSE),
    ('FRONT_OFFICE', 'Receptionist', 'Front Office', 'ADMIN', 'RECEPTIONIST', 'COO', 3, 'FULL_TIME', 4, FALSE, FALSE),
    ('BILLING_SUPERVISOR', 'Billing Supervisor', 'Billing', 'ADMIN', 'BILLING_SUPERVISOR', 'CFO', 3, 'FULL_TIME', 2, FALSE, FALSE),
    ('CONSULTANT_HEAD', 'Visiting Consultant', 'Medical Services', 'CLINICAL', 'VISITING_CONSULTANT', 'CMO', 3, 'VISITING', 6, TRUE, TRUE),
    ('RMO', 'Resident Medical Officer / Duty Doctor', 'Medical Services', 'CLINICAL', 'RMO', 'CMO', 3, 'FULL_TIME', 4, TRUE, TRUE),
    ('RESIDENT_DOCTOR', 'Resident / Junior Doctor', 'Medical Services', 'CLINICAL', 'RESIDENT_DOCTOR', 'RMO', 4, 'FULL_TIME', 8, FALSE, FALSE),
    ('DOCTOR', 'Consultant Doctor', 'Medical Services', 'CLINICAL', 'DOCTOR', 'CMO', 3, 'FULL_TIME', 8, TRUE, TRUE),
    ('SURGEON', 'Surgeon', 'Surgery', 'CLINICAL', 'SURGEON', 'CMO', 3, 'FULL_TIME', 4, TRUE, TRUE),
    ('ANAESTHESIOLOGIST', 'Anaesthesiologist', 'Anaesthesia', 'CLINICAL', 'ANAESTHESIOLOGIST', 'CMO', 3, 'FULL_TIME', 4, TRUE, TRUE),
    ('OT_TECHNICIAN', 'OT Technician', 'Surgery', 'ALLIED', 'OT_TECHNICIAN', 'CMO', 4, 'FULL_TIME', 6, TRUE, FALSE),
    ('CSSD_TECHNICIAN', 'CSSD Technician', 'CSSD', 'ALLIED', 'CSSD_TECHNICIAN', 'OT_TECHNICIAN', 4, 'FULL_TIME', 4, TRUE, FALSE),
    ('PHARMACIST', 'Chief Pharmacist', 'Pharmacy', 'ALLIED', 'PHARMACIST', 'CMO', 3, 'FULL_TIME', 2, TRUE, FALSE),
    ('PHARMACY_ASSISTANT', 'Pharmacy Assistant', 'Pharmacy', 'ALLIED', 'PHARMACY_ASSISTANT', 'PHARMACIST', 4, 'FULL_TIME', 6, FALSE, FALSE),
    ('PHLEBOTOMIST', 'Phlebotomist', 'Laboratory', 'ALLIED', 'PHLEBOTOMIST', 'LAB_TECHNICIAN', 4, 'FULL_TIME', 6, FALSE, FALSE),
    ('LAB_TECHNICIAN', 'Lab Technician', 'Laboratory', 'ALLIED', 'LAB_TECHNICIAN', 'PATHOLOGIST', 3, 'FULL_TIME', 6, TRUE, FALSE),
    ('PATHOLOGIST', 'Pathologist', 'Pathology', 'CLINICAL', 'PATHOLOGIST', 'CMO', 3, 'FULL_TIME', 2, TRUE, FALSE),
    ('BLOOD_BANK_TECHNICIAN', 'Blood Bank Technician', 'Blood Bank', 'ALLIED', 'BLOOD_BANK_TECHNICIAN', 'PATHOLOGIST', 4, 'FULL_TIME', 4, TRUE, FALSE),
    ('TRANSPLANT_COORDINATOR', 'Transplant Coordinator', 'Transplant', 'CLINICAL', 'TRANSPLANT_COORDINATOR', 'CMO', 3, 'FULL_TIME', 2, TRUE, TRUE),
    ('BIOMEDICAL_ENGINEER', 'Biomedical Engineer', 'Biomedical', 'ALLIED', 'BIOMEDICAL_ENGINEER', 'COO', 3, 'FULL_TIME', 3, TRUE, FALSE),
    ('HOUSEKEEPING_SUPERVISOR', 'Housekeeping Supervisor', 'Housekeeping', 'SUPPORT', 'HOUSEKEEPING_SUPERVISOR', 'COO', 3, 'FULL_TIME', 4, FALSE, FALSE),
    ('SECURITY_OFFICER', 'Security Officer', 'Security', 'SUPPORT', 'SECURITY_OFFICER', 'COO', 3, 'FULL_TIME', 6, FALSE, TRUE),
    ('AMBULANCE_EMT', 'Ambulance EMT', 'Emergency', 'ALLIED', 'AMBULANCE_EMT', 'COO', 4, 'FULL_TIME', 6, TRUE, TRUE),
    ('FINANCE_MANAGER', 'Finance Manager', 'Finance', 'ADMIN', 'FINANCE_MANAGER', 'CFO', 3, 'FULL_TIME', 2, FALSE, FALSE),
    ('PROCUREMENT_OFFICER', 'Procurement Officer', 'Procurement', 'ADMIN', 'PROCUREMENT_OFFICER', 'COO', 3, 'FULL_TIME', 2, FALSE, FALSE),
    ('FACILITIES_OFFICER', 'Facilities Officer', 'Facilities', 'SUPPORT', 'FACILITIES_OFFICER', 'COO', 3, 'FULL_TIME', 2, FALSE, FALSE),
    ('KITCHEN_STAFF', 'Kitchen Staff', 'Kitchen / dietary', 'SUPPORT', 'KITCHEN_STAFF', 'COO', 4, 'FULL_TIME', 6, FALSE, FALSE),
    ('CASHIER', 'Cashier', 'Billing', 'ADMIN', 'CASHIER', 'BILLING_SUPERVISOR', 4, 'FULL_TIME', 3, FALSE, FALSE),
    ('BILLING_STAFF', 'Billing Staff', 'Billing', 'ADMIN', 'BILLING_STAFF', 'BILLING_SUPERVISOR', 4, 'FULL_TIME', 4, FALSE, FALSE),
    ('RADIOLOGIST', 'Radiologist', 'Radiology', 'CLINICAL', 'RADIOLOGIST', 'CMO', 3, 'FULL_TIME', 2, TRUE, FALSE),
    ('RADIOLOGY_TECHNICIAN', 'Radiology Technician', 'Radiology', 'ALLIED', 'RADIOLOGY_TECHNICIAN', 'RADIOLOGIST', 4, 'FULL_TIME', 4, TRUE, FALSE),
    ('MEDICAL_CODER', 'Medical Coder', 'Medical Records', 'ADMIN', 'MEDICAL_CODER', 'MRD_OFFICER', 4, 'FULL_TIME', 3, TRUE, FALSE),
    ('THERAPIST', 'Therapist', 'Allied Health', 'ALLIED', 'THERAPIST', 'CMO', 3, 'FULL_TIME', 4, TRUE, FALSE),
    ('CONTACT_CENTRE_AGENT', 'Contact Centre Agent', 'Front Office', 'ADMIN', 'CONTACT_CENTRE_AGENT', 'COO', 3, 'FULL_TIME', 3, FALSE, FALSE),
    ('PATIENT_EXPERIENCE_OFFICER', 'Patient Experience Officer', 'Patient Experience', 'ADMIN', 'PATIENT_EXPERIENCE_OFFICER', 'COO', 3, 'FULL_TIME', 2, TRUE, FALSE)
)
INSERT INTO hr.organogram_seat (hospital_id, code, title, department, cadre, role_name, reports_to_seat_id, level_no, employment_type, headcount, nabh_required, critical_role, active)
SELECT h.id, t.code, t.title, t.department, t.cadre, t.role_name, NULL, t.level_no, t.employment_type, t.headcount, t.nabh_required, t.critical_role, TRUE
FROM hospital_config.hospital h
CROSS JOIN template t
WHERE NOT EXISTS (
  SELECT 1 FROM hr.organogram_seat s WHERE s.hospital_id = h.id AND s.code = t.code
);

WITH parents(code, parent_code) AS (
  VALUES
    ('CMO', 'HOSP_CEO'), ('COO', 'HOSP_CEO'), ('CFO', 'HOSP_CEO'), ('HR_HEAD', 'HOSP_CEO'), ('DPO', 'HOSP_CEO'),
    ('NURSING_SUPERINTENDENT', 'CMO'), ('QUALITY_HEAD', 'CMO'), ('NABH_COORDINATOR', 'QUALITY_HEAD'),
    ('INFECTION_CONTROL_NURSE', 'QUALITY_HEAD'), ('MRD_OFFICER', 'COO'), ('TPA_INSURANCE_DESK', 'CFO'),
    ('ADMISSION_DISCHARGE_DESK', 'COO'), ('FRONT_OFFICE', 'COO'), ('BILLING_SUPERVISOR', 'CFO'),
    ('CONSULTANT_HEAD', 'CMO'), ('RMO', 'CMO'), ('RESIDENT_DOCTOR', 'RMO'), ('DOCTOR', 'CMO'),
    ('SURGEON', 'CMO'), ('ANAESTHESIOLOGIST', 'CMO'), ('OT_TECHNICIAN', 'CMO'), ('CSSD_TECHNICIAN', 'OT_TECHNICIAN'),
    ('PHARMACIST', 'CMO'), ('PHARMACY_ASSISTANT', 'PHARMACIST'), ('PHLEBOTOMIST', 'LAB_TECHNICIAN'),
    ('LAB_TECHNICIAN', 'PATHOLOGIST'), ('PATHOLOGIST', 'CMO'), ('BLOOD_BANK_TECHNICIAN', 'PATHOLOGIST'),
    ('TRANSPLANT_COORDINATOR', 'CMO'), ('BIOMEDICAL_ENGINEER', 'COO'), ('HOUSEKEEPING_SUPERVISOR', 'COO'),
    ('SECURITY_OFFICER', 'COO'), ('AMBULANCE_EMT', 'COO'), ('FINANCE_MANAGER', 'CFO'), ('PROCUREMENT_OFFICER', 'COO'),
    ('FACILITIES_OFFICER', 'COO'), ('KITCHEN_STAFF', 'COO'), ('CASHIER', 'BILLING_SUPERVISOR'),
    ('BILLING_STAFF', 'BILLING_SUPERVISOR'), ('RADIOLOGIST', 'CMO'), ('RADIOLOGY_TECHNICIAN', 'RADIOLOGIST'),
    ('MEDICAL_CODER', 'MRD_OFFICER'), ('THERAPIST', 'CMO'), ('CONTACT_CENTRE_AGENT', 'COO'),
    ('PATIENT_EXPERIENCE_OFFICER', 'COO')
)
UPDATE hr.organogram_seat s
SET reports_to_seat_id = p.id, updated_at = NOW()
FROM hr.organogram_seat p
JOIN parents x ON TRUE
WHERE s.code = x.code
  AND p.hospital_id = s.hospital_id
  AND p.code = x.parent_code
  AND s.reports_to_seat_id IS NULL;

-- Default credentialing enforcement policy per hospital.
INSERT INTO credentialing.policy (hospital_id, enforce_scheduling, enforce_prescribing, enforce_ot_booking, strict_mode, grace_days)
SELECT h.id, TRUE, TRUE, TRUE, FALSE, 0
FROM hospital_config.hospital h
WHERE NOT EXISTS (SELECT 1 FROM credentialing.policy p WHERE p.hospital_id = h.id);
