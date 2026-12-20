#!/usr/bin/env node
// Verification for role scoping: static role allowlists/nav-role wiring in the web app, plus
// live allow/deny checks for viewer, doctor, pharmacist and sysadmin seats.
//
//   node scripts/verify-role-scoping.mjs
//   SQUAMED_API_BASE=http://localhost:8080/api/v1 node scripts/verify-role-scoping.mjs
import { readFile } from 'node:fs/promises';

const API = (process.env.SQUAMED_API_BASE ?? 'https://api.squamed-2.opraiz.com/api/v1').replace(/\/$/, '');
const PASSWORD = 'Demo@12345';
const results = [];

async function request(token, method, path, body) {
  const response = await fetch(`${API}${path}`, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: body === undefined ? undefined : JSON.stringify(body),
    signal: AbortSignal.timeout(120_000),
  });
  const json = await response.json().catch(() => null);
  return { status: response.status, ok: response.ok, json, data: json?.data };
}

async function call(token, method, path, body) {
  const res = await request(token, method, path, body);
  if (!res.ok) throw new Error(`${method} ${path} -> ${res.json?.error?.message ?? `HTTP ${res.status}`}`);
  return res.data;
}

async function login(username) {
  return (await call(null, 'POST', '/auth/login', { username, password: PASSWORD })).accessToken;
}

function check(name, ok, detail) {
  results.push({ name, ok, detail });
  console.log(`  ${ok ? 'ok  ' : 'FAIL'} ${name}${detail ? ` — ${detail}` : ''}`);
}

async function staticChecks() {
  console.log('static role wiring');
  let cockpits = '';
  let nav = '';
  try {
    cockpits = await readFile(new URL('../apps/web/src/lib/role-cockpits.ts', import.meta.url), 'utf8');
  } catch (error) {
    check('role-cockpits.ts is readable', false, error.message);
  }
  try {
    nav = await readFile(new URL('../apps/web/src/lib/nav-entitlements.ts', import.meta.url), 'utf8');
  } catch (error) {
    check('nav-entitlements.ts is readable', false, error.message);
  }

  if (cockpits) {
    check('role-cockpits defines ROLE_MODULES allowlists', /export const ROLE_MODULES\b/.test(cockpits));
    check(
      'role allowlists cover viewer, pharmacist and sysadmin',
      /READ_ONLY_VIEWER\s*:/.test(cockpits) && /PHARMACIST\s*:/.test(cockpits) && /SYSTEM_ADMIN\s*:\s*'\*'/.test(cockpits),
    );
    check(
      'role-cockpits accepts roles in allowedNavIdsForRoles',
      /export function allowedNavIdsForRoles\s*\(\s*roles\b/.test(cockpits),
    );
  }

  if (nav) {
    check('nav-entitlements defines NAV_PERMISSION allowlist', /const NAV_PERMISSION\b/.test(nav));
    check(
      'nav entitlement helpers expose a roles parameter',
      /export function visibleNavItems\b/.test(nav) &&
        /export function permissionForPath\b/.test(nav) &&
        /export function landingPath[\s\S]{0,220}\broles\b/.test(nav),
    );
  }
}

async function liveChecks() {
  console.log(`live role scoping against ${API}`);
  const viewer = await login('viewer@demo.squamed.local');
  const doctor = await login('doctor@demo.squamed.local');
  const pharmacist = await login('pharmacy@demo.squamed.local');
  const sysadmin = await login('sysadmin@demo.squamed.local');

  const denied = (status) => status === 401 || status === 403;

  const viewerPolicy = await request(viewer, 'GET', '/identity/security/policy');
  check('viewer GET /identity/security/policy denied', denied(viewerPolicy.status), `HTTP ${viewerPolicy.status}`);
  const viewerPatients = await request(viewer, 'GET', '/patients');
  check('viewer GET /patients allowed', viewerPatients.status === 200, `HTTP ${viewerPatients.status}`);

  const pharmacistHr = await request(pharmacist, 'GET', '/hr/employees');
  check('pharmacist GET /hr/employees denied', denied(pharmacistHr.status), `HTTP ${pharmacistHr.status}`);
  const pharmacistStock = await request(pharmacist, 'GET', '/pharmacy/stock');
  check('pharmacist GET /pharmacy/stock allowed', pharmacistStock.status === 200, `HTTP ${pharmacistStock.status}`);

  const doctorMetrics = await request(doctor, 'GET', '/platform-ops/observability/metrics');
  check('doctor GET /platform-ops/observability/metrics denied', denied(doctorMetrics.status), `HTTP ${doctorMetrics.status}`);
  const doctorPatients = await request(doctor, 'GET', '/patients');
  check('doctor GET /patients allowed', doctorPatients.status === 200, `HTTP ${doctorPatients.status}`);

  const sysadminSales = await request(sysadmin, 'GET', '/pharmacy/opd-sales');
  check('sysadmin GET /pharmacy/opd-sales allowed', sysadminSales.status === 200, `HTTP ${sysadminSales.status}`);
}

async function main() {
  await staticChecks();
  await liveChecks();

  const failed = results.filter((r) => !r.ok);
  console.log(`\n${results.length - failed.length}/${results.length} checks passed`);
  if (failed.length > 0) process.exitCode = 1;
}

main().catch((error) => {
  console.error(`verify aborted: ${error.message}`);
  process.exitCode = 1;
});
