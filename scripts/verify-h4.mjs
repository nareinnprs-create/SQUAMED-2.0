#!/usr/bin/env node
// H4 verification: group capacity and transfer recommendation, the opt-in benchmark board, the audit
// evidence pack, and the research-grade de-identified cohort.
//
//   node scripts/verify-h4.mjs

const args = Object.fromEntries(
  process.argv.slice(2).reduce((acc, arg, i, all) => {
    if (arg.startsWith('--')) acc.push([arg.slice(2), all[i + 1]?.startsWith('--') ? 'true' : all[i + 1] ?? 'true']);
    return acc;
  }, []),
);

const API = (args.api ?? 'https://api.squamed-2.opraiz.com/api/v1').replace(/\/$/, '');
const results = [];

async function call(token, method, path, body) {
  const response = await fetch(`${API}${path}`, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) },
    body: body === undefined ? undefined : JSON.stringify(body),
    signal: AbortSignal.timeout(120_000),
  });
  const json = await response.json().catch(() => null);
  if (!response.ok) throw new Error(`${method} ${path} -> ${json?.error?.message ?? `HTTP ${response.status}`}`);
  return json?.data;
}

async function login(username, password = 'Demo@12345') {
  return (await call(null, 'POST', '/auth/login', { username, password })).accessToken;
}

function check(name, ok, detail) {
  results.push({ name, ok, detail });
  console.log(`  ${ok ? 'ok  ' : 'FAIL'} ${name}${detail ? ` — ${detail}` : ''}`);
}

async function main() {
  console.log(`H4 against ${API}`);
  const admin = await login('admin@squamed.local', 'Admin@12345');
  const groupAdmin = await login('group.admin@demo.squamed.local');
  const ceo = await login('ceo@demo.squamed.local');

  const hospitals = await call(admin, 'GET', '/hospital-config/hospitals');
  const demo = hospitals.find((h) => h.code === 'DEMO') ?? hospitals[0];
  const groups = await call(admin, 'GET', '/group/groups');
  const group = (groups ?? [])[0];
  if (!group) throw new Error('no group configured');

  // --- H4.1 group intelligence + transfer -------------------------------------
  const intelligence = await call(groupAdmin, 'GET', `/group/groups/${group.id}/intelligence`);
  check(
    'group intelligence reports capacity',
    (intelligence?.hospitals ?? []).length >= 2 && intelligence.totals?.bedsTotal > 0,
    `${intelligence?.hospitals?.length} hospitals, ${intelligence?.totals?.bedsFree}/${intelligence?.totals?.bedsTotal} beds free`,
  );

  const transfers = await call(groupAdmin, 'GET', `/group/groups/${group.id}/transfer-recommendations?fromHospitalId=${demo.id}`);
  const ranked = transfers ?? [];
  check(
    'transfer recommendation ranks other hospitals',
    ranked.length >= 1 &&
      ranked.every((row, index) => index === 0 || ranked[index - 1].transferScore >= row.transferScore) &&
      ranked.every((row) => row.hospitalId !== demo.id),
    ranked.map((r) => `${r.code}:${r.transferScore}`).join(' > '),
  );

  // --- H4.2 benchmarks --------------------------------------------------------
  const setOptIn = (value) =>
    call(admin, 'PUT', `/hospital-config/hospitals/${demo.id}`, {
      name: demo.name,
      code: demo.code,
      country: demo.country,
      city: demo.city,
      benchmarksOptIn: value,
    });
  // Opt out, confirm the board is empty for us, then opt in and confirm the row appears anonymised.
  await setOptIn(false);
  const optedOut = await call(groupAdmin, 'GET', `/group/groups/${group.id}/benchmarks?metric=OCCUPANCY`);
  await setOptIn(true);
  const after = await call(groupAdmin, 'GET', `/group/groups/${group.id}/benchmarks?metric=OCCUPANCY`);
  check(
    'benchmark board is opt-in and anonymised',
    after.optedIn > optedOut.optedIn &&
      (after.rows ?? []).length === after.optedIn &&
      after.rows.every((row) => /^Hospital \d+$/.test(row.label)),
    `${optedOut.optedIn} -> ${after.optedIn} opted in; labels ${after.rows.map((r) => r.label).join(',')}`,
  );

  // --- H4.3 audit evidence pack ----------------------------------------------
  // The revenue-integrity control needs a scan to have run; a certification body would ask for the same.
  await call(admin, 'POST', '/integrity/scan', { unbilledHours: 24 }).catch(() => null);
  const pack = await call(ceo, 'GET', '/audit/evidence-pack');
  check(
    'audit evidence pack maps controls to evidence',
    (pack?.controls ?? []).length >= 4 && pack.controls.every((c) => c.standard && c.status),
    pack?.controls?.map((c) => `${c.code}:${c.status}`).join(' '),
  );

  // --- H4.4 de-identified cohort ---------------------------------------------
  const cohort = await call(ceo, 'GET', '/research/deidentified-patients?limit=10');
  const first = cohort?.patients?.[0];
  const leaked = JSON.stringify(cohort ?? {}).match(/"(firstName|lastName|phone|email|mrn|addressLine1)"/);
  check(
    'de-identified cohort has no direct identifiers',
    (cohort?.patients ?? []).length > 0 &&
      !leaked &&
      Boolean(first?.pseudonym) &&
      /^\d+-\d+$/.test(String(first?.ageBand)),
    `${cohort?.size} rows, e.g. ${first?.pseudonym} ${first?.ageBand} ${first?.gender}`,
  );

  const failed = results.filter((r) => !r.ok);
  console.log(`\n${results.length - failed.length}/${results.length} checks passed`);
  if (failed.length > 0) process.exitCode = 1;
}

main().catch((error) => {
  console.error(`verify aborted: ${error.message}`);
  process.exitCode = 1;
});
