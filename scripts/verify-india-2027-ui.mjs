// Targeted hosted UI verification for the 2026-12-24 India 2027 modules.
// Read-only: blocks all non-GET API mutations (except auth refresh).
import { existsSync, readdirSync } from 'node:fs';
import { chromium } from '@playwright/test';

const WEB = 'https://squamed-2.opraiz.com';
const API = 'https://api.squamed-2.opraiz.com/api/v1';
const PASSWORD = 'Demo@12345';
const USER = process.env.SQUAMED_UI_USER ?? 'hospital.admin@demo.squamed.local';

function localChromium() {
  if (process.env.PLAYWRIGHT_CHROMIUM_PATH) return process.env.PLAYWRIGHT_CHROMIUM_PATH;
  try {
    const root = `${process.env.LOCALAPPDATA}\\ms-playwright`;
    for (const dir of readdirSync(root)) {
      if (!dir.startsWith('chromium_headless_shell-')) continue;
      const candidate = `${root}\\${dir}\\chrome-headless-shell-win64\\chrome-headless-shell.exe`;
      if (existsSync(candidate)) return candidate;
    }
  } catch {
    /* default */
  }
  return undefined;
}

async function login(username) {
  let lastError;
  for (let attempt = 0; attempt < 5; attempt += 1) {
    try {
      const r = await fetch(`${API}/auth/login`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username, password: PASSWORD }),
        signal: AbortSignal.timeout(120000),
      });
      const j = await r.json().catch(() => null);
      if (!r.ok || !j?.data) throw new Error(`login ${username} -> ${j?.error?.message ?? r.status}`);
      return j.data;
    } catch (error) {
      lastError = error;
      await new Promise((resolve) => setTimeout(resolve, 3000));
    }
  }
  throw lastError;
}

const session = await login(USER);
let browser;
try {
  browser = await chromium.launch({ headless: true });
} catch {
  browser = await chromium.launch({ headless: true, executablePath: localChromium() });
}
const context = await browser.newContext({ viewport: { width: 1440, height: 1000 } });
const page = await context.newPage();
page.setDefaultTimeout(15000);
page.setDefaultNavigationTimeout(45000);
await page.route('**/api/v1/**', (route) => {
  const request = route.request();
  const method = request.method();
  const path = new URL(request.url()).pathname;
  if (method === 'GET' || method === 'HEAD' || method === 'OPTIONS' || path.endsWith('/auth/refresh')) return route.continue();
  return route.abort();
});
let current = { api: [], console: [], pageErrors: [] };
page.on('response', (r) => {
  if (!r.url().includes('/api/v1/')) return;
  if (r.status() >= 400) current.api.push(`${r.status()} ${r.request().method()} ${r.url().split('/api/v1')[1]}`);
});
page.on('pageerror', (e) => current.pageErrors.push(e.message));
page.on('console', (m) => {
  if (m.type() !== 'error') return;
  const text = m.text();
  if (text.startsWith('Failed to load resource')) return;
  if (current.console.length < 10) current.console.push(text.slice(0, 220));
});
await page.addInitScript(({ token, refresh, user }) => {
  if (window.localStorage.getItem('squamed.auth.access-token')) return;
  window.localStorage.setItem('squamed.auth.access-token', token);
  window.localStorage.setItem('squamed.auth.refresh-token', refresh);
  window.localStorage.setItem('squamed.auth.user', JSON.stringify(user));
}, { token: session.accessToken, refresh: session.refreshToken, user: session.user });

const findings = [];
function record(route, action) {
  for (const api of new Set(current.api)) findings.push(`API ${api} @ ${action} - ${route}`);
  for (const err of new Set(current.pageErrors)) findings.push(`PAGEERROR ${err.slice(0, 160)} @ ${action} - ${route}`);
  for (const err of new Set(current.console)) findings.push(`CONSOLE ${err} @ ${action} - ${route}`);
  current = { api: [], console: [], pageErrors: [] };
}
async function goto(route) {
  for (let attempt = 0; attempt < 2; attempt += 1) {
    try {
      const resp = await page.goto(`${WEB}${route}`, { waitUntil: 'domcontentloaded', timeout: 45000 });
      await page.waitForTimeout(700);
      await page.waitForLoadState('networkidle', { timeout: 3000 }).catch(() => {});
      await page.waitForTimeout(200);
      return resp?.status() ?? 0;
    } catch {
      await page.waitForTimeout(1500);
    }
  }
  return 0;
}

