// Deterministic API fixtures for the gate scripts (axe scan, visual regression).
// The a11y/perf job has no backend, so the scan drives the real UI against a
// fixed, empty-but-shape-correct API surface: one seeded session plus generic
// list payloads, so every page renders its true components with stable content.
export const SCAN_ROUTES = [
  { path: '/', label: 'root' },
  { path: '/login', label: 'login' },
  { path: '/design-system', label: 'design-system', public: true },
  { path: '/appointments', label: 'appointments' },
  { path: '/patients', label: 'patients' },
  { path: '/patients/11111111-1111-1111-1111-111111111111/overview', label: 'patient-360' },
  { path: '/dashboard', label: 'dashboard' },
  { path: '/queue', label: 'queue' },
  { path: '/announcements', label: 'announcements' },
  { path: '/display', label: 'display' },
  { path: '/kiosk', label: 'kiosk' },
  { path: '/reception', label: 'reception' },
  { path: '/emergency', label: 'emergency' },
  { path: '/downtime', label: 'downtime' },
  { path: '/consult', label: 'consult' },
];

// Routes the axe scan covers but the visual regression gate does not: a screenshot baseline must be
// produced on the gate's Linux runner, so a new page joins the visual set only once its baseline is.
export const AXE_ONLY_ROUTES = [
  { path: '/developer', label: 'developer' },
  { path: '/marketplace', label: 'marketplace' },
  // 00.15: every authenticated page the shell exposes, so the scan is not limited to a hand-picked few.
  { path: '/ai', label: 'ai' },
  { path: '/announcements', label: 'announcements' },
  { path: '/audit', label: 'audit' },
  { path: '/billing', label: 'billing' },
  { path: '/communication', label: 'communication' },
  { path: '/empi', label: 'empi' },
  { path: '/hospital-config', label: 'hospital-config' },
  { path: '/integrations', label: 'integrations' },
  { path: '/laboratory', label: 'laboratory' },
  { path: '/master-data', label: 'master-data' },
  { path: '/orders', label: 'orders' },
  { path: '/pharmacy', label: 'pharmacy' },
  { path: '/radiology', label: 'radiology' },
  { path: '/scribe', label: 'scribe' },
  { path: '/settings', label: 'settings' },
  { path: '/tasks', label: 'tasks' },
  { path: '/workflow', label: 'workflow' },
// The department screens built for the demo: axe covers them even though the visual gate does not.
  { path: '/ward', label: 'ward' },
  { path: '/nursing', label: 'nursing' },
  { path: '/surgery', label: 'surgery' },
  { path: '/icu', label: 'icu' },
  { path: '/blood-bank', label: 'blood-bank' },
  { path: '/cssd', label: 'cssd' },
  { path: '/kitchen', label: 'kitchen' },
  { path: '/therapy', label: 'therapy' },
  { path: '/insurance', label: 'insurance' },
  { path: '/finance', label: 'finance' },
  { path: '/group', label: 'group' },
  { path: '/bi', label: 'bi' },
  { path: '/coding', label: 'coding' },
  { path: '/cx', label: 'cx' },
  { path: '/telemedicine', label: 'telemedicine' },
  { path: '/imaging-ai', label: 'imaging-ai' },
];

const SCAN_TOKENS = { access: 'scan-access-token', refresh: 'scan-refresh-token' };

// Shape-correct 360 payload for the patient-360 scan route: one consent + one
// document so the Documents/Consents tables render with real rows under axe/VRT.
const PATIENT_360 = {
  demographics: {
    id: '11111111-1111-1111-1111-111111111111',
    mrn: 'MRN-SCAN-001',
    firstName: 'Scan',
    lastName: 'Patient',
    dateOfBirth: '1990-05-10',
    gender: 'female',
    allergies: [],
    notes: [],
    medicalHistory: [],
  },
  latestVitals: null,
  recentVitals: [],
  encounters: [],
  totalEncounters: 0,
  allergies: [],
  notes: [],
  medicalHistory: [],
  appointments: [],
  visits: [],
  labOrders: [],
  totalLabOrders: 0,
  medications: [],
  charges: [],
  invoices: [],
  totalInvoices: 0,
  tasks: [],
  taskSummary: { open: 0, completed: 0 },
  consents: [
    {
      id: '22222222-2222-2222-2222-222222222222',
      purpose: 'treatment',
      status: 'granted',
      scope: 'general care',
      signaturePresent: true,
      signedByName: 'Scan Patient',
      signedAt: '2026-01-05T09:00:00Z',
      expiresAt: '2027-01-05T09:00:00Z',
      withdrawnAt: null,
    },
  ],
  documents: [
    {
      id: '33333333-3333-3333-3333-333333333333',
      name: 'lab-report.pdf',
      category: 'report',
      contentType: 'application/pdf',
      sizeBytes: 240_000,
      createdAt: '2026-01-06T10:00:00Z',
    },
  ],
};

