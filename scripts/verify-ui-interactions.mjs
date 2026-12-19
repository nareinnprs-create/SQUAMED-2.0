// Hosted interaction sweep: for every demo seat, open each page its sidebar links to, click every tab
// and every visible action button (one per unique label), and report failed GETs, page errors and
// console errors. Every non-GET API call is aborted at the browser so nothing on the server changes;
// clicks that try to mutate are ignored and the page is reloaded.
//
//   node scripts/verify-ui-interactions.mjs
//   node scripts/verify-ui-interactions.mjs --only doctor@demo.squamed.local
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
  'tpa@demo.squamed.local',
  'mrd@demo.squamed.local',
  'rmo@demo.squamed.local',
  'resident@demo.squamed.local',
  'visiting.consultant@demo.squamed.local',
  'admission@demo.squamed.local',
  'pharmacy.assistant@demo.squamed.local',
  'phlebotomist@demo.squamed.local',
  'ot.technician@demo.squamed.local',
  'biomedical@demo.squamed.local',
  'security@demo.squamed.local',
  'ambulance@demo.squamed.local',
  'housekeeping@demo.squamed.local',
  'dpo@demo.squamed.local',
  'nabh@demo.squamed.local',
  'infection.control@demo.squamed.local',
  'transplant@demo.squamed.local',
  'bloodbank@demo.squamed.local',
];

// Plain <Button> tabs (the UI Tabs component uses role="tab" and is found automatically).
const CUSTOM_TABS = new Set([
  'Chat',
  'Approvals',
  'Agents',
  'Voice',
  'Governance',
  'Charges',
  'Invoices',
  'Tariffs',
  'Overview',
  'Vitals',
  'Note',
  'Orders',
  'Rx',
  'Procedures',
  'Referrals',
  'Stock',
  'Dispensing',
]);

const SKIP_BUTTONS = /^(open|refresh|search|cancel|close|back|sign out|download|export.*|print.*|previous|next|collapse sidebar|expand sidebar)$/i;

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