const checks = [];
async function visit(route, expectedText) {
  let status = await goto(route);
  let text = '';
  for (let attempt = 0; attempt < 3; attempt += 1) {
    if (expectedText) {
      await page
        .waitForFunction((needle) => document.body.innerText.includes(needle), expectedText, { timeout: 15000 })
        .catch(() => {});
    }
    text = await page.locator('body').innerText().catch(() => '');
    if (status === 200 && (!expectedText || text.includes(expectedText))) break;
    if (attempt < 2) {
      current = { api: [], console: [], pageErrors: [] };
      await page.waitForTimeout(2000);
      status = await goto(route);
    }
  }
  const ok = status === 200 && (!expectedText || text.includes(expectedText));
  checks.push({ name: `page ${route}`, ok, detail: `HTTP ${status}${expectedText ? `, text=${text.includes(expectedText)}` : ''}` });
  record(route, 'page load');
}
async function clickText(route, label, expectedText) {
  const target = page.getByRole('button', { name: label }).first();
  if ((await target.count()) > 0) {
    await target.click().catch(() => {});
    await page.waitForTimeout(900);
    await page.waitForLoadState('networkidle', { timeout: 2500 }).catch(() => {});
    if (expectedText) {
      await page
        .waitForFunction((needle) => document.body.innerText.includes(needle), expectedText, { timeout: 30000 })
        .catch(() => {});
    }
    const text = await page.locator('body').innerText().catch(() => '');
    checks.push({ name: `tab ${label} @ ${route}`, ok: !expectedText || text.includes(expectedText), detail: expectedText ? `text=${text.includes(expectedText)}` : '' });
  } else {
    checks.push({ name: `tab ${label} @ ${route}`, ok: false, detail: 'button not found' });
  }
  record(route, `button ${label}`);
}

