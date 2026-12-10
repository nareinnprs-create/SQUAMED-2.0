#!/usr/bin/env node
// Warms the hosted demo before an audience: the container reseeds on a cold start (2-4 minutes), and
// the first login should never be the thing the room waits for.
//
//   node scripts/demo-warm.mjs
//   node scripts/demo-warm.mjs --api https://api.squamed-2.opraiz.com/api/v1 --timeout 420

const args = Object.fromEntries(
  process.argv.slice(2).reduce((acc, arg, i, all) => {
    if (arg.startsWith('--')) acc.push([arg.slice(2), all[i + 1]?.startsWith('--') ? 'true' : all[i + 1] ?? 'true']);
    return acc;
  }, []),
);

const API = (args.api ?? 'https://api.squamed-2.opraiz.com/api/v1').replace(/\/$/, '');
const ROOT = API.replace(/\/api\/v1$/, '');
const TIMEOUT_S = Number(args.timeout ?? 420);
const POLL_MS = 5_000;

const started = Date.now();
const elapsed = () => `${Math.round((Date.now() - started) / 1000)}s`;

async function probe(url) {
  try {
    const response = await fetch(url, { signal: AbortSignal.timeout(20_000) });
    return response.status;
  } catch {
    return 0;
  }
}

async function main() {
  console.log(`warming ${ROOT} (up to ${TIMEOUT_S}s)`);

  while ((Date.now() - started) / 1000 < TIMEOUT_S) {
    const status = await probe(`${ROOT}/api-docs`);
    if (status === 200) break;
    console.log(`  ${elapsed()} api-docs -> ${status || 'unreachable'}`);
    await new Promise((resolve) => setTimeout(resolve, POLL_MS));
  }

  // The API answers before the seeds finish; a demo seat proves the accounts exist, and the patient
  // count proves the data seed finished. A demo that opens on an empty registry is not ready.
  const deadline = Date.now() + 240_000;
  while (Date.now() < deadline) {
    const response = await fetch(`${API}/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username: 'admin@squamed.local', password: 'Admin@12345' }),
      signal: AbortSignal.timeout(20_000),
    }).catch(() => null);

    if (response?.ok) {
      const body = await response.json().catch(() => null);
      const token = body?.data?.accessToken;
      if (token) {
        const patients = await fetch(`${API}/patients?page=0&size=300`, {
          headers: { Authorization: `Bearer ${token}` },
          signal: AbortSignal.timeout(20_000),
        })
          .then((result) => (result.ok ? result.json() : null))
          .catch(() => null);
        const count = patients?.data?.length ?? 0;
        if (count >= 50) {
          console.log(`ready in ${elapsed()}: ${count} patients seeded, demo seats signed in`);
          console.log('open https://squamed-2.opraiz.com/login and pick a Demo seat');
          return;
        }
        console.log(`  ${elapsed()} ${count} patients seeded so far`);
      }
    } else {
      console.log(`  ${elapsed()} waiting for the demo seats`);
    }
    await new Promise((resolve) => setTimeout(resolve, POLL_MS));
  }

  console.error(`not ready after ${elapsed()} — the container may still be seeding; try again`);
  process.exit(1);
}

main().catch((error) => {
  console.error('warm-up failed:', error);
  process.exit(1);
});
