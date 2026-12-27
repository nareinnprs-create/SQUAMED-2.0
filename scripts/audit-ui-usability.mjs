// Read-only hosted usability audit at desktop 1440x1000 and mobile 390x844. Blocks non-GET API mutations (except auth refresh).
import { existsSync, readdirSync, writeFileSync } from 'node:fs';
import { chromium } from '@playwright/test';

const WEB = 'https://squamed-2.opraiz.com';
const API = 'https://api.squamed-2.opraiz.com/api/v1';
const PASSWORD = 'Demo@12345';
const USER = process.env.SQUAMED_UI_USER ?? 'hospital.admin@demo.squamed.local';
const OUT = 'C:\\Users\\manag\\AppData\\Local\\Temp\\opencode\\ui-usability-audit.json';
const ROUTES = ['/dashboard', '/patients', '/worklists', '/frontdesk', '/opd-flow', '/ed-flow', '/ipd-flow', '/pharmacy-counter', '/billing-counter', '/approvals', '/mobile-app', '/portal'];
const VIEWPORTS = [
  { name: 'desktop', width: 1440, height: 1000 },
  { name: 'mobile', width: 390, height: 844 },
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

const session = await login(USER);
let browser;
try {
  browser = await chromium.launch({ headless: true });
} catch {
  browser = await chromium.launch({ headless: true, executablePath: localChromium() });
}

async function newPage(viewport) {
  const context = await browser.newContext({ viewport: { width: viewport.width, height: viewport.height } });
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
  await page.addInitScript(({ token, refresh, user }) => {
    if (window.localStorage.getItem('squamed.auth.access-token')) return;
    window.localStorage.setItem('squamed.auth.access-token', token);
    window.localStorage.setItem('squamed.auth.refresh-token', refresh);
    window.localStorage.setItem('squamed.auth.user', JSON.stringify(user));
  }, { token: session.accessToken, refresh: session.refreshToken, user: session.user });
  return page;
}

async function goto(page, route) {
  for (let attempt = 0; attempt < 2; attempt += 1) {
    try {
      const started = Date.now();
      const resp = await page.goto(`${WEB}${route}`, { waitUntil: 'domcontentloaded', timeout: 45000 });
      await page.waitForTimeout(700);
      await page.waitForLoadState('networkidle', { timeout: 3000 }).catch(() => {});
      await page.waitForTimeout(200);
      return { status: resp?.status() ?? 0, loadMs: Date.now() - started };
    } catch {
      await page.waitForTimeout(1500);
    }
  }
  return { status: 0, loadMs: 0 };
}

const results = [];
for (const viewport of VIEWPORTS) {
  const page = await newPage(viewport);
  for (const route of ROUTES) {
    const { status, loadMs } = await goto(page, route);
    let metrics = null;
    let error = null;
    try {
      metrics = await page.evaluate(({ isMobile }) => {
        const visible = (el) => {
          const s = getComputedStyle(el);
          if (s.display === 'none' || s.visibility === 'hidden' || Number(s.opacity) === 0) return false;
          const r = el.getBoundingClientRect();
          return r.width > 0 && r.height > 0;
        };
        const textOf = (el) => (el.innerText ?? el.textContent ?? '').trim();
        const bodyText = document.body?.innerText ?? '';
        const controls = [...document.querySelectorAll('button, a[href], input, select, textarea, [role="button"]')].filter(visible);
        const inputs = [...document.querySelectorAll('input, select, textarea')].filter(visible);
        const hasName = (el) => {
          const aria = el.getAttribute('aria-label')?.trim();
          if (aria) return true;
          const labelledby = el.getAttribute('aria-labelledby');
          if (labelledby && labelledby.split(/\s+/).some((id) => document.getElementById(id)?.textContent?.trim())) return true;
          if (el.id) {
            const label = document.querySelector(`label[for="${CSS.escape(el.id)}"]`);
            if (label && textOf(label)) return true;
          }
          const wrapping = el.closest('label');
          if (wrapping && textOf(wrapping)) return true;
          if (el.getAttribute('placeholder')?.trim()) return true;
          if (el.getAttribute('title')?.trim()) return true;
          return false;
        };
        const unnamedInputs = inputs.filter((el) => !hasName(el));
        const uuidRe = /[0-9a-f]{8}-[0-9a-f]{4}-/i;
        const uuidInInputs = [...document.querySelectorAll('input, textarea')].filter(visible).filter((el) => uuidRe.test(el.value ?? '')).length;
        const uuidInTables = [...document.querySelectorAll('table')].filter(visible).filter((el) => uuidRe.test(textOf(el))).length;
        const enumRe = /\b[A-Z]{3,}_[A-Z_]+\b/g;
        const enumMatches = bodyText.match(enumRe) ?? [];
        const tables = [...document.querySelectorAll('table')].filter(visible).length;
        let smallTargets = 0;
        const smallSamples = [];
        if (isMobile) {
          for (const el of controls) {
            if (!el.matches('button, a[href], [role="button"]')) continue;
            const r = el.getBoundingClientRect();
            if (r.width < 36 || r.height < 36) {
              smallTargets += 1;
              if (smallSamples.length < 8) {
                const label = (el.getAttribute('aria-label') || el.textContent || '').trim().replace(/\s+/g, ' ').slice(0, 40);
                smallSamples.push(`${el.tagName.toLowerCase()}${el.className ? `.${String(el.className).split(/\s+/)[0]}` : ''} ${Math.round(r.width)}x${Math.round(r.height)} "${label}"`);
              }
            }
          }
        }
        return {
          title: document.title,
          bodyTextLength: bodyText.trim().length,
          buttons: controls.filter((el) => el.matches('button, [role="button"]')).length,
          links: controls.filter((el) => el.matches('a[href]')).length,
          inputs: inputs.length,
          tables,
          unnamedInputs: unnamedInputs.length,
          unnamedInputSamples: unnamedInputs.slice(0, 3).map((el) => `${el.tagName.toLowerCase()}${el.type ? `[${el.type}]` : ''}${el.name ? ` name=${el.name}` : ''}${el.id ? ` id=${el.id}` : ''}`),
          rawUuidInputs: uuidInInputs,
          rawUuidTables: uuidInTables,
          rawEnumCount: enumMatches.length,
          rawEnumSamples: [...new Set(enumMatches)].slice(0, 5),
          horizontalOverflow: document.documentElement.scrollWidth > window.innerWidth + 4,
          scrollWidth: document.documentElement.scrollWidth,
          innerWidth: window.innerWidth,
          smallTouchTargets: isMobile ? smallTargets : null,
smallTouchSamples: isMobile ? smallSamples : null,
        };
      }, { isMobile: viewport.name === 'mobile' });
    } catch (e) {
      error = String(e?.message ?? e);
    }
    results.push({ viewport: viewport.name, route, status, loadMs, ...metrics, error });
    if (metrics) {
      console.log(`${viewport.name.padEnd(7)} ${route.padEnd(20)} HTTP ${status} load=${loadMs}ms text=${metrics.bodyTextLength} btn=${metrics.buttons} lnk=${metrics.links} inp=${metrics.inputs} tbl=${metrics.tables} unnamed=${metrics.unnamedInputs} uuid=${metrics.rawUuidInputs + metrics.rawUuidTables} enum=${metrics.rawEnumCount} overflow=${metrics.horizontalOverflow}${viewport.name === 'mobile' ? ` smallTouch=${metrics.smallTouchTargets}` : ''}`);
    } else {
      console.log(`${viewport.name.padEnd(7)} ${route.padEnd(20)} HTTP ${status} ERROR ${error}`);
    }
  }
  await page.context().close();
}

await browser.close();
writeFileSync(OUT, JSON.stringify({ generatedAt: new Date().toISOString(), web: WEB, results }, null, 2));

const issues = results.filter((r) => r.status !== 200 || r.error || r.unnamedInputs > 0 || r.rawUuidInputs > 0 || r.rawUuidTables > 0 || r.rawEnumCount > 0 || r.horizontalOverflow || (r.smallTouchTargets ?? 0) > 0);
console.log(`\nSummary: ${results.length} page loads (${ROUTES.length} routes x ${VIEWPORTS.length} viewports), ${issues.length} with findings`);
console.log(`Non-200/error: ${results.filter((r) => r.status !== 200 || r.error).length}`);
console.log(`Unnamed inputs: ${results.reduce((s, r) => s + (r.unnamedInputs ?? 0), 0)} across ${results.filter((r) => r.unnamedInputs > 0).length} loads`);
console.log(`Raw UUID (inputs+tables): ${results.reduce((s, r) => s + (r.rawUuidInputs ?? 0) + (r.rawUuidTables ?? 0), 0)} across ${results.filter((r) => r.rawUuidInputs > 0 || r.rawUuidTables > 0).length} loads`);
console.log(`Raw UPPER_SNAKE enums: ${results.reduce((s, r) => s + (r.rawEnumCount ?? 0), 0)} across ${results.filter((r) => r.rawEnumCount > 0).length} loads`);
console.log(`Horizontal overflow: ${results.filter((r) => r.horizontalOverflow).length} loads`);
console.log(`Mobile small touch targets: ${results.filter((r) => (r.smallTouchTargets ?? 0) > 0).length} loads, ${results.reduce((s, r) => s + (r.smallTouchTargets ?? 0), 0)} targets`);
console.log(`Slowest loads: ${results.slice().sort((a, b) => b.loadMs - a.loadMs).slice(0, 5).map((r) => `${r.viewport} ${r.route} ${r.loadMs}ms`).join(', ')}`);
console.log(`JSON: ${OUT}`);