let clicksChecked = 0;
let tabsChecked = 0;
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
  page.setDefaultTimeout(10000);
  page.setDefaultNavigationTimeout(45000);
  let mutationCount = 0;
  await page.route('**/api/v1/**', (route) => {
    const request = route.request();
    const method = request.method();
    const path = new URL(request.url()).pathname;
    // Session refresh is a POST but read-only for this purpose; everything else non-GET is blocked.
    if (method === 'GET' || method === 'HEAD' || method === 'OPTIONS' || path.endsWith('/auth/refresh')) return route.continue();
    mutationCount += 1;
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
    if (current.console.length < 5) current.console.push(text.slice(0, 200));
  });
  await page.addInitScript(({ token, refresh, user }) => {
    if (window.localStorage.getItem('squamed.auth.access-token')) return;
    window.localStorage.setItem('squamed.auth.access-token', token);
    window.localStorage.setItem('squamed.auth.refresh-token', refresh);
    window.localStorage.setItem('squamed.auth.user', JSON.stringify(user));
  }, { token: session.accessToken, refresh: session.refreshToken, user: session.user });

  const record = (seatLabel, route, action) => {
    for (const api of new Set(current.api)) addFinding(`API ${api} @ ${action}`, seatLabel, route);
    for (const err of new Set(current.pageErrors)) addFinding(`PAGEERROR ${err.slice(0, 140)} @ ${action}`, seatLabel, route);
    for (const err of new Set(current.console)) addFinding(`CONSOLE ${err} @ ${action}`, seatLabel, route);
  };
  const reset = () => {
    current = { api: [], console: [], pageErrors: [] };
  };
  const gotoRoute = async (route) => {
    for (let attempt = 0; attempt < 2; attempt += 1) {
      try {
        const resp = await page.goto(`${WEB}${route}`, { waitUntil: 'domcontentloaded', timeout: 45000 });
        await page.waitForTimeout(700);
        await page.waitForLoadState('networkidle', { timeout: 2500 }).catch(() => {});
        await page.waitForTimeout(150);
        return resp?.status() ?? 0;
      } catch {
        await page.waitForTimeout(1500);
      }
    }
    return 0;
  };
  const closeDialog = async () => {
    const dialog = page.locator('[role="dialog"]').first();
    if ((await dialog.count()) === 0) return;
    await page.keyboard.press('Escape').catch(() => {});
    await page.waitForTimeout(150);
    if ((await dialog.count()) > 0) {
      await page.locator('button[aria-label="Close dialog"]').first().click({ timeout: 2000 }).catch(() => {});
      await page.waitForTimeout(100);
    }
  };
  const mainButtons = () =>
    page.locator('main button').evaluateAll((els) =>
      els
        .filter((el) => {
          const style = window.getComputedStyle(el);
          return style.display !== 'none' && style.visibility !== 'hidden' && !el.disabled;
        })
        .map((el) => (el.innerText || el.getAttribute('aria-label') || '').replace(/\s+/g, ' ').trim())
        .filter(Boolean),
    );
  const isTab = (text) => CUSTOM_TABS.has(text) || false;

  try {
    const initial = await gotoRoute('/dashboard');
    void initial;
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
      // --- initial load -------------------------------------------------------
      reset();
      let status = await gotoRoute(route);
      if (status >= 400) addFinding(`DOCUMENT HTTP ${status}`, label, route);
      if (page.url().endsWith('/login') && route !== '/login') addFinding('REDIRECTED TO /login', label, route);
      record(label, route, 'page load');

      // --- tabs ---------------------------------------------------------------
      const tabLabels = await page
        .locator('main button')
        .evaluateAll((els) =>
          els
            .filter((el) => {
              const style = window.getComputedStyle(el);
              return style.display !== 'none' && style.visibility !== 'hidden' && !el.disabled;
            })
            .filter((el) => el.getAttribute('role') === 'tab')
            .map((el) => (el.innerText || '').replace(/\s+/g, ' ').trim())
            .filter(Boolean),
        );
      const allTabs = [...new Set([...tabLabels, ...(await mainButtons()).filter(isTab)])];

      const clicked = new Set(allTabs);
      const clickUniqueButtons = async (tabLabel) => {
        let labels = (await mainButtons()).filter((text) => !clicked.has(text) && !isTab(text) && !SKIP_BUTTONS.test(text));
        labels = [...new Set(labels)];
        for (const text of labels) {
          if (clicked.has(text)) continue;
          clicked.add(text);
          // Locate a visible button with this exact label (first match).
          const locator = page.locator('main button').filter({ hasText: new RegExp(`^\\s*${text.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}\\s*$`) }).first();
          if ((await locator.count()) === 0 || !(await locator.isVisible().catch(() => false))) continue;
          reset();
          const beforeMutations = mutationCount;
          const beforeUrl = page.url();
          try {
            await locator.click({ timeout: 3000 });
          } catch {
            continue;
          }
          clicksChecked += 1;
          await page.waitForTimeout(650);
          await closeDialog();
          await page.waitForTimeout(150);
          const action = `button "${text}"${tabLabel ? ` in tab "${tabLabel}"` : ''}`;
          if (mutationCount > beforeMutations) {
            // The click tried to write; it was aborted. Reload to reset the screen and tab.
            await gotoRoute(route);
            if (tabLabel) {
              const tabBtn = page.locator('main button').filter({ hasText: new RegExp(`^\\s*${tabLabel.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}\\s*$`) }).first();
              if ((await tabBtn.count()) > 0) await tabBtn.click({ timeout: 2000 }).catch(() => {});
              await page.waitForTimeout(300);
            }
            reset();
            continue;
          }
          if (page.url() !== beforeUrl) {
            await gotoRoute(route);
            if (tabLabel) {
              const tabBtn = page.locator('main button').filter({ hasText: new RegExp(`^\\s*${tabLabel.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}\\s*$`) }).first();
              if ((await tabBtn.count()) > 0) await tabBtn.click({ timeout: 2000 }).catch(() => {});
              await page.waitForTimeout(300);
            }
            reset();
            continue;
          }
          record(label, route, action);
        }
      };

      await clickUniqueButtons(null);

      for (const tab of allTabs) {
        // Fresh page for each tab so its own GETs are measured and modal buttons stay reachable.
        reset();
        status = await gotoRoute(route);
        if (status >= 400) addFinding(`DOCUMENT HTTP ${status}`, label, route);
        const tabBtn = page.locator('main button').filter({ hasText: new RegExp(`^\\s*${tab.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}\\s*$`) }).first();
        if ((await tabBtn.count()) === 0) continue;
        await tabBtn.click({ timeout: 3000 }).catch(() => {});
        tabsChecked += 1;
        await page.waitForTimeout(650);
        await page.waitForLoadState('networkidle', { timeout: 2500 }).catch(() => {});
        record(label, route, `tab "${tab}"`);
        await clickUniqueButtons(tab);
      }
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

console.log(`checked ${tabsChecked} tab clicks and ${clicksChecked} button clicks across ${seats.length} seat(s)`);
console.log(seatSummaries.join('\n'));
if (findings.size === 0) {
  console.log('\nPASS: no failed API calls, page errors or console errors in tabs/modals');
} else {
  console.log(`\n${findings.size} distinct finding(s):`);
  for (const [key, entry] of [...findings.entries()].sort((a, b) => b[1].seats.size - a[1].seats.size)) {
    const seatList = [...entry.seats].sort();
    const pageList = [...entry.pages].sort();
    console.log(`  ${key} - ${seatList.length} seat(s): ${seatList.join(',')} - page(s): ${pageList.join(',')}`);
  }
  process.exitCode = 1;
}
