#!/usr/bin/env node
// Walks every demo role through the shell: log in, read the sidebar that role is actually offered,
// then open each of those routes and fail on a refused area, a raw exception, a 404 or an error banner.
//
//   node scripts/verify-roles.mjs                     # localhost:3000 + localhost:8080
//   node scripts/verify-roles.mjs --web https://demo.example --api https://demo.example/api
//
// Exits non-zero if any role or route fails, so CI and a rehearsal can both gate on it.

import { chromium } from '@playwright/test';
import { readFile, writeFile } from 'node:fs/promises';
import path from 'node:path';

const args = Object.fromEntries(
  process.argv.slice(2).reduce((acc, arg, i, all) => {
    if (arg.startsWith('--')) acc.push([arg.slice(2), all[i + 1]?.startsWith('--') ? 'true' : all[i + 1] ?? 'true']);
    return acc;
  }, []),
);

const WEB = (args.web ?? 'http://localhost:3000').replace(/\/$/, '');
const API = (args.api ?? 'http://localhost:8080').replace(/\/$/, '');
const CONCURRENCY = Number(args.concurrency ?? 4);
const ONLY = args.role ? new RegExp(args.role, 'i') : null;

// Text the product must never show to a role on a page it offers.
const FAILURE_TEXT = [
  /Permission '[^']+' is required/,
  /does not include this area/i,
  /Failed to load/i,
  /Something went wrong/i,
  /Application error/i,
  /Unhandled Runtime Error/i,
  /This page could not be found/i,
];

const rosterPath = path.resolve('docs/demo-accounts.json');
const roster = JSON.parse(await readFile(rosterPath, 'utf8')).filter((r) => !ONLY || ONLY.test(r.role));

async function login(account) {
  const res = await fetch(`${API}/api/v1/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: account.email, password: 'Demo@12345' }),
  });
  const body = await res.json().catch(() => null);
  if (!res.ok || body?.data?.status !== 'SUCCESS') {
    return { error: `login ${res.status}: ${body?.message ?? body?.error ?? 'no token'}` };
  }
  return { session: body.data };
}

async function sweep(browser, account) {
  const auth = await login(account);
  if (auth.error) return { ...account, verdict: 'FAIL', detail: auth.error, routes: [] };

  const context = await browser.newContext({ baseURL: WEB, viewport: { width: 1440, height: 900 } });
  const page = await context.newPage();
  await page.addInitScript((session) => {
    localStorage.setItem('squamed.auth.access-token', session.accessToken);
    localStorage.setItem('squamed.auth.refresh-token', session.refreshToken);
    localStorage.setItem('squamed.auth.user', JSON.stringify(session.user));
  }, auth.session);

  const consoleErrors = [];
  page.on('console', (msg) => {
    if (msg.type() === 'error') consoleErrors.push(msg.text().slice(0, 200));
  });

  const routes = [];
  try {
    // The shell is the same on every page, so /dashboard is where the offered sidebar is read.
    await page.goto('/dashboard', { waitUntil: 'domcontentloaded' });
    await page.waitForSelector('nav[aria-label="Sidebar navigation"] a, nav[aria-label="Portal navigation"] a', { timeout: 20000 }).catch(() => null);
    // A patient is redirected from the staff shell to the portal; sweep the portal's own navigation.
    const isPortal = page.url().includes('/portal');
    const navSelector = isPortal ? 'nav[aria-label="Portal navigation"] a[href]' : 'nav[aria-label="Sidebar navigation"] a[href]';
    const offered = await page.$$eval(navSelector, (links) =>
      [...new Set(links.map((a) => a.getAttribute('href')).filter((h) => h && h.startsWith('/')))],
    );

    for (const route of offered) {
      const response = await page.goto(route, { waitUntil: 'domcontentloaded' });
      // Client data loads after the document; give the page a beat to render its state.
      await page.waitForTimeout(700);
      const text = await page.evaluate(() => document.body?.innerText ?? '');
      const hit = FAILURE_TEXT.find((re) => re.test(text));
      const status = response?.status() ?? 0;
      routes.push({
        route,
        status,
        ok: !hit && status < 400,
        detail: hit ? `text: ${text.match(hit)?.[0]}` : status >= 400 ? `http ${status}` : '',
      });
    }

    const landing = offered[0] ?? null;
    const failed = routes.filter((r) => !r.ok);
    return {
      ...account,
      landing,
      offered: offered.length,
      verdict: failed.length === 0 ? 'PASS' : 'FAIL',
      detail: failed.length ? failed.map((f) => `${f.route} ${f.detail}`).join('; ') : '',
      consoleErrors: consoleErrors.slice(0, 3),
      routes,
    };
  } finally {
    await context.close();
  }
}

const browser = await chromium.launch();
const results = [];
const queue = [...roster];
await Promise.all(
  Array.from({ length: Math.min(CONCURRENCY, queue.length) }, async () => {
    while (queue.length) {
      const account = queue.shift();
      const result = await sweep(browser, account);
      results.push(result);
      const mark = result.verdict === 'PASS' ? 'ok  ' : 'FAIL';
      console.log(`${mark} ${result.role.padEnd(26)} landing=${(result.landing ?? '-').padEnd(16)} routes=${result.offered ?? 0} ${result.detail ?? ''}`);
    }
  }),
);
await browser.close();

results.sort((a, b) => a.role.localeCompare(b.role));
const failed = results.filter((r) => r.verdict !== 'PASS');

const lines = [
  '# Role sweep',
  '',
  `Web ${WEB} · API ${API} · ${results.length} roles · ${failed.length} failing`,
  '',
  '| Role | Landing | Routes offered | Verdict | Detail |',
  '|---|---|---|---|---|',
  ...results.map(
    (r) => `| ${r.role} | ${r.landing ?? '-'} | ${r.offered ?? 0} | ${r.verdict} | ${(r.detail ?? '').replace(/\|/g, '\\|').slice(0, 160)} |`,
  ),
  '',
];
await writeFile('reports/role-sweep.md', lines.join('\n'), 'utf8');
await writeFile('reports/role-sweep.json', JSON.stringify(results, null, 2), 'utf8');

console.log(`\n${results.length - failed.length}/${results.length} roles pass. Report: reports/role-sweep.md`);
if (failed.length) process.exit(1);
