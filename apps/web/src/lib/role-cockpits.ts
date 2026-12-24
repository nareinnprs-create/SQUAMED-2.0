import { navItems } from './nav-items';

// Role codes match the seeded identity.role names (V1 and later migrations). Unknown codes fall
// back to permission-only navigation so a newly seeded role is never locked out by this file.
const ALL_NAV_IDS = navItems.map((item) => item.id);
const HOSPITAL_ADMIN_MODULES = ALL_NAV_IDS.filter(
  (id) => !['platform-ops', 'developer', 'marketplace'].includes(id),
);

const DOCTOR_MODULES = [
  'dashboard',
  'worklists',
  'handoffs',
  'public-health',
  'cath-lab',
  'transplant',
  'patient-engage',
  'patients',
  'appointments',
  'consult',
  'orders',
  'ward',
  'nursing',
  'emergency',
  'laboratory',
  'radiology',
  'pharmacy',
  'surgery',
  'icu',
  'maternity',
  'paediatrics',
  'dialysis',
  'oncology',
  'telemedicine',
  'ai',
  'scribe',
  'communication',
] as const;

const NURSE_MODULES = [
  'worklists',
  'handoffs',
  'public-health',
  'cath-lab',
  'transplant',
  'patients',
  'ward',
  'nursing',
  'emergency',
  'laboratory',
  'radiology',
  'pharmacy',
  'surgery',
  'icu',
  'maternity',
  'paediatrics',
  'dialysis',
  'oncology',
  'blood-bank',
  'communication',
  'tasks',
] as const;

const PHARMACIST_MODULES = [
  'worklists',
  'handoffs',
  'pharmacy',
  'supply-compliance',
  'procurement',
  'master-data',
  'patients',
  'billing',
  'communication',
] as const;

const BILLING_MODULES = [
  'worklists',
  'handoffs',
  'revenue-integrity',
  'supply-compliance',
  'patients',
  'reception',
  'queue',
  'billing',
  'insurance',
  'pharmacy',
  'communication',
] as const;

const FRONT_OFFICE_MODULES = [
  'worklists',
  'handoffs',
  'patient-engage',
  'patients',
  'appointments',
  'reception',
  'queue',
  'emergency',
  'billing',
  'communication',
] as const;

const LAB_MODULES = ['worklists', 'handoffs', 'patients', 'laboratory', 'orders', 'communication', 'tasks'] as const;
const RADIOLOGY_MODULES = ['worklists', 'handoffs', 'patients', 'radiology', 'orders', 'communication', 'tasks'] as const;
const QUALITY_MODULES = [
  'worklists',
  'patients',
  'public-health',
  'quality',
  'infection-control',
  'audit',
  'communication',
  'tasks',
] as const;

const VIEWER_MODULES = [
  'dashboard',
  'worklists',
  'handoffs',
  'command-centre',
  'public-health',
  'patients',
  'appointments',
  'reception',
  'queue',
  'emergency',
  'laboratory',
  'radiology',
  'pharmacy',
  'billing',
  'ward',
  'nursing',
  'surgery',
  'icu',
  'maternity',
  'paediatrics',
  'dialysis',
  'oncology',
  'blood-bank',
  'insurance',
  'finance',
  'quality',
  'audit',
  'communication',
  'telemedicine',
] as const;

