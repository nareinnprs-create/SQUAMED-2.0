# Running the realtime demo

The demo hospital is a Cloudflare Container that reseeds itself on every cold start. Warm it before
anyone is watching, then let the shift run.

## 1. Five minutes before

```powershell
node scripts/demo-warm.mjs
```

It prints `ready in Ns: doctor seat signed in, 55 permissions`. If it prints `not ready`, wait a
minute and run it again — the container is still seeding.

## 2. Open the windows

| Window | URL | What the room watches |
|---|---|---|
| 1. Wallboard (TV/projector) | `https://squamed-2.opraiz.com/wallboard` | ED waiting / resus, beds, theatre, live event ticker |
| 2. Emergency | `/emergency` | arrivals appearing, triage, disposition |
| 3. Ward | `/ward` | beds filling and emptying |
| 4. Queue | `/queue` | tokens called |
| 5. A role seat (optional) | `/patients` | the doctor's or nurse's own screen |

Sign in once per window with **Demo seat** on the login page.

Each screen shows a **LIVE** badge in the top bar. Green means the socket is up and another seat's
write lands in under a second. Red (`RECONNECTING`) means it fell back to polling — it still moves,
just every 5–15 s.

## 3. Start the shift

```powershell
# steady outpatient flow
node scripts/demo-live.mjs --scenario opd --speed 2

# emergency pressure
node scripts/demo-live.mjs --scenario casualty --speed 4 --minutes 10

# slow night with admissions
node scripts/demo-live.mjs --scenario night --speed 1
```

The script signs in as seven real seats and performs real writes: registration, triage, consultation,
lab order → collection → result → release, dispense, charge → invoice → payment, admission request →
bed, eMAR dose with the barcode check, discharge summary and the four discharge gates.

Nothing is faked: every action is in the audit trail and every event reaches the screens.

## 4. What to point at

1. **Wallboard** — "ED waiting" changes while you talk; the ticker names the event.
2. **Emergency** — an arrival appears, the nurse triages it, the row moves.
3. **Ward** — beds go from available to occupied on admission, back on discharge.
4. **Queue** — tokens are called in order.
5. **A critical alert** — the red toast appears on every signed-in screen (ICU threshold, transfusion
   reaction, trauma activation).

## 5. If something looks stuck

| Symptom | Cause | Fix |
|---|---|---|
| Badge says RECONNECTING | socket dropped (proxy, laptop sleep) | wait 5 s; it reconnects with backoff |
| A board does not move | that module's event type is not wired yet | press Refresh; note the module for W2.2 |
| Login is slow (2–4 min) | container was cold | it is reseeding; the warm-up script prevents this |
| Everything is empty | seeds still running | wait for `demo-warm` to print `ready` |
| Data from the last session is gone | container restarted | expected until the managed database lands (W7.3) |

## 6. After the demo

Nothing to clean up. The next cold start reseeds the hospital. Do not put real patient data in it —
the banner says so and the disk is ephemeral.

## 6a. Giving a hospital its own tenant

```powershell
node scripts/provision-demo-tenant.mjs --name "Squamed Apollo Chennai" --code APOLLO-CHN --patients 12
node scripts/verify-tenant-isolation.mjs --b-email reception@apollochn.demo.squamed.local
```

The first command prints the seat table to hand over; the second proves the new tenant cannot see the
main demo tenant's patients. Every row is scoped by hospital_id.

## 7. The proof demo: 09:00 to discharge in one run

`node scripts/proof-demo.mjs` runs one patient across every India flow on the hosted stack and prints
the step table plus the journey timeline it produced:

```
01 registration      MRN + id
02 OPD visit + token VN-2026-000x, token C-0x
03 consultation      encounter id
04 prescription      Paracetamol 1-0-1, prescriber MH-12345
05 lab order         LO-2026-000x
06 lab result        collected -> verified -> released
07 pharmacy dispense stock ensured, 6 units
08 admission         bed allocated
09 interim bill      INV-2026-000x INR with a room-rent line
10 discharge packet  open checklist items + bill draft
11 discharge         checklist clear
12 journey timeline  every flow in order
```

It exits non-zero if any step fails or the whole run exceeds the 20-minute discharge budget
(`--budgetMinutes`). Point the room at `/patients/<id>/journey` for the same list on screen, and at
`/ward` to watch the bed go back to available.
## Limits you should know before promising anything

- One container, one hospital: every viewer shares the same demo tenant unless you provision one per
  hospital (section 6a).
- Measured ceiling (`node scripts/load-test.mjs --users 50 --seconds 30`): **0 errors, 20.4 req/s,
  p50 458 ms, p95 713 ms** from a single remote container. Fine for a room full of presenters; not a
  load-test record.
- Audit WORM export is off; the audit log itself is in PostgreSQL.
- Photos and documents work; the immutable audit archive does not.
- The container sleeps after three idle hours; the ten-minute cron keeps it warm.
- Access control: the demo is open. `node scripts/demo-access.mjs --emails a@hospital.com` puts it
  behind Cloudflare Access, but the API token needs **Access: Apps and Policies: Edit** first.
