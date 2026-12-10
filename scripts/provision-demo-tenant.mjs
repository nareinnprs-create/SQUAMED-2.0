#!/usr/bin/env node
// Provisions an isolated demo tenant: its own hospital, its own seats, its own patients. Every row is
// scoped by hospital_id, so a hospital that tries the demo never sees another hospital's activity.
//
//   node scripts/provision-demo-tenant.mjs --name "Squamed Apollo Chennai" --code APOLLO-CHN
//   node scripts/provision-demo-tenant.mjs --name "..." --code ... --patients 20 --seats 12
//
// Prints the seat table to hand to the hospital. Idempotent: an existing hospital or seat is reused.

const args = Object.fromEntries(
  process.argv.slice(2).reduce((acc, arg, i, all) => {
    if (arg.startsWith('--')) acc.push([arg.slice(2), all[i + 1]?.startsWith('--') ? 'true' : all[i + 1] ?? 'true']);
    return acc;
  }, []),
);

const API = (args.api ?? 'https://api.squamed-2.opraiz.com/api/v1').replace(/\/$/, '');
const NAME = args.name ?? `Squamed Demo ${Date.now().toString(36).slice(-4).toUpperCase()}`;
const RESET = args.reset === 'true';
// A reset cannot delete clinical rows (there is no delete path, by design), so it mints a fresh
// tenant code with the same name: the hospital gets an empty, seeded demo and the old rows stay
// untouched until the container reseeds.
const BASE_CODE = (args.code ?? `TENANT-${Date.now().toString(36).slice(-5).toUpperCase()}`).toUpperCase();
const CODE = RESET ? `${BASE_CODE}-R${Date.now().toString(36).slice(-4).toUpperCase()}` : BASE_CODE;
const CITY = args.city ?? 'Pune';
const PATIENTS = Number(args.patients ?? 12);
const PASSWORD = 'Demo@12345';

const FIRST = ['Aarav', 'Ananya', 'Vihaan', 'Diya', 'Ishaan', 'Meera', 'Kabir', 'Sara', 'Rohan', 'Aditya', 'Nisha', 'Arjun'];
const LAST = ['Sharma', 'Patel', 'Reddy', 'Iyer', 'Khan', 'Nair', 'Gupta', 'Menon', 'Singh', 'Rao'];

const stamp = () => Date.now().toString(36).slice(-5).toUpperCase();
const pick = (list) => list[Math.floor(Math.random() * list.length)];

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

async function login(username, password = PASSWORD) {
  const response = await call('POST', '/auth/login', null, { username, password });
  return response.body?.data?.accessToken ?? null;
}

// The seats a hospital actually opens on day one.
const SEATS = [
  { local: 'hospital.admin', role: 'HOSPITAL_ADMIN', first: 'Hana', last: 'Kulkarni' },
  { local: 'reception', role: 'RECEPTIONIST', first: 'Rania', last: 'Sharma' },
  { local: 'doctor', role: 'DOCTOR', first: 'Arjun', last: 'Menon' },
  { local: 'nurse', role: 'NURSE', first: 'Layla', last: 'Nair' },
  { local: 'surgeon', role: 'SURGEON', first: 'Omar', last: 'Rao' },
  { local: 'lab', role: 'LAB_TECHNICIAN', first: 'Tariq', last: 'Iyer' },
  { local: 'pharmacy', role: 'PHARMACIST', first: 'Mona', last: 'Patel' },
  { local: 'billing', role: 'BILLING_STAFF', first: 'Hind', last: 'Gupta' },
  { local: 'finance', role: 'FINANCE_MANAGER', first: 'Adel', last: 'Reddy' },
  { local: 'ceo', role: 'CEO', first: 'Meera', last: 'Singh' },
  { local: 'patient', role: 'PATIENT', first: 'Aarav', last: 'Sharma' },
];

async function main() {
  const admin = await login('admin@squamed.local', 'Admin@12345');
  if (!admin) throw new Error('platform admin login failed');

  const existing = await call('GET', '/hospital-config/hospitals', admin);
  let hospital = (existing.body?.data ?? []).find((item) => item.code === CODE);
  if (!hospital) {
    const created = await call('POST', '/hospital-config/hospitals', admin, {
      name: NAME,
      code: CODE,
      country: 'India',
      currency: 'INR',
      timezone: 'Asia/Kolkata',
    });
    if (!created.ok) throw new Error(`hospital create failed: ${created.status} ${created.text.slice(0, 140)}`);
    hospital = created.body.data;
    console.log(`created hospital ${hospital.name} (${hospital.code})`);
  } else {
    console.log(`reusing hospital ${hospital.name} (${hospital.code})`);
  }

  const domain = CODE.toLowerCase().replace(/[^a-z0-9]/g, '');
  const seats = [];
  for (const seat of SEATS) {
    const email = `${seat.local}@${domain}.demo.squamed.local`;
    const token = await login(email);
    if (token) {
      seats.push({ ...seat, email, state: 'existing' });
      continue;
    }
    const created = await call('POST', '/auth/register', admin, {
      email,
      password: PASSWORD,
      firstName: seat.first,
      lastName: seat.last,
      roles: [seat.role],
      hospitalId: hospital.id,
    });
    if (!created.ok) {
      seats.push({ ...seat, email, state: `FAILED ${created.status}` });
      continue;
    }
    seats.push({ ...seat, email, state: (await login(email)) ? 'created' : 'FAILED login' });
  }

  const reception = await login(seats.find((seat) => seat.role === 'RECEPTIONIST').email);
  if (!reception) throw new Error('tenant reception seat cannot sign in');

  const own = await call('GET', '/patients?page=0&size=300', reception);
  const have = own.body?.data?.length ?? 0;
  let added = 0;
  for (let index = have; index < PATIENTS; index += 1) {
    const abha = String(70000000000000 + index * 7 + (Date.now() % 1000)).slice(0, 14);
    const created = await call('POST', '/patients', reception, {
      firstName: pick(FIRST),
      lastName: pick(LAST),
      gender: index % 2 === 0 ? 'female' : 'male',
      dateOfBirth: `${1950 + ((index * 7) % 50)}-0${1 + (index % 9)}-1${index % 9}`,
      phone: `9${String(800000000 + index).slice(0, 9)}`,
      identifiers: [{ idType: 'ABHA', idValue: abha, issuingAuthority: 'ABDM', primaryFlag: true }],
    });
    if (created.ok) added += 1;
  }

  console.log(`patients: ${have} present, ${added} added (target ${PATIENTS})`);
  console.log('\nseat table');
  for (const seat of seats) {
    console.log(`  ${seat.role.padEnd(18)} ${seat.email.padEnd(46)} ${PASSWORD}  ${seat.state}`);
  }
  console.log(`\ntenant ready: ${NAME} (${CODE}) in ${CITY}`);
  console.log(`open https://squamed-2.opraiz.com/login and sign in with any seat above`);
}

main().catch((error) => {
  console.error('provisioning failed:', error);
  process.exit(1);
});