export const ROLE_MODULES: Record<string, readonly string[] | '*'> = {
  SYSTEM_ADMIN: '*',
  HOSPITAL_ADMIN: HOSPITAL_ADMIN_MODULES,
  DEPARTMENT_ADMIN: [
    'dashboard',
    'worklists',
    'handoffs',
    'command-centre',
    'public-health',
    'config-studio',
    'cath-lab',
    'transplant',
    'revenue-integrity',
    'patient-engage',
    'supply-compliance',
    'patients',
    'appointments',
    'reception',
    'queue',
    'consult',
    'orders',
    'ward',
    'billing',
    'communication',
    'workflow',
    'hr',
    'master-data',
    'hospital-config',
    'audit',
    'quality',
    'tasks',
  ],
  GROUP_ADMIN: [
    'dashboard',
    'worklists',
    'command-centre',
    'patients',
    'group',
    'bi',
    'finance',
    'audit',
    'hospital-config',
    'master-data',
    'communication',
  ],
  GROUP_AUDITOR: ['dashboard', 'worklists', 'command-centre', 'patients', 'group', 'bi', 'finance', 'audit', 'billing', 'communication'],
  CEO: [
    'dashboard',
    'worklists',
    'command-centre',
    'patients',
    'bi',
    'group',
    'finance',
    'audit',
    'quality',
    'hospital-config',
    'master-data',
    'communication',
  ],
  CFO: ['dashboard', 'worklists', 'command-centre', 'patients', 'bi', 'finance', 'billing', 'audit', 'group', 'communication'],
  CMO: [
    'dashboard',
    'worklists',
    'handoffs',
    'command-centre',
    'public-health',
    'cath-lab',
    'transplant',
    'revenue-integrity',
    'patient-engage',
    'supply-compliance',
    'patients',
    'bi',
    'audit',
    'quality',
    'laboratory',
    'radiology',
    'pharmacy',
    'consult',
    'orders',
    'ward',
    'nursing',
    'emergency',
    'surgery',
    'icu',
    'maternity',
    'paediatrics',
    'dialysis',
    'oncology',
    'blood-bank',
    'therapy',
    'telemedicine',
    'communication',
  ],
  COO: [
    'dashboard',
    'worklists',
    'handoffs',
    'command-centre',
    'public-health',
    'config-studio',
    'cath-lab',
    'transplant',
    'revenue-integrity',
    'patient-engage',
    'supply-compliance',
    'patients',
    'bi',
    'audit',
    'quality',
    'finance',
    'hospital-config',
    'master-data',
    'procurement',
    'workflow',
    'hr',
    'kitchen',
    'cssd',
    'communication',
  ],
  DOCTOR: DOCTOR_MODULES,
  SURGEON: DOCTOR_MODULES,
  RMO: DOCTOR_MODULES,
  RESIDENT_DOCTOR: DOCTOR_MODULES,
  VISITING_CONSULTANT: DOCTOR_MODULES,
  ANAESTHESIOLOGIST: [...DOCTOR_MODULES, 'blood-bank'],
  NURSE: NURSE_MODULES,
  INFECTION_CONTROL_NURSE: [...QUALITY_MODULES, 'ward', 'nursing', 'emergency', 'laboratory'],
  THERAPIST: ['worklists', 'patients', 'appointments', 'consult', 'orders', 'therapy', 'communication', 'tasks'],
  PHARMACIST: PHARMACIST_MODULES,
  PHARMACY_ASSISTANT: ['worklists', 'handoffs', 'pharmacy', 'patients', 'billing', 'communication'],
  LAB_TECHNICIAN: LAB_MODULES,
  PATHOLOGIST: [...LAB_MODULES, 'quality'],
  PHLEBOTOMIST: LAB_MODULES,
  RADIOLOGIST: RADIOLOGY_MODULES,
  RADIOLOGY_TECHNICIAN: RADIOLOGY_MODULES,
  RECEPTIONIST: FRONT_OFFICE_MODULES,
  FRONT_DESK: FRONT_OFFICE_MODULES,
  CONTACT_CENTRE_AGENT: ['worklists', 'patients', 'appointments', 'reception', 'queue', 'communication'],
  ADMISSION_DISCHARGE_DESK: ['worklists', 'patients', 'ward', 'reception', 'queue', 'billing', 'insurance', 'communication'],
  PATIENT_EXPERIENCE_OFFICER: ['worklists', 'patients', 'appointments', 'reception', 'queue', 'cx', 'communication', 'tasks'],
  BILLING_STAFF: BILLING_MODULES,
  BILLING_SUPERVISOR: [...BILLING_MODULES, 'finance', 'audit'],
  CASHIER: BILLING_MODULES,
  FINANCE_MANAGER: ['worklists', 'patients', 'billing', 'insurance', 'finance', 'audit', 'bi', 'group', 'communication'],
  TPA_INSURANCE_DESK: ['worklists', 'handoffs', 'revenue-integrity', 'patients', 'insurance', 'billing', 'communication'],
  MEDICAL_CODER: ['worklists', 'patients', 'orders', 'coding', 'communication', 'tasks'],
  MRD_OFFICER: ['worklists', 'patients', 'coding', 'quality', 'audit', 'communication', 'tasks'],
  HR_ADMIN: ['worklists', 'hr', 'master-data', 'audit', 'communication', 'tasks'],
  PROCUREMENT_OFFICER: ['worklists', 'procurement', 'pharmacy', 'master-data', 'finance', 'communication'],
  CSSD_TECHNICIAN: ['worklists', 'surgery', 'cssd', 'communication', 'tasks'],
  OT_TECHNICIAN: ['worklists', 'patients', 'ward', 'nursing', 'surgery', 'cssd', 'communication', 'tasks'],
  FACILITIES_OFFICER: ['worklists', 'hospital-config', 'master-data', 'quality', 'communication', 'tasks'],
  BIOMEDICAL_ENGINEER: ['worklists', 'hospital-config', 'master-data', 'quality', 'communication', 'tasks'],
  KITCHEN_STAFF: ['worklists', 'kitchen', 'patients', 'ward', 'communication', 'tasks'],
  QMS_OFFICER: QUALITY_MODULES,
  NABH_COORDINATOR: QUALITY_MODULES,
  DPO: ['worklists', 'patients', 'quality', 'audit', 'communication', 'tasks'],
  SECURITY_OFFICER: ['worklists', 'patients', 'reception', 'emergency', 'communication', 'tasks'],
  AMBULANCE_EMT: ['worklists', 'patients', 'emergency', 'communication', 'tasks'],
  HOUSEKEEPING_SUPERVISOR: ['worklists', 'ward', 'hospital-config', 'quality', 'communication', 'tasks'],
  TRANSPLANT_COORDINATOR: [
    'worklists',
    'patients',
    'ward',
    'surgery',
    'icu',
    'consult',
    'orders',
    'laboratory',
    'blood-bank',
    'communication',
    'tasks',
  ],
  BLOOD_BANK_TECHNICIAN: ['worklists', 'patients', 'blood-bank', 'laboratory', 'orders', 'communication', 'tasks'],
  READ_ONLY_VIEWER: VIEWER_MODULES,
  AI_AGENT: ['ai', 'communication', 'tasks'],
  KIOSK: [],
  PATIENT: [],
};

