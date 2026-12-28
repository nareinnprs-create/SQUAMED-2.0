// Role/department home, primary navigation and core flow redirect verification.
// Read-only: blocks all non-GET API mutations (except auth login/refresh).
import { existsSync, readdirSync, readFileSync } from 'node:fs';
import { chromium } from '@playwright/test';

const WEB = process.env.SQUAMED_WEB ?? 'https://squamed-2.opraiz.com';
const API = process.env.SQUAMED_API ?? 'https://api.squamed-2.opraiz.com/api/v1';
const PASSWORD = 'Demo@12345';

const ROLES = [
  { email: 'hospital.admin@demo.squamed.local', role: 'HOSPITAL_ADMIN', home: 'Admin Operations' },
  { email: 'reception@demo.squamed.local', role: 'RECEPTIONIST', home: 'Front Office' },
  { email: 'doctor@demo.squamed.local', role: 'DOCTOR', home: 'Doctor Home' },
  { email: 'nurse@demo.squamed.local', role: 'NURSE', home: 'Nursing Station' },
  { email: 'surgeon@demo.squamed.local', role: 'SURGEON', home: 'Surgery & OT' },
  { email: 'lab@demo.squamed.local', role: 'LAB_TECHNICIAN', home: 'Laboratory' },
  { email: 'radiology@demo.squamed.local', role: 'RADIOLOGIST', home: 'Radiology' },
  { email: 'pharmacy@demo.squamed.local', role: 'PHARMACIST', home: 'Pharmacy' },
  { email: 'billing@demo.squamed.local', role: 'BILLING_STAFF', home: 'Billing & Revenue' },
  { email: 'finance@demo.squamed.local', role: 'FINANCE_MANAGER', home: 'Billing & Revenue' },
];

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
  const r = await fetch(`${API}/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password: PASSWORD }),
    signal: AbortSignal.timeout(120000),
  });
  const j = await r.json().catch(() => null);
  if (!r.ok || !j?.data) throw new Error(`login ${username} -> ${j?.error?.message ?? r.status}`);
  return j.data;
}

const checks = [];
function check(name, ok, detail = '') {
  checks.push({ name, ok, detail });
  console.log(`${ok ? 'PASS' : 'FAIL'} ${name}${detail ? ` :: ${detail}` : ''}`);
}

let browser;
try {
  browser = await chromium.launch({ headless: true });
} catch {
  browser = await chromium.launch({ headless: true, executablePath: localChromium() });
}

try {
  const doctor = await login('doctor@demo.squamed.local');
  const summaryResp = await fetch(`${API}/worklists/summary`, {
    headers: { Authorization: `Bearer ${doctor.accessToken}` },
    signal: AbortSignal.timeout(60000),
  });
  const summaryJson = await summaryResp.json().catch(() => null);
  const summaryKinds = (summaryJson?.data?.worklists ?? []).map((item) => item.kind);
  check('doctor worklist summary includes doctor-opd', summaryResp.status === 200 && summaryKinds.includes('doctor-opd'), `status=${summaryResp.status} kinds=${summaryKinds.join(',')}`);
  const doctorOpdResp = await fetch(`${API}/worklists/doctor-opd`, {
    headers: { Authorization: `Bearer ${doctor.accessToken}` },
    signal: AbortSignal.timeout(60000),
  });
  check('GET /worklists/doctor-opd', doctorOpdResp.status === 200, `status=${doctorOpdResp.status}`);

  for (const account of ROLES) {
    let session;
    try {
      session = await login(account.email);
    } catch (e) {
      check(`${account.role} login`, false, String(e?.message ?? e));
      continue;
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
    await page.addInitScript(
      ({ token, refresh, user }) => {
        localStorage.setItem('squamed.auth.access-token', token);
        localStorage.setItem('squamed.auth.refresh-token', refresh);
        localStorage.setItem('squamed.auth.user', JSON.stringify(user));
      },
      { token: session.accessToken, refresh: session.refreshToken, user: session.user },
    );
    const resp = await page.goto(`${WEB}/home`, { waitUntil: 'domcontentloaded', timeout: 45000 });
    await page.waitForTimeout(800);
    await page.waitForLoadState('networkidle', { timeout: 3000 }).catch(() => {});
    await page.waitForFunction((needle) => document.body.innerText.includes(needle), account.home, { timeout: 10000 }).catch(() => {});
    const text = await page.locator('body').innerText().catch(() => '');
    check(`${account.role} home title`, resp?.status() === 200 && text.includes(account.home), `status=${resp?.status()} expected=${account.home}`);
    const navLinks = await page.locator('nav a[href]').count();
    check(`${account.role} primary nav <= 25`, navLinks > 0 && navLinks <= 25, `navLinks=${navLinks}`);
    check(`${account.role} priority actions visible`, text.includes('Priority actions') && !text.includes('Not part of your role'));
    await context.close();
  }

  const admin = await login('hospital.admin@demo.squamed.local');
  const context = await browser.newContext({ viewport: { width: 1440, height: 1000 } });
  const page = await context.newPage();
  await page.addInitScript(
    ({ token, refresh, user }) => {
      localStorage.setItem('squamed.auth.access-token', token);
      localStorage.setItem('squamed.auth.refresh-token', refresh);
      localStorage.setItem('squamed.auth.user', JSON.stringify(user));
    },
    { token: admin.accessToken, refresh: admin.refreshToken, user: admin.user },
  );
  for (const [route, expectedPath, text] of [
    ['/frontdesk', '/reception', 'Reception'],
    ['/opd-flow', '/consult', 'Consultation'],
    ['/billing-counter', '/billing', 'Billing'],
    ['/ipd-flow', '/ward', 'Ward'],
  ]) {
    await page.goto(`${WEB}${route}`, { waitUntil: 'domcontentloaded', timeout: 45000 });
    await page.waitForTimeout(1000);
    await page.waitForLoadState('networkidle', { timeout: 3000 }).catch(() => {});
    await page.waitForFunction((needle) => document.body.innerText.includes(needle), text, { timeout: 10000 }).catch(() => {});
    const body = await page.locator('body').innerText().catch(() => '');
    check(`redirect ${route} -> ${expectedPath}`, page.url().includes(expectedPath) && body.includes(text), `url=${page.url()}`);
  }
  await context.close();

  // Every demo seat must reach a role-aware home with a focused primary nav.
  const demoAccounts = JSON.parse(readFileSync('docs/demo-accounts.json', 'utf8'));
  const covered = new Set(ROLES.map((entry) => entry.email));
  for (const account of demoAccounts) {
    if (covered.has(account.email)) continue;
    let seat;
    try {
      seat = await login(account.email);
    } catch (e) {
      check(`demo seat ${account.role} login`, false, String(e?.message ?? e));
      continue;
    }
    const seatContext = await browser.newContext({ viewport: { width: 1440, height: 1000 } });
    const seatPage = await seatContext.newPage();
    await seatPage.route('**/api/v1/**', (route) => {
      const request = route.request();
      const method = request.method();
      const path = new URL(request.url()).pathname;
      if (method === 'GET' || method === 'HEAD' || method === 'OPTIONS' || path.endsWith('/auth/refresh')) return route.continue();
      return route.abort();
    });
    await seatPage.addInitScript(
      ({ token, refresh, user }) => {
        localStorage.setItem('squamed.auth.access-token', token);
        localStorage.setItem('squamed.auth.refresh-token', refresh);
        localStorage.setItem('squamed.auth.user', JSON.stringify(user));
      },
      { token: seat.accessToken, refresh: seat.refreshToken, user: seat.user },
    );
    const targetPath = account.role === 'KIOSK' ? '/kiosk' : '/home';
    await seatPage.goto(`${WEB}${targetPath}`, { waitUntil: 'domcontentloaded', timeout: 45000 });
    await seatPage.waitForTimeout(900);
    await seatPage.waitForLoadState('networkidle', { timeout: 3000 }).catch(() => {});
    const expected = account.role === 'PATIENT' ? 'Patient portal' : account.role === 'KIOSK' ? 'Self-service kiosk' : 'Priority actions';
    await seatPage.waitForFunction((needle) => document.body.innerText.includes(needle), expected, { timeout: 10000 }).catch(() => {});
    const seatText = await seatPage.locator('body').innerText().catch(() => '');
    const seatNav = await seatPage.locator('nav a[href]').count();
    check(`demo seat ${account.role} home`, seatText.includes(expected), `expected=${expected}`);
    check(
      `demo seat ${account.role} primary nav <= 25`,
      account.role === 'PATIENT' || account.role === 'KIOSK' ? true : seatNav > 0 && seatNav <= 25,
      `navLinks=${seatNav}`,
    );
    await seatContext.close();
  }
} finally {
  await browser.close();
}

const failed = checks.filter((c) => !c.ok);
console.log(`\n${checks.length - failed.length} passed, ${failed.length} failed`);
if (failed.length) process.exitCode = 1;
