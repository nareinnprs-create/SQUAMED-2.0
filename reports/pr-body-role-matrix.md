# Every role has a seat, and the patient has a portal

You asked for all roles to have landing pages sorted and available, nothing missed. This is the
instrument that proves it and the fixes it found.

## The proof

`scripts/verify-roles.mjs` logs in as every demo account, reads the sidebar that role is actually
offered, opens every one of those routes in a real browser, and fails on a refused area, a raw
exception, a 404 or an error banner.

**37 / 37 roles pass.** Report: `reports/role-sweep.md`.

Before this branch the same sweep read **2 / 37**. What it found:

| Defect | Effect |
|---|---|
| Most roles held only their own domain permission | a CEO had `bi:read:bi` and nothing else, so the dashboard refused them |
| `CASHIER`, `DEPARTMENT_ADMIN`, `AI_AGENT` held **zero** permissions | the shell failed open and offered all 26 modules, all refused |
| `RECEPTIONIST` could not read patients | the front desk could not search a patient to book them |
| `HOSPITAL_ADMIN` could not write a schedule | the administrator could not open a clinic |
| `RADIOLOGY_TECHNICIAN` did not exist in a fresh database | the account registered with no role at all |
| Nav map had no permission for `ai`, `scribe`, `settings` | every role was offered the AI governance console and Settings, then refused |
| `downtime` was mapped to `resilience:read:degraded` | the page actually needs `queue:read:queue`, so it refused the roles it was offered to |

## What changed

- **`V142`** gives every staff role the baseline reads its job needs (own dashboard, tasks,
  notifications, messages, assistant) plus per-role additions. 291 grants.
- **`V143`** defines `RADIOLOGY_TECHNICIAN` as a real system role with its permissions.
- **Nav map** now names the permission each page actually calls; `ai` and `scribe` require
  `ai:read:agent`, `downtime` requires `queue:read:queue`.
- **Landing** is the first module the role can read; a patient lands in the portal.
- **`ApiError`** carries the HTTP status, so a page can tell "your role cannot read this" from "the
  call broke" — the downtime pack prints without the lists it may not read instead of refusing.

## The patient portal

`/portal` is a separate shell with its own navigation, built on the existing portal API:

home · appointments (book from a doctor's open slots) · results · prescriptions · bills (pay) ·
records (discharge summaries, care plans) · notifications · profile.

`GET /portal/doctors` is the one backend addition: the portal must offer a doctor before it can
offer that doctor's slots, and there was no way for a patient to discover one. The integration test
asserts the doctor with open slots is listed.

Every portal read stays scoped to the account's own patient id.

## The demo data

- `scripts/seed-demo-users.ps1` — **37 accounts**, one per role, password `Demo@12345`
- `scripts/seed-demo-data.ps1` — 3 hospitals in one group, 60 patients, 8 appointments, 10
  encounters with prescriptions, 8 lab and 4 radiology orders, 6 invoices, and the portal account
  linked to a real patient
- `scripts/demo-db-reset.ps1` — recreate the database from migrations, so a demo never shows the
  integration suite's 10,000 test hospitals
- `docs/DEMO-LOGINS.md` — the sheet you hand to the room: role, login, landing page, what works

## Verified

- `verify-roles.mjs`: 37/37 (real browser, real API, every offered route)
- Frontend: **161 tests** (4 new for landing and the patient redirect), typecheck and production build
- Backend: compiles, ktlint clean, test sources compile; portal integration test extended
- Contract snapshot refreshed for `GET /portal/doctors`

## Honest limits

- The sweep proves **no refused or broken page** for a role. It does not prove every page is
  *populated* — some modules are still empty for some roles, which is the next pass.
- The portal has no push-notification UI yet; the API for it exists.
- Arabic is not in this demo (English only, as agreed).
