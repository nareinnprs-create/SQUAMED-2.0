export type WorklistKind =
  | 'doctor-opd'
  | 'front-desk'
  | 'billing'
  | 'ward-nurse'
  | 'ot'
  | 'pharmacy'
  | 'insurance'
  | 'mrd'
  | 'laboratory'
  | 'radiology';

export interface WorklistItem {
  id: string;
  kind: WorklistKind | string;
  title: string;
  subtitle?: string | null;
  detail?: string | null;
  patientId?: string | null;
  patientName?: string | null;
  mrn?: string | null;
  status?: string | null;
  priority?: string | null;
  reference?: string | null;
  token?: string | null;
  location?: string | null;
  amountInr?: number | string | null;
  amountDueInr?: number | string | null;
  dueAt?: string | null;
  createdAt?: string | null;
  deepLink?: string | null;
}

export interface WorklistSummaryItem {
  kind: WorklistKind | string;
  label: string;
  count: number;
  href: string;
  permission: string;
}

export interface WorklistSummary {
  generatedAt: string;
  worklists: WorklistSummaryItem[];
}

export interface WorklistConfig {
  kind: WorklistKind;
  label: string;
  description: string;
  endpoint: string;
  permission: string;
  deepLink: string;
  /** Roles that see this worklist first; all permitted roles can still open it. */
  roles: string[];
}

export const WORKLISTS: readonly WorklistConfig[] = [
  {
    kind: 'doctor-opd',
    label: 'Doctor OPD',
    description: 'Today\'s active outpatient encounters for consultation and sign-off.',
    endpoint: '/worklists/doctor-opd',
    permission: 'encounter:read:encounter',
    deepLink: '/consult',
    roles: ['DOCTOR', 'SURGEON', 'RMO', 'RESIDENT_DOCTOR', 'VISITING_CONSULTANT', 'ANAESTHESIOLOGIST'],
  },
  {
    kind: 'front-desk',
    label: 'Front desk today',
    description: 'Today’s registrations, tokens and pending check-ins.',
    endpoint: '/worklists/front-desk',
    permission: 'reception:read:visit',
    deepLink: '/reception',
    roles: ['RECEPTIONIST', 'FRONT_DESK', 'CONTACT_CENTRE_AGENT', 'PATIENT_EXPERIENCE_OFFICER'],
  },
  {
    kind: 'billing',
    label: 'Billing counter',
    description: 'Unpaid and partially paid invoices ready for collection.',
    endpoint: '/worklists/billing',
    permission: 'billing:read:invoice',
    deepLink: '/billing',
    roles: ['BILLING_STAFF', 'BILLING_SUPERVISOR', 'CASHIER', 'FINANCE_MANAGER'],
  },
  {
    kind: 'ward-nurse',
    label: 'Ward nurse handover',
    description: 'Admitted patients with ward, bed and pending medication load.',
    endpoint: '/worklists/ward-nurse',
    permission: 'nursing:read:nursing',
    deepLink: '/nursing',
    roles: ['NURSE'],
  },
  {
    kind: 'ot',
    label: 'OT list',
    description: 'Today’s theatre schedule, room allocation and consent status.',
    endpoint: '/worklists/ot',
    permission: 'surgery:read:surgery',
    deepLink: '/surgery',
    roles: ['SURGEON', 'ANAESTHESIOLOGIST', 'NURSE'],
  },
  {
    kind: 'pharmacy',
    label: 'Pharmacy queue',
    description: 'Pending OP dispensations and IPD medication orders.',
    endpoint: '/worklists/pharmacy',
    permission: 'pharmacy:read:stock',
    deepLink: '/pharmacy',
    roles: ['PHARMACIST'],
  },
  {
    kind: 'insurance',
    label: 'TPA / insurance desk',
    description: 'Open pre-authorisations and claims that need action.',
    endpoint: '/worklists/insurance',
    permission: 'insurance:read:claim',
    deepLink: '/insurance',
    roles: ['BILLING_STAFF', 'BILLING_SUPERVISOR', 'RECEPTIONIST', 'CASHIER'],
  },
  {
    kind: 'mrd',
    label: 'MRD pending',
    description: 'Completed encounters awaiting medical-record coding.',
    endpoint: '/worklists/mrd',
    permission: 'him:read:coding',
    deepLink: '/coding',
    roles: ['MEDICAL_CODER'],
  },
  {
    kind: 'laboratory',
    label: 'Laboratory worklist',
    description: 'Orders not yet released, priority ranked.',
    endpoint: '/worklists/laboratory',
    permission: 'laboratory:read:lab',
    deepLink: '/laboratory',
    roles: ['LAB_TECHNICIAN', 'PATHOLOGIST'],
  },
  {
    kind: 'radiology',
    label: 'Radiology worklist',
    description: 'Imaging orders awaiting completion, report or sign-off.',
    endpoint: '/worklists/radiology',
    permission: 'radiology:read:worklist',
    deepLink: '/radiology',
    roles: ['RADIOLOGIST', 'RADIOLOGY_TECHNICIAN'],
  },
];

