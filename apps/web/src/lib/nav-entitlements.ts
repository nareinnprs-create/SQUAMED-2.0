import { navItems } from './nav-items';
import { allowedNavIdsForRoles } from './role-cockpits';

// 01.10: a plan hides the modules it does not include. The API already refuses a gated module with
// 403 ENTITLEMENT_REQUIRED, so the shell must not offer a link that can only fail.
const NAV_FEATURE: Record<string, string> = {
  ai: 'ai',
  scribe: 'scribe',
};

/**
 * 00.15: a role hides the modules it has no permission for. Before this, a nurse was offered every
 * menu item and every click answered with `Permission 'report:read:report' is required for
 * AnalyticsController.overview(..)` - the raw exception, in the page body.
 *
 * The permission named here is the read permission of the module's landing page. `settings` and the
 * public surfaces (display, kiosk, announcements) deliberately have none.
 */
const NAV_PERMISSION: Record<string, string | string[]> = {
  dashboard: 'report:read:report',
  worklists: 'worklist:read:worklist',
  handoffs: 'workflow:read:handoff',
  'command-centre': 'report:read:report',
  'public-health': 'publichealth:read:case',
  'config-studio': 'config:read:studio',
  'cath-lab': 'cathlab:read:case',
  transplant: 'transplant:read:case',
  'revenue-integrity': 'revenue:read:reconciliation',
  'patient-engage': 'patientengage:read:campaign',
  'supply-compliance': 'supply:read:compliance',
  'rcm-workbench': 'rcmops:read:case',
  'maternity-ops': 'maternityops:read:case',
  transfusion: 'transfusion:read:case',
  'critical-care': 'criticalcare:read:flow',
  'group-ops': 'groupops:read:ops',
  'ot-ops': 'otops:read:case',
  'dialysis-ops': 'dialysisops:read:case',
  'oncology-ops': 'oncologyops:read:case',
  'ai-clinical': 'aiclinical:read:draft',
  'mrd-ops': 'mrdops:read:case',
  'licence-ops': 'licenceops:read:licence',
  'community-ops': 'communityops:read:case',
  'infection-ops': 'infectionops:read:case',
  'diagnostics-ops': 'diagnosticsops:read:case',
  'pharmacy-ops': 'pharmacyops:read:case',
  'migration-ops': 'migrationops:read:batch',
  'ai-ops': 'aiops:read:insight',
  'patient-access': 'patientaccess:read:case',
  'program-ops': 'programops:read:case',
  'ai-governance': 'aigovernance:read:model',
  'quality-ops': 'qualityops:read:indicator',
  'security-ops': 'securityops:read:assurance',
  'support-ops': 'supportops:read:asset',
  approvals: 'hitlops:read:approval',
  admissions: 'adtops:read:case',
  'bed-board': 'adtops:read:case',
  discharge: 'adtops:read:case',
  cpoe: 'cpoeops:read:order',
  'emergency-ops': 'emergencyops:read:case',
  'icu-ops': 'icuops:read:case',
  'ot-depth': 'otdepthops:read:case',
  'specialty-ops': 'specialtyops:read:case',
  'diagnostics-plus': 'diagnosticsplus:read:case',
  'pharmacy-plus': 'pharmacyplus:read:case',
  'payer-ops': 'payerops:read:case',
  'supply-plus': 'supplyplus:read:case',
  'facilities-ops': 'facilitiesops:read:case',
  'hr-plus': 'hrplus:read:case',
  'patient-plus': 'patientplus:read:case',
  terminology: 'terminology:read:registry',
  'adapter-hub': 'adapterhub:read:hub',
  'data-plus': 'dataplus:read:data',
  'enterprise-plus': 'enterpriseplus:read:ops',
  'security-plus': 'securityplus:read:assurance',
  'ai-2027': 'ai2027:read:ai',
  'ai-workflows': 'aiflow:read:workflow',
  'config-plus': 'configplus:read:studio',
  'compliance-plus': 'complianceplus:read:compliance',
  'blood-bank-plus': 'bloodbankplus:read:case',
  'maternal-child': 'maternalchild:read:case',
  'programs-plus': 'programsplus:read:case',
  'onco-plus': 'oncoplus:read:case',
  'clinical-chart': 'clinicalchart:read:chart',
  'clinical-pathways': 'clinicalpath:read:case',
  'specialty-clinics': 'specclinic:read:case',
  'consent-center': 'consentcenter:read:consent',
  'emergency-protocols': 'emergproto:read:case',
  'nursing-plus': 'nurseplus:read:ward',
  'dialysis-plus': 'dialysisplus:read:case',
  'paediatrics-plus': 'paedplus:read:case',
  'rcm-depth': 'rcmdepth:read:revenue',
  'finance-depth': 'findepth:read:finance',
  'hr-payroll': 'hrpay:read:case',
  'patient-engagement-plus': 'patengplus:read:case',
  'staff-experience': 'staffexp:read:staff',
  'enterprise-ops': 'entops:read:ops',
  'imaging-ops': 'imagingops:read:imaging',
  'realtime-ops': 'realtimeops:read:board',
  'device-ops': 'deviceops:read:device',
  'interop-cert': 'interopcert:read:cert',
  'resilience-ops': 'resilops:read:resilience',
  'security-console': 'secconsole:read:security',
  'ai-production': 'aiprod:read:ai',
  'mobile-ux': 'mobileux:read:ux',
  designer: 'designer:read:studio',
  'clinical-content': 'clincontent:read:content',
  'patient-mobile': 'patientmobile:read:app',
  'workforce-plus': 'workforceplus:read:case',
  'vendor-depth': 'vendordepth:read:supply',
  'finance-ext': 'finext:read:finance',
  'dicom-viewer': 'dicomview:read:viewer',
  'live-push': 'livepush:read:push',
  'designer-canvas': 'canvasdesign:read:canvas',
  'ai-execution': 'aiexec:read:execution',
  'ops-runner': 'opsrunner:read:runner',
  'erp-adapter': 'erpadapter:read:erp',
  'provider-ops': 'providerops:read:provider',
  'scan-ops': 'scanops:read:scan',
  'locales-plus': 'localeplus:read:locale',
  'sandbox-runner': 'sandboxrun:read:sandbox',
  telehealth: 'clinicaltele:read:tele',
  'ux-ops': 'uxops:read:ux',
  'table-ops': 'tableops:read:table',
  'form-kit': 'formkit:read:form',
  'a11y-ops': 'a11yops:read:a11y',
  journeys: 'journeyops:read:journey',
  frontdesk: 'frontdeskflow:read:counter',
  'opd-flow': 'opdflow:read:opd',
  'ed-flow': 'edflow:read:ed',
  'ipd-flow': 'ipdflow:read:ipd',
  'ot-flow': 'otflow:read:ot',
  'pharmacy-counter': 'pharmacycounter:read:counter',
  'lab-worklist': 'labflow:read:lab',
  'radiology-worklist': 'radflow:read:rad',
  'billing-counter': 'billingcounter:read:counter',
  'insurance-counter': 'inscounter:read:case',
  'setup-wizard': 'setupwizard:read:setup',
  'workflow-engine': 'workflowengine:read:workflow',
  'rules-engine': 'rulesengine:read:rule',
  'charge-engine': 'chargeengine:read:charge',
  'rcm-engine': 'rcmengine:read:rcm',
  'inventory-engine': 'inventoryengine:read:inventory',
  'hitl-engine': 'hitlengine:read:routing',
  'consent-engine': 'consentengine:read:consent',
  'abac-engine': 'abacengine:read:abac',
  'realtime-sync': 'realtimesync:read:sync',
  'offline-engine': 'offlineengine:read:offline',
  'print-engine': 'printengine:read:print',
  'search-engine': 'searchengine:read:search',
  'role-cockpits': 'rolecockpit:read:cockpit',
  'reliability-ops': 'reliabilityops:read:reliability',
  'content-i18n': 'contenti18n:read:content',
  // A wallboard is a read of the floor: any clinical or bed-management seat may open it.
  wallboard: ['emergency:read:emergency', 'ipd:read:admission', 'surgery:read:surgery'],
  patients: 'patient:read:patient',
  empi: ['patient:merge:patient', 'patient:merge:cosign'],
  tasks: 'task:manage:task',
  quality: 'qms:read:qms',
  'infection-control': 'ipc:read:ipc',
  audit: 'audit:read:audit',
  appointments: 'scheduling:read:appointment',
  reception: 'reception:read:visit',
  queue: 'queue:read:queue',
  emergency: 'emergency:read:emergency',
  downtime: 'queue:read:queue',
  consult: 'encounter:read:encounter',
  orders: 'orders:read:order',
  laboratory: 'laboratory:read:lab',
  radiology: 'radiology:read:worklist',
  pharmacy: 'pharmacy:read:stock',
  billing: 'billing:read:invoice',
  communication: 'communication:read:message',
  workflow: 'workflow:read:workflow',
  integrations: 'integration:read:integration',
  developer: 'developer:read:app',
  marketplace: 'marketplace:read:listing',
  ai: 'ai:chat:agent',
  scribe: 'ai:read:agent',
  procurement: 'ops:read:ops',
  hr: 'hr:read:hr',
  'master-data': 'master-data:read:catalog',
  'hospital-config': 'hospital-config:read:hospital',
  onboarding: 'onboarding:read:onboarding',
  'platform-ops': 'platform-ops:read:observability',
  // The ward is entered by whoever reads or admits: nursing and doctors read, reception admits.
  ward: ['ipd:read:admission', 'ipd:write:admission'],
  nursing: 'nursing:read:nursing',
  surgery: 'surgery:read:surgery',
  icu: 'icu:read:icu',
  maternity: 'maternity:read:maternity',
  paediatrics: 'paediatrics:read:paediatrics',
  dialysis: 'dialysis:read:dialysis',
  oncology: 'oncology:read:oncology',
  'blood-bank': 'bloodbank:read:bloodbank',
  cssd: 'ops:read:ops',
  kitchen: 'kitchen:read:kitchen',
  therapy: 'allied:read:therapy',
  insurance: 'insurance:read:claim',
  finance: 'finance:read:finance',
  group: 'group:read:group',
  bi: 'bi:read:bi',
  coding: 'him:read:coding',
  cx: 'cx:read:cx',
  telemedicine: 'telemedicine:read:consult',
  'imaging-ai': 'imaging:read:ai',
};

