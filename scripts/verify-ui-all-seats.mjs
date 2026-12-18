// Hosted browser sweep: for every demo seat, open every page its own sidebar links to and report
// failed API calls, uncaught page errors, console errors and broken/redirected pages.
//
//   node scripts/verify-ui-all-seats.mjs
//   node scripts/verify-ui-all-seats.mjs --only reception@demo.squamed.local
//
// Creates no data. Read-only navigation only.
import { existsSync, readdirSync } from 'node:fs';
import { chromium } from '@playwright/test';

const WEB = 'https://squamed-2.opraiz.com';
const API = 'https://api.squamed-2.opraiz.com/api/v1';
const PASSWORD = 'Demo@12345';
const CONCURRENCY = 3;

const SEATS = [
  'hospital.admin@demo.squamed.local',
  'reception@demo.squamed.local',
  'doctor@demo.squamed.local',
  'surgeon@demo.squamed.local',
  'nurse@demo.squamed.local',
  'lab@demo.squamed.local',
  'pathologist@demo.squamed.local',
  'radiology@demo.squamed.local',
  'pharmacy@demo.squamed.local',
  'billing@demo.squamed.local',
  'finance@demo.squamed.local',
  'hr@demo.squamed.local',
  'procurement@demo.squamed.local',
  'cssd@demo.squamed.local',
  'qms@demo.squamed.local',
  'group.admin@demo.squamed.local',
  'kiosk@demo.squamed.local',
  'sysadmin@demo.squamed.local',
  'ceo@demo.squamed.local',
  'cfo@demo.squamed.local',
  'cmo@demo.squamed.local',
  'coo@demo.squamed.local',
  'dept.admin@demo.squamed.local',
  'anaesthetist@demo.squamed.local',
  'therapist@demo.squamed.local',
  'billing.supervisor@demo.squamed.local',
  'cashier@demo.squamed.local',
  'coder@demo.squamed.local',
  'radiology.tech@demo.squamed.local',
  'contact.centre@demo.squamed.local',
  'patient.experience@demo.squamed.local',
  'facilities@demo.squamed.local',
  'kitchen@demo.squamed.local',
  'group.auditor@demo.squamed.local',
  'viewer@demo.squamed.local',
];

const args = process.argv.slice(2);
const onlyArg = args.includes('--only') ? args[args.indexOf('--only') + 1] : null;
const seats = onlyArg ? SEATS.filter((s) => s === onlyArg) : SEATS;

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

let browser;
try {
  browser = await chromium.launch({ headless: true });
} catch {
  browser = await chromium.launch({ headless: true, executablePath: localChromium() });
}

const findings = new Map(); // key -> { seats:Set, pages:Set }
function addFinding(key, seat, page) {
  if (!findings.has(key)) findings.set(key, { seats: new Set(), pages: new Set() });
  const entry = findings.get(key);
  entry.seats.add(seat);
  entry.pages.add(page);
}

let pagesChecked = 0;
const seatSummaries = [];