const ROLE_DEPARTMENT: Record<string, string> = {
  SYSTEM_ADMIN: 'ADMIN',
  HOSPITAL_ADMIN: 'ADMIN',
  DEPARTMENT_ADMIN: 'ADMIN',
  GROUP_ADMIN: 'ADMIN',
  GROUP_AUDITOR: 'AUDIT',
  CEO: 'EXECUTIVE',
  CFO: 'FINANCE',
  CMO: 'MEDICAL',
  COO: 'EXECUTIVE',
  DOCTOR: 'MEDICAL',
  SURGEON: 'OT',
  RMO: 'MEDICAL',
  RESIDENT_DOCTOR: 'MEDICAL',
  VISITING_CONSULTANT: 'MEDICAL',
  ANAESTHESIOLOGIST: 'OT',
  NURSE: 'NURSING',
  INFECTION_CONTROL_NURSE: 'NURSING',
  THERAPIST: 'THERAPY',
  PHARMACIST: 'PHARMACY',
  PHARMACY_ASSISTANT: 'PHARMACY',
  LAB_TECHNICIAN: 'LABORATORY',
  PATHOLOGIST: 'LABORATORY',
  PHLEBOTOMIST: 'LABORATORY',
  RADIOLOGIST: 'RADIOLOGY',
  RADIOLOGY_TECHNICIAN: 'RADIOLOGY',
  RECEPTIONIST: 'RECEPTION',
  FRONT_DESK: 'RECEPTION',
  CONTACT_CENTRE_AGENT: 'CONTACT_CENTRE',
  ADMISSION_DISCHARGE_DESK: 'ADMISSION',
  PATIENT_EXPERIENCE_OFFICER: 'PATIENT_EXPERIENCE',
  BILLING_STAFF: 'FINANCE',
  BILLING_SUPERVISOR: 'FINANCE',
  CASHIER: 'FINANCE',
  FINANCE_MANAGER: 'FINANCE',
  TPA_INSURANCE_DESK: 'INSURANCE',
  MEDICAL_CODER: 'MEDICAL_RECORDS',
  MRD_OFFICER: 'MEDICAL_RECORDS',
  HR_ADMIN: 'HR',
  PROCUREMENT_OFFICER: 'PROCUREMENT',
  CSSD_TECHNICIAN: 'CSSD',
  OT_TECHNICIAN: 'OT',
  FACILITIES_OFFICER: 'FACILITIES',
  BIOMEDICAL_ENGINEER: 'BIOMEDICAL',
  KITCHEN_STAFF: 'KITCHEN',
  QMS_OFFICER: 'QUALITY',
  NABH_COORDINATOR: 'QUALITY',
  DPO: 'COMPLIANCE',
  SECURITY_OFFICER: 'SECURITY',
  AMBULANCE_EMT: 'EMERGENCY',
  HOUSEKEEPING_SUPERVISOR: 'HOUSEKEEPING',
  TRANSPLANT_COORDINATOR: 'TRANSPLANT',
  BLOOD_BANK_TECHNICIAN: 'BLOOD_BANK',
  READ_ONLY_VIEWER: 'AUDIT',
  AI_AGENT: 'AI',
  KIOSK: 'KIOSK',
  PATIENT: 'PATIENT',
};

