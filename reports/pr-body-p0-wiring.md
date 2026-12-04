# P0 — the hospital's division of labour, wired

The audit of 896 endpoints against 37 roles found four places where the right person was refused
the right act. This PR fixes them and widens each role's reach to the modules it owns.

## What was broken

| Act | Permission | Held by | Should be |
|---|---|---|---|
| **Triage a walk-in** | `queue:manage:queue` | kiosk, reception, admin | **nurse** + reception |
| **Admit a patient** | `ipd:write:admission` | nurse, surgeon | **reception + hospital admin** (doctor asks) |
| **Start an OPD encounter** | `encounter:write:encounter` | doctor only | doctor, surgeon, anaesthetist, therapist |
| **Use the AI scribe** | `ai:manage:agent` | AI_AGENT, admin | **doctor, nurse, therapist** |
| **Read a patient (nurse)** | `patient:read:patient` | — | **nurse** (no clinical screen could show one) |

## What this changes

- **Triage has its own right** (`queue:triage:queue`): the nurse who tags a walk-in is not the clerk
  who calls the queue.
- **Admission is a request**, not a clinical act: `POST /admissions/requests` (doctor) →
  reception/admin lists it → `POST /admissions/requests/{id}/complete` allocates the bed. One open
  request per patient, so a second click does not queue a duplicate.
- **The queue board is readable** by reception, nursing and doctors; adding to it stays a
  queue-management right. The tenant sweep still proves a hospital user without `queue:read` is
  refused.
- **Module reads** for each seat: nurse (lab, radiology, pharmacy, kitchen), doctor (pharmacy,
  therapy, telemedicine), surgeon/anaesthetist (ward, ICU, blood), hospital admin (billing, lab,
  radiology, pharmacy, insurance, QMS, HR, finance, coding, OT, kitchen, therapy, emergency, orders,
  encounters, scheduling, reception, master data).
- **AI governance** gets its own gate (`ai:governance:read`): clinicians get the scribe, not the
  costs/incidents console.

## Measured effect

| Role | Screens before | After |
|---|---|---|
| NURSE | 5 | **12** |
| DOCTOR | 10 | **14** |
| HOSPITAL_ADMIN | 4 | **14** |
| RECEPTIONIST | 7 | **10** |

Sweep: **37/37 roles still pass** (real browser, every offered route).

## Deliberately not granted

`audit:read:audit` and `hospital-config:read:hospital` are **not hospital-scoped yet** — the audit log
lists every tenant and the hospital directory lists every hospital. Giving them to a hospital
administrator would leak across tenants, so they wait for those screens to be tenant-scoped.

## Verified

- New PIT: doctor is refused `POST /admissions`, raises a request, reception completes it into an
  admission; a duplicate request returns the open one.
- Tenant sweep U10/U20 updated to the approved model (queue board readable by the front line; scribe
  denied only without the scribe right).
- Live: nurse triage returns 400 (bad token) not 403; doctor request → reception complete → bed
  allocated.
- Frontend: typecheck, lint, 22 files of tests (13 nav tests incl. the any-of rule), production build.
- ktlint, test compile, contract snapshot + client + SDK regenerated.
- Demo seed now creates **ward W-A with 10 beds**, so an admission has somewhere to land.

## P1 — Emergency / Triage (this PR)

`/emergency` is now the department's workspace, not a queue-tag gadget:

- **Arrivals** — register a walk-in/ambulance/transfer against a searched patient, with presenting complaint.
- **Real triage** — ESI 1–5, category, pain score, vital-sign triggers, acuity notes (`POST /emergency/registrations/{id}/triage`). Triage opens the ED encounter the board and bays work on.
- **ED board** — live encounters with triage level, status and allocated bay; dashboard tiles (waiting, in treatment, resus, admitted, discharged).
- **Bays** — allocate an ED encounter to a bay.
- **Disposition** — start treatment, discharge, or **request admission** (reception completes it, per the approved model).
- **Mass casualty** — declare and stand down.

Seeded: 3 ED arrivals (2 triaged, one ESI 2), 3 bays, an ESI triage scale. The board refreshes every 10 s and every panel degrades independently, so one refused endpoint cannot blank the department.

Verified in the browser as the nurse: Waiting 1, Resus 1, arrivals with names, triage modal, ESI submit creating the ED encounter. 2 component tests.

## P2 — Ward / IPD (this PR)

`/ward`: live **bed board** (status, occupant, clean/ready), **admitted patients** with type, bed, since and diagnosis, **admission requests** from doctors completed by reception/admin with a chosen or auto-allocated bed, **direct admission** (patient search + bed + type + diagnosis), **transfer**, **discharge** (summary + pharmacy-return/final-bill checklist, gated by the server), **diet orders**, and bed cleaning/ready transitions. Seeded: 2 inpatients in ward W-A.

## P3 — Nursing / eMAR (this PR)

`/nursing`: the **medication round** with the barcode safety check (patient MRN + medicine barcode, exactly as the server enforces), administer/omit with a reason code, **observations** with recording, **handover** (SBAR), **assessments** and **care plans**. Seeded: 2 scheduled doses, observations, a handover, an assessment and a care plan.

## Next

P4 — OT / Surgery + Anaesthesia, then ICU, blood bank, support departments, enterprise, AI wiring and the whole-journey test.