// Shape-correct zones payload for the announcements scan route: two enabled zones so the
// zone select renders real options under axe/VRT (mirrors the PATIENT_360 fixture style).
// Shape-correct department payload for the /kiosk scan route's wayfinding tab.
const KIOSK_DEPARTMENTS = [
  { id: 'aaaa1111-0000-0000-0000-000000000003', name: 'Cardiology', description: 'First floor, past the pharmacy' },
  { id: 'aaaa1111-0000-0000-0000-000000000004', name: 'Radiology', description: 'Ground floor, block B' },
];

const ANNOUNCEMENT_ZONES = [
  { id: 'aaaa1111-0000-0000-0000-000000000001', name: 'Main Display', servicePointId: 'SP1', volume: 90, enabled: true },
  { id: 'aaaa1111-0000-0000-0000-000000000002', name: 'Pharmacy Window', servicePointId: 'SP2', volume: 75, enabled: true },
];

// Shape-correct display payload for the /display scan route: two counters with a now-serving
// token and a priority-ranked next list (mirrors the ANNOUNCEMENT_ZONES fixture style).
const DISPLAY_BOARD = {
  generatedAt: '2026-01-05T09:00:00Z',
  counters: [
    {
      servicePointId: 'SP1',
      servicePointName: 'Counter 1',
      departmentId: 'aaaa1111-0000-0000-0000-000000000003',
      departmentName: 'Cardiology',
      current: { tokenNumber: 'C-03', queueType: 'consult', priority: 'emergency', calledAt: '2026-01-05T08:59:00Z' },
      next: [
        { tokenNumber: 'C-02', queueType: 'consult', priority: 'urgent', calledAt: null },
        { tokenNumber: 'C-01', queueType: 'consult', priority: 'routine', calledAt: null },
      ],
    },
    {
      servicePointId: 'SP2',
      servicePointName: 'Counter 2',
      departmentId: 'aaaa1111-0000-0000-0000-000000000003',
      departmentName: 'Cardiology',
      current: null,
      next: [{ tokenNumber: 'C-04', queueType: 'consult', priority: 'routine', calledAt: null }],
    },
  ],
};

// Shape-correct consult board for the /emergency scan route: one waiting walk-in so the
// triage-lite Red/Yellow/Green buttons render with stable content.
const EMERGENCY_BOARD = [
  {
    queueType: 'consult',
    tokenNumber: 'C-01',
    patientName: 'Arjun Walkin',
    status: 'waiting',
    priority: 'routine',
    estimatedWaitMinutes: 7,
    calledAt: null,
  },
  {
    queueType: 'consult',
    tokenNumber: 'C-02',
    patientName: 'Beena Walkin',
    status: 'called',
    priority: 'urgent',
    estimatedWaitMinutes: null,
    calledAt: '2026-01-05T09:01:00Z',
  },
];

// Shape-correct downtime log for the /downtime scan route: one open window (close button
// renders) and one closed one.
const DOWNTIME_WINDOWS = [
  { id: 'dddd2222-0000-0000-0000-000000000001', reason: 'PG outage drill', startedAt: '2026-01-05T09:00:00Z', endedAt: null, open: true },
  {
    id: 'dddd2222-0000-0000-0000-000000000000',
    reason: 'Network switch replacement',
    startedAt: '2026-01-04T14:00:00Z',
    endedAt: '2026-01-04T15:30:00Z',
    open: false,
  },
];

const SCAN_USER = {
  userId: 'scan-user-0001',
  email: 'scan@squamed.local',
  displayName: 'Scan Operator',
  roles: ['ROLE_ADMIN'],
  permissions: ['*:*:*'],
  themePreference: 'system',
};

const ANALYTICS = {
  overview: {
    totalPatients: 4,
    patientsToday: 1,
    activeEncounters: 1,
    encountersToday: 2,
    completedEncountersToday: 1,
    appointmentsToday: 3,
    pendingAppointments: 1,
    queueWaiting: 2,
    avgWaitMinutes: 7,
    labOrdersToday: 2,
    labPending: 1,
    invoicesToday: 2,
    revenueTodayQar: 450,
    amountDueQar: 1200,
    dispensationsToday: 5,
  },
  patients: {
    total: 4,
    byGender: [],
    byBloodGroup: [],
    registrationsByMonth: [],
    byNationality: [],
  },
  encounters: { total: 2, today: 2, byStatus: [], byType: [], avgDurationMinutes: 18 },
  appointments: { total: 3, today: 3, byStatus: [], byType: [] },
  queue: { waiting: 2, calledToday: 4, completedToday: 2, avgWaitMinutes: 7, byServicePoint: [], byQueueType: [] },
  lab: { total: 2, today: 2, byStatus: [], byResultStatus: [], releasedToday: 1 },
  billing: {
    revenueTodayQar: 450,
    revenueThisWeekQar: 2600,
    revenueThisMonthQar: 9400,
    outstandingQar: 1200,
    byStatus: [],
    chargesPostedToday: 3,
    chargesByCategory: [],
  },
};