export interface EntitledNavItem {
  id: string;
  hidden?: boolean;
  primary?: boolean;
}

/**
 * `features === null` means unmanaged (no subscription) or unknown (the entitlement call failed).
 * Both show everything, matching the API's UNMANAGED behaviour: an entitlement outage must not
 * empty the menu. The same fail-open rule applies to `permissions`: an empty or missing list means
 * "not known yet", not "no rights", because an empty menu is worse than a refused click.
 */
export function visibleNavItems<T extends EntitledNavItem>(
  items: T[],
  features: readonly string[] | null,
  permissions?: readonly string[] | null,
  roles?: readonly string[] | null,
): T[] {
  const allowed = roles != null ? allowedNavIdsForRoles(roles) : null;
  return items.filter((item) => {
    // The sidebar and grouped directory show only primary modules; legacy modules stay routable.
    if (item.hidden || item.primary === false) return false;
    if (allowed !== null && !allowed.has(item.id)) return false;
    const feature = NAV_FEATURE[item.id];
    if (features !== null && feature !== undefined && !features.includes(feature)) return false;
    const required = NAV_PERMISSION[item.id];
    if (required !== undefined && permissions != null && permissions.length > 0) {
      // A module may be entered by any of several rights (ward read or ward write).
      const list = Array.isArray(required) ? required : [required];
      if (!list.some((permission) => permissions.includes(permission))) return false;
    }
    return true;
  });
}
/**
 * Where a role should land after login: the first module it can actually read. A nurse without
 * `report:read:report` should open Task Inbox, not a dashboard that answers "not part of your role".
 */