export function worklistConfig(kind: string): WorklistConfig | undefined {
  return WORKLISTS.find((entry) => entry.kind === kind);
}

/** Same wildcard permission matching the API and `Can` component use. */
export function permissionMatches(granted: string, required: string): boolean {
  if (granted === required) return true;
  const grantedParts = granted.split(':');
  const requiredParts = required.split(':');
  if (grantedParts.length < 2 || requiredParts.length < 2) return false;
  if (grantedParts[0] !== '*' && grantedParts[0] !== requiredParts[0]) return false;
  if (grantedParts[1] !== '*' && grantedParts[1] !== requiredParts[1]) return false;
  if (
    grantedParts.length > 2 &&
    requiredParts.length > 2 &&
    grantedParts[2] !== '*' &&
    grantedParts[2] !== requiredParts[2]
  ) {
    return false;
  }
  return true;
}

/**
 * An empty or missing permission list means "not known yet" (tests, embeds, first paint), so the
 * tab is shown and the API remains the boundary. A populated list hides tabs the seat cannot read.
 */
export function canAccess(permissions: readonly string[] | null | undefined, required: string): boolean {
  if (!permissions || permissions.length === 0) return true;
  return permissions.some((granted) => permissionMatches(granted, required));
}

/** Permitted worklists, with the seat's own role-specific worklists first. */
export function visibleWorklists(
  permissions: readonly string[] | null | undefined,
  roles: readonly string[] | null | undefined,
): WorklistConfig[] {
  const roleSet = new Set((roles ?? []).map((role) => role.toUpperCase()));
  const rank = (config: WorklistConfig) => {
    if (config.roles.some((role) => roleSet.has(role))) return 0;
    const shared = roleSet.has('SYSTEM_ADMIN') || roleSet.has('HOSPITAL_ADMIN') || roleSet.has('READ_ONLY_VIEWER');
    return shared ? 1 : 2;
  };
  return WORKLISTS.filter((config) => canAccess(permissions, config.permission))
    .map((config, index) => ({ config, index }))
    .sort((a, b) => rank(a.config) - rank(b.config) || a.index - b.index)
    .map((entry) => entry.config);
}

export function defaultWorklist(
  permissions: readonly string[] | null | undefined,
  roles: readonly string[] | null | undefined,
): WorklistKind {
  // Unknown session (tests/first paint) keeps the historical front-desk default.
  if ((permissions?.length ?? 0) === 0 && (roles?.length ?? 0) === 0) return 'front-desk';
  return visibleWorklists(permissions, roles)[0]?.kind ?? 'front-desk';
}

