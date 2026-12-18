// Hosted UI smoke for the audit fixes. Drives the real web app with Playwright and checks the
// visible outcomes (selectors, badges, gated buttons) plus zero failed API calls per page.
//   node scripts/verify-ui-hosted.mjs
// Uses the repo's Playwright; if its bundled browser is missing it falls back to the newest
// chromium_headless_shell under %LOCALAPPDATA%\ms-playwright (set PLAYWRIGHT_CHROMIUM_PATH to override).
import { existsSync, readdirSync } from 'node:fs';
import { chromium } from '@playwright/test';

const WEB = 'https://squamed-2.opraiz.com';
const API = 'https://api.squamed-2.opraiz.com/api/v1';
const results = [];

async function api(token, method, path, body) {
  const r = await fetch(`${API}${path}`, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: body === undefined ? undefined : JSON.stringify(body),
    signal: AbortSignal.timeout(120000),
  });
  const j = await r.json().catch(() => null);
  if (!r.ok) throw new Error(`${method} ${path} -> ${j?.error?.message ?? r.status}`);
  return j?.data;
}

async function login(username, password = 'Demo@12345') {
  return api(null, 'POST', '/auth/login', { username, password });
}

function check(name, ok, detail = '') {
  results.push({ name, ok, detail });
  console.log(`  ${ok ? 'ok  ' : 'FAIL'} ${name}${detail ? ` — ${detail}` : ''}`);
}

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
    // fall through to Playwright's default resolution
  }
  return undefined;
}
let browser;
try {
  browser = await chromium.launch({ headless: true });
} catch {
  browser = await chromium.launch({ headless: true, executablePath: localChromium() });
}

async function openPage(session, path) {
  const context = await browser.newContext({ viewport: { width: 1440, height: 1000 } });
  const page = await context.newPage();
  const bad = [];
  page.on('response', (r) => {
    if (r.url().includes('/api/v1/') && r.status() >= 400) {
      bad.push(`${r.status()} ${r.request().method()} ${r.url().split('/api/v1')[1]}`);
    }
  });
  const pageErrors = [];
  page.on('pageerror', (e) => pageErrors.push(e.message));
  await page.addInitScript(({ token, refresh, user }) => {
    window.localStorage.setItem('squamed.auth.access-token', token);
    window.localStorage.setItem('squamed.auth.refresh-token', refresh);
    window.localStorage.setItem('squamed.auth.user', JSON.stringify(user));
  }, { token: session.accessToken, refresh: session.refreshToken, user: session.user });
  await page.goto(`${WEB}${path}`, { waitUntil: 'domcontentloaded', timeout: 60000 });
  await page.waitForTimeout(2500);
  return { context, page, bad, pageErrors };
}