// localStorage seeding must happen in an init script so the first render is
// already authenticated (no redirect flash between page load and settle).
export function seedScanSession(page) {
  page.addInitScript(
    ([accessKey, refreshKey, userKey, access, refresh, user]) => {
      window.localStorage.setItem(accessKey, access);
      window.localStorage.setItem(refreshKey, refresh);
      window.localStorage.setItem(userKey, user);
    },
    [
      'squamed.auth.access-token',
      'squamed.auth.refresh-token',
      'squamed.auth.user',
      SCAN_TOKENS.access,
      SCAN_TOKENS.refresh,
      JSON.stringify(SCAN_USER),
    ],
  );
}

function jsonOk(data) {
  return {
    status: 200,
    contentType: 'application/json',
    body: JSON.stringify({ success: true, data }),
  };
}

// Route order matters: Playwright gives the last registered handler priority,
// so the catch-all is registered first and specific payloads after it.
export async function installApiFixtures(page) {
  await page.route('**/api/v1/**', (route) => route.fulfill(jsonOk([])));
  await page.route('**/api/v1/queue/display-board', (route) => route.fulfill(jsonOk(DISPLAY_BOARD)));
  await page.route('**/api/v1/queue/zones', (route) => route.fulfill(jsonOk(ANNOUNCEMENT_ZONES)));
  await page.route('**/api/v1/queue/board?*', (route) => route.fulfill(jsonOk(EMERGENCY_BOARD)));
  await page.route('**/api/v1/downtime/windows', (route) => route.fulfill(jsonOk(DOWNTIME_WINDOWS)));
  await page.route('**/api/v1/hospital-config/hospitals/*/departments', (route) =>
    route.fulfill(jsonOk(KIOSK_DEPARTMENTS)),
  );
  await page.route('**/api/v1/patient360/**', (route) => route.fulfill(jsonOk(PATIENT_360)));
  await page.route('**/api/v1/analytics/**', (route) => {
    const key = route.request().url().split('/analytics/')[1]?.split('?')[0];
    return route.fulfill(jsonOk(ANALYTICS[key] ?? ANALYTICS.overview));
  });
  // 00.15: /settings reads these three shapes; an empty list makes the page throw and the shell never
  // renders, which would leave the route unscannable rather than accessible.
  await page.route('**/api/v1/auth/mfa/setup', (route) =>
    route.fulfill(jsonOk({ otpAuthUrl: 'otpauth://totp/SQUAMED:scan@example.test', secret: 'JBSWY3DPEHPK3PXP' })),
  );
  await page.route('**/api/v1/auth/me', (route) =>
    route.fulfill(
      jsonOk({
        userId: '33333333-3333-3333-3333-333333333333',
        email: 'scan@example.test',
        displayName: 'Scan User',
        roles: ['SYSTEM_ADMIN'],
        permissions: [],
        themePreference: 'clinical',
      }),
    ),
  );  await page.route('**/api/v1/auth/refresh', (route) =>
    route.fulfill(
      jsonOk({
        status: 'SUCCESS',
        accessToken: SCAN_TOKENS.access,
        refreshToken: SCAN_TOKENS.refresh,
        mfaToken: null,
        user: SCAN_USER,
      }),
    ),
  );
}

// Waits until the route has fully rendered: network quiet, document complete,
// and — for authenticated shell routes — the AppShell topbar present.
export async function settleForScan(page, { authenticated = true } = {}) {
  await page.waitForLoadState('networkidle');
  await page.waitForFunction(() => document.readyState === 'complete');
  if (authenticated) {
    await page.getByRole('button', { name: 'Sign out' }).waitFor({ state: 'visible', timeout: 20000 });
  } else {
    await page.getByRole('heading', { name: 'SQUAMED' }).waitFor({ state: 'visible', timeout: 20000 });
  }
  // Bound fonts.ready — evaluate has no timeout, a stuck font request must never hang the gate.
  await page.evaluate(() => Promise.race([document.fonts.ready, new Promise((r) => setTimeout(r, 10000))]));
}