// Pharmacy runs a main store plus satellites; emergency/OT/ICU seats are fixed to their own area.
export const PHARMACY_SATELLITE_LOCATIONS = [
  'EMERGENCY',
  'OT',
  'ICU',
  'DIALYSIS',
  'ONCOLOGY_DAYCARE',
  'CATH_LAB',
  'LABOUR_ROOM',
  'NICU',
  'WARD',
  'CSSD',
] as const;
const PHARMACY_LOCATIONS = ['MAIN', ...PHARMACY_SATELLITE_LOCATIONS] as const;

const ROLE_LOCATIONS: Record<string, readonly string[]> = {
  PHARMACIST: PHARMACY_LOCATIONS,
  PHARMACY_ASSISTANT: PHARMACY_LOCATIONS,
  PROCUREMENT_OFFICER: ['MAIN'],
  SURGEON: ['OT'],
  ANAESTHESIOLOGIST: ['OT', 'ICU'],
  OT_TECHNICIAN: ['OT'],
  CSSD_TECHNICIAN: ['OT'],
  AMBULANCE_EMT: ['EMERGENCY'],
  SECURITY_OFFICER: ['MAIN', 'EMERGENCY'],
};

function normalizeRoles(roles: readonly string[] | null | undefined): string[] {
  return (roles ?? []).map((role) => role.trim().toUpperCase()).filter(Boolean);
}

/**
 * Module ids allowed for the given role codes. Returns null when the roles are unknown or empty,
 * which means "no role restriction" and keeps the existing permission-only behaviour.
 */
export function allowedNavIdsForRoles(roles: readonly string[] | null | undefined): Set<string> | null {
  const codes = normalizeRoles(roles);
  if (codes.length === 0) return null;
  const allowed = new Set<string>();
  for (const code of codes) {
    const modules = ROLE_MODULES[code];
    if (modules === undefined || modules === '*') return null;
    for (const id of modules) allowed.add(id);
  }
  return allowed;
}

export function roleDepartment(roles: readonly string[] | null | undefined): string {
  for (const code of normalizeRoles(roles)) {
    const department = ROLE_DEPARTMENT[code];
    if (department) return department;
  }
  return 'GENERAL';
}

export function roleLocations(roles: readonly string[] | null | undefined): string[] {
  const locations = new Set<string>();
  for (const code of normalizeRoles(roles)) {
    const mapped = ROLE_LOCATIONS[code];
    if (mapped) {
      for (const location of mapped) locations.add(location);
    } else if (code.includes('ICU')) {
      locations.add('ICU');
    } else if (code.includes('EMERGENCY')) {
      locations.add('EMERGENCY');
    } else if (code.includes('OT_')) {
      locations.add('OT');
    }
  }
  if (locations.size === 0) locations.add('MAIN');
  return [...locations];
}
