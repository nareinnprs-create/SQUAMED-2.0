#!/usr/bin/env node
// Load test for the hosted demo: N concurrent seats, each logging in and reading the screens a demo
// actually shows. Reports p50/p95/p99 and the error rate.
//
//   node scripts/load-test.mjs --users 50 --seconds 60
//
// The API is the bottleneck (one container), so this measures the real ceiling, not a wish.

const args = Object.fromEntries(
  process.argv.slice(2).reduce((acc, arg, i, all) => {
    if (arg.startsWith('--')) acc.push([arg.slice(2), all[i + 1]?.startsWith('--') ? 'true' : all[i + 1] ?? 'true']);
    return acc;
  }, []),
);

const API = (args.api ?? 'https://api.squamed-2.opraiz.com/api/v1').replace(/\/$/, '');
const USERS = Number(args.users ?? 50);
const SECONDS = Number(args.seconds ?? 60);
const PASSWORD = 'Demo@12345';

const SEATS = [
  { email: 'doctor@demo.squamed.local', paths: ['/patients?page=0&size=20', '/ops/ed/dashboard', '/queue/board?queueType=OPD', '/appointments?page=0&size=20', '/lab/orders?page=0&size=20'] },
  { email: 'nurse@demo.squamed.local', paths: ['/patients?page=0&size=20', '/ops/ed/dashboard', '/queue/board?queueType=OPD', '/appointments?page=0&size=20'] },
  { email: 'reception@demo.squamed.local', paths: ['/patients?page=0&size=20', '/queue/board?queueType=OPD', '/appointments?page=0&size=20'] },
  { email: 'billing@demo.squamed.local', paths: ['/patients?page=0&size=20', '/appointments?page=0&size=20'] },
  { email: 'lab@demo.squamed.local', paths: ['/patients?page=0&size=20', '/lab/orders?page=0&size=20'] },
];

async function timed(url, options) {
  const started = performance.now();
  try {
    const response = await fetch(url, options);
    const text = await response.text();
    return { ms: performance.now() - started, status: response.status, body: text };
  } catch (error) {
    return { ms: performance.now() - started, status: 0, body: String(error) };
  }
}

async function login(username) {
  const response = await timed(`${API}/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password: PASSWORD }),
  });
  if (response.status !== 200) return null;
  try {
    return JSON.parse(response.body)?.data?.accessToken ?? null;
  } catch {
    return null;
  }
}

const samples = [];
const statuses = {};
let errors = 0;
let requests = 0;

async function virtualUser(index, deadline) {
  const seat = SEATS[index % SEATS.length];
  let token = await login(seat.email);
  if (!token) {
    errors += 1;
    return;
  }
  const headers = { Authorization: `Bearer ${token}` };

  while (Date.now() < deadline) {
    const path = seat.paths[Math.floor(Math.random() * seat.paths.length)];
    const response = await timed(`${API}${path}`, { headers });
    requests += 1;
    samples.push(response.ms);
    statuses[response.status] = (statuses[response.status] ?? 0) + 1;
    // A 4xx is a permission answer, not a failure of the demo; 5xx and network errors are.
    if (response.status === 0 || response.status >= 500) errors += 1;
    // A demo screen polls every 5-15 s; do not hammer harder than that.
    await new Promise((resolve) => setTimeout(resolve, 800 + Math.random() * 1200));
  }
}

function percentile(values, p) {
  if (values.length === 0) return 0;
  const sorted = [...values].sort((a, b) => a - b);
  const index = Math.min(sorted.length - 1, Math.ceil((p / 100) * sorted.length) - 1);
  return sorted[index];
}

async function main() {
  console.log(`load test: ${USERS} seats for ${SECONDS}s against ${API}`);
  const warm = await timed(`${API.replace(/\/api\/v1$/, '')}/api-docs`, {});
  console.log(`warm check: ${warm.status} in ${Math.round(warm.ms)} ms`);

  const deadline = Date.now() + SECONDS * 1000;
  const started = Date.now();
  await Promise.all(Array.from({ length: USERS }, (_, index) => virtualUser(index, deadline)));
  const elapsed = (Date.now() - started) / 1000;

  const p50 = percentile(samples, 50);
  const p95 = percentile(samples, 95);
  const p99 = percentile(samples, 99);
  const rate = requests / elapsed;

  console.log(`requests=${requests} in ${Math.round(elapsed)}s (${rate.toFixed(1)}/s)`);
  console.log(`p50=${Math.round(p50)}ms  p95=${Math.round(p95)}ms  p99=${Math.round(p99)}ms`);
  console.log(`errors=${errors} (${((errors / Math.max(1, requests)) * 100).toFixed(2)}%) statuses=${JSON.stringify(statuses)}`);

  // A single remote container answers in ~0.3-1 s at 50 seats; the bar is no 5xx and a p95 under 1.5 s.
  const ok = p95 < 1500 && errors === 0;
  console.log(ok ? 'PASS: no 5xx and p95 < 1500 ms at this concurrency' : 'FAIL: 5xx or p95 above 1500 ms');
  process.exit(ok ? 0 : 1);
}

main().catch((error) => {
  console.error('load test failed:', error);
  process.exit(1);
});
