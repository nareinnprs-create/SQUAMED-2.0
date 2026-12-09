// The demo roster the seeder creates (docs/demo-accounts.json). Rendered on the login page only when
// NEXT_PUBLIC_DEMO_LOGINS=1, so a hosted demo can switch seats without the logins sheet.
export const DEMO_PASSWORD = 'Demo@12345';

export interface DemoLogin {
  department: string;
  role: string;
  email: string;
}

export const DEMO_LOGINS: DemoLogin[] = [
  { department: "Hospital administration", role: "HOSPITAL_ADMIN", email: "hospital.admin@demo.squamed.local" },
  { department: "Reception and triage", role: "RECEPTIONIST", email: "reception@demo.squamed.local" },
  { department: "Internal medicine", role: "DOCTOR", email: "doctor@demo.squamed.local" },
  { department: "Surgery / OT", role: "SURGEON", email: "surgeon@demo.squamed.local" },
  { department: "Ward nursing", role: "NURSE", email: "nurse@demo.squamed.local" },
  { department: "Laboratory", role: "LAB_TECHNICIAN", email: "lab@demo.squamed.local" },
  { department: "Pathology", role: "PATHOLOGIST", email: "pathologist@demo.squamed.local" },
  { department: "Radiology", role: "RADIOLOGIST", email: "radiology@demo.squamed.local" },
  { department: "Pharmacy", role: "PHARMACIST", email: "pharmacy@demo.squamed.local" },
  { department: "Billing", role: "BILLING_STAFF", email: "billing@demo.squamed.local" },
  { department: "Finance", role: "FINANCE_MANAGER", email: "finance@demo.squamed.local" },
  { department: "Human resources", role: "HR_ADMIN", email: "hr@demo.squamed.local" },
  { department: "Procurement", role: "PROCUREMENT_OFFICER", email: "procurement@demo.squamed.local" },
  { department: "CSSD / sterile services", role: "CSSD_TECHNICIAN", email: "cssd@demo.squamed.local" },
  { department: "Quality and safety", role: "QMS_OFFICER", email: "qms@demo.squamed.local" },
  { department: "Group administration", role: "GROUP_ADMIN", email: "group.admin@demo.squamed.local" },
  { department: "Self-service kiosk", role: "KIOSK", email: "kiosk@demo.squamed.local" },
  { department: "IT / system administration", role: "SYSTEM_ADMIN", email: "sysadmin@demo.squamed.local" },
  { department: "Executive - chief executive", role: "CEO", email: "ceo@demo.squamed.local" },
  { department: "Executive - finance", role: "CFO", email: "cfo@demo.squamed.local" },
  { department: "Executive - medical", role: "CMO", email: "cmo@demo.squamed.local" },
  { department: "Executive - operations", role: "COO", email: "coo@demo.squamed.local" },
  { department: "Department administration", role: "DEPARTMENT_ADMIN", email: "dept.admin@demo.squamed.local" },
  { department: "Anaesthesia", role: "ANAESTHESIOLOGIST", email: "anaesthetist@demo.squamed.local" },
  { department: "Physiotherapy", role: "THERAPIST", email: "therapist@demo.squamed.local" },
  { department: "Billing supervision", role: "BILLING_SUPERVISOR", email: "billing.supervisor@demo.squamed.local" },
  { department: "Cashier desk", role: "CASHIER", email: "cashier@demo.squamed.local" },
  { department: "Medical coding", role: "MEDICAL_CODER", email: "coder@demo.squamed.local" },
  { department: "Radiography", role: "RADIOLOGY_TECHNICIAN", email: "radiology.tech@demo.squamed.local" },
  { department: "Contact centre", role: "CONTACT_CENTRE_AGENT", email: "contact.centre@demo.squamed.local" },
  { department: "Patient experience", role: "PATIENT_EXPERIENCE_OFFICER", email: "patient.experience@demo.squamed.local" },
  { department: "Facilities", role: "FACILITIES_OFFICER", email: "facilities@demo.squamed.local" },
  { department: "Kitchen / dietary", role: "KITCHEN_STAFF", email: "kitchen@demo.squamed.local" },
  { department: "Group audit", role: "GROUP_AUDITOR", email: "group.auditor@demo.squamed.local" },
  { department: "Read-only access", role: "READ_ONLY_VIEWER", email: "viewer@demo.squamed.local" },
  { department: "AI agent (service account)", role: "AI_AGENT", email: "ai.agent@demo.squamed.local" },
  { department: "Patient portal", role: "PATIENT", email: "patient@demo.squamed.local" },
];
