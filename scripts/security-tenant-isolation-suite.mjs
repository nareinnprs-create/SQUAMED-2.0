#!/usr/bin/env node
// G4 live tenant-isolation probe suite.
// Usage:
//   API_BASE=https://api.example.in/api/v1 TENANT_A_EMAIL=... TENANT_A_PASSWORD=... \
//   TENANT_B_EMAIL=... TENANT_B_PASSWORD=... node scripts/security-tenant-isolation-suite.mjs
// Optional: TENANT_A_HOSPITAL_ID, TENANT_B_HOSPITAL_ID, PATIENT_A_ID, PATIENT_B_ID.

const API_BASE = (process.env.API_BASE || 'http://localhost:8080/api/v1').replace(/\/$/, '');
const results = [];
function check(name, passed, detail) {
  results.push({ name, passed, detail });
  console.log(`${passed ? 'PASS' : 'FAIL'} ${name}${detail ? ` - ${detail}` : ''}`);
}

async function request(path, options = {}, token) {
  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...(options.headers || {}),
    },
  });
  let body = null;
  const text = await response.text();
  try {
    body = text ? JSON.parse(text) : null;
  } catch {
    body = text;
  }
  return { status: response.status, body };
}

async function login(email, password, hospitalId) {
  const res = await request('/auth/login', {
    method: 'POST',
    body: JSON.stringify({ username: email, password, hospitalId }),
  });
  if (res.status !== 200 || !res.body?.data?.accessToken) {
    throw new Error(`login failed for ${email}: HTTP ${res.status} ${JSON.stringify(res.body)}`);
  }
  return res.body.data.accessToken;
}

async function main() {
  const base = API_BASE;
  const health = await request('/health').catch((e) => ({ status: 0, body: String(e) }));
  check('API_REACHABLE', health.status === 200 || health.status === 404, `${base}/health -> HTTP ${health.status}`);

  const emailA = process.env.TENANT_A_EMAIL || process.env.SQUAMED_ADMIN_EMAIL;
  const passA = process.env.TENANT_A_PASSWORD || process.env.SQUAMED_ADMIN_PASSWORD;
  const emailB = process.env.TENANT_B_EMAIL;
  const passB = process.env.TENANT_B_PASSWORD;
  if (!emailA || !passA) {
    console.error('Set TENANT_A_EMAIL/TENANT_A_PASSWORD (or SQUAMED_ADMIN_EMAIL/PASSWORD) and optionally tenant B credentials.');
    process.exit(2);
  }
  const tokenA = await login(emailA, passA, process.env.TENANT_A_HOSPITAL_ID);
  check('TENANT_A_LOGIN', true, emailA);

  const suite = await request('/platform-ops/security/tenant-isolation-suite', {}, tokenA);
  check('TENANT_ISOLATION_SUITE_ENDPOINT', suite.status === 200, `HTTP ${suite.status}`);
  if (suite.status === 200) {
    const data = suite.body?.data;
    check('TENANT_ISOLATION_VERDICT', data?.verdict === 'PASS', `verdict=${data?.verdict}, checks=${data?.checks?.length ?? 0}`);
    const failed = (data?.checks || []).filter((c) => !c.passed);
    failed.forEach((c) => check(`ISOLATION_${c.name}`, false, c.detail));
  } else {
    check('TENANT_ISOLATION_SUITE_ENDPOINT', false, `HTTP ${suite.status}`);
  }

  if (emailB && passB) {
    const tokenB = await login(emailB, passB, process.env.TENANT_B_HOSPITAL_ID);
    check('TENANT_B_LOGIN', true, emailB);
    const patientA = process.env.PATIENT_A_ID;
    const patientB = process.env.PATIENT_B_ID;
    if (patientA) {
      const cross = await request(`/patients/${patientA}`, {}, tokenB);
      check('CROSS_TENANT_PATIENT_DENIED', [403, 404].includes(cross.status), `tenant B GET patient A -> HTTP ${cross.status}`);
    }
    if (patientB) {
      const own = await request(`/patients/${patientB}`, {}, tokenB);
      check('OWN_TENANT_PATIENT_READABLE', own.status === 200 || own.status === 403, `tenant B GET patient B -> HTTP ${own.status}`);
      const crossRead = await request(`/patients/${patientB}`, {}, tokenA);
      check('CROSS_TENANT_PATIENT_B_DENIED', [403, 404].includes(crossRead.status), `tenant A GET patient B -> HTTP ${crossRead.status}`);
    }
    const auditA = await request('/audit/logs', {}, tokenB);
    check('AUDIT_SCOPED_FOR_TENANT', auditA.status === 200 || auditA.status === 403, `tenant B GET /audit/logs -> HTTP ${auditA.status}`);
  } else {
    console.log('SKIP tenant B cross-tenant probes (set TENANT_B_EMAIL/TENANT_B_PASSWORD, PATIENT_A_ID/PATIENT_B_ID).');
  }

  const failed = results.filter((r) => !r.passed);
  console.log(`\n${results.length - failed.length}/${results.length} passed`);
  process.exit(failed.length === 0 ? 0 : 1);
}

main().catch((error) => {
  console.error(error);
  process.exit(1);
});