export function landingPath<T extends EntitledNavItem & { href?: string }>(
  items: T[],
  permissions: readonly string[] | null,
  roles: readonly string[] | null = null,
): string {
  const codes = (roles ?? []).map((role) => role.trim().toUpperCase()).filter(Boolean);
  // A patient or kiosk has no staff seat: their first screen is the portal or kiosk. Staff roles
  // land on the role-aware home, which is always allowed for authenticated staff.
  if (codes.includes('PATIENT')) return '/portal';
  if (codes.includes('KIOSK')) return '/kiosk';
  if (codes.length > 0) return '/home';
  const visible = visibleNavItems(items, null, permissions, roles);
  return visible.find((item) => item.href)?.href ?? '/dashboard';
}

/** Surfaces a patient, a kiosk or the TV board reaches without a staff seat. */
const PUBLIC_PREFIXES = ['/portal', '/display', '/kiosk', '/offline', '/announcements'];

/**
 * Retired flow silos redirect to their canonical module. The route guard must not block the
 * redirect for roles that held the old flow permission but not the canonical module's allowlist.
 */
export const RETIRED_PATH_REDIRECTS: Record<string, string> = {
  '/frontdesk': '/reception',
  '/opd-flow': '/consult',
  '/ed-flow': '/emergency',
  '/ipd-flow': '/ward',
  '/ot-flow': '/surgery',
  '/pharmacy-counter': '/pharmacy',
  '/lab-worklist': '/laboratory',
  '/radiology-worklist': '/radiology',
  '/billing-counter': '/billing',
  '/insurance-counter': '/insurance',
  '/admissions': '/ward',
  '/bed-board': '/ward',
  '/discharge': '/ward',
  '/ot-ops': '/surgery',
  '/ot-depth': '/surgery',
};

