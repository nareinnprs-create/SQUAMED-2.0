#!/usr/bin/env node
// Proves two demo tenants cannot see each other. Run after provisioning a tenant.
//
//   node scripts/verify-tenant-isolation.mjs --a demo --b apollochn

const args = Object.fromEntries(
  process.argv.slice(2).reduce((acc, arg, i, all) => {
    if (arg.startsWith('--')) acc.push([arg.slice(2), all[i + 1]?.startsWith('--') ? 'true' : all[i + 1] ?? 'true']);
    return acc;
  }, []),
);

const API = (args.api ?? 'https://api.squamed-2.opraiz.com/api/v1').replace(/\/$/, '');
const A = args['a-email'] ?? 'reception@demo.squamed.local';
const B = args['b-email'];
if (!B) {
  console.error('pass --b-email reception@<tenant>.demo.squamed.local');
  process.exit(1);
}

const PASSWORD = 'Demo@12345';

async function call(method, path, token, body) {
  const response = await fetch(`${API}${path}`, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const text = await response.text();
  let json = null;
  try {
    json = JSON.parse(text);
  } catch {
    /* not json */
  }
  return { status: response.status, ok: response.ok, body: json, text };
}

async function login(email) {
  const response = await call('POST', '/auth/login', null, { username: email, password: PASSWORD });
  const token = response.body?.data?.accessToken;
  if (!token) throw new Error(`login failed for ${email}`);
  return token;
}

async function main() {
  const tokenA = await login(A);
  const tokenB = await login(B);

  const listA = await call('GET', '/patients?page=0&size=300', tokenA);
  const listB = await call('GET', '/patients?page=0&size=300', tokenB);
  const rowsA = listA.body?.data ?? [];
  const rowsB = listB.body?.data ?? [];

  const idsA = new Set(rowsA.map((row) => row.id));
  const overlap = rowsB.filter((row) => idsA.has(row.id));
  if (overlap.length > 0) throw new Error(`${overlap.length} patients are visible in both tenants`);

  if (rowsA.length > 0) {
    const probe = rowsA[0];
    const search = await call('GET', `/patients?query=${encodeURIComponent(probe.mrn)}&page=0&size=50`, tokenB);
    const found = (search.body?.data ?? []).filter((row) => row.mrn === probe.mrn);
    if (found.length > 0) throw new Error(`tenant B can find tenant A's MRN ${probe.mrn}`);
    console.log(`ok   tenant B cannot find tenant A's MRN ${probe.mrn}`);
  }

  console.log(`ok   no shared patient ids (A=${rowsA.length}, B=${rowsB.length})`);
  console.log('isolation verified');
}

main().catch((error) => {
  console.error('isolation check failed:', error.message);
  process.exit(1);
});