await visit('/home', 'Priority actions');
await visit('/patients', 'Patient');
await visit('/appointments', 'Appointment');
await visit('/reception', 'Reception');
await visit('/consult', 'Consultation');
await visit('/orders', 'Order');
await visit('/ward', 'Ward');
await visit('/nursing', 'Nursing');
await visit('/surgery', 'Theatre');
await visit('/laboratory', 'Laboratory');
await visit('/radiology', 'Radiology');
await visit('/pharmacy', 'Pharmacy');
await visit('/billing', 'Billing');
await visit('/insurance', 'Insurance');
await visit('/command-centre', 'Command');
await visit('/public-health', 'Public');
await visit('/config-studio', 'Config');
await visit('/cath-lab', 'Cath');
await visit('/transplant', 'Transplant');
await visit('/revenue-integrity', 'Revenue');
await visit('/patient-engage', 'Patient engagement hub');
await visit('/supply-compliance', 'Supply');
await visit('/rcm-workbench', 'RCM');
await visit('/maternity-ops', 'Maternity');
await visit('/transfusion', 'Transfusion');
await visit('/critical-care', 'Critical');
await visit('/group-ops', 'Group');
await visit('/dialysis-ops', 'Dialysis');
await visit('/oncology-ops', 'Oncology');
await visit('/ai-clinical', 'AI');
await visit('/mrd-ops', 'MRD');
await visit('/licence-ops', 'Licen');
await visit('/community-ops', 'Community');
await visit('/infection-ops', 'Infection');
await visit('/diagnostics-ops', 'Diagnostics');
await visit('/pharmacy-ops', 'Pharmacy');
await visit('/migration-ops', 'Legacy migration');
await visit('/ai-ops', 'AI');
await visit('/patient-access', 'Patient');
await visit('/program-ops', 'National');
await visit('/ai-governance', 'AI');
await visit('/quality-ops', 'Quality');
await visit('/security-ops', 'Security');
await visit('/support-ops', 'Support');
await visit('/approvals', 'Human');
await visit('/cpoe', 'CPOE');
await visit('/emergency-ops', 'Emergency');
await visit('/icu-ops', 'ICU');
await visit('/specialty-ops', 'Specialty');
await visit('/diagnostics-plus', 'Diagnostics');
await visit('/pharmacy-plus', 'Pharmacy');
await visit('/payer-ops', 'Payer');
await visit('/supply-plus', 'Supply');
await visit('/facilities-ops', 'Facilities');
await visit('/hr-plus', 'HR');
await visit('/patient-plus', 'Patient');
await visit('/terminology', 'Terminology');
await visit('/adapter-hub', 'Adapter');
await visit('/data-plus', 'Data');
await visit('/enterprise-plus', 'Enterprise');
await visit('/security-plus', 'Security');
await visit('/ai-2027', 'AI');
await visit('/ai-workflows', 'AI');
await visit('/config-plus', 'Configuration');
await visit('/compliance-plus', 'Compliance');
await visit('/blood-bank-plus', 'Blood');
await visit('/maternal-child', 'Maternal');
await visit('/programs-plus', 'National');
await visit('/onco-plus', 'Oncology');
await visit('/clinical-chart', 'Clinical');
await visit('/clinical-pathways', 'Clinical');
await visit('/specialty-clinics', 'Specialty');
await visit('/consent-center', 'Consent');
await visit('/emergency-protocols', 'Emergency');
await visit('/nursing-plus', 'Nursing');
await visit('/dialysis-plus', 'Dialysis');
await visit('/paediatrics-plus', 'Paediatrics');
await visit('/rcm-depth', 'RCM');
await visit('/finance-depth', 'Finance');
await visit('/hr-payroll', 'HR');
await visit('/patient-engagement-plus', 'Patient');
await visit('/staff-experience', 'Staff');
await visit('/enterprise-ops', 'Enterprise');
await visit('/imaging-ops', 'Imaging');
await visit('/realtime-ops', 'Realtime');
await visit('/device-ops', 'Device');
await visit('/interop-cert', 'Interop');
await visit('/resilience-ops', 'Resilience');
await visit('/security-console', 'Security');
await visit('/ai-production', 'AI');
await visit('/mobile-ux', 'Mobile');
await visit('/designer', 'Designer');
await visit('/clinical-content', 'Clinical');
await visit('/patient-mobile', 'Patient');
await visit('/workforce-plus', 'Workforce');
await visit('/vendor-depth', 'Vendor');
await visit('/finance-ext', 'Finance');
await visit('/dicom-viewer', 'DICOM');
await visit('/live-push', 'Live');
await visit('/designer-canvas', 'Designer');
await visit('/ai-execution', 'AI');
await visit('/ops-runner', 'Operations');
await visit('/erp-adapter', 'ERP');
await visit('/provider-ops', 'Provider');
await visit('/scan-ops', 'Scan');
await visit('/locales-plus', 'Locales');
await visit('/sandbox-runner', 'Sandbox');
await visit('/telehealth', 'Telehealth');
await visit('/ux-ops', 'UX');
await visit('/table-ops', 'Data');
await visit('/form-kit', 'Form');
await visit('/a11y-ops', 'Accessibility');
await visit('/journeys', 'Journey');
await visit('/frontdesk', 'Reception');
await visit('/opd-flow', 'Consultation');
await visit('/ed-flow', 'Emergency');
await visit('/ipd-flow', 'Ward');
await visit('/ot-flow', 'Theatre');
await visit('/pharmacy-counter', 'Pharmacy');
await visit('/lab-worklist', 'Laboratory');
await visit('/radiology-worklist', 'Radiology');
await visit('/billing-counter', 'Billing');
await visit('/insurance-counter', 'Insurance');
await visit('/setup-wizard', 'Setup');
await visit('/workflow-engine', 'Workflow');
await visit('/rules-engine', 'Rules');
await visit('/charge-engine', 'Charge');
await visit('/rcm-engine', 'RCM');
await visit('/inventory-engine', 'Inventory');
await visit('/hitl-engine', 'HITL');
await visit('/consent-engine', 'Consent');
await visit('/abac-engine', 'ABAC');
await visit('/realtime-sync', 'Realtime');
await visit('/offline-engine', 'Offline');
await visit('/print-engine', 'Print');
await visit('/search-engine', 'Search');
await visit('/role-cockpits', 'Role');
await visit('/reliability-ops', 'Reliability');
await visit('/content-i18n', 'Translation');
await visit('/mobile-app', 'Squamed Mobile');
await visit('/emergency', 'Emergency');
await clickText('/emergency', 'India protocols', 'Snake');
await visit('/hr', 'HR');
{
  const select = page.locator('select').first();
  if ((await select.count()) > 0) {
    await select.selectOption('statutory-payroll').catch(() => {});
    await page.waitForTimeout(900);
    await page.waitForLoadState('networkidle', { timeout: 2500 }).catch(() => {});
    const text = await page.locator('body').innerText().catch(() => '');
    checks.push({ name: 'tab India statutory payroll @ /hr', ok: text.includes('PF') || text.includes('Statutory'), detail: `text=${text.includes('PF')}` });
  } else {
    checks.push({ name: 'tab India statutory payroll @ /hr', ok: false, detail: 'workforce select not found' });
  }
  record('/hr', 'select statutory-payroll');
}

await browser.close();
let passed = 0;
let failed = 0;
for (const check of checks) {
  if (check.ok) {
    passed += 1;
    console.log(`PASS ${check.name}${check.detail ? ` :: ${check.detail}` : ''}`);
  } else {
    failed += 1;
    console.log(`FAIL ${check.name}${check.detail ? ` :: ${check.detail}` : ''}`);
  }
}
const distinct = [...new Set(findings)];
if (distinct.length > 0) {
  failed += distinct.length;
  console.log(`\n${distinct.length} finding(s):`);
  for (const finding of distinct) console.log(`  ${finding}`);
} else {
  passed += 1;
  console.log('PASS no failed API calls, page errors or console errors');
}
console.log(`\n${passed} passed, ${failed} failed`);
process.exit(failed === 0 ? 0 : 1);