export function retiredRedirectFor(pathname: string): string | null {
  for (const [from, to] of Object.entries(RETIRED_PATH_REDIRECTS)) {
    if (pathname === from) return to;
    if (pathname.startsWith(`${from}/`)) return `${to}${pathname.slice(from.length)}`;
  }
  return null;
}

/**
 * The permission a path needs, from the same map the sidebar uses. Returns null for a path that is
 * public or not a module, so the guard only refuses what the menu would also hide.
 */
export function permissionForPath(pathname: string): readonly string[] | null {
  if (PUBLIC_PREFIXES.some((prefix) => pathname === prefix || pathname.startsWith(`${prefix}/`))) return null;
  if (retiredRedirectFor(pathname) !== null) return null;
  const item = navItems.find(
    (candidate) => candidate.href && (pathname === candidate.href || pathname.startsWith(`${candidate.href}/`)),
  );
  if (!item) return null;
  const required = NAV_PERMISSION[item.id];
  if (required === undefined) return null;
  return Array.isArray(required) ? required : [required];
}

/**
 * Route guard shared by the sidebar and RequireModule: public/unknown paths pass, a known module
 * must be in the role allowlist (when the role is known) and satisfy the module's permission.
 * Empty permissions still fail open, matching visibleNavItems.
 */
export function canAccessPath(
  pathname: string,
  permissions?: readonly string[] | null,
  roles?: readonly string[] | null,
): boolean {
  if (PUBLIC_PREFIXES.some((prefix) => pathname === prefix || pathname.startsWith(`${prefix}/`))) return true;
  // Retired flow routes render a server redirect, so never block them behind the new allowlist.
  if (retiredRedirectFor(pathname) !== null) return true;
  const item = navItems.find(
    (candidate) => candidate.href && (pathname === candidate.href || pathname.startsWith(`${candidate.href}/`)),
  );
  if (!item) return true;
  const allowed = roles != null ? allowedNavIdsForRoles(roles) : null;
  if (allowed !== null && !allowed.has(item.id)) return false;
  const required = NAV_PERMISSION[item.id];
  if (required === undefined || permissions == null || permissions.length === 0) return true;
  const list = Array.isArray(required) ? required : [required];
  return list.some((permission) => permissions.includes(permission));
}