async function sweepSeat(seat) {
  const label = seat.split('@')[0];
  let session;
  try {
    session = await login(seat);
  } catch (e) {
    addFinding(`LOGIN FAILED: ${e.message}`, label, '/');
    console.log(`[fail] ${label}: login`);
    return;
  }
  const context = await browser.newContext({ viewport: { width: 1440, height: 1000 } });
  const page = await context.newPage();
  page.setDefaultTimeout(15000);
  page.setDefaultNavigationTimeout(45000);
  let current = { route: '/dashboard', api: [], console: [], pageErrors: [] };
  page.on('response', (r) => {
    if (!r.url().includes('/api/v1/')) return;
    if (r.status() >= 400) {
      current.api.push(`${r.status()} ${r.request().method()} ${r.url().split('/api/v1')[1]}`);
    }
  });
  page.on('pageerror', (e) => current.pageErrors.push(e.message));
  page.on('console', (m) => {
    if (m.type() !== 'error') return;
    const text = m.text();
    if (text.startsWith('Failed to load resource')) return;
    if (current.console.length < 5) current.console.push(text.slice(0, 200));
  });
  await page.addInitScript(({ token, refresh, user }) => {
    window.localStorage.setItem('squamed.auth.access-token', token);
    window.localStorage.setItem('squamed.auth.refresh-token', refresh);
    window.localStorage.setItem('squamed.auth.user', JSON.stringify(user));
  }, { token: session.accessToken, refresh: session.refreshToken, user: session.user });

  try {
    try {
      await page.goto(`${WEB}/dashboard`, { waitUntil: 'domcontentloaded', timeout: 60000 });
    } catch {
      // One retry: a deploy propagation or cold edge can exceed the first navigation timeout.
      await page.waitForTimeout(3000);
      await page.goto(`${WEB}/dashboard`, { waitUntil: 'domcontentloaded', timeout: 60000 });
    }
    await page.locator('nav[aria-label="Sidebar navigation"]').waitFor({ timeout: 20000 }).catch(() => {});
    await page.waitForTimeout(400);
    const hrefs = await page
      .locator('nav[aria-label="Sidebar navigation"] a[href]')
      .evaluateAll((els) => [...new Set(els.map((el) => el.getAttribute('href')).filter(Boolean))]);
    const routes = [...new Set(hrefs)];
    if (routes.length === 0) {
      addFinding('NO SIDEBAR LINKS', label, '/dashboard');
      console.log(`[fail] ${label}: no sidebar links`);
      return;
    }

    for (const route of routes) {
      current = { route, api: [], console: [], pageErrors: [] };
      let status = 0;
      try {
        let resp;
        try {
          resp = await page.goto(`${WEB}${route}`, { waitUntil: 'domcontentloaded', timeout: 45000 });
        } catch {
          await page.waitForTimeout(2000);
          resp = await page.goto(`${WEB}${route}`, { waitUntil: 'domcontentloaded', timeout: 45000 });
        }
        status = resp?.status() ?? 0;
        await page.waitForTimeout(700);
        await page.waitForLoadState('networkidle', { timeout: 2500 }).catch(() => {});
        await page.waitForTimeout(150);
      } catch (e) {
        addFinding(`NAV ERROR: ${e.message.split('\n')[0].slice(0, 120)}`, label, route);
        continue;
      }
      pagesChecked += 1;
      if (status >= 400) addFinding(`DOCUMENT HTTP ${status}`, label, route);
      if (page.url().endsWith('/login') && route !== '/login') addFinding('REDIRECTED TO /login', label, route);
      const text = await page.locator('body').innerText().catch(() => '');
      if (/Application error|Something went wrong|This page could not be found|Unhandled Runtime Error/i.test(text)) {
        addFinding('ERROR TEXT ON PAGE', label, route);
      }
      for (const api of new Set(current.api)) addFinding(`API ${api}`, label, route);
      for (const err of new Set(current.pageErrors)) addFinding(`PAGEERROR ${err.slice(0, 160)}`, label, route);
      for (const err of new Set(current.console)) addFinding(`CONSOLE ${err}`, label, route);
    }
    seatSummaries.push(`${label}: ${routes.length} page(s)`);
    console.log(`[done] ${label}: ${routes.length} page(s)`);
  } catch (e) {
    addFinding(`SEAT ERROR: ${e.message.split('\n')[0].slice(0, 120)}`, label, '/');
    console.log(`[fail] ${label}: ${e.message.split('\n')[0].slice(0, 80)}`);
  } finally {
    await context.close();
  }
}

const queue = [...seats];
await Promise.all(
  Array.from({ length: Math.min(CONCURRENCY, queue.length) }, async () => {
    while (queue.length > 0) {
      const seat = queue.shift();
      await sweepSeat(seat);
    }
  }),
);

await browser.close();

console.log(`checked ${pagesChecked} page loads across ${seats.length} seat(s)`);
console.log(seatSummaries.join('\n'));
if (findings.size === 0) {
  console.log('\nPASS: no failed API calls, page errors or broken pages');
} else {
  console.log(`\n${findings.size} distinct finding(s):`);
  for (const [key, entry] of [...findings.entries()].sort((a, b) => b[1].seats.size - a[1].seats.size)) {
    const seatList = [...entry.seats].sort();
    const pageList = [...entry.pages].sort();
    console.log(`  ${key} - ${seatList.length} seat(s): ${seatList.join(',')} - page(s): ${pageList.join(',')}`);
  }
  process.exitCode = 1;
}
