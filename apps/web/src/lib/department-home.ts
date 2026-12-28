import { roleDepartment } from './role-cockpits';

export interface HomeAction {
  label: string;
  href: string;
  /** Canonical nav module id; the workspace hides actions the role cannot see. */
  moduleId: string;
}

export interface DepartmentHomeConfig {
  title: string;
  greeting: string;
  actions: HomeAction[];
  /** Worklist kinds from /worklists/summary to surface on the home page. */
  worklistKinds: string[];
  /** Doctors get a dedicated OPD entry card. */
  doctorOpdCard?: boolean;
}

const ALL_WORKLISTS = [
  'front-desk',
  'billing',
  'ward-nurse',
  'ot',
  'pharmacy',
  'insurance',
  'mrd',
  'laboratory',
  'radiology',
];

const a = (label: string, href: string, moduleId: string): HomeAction => ({ label, href, moduleId });

const CLINICAL_ACTIONS: HomeAction[] = [
  a('Consultation', '/consult', 'consult'),
  a("Today's patients", '/patients', 'patients'),
  a('Orders', '/orders', 'orders'),
  a('Laboratory', '/laboratory', 'laboratory'),
  a('Radiology', '/radiology', 'radiology'),
  a('Ward', '/ward', 'ward'),
  a('Emergency', '/emergency', 'emergency'),
  a('Pharmacy', '/pharmacy', 'pharmacy'),
];