export function filterWorklistItems(items: readonly WorklistItem[], query: string): WorklistItem[] {
  const needle = query.trim().toLowerCase();
  if (!needle) return [...items];
  return items.filter((item) => {
    const haystack = [
      item.title,
      item.subtitle,
      item.detail,
      item.patientName,
      item.mrn,
      item.reference,
      item.token,
      item.status,
      item.priority,
      item.location,
    ]
      .filter(Boolean)
      .join(' ')
      .toLowerCase();
    return haystack.includes(needle);
  });
}

/** Quick actions for the dashboard, keyed by the permission that unlocks each destination. */
export interface QuickAction {
  id: string;
  label: string;
  href: string;
  permission: string;
  roles: string[];
}

export const QUICK_ACTIONS: readonly QuickAction[] = [
  { id: 'worklists', label: 'My worklists', href: '/worklists', permission: 'worklist:read:worklist', roles: [] },
  { id: 'doctor-opd', label: 'Doctor OPD', href: '/worklists?tab=doctor-opd', permission: 'encounter:read:encounter', roles: ['DOCTOR', 'SURGEON', 'RMO', 'RESIDENT_DOCTOR', 'VISITING_CONSULTANT', 'ANAESTHESIOLOGIST'] },
  { id: 'front-desk', label: 'Front desk', href: '/worklists?tab=front-desk', permission: 'reception:read:visit', roles: ['RECEPTIONIST', 'FRONT_DESK'] },
  { id: 'register', label: 'Register visit', href: '/reception', permission: 'reception:write:visit', roles: ['RECEPTIONIST'] },
  { id: 'billing', label: 'Billing counter', href: '/worklists?tab=billing', permission: 'billing:read:invoice', roles: ['BILLING_STAFF', 'CASHIER', 'BILLING_SUPERVISOR'] },
  { id: 'queue', label: 'Queue board', href: '/queue', permission: 'queue:read:queue', roles: ['RECEPTIONIST', 'NURSE'] },
  { id: 'ward', label: 'Ward handover', href: '/worklists?tab=ward-nurse', permission: 'nursing:read:nursing', roles: ['NURSE'] },
  { id: 'ot', label: 'OT list', href: '/worklists?tab=ot', permission: 'surgery:read:surgery', roles: ['SURGEON', 'ANAESTHESIOLOGIST'] },
  { id: 'pharmacy', label: 'Pharmacy queue', href: '/worklists?tab=pharmacy', permission: 'pharmacy:read:stock', roles: ['PHARMACIST'] },
  { id: 'insurance', label: 'TPA desk', href: '/worklists?tab=insurance', permission: 'insurance:read:claim', roles: ['BILLING_STAFF', 'RECEPTIONIST'] },
  { id: 'mrd', label: 'MRD pending', href: '/worklists?tab=mrd', permission: 'him:read:coding', roles: ['MEDICAL_CODER'] },
  { id: 'lab', label: 'Lab worklist', href: '/worklists?tab=laboratory', permission: 'laboratory:read:lab', roles: ['LAB_TECHNICIAN', 'PATHOLOGIST'] },
  { id: 'radiology', label: 'Radiology worklist', href: '/worklists?tab=radiology', permission: 'radiology:read:worklist', roles: ['RADIOLOGIST', 'RADIOLOGY_TECHNICIAN'] },
];

export function visibleQuickActions(
  permissions: readonly string[] | null | undefined,
  roles: readonly string[] | null | undefined,
): QuickAction[] {
  const roleSet = new Set((roles ?? []).map((role) => role.toUpperCase()));
  const allowed = QUICK_ACTIONS.filter((action) => canAccess(permissions, action.permission));
  const own = allowed.filter((action) => action.roles.some((role) => roleSet.has(role)));
  const rest = allowed.filter((action) => !own.includes(action));
  // Always keep "My worklists" first when present.
  const sorted = [...own, ...rest].sort((a, b) => {
    if (a.id === 'worklists') return -1;
    if (b.id === 'worklists') return 1;
    return 0;
  });
  return sorted.slice(0, 8);
}
