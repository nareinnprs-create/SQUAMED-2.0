#!/usr/bin/env node
// Live ops check for the Cloudflare API Worker. Read-only: never calls /internal/db/reset.
//
//   SQUAMED_INTERNAL_TOKEN=... node scripts/ops-health.mjs [base-url]
//
// Defaults to https://api.squamed-2.opraiz.com. Prints PASS/FAIL lines, exits 1 on any failure.
const argBase = process.argv.slice(2).find((arg) => arg.startsWith('http'));
const base = (argBase ?? process.env.SQUAMED_INTERNAL_URL ?? 'https://api.squamed-2.opraiz.com').replace(/\/+$/, '');
const token = process.env.SQUAMED_INTERNAL_TOKEN;
if (!token) {
  console.error('SQUAMED_INTERNAL_TOKEN is required');
  process.exit(2);
}

let failed = false;

async function check(name, fn) {
  try {
    const result = await fn();
    const ok = Boolean(result.ok);
    if (!ok) failed = true;
    console.log(`${ok ? 'PASS' : 'FAIL'} ${name}${result.detail ? ` - ${result.detail}` : ''}`);
  } catch (error) {
    failed = true;
    console.log(`FAIL ${name} - ${String(error)}`);
  }
}

await check('internal health (authorized)', async () => {
  const response = await fetch(`${base}/internal/health`, {
    headers: { 'x-squamed-internal': token },
  });
  const body = await response.json().catch(() => null);
  return {
    ok: response.ok && body?.ok === true && body.snapshot !== undefined && body.audit !== undefined,
    detail: `status=${response.status} ${JSON.stringify(body)}`,
  };
});

await check('internal health rejects missing token with 404', async () => {
  const response = await fetch(`${base}/internal/health`);
  return { ok: response.status === 404, detail: `status=${response.status}` };
});

await check('internal reset rejects missing token with 404 (no reset performed)', async () => {
  const response = await fetch(`${base}/internal/db/reset`, { method: 'POST' });
  return { ok: response.status === 404, detail: `status=${response.status}` };
});

await check('public actuator metrics blocked', async () => {
  const response = await fetch(`${base}/actuator/metrics`);
  return { ok: response.status === 404 || response.status === 403, detail: `status=${response.status}` };
});

await check('public actuator health reachable', async () => {
  const response = await fetch(`${base}/actuator/health`);
  return { ok: response.ok || response.status === 503, detail: `status=${response.status}` };
});

process.exit(failed ? 1 : 0);