export const DEPARTMENT_HOME: Record<string, DepartmentHomeConfig> = {
  ADMIN: {
    title: 'Admin Operations',
    greeting: 'Hospital operations, queues and configuration at a glance.',
    actions: [
      a('Dashboard', '/dashboard', 'dashboard'),
      a('Worklists', '/worklists', 'worklists'),
      a('Reception', '/reception', 'reception'),
      a('Patients', '/patients', 'patients'),
      a('Billing', '/billing', 'billing'),
      a('Settings', '/settings', 'settings'),
      a('Role Cockpits', '/role-cockpits', 'role-cockpits'),
    ],
    worklistKinds: ALL_WORKLISTS,
  },
  AUDIT: {
    title: 'Audit & Compliance',
    greeting: 'Read-only assurance view of hospital activity and registers.',
    actions: [
      a('Dashboard', '/dashboard', 'dashboard'),
      a('Worklists', '/worklists', 'worklists'),
      a('Patients', '/patients', 'patients'),
      a('Billing', '/billing', 'billing'),
      a('Insurance', '/insurance', 'insurance'),
      a('Settings', '/settings', 'settings'),
    ],
    worklistKinds: ['billing', 'insurance', 'mrd'],
  },
  EXECUTIVE: {
    title: 'Executive Overview',
    greeting: 'Hospital-wide performance, revenue and operational queues.',
    actions: [
      a('Dashboard', '/dashboard', 'dashboard'),
      a('Worklists', '/worklists', 'worklists'),
      a('Patients', '/patients', 'patients'),
      a('Billing', '/billing', 'billing'),
      a('Insurance', '/insurance', 'insurance'),
      a('Settings', '/settings', 'settings'),
    ],
    worklistKinds: ['billing', 'insurance', 'front-desk', 'ward-nurse'],
  },
  FINANCE: {
    title: 'Billing & Revenue',
    greeting: 'Invoices, payments, claims and revenue queues for today.',
    actions: [
      a('Billing', '/billing', 'billing'),
      a('Insurance', '/insurance', 'insurance'),
      a('Patients', '/patients', 'patients'),
      a('Worklists', '/worklists', 'worklists'),
      a('Reception', '/reception', 'reception'),
      a('Dashboard', '/dashboard', 'dashboard'),
    ],
    worklistKinds: ['billing', 'insurance'],
  },
  MEDICAL: {
    title: 'Clinical Home',
    greeting: "Today's consultations, orders and inpatient priorities.",
    actions: CLINICAL_ACTIONS,
    worklistKinds: ['laboratory', 'radiology', 'ward-nurse', 'ot', 'pharmacy'],
  },
  OT: {
    title: 'Surgery & OT',
    greeting: 'Theatre lists, pre-op checks and recovery priorities.',
    actions: [
      a('Surgery', '/surgery', 'surgery'),
      a('Ward', '/ward', 'ward'),
      a('Worklists', '/worklists', 'worklists'),
      a('Nursing', '/nursing', 'nursing'),
      a('Orders', '/orders', 'orders'),
      a('Pharmacy', '/pharmacy', 'pharmacy'),
    ],
    worklistKinds: ['ot', 'ward-nurse', 'pharmacy'],
  },
  NURSING: {
    title: 'Nursing Station',
    greeting: 'Ward handovers, medication rounds and nursing tasks.',
    actions: [
      a('Ward', '/ward', 'ward'),
      a('Nursing', '/nursing', 'nursing'),
      a('Worklists', '/worklists', 'worklists'),
      a('Patients', '/patients', 'patients'),
      a('Orders', '/orders', 'orders'),
      a('Emergency', '/emergency', 'emergency'),
    ],
    worklistKinds: ['ward-nurse', 'ot', 'pharmacy'],
  },
  THERAPY: {
    title: 'Therapy & Rehab',
    greeting: "Today's therapy appointments and patient sessions.",
    actions: [
      a('Appointments', '/appointments', 'appointments'),
      a('Patients', '/patients', 'patients'),
      a('Consultation', '/consult', 'consult'),
      a('Orders', '/orders', 'orders'),
      a('Worklists', '/worklists', 'worklists'),
    ],
    worklistKinds: ['front-desk'],
  },
  PHARMACY: {
    title: 'Pharmacy',
    greeting: 'Dispensing queue, stock alerts and medication orders.',
    actions: [
      a('Pharmacy', '/pharmacy', 'pharmacy'),
      a('Worklists', '/worklists', 'worklists'),
      a('Patients', '/patients', 'patients'),
      a('Billing', '/billing', 'billing'),
      a('Orders', '/orders', 'orders'),
    ],
    worklistKinds: ['pharmacy'],
  },
  LABORATORY: {
    title: 'Laboratory',
    greeting: 'Sample collection, pending results and lab worklists.',
    actions: [
      a('Laboratory', '/laboratory', 'laboratory'),
      a('Worklists', '/worklists', 'worklists'),
      a('Patients', '/patients', 'patients'),
      a('Orders', '/orders', 'orders'),
    ],
    worklistKinds: ['laboratory'],
  },
  RADIOLOGY: {
    title: 'Radiology',
    greeting: 'Imaging worklist, reads and report sign-off.',
    actions: [
      a('Radiology', '/radiology', 'radiology'),
      a('Worklists', '/worklists', 'worklists'),
      a('Patients', '/patients', 'patients'),
      a('Orders', '/orders', 'orders'),
    ],
    worklistKinds: ['radiology'],
  },
  RECEPTION: {
    title: 'Front Office',
    greeting: 'Registrations, check-ins and appointments for today.',
    actions: [
      a('Reception', '/reception', 'reception'),
      a('Patients', '/patients', 'patients'),
      a('Appointments', '/appointments', 'appointments'),
      a('Worklists', '/worklists', 'worklists'),
      a('Billing', '/billing', 'billing'),
      a('Emergency', '/emergency', 'emergency'),
    ],
    worklistKinds: ['front-desk', 'billing', 'insurance'],
  },
  CONTACT_CENTRE: {
    title: 'Contact Centre',
    greeting: 'Appointments, patient queries and front-office queues.',
    actions: [
      a('Appointments', '/appointments', 'appointments'),
      a('Patients', '/patients', 'patients'),
      a('Reception', '/reception', 'reception'),
      a('Worklists', '/worklists', 'worklists'),
    ],
    worklistKinds: ['front-desk'],
  },
  ADMISSION: {
    title: 'Admissions & Bed Management',
    greeting: 'Admissions, bed board and discharge coordination.',
    actions: [
      a('Ward', '/ward', 'ward'),
      a('Reception', '/reception', 'reception'),
      a('Patients', '/patients', 'patients'),
      a('Worklists', '/worklists', 'worklists'),
      a('Billing', '/billing', 'billing'),
      a('Insurance', '/insurance', 'insurance'),
    ],
    worklistKinds: ['front-desk', 'ward-nurse', 'insurance', 'billing'],
  },
  PATIENT_EXPERIENCE: {
    title: 'Patient Experience',
    greeting: 'Reception, appointments and patient feedback queues.',
    actions: [
      a('Reception', '/reception', 'reception'),
      a('Patients', '/patients', 'patients'),
      a('Appointments', '/appointments', 'appointments'),
      a('Worklists', '/worklists', 'worklists'),
      a('Emergency', '/emergency', 'emergency'),
    ],
    worklistKinds: ['front-desk', 'billing', 'insurance'],
  },
  INSURANCE: {
    title: 'Insurance & TPA Desk',
    greeting: 'Pre-authorisations, claims and insurance queues.',
    actions: [
      a('Insurance', '/insurance', 'insurance'),
      a('Billing', '/billing', 'billing'),
      a('Patients', '/patients', 'patients'),
      a('Worklists', '/worklists', 'worklists'),
      a('Dashboard', '/dashboard', 'dashboard'),
    ],
    worklistKinds: ['insurance', 'billing'],
  },
  MEDICAL_RECORDS: {
    title: 'Medical Records',
    greeting: 'Coding, record completion and MRD pending queues.',
    actions: [
      a('Worklists', '/worklists', 'worklists'),
      a('Patients', '/patients', 'patients'),
      a('Orders', '/orders', 'orders'),
      a('Consultation', '/consult', 'consult'),
      a('Dashboard', '/dashboard', 'dashboard'),
    ],
    worklistKinds: ['mrd'],
  },
  HR: {
    title: 'HR & Workforce',
    greeting: 'Staff records, rosters and workforce compliance.',
    actions: [
      a('Worklists', '/worklists', 'worklists'),
      a('Settings', '/settings', 'settings'),
      a('Dashboard', '/dashboard', 'dashboard'),
      a('Patients', '/patients', 'patients'),
    ],
    worklistKinds: [],
  },
  PROCUREMENT: {
    title: 'Procurement & Supply',
    greeting: 'Purchase requests, vendors and pharmacy stock.',
    actions: [
      a('Pharmacy', '/pharmacy', 'pharmacy'),
      a('Worklists', '/worklists', 'worklists'),
      a('Billing', '/billing', 'billing'),
      a('Patients', '/patients', 'patients'),
    ],
    worklistKinds: ['pharmacy'],
  },
  CSSD: {
    title: 'CSSD & Sterilisation',
    greeting: 'Sterilisation cycles and theatre instrument sets.',
    actions: [
      a('Surgery', '/surgery', 'surgery'),
      a('Worklists', '/worklists', 'worklists'),
      a('Patients', '/patients', 'patients'),
      a('Ward', '/ward', 'ward'),
    ],
    worklistKinds: ['ot'],
  },
  FACILITIES: {
    title: 'Facilities',
    greeting: 'Hospital facilities, maintenance and support tasks.',
    actions: [
      a('Worklists', '/worklists', 'worklists'),
      a('Settings', '/settings', 'settings'),
      a('Dashboard', '/dashboard', 'dashboard'),
      a('Patients', '/patients', 'patients'),
    ],
    worklistKinds: [],
  },
  BIOMEDICAL: {
    title: 'Biomedical Engineering',
    greeting: 'Equipment, maintenance and compliance tasks.',
    actions: [
      a('Worklists', '/worklists', 'worklists'),
      a('Settings', '/settings', 'settings'),
      a('Dashboard', '/dashboard', 'dashboard'),
      a('Patients', '/patients', 'patients'),
    ],
    worklistKinds: [],
  },
  KITCHEN: {
    title: 'Kitchen & Dietetics',
    greeting: 'Diet orders and ward meal queues.',
    actions: [
      a('Ward', '/ward', 'ward'),
      a('Worklists', '/worklists', 'worklists'),
      a('Patients', '/patients', 'patients'),
      a('Home', '/home', 'home'),
    ],
    worklistKinds: ['ward-nurse'],
  },
  QUALITY: {
    title: 'Quality & Audit',
    greeting: 'Indicators, audits and compliance registers.',
    actions: [
      a('Worklists', '/worklists', 'worklists'),
      a('Patients', '/patients', 'patients'),
      a('Dashboard', '/dashboard', 'dashboard'),
      a('Settings', '/settings', 'settings'),
      a('Billing', '/billing', 'billing'),
    ],
    worklistKinds: ['mrd'],
  },
  COMPLIANCE: {
    title: 'Privacy & Compliance',
    greeting: 'Data protection, consent and compliance reviews.',
    actions: [
      a('Worklists', '/worklists', 'worklists'),
      a('Patients', '/patients', 'patients'),
      a('Dashboard', '/dashboard', 'dashboard'),
      a('Settings', '/settings', 'settings'),
      a('Billing', '/billing', 'billing'),
    ],
    worklistKinds: ['mrd'],
  },
  SECURITY: {
    title: 'Security',
    greeting: 'Front desk, emergency and security task queues.',
    actions: [
      a('Reception', '/reception', 'reception'),
      a('Emergency', '/emergency', 'emergency'),
      a('Patients', '/patients', 'patients'),
      a('Worklists', '/worklists', 'worklists'),
    ],
    worklistKinds: ['front-desk'],
  },
  EMERGENCY: {
    title: 'Emergency',
    greeting: 'Triage, emergency queues and rapid response.',
    actions: [
      a('Emergency', '/emergency', 'emergency'),
      a('Reception', '/reception', 'reception'),
      a('Patients', '/patients', 'patients'),
      a('Ward', '/ward', 'ward'),
      a('Orders', '/orders', 'orders'),
      a('Worklists', '/worklists', 'worklists'),
    ],
    worklistKinds: ['front-desk', 'ward-nurse'],
  },
  HOUSEKEEPING: {
    title: 'Housekeeping',
    greeting: 'Ward cleaning, bed turnover and support tasks.',
    actions: [
      a('Ward', '/ward', 'ward'),
      a('Worklists', '/worklists', 'worklists'),
      a('Patients', '/patients', 'patients'),
      a('Home', '/home', 'home'),
    ],
    worklistKinds: ['ward-nurse'],
  },
  TRANSPLANT: {
    title: 'Transplant Coordination',
    greeting: 'Donor workup, theatre and inpatient coordination.',
    actions: [
      a('Ward', '/ward', 'ward'),
      a('Surgery', '/surgery', 'surgery'),
      a('Consultation', '/consult', 'consult'),
      a('Orders', '/orders', 'orders'),
      a('Laboratory', '/laboratory', 'laboratory'),
      a('Patients', '/patients', 'patients'),
    ],
    worklistKinds: ['ot', 'laboratory', 'ward-nurse'],
  },
  BLOOD_BANK: {
    title: 'Blood Bank',
    greeting: 'Blood components, cross-match requests and transfusion.',
    actions: [
      a('Laboratory', '/laboratory', 'laboratory'),
      a('Orders', '/orders', 'orders'),
      a('Patients', '/patients', 'patients'),
      a('Worklists', '/worklists', 'worklists'),
    ],
    worklistKinds: ['laboratory'],
  },
  AI: {
    title: 'AI Operations',
    greeting: 'AI assistants, workflows and automation tasks.',
    actions: [
      a('Home', '/home', 'home'),
      a('Worklists', '/worklists', 'worklists'),
      a('Patients', '/patients', 'patients'),
      a('Settings', '/settings', 'settings'),
    ],
    worklistKinds: [],
  },
  KIOSK: {
    title: 'Kiosk',
    greeting: 'Self-service check-in kiosk.',
    actions: [
      a('Home', '/home', 'home'),
      a('Reception', '/reception', 'reception'),
      a('Patients', '/patients', 'patients'),
      a('Appointments', '/appointments', 'appointments'),
    ],
    worklistKinds: ['front-desk'],
  },
  PATIENT: {
    title: 'Patient Portal',
    greeting: 'Your appointments, reports and care.',
    actions: [
      a('Home', '/home', 'home'),
      a('Appointments', '/appointments', 'appointments'),
      a('Patients', '/patients', 'patients'),
      a('Billing', '/billing', 'billing'),
    ],
    worklistKinds: [],
  },
  GENERAL: {
    title: 'Hospital Home',
    greeting: "Your role-aware workspace and today's priority queues.",
    actions: [
      a('Home', '/home', 'home'),
      a('Worklists', '/worklists', 'worklists'),
      a('Patients', '/patients', 'patients'),
      a('Appointments', '/appointments', 'appointments'),
      a('Orders', '/orders', 'orders'),
      a('Settings', '/settings', 'settings'),
    ],
    worklistKinds: ALL_WORKLISTS,
  },
};

const DOCTOR_HOME: DepartmentHomeConfig = {
  title: 'Doctor Home',
  greeting: "Today's OPD, ward rounds, orders and results.",
  actions: CLINICAL_ACTIONS,
  worklistKinds: ['laboratory', 'radiology', 'ward-nurse', 'ot', 'pharmacy'],
  doctorOpdCard: true,
};

const DOCTOR_ROLES = new Set(['DOCTOR', 'RMO', 'RESIDENT_DOCTOR', 'VISITING_CONSULTANT']);

export function departmentHomeForDepartment(department: string): DepartmentHomeConfig {
  return DEPARTMENT_HOME[department] ?? DEPARTMENT_HOME.GENERAL;
}

export function departmentHomeForRoles(roles: readonly string[] | null | undefined): DepartmentHomeConfig {
  const codes = (roles ?? []).map((role) => role.trim().toUpperCase()).filter(Boolean);
  if (codes.some((code) => DOCTOR_ROLES.has(code))) return DOCTOR_HOME;
  return departmentHomeForDepartment(roleDepartment(roles));
}