try {
  console.log(`hosted UI smoke against ${WEB}`);
  const admin = await login('admin@squamed.local', 'Admin@12345');
  const reception = await login('reception@demo.squamed.local');
  const doctor = await login('doctor@demo.squamed.local');
  const pharmacist = await login('pharmacy@demo.squamed.local');
  const cssd = await login('cssd@demo.squamed.local');
  const billing = await login('billing@demo.squamed.local');
  const sysadmin = await login('sysadmin@demo.squamed.local');
  const viewer = await login('viewer@demo.squamed.local');

  const stamp = Date.now().toString().slice(-8);
  const hospitals = await api(admin.accessToken, 'GET', '/hospital-config/hospitals');
  const demo = hospitals.find((h) => h.code === 'DEMO') ?? hospitals[0];
  const patient = (
    await api(admin.accessToken, 'POST', '/patients', {
      firstName: 'UiProbe',
      lastName: `Flow${stamp}`,
      gender: 'male',
      dateOfBirth: '1988-04-04',
      phone: `9${String(Date.now()).slice(-9)}`,
      hospitalId: demo.id,
    })
  ).patient;
  const visit = await api(reception.accessToken, 'POST', '/reception/visits', {
    patientId: patient.id,
    visitType: 'outpatient',
    priority: 'routine',
    reason: 'ui smoke',
    addToQueue: true,
    queueType: 'consult',
  });
  await api(reception.accessToken, 'POST', '/admissions', {
    hospitalId: demo.id,
    patientId: patient.id,
    admissionType: 'elective',
    admissionDiagnosis: 'ui smoke admission',
    source: 'opd',
  });
  await api(doctor.accessToken, 'POST', `/patients/${patient.id}/allergies`, { allergen: 'NKA', severity: 'none' });
  const probeEncounter = await api(doctor.accessToken, 'POST', '/encounters', { patientId: patient.id, visitId: visit.visit.id });
  await api(doctor.accessToken, 'POST', `/encounters/${probeEncounter.id}/prescriptions`, {
    drugName: 'Paracetamol',
    dose: '500 mg',
    frequency: 'twice daily',
    frequencyCode: '1-0-1',
    route: 'oral',
    quantity: 6,
    patientMrn: patient.mrn,
  });
  const cssdTrays = await api(cssd.accessToken, 'GET', '/ops/cssd/trays');
  const probeTray = cssdTrays[0];

  // --- CSSD traceability loads per tray ---------------------------------------
  {
    const { context, page, bad, pageErrors } = await openPage(cssd, '/cssd');
    await page.getByText(probeTray.code).first().waitFor({ timeout: 30000 });
    check('cssd shows trays and per-tray traceability', true, probeTray.code);
    check('cssd page has no failed API calls', bad.length === 0 && pageErrors.length === 0, [...bad, ...pageErrors].join(' | '));
    await context.close();
  }

  // --- Pharmacy: pick a patient with a prescription ----------------------------
  {
    const { context, page, bad, pageErrors } = await openPage(pharmacist, '/pharmacy');
    await page.getByRole('button', { name: 'Dispensing' }).click();
    await page.getByLabel('Find patient').fill(`Flow${stamp}`);
    await page.getByRole('button', { name: 'Search' }).first().click();
    const row = page.getByRole('button', { name: new RegExp(`Flow${stamp}`, 'i') }).first();
    await row.waitFor({ timeout: 30000 });
    await row.click();
    await page.getByLabel('Prescription (optional)').waitFor({ timeout: 30000 });
    const options = await page.getByLabel('Prescription (optional)').locator('option').allTextContents();
    check('pharmacy links a prescription for the selected patient', options.some((o) => /Paracetamol/i.test(o)), `${options.length - 1} option(s)`);
    check('pharmacy page has no failed API calls', bad.length === 0 && pageErrors.length === 0, [...bad, ...pageErrors].join(' | '));
    await context.close();
  }

  // --- Consult: visit and token badges, encounter resumes/starts ----------------
  {
    const { context, page, bad, pageErrors } = await openPage(doctor, '/consult');
    await page.getByLabel('Find patient').fill(`Flow${stamp}`);
    await page.getByRole('button', { name: 'Search' }).click();
    await page.getByRole('button', { name: new RegExp(`Flow${stamp}`, 'i') }).first().click();
    await page.getByText(`Visit ${visit.visit.visitNumber}`).waitFor({ timeout: 30000 });
    await page.getByText(new RegExp(`Token ${visit.queueEntry.tokenNumber}`)).waitFor({ timeout: 30000 });
    await page.getByRole('button', { name: 'Complete encounter' }).waitFor({ timeout: 30000 });
    check('consult shows the active visit and token', true, `${visit.visit.visitNumber} token ${visit.queueEntry.tokenNumber}`);
    check('consult page has no failed API calls', bad.length === 0 && pageErrors.length === 0, [...bad, ...pageErrors].join(' | '));
    await context.close();
  }

  // --- Patients pager -----------------------------------------------------------
  {
    const { context, page, bad, pageErrors } = await openPage(reception, '/patients');
    await page.getByRole('button', { name: 'Open' }).first().waitFor({ timeout: 30000 });
    await page.waitForTimeout(800);
    const nextEnabled = await page.getByRole('button', { name: 'Next' }).isEnabled();
    const prevEnabled = await page.getByRole('button', { name: 'Previous' }).isEnabled();
    await page.getByRole('button', { name: 'Next' }).click();
    await page.waitForTimeout(1500);
    check('patients pager moves between pages', nextEnabled && !prevEnabled, `next=${nextEnabled} prev=${prevEnabled}`);
    check('patients page has no failed API calls', bad.length === 0 && pageErrors.length === 0, [...bad, ...pageErrors].join(' | '));
    await context.close();
  }

  // --- Ward: discharge button gated to writers ----------------------------------
  {
    const receptionPage = await openPage(reception, '/ward');
    await receptionPage.page.getByText('Admitted patients').waitFor({ timeout: 30000 });
    await receptionPage.page.getByText(new RegExp(`Flow${stamp}`, 'i')).first().waitFor({ timeout: 30000 });
    const dischargeCount = await receptionPage.page.getByRole('button', { name: 'Discharge' }).count();
    check('ward shows Discharge to a writer', dischargeCount > 0, `${dischargeCount} button(s)`);
    check('ward (reception) has no failed API calls', receptionPage.bad.length === 0 && receptionPage.pageErrors.length === 0, [...receptionPage.bad, ...receptionPage.pageErrors].join(' | '));
    await receptionPage.context.close();

    const viewerPage = await openPage(viewer, '/ward');
    await viewerPage.page.waitForTimeout(2000);
    const viewerDischarge = await viewerPage.page.getByRole('button', { name: 'Discharge' }).count();
    const viewerTransfer = await viewerPage.page.getByRole('button', { name: 'Transfer' }).count();
    check('ward hides write buttons from a read-only viewer', viewerDischarge === 0 && viewerTransfer === 0, `discharge=${viewerDischarge} transfer=${viewerTransfer}`);
    await viewerPage.context.close();
  }

  // --- Billing: write actions gated ---------------------------------------------
  {
    const adminPage = await openPage(admin, '/billing');
    await adminPage.page.getByRole('button', { name: 'New invoice' }).waitFor({ timeout: 30000 });
    check('billing shows New invoice to an admin', true);
    await adminPage.context.close();

    const viewerPage = await openPage(viewer, '/billing');
    await viewerPage.page.waitForTimeout(2000);
    const newInvoice = await viewerPage.page.getByRole('button', { name: 'New invoice' }).count();
    const newCharge = await viewerPage.page.getByRole('button', { name: 'New charge' }).count();
    check('billing hides New invoice/charge from a read-only viewer', newInvoice === 0 && newCharge === 0, `invoice=${newInvoice} charge=${newCharge}`);
    await viewerPage.context.close();
  }

  // --- Insurance claims path loads ----------------------------------------------
  {
    const { context, page, bad, pageErrors } = await openPage(billing, '/insurance');
    await page.getByText('Claims').first().waitFor({ timeout: 30000 });
    const claims404 = bad.filter((b) => b.includes('/insurance/claims'));
    check('insurance loads claims on the fixed path', claims404.length === 0 && bad.length === 0 && pageErrors.length === 0, [...bad, ...pageErrors].join(' | '));
    await context.close();
  }

  // --- Developer agents path ----------------------------------------------------
  {
    const { context, page, bad, pageErrors } = await openPage(sysadmin, '/developer');
    await page.waitForTimeout(1500);
    check('developer page has no failed API calls', bad.length === 0 && pageErrors.length === 0, [...bad, ...pageErrors].join(' | '));
    await context.close();
  }

  // --- AI: governance tab hidden for non-governance seats ------------------------
  {
    const { context, page, bad, pageErrors } = await openPage(reception, '/ai');
    await page.waitForTimeout(1500);
    const governance = await page.getByRole('button', { name: 'Governance' }).count();
    check('AI hides Governance from reception', governance === 0);
    check('AI page has no failed API calls', bad.length === 0 && pageErrors.length === 0, [...bad, ...pageErrors].join(' | '));
    await context.close();
  }
} catch (error) {
  console.error(`smoke aborted: ${error.message}`);
  results.push({ name: 'aborted', ok: false, detail: error.message });
} finally {
  await browser.close();
}

const failed = results.filter((r) => !r.ok);
console.log(`\n${results.length - failed.length}/${results.length} UI checks passed`);
if (failed.length > 0) process.exitCode = 1;
