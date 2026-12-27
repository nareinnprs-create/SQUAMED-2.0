// Read-only hosted WCAG 2 A/AA axe audit. Blocks non-GET API mutations (except auth refresh).
import { existsSync, readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { chromium } from '@playwright/test';

const WEB = 'https://squamed-2.opraiz.com';
const API = 'https://api.squamed-2.opraiz.com/api/v1';
const PASSWORD = 'Demo@12345';
const USER = process.env.SQUAMED_UI_USER ?? 'hospital.admin@demo.squamed.local';
const OUT = 'C:\\Users\\manag\\AppData\\Local\\Temp\\opencode\\ui-a11y-audit.json';
const ROUTES = ['/dashboard', '/patients', '/worklists', '/frontdesk', '/opd-flow', '/ed-flow', '/ipd-flow', '/pharmacy-counter', '/billing-counter', '/approvals', '/mobile-app', '/portal'];
const AXE = readFileSync(new URL('../node_modules/axe-core/axe.min.js', import.meta.url), 'utf8');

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
await page.addInitScript(({ token, refresh, user }) => {
  if (window.localStorage.getItem('squamed.auth.access-token')) return;
  window.localStorage.setItem('squamed.auth.access-token', token);
  window.localStorage.setItem('squamed.auth.refresh-token', refresh);
  window.localStorage.setItem('squamed.auth.user', JSON.stringify(user));
}, { token: session.accessToken, refresh: session.refreshToken, user: session.user });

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

const results = [];
for (const route of ROUTES) {
  const status = await goto(route);
  let violations = [];
  let error = null;
  try {
    await page.evaluate(AXE);
    const axeResult = await page.evaluate(async () => {
      // eslint-disable-next-line no-undef
      return await axe.run(document, { runOnly: ['wcag2a', 'wcag2aa'] });
    });
    violations = axeResult.violations.map((v) => ({
      id: v.id,
      impact: v.impact,
      help: v.help,
      nodes: v.nodes.length,
      firstTarget: v.nodes[0]?.target?.join(' ') ?? '',
      firstFailure: (v.nodes[0]?.failureSummary ?? '').slice(0, 200),
    }));
  } catch (e) {
    error = String(e?.message ?? e);
  }
  const totalNodes = violations.reduce((sum, v) => sum + v.nodes, 0);
  results.push({ route, status, violationTypes: violations.length, violationNodes: totalNodes, violations, error });
  console.log(`${route} HTTP ${status}: ${violations.length} rule(s), ${totalNodes} node(s)${error ? ` ERROR ${error}` : ''}`);
  for (const v of violations) console.log(`  [${v.impact}] ${v.id} x${v.nodes} :: ${v.help} :: ${v.firstTarget}`);
}

await browser.close();
writeFileSync(OUT, JSON.stringify({ generatedAt: new Date().toISOString(), web: WEB, routes: results }, null, 2));

const agg = new Map();
for (const r of results) {
  for (const v of r.violations) {
    const prev = agg.get(v.id) ?? { id: v.id, impact: v.impact, help: v.help, nodes: 0, routes: 0 };
    prev.nodes += v.nodes;
    prev.routes += 1;
    agg.set(v.id, prev);
  }
}
const top = [...agg.values()].sort((a, b) => b.nodes - a.nodes);
const totalTypes = results.reduce((s, r) => s + r.violationTypes, 0);
const totalNodes = results.reduce((s, r) => s + r.violationNodes, 0);
console.log(`\nSummary: ${results.length} routes, ${totalTypes} rule hits, ${totalNodes} node hits`);
if (top.length > 0) {
  console.log('Top violations (by node count):');
  for (const v of top.slice(0, 10)) console.log(`  ${v.id} [${v.impact}] nodes=${v.nodes} routes=${v.routes} :: ${v.help}`);
}
console.log(`JSON: ${OUT}`);
