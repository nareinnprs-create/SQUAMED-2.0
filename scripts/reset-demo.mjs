#!/usr/bin/env node
// Resets the hosted demo to a fresh database through the Worker's internal route, then waits for
// the API to come back and warms the first requests (admin login, demo doctor login, hospital list).
//
//   node scripts/reset-demo.mjs
//   node scripts/reset-demo.mjs --timeout 900
//   node scripts/reset-demo.mjs --url https://api.squamed-2.opraiz.com --token <secret>
//
// Reads SQUAMED_INTERNAL_URL and SQUAMED_INTERNAL_TOKEN from docker/internal.env (or the environment).
// The container entrypoint re-runs Flyway and the seed scripts on a fresh boot.

import { readFileSync } from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const args = process.argv.slice(2);
const arg = (name) => {
  const i = args.indexOf(`--${name}`);
  return i >= 0 ? args[i + 1] : undefined;
};

const here = path.dirname(fileURLToPath(import.meta.url));
const envPath = path.resolve(here, '..', 'docker', 'internal.env');

function readEnvFile(file) {
  try {
    return Object.fromEntries(
      readFileSync(file, 'utf8')
        .split(/\r?\n/)
        .map((line) => line.trim())
        .filter((line) => line && !line.startsWith('#') && line.includes('='))
        .map((line) => {
          const idx = line.indexOf('=');
          return [line.slice(0, idx).trim(), line.slice(idx + 1).trim().replace(/^['"]|['"]$/g, '')];
        }),
    );
  } catch {
    return {};
  }
}

const fileEnv = readEnvFile(envPath);
const url = (arg('url') ?? process.env.SQUAMED_INTERNAL_URL ?? fileEnv.SQUAMED_INTERNAL_URL ?? 'https://api.squamed-2.opraiz.com').replace(/\/$/, '');
const token = arg('token') ?? process.env.SQUAMED_INTERNAL_TOKEN ?? fileEnv.SQUAMED_INTERNAL_TOKEN ?? '';
const timeoutSec = Number(arg('timeout') ?? 900);
const deadline = Date.now() + timeoutSec * 1000;

if (!token) {
  console.error('No internal token. Set SQUAMED_INTERNAL_TOKEN or docker/internal.env.');
  process.exit(1);
}

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

async function request(urlStr, options = {}) {
  const response = await fetch(urlStr, { ...options, signal: AbortSignal.timeout(30_000) });
  const text = await response.text().catch(() => '');
  return { status: response.status, ok: response.ok, text };
}

async function resetDatabase() {
  console.log(`resetting demo database via ${url}/internal/db/reset`);
  const response = await request(`${url}/internal/db/reset`, {
    method: 'POST',
    headers: { 'x-squamed-internal': token, 'Content-Type': 'application/json' },
    body: JSON.stringify({ source: 'scripts/reset-demo.mjs' }),
  });
  if (response.status === 404) {
    throw new Error('Worker internal reset route is not deployed yet (POST /internal/db/reset -> 404).');
  }
  if (!response.ok) {
    throw new Error(`reset failed: HTTP ${response.status} ${response.text.slice(0, 200)}`);
  }
  console.log(`reset accepted: ${response.text.slice(0, 200) || `HTTP ${response.status}`}`);
  console.log('snapshot store cleared; the next cold container start runs Flyway + the seed scripts on a fresh database');
}

async function waitForApi() {
  console.log('waiting for the API to become ready...');
  for (;;) {
    if (Date.now() > deadline) throw new Error('timed out waiting for /api-docs');
    try {
      const docs = await request(`${url}/api-docs`);
      if (docs.ok) return;
    } catch {
      /* container restarting */
    }
    await sleep(5_000);
  }
}

async function login(username, password) {
  try {
    const response = await request(`${url}/api/v1/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username, password }),
    });
    if (!response.ok) return null;
    const json = JSON.parse(response.text);
    return json?.data?.accessToken ?? null;
  } catch {
    return null;
  }
}

async function waitForSeed() {
  let adminToken = null;
  let doctorToken = null;
  let hospitals = 0;
  for (;;) {
    if (Date.now() > deadline) {
      throw new Error(`timed out waiting for seed (admin=${Boolean(adminToken)}, doctor=${Boolean(doctorToken)}, hospitals=${hospitals})`);
    }
    adminToken = adminToken ?? (await login('admin@squamed.local', 'Admin@12345'));
    if (adminToken) {
      doctorToken = doctorToken ?? (await login('doctor@demo.squamed.local', 'Demo@12345'));
      if (doctorToken) {
        try {
          const response = await request(`${url}/api/v1/hospital-config/hospitals`, {
            headers: { Authorization: `Bearer ${adminToken}` },
          });
          if (response.ok) {
            const json = JSON.parse(response.text);
            hospitals = Array.isArray(json?.data) ? json.data.length : 0;
            if (hospitals >= 3) break;
          }
        } catch {
          /* retry */
        }
      }
    }
    await sleep(10_000);
  }
  // Warm the read paths the hosted UI hits first.
  for (const p of ['/api/v1/hospital-config/hospitals', '/api/v1/group/groups', '/api/v1/patients?size=1', '/api/v1/analytics/overview']) {
    try {
      await request(`${url}${p}`, { headers: { Authorization: `Bearer ${adminToken}` } });
    } catch {
      /* warming is best effort */
    }
  }
  return { hospitals };
}

try {
  await resetDatabase();
  await waitForApi();
  const { hospitals } = await waitForSeed();
  console.log(`demo ready: API up, admin and demo doctor login work, ${hospitals} hospitals visible`);
} catch (error) {
  console.error(`reset-demo failed: ${error.message}`);
  process.exit(1);
}
